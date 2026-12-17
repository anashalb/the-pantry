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
        VOLUME("ml"),
        WEIGHT("g"),
        /** Count units have no fixed size, so they have no base unit and cannot be converted. */
        COUNT(null);

        private final String baseUnit;

        UnitType(String baseUnit) {
            this.baseUnit = baseUnit;
        }

        /** The unit that conversion factors of this type are expressed in, or null. */
        public String baseUnit() {
            return baseUnit;
        }
    }

    enum UnitSystem {
        METRIC,
        /** US customary sizes (a 236.6 ml cup, a 473 ml pint), which is what most online recipes use. */
        IMPERIAL,
        /** Units that belong to no measurement system, such as "piece" or "pinch". */
        UNIVERSAL
    }

    /**
     * @param toBaseFactor        How many of the type's base unit make one of this unit
     *                            (e.g. 1000 for kg, whose base unit is g); null if not convertible.
     * @param preferredForDisplay Whether converted quantities may be shown in this unit. Rarely
     *                            used units such as gill are valid input but are never converted to.
     */
    record UnitInfo(
            String shortName,
            String longName,
            UnitType type,
            UnitSystem system,
            Double toBaseFactor,
            boolean preferredForDisplay) {

        public boolean isConvertible() {
            return toBaseFactor != null;
        }
    }
}
