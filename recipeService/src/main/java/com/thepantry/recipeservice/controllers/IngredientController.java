package com.thepantry.recipeservice.controllers;

import com.thepantry.recipeservice.application.ingredients.createIngredient.CreateIngredientDto;
import com.thepantry.recipeservice.application.ingredients.createIngredient.CreateIngredientHandler;
import com.thepantry.recipeservice.application.ingredients.createIngredient.CreateIngredientRequest;
import com.thepantry.recipeservice.controllers.dtos.responses.ErrorResponse;
import com.thepantry.recipeservice.controllers.dtos.responses.SuccessResponse;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ingredients")
public class IngredientController {

    private final CreateIngredientHandler createIngredientHandler;

    public IngredientController(CreateIngredientHandler createIngredientHandler) {
        this.createIngredientHandler = createIngredientHandler;
    }

    @PostMapping
    public ResponseEntity<?> createIngredient(@RequestBody CreateIngredientRequest request) {
        try {
            CreateIngredientDto result = createIngredientHandler.handle(request);
            return ResponseEntity.ok(new SuccessResponse<>(result));
        } catch (BusinessRuleException e) {
            return ResponseEntity.unprocessableEntity().body(
                    new ErrorResponse("INGREDIENT_NOT_CREATED", e.getMessage()));
        }
    }
}
