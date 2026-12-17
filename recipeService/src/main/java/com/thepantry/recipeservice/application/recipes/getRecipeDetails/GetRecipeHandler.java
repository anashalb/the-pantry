package com.thepantry.recipeservice.application.recipes.getRecipeDetails;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IngredientSummary;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.domains.Quantity;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.domains.RecipeIngredient;
import com.thepantry.recipeservice.domains.UnitConverter;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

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

    public RecipeDetailsDto handle(GetRecipeDto getRecipeDto) throws RecipeNotFoundException, BusinessRuleException {
        Recipe stored = recipeRepository.getRecipe(getRecipeDto.getRecipeId())
                .orElseThrow(() -> new RecipeNotFoundException(getRecipeDto.getRecipeId()));

        boolean scaled = getRecipeDto.getServings() != null;
        Recipe recipe = scaled ? stored.scaledTo(getRecipeDto.getServings()) : stored;

        List<UUID> ingredientIds = recipe.getIngredients().stream()
                .map(i -> i.getIngredient().getId().getValue())
                .toList();

        Map<UUID, IngredientSummary> ingredientsByIds = ingredientLookup.findByIds(ingredientIds);

        List<RecipeIngredientDto> ingredients = recipe.getIngredients().stream()
                .map(i -> {
                    UUID ingredientId = i.getIngredient().getId().getValue();
                    Quantity quantity = quantityToShow(i, getRecipeDto, scaled);
                    return new RecipeIngredientDto(
                            ingredientId,
                            ingredientsByIds.get(ingredientId).getName(),
                            i.getPreparationMethod(),
                            quantity.amount(),
                            quantity.unit());
                })
                .toList();

        // Steps are numbered from 1 in the order they are performed
        List<RecipeStepDto> steps = IntStream.range(0, recipe.getSteps().size())
                .mapToObj(i -> new RecipeStepDto(i + 1, recipe.getSteps().get(i).getInstructions()))
                .toList();

        return new RecipeDetailsDto(
                recipe.getRecipeId().getValue(),
                recipe.getName(),
                recipe.getDescription(),
                toMinutes(recipe.getCookingTimeMinutes()),
                toMinutes(recipe.getPreparationTimeMinutes()),
                toMinutes(recipe.getReadyInTimeMinutes()),
                recipe.getServings(),
                ingredients,
                steps,
                recipe.getCreatedBy() == null ? null : recipe.getCreatedBy().getValue()
        );
    }

    private Quantity quantityToShow(RecipeIngredient ingredient, GetRecipeDto request, boolean scaled) {
        Quantity quantity = new Quantity(ingredient.getQuantity(), ingredient.getMeasurementUnit().getName());

        if (request.getUnitSystem() != null) {
            quantity = unitConverter.toSystem(quantity.amount(), quantity.unit(), request.getUnitSystem());
        }

        // Quantities are returned exactly as written unless they were calculated
        return scaled ? quantity.roundedForDisplay() : quantity;
    }

    private static Long toMinutes(Duration duration) {
        return duration == null ? null : duration.toMinutes();
    }
}
