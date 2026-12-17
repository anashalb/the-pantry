package com.thepantry.recipeservice.application.recipes.importRecipeFromUrl;

/**
 * The URL given for import is malformed or points somewhere the service must not fetch.
 */
public class InvalidRecipeUrlException extends RuntimeException {

    public InvalidRecipeUrlException(String message) {
        super(message);
    }
}
