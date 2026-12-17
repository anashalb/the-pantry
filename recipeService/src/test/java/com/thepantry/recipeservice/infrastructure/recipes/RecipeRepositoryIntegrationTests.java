package com.thepantry.recipeservice.infrastructure.recipes;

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
        UUID ingredientId = UUID.randomUUID();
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
        UUID recipeId = recipeRepository.createRecipe(newRecipe("Before Update", UUID.randomUUID()));

        UUID newIngredientId = UUID.randomUUID();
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
        UUID recipeId = recipeRepository.createRecipe(newRecipe("To Delete", UUID.randomUUID()));

        assertTrue(recipeRepository.deleteRecipe(recipeId));

        assertTrue(recipeRepository.getRecipeDetailsByRecipeId(recipeId).isEmpty());
        assertFalse(recipeRepository.deleteRecipe(recipeId));
    }
}
