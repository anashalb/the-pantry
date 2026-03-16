package com.thepantry.recipeservice.infrastructure.recipes;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface IRecipeIngredientCrudRepository extends CrudRepository<RecipeIngredientEntity, Long> {

    List<RecipeIngredientEntity> findAllByRecipeIdOrderByIdAsc(Long recipeId);

    void deleteAllByRecipeId(Long recipeId);
}
