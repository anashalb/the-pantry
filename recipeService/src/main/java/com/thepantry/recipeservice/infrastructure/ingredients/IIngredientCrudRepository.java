package com.thepantry.recipeservice.infrastructure.ingredients;

import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.UUID;

public interface IIngredientCrudRepository extends CrudRepository<IngredientEntity, Integer> {

    List<IngredientEntity> findAllByIngredientIdIn(List<UUID> ingredientIds);
}
