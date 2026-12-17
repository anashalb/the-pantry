package com.thepantry.recipeservice.infrastructure.recipes;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.getRecipesCreatedByUser.PaginatedResult;
import com.thepantry.recipeservice.application.recipes.getRecipesCreatedByUser.UserRecipeDto;
import com.thepantry.recipeservice.domains.Ingredient;
import com.thepantry.recipeservice.domains.IngredientId;
import com.thepantry.recipeservice.domains.MeasurementUnit;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.domains.RecipeIngredient;
import com.thepantry.recipeservice.domains.RecipeStep;
import com.thepantry.recipeservice.domains.UserId;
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

    private RecipeIngredient ingredient(UUID ingredientId, String preparation, double quantity, String unit) {
        return RecipeIngredient.of(
                new Ingredient(new IngredientId(ingredientId)),
                preparation,
                quantity,
                MeasurementUnit.of(unit, unitConfiguration));
    }

    private Recipe newRecipe(String name, UUID ingredientId, UserId createdBy) {
        return Recipe.create(
                name,
                "A recipe used by the integration tests",
                Duration.ofMinutes(30),
                Duration.ofMinutes(15),
                Duration.ofMinutes(45),
                (short) 4,
                List.of(ingredient(ingredientId, "Diced", 250, "g")),
                List.of(RecipeStep.of("First step"), RecipeStep.of("Second step")),
                createdBy);
    }

    private Recipe newRecipe(String name, UUID ingredientId) {
        return newRecipe(name, ingredientId, null);
    }

    @Test
    void createRecipe_ShouldPersistRecipeWithIngredientsAndStepsInOrder() {
        UUID ingredientId = existingIngredient();
        UserId creator = new UserId(UUID.randomUUID());
        UUID recipeId = recipeRepository.createRecipe(newRecipe("Stored Recipe", ingredientId, creator));

        Recipe stored = recipeRepository.getRecipe(recipeId).orElseThrow();

        assertEquals(recipeId, stored.getRecipeId().getValue());
        assertEquals(creator, stored.getCreatedBy());
        assertEquals("Stored Recipe", stored.getName());
        assertEquals("A recipe used by the integration tests", stored.getDescription());
        assertEquals(Duration.ofMinutes(30), stored.getCookingTimeMinutes());
        assertEquals(Duration.ofMinutes(15), stored.getPreparationTimeMinutes());
        assertEquals(Duration.ofMinutes(45), stored.getReadyInTimeMinutes());
        assertEquals((short) 4, stored.getServings());
        assertEquals(1, stored.getIngredients().size());
        assertEquals(ingredientId, stored.getIngredients().getFirst().getIngredient().getId().getValue());
        assertEquals("Diced", stored.getIngredients().getFirst().getPreparationMethod());
        assertEquals(250, stored.getIngredients().getFirst().getQuantity());
        assertEquals("g", stored.getIngredients().getFirst().getMeasurementUnit().getName());
        assertEquals(
                List.of("First step", "Second step"),
                stored.getSteps().stream().map(RecipeStep::getInstructions).toList());
    }

    @Test
    void getRecipe_ShouldReturnEmpty_WhenRecipeDoesNotExist() {
        assertTrue(recipeRepository.getRecipe(UUID.randomUUID()).isEmpty());
    }

    @Test
    void updateRecipe_ShouldReplaceDetailsIngredientsAndStepsButKeepTheCreator() {
        UserId creator = new UserId(UUID.randomUUID());
        UUID recipeId = recipeRepository.createRecipe(newRecipe("Before Update", existingIngredient(), creator));
        UUID newIngredientId = existingIngredient();

        Recipe recipe = recipeRepository.getRecipe(recipeId).orElseThrow();
        recipe.update(
                "After Update",
                "An updated description",
                Duration.ofMinutes(10),
                Duration.ofMinutes(5),
                Duration.ofMinutes(15),
                (short) 2,
                List.of(ingredient(newIngredientId, "", 2, "cup")),
                List.of(RecipeStep.of("Only step")));

        assertEquals(Optional.of(recipeId), recipeRepository.updateRecipe(recipe));

        Recipe stored = recipeRepository.getRecipe(recipeId).orElseThrow();
        assertEquals("After Update", stored.getName());
        assertEquals(creator, stored.getCreatedBy());
        assertEquals((short) 2, stored.getServings());
        assertEquals(1, stored.getIngredients().size());
        assertEquals(newIngredientId, stored.getIngredients().getFirst().getIngredient().getId().getValue());
        assertEquals("cup", stored.getIngredients().getFirst().getMeasurementUnit().getName());
        assertEquals(1, stored.getSteps().size());
        assertEquals("Only step", stored.getSteps().getFirst().getInstructions());
    }

    @Test
    void updateRecipe_ShouldReturnEmpty_WhenRecipeDoesNotExist() {
        Recipe neverStored = newRecipe("Missing Recipe", existingIngredient());

        assertTrue(recipeRepository.updateRecipe(neverStored).isEmpty());
    }

    @Test
    void deleteRecipe_ShouldRemoveRecipeAndItsChildren() {
        UUID recipeId = recipeRepository.createRecipe(newRecipe("To Delete", existingIngredient()));

        assertTrue(recipeRepository.deleteRecipe(recipeId));

        assertTrue(recipeRepository.getRecipe(recipeId).isEmpty());
        assertFalse(recipeRepository.deleteRecipe(recipeId));
    }

    @Test
    void getRecipesCreatedByUserId_ShouldReturnOnlyThatUsersRecipesInPages() {
        UserId user = new UserId(UUID.randomUUID());
        UserId someoneElse = new UserId(UUID.randomUUID());
        UUID ingredientId = existingIngredient();
        recipeRepository.createRecipe(newRecipe("First Of Mine", ingredientId, user));
        recipeRepository.createRecipe(newRecipe("Second Of Mine", ingredientId, user));
        recipeRepository.createRecipe(newRecipe("Third Of Mine", ingredientId, user));
        recipeRepository.createRecipe(newRecipe("Not Mine", ingredientId, someoneElse));

        PaginatedResult<UserRecipeDto> firstPage =
                recipeRepository.getRecipesCreatedByUserId(user.getValue(), 0, 2, "createdAt");
        PaginatedResult<UserRecipeDto> secondPage =
                recipeRepository.getRecipesCreatedByUserId(user.getValue(), 1, 2, "createdAt");

        assertEquals(3, firstPage.getTotal());
        assertEquals(2, firstPage.getCount());
        assertEquals(1, secondPage.getCount());
        List<String> names = new java.util.ArrayList<>();
        firstPage.getItems().forEach(item -> names.add(item.getName()));
        secondPage.getItems().forEach(item -> names.add(item.getName()));
        assertEquals(3, names.stream().distinct().count());
        assertFalse(names.contains("Not Mine"));
        assertEquals((short) 4, firstPage.getItems().getFirst().getServings());
        assertEquals(45L, firstPage.getItems().getFirst().getReadyInTimeMinutes());
    }

    @Test
    void createRecipe_ShouldSaveNothing_WhenAnIngredientDoesNotExist() {
        long recipesBefore = recipeCrudRepository.count();
        Recipe recipe = newRecipe("Uses A Missing Ingredient", UUID.randomUUID());

        assertThrows(DataIntegrityViolationException.class, () -> recipeRepository.createRecipe(recipe));

        // The recipe row was inserted before the ingredient row failed; it must have been rolled back
        assertEquals(recipesBefore, recipeCrudRepository.count());
        assertTrue(recipeRepository.getRecipe(recipe.getRecipeId().getValue()).isEmpty());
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
