package com.thepantry.recipeservice.infrastructure.units;

import com.thepantry.recipeservice.domains.IUnitConfiguration;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class UnitConfiguration implements IUnitConfiguration {

    private static final Map<String, UnitInfo> UNITS = new LinkedHashMap<>();

    static {
        // Volume - Metric (base unit: ml)
        register("ml", "milliliter", UnitType.VOLUME, UnitSystem.METRIC, 1.0, true);
        register("dl", "deciliter", UnitType.VOLUME, UnitSystem.METRIC, 100.0, false);
        register("l", "liter", UnitType.VOLUME, UnitSystem.METRIC, 1000.0, true);

        // Volume - US customary (base unit: ml)
        register("tsp", "teaspoon", UnitType.VOLUME, UnitSystem.IMPERIAL, 4.92892159375, true);
        register("tbsp", "tablespoon", UnitType.VOLUME, UnitSystem.IMPERIAL, 14.78676478125, true);
        register("fl oz", "fluid ounce", UnitType.VOLUME, UnitSystem.IMPERIAL, 29.5735295625, false);
        register("gill", "gill", UnitType.VOLUME, UnitSystem.IMPERIAL, 118.29411825, false);
        register("cup", "cup", UnitType.VOLUME, UnitSystem.IMPERIAL, 236.5882365, true);
        register("pt", "pint", UnitType.VOLUME, UnitSystem.IMPERIAL, 473.176473, false);
        register("qt", "quart", UnitType.VOLUME, UnitSystem.IMPERIAL, 946.352946, false);
        register("gal", "gallon", UnitType.VOLUME, UnitSystem.IMPERIAL, 3785.411784, false);

        // Weight - Metric (base unit: g)
        register("mg", "milligram", UnitType.WEIGHT, UnitSystem.METRIC, 0.001, false);
        register("g", "gram", UnitType.WEIGHT, UnitSystem.METRIC, 1.0, true);
        register("kg", "kilogram", UnitType.WEIGHT, UnitSystem.METRIC, 1000.0, true);

        // Weight - Imperial (base unit: g)
        register("oz", "ounce", UnitType.WEIGHT, UnitSystem.IMPERIAL, 28.349523125, true);
        register("lb", "pound", UnitType.WEIGHT, UnitSystem.IMPERIAL, 453.59237, true);

        // Count - not tied to a measurement system and not convertible
        for (String unit : List.of("piece", "slice", "clove", "pinch", "dash", "handful", "bunch", "can", "package")) {
            register(unit, unit, UnitType.COUNT, UnitSystem.UNIVERSAL, null, false);
        }
    }

    private static void register(
            String shortName,
            String longName,
            UnitType type,
            UnitSystem system,
            Double toBaseFactor,
            boolean preferredForDisplay) {
        UNITS.put(shortName, new UnitInfo(shortName, longName, type, system, toBaseFactor, preferredForDisplay));
    }

    @Override
    public UnitInfo getUnitInfo(String unit) {
        return UNITS.get(unit);
    }

    @Override
    public boolean isValidUnit(String unit) {
        return unit != null && UNITS.containsKey(unit);
    }

    @Override
    public List<UnitInfo> getAllUnits() {
        return List.copyOf(UNITS.values());
    }

    @Override
    public Set<String> getAllMetricUnits() {
        return shortNamesIn(UnitSystem.METRIC);
    }

    @Override
    public Set<String> getAllImperialUnits() {
        return shortNamesIn(UnitSystem.IMPERIAL);
    }

    private Set<String> shortNamesIn(UnitSystem system) {
        return UNITS.values().stream()
                .filter(unit -> unit.system() == system)
                .map(UnitInfo::shortName)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
