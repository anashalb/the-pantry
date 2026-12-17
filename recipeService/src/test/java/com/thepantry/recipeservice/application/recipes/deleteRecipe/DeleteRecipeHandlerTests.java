package com.thepantry.recipeservice.application.recipes.deleteRecipe;

import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.RecipeAccessDeniedException;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.domains.RecipeId;
import com.thepantry.recipeservice.domains.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeleteRecipeHandlerTests {

    @InjectMocks
    private DeleteRecipeHandler deleteRecipeHandler;

    @Mock
    private IRecipeRepository recipeRepository;

    private UUID recipeId;
    private UserId owner;

    @BeforeEach
    void setUp() {
        recipeId = UUID.randomUUID();
        owner = new UserId(UUID.randomUUID());
    }

    private Recipe recipeCreatedBy(UserId creator) {
        return Recipe.reconstitute(
                new RecipeId(recipeId), creator, "Stored Recipe", "A stored recipe",
                null, null, null, (short) 2, List.of(), List.of());
    }

    @Test
    void handle_ShouldDeleteRecipe_WhenRequestedByItsCreator() {
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(recipeCreatedBy(owner)));
        when(recipeRepository.deleteRecipe(recipeId)).thenReturn(true);

        assertTrue(deleteRecipeHandler.handle(new DeleteRecipeRequest(recipeId, owner)));

        verify(recipeRepository, times(1)).deleteRecipe(recipeId);
    }

    @Test
    void handle_ShouldReturnFalse_WhenRecipeDoesNotExist() {
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.empty());

        assertFalse(deleteRecipeHandler.handle(new DeleteRecipeRequest(recipeId, owner)));

        verify(recipeRepository, never()).deleteRecipe(any());
    }

    @Test
    void handle_ShouldRefuse_WhenRequestedBySomeoneElse() {
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(recipeCreatedBy(owner)));
        UserId someoneElse = new UserId(UUID.randomUUID());

        assertThrows(RecipeAccessDeniedException.class,
                () -> deleteRecipeHandler.handle(new DeleteRecipeRequest(recipeId, someoneElse)));

        verify(recipeRepository, never()).deleteRecipe(any());
    }

    @Test
    void handle_ShouldRefuse_WhenRecipeHasNoCreator() {
        when(recipeRepository.getRecipe(recipeId)).thenReturn(Optional.of(recipeCreatedBy(null)));

        assertThrows(RecipeAccessDeniedException.class,
                () -> deleteRecipeHandler.handle(new DeleteRecipeRequest(recipeId, owner)));

        verify(recipeRepository, never()).deleteRecipe(any());
    }
}
