package com.thepantry.recipeservice.application.recipes.importRecipeFromUrl;

public interface IRecipeExtractor {
    ExtractedRecipeData extract(String url) throws RecipeExtractionException;
}
