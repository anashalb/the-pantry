package com.thepantry.recipeservice.application.recipes.importRecipeFromUrl;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.upsertRecipe.UpsertRecipeDto;
import com.thepantry.recipeservice.domains.*;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class ImportRecipeFromUrlHandler {

    private final IRecipeExtractor recipeExtractor;
    private final IRecipeRepository recipeRepository;
    private final IIngredientRepository ingredientRepository;
    private final IIngredientLookup ingredientLookup;
    private final IUnitConfiguration unitConfiguration;

    public ImportRecipeFromUrlHandler(
            IRecipeExtractor recipeExtractor,
            IRecipeRepository recipeRepository,
            IIngredientRepository ingredientRepository,
            IIngredientLookup ingredientLookup,
            IUnitConfiguration unitConfiguration) {
        this.recipeExtractor = recipeExtractor;
        this.recipeRepository = recipeRepository;
        this.ingredientRepository = ingredientRepository;
        this.ingredientLookup = ingredientLookup;
        this.unitConfiguration = unitConfiguration;
    }

    public UpsertRecipeDto handle(ImportRecipeFromUrlRequest request)
            throws RecipeExtractionException, BusinessRuleException {

        ExtractedRecipeData data = recipeExtractor.extract(request.url());

        // Build deterministic IDs keyed by extracted ingredient
        Map<ExtractedIngredient, IngredientId> ingredientIds = data.ingredients().stream()
                .collect(Collectors.toMap(
                        i -> i,
                        i -> new IngredientId(UUID.nameUUIDFromBytes(
                                i.name().toLowerCase().trim().getBytes(StandardCharsets.UTF_8)))));

        // Create any ingredients that don't exist yet
        Set<UUID> existingIds = ingredientLookup
                .findByIds(ingredientIds.values().stream().map(IngredientId::getValue).toList())
                .keySet();

        for (Map.Entry<ExtractedIngredient, IngredientId> entry : ingredientIds.entrySet()) {
            if (!existingIds.contains(entry.getValue().getValue())) {
                Ingredient ingredient = Ingredient.of(
                        entry.getValue(),
                        entry.getKey().name(),
                        entry.getKey().measurementUnit(),
                        unitConfiguration);
                ingredientRepository.createIngredient(ingredient);
            }
        }

        List<RecipeIngredient> ingredients = data.ingredients().stream().map(i -> {
            try {
                return RecipeIngredient.of(
                        new Ingredient(ingredientIds.get(i)),
                        i.preparationMethod(),
                        i.quantity(),
                        MeasurementUnit.of(i.measurementUnit(), unitConfiguration));
            } catch (BusinessRuleException e) {
                throw new RuntimeException(e);
            }
        }).toList();

        List<RecipeStep> steps = data.steps().stream()
                .map(s -> {
                    try {
                        return RecipeStep.of(s);
                    } catch (BusinessRuleException e) {
                        throw new RuntimeException(e);
                    }
                }).toList();

        Recipe recipe = Recipe.create(
                data.name(),
                data.description(),
                Duration.ofMinutes(data.cookingTimeMinutes()),
                Duration.ofMinutes(data.preparationTimeMinutes()),
                Duration.ofMinutes(data.readyInTimeMinutes()),
                data.servings(),
                ingredients,
                steps,
                unitConfiguration);

        UUID id = recipeRepository.createRecipe(recipe);
        return new UpsertRecipeDto(id);
    }
}
