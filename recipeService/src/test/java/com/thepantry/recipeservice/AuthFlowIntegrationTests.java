package com.thepantry.recipeservice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises sign-in and recipe ownership through the real filter chain, with real tokens
 * and a real database.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTests {

    private static final String PASSWORD = "correct horse battery";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private record Session(String userId, String token) {
    }

    private static String newEmail() {
        return "cook-" + UUID.randomUUID() + "@example.com";
    }

    private static String credentials(String email, String password) {
        return "{\"email\": \"" + email + "\", \"password\": \"" + password + "\"}";
    }

    private JsonNode json(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        String body = mockMvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return body.isEmpty() ? null : objectMapper.readTree(body);
    }

    private Session register(String email) throws Exception {
        JsonNode data = json(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentials(email, PASSWORD)), 201).get("data");
        return new Session(data.get("user_id").asText(), data.get("access_token").asText());
    }

    private static MockHttpServletRequestBuilder as(Session session, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + session.token());
    }

    private String createIngredient(Session session) throws Exception {
        return json(as(session, post("/ingredients"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"ingredient " + UUID.randomUUID() + "\", \"measurement_unit\": \"g\"}"), 200)
                .get("data").get("ingredient_id").asText();
    }

    private static String recipeBody(String name, String ingredientId) {
        return """
                {
                  "name": "%s",
                  "description": "Created by the sign-in flow test",
                  "cooking_time_minutes": 20,
                  "preparation_time_minutes": 10,
                  "ready_in_time_minutes": 30,
                  "servings": 2,
                  "ingredients": [
                    {"ingredient_id": "%s", "quantity": 100, "measurement_unit": "g", "preparation_method": ""}
                  ],
                  "steps": [{"instructions": "Cook it."}]
                }
                """.formatted(name, ingredientId);
    }

    @Test
    void register_ShouldReturnATokenThatSignsTheUserIn() throws Exception {
        Session session = register(newEmail());

        assertFalse(session.token().isBlank());
        mockMvc.perform(as(session, get("/users/{userId}/recipes", session.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    void login_ShouldSignInTheRegisteredUser_AndRejectAWrongPassword() throws Exception {
        String email = newEmail();
        Session registered = register(email);

        JsonNode data = json(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentials(email.toUpperCase(), PASSWORD)), 200).get("data");

        assertEquals(registered.userId(), data.get("user_id").asText());
        assertEquals("Bearer", data.get("token_type").asText());
        assertTrue(data.get("expires_in").asLong() > 0);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(email, "not the password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error_code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void register_ShouldRejectADuplicateEmailAndAWeakPassword() throws Exception {
        String email = newEmail();
        register(email);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(email, PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error_code").value("EMAIL_ALREADY_REGISTERED"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(newEmail(), "short")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error_code").value("PASSWORD_TOO_SHORT"));
    }

    @Test
    void requests_ShouldBeRejected_WithoutAValidToken() throws Exception {
        mockMvc.perform(get("/users/{userId}/recipes", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error_code").value("UNAUTHENTICATED"));

        mockMvc.perform(get("/users/{userId}/recipes", UUID.randomUUID())
                        .header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error_code").value("UNAUTHENTICATED"));

        // A token whose signature has been altered must not be accepted
        Session session = register(newEmail());
        String tampered = session.token().substring(0, session.token().length() - 4) + "AAAA";
        mockMvc.perform(get("/users/{userId}/recipes", session.userId())
                        .header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void recipes_ShouldBelongToTheirCreator() throws Exception {
        Session owner = register(newEmail());
        Session other = register(newEmail());
        String ingredientId = createIngredient(owner);

        String recipeId = json(as(owner, post("/recipes"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(recipeBody("Owner's Recipe", ingredientId)), 200)
                .get("data").get("recipe_id").asText();

        // It shows up in the owner's list and nobody else's
        mockMvc.perform(as(owner, get("/users/{userId}/recipes", owner.userId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.items[0].recipe_id").value(recipeId));
        mockMvc.perform(as(other, get("/users/{userId}/recipes", other.userId())))
                .andExpect(jsonPath("$.data.total").value(0));
        mockMvc.perform(as(other, get("/users/{userId}/recipes", owner.userId())))
                .andExpect(status().isForbidden());

        // Anyone can read it by its link, scaled and converted
        mockMvc.perform(get("/recipes/{recipeId}", recipeId).param("servings", "4").param("unit_system", "imperial"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Owner's Recipe"))
                .andExpect(jsonPath("$.data.servings").value(4))
                .andExpect(jsonPath("$.data.ingredients[0].measurement_unit").value("oz"))
                .andExpect(jsonPath("$.data.ingredients[0].quantity").value(7.05))
                .andExpect(jsonPath("$.data.steps[0].step_number").value(1));

        // Someone else can neither change nor delete it
        mockMvc.perform(as(other, put("/recipes/{recipeId}", recipeId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recipeBody("Hijacked", ingredientId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error_code").value("RECIPE_ACCESS_DENIED"));
        mockMvc.perform(as(other, delete("/recipes/{recipeId}", recipeId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/recipes/{recipeId}", recipeId))
                .andExpect(jsonPath("$.data.name").value("Owner's Recipe"));

        // The owner can do both
        mockMvc.perform(as(owner, put("/recipes/{recipeId}", recipeId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recipeBody("Renamed By Owner", ingredientId)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/recipes/{recipeId}", recipeId))
                .andExpect(jsonPath("$.data.name").value("Renamed By Owner"));
        mockMvc.perform(as(owner, delete("/recipes/{recipeId}", recipeId)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/recipes/{recipeId}", recipeId))
                .andExpect(status().isNotFound());
    }

    @Test
    void publicEndpoints_ShouldNotRequireSigningIn() throws Exception {
        mockMvc.perform(get("/units")).andExpect(status().isOk());
        mockMvc.perform(get("/recipes/{recipeId}", UUID.randomUUID())).andExpect(status().isNotFound());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void browserPreflight_ShouldBeAllowedFromTheFrontendOrigin() throws Exception {
        mockMvc.perform(options("/recipes")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk());
    }
}
