package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.businessRules.IngredientNameMustBeAtLeastThreeChars;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.domains.common.DomainModel;
import lombok.Getter;

@Getter
public class Ingredient extends DomainModel {

    private final IngredientId id;
    private final String name;
    private final String measurementUnit;

    private Ingredient(IngredientId id, String name, String measurementUnit) {
        this.id = id;
        this.name = name;
        this.measurementUnit = measurementUnit;
    }

    public Ingredient(IngredientId id) {
        this.id = id;
        this.name = null;
        this.measurementUnit = null;
    }

    public static Ingredient create(String name, String measurementUnit, IUnitConfiguration unitConfiguration)
            throws BusinessRuleException {
        checkRule(new IngredientNameMustBeAtLeastThreeChars(name));
        MeasurementUnit.of(measurementUnit, unitConfiguration);
        return new Ingredient(new IngredientId(java.util.UUID.randomUUID()), name, measurementUnit);
    }

    public static Ingredient of(IngredientId id, String name, String measurementUnit, IUnitConfiguration unitConfiguration)
            throws BusinessRuleException {
        checkRule(new IngredientNameMustBeAtLeastThreeChars(name));
        MeasurementUnit.of(measurementUnit, unitConfiguration);
        return new Ingredient(id, name, measurementUnit);
    }
}
