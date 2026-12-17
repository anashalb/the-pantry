package com.thepantry.recipeservice.application.recipes.getRecipeDetails;

import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import lombok.Getter;

import java.util.UUID;

@Getter
public class GetRecipeDto {

    private final UUID recipeId;

    /** The measurement system to show ingredient quantities in; null keeps them as written. */
    private final UnitSystem unitSystem;

    public GetRecipeDto(UUID recipeId) {
        this(recipeId, null);
    }

    public GetRecipeDto(UUID recipeId, UnitSystem unitSystem) {
        this.recipeId = recipeId;
        this.unitSystem = unitSystem;
    }
}
