package com.thepantry.recipeservice.infrastructure.ingredients;

import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.domains.Ingredient;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class IngredientRepositoryImpl implements IIngredientRepository {

    private final IIngredientCrudRepository ingredientCrudRepository;

    public IngredientRepositoryImpl(IIngredientCrudRepository ingredientCrudRepository) {
        this.ingredientCrudRepository = ingredientCrudRepository;
    }

    @Override
    public UUID createIngredient(Ingredient ingredient) {
        IngredientEntity entity = new IngredientEntity();
        entity.setIngredientId(ingredient.getId().getValue());
        entity.setName(ingredient.getName());
        entity.setMeasurementUnit(ingredient.getMeasurementUnit());

        ingredientCrudRepository.save(entity);
        return ingredient.getId().getValue();
    }
}
