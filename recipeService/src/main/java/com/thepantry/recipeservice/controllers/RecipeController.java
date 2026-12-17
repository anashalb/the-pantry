package com.thepantry.recipeservice.controllers;

import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.ImportRecipeFromUrlHandler;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.ImportRecipeFromUrlRequest;
import com.thepantry.recipeservice.application.recipes.upsertRecipe.UpsertRecipeDto;
import com.thepantry.recipeservice.application.recipes.upsertRecipe.UpsertRecipeHandler;
import com.thepantry.recipeservice.application.recipes.RecipeRequest;
import com.thepantry.recipeservice.application.recipes.deleteRecipe.DeleteRecipeHandler;
import com.thepantry.recipeservice.application.recipes.deleteRecipe.DeleteRecipeRequest;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.GetRecipeDto;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.GetRecipeHandler;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.RecipeDetailsDto;
import com.thepantry.recipeservice.controllers.dtos.responses.ErrorResponse;
import com.thepantry.recipeservice.controllers.dtos.responses.SuccessResponse;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/recipes")
public class RecipeController {

    private final GetRecipeHandler getRecipeHandler;
    private final UpsertRecipeHandler upsertRecipeHandler;
    private final DeleteRecipeHandler deleteRecipeHandler;
    private final ImportRecipeFromUrlHandler importRecipeFromUrlHandler;

    public RecipeController(
            GetRecipeHandler getRecipeHandler,
            UpsertRecipeHandler upsertRecipeHandler,
            DeleteRecipeHandler deleteRecipeHandler,
            ImportRecipeFromUrlHandler importRecipeFromUrlHandler) {
        this.getRecipeHandler = getRecipeHandler;
        this.upsertRecipeHandler = upsertRecipeHandler;
        this.deleteRecipeHandler = deleteRecipeHandler;
        this.importRecipeFromUrlHandler = importRecipeFromUrlHandler;
    }

    @GetMapping("/{recipeId}")
    public ResponseEntity<?> getRecipeById(
            @PathVariable UUID recipeId,
            @RequestParam(name = "unit_system", required = false) UnitSystem unitSystem,
            @RequestParam(required = false) Short servings) {
        RecipeDetailsDto recipeDetails = getRecipeHandler.handle(new GetRecipeDto(recipeId, unitSystem, servings));
        return ResponseEntity.ok(new SuccessResponse<>(recipeDetails));
    }

    @PostMapping(value = "")
    public ResponseEntity<?> createRecipe(@RequestBody RecipeRequest recipeRequest) {

        //TODO: Map user to the recipe
        UpsertRecipeDto recipe = this.upsertRecipeHandler.handle(recipeRequest, null);
        return ResponseEntity.ok(new SuccessResponse<>(recipe));
    }

    @PutMapping(value = "/{recipeId}")
    public ResponseEntity<?> updateRecipe(
            @RequestBody RecipeRequest recipeRequest,
            @PathVariable UUID recipeId) {

        //TODO: Map user to the recipe
        UpsertRecipeDto recipe = this.upsertRecipeHandler.handle(recipeRequest, recipeId);
        return ResponseEntity.ok(new SuccessResponse<>(recipe));
    }

    @PostMapping("/import")
    public ResponseEntity<?> importRecipe(@RequestBody ImportRecipeFromUrlRequest request) {
        UpsertRecipeDto result = importRecipeFromUrlHandler.handle(request);
        return ResponseEntity.ok(new SuccessResponse<>(result));
    }

    @DeleteMapping("/{recipeId}")
    public ResponseEntity<?> deleteRecipe(@PathVariable UUID recipeId) {

        //TODO: Check that user can delete the recipe
        DeleteRecipeRequest deleteRecipeRequest = new DeleteRecipeRequest(recipeId);
        boolean isDeleted = this.deleteRecipeHandler.handle(deleteRecipeRequest);
        if (isDeleted) {
            return ResponseEntity.noContent().build();
        } else {
            return ResponseEntity.status(404).body(new ErrorResponse(
                    "RECIPE_NOT_DELETED",
                    "Recipe does not exist or could not be deleted"));
        }
    }
}