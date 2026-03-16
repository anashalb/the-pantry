package com.thepantry.recipeservice.application.recipes.getRecipeDetails;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IngredientSummary;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class GetRecipeHandler {

    private final IRecipeRepository recipeRepository;
    private final IIngredientLookup ingredientLookup;

    public GetRecipeHandler(IRecipeRepository recipeRepository, IIngredientLookup ingredientLookup) {
        this.recipeRepository = recipeRepository;
        this.ingredientLookup = ingredientLookup;
    }

    public RecipeDetailsDto handle(GetRecipeDto getRecipeDto) throws RecipeNotFoundException {
        RecipeDetailsDto recipe = recipeRepository.getRecipeDetailsByRecipeId(getRecipeDto.getRecipeId())
                .orElseThrow(() -> new RecipeNotFoundException(getRecipeDto.getRecipeId()));

        List<UUID> ingredientIds = recipe.getIngredients().stream()
                .map(RecipeIngredientDto::getIngredientId)
                .toList();

        Map<UUID, IngredientSummary> ingredientsByIds = ingredientLookup.findByIds(ingredientIds);

        List<RecipeIngredientDto> enrichedIngredients = recipe.getIngredients().stream()
                .map(i -> new RecipeIngredientDto(
                        i.getIngredientId(),
                        ingredientsByIds.getOrDefault(i.getIngredientId(), new IngredientSummary(i.getIngredientId(), "Unknown")).getName(),
                        i.getPreparationMethod(),
                        i.getQuantity(),
                        i.getMeasurementUnit()
                ))
                .toList();

        return new RecipeDetailsDto(
                recipe.getRecipeId(),
                recipe.getName(),
                recipe.getDescription(),
                recipe.getCookingTimeMinutes(),
                recipe.getPreparationTimeMinutes(),
                recipe.getReadyInTimeMinutes(),
                recipe.getServings(),
                enrichedIngredients,
                recipe.getSteps()
        );
    }
}
