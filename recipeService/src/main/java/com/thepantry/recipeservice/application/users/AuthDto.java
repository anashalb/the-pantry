package com.thepantry.recipeservice.application.users;

import java.util.UUID;

public record AuthDto(UUID userId, String accessToken, String tokenType, long expiresIn) {

    public static AuthDto bearer(UUID userId, ITokenIssuer.IssuedToken token) {
        return new AuthDto(userId, token.value(), "Bearer", token.expiresInSeconds());
    }
}
