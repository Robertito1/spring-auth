package com.example.authjwt.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Section 3 - Main components of Spring Security, wired up in one place.
 *
 * Two authentication paths exist in this app (Section 10):
 *
 *   LOGIN  (POST /api/auth/login)      -> AuthenticationManager -> DaoAuthenticationProvider
 *                                         -> CustomUserDetailsService + PasswordEncoder
 *   EVERY OTHER REQUEST (Bearer token)  -> BearerTokenAuthenticationFilter -> JwtAuthenticationProvider
 *                                         -> JwtDecoder (signature + expiry) -> JwtAuthenticationConverter
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // enables @PreAuthorize for the admin route
public class SecurityConfig {

    private final SecretKey jwtSecret;

    public SecurityConfig(@Value("${app.jwt.secret}") String secret) {
        this.jwtSecret = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    // ------------------------------------------------------------------
    // 3.1 SecurityFilterChain - the security checkpoint at the entrance
    // ------------------------------------------------------------------
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityErrorHandlers errorHandlers) throws Exception {
        http
                // Section 11 - stateless: no HttpSession is used to remember the user between requests.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // The JWT travels in the Authorization header (browsers do not attach it automatically),
                // so CSRF protection can be disabled. Keep it ON if you ever move the token into a cookie.
                .csrf(csrf -> csrf.disable())
                // Needed only so the H2 web console can render its frames.
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))

                // 3.10 AuthorizationManager - the access rules, evaluated AFTER authentication.
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/api/public/**", "/h2-console/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())

                // Section 8 / 10 - OAuth2 Resource Server: installs BearerTokenAuthenticationFilter,
                // JwtAuthenticationProvider and uses our JwtDecoder bean to validate tokens.
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint(errorHandlers)
                        .accessDeniedHandler(errorHandlers))

                // 3.11 ExceptionTranslationFilter -> AuthenticationEntryPoint (401) / AccessDeniedHandler (403)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(errorHandlers)
                        .accessDeniedHandler(errorHandlers));

        return http.build();
    }

    // ------------------------------------------------------------------
    // 3.7 PasswordEncoder - BCrypt one-way hashing
    // ------------------------------------------------------------------
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ------------------------------------------------------------------
    // 3.3 AuthenticationManager (ProviderManager) + 3.4 AuthenticationProvider (DaoAuthenticationProvider)
    // Used ONLY by the login endpoint.
    // ------------------------------------------------------------------
    @Bean
    AuthenticationManager authenticationManager(CustomUserDetailsService userDetailsService,
                                                PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    // ------------------------------------------------------------------
    // JWT infrastructure (HS256 with a shared secret)
    // ------------------------------------------------------------------

    /** Used by JwtService to SIGN tokens at login. */
    @Bean
    JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecret));
    }

    /** Used by JwtAuthenticationProvider to VERIFY signature + expiry on every protected request. */
    @Bean
    JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(jwtSecret).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Turns the "roles" claim ["USER","ADMIN"] into authorities ROLE_USER, ROLE_ADMIN so hasRole() works. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
