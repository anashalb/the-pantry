package com.thepantry.recipeservice.application.recipes;

import java.util.UUID;

/**
 * The signed-in user tried to change a recipe they did not create.
 */
public class RecipeAccessDeniedException extends RuntimeException {

    public RecipeAccessDeniedException(UUID recipeId) {
        super("You can only change recipes you created (recipe " + recipeId + ")");
    }
}
