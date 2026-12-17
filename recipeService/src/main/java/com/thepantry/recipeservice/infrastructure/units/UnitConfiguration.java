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
        // Volume - Metric
        register("ml", "milliliter", UnitType.VOLUME, UnitSystem.METRIC);
        register("dl", "deciliter", UnitType.VOLUME, UnitSystem.METRIC);
        register("l", "liter", UnitType.VOLUME, UnitSystem.METRIC);

        // Volume - Imperial
        register("tsp", "teaspoon", UnitType.VOLUME, UnitSystem.IMPERIAL);
        register("tbsp", "tablespoon", UnitType.VOLUME, UnitSystem.IMPERIAL);
        register("fl oz", "fluid ounce", UnitType.VOLUME, UnitSystem.IMPERIAL);
        register("gill", "gill", UnitType.VOLUME, UnitSystem.IMPERIAL);
        register("cup", "cup", UnitType.VOLUME, UnitSystem.IMPERIAL);
        register("pt", "pint", UnitType.VOLUME, UnitSystem.IMPERIAL);
        register("qt", "quart", UnitType.VOLUME, UnitSystem.IMPERIAL);
        register("gal", "gallon", UnitType.VOLUME, UnitSystem.IMPERIAL);

        // Weight - Metric
        register("mg", "milligram", UnitType.WEIGHT, UnitSystem.METRIC);
        register("g", "gram", UnitType.WEIGHT, UnitSystem.METRIC);
        register("kg", "kilogram", UnitType.WEIGHT, UnitSystem.METRIC);

        // Weight - Imperial
        register("oz", "ounce", UnitType.WEIGHT, UnitSystem.IMPERIAL);
        register("lb", "pound", UnitType.WEIGHT, UnitSystem.IMPERIAL);

        // Count - not tied to a measurement system
        register("piece", "piece", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("slice", "slice", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("clove", "clove", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("pinch", "pinch", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("dash", "dash", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("handful", "handful", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("bunch", "bunch", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("can", "can", UnitType.COUNT, UnitSystem.UNIVERSAL);
        register("package", "package", UnitType.COUNT, UnitSystem.UNIVERSAL);
    }

    private static void register(String shortName, String longName, UnitType type, UnitSystem system) {
        UNITS.put(shortName, new UnitInfo(shortName, longName, type, system));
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
