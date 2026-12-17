package com.thepantry.recipeservice.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thepantry.recipeservice.application.recipes.RecipeRequest;
import com.thepantry.recipeservice.application.recipes.RecipeIngredientRequest;
import com.thepantry.recipeservice.application.recipes.RecipeStepRequest;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.ImportRecipeFromUrlHandler;
import com.thepantry.recipeservice.application.recipes.importRecipeFromUrl.InvalidRecipeUrlException;
import com.thepantry.recipeservice.application.recipes.upsertRecipe.*;
import com.thepantry.recipeservice.application.recipes.deleteRecipe.DeleteRecipeHandler;
import com.thepantry.recipeservice.application.recipes.deleteRecipe.DeleteRecipeRequest;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.GetRecipeDto;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.GetRecipeHandler;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.RecipeDetailsDto;
import com.thepantry.recipeservice.application.recipes.getRecipeDetails.RecipeNotFoundException;
import com.thepantry.recipeservice.application.recipes.RecipeAccessDeniedException;
import com.thepantry.recipeservice.domains.IUnitConfiguration.UnitSystem;
import com.thepantry.recipeservice.domains.UserId;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.domains.common.IBusinessRule;
import org.junit.jupiter.api.BeforeEach;
import com.thepantry.recipeservice.infrastructure.security.SecurityConfig;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecipeController.class)
@Import(SecurityConfig.class)
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
class RecipeControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @InjectMocks
    private RecipeController recipeController;

    @MockitoBean
    private GetRecipeHandler getRecipeHandler;

    @MockitoBean
    private UpsertRecipeHandler upsertRecipeHandler;

    @MockitoBean
    private DeleteRecipeHandler deleteRecipeHandler;

    @MockitoBean
    private ImportRecipeFromUrlHandler importRecipeFromUrlHandler;


    private final UUID userId = UUID.randomUUID();

    /** Performs the request as a signed-in user. */
    private org.springframework.test.web.servlet.ResultActions performSignedIn(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(com.thepantry.recipeservice.support.TestUsers.signedInAs(userId)));
    }

    private UUID recipeId;
    private RecipeDetailsDto recipeDetails;
    private List<RecipeIngredientRequest> recipeIngredients;
    private List<RecipeStepRequest> recipeSteps;

    @BeforeEach
    void setUp() {
        recipeId = UUID.randomUUID();
        recipeDetails = new RecipeDetailsDto(recipeId, "Test Recipe", "Description", 30L, 15L, 45L, (short) 4, null, null, null);
        recipeIngredients = new ArrayList<>();
        recipeSteps = new ArrayList<>();
    }

    @Test
    void getRecipeById_ShouldReturnSuccessResponse_WhenRecipeExists() throws Exception {

        when(getRecipeHandler.handle(any(GetRecipeDto.class))).thenReturn(recipeDetails);

        performSignedIn(get("/recipes/{recipeId}", recipeId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recipe_id").value(recipeId.toString()))
                .andExpect(jsonPath("$.data.name").value("Test Recipe"))
                .andExpect(jsonPath("$.data.description").value("Description"))
                .andExpect(jsonPath("$.data.cooking_time_minutes").value(30))
                .andExpect(jsonPath("$.data.preparation_time_minutes").value(15))
                .andExpect(jsonPath("$.data.ready_in_time_minutes").value(45))
                .andExpect(jsonPath("$.data.servings").value(4));
    }

    @Test
    void getRecipeById_ShouldPassUnitSystemToHandler_WhenRequested() throws Exception {
        when(getRecipeHandler.handle(argThat(dto -> dto != null && dto.getUnitSystem() == UnitSystem.METRIC)))
                .thenReturn(recipeDetails);

        for (String value : List.of("METRIC", "metric")) {
            performSignedIn(get("/recipes/{recipeId}", recipeId).param("unit_system", value))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.recipe_id").value(recipeId.toString()));
        }
    }

    @Test
    void getRecipeById_ShouldPassServingsToHandler_WhenRequested() throws Exception {
        when(getRecipeHandler.handle(argThat(dto -> dto != null && Short.valueOf((short) 8).equals(dto.getServings()))))
                .thenReturn(recipeDetails);

        performSignedIn(get("/recipes/{recipeId}", recipeId).param("servings", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recipe_id").value(recipeId.toString()));
    }

    @Test
    void getRecipeById_ShouldReturnBadRequest_WhenServingsIsNotANumber() throws Exception {
        performSignedIn(get("/recipes/{recipeId}", recipeId).param("servings", "lots"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error_code").value("BAD_REQUEST"));
    }

    @Test
    void getRecipeById_ShouldReturnBadRequest_WhenUnitSystemIsUnknown() throws Exception {
        performSignedIn(get("/recipes/{recipeId}", recipeId).param("unit_system", "martian"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error_code").value("BAD_REQUEST"));
    }

    @Test
    void getRecipeById_ShouldReturnErrorResponse_WhenRecipeNotFound() throws Exception {

        RecipeNotFoundException exception = new RecipeNotFoundException(recipeId);

        when(getRecipeHandler.handle(any(GetRecipeDto.class)))
                .thenThrow(exception);

        performSignedIn(get("/recipes/{recipeId}", recipeId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error_code").value("RECIPE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value(exception.getMessage()));
    }

    @Test
    void createRecipe_ShouldReturnSuccessResponse_WhenRecipeIsCreated() throws Exception {

        RecipeRequest recipeRequest = new RecipeRequest(
                "New Recipe",
                "A delicious meal",
                20L,
                10L,
                30L,
                (short) 2,
                recipeIngredients,
                recipeSteps);

        UpsertRecipeDto createdRecipe = new UpsertRecipeDto(recipeId);

        when(upsertRecipeHandler.handle(any(RecipeRequest.class), eq(null), eq(new UserId(userId)))).thenReturn(createdRecipe);

        performSignedIn(post("/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recipeRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recipe_id").value(recipeId.toString()));
    }

    @Test
    void createRecipe_ShouldReturnErrorResponse_WhenBusinessRuleExceptionIsThrown() throws Exception {

        RecipeRequest recipeRequest = new RecipeRequest(
                "Invalid Recipe",
                "Should fail",
                10L,
                5L,
                15L, (short) 1,
                recipeIngredients,
                recipeSteps);

        IBusinessRule mockRule = mock(IBusinessRule.class);
        when(mockRule.getMessage()).thenReturn("Recipe creation rule violated");
        when(mockRule.getCode()).thenReturn("RECIPE_NAME_TOO_SHORT");

        BusinessRuleException exception = new BusinessRuleException(mockRule);

        when(upsertRecipeHandler.handle(any(RecipeRequest.class), eq(null), eq(new UserId(userId)))).thenThrow(exception);

        performSignedIn(post("/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recipeRequest)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error_code").value("RECIPE_NAME_TOO_SHORT"))
                .andExpect(jsonPath("$.message").value(exception.getMessage()));
    }

    @Test
    void updateRecipe_ShouldReturnSuccessResponse_WhenRecipeIsUpdated() throws Exception {

        UUID recipeId = UUID.randomUUID();
        RecipeRequest recipeRequest = new RecipeRequest(
                "Existing Recipe",
                "A delicious meal",
                20L,
                10L,
                30L,
                (short) 2,
                recipeIngredients,
                recipeSteps);

        UpsertRecipeDto updatedRecipe = new UpsertRecipeDto(recipeId);

        when(upsertRecipeHandler.handle(recipeRequest, recipeId, new UserId(userId))).thenReturn(updatedRecipe);

        performSignedIn(put("/recipes/{recipeId}", recipeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recipeRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recipe_id").value(recipeId.toString()));
    }

    @Test
    void updateRecipe_ShouldReturnErrorResponse_WhenRecipeNotFound() throws Exception {

        UUID recipeId = UUID.randomUUID();
        RecipeRequest recipeRequest = new RecipeRequest(
                "Non-existent Recipe",
                "Will not be found",
                20L,
                10L,
                30L,
                (short) 2,
                recipeIngredients,
                recipeSteps);

        RecipeNotFoundException exception = new RecipeNotFoundException(recipeId);

        when(upsertRecipeHandler.handle(any(RecipeRequest.class), eq(recipeId), eq(new UserId(userId))))
                .thenThrow(exception);

        performSignedIn(put("/recipes/{recipeId}", recipeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recipeRequest)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error_code").value("RECIPE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value(exception.getMessage()));
    }

    @Test
    void updateRecipe_ShouldReturnErrorResponse_WhenBusinessRuleExceptionIsThrown() throws Exception {
        UUID recipeId = UUID.randomUUID();
        RecipeRequest recipeRequest = new RecipeRequest(
                "Invalid recipe",
                "Should fail",                20L,
                10L,
                30L,
                (short) 2,
                recipeIngredients,
                recipeSteps);

        IBusinessRule mockRule = mock(IBusinessRule.class);
        when(mockRule.getMessage()).thenReturn("Recipe update rule violated");
        when(mockRule.getCode()).thenReturn("RECIPE_NAME_TOO_SHORT");

        BusinessRuleException exception = new BusinessRuleException(mockRule);

        when(upsertRecipeHandler.handle(any(RecipeRequest.class), eq(recipeId), eq(new UserId(userId))))
                .thenThrow(exception);

        performSignedIn(put("/recipes/{recipeId}", recipeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recipeRequest)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error_code").value("RECIPE_NAME_TOO_SHORT"))
                .andExpect(jsonPath("$.message").value(exception.getMessage()));
    }

    @Test
    void createRecipe_ShouldReturnBadRequest_WhenIngredientIsNotFound() throws Exception {
        RecipeRequest recipeRequest = new RecipeRequest(
                "New Recipe", "A delicious meal", 20L, 10L, 30L, (short) 2, recipeIngredients, recipeSteps);

        IngredientNotFoundException exception = new IngredientNotFoundException(List.of(UUID.randomUUID()));
        when(upsertRecipeHandler.handle(any(RecipeRequest.class), eq(null), eq(new UserId(userId)))).thenThrow(exception);

        performSignedIn(post("/recipes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recipeRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error_code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value(exception.getMessage()));
    }

    @Test
    void importRecipe_ShouldReturnUnprocessableEntity_WhenBusinessRuleExceptionIsThrown() throws Exception {
        IBusinessRule mockRule = mock(IBusinessRule.class);
        when(mockRule.getMessage()).thenReturn("Imported recipe violated a rule");
        when(mockRule.getCode()).thenReturn("RECIPE_NAME_TOO_SHORT");
        BusinessRuleException exception = new BusinessRuleException(mockRule);

        when(importRecipeFromUrlHandler.handle(any(), eq(new UserId(userId)))).thenThrow(exception);

        performSignedIn(post("/recipes/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"https://example.com/recipe\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error_code").value("RECIPE_NAME_TOO_SHORT"))
                .andExpect(jsonPath("$.message").value(exception.getMessage()));
    }

    @Test
    void importRecipe_ShouldReturnBadRequest_WhenUrlIsNotAllowed() throws Exception {
        when(importRecipeFromUrlHandler.handle(any(), eq(new UserId(userId))))
                .thenThrow(new InvalidRecipeUrlException("Only http and https URLs can be imported"));

        performSignedIn(post("/recipes/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"file:///etc/passwd\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error_code").value("INVALID_RECIPE_URL"))
                .andExpect(jsonPath("$.message").value("Only http and https URLs can be imported"));
    }

    @Test
    void deleteRecipe_ShouldReturnSuccessResponse_WhenRecipeIsDeleted() throws Exception {
        UUID recipeId = UUID.randomUUID();
        DeleteRecipeRequest request = new DeleteRecipeRequest(recipeId, new UserId(userId));
        when(deleteRecipeHandler.handle(request)).thenReturn(true);

        performSignedIn(delete("/recipes/{recipeId}", recipeId))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteRecipe_ShouldReturnErrorResponse_WhenRecipeNotFound() throws Exception {
        UUID recipeId = UUID.randomUUID();
        DeleteRecipeRequest request = new DeleteRecipeRequest(recipeId, new UserId(userId));
        when(deleteRecipeHandler.handle(request)).thenReturn(false);

        performSignedIn(delete("/recipes/{recipeId}", recipeId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error_code").value("RECIPE_NOT_DELETED"))
                .andExpect(jsonPath("$.message").value("Recipe does not exist or could not be deleted"));
    }

    @Test
    void getRecipeById_ShouldBePublic() throws Exception {
        when(getRecipeHandler.handle(any(GetRecipeDto.class))).thenReturn(recipeDetails);

        mockMvc.perform(get("/recipes/{recipeId}", recipeId))
                .andExpect(status().isOk());
    }

    @Test
    void changingRecipes_ShouldRequireSigningIn() throws Exception {
        String body = objectMapper.writeValueAsString(new RecipeRequest(
                "New Recipe", "A delicious meal", 20L, 10L, 30L, (short) 2, recipeIngredients, recipeSteps));

        for (var request : List.of(
                post("/recipes").contentType(MediaType.APPLICATION_JSON).content(body),
                put("/recipes/{recipeId}", recipeId).contentType(MediaType.APPLICATION_JSON).content(body),
                post("/recipes/import").contentType(MediaType.APPLICATION_JSON).content("{\"url\": \"https://example.com\"}"),
                delete("/recipes/{recipeId}", recipeId))) {
            mockMvc.perform(request)
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error_code").value("UNAUTHENTICATED"));
        }

        org.mockito.Mockito.verifyNoInteractions(upsertRecipeHandler, deleteRecipeHandler, importRecipeFromUrlHandler);
    }

    @Test
    void updateRecipe_ShouldReturnForbidden_WhenRecipeBelongsToSomeoneElse() throws Exception {
        RecipeRequest recipeRequest = new RecipeRequest(
                "Someone Else's", "Not mine to change", 20L, 10L, 30L, (short) 2, recipeIngredients, recipeSteps);
        when(upsertRecipeHandler.handle(any(RecipeRequest.class), eq(recipeId), eq(new UserId(userId))))
                .thenThrow(new RecipeAccessDeniedException(recipeId));

        performSignedIn(put("/recipes/{recipeId}", recipeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(recipeRequest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error_code").value("RECIPE_ACCESS_DENIED"));
    }

    @Test
    void deleteRecipe_ShouldReturnForbidden_WhenRecipeBelongsToSomeoneElse() throws Exception {
        when(deleteRecipeHandler.handle(new DeleteRecipeRequest(recipeId, new UserId(userId))))
                .thenThrow(new RecipeAccessDeniedException(recipeId));

        performSignedIn(delete("/recipes/{recipeId}", recipeId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error_code").value("RECIPE_ACCESS_DENIED"));
    }
}
