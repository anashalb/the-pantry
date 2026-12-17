package com.thepantry.recipeservice.application.users.login;

public class InvalidCredentialsException extends RuntimeException {

    // One message for an unknown email and a wrong password, so a caller cannot tell which emails exist
    public InvalidCredentialsException() {
        super("Email or password is incorrect");
    }
}
