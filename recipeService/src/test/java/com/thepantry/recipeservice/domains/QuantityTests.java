package com.thepantry.recipeservice.domains;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuantityTests {

    @ParameterizedTest
    @CsvSource({
            "166.66666666, 167",
            "1.0566882,    1.06",
            "0.33333333,   0.333",
            "2365.882365,  2370",
            "0.004928,     0.00493",
            "250,          250",
            "1.5,          1.5",
    })
    void roundedForDisplay_ShouldKeepThreeSignificantDigits(double amount, double expected) {
        Quantity rounded = new Quantity(amount, "g").roundedForDisplay();

        assertEquals(expected, rounded.amount());
        assertEquals("g", rounded.unit());
    }
}
