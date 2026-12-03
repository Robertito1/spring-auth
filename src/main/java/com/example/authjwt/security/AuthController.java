package com.example.authjwt.security;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Section 7 - Login and token generation.
 *
 *   POST /api/auth/login  { "email": "...", "password": "..." }
 *
 * Flow: AuthController -> AuthenticationManager -> DaoAuthenticationProvider
 *       -> CustomUserDetailsService (+ UserRepository) and PasswordEncoder
 *       -> authenticated Authentication -> JwtService -> signed JWT returned to client.
 *
 * Because this controller calls AuthenticationManager directly, UsernamePasswordAuthenticationFilter
 * (form login) is NOT involved. A bad password throws BadCredentialsException, which
 * RestExceptionHandler turns into HTTP 401.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public record LoginRequest(String email, String password) {
    }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
    }

    @PostMapping("/login")
    public TokenResponse login(@RequestBody LoginRequest request) {
        // Step 1-3: an UNauthenticated token goes in, an authenticated one comes out (or an exception is thrown).
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));

        // Step 4-5: mint the JWT and hand it back.
        String token = jwtService.generateToken(authentication);
        return new TokenResponse(token, "Bearer", jwtService.getExpirationSeconds());
    }
}
