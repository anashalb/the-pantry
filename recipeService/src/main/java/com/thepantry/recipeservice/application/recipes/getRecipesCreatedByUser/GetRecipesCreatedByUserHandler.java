package com.thepantry.recipeservice.application.recipes.getRecipesCreatedByUser;

import com.thepantry.recipeservice.application.recipes.IRecipeRepository;
import org.springframework.stereotype.Component;

@Component
public class GetRecipesCreatedByUserHandler {

    private final IRecipeRepository recipeRepository;

    public GetRecipesCreatedByUserHandler(IRecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    public PaginatedResult<UserRecipeDto> handle(GetRecipesCreatedByUserDto recipesCreatedByUserDto) {
        return recipeRepository.getRecipesCreatedByUserId(
                recipesCreatedByUserDto.getUserId(),
                recipesCreatedByUserDto.getPageNumber(),
                recipesCreatedByUserDto.getPageSize(),
                recipesCreatedByUserDto.getSortBy());
    }
}
