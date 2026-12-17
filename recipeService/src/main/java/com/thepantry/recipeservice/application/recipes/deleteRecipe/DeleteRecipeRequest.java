package com.thepantry.recipeservice.application.recipes.deleteRecipe;

import com.thepantry.recipeservice.domains.UserId;

import java.util.UUID;

/**
 * @param userId The signed-in user asking for the deletion.
 */
public record DeleteRecipeRequest(UUID recipeId, UserId userId) {
}
