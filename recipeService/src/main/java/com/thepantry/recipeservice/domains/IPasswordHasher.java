package com.thepantry.recipeservice.domains;

/**
 * Turns a password into a one-way hash for storage. Implemented in infrastructure.
 */
public interface IPasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}
