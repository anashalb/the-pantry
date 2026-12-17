package com.thepantry.recipeservice.application.units;

import com.thepantry.recipeservice.domains.IUnitConfiguration;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GetUnitsHandler {

    private final IUnitConfiguration unitConfiguration;

    public GetUnitsHandler(IUnitConfiguration unitConfiguration) {
        this.unitConfiguration = unitConfiguration;
    }

    public List<UnitDto> handle() {
        return unitConfiguration.getAllUnits().stream()
                .map(unit -> new UnitDto(
                        unit.shortName(),
                        unit.longName(),
                        unit.type().name(),
                        unit.system().name(),
                        unit.isConvertible() ? unit.type().baseUnit() : null,
                        unit.toBaseFactor()))
                .toList();
    }
}
