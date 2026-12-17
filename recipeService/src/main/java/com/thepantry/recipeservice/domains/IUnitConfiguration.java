package com.thepantry.recipeservice.domains;

import java.util.List;
import java.util.Set;

/**
 * The single source of truth for the measurement units the system accepts.
 */
public interface IUnitConfiguration {

    /**
     * Retrieves unit information based on the provided unit identifier.
     *
     * @param unit The unit short name.
     * @return UnitInfo object containing details about the unit, or null if the unit is unknown.
     */
    UnitInfo getUnitInfo(String unit);

    /**
     * Checks if a given unit is valid within the defined system.
     *
     * @param unit The unit short name.
     * @return true if the unit exists, false otherwise.
     */
    boolean isValidUnit(String unit);

    /**
     * Retrieves every supported unit, in a stable display order.
     *
     * @return All supported units.
     */
    List<UnitInfo> getAllUnits();

    /**
     * Retrieves all metric units.
     *
     * @return A set of metric unit short names.
     */
    Set<String> getAllMetricUnits();

    /**
     * Retrieves all imperial/US customary units.
     *
     * @return A set of imperial/US customary unit short names.
     */
    Set<String> getAllImperialUnits();

    enum UnitType {
        VOLUME, WEIGHT, COUNT
    }

    enum UnitSystem {
        METRIC, IMPERIAL,
        /** Units that belong to no measurement system, such as "piece" or "pinch". */
        UNIVERSAL
    }

    record UnitInfo(
            String shortName,
            String longName,
            UnitType type,
            UnitSystem system) {
    }
}
