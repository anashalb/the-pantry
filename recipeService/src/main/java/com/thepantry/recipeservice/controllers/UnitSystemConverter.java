package com.thepantry.recipeservice.controllers;

import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Lets request parameters name a unit system in any case, e.g. {@code ?unit_system=metric}.
 */
@Component
public class UnitSystemConverter implements Converter<String, UnitSystem> {

    @Override
    public UnitSystem convert(String source) {
        return UnitSystem.valueOf(source.trim().toUpperCase(Locale.ROOT));
    }
}
