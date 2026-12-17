package com.thepantry.recipeservice.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * @param secret The key access tokens are signed with (at least 32 characters). When blank, a
 *               random key is generated at startup, which signs everyone out on each restart.
 * @param ttl    How long an access token stays valid.
 */
@ConfigurationProperties(prefix = "auth.jwt")
public record JwtProperties(String secret, Duration ttl) {

    public static final String ISSUER = "the-pantry";

    public JwtProperties {
        if (ttl == null) {
            ttl = Duration.ofHours(12);
        }
    }
}
