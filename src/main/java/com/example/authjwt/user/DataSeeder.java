package com.example.authjwt.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

/**
 * Seeds the in-memory H2 database with demo accounts on startup.
 *
 *   john@example.com  / password123  -> USER
 *   admin@example.com / admin123     -> USER + ADMIN
 *
 * Passwords are hashed with the PasswordEncoder bean (BCrypt) before storage.
 */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            users.save(new User("john@example.com", encoder.encode("password123"), Set.of(Role.USER)));
            users.save(new User("admin@example.com", encoder.encode("admin123"), Set.of(Role.USER, Role.ADMIN)));
            log.info("Seeded {} users. Try: john@example.com/password123 (USER), admin@example.com/admin123 (ADMIN)",
                    users.count());
        };
    }
}
