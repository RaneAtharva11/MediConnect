package com.mediconnect.user.repository;

import com.mediconnect.user.entity.User;
import com.mediconnect.user.entity.Role;
import com.mediconnect.user.entity.AccountStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    @Modifying
    @Query("update User u set u.tokenVersion = u.tokenVersion + 1 where u.id = :id and u.tokenVersion = :version")
    int revokeTokens(UUID id, long version);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByEmailIgnoreCaseAndAccountStatus(
            String email,
            AccountStatus accountStatus
    );

    boolean existsByRole(Role role);
}
