package com.mediconnect.user.repository;

import com.mediconnect.user.entity.User;
import com.mediconnect.user.entity.Role;
import com.mediconnect.user.entity.AccountStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByEmailIgnoreCaseAndAccountStatus(
            String email,
            AccountStatus accountStatus
    );

    boolean existsByRole(Role role);
}