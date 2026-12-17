package com.thepantry.recipeservice.application.recipes.deleteRecipe;

import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.RecipeAccessDeniedException;
import com.thepantry.recipeservice.domains.Recipe;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class DeleteRecipeHandler {

    private final IRecipeRepository recipeRepository;

    public DeleteRecipeHandler(IRecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    /**
     * @return true if the recipe was deleted, false if it does not exist.
     * @throws RecipeAccessDeniedException if the recipe was created by someone else.
     */
    public boolean handle(DeleteRecipeRequest deleteRecipeRequest) throws RecipeAccessDeniedException {
        Optional<Recipe> recipe = recipeRepository.getRecipe(deleteRecipeRequest.recipeId());

        if (recipe.isEmpty()) {
            return false;
        }
        if (!recipe.get().isOwnedBy(deleteRecipeRequest.userId())) {
            throw new RecipeAccessDeniedException(deleteRecipeRequest.recipeId());
        }

        return recipeRepository.deleteRecipe(deleteRecipeRequest.recipeId());
    }
}
