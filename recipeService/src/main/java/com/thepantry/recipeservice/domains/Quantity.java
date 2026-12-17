package com.thepantry.recipeservice.domains;

/**
 * An amount expressed in a measurement unit, identified by the unit's short name.
 */
public record Quantity(double amount, String unit) {
}
