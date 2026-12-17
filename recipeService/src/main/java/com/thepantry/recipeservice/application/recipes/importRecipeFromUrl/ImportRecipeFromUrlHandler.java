package com.thepantry.recipeservice.application.recipes.importRecipeFromUrl;

import com.thepantry.recipeservice.application.common.ITransactionRunner;
import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.upsertRecipe.UpsertRecipeDto;
import com.thepantry.recipeservice.domains.*;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class ImportRecipeFromUrlHandler {

    private final IRecipeExtractor recipeExtractor;
    private final IRecipeRepository recipeRepository;
    private final IIngredientRepository ingredientRepository;
    private final IUnitConfiguration unitConfiguration;
    private final ITransactionRunner transactionRunner;

    public ImportRecipeFromUrlHandler(
            IRecipeExtractor recipeExtractor,
            IRecipeRepository recipeRepository,
            IIngredientRepository ingredientRepository,
            IUnitConfiguration unitConfiguration,
            ITransactionRunner transactionRunner) {
        this.recipeExtractor = recipeExtractor;
        this.recipeRepository = recipeRepository;
        this.ingredientRepository = ingredientRepository;
        this.unitConfiguration = unitConfiguration;
        this.transactionRunner = transactionRunner;
    }

    public UpsertRecipeDto handle(ImportRecipeFromUrlRequest request, UserId userId)
            throws RecipeExtractionException, BusinessRuleException {

        // Fetching the page and calling the LLM are slow; keep them outside the transaction
        ExtractedRecipeData data = recipeExtractor.extract(request.url());

        // New ingredients and the recipe are saved together or not at all
        UUID id = transactionRunner.inTransaction(() -> saveRecipe(data, userId));
        return new UpsertRecipeDto(id);
    }

    private UUID saveRecipe(ExtractedRecipeData data, UserId userId) {

        // An ingredient may be listed twice in a recipe (and may already exist); store each once
        Map<IngredientId, Ingredient> ingredientsById = new LinkedHashMap<>();
        List<RecipeIngredient> ingredients = new ArrayList<>();

        for (ExtractedIngredient extracted : data.ingredients()) {
            Ingredient ingredient = Ingredient.create(
                    extracted.name(), extracted.measurementUnit(), unitConfiguration);
            ingredientsById.putIfAbsent(ingredient.getId(), ingredient);

            ingredients.add(RecipeIngredient.of(
                    new Ingredient(ingredient.getId()),
                    extracted.preparationMethod(),
                    extracted.quantity(),
                    MeasurementUnit.of(extracted.measurementUnit(), unitConfiguration)));
        }

        List<RecipeStep> steps = data.steps().stream()
                .map(RecipeStep::of)
                .toList();

        // Build the whole recipe first so nothing is written if any rule is broken
        Recipe recipe = Recipe.create(
                data.name(),
                data.description(),
                Duration.ofMinutes(data.cookingTimeMinutes()),
                Duration.ofMinutes(data.preparationTimeMinutes()),
                Duration.ofMinutes(data.readyInTimeMinutes()),
                data.servings(),
                ingredients,
                steps,
                userId);

        ingredientsById.values().forEach(ingredientRepository::saveIfAbsent);
        return recipeRepository.createRecipe(recipe);
    }
}
