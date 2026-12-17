package com.thepantry.recipeservice.application.recipes.importRecipeFromUrl;

import java.util.List;

public record ExtractedRecipeData(
        String name,
        String description,
        long cookingTimeMinutes,
        long preparationTimeMinutes,
        long readyInTimeMinutes,
        short servings,
        List<ExtractedIngredient> ingredients,
        List<String> steps
) {}
