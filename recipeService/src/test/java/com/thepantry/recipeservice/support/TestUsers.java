package com.thepantry.recipeservice.support;

import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

public final class TestUsers {

    private TestUsers() {
    }

    /** Makes a MockMvc request arrive as if the given user had signed in. */
    public static RequestPostProcessor signedInAs(UUID userId) {
        return jwt().jwt(token -> token.subject(userId.toString()));
    }
}
