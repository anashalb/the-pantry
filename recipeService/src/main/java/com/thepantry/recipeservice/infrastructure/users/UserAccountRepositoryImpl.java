package com.thepantry.recipeservice.infrastructure.users;

import com.thepantry.recipeservice.application.users.IUserAccountRepository;
import com.thepantry.recipeservice.domains.UserAccount;
import com.thepantry.recipeservice.domains.UserId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class UserAccountRepositoryImpl implements IUserAccountRepository {

    private final IUserAccountCrudRepository userAccountCrudRepository;

    public UserAccountRepositoryImpl(IUserAccountCrudRepository userAccountCrudRepository) {
        this.userAccountCrudRepository = userAccountCrudRepository;
    }

    @Override
    @Transactional
    public boolean saveIfEmailIsFree(UserAccount account) {
        return userAccountCrudRepository.insertIfEmailIsFree(
                account.getUserId().getValue(), account.getEmail(), account.getPasswordHash()) == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findByEmail(String email) {
        return userAccountCrudRepository.findByEmail(email)
                .map(entity -> UserAccount.reconstitute(
                        new UserId(entity.getUserId()), entity.getEmail(), entity.getPasswordHash()));
    }
}
