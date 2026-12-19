package com.estimateai.user.repository;

import com.estimateai.user.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            SELECT u FROM UserAccount u
            LEFT JOIN FETCH u.roles
            LEFT JOIN FETCH u.company
            WHERE lower(u.email) = lower(:email) AND u.deletedAt IS NULL
            """)
    Optional<UserAccount> findActiveByEmailWithRoles(@Param("email") String email);

    @Query("""
            SELECT u FROM UserAccount u
            LEFT JOIN FETCH u.roles
            LEFT JOIN FETCH u.company
            WHERE u.id = :id AND u.deletedAt IS NULL
            """)
    Optional<UserAccount> findActiveByIdWithRoles(@Param("id") UUID id);
}
