package com.thepantry.recipeservice.application.recipes.importRecipeFromUrl;

public record ExtractedIngredient(
        String name,
        double quantity,
        String measurementUnit,
        String preparationMethod
) {}
