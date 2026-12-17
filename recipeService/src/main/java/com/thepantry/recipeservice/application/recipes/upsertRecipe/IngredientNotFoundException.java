package com.thepantry.recipeservice.application.recipes.upsertRecipe;

import java.util.List;
import java.util.UUID;

public class IngredientNotFoundException extends RuntimeException {

    public IngredientNotFoundException(List<UUID> missingIds) {
        super("Ingredients not found: " + missingIds);
    }
}
