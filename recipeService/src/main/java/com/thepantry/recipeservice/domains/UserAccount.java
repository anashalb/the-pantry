package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.businessRules.EmailMustBeValid;
import com.thepantry.recipeservice.domains.businessRules.PasswordMustBeAtLeastEightChars;
import com.thepantry.recipeservice.domains.businessRules.PasswordMustBeAtMostSeventyTwoBytes;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.domains.common.DomainModel;
import lombok.Getter;

import java.util.Locale;
import java.util.UUID;

/**
 * A person who can sign in. Only a hash of the password is ever held.
 */
@Getter
public class UserAccount extends DomainModel {

    private final UserId userId;
    private final String email;
    private final String passwordHash;

    private UserAccount(UserId userId, String email, String passwordHash) {
        this.userId = userId;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public static UserAccount register(String email, String rawPassword, IPasswordHasher passwordHasher)
            throws BusinessRuleException {
        String normalizedEmail = normalizeEmail(email);
        checkRule(new EmailMustBeValid(normalizedEmail));
        checkRule(new PasswordMustBeAtLeastEightChars(rawPassword));
        checkRule(new PasswordMustBeAtMostSeventyTwoBytes(rawPassword));

        return new UserAccount(new UserId(UUID.randomUUID()), normalizedEmail, passwordHasher.hash(rawPassword));
    }

    /** Rebuilds an account from stored state. */
    public static UserAccount reconstitute(UserId userId, String email, String passwordHash) {
        return new UserAccount(userId, email, passwordHash);
    }

    public boolean passwordMatches(String rawPassword, IPasswordHasher passwordHasher) {
        return rawPassword != null && passwordHasher.matches(rawPassword, passwordHash);
    }

    /** Emails identify accounts, so they are compared without regard to case or outer spaces. */
    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
