package com.example.authjwt.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Step 2: UserRepository. Used by CustomUserDetailsService during login.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);
}
