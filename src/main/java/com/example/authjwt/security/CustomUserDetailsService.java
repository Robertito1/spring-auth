package com.example.authjwt.security;

import com.example.authjwt.user.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Section 3.5 - UserDetailsService: the bridge between OUR users table and Spring Security.
 *
 * DaoAuthenticationProvider calls loadUserByUsername() during login, then compares the
 * submitted password against the returned UserDetails.getPassword() hash using the PasswordEncoder.
 *
 * Note: this is only used at LOGIN. Later requests carry a JWT and never hit the database.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public CustomUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        var user = users.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("No user with email " + email));

        // Section 3.6 - UserDetails: username, password hash, authorities, account status.
        return User.withUsername(user.getEmail())
                .password(user.getPassword())
                .authorities(user.getRoles().stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                        .toList())
                .disabled(!user.isEnabled())
                .build();
    }
}
