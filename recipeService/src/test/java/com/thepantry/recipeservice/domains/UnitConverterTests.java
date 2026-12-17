package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class UnitConverterTests {

    private final UnitConverter converter = new UnitConverter(new UnitConfiguration());

    @ParameterizedTest
    @CsvSource({
            "1,    kg,   g,    1000",
            "500,  g,    kg,   0.5",
            "1,    l,    ml,   1000",
            "1,    lb,   oz,   16",
            "1,    tbsp, tsp,  3",
            "1,    cup,  tbsp, 16",
            "1,    gal,  qt,   4",
            "1,    lb,   g,    453.59237",
            "1,    cup,  ml,   236.5882365",
            "2.5,  g,    g,    2.5",
    })
    void convert_ShouldConvertBetweenUnitsOfTheSameType(double amount, String from, String to, double expected) {
        assertEquals(expected, converter.convert(amount, from, to), 1e-6);
    }

    @Test
    void convert_ShouldRoundTrip() {
        double there = converter.convert(3.7, "cup", "ml");
        assertEquals(3.7, converter.convert(there, "ml", "cup"), 1e-9);
    }

    @ParameterizedTest
    @CsvSource({
            "g,     ml",
            "cup,   kg",
            "piece, g",
            "g,     piece",
            "piece, clove",
            "g,     shoes",
            "shoes, g",
    })
    void convert_ShouldThrow_WhenUnitsAreNotConvertible(String from, String to) {
        BusinessRuleException exception =
                assertThrows(BusinessRuleException.class, () -> converter.convert(1, from, to));
        assertEquals("UNITS_NOT_CONVERTIBLE", exception.getBrokenRule().getCode());
    }

    @Test
    void convert_ShouldAllowACountUnitToItself() {
        assertEquals(2, converter.convert(2, "piece", "piece"));
    }

    @ParameterizedTest
    @CsvSource({
            // amount, unit, target system, expected amount, expected unit
            "2,    cup,  METRIC,   473,  ml",
            "1,    tsp,  METRIC,   4.93, ml",
            "1,    gal,  METRIC,   3.79, l",
            "8,    oz,   METRIC,   227,  g",
            "5,    lb,   METRIC,   2.27, kg",
            "250,  ml,   IMPERIAL, 1.06, cup",
            "100,  ml,   IMPERIAL, 6.76, tbsp",
            "5,    ml,   IMPERIAL, 1.01, tsp",
            "1,    ml,   IMPERIAL, 0.203, tsp",
            "500,  g,    IMPERIAL, 1.1,  lb",
            "100,  g,    IMPERIAL, 3.53, oz",
            "3000, g,    IMPERIAL, 6.61, lb",
    })
    void toSystem_ShouldPickAReadableUnitInTheTargetSystem(
            double amount, String unit, UnitSystem target, double expectedAmount, String expectedUnit) {
        Quantity result = converter.toSystem(amount, unit, target);

        assertEquals(expectedUnit, result.unit());
        assertEquals(expectedAmount, result.amount(), 1e-9);
    }

    @ParameterizedTest
    @CsvSource({
            "1500, g,     METRIC",
            "3,    cup,   IMPERIAL",
            "2,    piece, METRIC",
            "1,    pinch, IMPERIAL",
            "2,    cups,  METRIC",
            "2,    cup,   UNIVERSAL",
    })
    void toSystem_ShouldLeaveQuantityUnchanged_WhenNoConversionApplies(double amount, String unit, UnitSystem target) {
        assertEquals(new Quantity(amount, unit), converter.toSystem(amount, unit, target));
    }

    @Test
    void toSystem_ShouldNeverConvertToAUnitNotPreferredForDisplay() {
        // 118 ml is exactly one gill, but nobody measures in gills
        assertEquals("tbsp", converter.toSystem(118.29411825, "ml", UnitSystem.IMPERIAL).unit());
        // 4 l is more than a gallon, but cups are what a cook has to hand
        assertEquals("cup", converter.toSystem(4, "l", UnitSystem.IMPERIAL).unit());
    }
}
