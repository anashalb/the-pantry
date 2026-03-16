package com.thepantry.recipeservice.infrastructure.ingredients;

import com.thepantry.recipeservice.application.ingredients.IIngredientLookup;
import com.thepantry.recipeservice.application.ingredients.IngredientSummary;
import com.thepantry.recipeservice.infrastructure.persistence.entities.IngredientEntity;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class IngredientLookupImpl implements IIngredientLookup {

    private final IIngredientCrudRepository ingredientRepository;

    public IngredientLookupImpl(IIngredientCrudRepository ingredientRepository) {
        this.ingredientRepository = ingredientRepository;
    }

    @Override
    public Map<UUID, IngredientSummary> findByIds(List<UUID> ids) {
        return ingredientRepository.findAllByIngredientIdIn(ids).stream()
                .collect(Collectors.toMap(
                        IngredientEntity::getIngredientId,
                        e -> new IngredientSummary(e.getIngredientId(), e.getName())
                ));
    }
}
