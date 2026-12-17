package com.thepantry.recipeservice.domains.businessRules;

import com.thepantry.recipeservice.domains.common.IBusinessRule;

public class PasswordMustBeAtLeastEightChars implements IBusinessRule {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final String password;

    public PasswordMustBeAtLeastEightChars(String password) {
        this.password = password;
    }

    @Override
    public boolean isBroken() {
        return password == null || password.length() < MIN_PASSWORD_LENGTH;
    }

    @Override
    public String getCode() {
        return "PASSWORD_TOO_SHORT";
    }

    @Override
    public String getMessage() {
        return "Password must be at least eight characters long";
    }
}
