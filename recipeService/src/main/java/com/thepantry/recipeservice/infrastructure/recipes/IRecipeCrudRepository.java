package com.thepantry.recipeservice.infrastructure.recipes;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.PagingAndSortingRepository;
import java.util.Optional;
import java.util.UUID;

public interface IRecipeCrudRepository extends CrudRepository<RecipeEntity, Long>, PagingAndSortingRepository<RecipeEntity, Long> {

    Optional<RecipeEntity> findByRecipeId(UUID recipeId);

    Page<RecipeEntity> findAllByCreatedBy(UUID createdBy, Pageable pageable);

    // A single DELETE statement: the database cascades to ingredients and steps, and no entity
    // is loaded, so it cannot conflict with recipe rows already read in the same request
    @Modifying
    @Query("delete from RecipeEntity r where r.recipeId = :recipeId")
    int deleteByRecipeId(@Param("recipeId") UUID recipeId);
}
