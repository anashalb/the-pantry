package com.thepantry.recipeservice.application.users;

public record CredentialsRequest(String email, String password) {

    // Never let a password reach a log through toString()
    @Override
    public String toString() {
        return "CredentialsRequest[email=" + email + ", password=<hidden>]";
    }
}
