package com.thepantry.recipeservice.domains;

import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.security.BCryptPasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class UserAccountTests {

    private final IPasswordHasher hasher = new BCryptPasswordHasher();

    @Test
    void register_ShouldNormalizeEmailAndStoreOnlyAHashOfThePassword() {
        UserAccount account = UserAccount.register("  Cook@Example.COM ", "correct horse", hasher);

        assertEquals("cook@example.com", account.getEmail());
        assertNotNull(account.getUserId());
        assertNotEquals("correct horse", account.getPasswordHash());
        assertFalse(account.getPasswordHash().contains("correct horse"));
        assertTrue(account.getPasswordHash().startsWith("$2"), "Expected a BCrypt hash");
    }

    @Test
    void register_ShouldGiveEachAccountItsOwnIdAndSalt() {
        UserAccount first = UserAccount.register("a@example.com", "same password", hasher);
        UserAccount second = UserAccount.register("b@example.com", "same password", hasher);

        assertNotEquals(first.getUserId(), second.getUserId());
        assertNotEquals(first.getPasswordHash(), second.getPasswordHash());
    }

    @Test
    void passwordMatches_ShouldAcceptOnlyTheRegisteredPassword() {
        UserAccount account = UserAccount.register("cook@example.com", "correct horse", hasher);

        assertTrue(account.passwordMatches("correct horse", hasher));
        assertFalse(account.passwordMatches("Correct horse", hasher));
        assertFalse(account.passwordMatches("", hasher));
        assertFalse(account.passwordMatches(null, hasher));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "no-at-sign", "@example.com", "cook@", "cook@example", "two words@example.com"})
    void register_ShouldRejectAnInvalidEmail(String email) {
        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> UserAccount.register(email, "correct horse", hasher));

        assertEquals("INVALID_EMAIL", exception.getBrokenRule().getCode());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "short", "7 chars"})
    void register_ShouldRejectAShortPassword(String password) {
        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> UserAccount.register("cook@example.com", password, hasher));

        assertEquals("PASSWORD_TOO_SHORT", exception.getBrokenRule().getCode());
    }

    @Test
    void register_ShouldRejectAPasswordLongerThanBCryptReads() {
        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> UserAccount.register("cook@example.com", "x".repeat(73), hasher));

        assertEquals("PASSWORD_TOO_LONG", exception.getBrokenRule().getCode());
        assertDoesNotThrow(() -> UserAccount.register("cook@example.com", "x".repeat(72), hasher));
    }
}
