package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RecipeTests {

    private final IUnitConfiguration unitConfiguration = new UnitConfiguration();
    private final UserId creator = new UserId(UUID.randomUUID());

    private RecipeIngredient ingredient(String name, double quantity, String unit) {
        return RecipeIngredient.of(
                new Ingredient(IngredientId.fromName(name)), "", quantity, MeasurementUnit.of(unit, unitConfiguration));
    }

    private Recipe recipeForFour() {
        return Recipe.create(
                "Pancakes",
                "Fluffy breakfast pancakes",
                Duration.ofMinutes(20),
                Duration.ofMinutes(10),
                Duration.ofMinutes(30),
                (short) 4,
                List.of(ingredient("flour", 200, "g"), ingredient("egg", 2, "piece"), ingredient("milk", 1.5, "cup")),
                List.of(RecipeStep.of("Mix everything."), RecipeStep.of("Fry in a hot pan.")),
                creator);
    }

    @Test
    void create_ShouldAssignANewIdAndKeepTheCreator() {
        Recipe first = recipeForFour();
        Recipe second = recipeForFour();

        assertNotEquals(first.getRecipeId(), second.getRecipeId());
        assertEquals(creator, first.getCreatedBy());
        assertEquals("Pancakes", first.getName());
        assertEquals(3, first.getIngredients().size());
        assertEquals(2, first.getSteps().size());
    }

    @Test
    void create_ShouldThrow_WhenARuleIsBroken() {
        BusinessRuleException exception = assertThrows(BusinessRuleException.class, () -> Recipe.create(
                "ab", "Fluffy breakfast pancakes",
                Duration.ofMinutes(20), Duration.ofMinutes(10), Duration.ofMinutes(30), (short) 4,
                List.of(), List.of(), creator));

        assertEquals("RECIPE_NAME_TOO_SHORT", exception.getBrokenRule().getCode());
    }

    @Test
    void update_ShouldReplaceDetailsButKeepIdentityAndCreator() {
        Recipe recipe = recipeForFour();
        RecipeId id = recipe.getRecipeId();

        recipe.update(
                "Crepes",
                "Thin French pancakes",
                Duration.ofMinutes(15),
                Duration.ofMinutes(5),
                Duration.ofMinutes(20),
                (short) 2,
                List.of(ingredient("flour", 100, "g")),
                List.of(RecipeStep.of("Whisk and fry thinly.")));

        assertEquals(id, recipe.getRecipeId());
        assertEquals(creator, recipe.getCreatedBy());
        assertEquals("Crepes", recipe.getName());
        assertEquals("Thin French pancakes", recipe.getDescription());
        assertEquals(Duration.ofMinutes(15), recipe.getCookingTimeMinutes());
        assertEquals((short) 2, recipe.getServings());
        assertEquals(1, recipe.getIngredients().size());
        assertEquals(1, recipe.getSteps().size());
    }

    @Test
    void update_ShouldThrow_WhenARuleIsBroken() {
        Recipe recipe = recipeForFour();

        BusinessRuleException exception = assertThrows(BusinessRuleException.class, () -> recipe.update(
                "Crepes", "Thin French pancakes",
                Duration.ofMinutes(15), Duration.ofMinutes(5), Duration.ofMinutes(20), (short) 0,
                List.of(), List.of()));

        assertEquals("SERVINGS_TOO_FEW", exception.getBrokenRule().getCode());
    }

    @Test
    void scaledTo_ShouldMultiplyEveryQuantityByTheServingsRatio() {
        Recipe scaled = recipeForFour().scaledTo((short) 6);

        assertEquals((short) 6, scaled.getServings());
        assertEquals(300, scaled.getIngredients().get(0).getQuantity(), 1e-9);
        assertEquals(3, scaled.getIngredients().get(1).getQuantity(), 1e-9);
        assertEquals(2.25, scaled.getIngredients().get(2).getQuantity(), 1e-9);
        assertEquals("cup", scaled.getIngredients().get(2).getMeasurementUnit().getName());
    }

    @Test
    void scaledTo_ShouldScaleDown() {
        Recipe scaled = recipeForFour().scaledTo((short) 1);

        assertEquals(50, scaled.getIngredients().get(0).getQuantity(), 1e-9);
        assertEquals(0.5, scaled.getIngredients().get(1).getQuantity(), 1e-9);
    }

    @Test
    void scaledTo_ShouldKeepEverythingElseAndLeaveTheOriginalUntouched() {
        Recipe original = recipeForFour();
        Recipe scaled = original.scaledTo((short) 8);

        assertEquals(original.getRecipeId(), scaled.getRecipeId());
        assertEquals(original.getCreatedBy(), scaled.getCreatedBy());
        assertEquals(original.getName(), scaled.getName());
        assertEquals(original.getCookingTimeMinutes(), scaled.getCookingTimeMinutes());
        assertEquals(original.getSteps().size(), scaled.getSteps().size());

        assertEquals((short) 4, original.getServings());
        assertEquals(200, original.getIngredients().get(0).getQuantity());
    }

    @Test
    void scaledTo_ShouldThrow_WhenTargetServingsIsLessThanOne() {
        BusinessRuleException exception =
                assertThrows(BusinessRuleException.class, () -> recipeForFour().scaledTo((short) 0));

        assertEquals("SERVINGS_TOO_FEW", exception.getBrokenRule().getCode());
    }

    @Test
    void scaledTo_ShouldThrow_WhenTheRecipeDoesNotSayHowManyItServes() {
        Recipe withoutServings = Recipe.reconstitute(
                new RecipeId(), null, "Old Recipe", "Saved before servings existed",
                null, null, null, null,
                List.of(ingredient("flour", 200, "g")), List.of());

        BusinessRuleException exception =
                assertThrows(BusinessRuleException.class, () -> withoutServings.scaledTo((short) 2));

        assertEquals("RECIPE_SERVINGS_UNKNOWN", exception.getBrokenRule().getCode());
    }

    @Test
    void reconstitute_ShouldNotRecheckRules() {
        // A stored recipe must stay readable even if it would not pass today's rules
        Recipe recipe = assertDoesNotThrow(() -> Recipe.reconstitute(
                new RecipeId(), null, "ab", "x", null, null, null, null,
                List.of(RecipeIngredient.reconstitute(
                        new Ingredient(IngredientId.fromName("flour")), null, 0, MeasurementUnit.reconstitute("L"))),
                List.of(RecipeStep.reconstitute("x"))));

        assertEquals("ab", recipe.getName());
        assertNull(recipe.getCreatedBy());
    }

    @Test
    void isOwnedBy_ShouldBeTrueOnlyForTheCreator() {
        Recipe recipe = recipeForFour();
        Recipe withoutCreator = Recipe.reconstitute(
                new RecipeId(), null, "Old Recipe", "Saved before accounts existed",
                null, null, null, null, List.of(), List.of());

        assertTrue(recipe.isOwnedBy(creator));
        assertTrue(recipe.isOwnedBy(new UserId(creator.getValue())));
        assertFalse(recipe.isOwnedBy(new UserId(UUID.randomUUID())));
        assertFalse(recipe.isOwnedBy(null));
        assertFalse(withoutCreator.isOwnedBy(creator));
        assertFalse(withoutCreator.isOwnedBy(null));
    }

    @Test
    void collections_ShouldNotBeModifiableFromOutside() {
        Recipe recipe = recipeForFour();

        assertThrows(UnsupportedOperationException.class, () -> recipe.getIngredients().clear());
        assertThrows(UnsupportedOperationException.class, () -> recipe.getSteps().clear());
    }
}
