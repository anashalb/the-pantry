package com.thepantry.recipeservice.infrastructure.recipes;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.RecipeDetailsDto;
import com.thepantry.recipeservice.domains.Ingredient;
import com.thepantry.recipeservice.domains.IngredientId;
import com.thepantry.recipeservice.domains.MeasurementUnit;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.domains.RecipeIngredient;
import com.thepantry.recipeservice.domains.RecipeStep;
import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs the repository against a real Postgres whose schema is built by the Flyway migrations.
 */
@SpringBootTest
@ActiveProfiles("test")
class RecipeRepositoryIntegrationTests {

    private final UnitConfiguration unitConfiguration = new UnitConfiguration();

    @Autowired
    private IRecipeRepository recipeRepository;

    @Autowired
    private IIngredientRepository ingredientRepository;

    @Autowired
    private IIngredientLookup ingredientLookup;

    @Autowired
    private IRecipeCrudRepository recipeCrudRepository;

    /** Stores a uniquely named ingredient and returns its id. */
    private UUID existingIngredient() {
        return ingredientRepository.saveIfAbsent(
                Ingredient.create("ingredient " + UUID.randomUUID(), "g", unitConfiguration));
    }

    private Recipe newRecipe(String name, UUID ingredientId) {
        return Recipe.create(
                name,
                "A recipe used by the integration tests",
                Duration.ofMinutes(30),
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                (short) 4,
                List.of(RecipeIngredient.of(
                        new Ingredient(new IngredientId(ingredientId)),
                        "Diced",
                        250,
                        MeasurementUnit.of("g", unitConfiguration))),
                List.of(RecipeStep.of("First step"), RecipeStep.of("Second step")),
                unitConfiguration);
    }

    @Test
    void createRecipe_ShouldPersistRecipeWithIngredientsAndStepsInOrder() {
        UUID ingredientId = existingIngredient();
        UUID recipeId = recipeRepository.createRecipe(newRecipe("Stored Recipe", ingredientId));

        Optional<RecipeDetailsDto> stored = recipeRepository.getRecipeDetailsByRecipeId(recipeId);

        assertTrue(stored.isPresent());
        assertEquals("Stored Recipe", stored.get().getName());
        assertEquals(30L, stored.get().getCookingTimeMinutes());
        assertEquals((short) 4, stored.get().getServings());
        assertEquals(1, stored.get().getIngredients().size());
        assertEquals(ingredientId, stored.get().getIngredients().getFirst().getIngredientId());
        assertEquals(250, stored.get().getIngredients().getFirst().getQuantity());
        assertEquals("g", stored.get().getIngredients().getFirst().getMeasurementUnit());
        assertEquals(
                List.of("First step", "Second step"),
                stored.get().getSteps().stream().map(step -> step.getInstructions()).toList());
    }

    @Test
    void updateRecipe_ShouldReplaceIngredientsAndSteps() {
        UUID recipeId = recipeRepository.createRecipe(newRecipe("Before Update", existingIngredient()));

        UUID newIngredientId = existingIngredient();
        Recipe updated = Recipe.update(
                recipeId,
                "After Update",
                "An updated description",
                Duration.ofMinutes(10),
                Duration.ofMinutes(5),
                Duration.ofMinutes(15),
                (short) 2,
                List.of(RecipeIngredient.of(
                        new Ingredient(new IngredientId(newIngredientId)),
                        "",
                        2,
                        MeasurementUnit.of("cup", unitConfiguration))),
                List.of(RecipeStep.of("Only step")));

        assertEquals(Optional.of(recipeId), recipeRepository.updateRecipe(updated));

        RecipeDetailsDto stored = recipeRepository.getRecipeDetailsByRecipeId(recipeId).orElseThrow();
        assertEquals("After Update", stored.getName());
        assertEquals((short) 2, stored.getServings());
        assertEquals(1, stored.getIngredients().size());
        assertEquals(newIngredientId, stored.getIngredients().getFirst().getIngredientId());
        assertEquals("cup", stored.getIngredients().getFirst().getMeasurementUnit());
        assertEquals(1, stored.getSteps().size());
        assertEquals("Only step", stored.getSteps().getFirst().getInstructions());
    }

    @Test
    void updateRecipe_ShouldReturnEmpty_WhenRecipeDoesNotExist() {
        Recipe missing = Recipe.update(
                UUID.randomUUID(), "Missing Recipe", "Not stored anywhere",
                Duration.ofMinutes(10), Duration.ofMinutes(5), Duration.ofMinutes(15), (short) 2,
                List.of(), List.of());

        assertTrue(recipeRepository.updateRecipe(missing).isEmpty());
    }

    @Test
    void deleteRecipe_ShouldRemoveRecipeAndItsChildren() {
        UUID recipeId = recipeRepository.createRecipe(newRecipe("To Delete", existingIngredient()));

        assertTrue(recipeRepository.deleteRecipe(recipeId));

        assertTrue(recipeRepository.getRecipeDetailsByRecipeId(recipeId).isEmpty());
        assertFalse(recipeRepository.deleteRecipe(recipeId));
    }

    @Test
    void createRecipe_ShouldSaveNothing_WhenAnIngredientDoesNotExist() {
        long recipesBefore = recipeCrudRepository.count();
        Recipe recipe = newRecipe("Uses A Missing Ingredient", UUID.randomUUID());

        assertThrows(DataIntegrityViolationException.class, () -> recipeRepository.createRecipe(recipe));

        // The recipe row was inserted before the ingredient row failed; it must have been rolled back
        assertEquals(recipesBefore, recipeCrudRepository.count());
        assertTrue(recipeRepository.getRecipeDetailsByRecipeId(recipe.getRecipeId().getValue()).isEmpty());
    }

    @Test
    void saveIfAbsent_ShouldKeepTheFirstIngredient_WhenSavedAgain() {
        String name = "ingredient " + UUID.randomUUID();
        UUID first = ingredientRepository.saveIfAbsent(Ingredient.create(name, "g", unitConfiguration));
        UUID second = ingredientRepository.saveIfAbsent(Ingredient.create(name.toUpperCase(), "kg", unitConfiguration));

        assertEquals(first, second);
        assertEquals(name, ingredientLookup.findByIds(List.of(first)).get(first).getName());
    }
}
