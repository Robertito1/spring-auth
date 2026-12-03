package com.example.authjwt.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.Map;

/**
 * Three routes that demonstrate the three access levels configured in SecurityConfig:
 *
 *   GET /api/public/hello   -> permitAll()        anyone, no token needed
 *   GET /api/user/me        -> authenticated()    any valid JWT (USER or ADMIN)
 *   GET /api/admin/dashboard-> hasRole("ADMIN")   only tokens carrying the ADMIN role
 *
 * By the time a request reaches this controller, Spring Security has already
 * authenticated it and authorized it. The controller only does business logic.
 */
@RestController
@RequestMapping("/api")
public class DemoController {

    /** Free access. SecurityContextHolder holds an anonymous Authentication here. */
    @GetMapping("/public/hello")
    public Map<String, String> publicHello() {
        return Map.of("message", "Hello! This endpoint is public - no token required.");
    }

    /**
     * Authenticated access. Spring injects the Authentication that
     * JwtAuthenticationProvider placed into SecurityContextHolder for this request.
     */
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/user/me")
    public Map<String, Object> me(Authentication authentication) {
        return Map.of(
                "message", "You are authenticated.",
                "principal", authentication.getName(),
                "authorities", authentication.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority).toList(),
                "authenticated", authentication.isAuthenticated());
    }

    /**
     * Admin access. Protected twice to show both styles:
     *   - URL rule in SecurityConfig: requestMatchers("/api/admin/**").hasRole("ADMIN")
     *   - Method security:            @PreAuthorize("hasRole('ADMIN')")
     */
    @GetMapping("/admin/dashboard")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> adminDashboard() {
        // Alternative to method injection: read the current user from SecurityContextHolder directly.
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Map.of(
                "message", "Welcome to the admin dashboard, " + authentication.getName(),
                "secret", "Only ADMIN users can see this.");
    }
}
