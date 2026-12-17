package com.thepantry.recipeservice.domains.businessRules;

import com.thepantry.recipeservice.domains.common.IBusinessRule;

/**
 * Scaling multiplies quantities by target servings / current servings, so a recipe
 * that does not say how many it serves cannot be scaled.
 */
public class RecipeMustHaveServingsToBeScaled implements IBusinessRule {

    private final Short servings;

    public RecipeMustHaveServingsToBeScaled(Short servings) {
        this.servings = servings;
    }

    @Override
    public boolean isBroken() {
        return servings == null || servings < 1;
    }

    @Override
    public String getCode() {
        return "RECIPE_SERVINGS_UNKNOWN";
    }

    @Override
    public String getMessage() {
        return "A recipe without a number of servings cannot be scaled";
    }
}
