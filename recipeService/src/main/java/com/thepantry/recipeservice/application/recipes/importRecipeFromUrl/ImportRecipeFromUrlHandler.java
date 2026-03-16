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
        // Key by IngredientId so duplicate ingredient names are collapsed to one entry
        Map<IngredientId, ExtractedIngredient> uniqueIngredients = data.ingredients().stream()
                .collect(Collectors.toMap(
                        i -> new IngredientId(UUID.nameUUIDFromBytes(
                                i.name().toLowerCase().trim().getBytes(StandardCharsets.UTF_8))),
                        i -> i,
                        (a, b) -> a));

        // Create any ingredients that don't exist yet
        Set<UUID> existingIds = ingredientLookup
                .findByIds(uniqueIngredients.keySet().stream().map(IngredientId::getValue).toList())
                .keySet();

        for (Map.Entry<IngredientId, ExtractedIngredient> entry : uniqueIngredients.entrySet()) {
            if (!existingIds.contains(entry.getKey().getValue())) {
                Ingredient ingredient = Ingredient.of(
                        entry.getKey(),
                        entry.getValue().name(),
                        entry.getValue().measurementUnit(),
                        unitConfiguration);
                ingredientRepository.createIngredient(ingredient);
            }
        }

        // Build a reverse lookup for use when constructing RecipeIngredients below
        Map<String, IngredientId> nameToId = uniqueIngredients.entrySet().stream()
                .collect(Collectors.toMap(e -> e.getValue().name().toLowerCase().trim(), Map.Entry::getKey));

        List<RecipeIngredient> ingredients = data.ingredients().stream().map(i -> {
            try {
                return RecipeIngredient.of(
                        new Ingredient(nameToId.get(i.name().toLowerCase().trim())),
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
