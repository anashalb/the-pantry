package com.thepantry.recipeservice.infrastructure.ingredients;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface IIngredientCrudRepository extends CrudRepository<IngredientEntity, Integer> {

    List<IngredientEntity> findAllByIngredientIdIn(List<UUID> ingredientIds);

    // ON CONFLICT lets two requests insert the same ingredient at once without either failing
    @Modifying
    @Query(value = """
            INSERT INTO recipes.ingredient (ingredient_id, name, measurement_unit)
            VALUES (:ingredientId, :name, :measurementUnit)
            ON CONFLICT (ingredient_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("ingredientId") UUID ingredientId,
            @Param("name") String name,
            @Param("measurementUnit") String measurementUnit);
}
