package com.thepantry.recipeservice.application.users;

import com.thepantry.recipeservice.application.users.login.InvalidCredentialsException;
import com.thepantry.recipeservice.application.users.login.LoginHandler;
import com.thepantry.recipeservice.application.users.registerUser.EmailAlreadyRegisteredException;
import com.thepantry.recipeservice.application.users.registerUser.RegisterUserHandler;
import com.thepantry.recipeservice.domains.IPasswordHasher;
import com.thepantry.recipeservice.domains.UserAccount;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import com.thepantry.recipeservice.infrastructure.security.BCryptPasswordHasher;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthHandlersTests {

    /** Keeps accounts in memory, with the same "first email wins" behaviour as the database. */
    private static class InMemoryAccounts implements IUserAccountRepository {
        final Map<String, UserAccount> byEmail = new HashMap<>();

        @Override
        public boolean saveIfEmailIsFree(UserAccount account) {
            return byEmail.putIfAbsent(account.getEmail(), account) == null;
        }

        @Override
        public Optional<UserAccount> findByEmail(String email) {
            return Optional.ofNullable(byEmail.get(email));
        }
    }

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final IPasswordHasher hasher = new BCryptPasswordHasher();
    private final ITokenIssuer tokenIssuer =
            userId -> new ITokenIssuer.IssuedToken("token-for-" + userId.getValue(), 3600);

    private final RegisterUserHandler registerHandler = new RegisterUserHandler(accounts, hasher, tokenIssuer);
    private final LoginHandler loginHandler = new LoginHandler(accounts, hasher, tokenIssuer);

    @Test
    void register_ShouldStoreTheAccountAndSignTheUserIn() {
        AuthDto result = registerHandler.handle(new CredentialsRequest("Cook@Example.com", "correct horse"));

        UserAccount stored = accounts.byEmail.get("cook@example.com");
        assertNotNull(stored);
        assertEquals(stored.getUserId().getValue(), result.userId());
        assertEquals("token-for-" + result.userId(), result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(3600, result.expiresIn());
    }

    @Test
    void register_ShouldRefuseAnEmailThatIsAlreadyRegistered_InAnyCase() {
        registerHandler.handle(new CredentialsRequest("cook@example.com", "correct horse"));

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> registerHandler.handle(new CredentialsRequest(" COOK@example.com", "another password")));

        assertTrue(accounts.byEmail.get("cook@example.com").passwordMatches("correct horse", hasher));
    }

    @Test
    void register_ShouldNotStoreAnything_WhenARuleIsBroken() {
        assertThrows(BusinessRuleException.class,
                () -> registerHandler.handle(new CredentialsRequest("cook@example.com", "short")));

        assertTrue(accounts.byEmail.isEmpty());
    }

    @Test
    void login_ShouldReturnATokenForTheSameUser_WhenCredentialsAreCorrect() {
        AuthDto registered = registerHandler.handle(new CredentialsRequest("cook@example.com", "correct horse"));

        AuthDto loggedIn = loginHandler.handle(new CredentialsRequest("  Cook@Example.com", "correct horse"));

        assertEquals(registered.userId(), loggedIn.userId());
        assertEquals("token-for-" + registered.userId(), loggedIn.accessToken());
    }

    @Test
    void login_ShouldFailTheSameWay_ForAWrongPasswordAndAnUnknownEmail() {
        registerHandler.handle(new CredentialsRequest("cook@example.com", "correct horse"));

        InvalidCredentialsException wrongPassword = assertThrows(InvalidCredentialsException.class,
                () -> loginHandler.handle(new CredentialsRequest("cook@example.com", "wrong password")));
        InvalidCredentialsException unknownEmail = assertThrows(InvalidCredentialsException.class,
                () -> loginHandler.handle(new CredentialsRequest("nobody@example.com", "correct horse")));

        assertEquals(wrongPassword.getMessage(), unknownEmail.getMessage());
    }

    @Test
    void login_ShouldFail_WhenFieldsAreMissing() {
        registerHandler.handle(new CredentialsRequest("cook@example.com", "correct horse"));

        assertThrows(InvalidCredentialsException.class,
                () -> loginHandler.handle(new CredentialsRequest(null, null)));
        assertThrows(InvalidCredentialsException.class,
                () -> loginHandler.handle(new CredentialsRequest("cook@example.com", null)));
    }

    @Test
    void credentialsRequest_ShouldNotExposeThePasswordWhenPrinted() {
        assertFalse(new CredentialsRequest("cook@example.com", "correct horse").toString().contains("correct horse"));
    }
}
