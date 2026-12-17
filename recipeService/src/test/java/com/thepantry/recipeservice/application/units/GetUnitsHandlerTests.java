package com.thepantry.recipeservice.application.units;

import com.thepantry.recipeservice.infrastructure.units.UnitConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GetUnitsHandlerTests {

    private final UnitConfiguration unitConfiguration = new UnitConfiguration();
    private final GetUnitsHandler handler = new GetUnitsHandler(unitConfiguration);

    @Test
    void handle_ShouldReturnEveryConfiguredUnit() {
        List<UnitDto> units = handler.handle();

        assertEquals(unitConfiguration.getAllUnits().size(), units.size());
        assertTrue(units.contains(new UnitDto("g", "gram", "WEIGHT", "METRIC", "g", 1.0)));
        assertTrue(units.contains(new UnitDto("kg", "kilogram", "WEIGHT", "METRIC", "g", 1000.0)));
        assertTrue(units.contains(new UnitDto("cup", "cup", "VOLUME", "IMPERIAL", "ml", 236.5882365)));
        assertTrue(units.contains(new UnitDto("piece", "piece", "COUNT", "UNIVERSAL", null, null)));
    }
}
