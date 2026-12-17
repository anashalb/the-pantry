package com.thepantry.recipeservice.domains.businessRules;

import com.thepantry.recipeservice.domains.common.IBusinessRule;

public class IngredientNameMustBeAtLeastThreeChars implements IBusinessRule {

    private final short MIN_NAME_CHARS_LENGTH = 3;

    private final String name;

    public IngredientNameMustBeAtLeastThreeChars(String name) {
        this.name = name;
    }

    @Override
    public boolean isBroken() {
        // An ingredient is identified by its name, so the name is mandatory
        return name == null || name.trim().length() < MIN_NAME_CHARS_LENGTH;
    }

    @Override
    public String getCode() {
        return "INGREDIENT_NAME_TOO_SHORT";
    }

    @Override
    public String getMessage() {
        return "Ingredient name should be at least three characters long";
    }
}
