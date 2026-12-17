package com.thepantry.recipeservice.infrastructure.units;

import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitInfo;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitType;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UnitConfigurationTests {

    private final UnitConfiguration unitConfiguration = new UnitConfiguration();

    @Test
    public void testGetUnitInfo_ShouldReturnUnitInfo_WhenImperialUnitExists() {

        String imperialUnit = unitConfiguration.getAllImperialUnits().stream().findFirst().get();
        UnitInfo unitInfo = unitConfiguration.getUnitInfo(imperialUnit);
        assertEquals(imperialUnit, unitInfo.shortName());
        assertEquals(UnitSystem.IMPERIAL, unitInfo.system());
    }

    @Test
    public void testGetUnitInfo_ShouldReturnUnitInfo_WhenMetricUnitExists() {

        String metricUnit = unitConfiguration.getAllMetricUnits().stream().findFirst().get();
        UnitInfo unitInfo = unitConfiguration.getUnitInfo(metricUnit);
        assertEquals(metricUnit, unitInfo.shortName());
        assertEquals(UnitSystem.METRIC, unitInfo.system());
    }

    @Test
    public void testGetUnitInfo_ShouldReturnNull_WhenUnitDoesNotExist() {
        assertNull(unitConfiguration.getUnitInfo("invalidUnit"));
    }

    @Test
    public void testIsValidUnit_ShouldReturnTrue_WhenImperialUnitExists() {

        String imperialUnit = unitConfiguration.getAllImperialUnits().stream().findFirst().get();
        assertTrue(unitConfiguration.isValidUnit(imperialUnit));
    }

    @Test
    public void testIsValidUnit_ShouldReturnTrue_WhenMetricUnitExists() {

        String metricUnit = unitConfiguration.getAllMetricUnits().stream().findFirst().get();
        assertTrue(unitConfiguration.isValidUnit(metricUnit));
    }

    @Test
    public void testIsValidUnit_ShouldReturnTrue_WhenUnitIsACountUnit() {
        assertTrue(unitConfiguration.isValidUnit("piece"));
        assertEquals(UnitType.COUNT, unitConfiguration.getUnitInfo("piece").type());
        assertEquals(UnitSystem.UNIVERSAL, unitConfiguration.getUnitInfo("piece").system());
    }

    @Test
    public void testIsValidUnit_ShouldReturnFalse_WhenUnitDoesNotExist() {
        assertFalse(unitConfiguration.isValidUnit("invalidUnit"));
    }

    @Test
    public void testIsValidUnit_ShouldReturnFalse_WhenUnitIsNull() {
        assertFalse(unitConfiguration.isValidUnit(null));
    }

    @Test
    public void testGetAllUnits_ShouldCoverEverySystemWithoutDuplicates() {
        List<UnitInfo> allUnits = unitConfiguration.getAllUnits();
        Set<String> shortNames = new HashSet<>();
        allUnits.forEach(unit -> assertTrue(shortNames.add(unit.shortName()), "Duplicate unit " + unit.shortName()));

        assertTrue(shortNames.containsAll(unitConfiguration.getAllMetricUnits()));
        assertTrue(shortNames.containsAll(unitConfiguration.getAllImperialUnits()));
        allUnits.forEach(unit -> assertTrue(unitConfiguration.isValidUnit(unit.shortName())));
    }
}
