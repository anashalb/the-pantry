package com.thepantry.recipeservice.application.users;

import com.thepantry.recipeservice.domains.UserAccount;

import java.util.Optional;

public interface IUserAccountRepository {

    /**
     * Stores the account unless its email is already registered.
     *
     * @return true if the account was stored, false if the email was taken.
     */
    boolean saveIfEmailIsFree(UserAccount account);

    /**
     * @param email A normalized email, see {@link UserAccount#normalizeEmail(String)}.
     */
    Optional<UserAccount> findByEmail(String email);
}
