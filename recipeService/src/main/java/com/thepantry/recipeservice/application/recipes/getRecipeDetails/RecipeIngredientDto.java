package com.thepantry.recipeservice.application.recipes.getRecipeDetails;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class RecipeIngredientDto {

    private UUID ingredientId;
    private String ingredientName;
    private String preparationMethod;
    private double quantity;
    private String measurementUnit;
}
