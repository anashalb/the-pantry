package com.thepantry.recipeservice.domains;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * An amount expressed in a measurement unit, identified by the unit's short name.
 */
public record Quantity(double amount, String unit) {

    // Three significant digits: precise enough to cook from, short enough to read
    private static final MathContext DISPLAY_PRECISION = new MathContext(3, RoundingMode.HALF_UP);

    /**
     * Rounds a calculated amount (a conversion or a scaled quantity) for reading in a kitchen.
     * Not for amounts that will be used in further arithmetic.
     */
    public Quantity roundedForDisplay() {
        return new Quantity(new BigDecimal(amount).round(DISPLAY_PRECISION).doubleValue(), unit);
    }
}
