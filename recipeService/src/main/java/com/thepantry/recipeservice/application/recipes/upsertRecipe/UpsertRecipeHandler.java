package com.thepantry.recipeservice.application.recipes.upsertRecipe;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IngredientSummary;
import com.thepantry.recipeservice.application.recipes.RecipeRequest;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.RecipeAccessDeniedException;
import com.thepantry.recipeservice.application.recipes.RecipeIngredientRequest;
import com.thepantry.recipeservice.application.recipes.RecipeStepRequest;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.RecipeNotFoundException;
import com.thepantry.recipeservice.domains.*;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class UpsertRecipeHandler {

    private final IRecipeRepository recipeRepository;
    private final IUnitConfiguration unitConfiguration;
    private final IIngredientLookup ingredientLookup;

    public UpsertRecipeHandler(
            IRecipeRepository recipeRepository,
            IUnitConfiguration unitConfiguration,
            IIngredientLookup ingredientLookup
    ) {
        this.recipeRepository = recipeRepository;
        this.unitConfiguration = unitConfiguration;
        this.ingredientLookup = ingredientLookup;
    }

    /**
     * Creates a recipe owned by {@code userId} when {@code recipeId} is null; otherwise updates
     * the existing recipe, which only its creator may do.
     */
    public UpsertRecipeDto handle(RecipeRequest recipeRequest, UUID recipeId, UserId userId)
            throws BusinessRuleException, RecipeNotFoundException, RecipeAccessDeniedException,
            IngredientNotFoundException {

        List<UUID> requestedIds = recipeRequest.ingredients().stream()
                .map(RecipeIngredientRequest::ingredientId)
                .toList();

        Map<UUID, IngredientSummary> foundIngredients = ingredientLookup.findByIds(requestedIds);

        List<UUID> missingIds = requestedIds.stream()
                .filter(id -> !foundIngredients.containsKey(id))
                .collect(Collectors.toList());

        if (!missingIds.isEmpty()) {
            throw new IngredientNotFoundException(missingIds);
        }

        List<RecipeIngredient> recipeIngredients = new ArrayList<>();
        for (RecipeIngredientRequest ingredient : recipeRequest.ingredients()) {
            recipeIngredients.add(
                    RecipeIngredient.of(new Ingredient(new IngredientId(ingredient.ingredientId())),
                            ingredient.preparationMethod(),
                            ingredient.quantity(),
                            MeasurementUnit.of(ingredient.measurementUnit(), unitConfiguration)));
        }

        List<RecipeStep> recipeSteps = new ArrayList<>();
        for (RecipeStepRequest step : recipeRequest.steps()) {
            recipeSteps.add(RecipeStep.of(step.instructions()));
        }

        if (recipeId == null) {
            Recipe recipe = Recipe.create(
                    recipeRequest.name(),
                    recipeRequest.description(),
                    Duration.ofMinutes(recipeRequest.cookingTimeMinutes()),
                    Duration.ofMinutes(recipeRequest.preparationTimeMinutes()),
                    Duration.ofMinutes(recipeRequest.readyInTimeMinutes()),
                    recipeRequest.servings(),
                    recipeIngredients,
                    recipeSteps,
                    userId
            );

            UUID id = this.recipeRepository.createRecipe(recipe);
            return new UpsertRecipeDto(id);
        }

        Recipe recipe = this.recipeRepository.getRecipe(recipeId)
                .orElseThrow(() -> new RecipeNotFoundException(recipeId));

        if (!recipe.isOwnedBy(userId)) {
            throw new RecipeAccessDeniedException(recipeId);
        }

        recipe.update(
                recipeRequest.name(),
                recipeRequest.description(),
                Duration.ofMinutes(recipeRequest.cookingTimeMinutes()),
                Duration.ofMinutes(recipeRequest.preparationTimeMinutes()),
                Duration.ofMinutes(recipeRequest.readyInTimeMinutes()),
                recipeRequest.servings(),
                recipeIngredients,
                recipeSteps
        );

        // Empty means the recipe was deleted between loading and saving it
        UUID id = this.recipeRepository.updateRecipe(recipe)
                .orElseThrow(() -> new RecipeNotFoundException(recipeId));
        return new UpsertRecipeDto(id);
    }
}
