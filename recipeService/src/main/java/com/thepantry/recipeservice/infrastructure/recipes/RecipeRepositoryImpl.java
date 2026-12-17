package com.thepantry.recipeservice.infrastructure.recipes;

import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import com.thepantry.recipeservice.application.recipes.getRecipesCreatedByUser.PaginatedResult;
import com.thepantry.recipeservice.application.recipes.getRecipesCreatedByUser.UserRecipeDto;
import com.thepantry.recipeservice.domains.Ingredient;
import com.thepantry.recipeservice.domains.IngredientId;
import com.thepantry.recipeservice.domains.MeasurementUnit;
import com.thepantry.recipeservice.domains.Recipe;
import com.thepantry.recipeservice.domains.RecipeId;
import com.thepantry.recipeservice.domains.RecipeIngredient;
import com.thepantry.recipeservice.domains.RecipeStep;
import com.thepantry.recipeservice.domains.UserId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

@Repository
public class RecipeRepositoryImpl implements IRecipeRepository {

    private final IRecipeIngredientCrudRepository recipeIngredientRepository;
    private final IRecipeStepCrudRepository recipeStepRepository;
    private final IRecipeCrudRepository recipeRepository;

    public RecipeRepositoryImpl(
            IRecipeCrudRepository recipeRepository,
            IRecipeIngredientCrudRepository recipeIngredientRepository,
            IRecipeStepCrudRepository recipeStepRepository) {
        this.recipeRepository = recipeRepository;
        this.recipeIngredientRepository = recipeIngredientRepository;
        this.recipeStepRepository = recipeStepRepository;
    }

    private RecipeEntity toEntity(Recipe recipe) {
        RecipeEntity recipeEntity = new RecipeEntity();
        recipeEntity.setRecipeId(recipe.getRecipeId().getValue());
        recipeEntity.setName(recipe.getName());
        recipeEntity.setDescription(recipe.getDescription());
        recipeEntity.setCreatedBy(recipe.getCreatedBy() == null ? null : recipe.getCreatedBy().getValue());
        recipeEntity.setCookingTimeMinutes(toMinutes(recipe.getCookingTimeMinutes()));
        recipeEntity.setPreparationTimeMinutes(toMinutes(recipe.getPreparationTimeMinutes()));
        recipeEntity.setReadyInTimeMinutes(toMinutes(recipe.getReadyInTimeMinutes()));
        recipeEntity.setServings(recipe.getServings());

        List<RecipeIngredientEntity> recipeIngredientEntities = recipe.getIngredients().stream().map(
                recipeIngredient -> {
                    RecipeIngredientEntity entity = new RecipeIngredientEntity();
                    entity.setIngredientId(recipeIngredient.getIngredient().getId().getValue());
                    entity.setQuantity(recipeIngredient.getQuantity());
                    entity.setPreparationMethod(recipeIngredient.getPreparationMethod());
                    entity.setMeasurementUnit(recipeIngredient.getMeasurementUnit().getName());
                    entity.setRecipe(recipeEntity);
                    return entity;
                }
        ).toList();
        recipeEntity.setRecipeIngredients(recipeIngredientEntities);

        List<RecipeStepEntity> recipeStepEntities = IntStream
                .range(0, recipe.getSteps().size())
                .mapToObj(i -> {
                    RecipeStep recipeStep = recipe.getSteps().get(i);
                    RecipeStepEntity entity = new RecipeStepEntity();
                    entity.setInstructions(recipeStep.getInstructions());
                    entity.setStepNumber(i);
                    entity.setRecipe(recipeEntity);
                    return entity;
                }).toList();
        recipeEntity.setRecipeSteps(recipeStepEntities);

        return recipeEntity;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Recipe> getRecipe(UUID recipeId) {
        return recipeRepository.findByRecipeId(recipeId).map(this::toDomain);
    }

    private Recipe toDomain(RecipeEntity recipe) {
        List<RecipeIngredient> ingredients = recipeIngredientRepository
                .findAllByRecipeIdOrderByIdAsc(recipe.getId()).stream()
                .map(i -> RecipeIngredient.reconstitute(
                        new Ingredient(new IngredientId(i.getIngredientId())),
                        i.getPreparationMethod(),
                        i.getQuantity(),
                        MeasurementUnit.reconstitute(i.getMeasurementUnit())))
                .toList();

        List<RecipeStep> steps = recipeStepRepository
                .findAllByRecipeIdOrderByStepNumberAsc(recipe.getId()).stream()
                .map(s -> RecipeStep.reconstitute(s.getInstructions()))
                .toList();

        return Recipe.reconstitute(
                new RecipeId(recipe.getRecipeId()),
                recipe.getCreatedBy() == null ? null : new UserId(recipe.getCreatedBy()),
                recipe.getName(),
                recipe.getDescription(),
                toDuration(recipe.getCookingTimeMinutes()),
                toDuration(recipe.getPreparationTimeMinutes()),
                toDuration(recipe.getReadyInTimeMinutes()),
                recipe.getServings(),
                ingredients,
                steps);
    }

    private static Duration toDuration(Long minutes) {
        return minutes == null ? null : Duration.ofMinutes(minutes);
    }

    private static Long toMinutes(Duration duration) {
        return duration == null ? null : duration.toMinutes();
    }

    @Override
    public PaginatedResult<UserRecipeDto> getRecipesCreatedByUserId(
            UUID createdBy, int pageNumber, int pageSize, String sortBy) {
        Pageable pageRequest = PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Direction.DESC, sortBy));

        Page<UserRecipeDto> page = this.recipeRepository.findAllByCreatedBy(createdBy, pageRequest)
                .map(entity -> new UserRecipeDto(
                        entity.getRecipeId(),
                        entity.getName(),
                        entity.getDescription(),
                        entity.getCookingTimeMinutes(),
                        entity.getPreparationTimeMinutes(),
                        entity.getReadyInTimeMinutes(),
                        entity.getServings()
                ));

        return new PaginatedResult<>(page.getTotalElements(), page.getContent().size(), page.getContent());
    }

    @Override
    @Transactional
    public UUID createRecipe(Recipe recipe) {
        RecipeEntity recipeEntity = toEntity(recipe);
        RecipeEntity createdRecipe = this.recipeRepository.save(recipeEntity);
        this.recipeIngredientRepository.saveAll(createdRecipe.getRecipeIngredients());
        this.recipeStepRepository.saveAll(createdRecipe.getRecipeSteps());
        return recipe.getRecipeId().getValue();
    }

    @Override
    @Transactional
    public Optional<UUID> updateRecipe(Recipe recipe) {
        RecipeEntity recipeEntity = toEntity(recipe);
        Optional<RecipeEntity> result = this.recipeRepository.findByRecipeId(recipeEntity.getRecipeId());

        if (result.isEmpty()) {
            return Optional.empty();
        }

        Long existingId = result.get().getId();
        recipeEntity.setId(existingId);

        this.recipeRepository.save(recipeEntity);

        this.recipeIngredientRepository.deleteAllByRecipeId(existingId);
        this.recipeStepRepository.deleteAllByRecipeId(existingId);

        this.recipeIngredientRepository.saveAll(recipeEntity.getRecipeIngredients());
        this.recipeStepRepository.saveAll(recipeEntity.getRecipeSteps());

        return Optional.of(recipe.getRecipeId().getValue());
    }

    @Override
    @Transactional
    public boolean deleteRecipe(UUID recipeId) {
        return this.recipeRepository.deleteByRecipeId(recipeId) == 1;
    }
}
