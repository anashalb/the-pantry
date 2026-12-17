package com.thepantry.recipeservice.application.recipes.getRecipeDetails;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IngredientSummary;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.domains.Ingredient;
import com.thepantry.recipeservice.domains.IngredientId;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import com.thepantry.recipeservice.domains.MeasurementUnit;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.domains.RecipeId;
import com.thepantry.recipeservice.domains.RecipeIngredient;
import com.thepantry.recipeservice.domains.RecipeStep;
import com.thepantry.recipeservice.domains.UserId;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GetRecipeHandlerTests {

    private GetRecipeHandler getRecipeHandler;

    @Mock
    private IRecipeRepository recipeRepository;

    @Mock
    private IIngredientLookup ingredientLookup;

    private UUID recipeId;
    private UUID flourId;
    private Recipe recipe;
    private final UserId creator = new UserId(UUID.randomUUID());

    private static RecipeIngredient ingredient(UUID id, String preparation, double quantity, String unit) {
        return RecipeIngredient.reconstitute(
                new Ingredient(new IngredientId(id)), preparation, quantity, MeasurementUnit.reconstitute(unit));
    }

    @BeforeEach
    void setUp() {
        getRecipeHandler = new GetRecipeHandler(recipeRepository, ingredientLookup, new UnitConfiguration());

        lenient().when(ingredientLookup.findByIds(anyList())).thenAnswer(invocation -> {
            List<UUID> ids = invocation.getArgument(0);
            return ids.stream().distinct()
                    .collect(Collectors.toMap(id -> id, id -> new IngredientSummary(id, "Ingredient " + id)));
        });

        recipeId = UUID.randomUUID();
        flourId = UUID.randomUUID();

        recipe = Recipe.reconstitute(
                new RecipeId(recipeId),
                creator,
                "Test Recipe",
                "Delicious test recipe",
                Duration.ofMinutes(30),
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                (short) 4,
                List.of(
                        ingredient(flourId, "Sifted", 2.0, "cup"),
                        ingredient(UUID.randomUUID(), "Cubed", 500.0, "g"),
                        ingredient(UUID.randomUUID(), "Beaten", 3.0, "piece")),
                List.of(RecipeStep.reconstitute("Mix all ingredients together."), RecipeStep.reconstitute("Bake.")));

        lenient().when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(recipe));
    }

    @Test
    void handle_ShouldReturnRecipeAsWritten_WhenNoOptionsAreGiven() {
        RecipeDetailsDto result = getRecipeHandler.handle(new GetRecipeDto(recipeId));

        assertEquals(recipeId, result.getRecipeId());
        assertEquals("Test Recipe", result.getName());
        assertEquals("Delicious test recipe", result.getDescription());
        assertEquals(30, result.getCookingTimeMinutes());
        assertEquals(15, result.getPreparationTimeMinutes());
        assertEquals(45, result.getReadyInTimeMinutes());
        assertEquals((short) 4, result.getServings());
        assertEquals(creator.getValue(), result.getCreatedBy());

        RecipeIngredientDto flour = result.getIngredients().getFirst();
        assertEquals(3, result.getIngredients().size());
        assertEquals(flourId, flour.getIngredientId());
        assertEquals("Ingredient " + flourId, flour.getIngredientName());
        assertEquals("Sifted", flour.getPreparationMethod());
        assertEquals(2.0, flour.getQuantity());
        assertEquals("cup", flour.getMeasurementUnit());

        verify(recipeRepository, times(1)).getRecipe(recipeId);
    }

    @Test
    void handle_ShouldNumberStepsFromOneInOrder() {
        List<RecipeStepDto> steps = getRecipeHandler.handle(new GetRecipeDto(recipeId)).getSteps();

        assertEquals(2, steps.size());
        assertEquals(1, steps.get(0).getStepNumber());
        assertEquals("Mix all ingredients together.", steps.get(0).getInstructions());
        assertEquals(2, steps.get(1).getStepNumber());
        assertEquals("Bake.", steps.get(1).getInstructions());
    }

    @Test
    void handle_ShouldConvertIngredientQuantities_WhenUnitSystemIsRequested() {
        List<RecipeIngredientDto> metric =
                getRecipeHandler.handle(new GetRecipeDto(recipeId, UnitSystem.METRIC, null)).getIngredients();

        assertEquals(473.0, metric.get(0).getQuantity());
        assertEquals("ml", metric.get(0).getMeasurementUnit());
        assertEquals("Sifted", metric.get(0).getPreparationMethod());
        assertEquals(500.0, metric.get(1).getQuantity());
        assertEquals("g", metric.get(1).getMeasurementUnit());
        assertEquals(3.0, metric.get(2).getQuantity());
        assertEquals("piece", metric.get(2).getMeasurementUnit());

        List<RecipeIngredientDto> imperial =
                getRecipeHandler.handle(new GetRecipeDto(recipeId, UnitSystem.IMPERIAL, null)).getIngredients();

        assertEquals(2.0, imperial.get(0).getQuantity());
        assertEquals("cup", imperial.get(0).getMeasurementUnit());
        assertEquals(1.1, imperial.get(1).getQuantity());
        assertEquals("lb", imperial.get(1).getMeasurementUnit());
    }

    @Test
    void handle_ShouldScaleIngredientQuantities_WhenServingsAreRequested() {
        RecipeDetailsDto result = getRecipeHandler.handle(new GetRecipeDto(recipeId, null, (short) 6));

        assertEquals((short) 6, result.getServings());
        assertEquals(3.0, result.getIngredients().get(0).getQuantity());
        assertEquals("cup", result.getIngredients().get(0).getMeasurementUnit());
        assertEquals(750.0, result.getIngredients().get(1).getQuantity());
        assertEquals(4.5, result.getIngredients().get(2).getQuantity());
    }

    @Test
    void handle_ShouldScaleToServingsThatAreNotAMultipleOfTheOriginal() {
        RecipeDetailsDto forThree = getRecipeHandler.handle(new GetRecipeDto(recipeId, null, (short) 3));

        assertEquals(1.5, forThree.getIngredients().get(0).getQuantity());
        assertEquals(375.0, forThree.getIngredients().get(1).getQuantity());
        assertEquals(2.25, forThree.getIngredients().get(2).getQuantity());

        RecipeDetailsDto forSeven = getRecipeHandler.handle(new GetRecipeDto(recipeId, null, (short) 7));
        assertEquals(5.25, forSeven.getIngredients().get(2).getQuantity());
    }

    @Test
    void handle_ShouldScaleThenConvert_WhenBothAreRequested() {
        // 2 cup scaled to 8 servings is 4 cup, which is 946 ml
        RecipeDetailsDto result =
                getRecipeHandler.handle(new GetRecipeDto(recipeId, UnitSystem.METRIC, (short) 8));

        assertEquals((short) 8, result.getServings());
        assertEquals(946.0, result.getIngredients().get(0).getQuantity());
        assertEquals("ml", result.getIngredients().get(0).getMeasurementUnit());
        assertEquals(1000.0, result.getIngredients().get(1).getQuantity());
        assertEquals("g", result.getIngredients().get(1).getMeasurementUnit());
    }

    @Test
    void handle_ShouldThrowBusinessRuleException_WhenRequestedServingsAreInvalid() {
        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> getRecipeHandler.handle(new GetRecipeDto(recipeId, null, (short) 0)));

        assertEquals("SERVINGS_TOO_FEW", exception.getBrokenRule().getCode());
    }

    @Test
    void handle_ShouldThrowRecipeNotFoundException_WhenRecipeDoesNotExist() {
        UUID missingId = UUID.randomUUID();
        when(recipeRepository.getRecipe(missingId)).thenReturn(Optional.empty());

        RecipeNotFoundException thrown = assertThrows(RecipeNotFoundException.class,
                () -> getRecipeHandler.handle(new GetRecipeDto(missingId)));

        assertEquals(missingId, thrown.getRecipeId());
        verify(recipeRepository, times(1)).getRecipe(missingId);
    }
}
