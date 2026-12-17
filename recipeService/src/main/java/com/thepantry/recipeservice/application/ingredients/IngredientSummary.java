package com.thepantry.recipeservice.application.ingredients;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class IngredientSummary {

    private UUID ingredientId;
    private String name;
}
