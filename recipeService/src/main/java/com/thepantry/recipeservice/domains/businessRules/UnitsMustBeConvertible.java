package com.thepantry.recipeservice.domains.businessRules;

import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitInfo;
import com.thepantry.recipeservice.domains.common.IBusinessRule;

/**
 * Two units can be converted only when both are known and measure the same thing.
 * Count units (piece, pinch, ...) have no fixed size, so they convert only to themselves.
 */
public class UnitsMustBeConvertible implements IBusinessRule {

    private final String fromUnit;
    private final String toUnit;
    private final IUnitConfiguration unitConfiguration;

    public UnitsMustBeConvertible(String fromUnit, String toUnit, IUnitConfiguration unitConfiguration) {
        this.fromUnit = fromUnit;
        this.toUnit = toUnit;
        this.unitConfiguration = unitConfiguration;
    }

    @Override
    public boolean isBroken() {
        UnitInfo from = unitConfiguration.getUnitInfo(fromUnit);
        UnitInfo to = unitConfiguration.getUnitInfo(toUnit);

        if (from == null || to == null) {
            return true;
        }
        if (from.shortName().equals(to.shortName())) {
            return false;
        }
        return from.type() != to.type() || !from.isConvertible() || !to.isConvertible();
    }

    @Override
    public String getCode() {
        return "UNITS_NOT_CONVERTIBLE";
    }

    @Override
    public String getMessage() {
        return "Cannot convert " + fromUnit + " to " + toUnit;
    }
}
