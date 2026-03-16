package com.thepantry.recipeservice.application.ingredients.createIngredient;

import com.thepantry.recipeservice.application.ingredients.IIngredientRepository;
import com.thepantry.recipeservice.domains.IUnitConfiguration;
import com.thepantry.recipeservice.domains.Ingredient;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CreateIngredientHandler {

    private final IIngredientRepository ingredientRepository;
    private final IUnitConfiguration unitConfiguration;

    public CreateIngredientHandler(IIngredientRepository ingredientRepository, IUnitConfiguration unitConfiguration) {
        this.ingredientRepository = ingredientRepository;
        this.unitConfiguration = unitConfiguration;
    }

    public CreateIngredientDto handle(CreateIngredientRequest request) throws BusinessRuleException {
        Ingredient ingredient = Ingredient.create(request.name(), request.measurementUnit(), unitConfiguration);
        UUID ingredientId = ingredientRepository.createIngredient(ingredient);
        return new CreateIngredientDto(ingredientId);
    }
}
