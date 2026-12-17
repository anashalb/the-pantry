package com.thepantry.recipeservice.application.users.login;

import com.thepantry.recipeservice.application.users.AuthDto;
import com.thepantry.recipeservice.application.users.CredentialsRequest;
import com.thepantry.recipeservice.application.users.ITokenIssuer;
import com.thepantry.recipeservice.application.users.IUserAccountRepository;
import com.thepantry.recipeservice.domains.IPasswordHasher;
import com.thepantry.recipeservice.domains.UserAccount;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class LoginHandler {

    private final IUserAccountRepository userAccountRepository;
    private final IPasswordHasher passwordHasher;
    private final ITokenIssuer tokenIssuer;

    // Checked when the email is unknown, so that case takes as long as a wrong password does
    private final String decoyPasswordHash;

    public LoginHandler(
            IUserAccountRepository userAccountRepository,
            IPasswordHasher passwordHasher,
            ITokenIssuer tokenIssuer) {
        this.userAccountRepository = userAccountRepository;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
        this.decoyPasswordHash = passwordHasher.hash("decoy-password-never-matches");
    }

    public AuthDto handle(CredentialsRequest request) throws InvalidCredentialsException {
        String email = UserAccount.normalizeEmail(request.email());
        Optional<UserAccount> account = email == null ? Optional.empty() : userAccountRepository.findByEmail(email);

        if (account.isEmpty()) {
            if (request.password() != null) {
                passwordHasher.matches(request.password(), decoyPasswordHash);
            }
            throw new InvalidCredentialsException();
        }

        if (!account.get().passwordMatches(request.password(), passwordHasher)) {
            throw new InvalidCredentialsException();
        }

        return AuthDto.bearer(account.get().getUserId().getValue(), tokenIssuer.issue(account.get().getUserId()));
    }
}
