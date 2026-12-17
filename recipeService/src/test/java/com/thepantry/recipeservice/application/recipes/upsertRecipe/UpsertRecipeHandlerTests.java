package com.thepantry.recipeservice.application.recipes.upsertRecipe;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IngredientSummary;
import com.thepantry.recipeservice.application.recipes.RecipeRequest;
import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.RecipeIngredientRequest;
import com.thepantry.recipeservice.application.recipes.RecipeStepRequest;
import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.RecipeNotFoundException;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.application.recipes.RecipeAccessDeniedException;
import com.thepantry.recipeservice.domains.RecipeId;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UpsertRecipeHandlerTests {

    private final IUnitConfiguration unitConfiguration = new UnitConfiguration();
    private UpsertRecipeHandler upsertRecipeHandler;
    @Mock
    private IRecipeRepository recipeRepository;
    @Mock
    private IIngredientLookup ingredientLookup;
    private RecipeRequest recipeRequest;
    private final UserId userId = new UserId(UUID.randomUUID());

    @BeforeEach
    void setUp() {
        this.upsertRecipeHandler = new UpsertRecipeHandler(recipeRepository, unitConfiguration, ingredientLookup);

        lenient().when(ingredientLookup.findByIds(anyList())).thenAnswer(invocation -> {
            List<UUID> ids = invocation.getArgument(0);
            return ids.stream().collect(Collectors.toMap(id -> id, id -> new IngredientSummary(id, "Test Ingredient")));
        });

        recipeRequest = new RecipeRequest(
                "Test Recipe",
                "This is a test description",
                30L,
                15L,
                45L,
                (short) 4,
                List.of(new RecipeIngredientRequest(
                        UUID.randomUUID(),
                        10.0,
                        "kg",
                        "Grated"
                )),
                List.of(new RecipeStepRequest(
                        "Boil for new minutes"
                ))
        );
    }

    @Test
    void testHandle_ShouldInvokeCreate_WhenRecipeIdIsNull() throws BusinessRuleException, IngredientNotFoundException {
        UUID expectedId = UUID.randomUUID();
        when(recipeRepository.createRecipe(any(Recipe.class))).thenReturn(expectedId);

        UpsertRecipeDto result = upsertRecipeHandler.handle(recipeRequest, null, userId);

        assertNotNull(result);
        assertNotNull(result.recipeId());

        verify(recipeRepository, times(1)).createRecipe(argThat(recipe -> userId.equals(recipe.getCreatedBy())));
    }

    @Test
    void testHandle_ShouldThrowException_WhenBusinessRuleFails() {
        RecipeRequest invalidRequest = new RecipeRequest(
                "",
                "Test description",
                30L,
                15L,
                45L,
                (short) 4,
                List.of(new RecipeIngredientRequest(
                        UUID.randomUUID(),
                        10.0,
                        "kg",
                        "Grated"
                )),
                List.of(new RecipeStepRequest(
                        "Boil for new minutes"
                ))
        );

        assertThrows(BusinessRuleException.class, () -> upsertRecipeHandler.handle(invalidRequest, null, userId));

        verify(recipeRepository, never()).createRecipe(any(Recipe.class));
    }

    private Recipe storedRecipe(UUID recipeId) {
        return Recipe.reconstitute(
                new RecipeId(recipeId), userId, "Stored Recipe", "The recipe before the update",
                Duration.ofMinutes(5), Duration.ofMinutes(5), Duration.ofMinutes(10), (short) 1,
                List.of(), List.of());
    }

    @Test
    void testHandle_ShouldUpdateTheStoredRecipe_WhenRecipeIdIsNotNull() {
        UUID recipeId = UUID.randomUUID();
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(storedRecipe(recipeId)));
        when(recipeRepository.updateRecipe(any(Recipe.class))).thenAnswer(invocation -> {
            Recipe saved = invocation.getArgument(0);
            assertEquals(recipeId, saved.getRecipeId().getValue());
            assertEquals("Test Recipe", saved.getName());
            assertEquals((short) 4, saved.getServings());
            assertEquals(1, saved.getIngredients().size());
            assertEquals(1, saved.getSteps().size());
            return Optional.of(recipeId);
        });

        UpsertRecipeDto result = upsertRecipeHandler.handle(recipeRequest, recipeId, userId);

        assertEquals(recipeId, result.recipeId());
        verify(recipeRepository, times(1)).updateRecipe(any(Recipe.class));
        verify(recipeRepository, never()).createRecipe(any(Recipe.class));
    }

    @Test
    void testHandle_ShouldThrowRecipeNotFound_WhenRecipeDoesNotExist() {
        UUID recipeId = UUID.randomUUID();
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.empty());

        assertThrows(RecipeNotFoundException.class, () -> upsertRecipeHandler.handle(recipeRequest, recipeId, userId));

        verify(recipeRepository, never()).updateRecipe(any(Recipe.class));
    }

    @Test
    void testHandle_ShouldThrowRecipeNotFound_WhenRecipeIsDeletedBeforeItIsSaved() {
        UUID recipeId = UUID.randomUUID();
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(storedRecipe(recipeId)));
        when(recipeRepository.updateRecipe(any(Recipe.class))).thenReturn(Optional.empty());

        assertThrows(RecipeNotFoundException.class, () -> upsertRecipeHandler.handle(recipeRequest, recipeId, userId));
    }

    @Test
    void testHandle_ShouldNotSave_WhenTheUpdateBreaksARule() {
        UUID recipeId = UUID.randomUUID();
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(storedRecipe(recipeId)));
        RecipeRequest invalidRequest = new RecipeRequest(
                "ab", "Test description", 30L, 15L, 45L, (short) 4, List.of(), List.of());

        assertThrows(BusinessRuleException.class, () -> upsertRecipeHandler.handle(invalidRequest, recipeId, userId));

        verify(recipeRepository, never()).updateRecipe(any(Recipe.class));
    }

    @Test
    void testHandle_ShouldRefuseTheUpdate_WhenTheRecipeBelongsToSomeoneElse() {
        UUID recipeId = UUID.randomUUID();
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(storedRecipe(recipeId)));
        UserId someoneElse = new UserId(UUID.randomUUID());

        assertThrows(RecipeAccessDeniedException.class,
                () -> upsertRecipeHandler.handle(recipeRequest, recipeId, someoneElse));

        verify(recipeRepository, never()).updateRecipe(any(Recipe.class));
    }
}
