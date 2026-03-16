package com.thepantry.recipeservice.infrastructure.recipes;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface IRecipeStepCrudRepository extends CrudRepository<RecipeStepEntity, Long> {

    List<RecipeStepEntity> findAllByRecipeIdOrderByStepNumberAsc(Long id);

    void deleteAllByRecipeId(Long recipeId);
}
