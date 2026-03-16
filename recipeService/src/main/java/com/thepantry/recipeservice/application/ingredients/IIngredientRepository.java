package com.thepantry.recipeservice.application.ingredients;

import com.thepantry.recipeservice.domains.Ingredient;

import java.util.UUID;

public interface IIngredientRepository {

    UUID createIngredient(Ingredient ingredient);
}
