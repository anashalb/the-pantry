package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitInfo;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import com.thepantry.recipeservice.domains.businessRules.UnitsMustBeConvertible;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.domains.common.DomainModel;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

/**
 * Domain service that converts quantities between measurement units.
 */
public class UnitConverter extends DomainModel {

    // Converted amounts are for reading in a kitchen, not for further arithmetic
    private static final MathContext DISPLAY_PRECISION = new MathContext(3, RoundingMode.HALF_UP);

    private final IUnitConfiguration unitConfiguration;

    public UnitConverter(IUnitConfiguration unitConfiguration) {
        this.unitConfiguration = unitConfiguration;
    }

    /**
     * Converts an amount from one unit to another without rounding.
     *
     * @throws BusinessRuleException if the units are unknown or measure different things.
     */
    public double convert(double amount, String fromUnit, String toUnit) throws BusinessRuleException {
        checkRule(new UnitsMustBeConvertible(fromUnit, toUnit, unitConfiguration));

        if (fromUnit.equals(toUnit)) {
            return amount;
        }

        UnitInfo from = unitConfiguration.getUnitInfo(fromUnit);
        UnitInfo to = unitConfiguration.getUnitInfo(toUnit);
        return amount * from.toBaseFactor() / to.toBaseFactor();
    }

    /**
     * Expresses a quantity in the given measurement system, choosing the unit a cook would
     * naturally read (e.g. 2 cup becomes 473 ml, 3000 g becomes 6.61 lb) and rounding it for display.
     * Quantities that are already in the target system, use a count unit, or use an unknown
     * unit are returned unchanged.
     */
    public Quantity toSystem(double amount, String unit, UnitSystem targetSystem) {
        UnitInfo from = unitConfiguration.getUnitInfo(unit);
        if (from == null || !from.isConvertible() || from.system() == targetSystem) {
            return new Quantity(amount, unit);
        }

        List<UnitInfo> candidates = unitConfiguration.getAllUnits().stream()
                .filter(candidate -> candidate.system() == targetSystem)
                .filter(candidate -> candidate.type() == from.type())
                .filter(UnitInfo::preferredForDisplay)
                .sorted(Comparator.comparingDouble(UnitInfo::toBaseFactor))
                .toList();

        if (candidates.isEmpty()) {
            return new Quantity(amount, unit);
        }

        double amountInBase = amount * from.toBaseFactor();

        // The largest unit that still gives an amount of at least 1; otherwise the smallest unit
        UnitInfo target = candidates.getFirst();
        for (UnitInfo candidate : candidates) {
            if (amountInBase / candidate.toBaseFactor() >= 1) {
                target = candidate;
            }
        }

        double converted = amountInBase / target.toBaseFactor();
        return new Quantity(roundForDisplay(converted), target.shortName());
    }

    private static double roundForDisplay(double value) {
        return new BigDecimal(value).round(DISPLAY_PRECISION).doubleValue();
    }
}
