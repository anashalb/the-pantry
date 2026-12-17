package com.thepantry.recipeservice.controllers;

import com.thepantry.recipeservice.domains.UserId;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

/**
 * Reads the signed-in user from the access token of the current request.
 */
final class CurrentUser {

    private CurrentUser() {
    }

    // The subject is always a user id: the service only accepts tokens it issued itself
    static UserId from(Jwt jwt) {
        return new UserId(UUID.fromString(jwt.getSubject()));
    }
}
