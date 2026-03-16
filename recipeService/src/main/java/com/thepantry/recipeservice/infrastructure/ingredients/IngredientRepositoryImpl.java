package com.thepantry.recipeservice.infrastructure.ingredients;

import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.domains.Ingredient;
import com.thepantry.recipeservice.infrastructure.persistence.entities.MeasurementUnitEntity;
import com.thepantry.recipeservice.infrastructure.persistence.repository.IMeasurementUnitCrudRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class IngredientRepositoryImpl implements IIngredientRepository {

    private final IIngredientCrudRepository ingredientCrudRepository;
    private final IMeasurementUnitCrudRepository measurementUnitCrudRepository;

    public IngredientRepositoryImpl(
            IIngredientCrudRepository ingredientCrudRepository,
            IMeasurementUnitCrudRepository measurementUnitCrudRepository) {
        this.ingredientCrudRepository = ingredientCrudRepository;
        this.measurementUnitCrudRepository = measurementUnitCrudRepository;
    }

    @Override
    public UUID createIngredient(Ingredient ingredient) {
        MeasurementUnitEntity measurementUnit = measurementUnitCrudRepository
                .findByShortName(ingredient.getMeasurementUnit())
                .orElseThrow(() -> new IllegalStateException(
                        "Measurement unit not found: " + ingredient.getMeasurementUnit()));

        IngredientEntity entity = new IngredientEntity();
        entity.setIngredientId(ingredient.getId().getValue());
        entity.setName(ingredient.getName());
        entity.setMeasurementUnit(measurementUnit);

        ingredientCrudRepository.save(entity);
        return ingredient.getId().getValue();
    }
}
