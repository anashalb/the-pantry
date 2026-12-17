package com.thepantry.recipeservice.domains.common;


public interface IBusinessRule {

    boolean isBroken();

    /**
     * A stable, machine-readable identifier for this rule, e.g. {@code RECIPE_NAME_TOO_SHORT}.
     * Clients branch on it, so it must not change once published.
     */
    String getCode();

    String getMessage();
}
