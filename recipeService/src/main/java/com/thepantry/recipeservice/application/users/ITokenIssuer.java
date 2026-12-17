package com.thepantry.recipeservice.application.users;

import com.thepantry.recipeservice.domains.UserId;

/**
 * Issues the access token a signed-in user presents with each request.
 */
public interface ITokenIssuer {

    IssuedToken issue(UserId userId);

    record IssuedToken(String value, long expiresInSeconds) {
    }
}
