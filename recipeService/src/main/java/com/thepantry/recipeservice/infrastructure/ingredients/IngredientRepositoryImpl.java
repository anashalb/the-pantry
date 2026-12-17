package com.thepantry.recipeservice.infrastructure.ingredients;

import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.domains.Ingredient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
public class IngredientRepositoryImpl implements IIngredientRepository {

    private final IIngredientCrudRepository ingredientCrudRepository;

    public IngredientRepositoryImpl(IIngredientCrudRepository ingredientCrudRepository) {
        this.ingredientCrudRepository = ingredientCrudRepository;
    }

    @Override
    @Transactional
    public UUID saveIfAbsent(Ingredient ingredient) {
        UUID ingredientId = ingredient.getId().getValue();
        ingredientCrudRepository.insertIfAbsent(ingredientId, ingredient.getName(), ingredient.getMeasurementUnit());
        return ingredientId;
    }
}
