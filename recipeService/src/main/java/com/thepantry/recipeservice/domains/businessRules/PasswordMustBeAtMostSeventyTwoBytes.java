package com.thepantry.recipeservice.domains.businessRules;

import com.thepantry.recipeservice.domains.common.IBusinessRule;

import java.nio.charset.StandardCharsets;

/**
 * BCrypt only reads the first 72 bytes of a password. Rejecting longer ones is safer than
 * silently ignoring the rest.
 */
public class PasswordMustBeAtMostSeventyTwoBytes implements IBusinessRule {

    private static final int MAX_PASSWORD_BYTES = 72;

    private final String password;

    public PasswordMustBeAtMostSeventyTwoBytes(String password) {
        this.password = password;
    }

    @Override
    public boolean isBroken() {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }

    @Override
    public String getCode() {
        return "PASSWORD_TOO_LONG";
    }

    @Override
    public String getMessage() {
        return "Password must be at most 72 bytes long";
    }
}
