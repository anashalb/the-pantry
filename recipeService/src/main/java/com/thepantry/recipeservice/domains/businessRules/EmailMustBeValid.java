package com.thepantry.recipeservice.domains.businessRules;

import com.thepantry.recipeservice.domains.common.IBusinessRule;

import java.util.regex.Pattern;

public class EmailMustBeValid implements IBusinessRule {

    private static final int MAX_EMAIL_LENGTH = 254;
    // Deliberately loose: something@domain.tld. Only delivering mail can prove an address is real.
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String email;

    public EmailMustBeValid(String email) {
        this.email = email;
    }

    @Override
    public boolean isBroken() {
        return email == null || email.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches();
    }

    @Override
    public String getCode() {
        return "INVALID_EMAIL";
    }

    @Override
    public String getMessage() {
        return "A valid email address is required";
    }
}
