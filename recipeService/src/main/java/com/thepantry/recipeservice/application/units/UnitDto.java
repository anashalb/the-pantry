package com.thepantry.recipeservice.application.units;

/**
 * @param baseUnit     The unit {@code toBaseFactor} is expressed in; null for units that cannot be converted.
 * @param toBaseFactor How many base units make one of this unit; null for units that cannot be converted.
 */
public record UnitDto(
        String shortName,
        String longName,
        String type,
        String system,
        String baseUnit,
        Double toBaseFactor) {
}
