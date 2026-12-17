package com.thepantry.recipeservice.infrastructure.users;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface IUserAccountCrudRepository extends CrudRepository<UserAccountEntity, Long> {

    Optional<UserAccountEntity> findByEmail(String email);

    // ON CONFLICT makes "is the email free?" and the insert one atomic step
    @Modifying
    @Query(value = """
            INSERT INTO users.user_account (user_id, email, password_hash)
            VALUES (:userId, :email, :passwordHash)
            ON CONFLICT (email) DO NOTHING
            """, nativeQuery = true)
    int insertIfEmailIsFree(
            @Param("userId") UUID userId,
            @Param("email") String email,
            @Param("passwordHash") String passwordHash);
}
