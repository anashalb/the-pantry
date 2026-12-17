package com.thepantry.recipeservice.application.ingredients;

import com.thepantry.recipeservice.domains.Ingredient;

import java.util.UUID;

public interface IIngredientRepository {

    /**
     * Stores the ingredient unless one with the same id already exists, in which case the
     * existing ingredient is kept. Safe to call concurrently for the same ingredient.
     *
     * @return The ingredient's id.
     */
    UUID saveIfAbsent(Ingredient ingredient);
}
