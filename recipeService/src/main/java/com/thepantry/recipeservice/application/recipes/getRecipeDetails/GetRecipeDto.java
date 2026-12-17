package com.thepantry.recipeservice.application.recipes.getRecipeDetails;

import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import lombok.Getter;

import java.util.UUID;

@Getter
public class GetRecipeDto {

    private final UUID recipeId;

    /** The measurement system to show ingredient quantities in; null keeps them as written. */
    private final UnitSystem unitSystem;

    /** The number of servings to scale ingredient quantities to; null keeps the recipe's own. */
    private final Short servings;

    public GetRecipeDto(UUID recipeId) {
        this(recipeId, null, null);
    }

    public GetRecipeDto(UUID recipeId, UnitSystem unitSystem, Short servings) {
        this.recipeId = recipeId;
        this.unitSystem = unitSystem;
        this.servings = servings;
    }
}
