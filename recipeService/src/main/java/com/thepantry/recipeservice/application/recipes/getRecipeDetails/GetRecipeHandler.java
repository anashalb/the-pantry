package com.thepantry.recipeservice.application.recipes.getRecipeDetails;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IngredientSummary;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import com.thepantry.recipeservice.domains.Quantity;
import com.thepantry.recipeservice.domains.UnitConverter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class GetRecipeHandler {

    private final IRecipeRepository recipeRepository;
    private final IIngredientLookup ingredientLookup;

    private final UnitConverter unitConverter;

    public GetRecipeHandler(
            IRecipeRepository recipeRepository,
            IIngredientLookup ingredientLookup,
            IUnitConfiguration unitConfiguration) {
        this.recipeRepository = recipeRepository;
        this.ingredientLookup = ingredientLookup;
        this.unitConverter = new UnitConverter(unitConfiguration);
    }

    public RecipeDetailsDto handle(GetRecipeDto getRecipeDto) throws RecipeNotFoundException {
        RecipeDetailsDto recipe = recipeRepository.getRecipeDetailsByRecipeId(getRecipeDto.getRecipeId())
                .orElseThrow(() -> new RecipeNotFoundException(getRecipeDto.getRecipeId()));

        List<UUID> ingredientIds = recipe.getIngredients().stream()
                .map(RecipeIngredientDto::getIngredientId)
                .toList();

        Map<UUID, IngredientSummary> ingredientsByIds = ingredientLookup.findByIds(ingredientIds);

        List<RecipeIngredientDto> enrichedIngredients = recipe.getIngredients().stream()
                .map(i -> {
                    Quantity quantity = quantityFor(i, getRecipeDto.getUnitSystem());
                    return new RecipeIngredientDto(
                            i.getIngredientId(),
                            ingredientsByIds.getOrDefault(i.getIngredientId(), new IngredientSummary(i.getIngredientId(), "Unknown")).getName(),
                            i.getPreparationMethod(),
                            quantity.amount(),
                            quantity.unit()
                    );
                })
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

    private Quantity quantityFor(RecipeIngredientDto ingredient, UnitSystem unitSystem) {
        if (unitSystem == null) {
            return new Quantity(ingredient.getQuantity(), ingredient.getMeasurementUnit());
        }
        return unitConverter.toSystem(ingredient.getQuantity(), ingredient.getMeasurementUnit(), unitSystem);
    }
}
