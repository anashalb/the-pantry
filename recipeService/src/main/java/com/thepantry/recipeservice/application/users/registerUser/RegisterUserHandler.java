package com.thepantry.recipeservice.application.users.registerUser;

import com.thepantry.recipeservice.application.users.AuthDto;
import com.thepantry.recipeservice.application.users.CredentialsRequest;
import com.thepantry.recipeservice.application.users.ITokenIssuer;
import com.thepantry.recipeservice.application.users.IUserAccountRepository;
import com.thepantry.recipeservice.domains.IPasswordHasher;
import com.thepantry.recipeservice.domains.UserAccount;
import com.thepantry.recipeservice.domains.common.BusinessRuleException;
import org.springframework.stereotype.Component;

@Component
public class RegisterUserHandler {

    private final IUserAccountRepository userAccountRepository;
    private final IPasswordHasher passwordHasher;
    private final ITokenIssuer tokenIssuer;

    public RegisterUserHandler(
            IUserAccountRepository userAccountRepository,
            IPasswordHasher passwordHasher,
            ITokenIssuer tokenIssuer) {
        this.userAccountRepository = userAccountRepository;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
    }

    /**
     * Creates an account and signs the new user in.
     */
    public AuthDto handle(CredentialsRequest request) throws BusinessRuleException, EmailAlreadyRegisteredException {
        UserAccount account = UserAccount.register(request.email(), request.password(), passwordHasher);

        if (!userAccountRepository.saveIfEmailIsFree(account)) {
            throw new EmailAlreadyRegisteredException();
        }

        return AuthDto.bearer(account.getUserId().getValue(), tokenIssuer.issue(account.getUserId()));
    }
}
