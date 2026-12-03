# auth-jwt — Spring Security + JWT teaching project

A minimal Spring Boot application that demonstrates the concepts in `content.md`:
stateless JWT authentication, role-based authorization, and the Spring Security
component model. Everything security-related lives in **one package** so it is
easy to walk through during a presentation.

## Run it

```bash
./mvnw spring-boot:run          # Linux / macOS / Git Bash
mvnw.cmd spring-boot:run        # Windows cmd / PowerShell
```

Requires a JDK 21+ on the PATH. The Maven wrapper downloads Maven for you.

- API: `http://localhost:8080`
- H2 console: `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:authdb`, user `sa`, empty password)

## Demo users (seeded on startup)

| Email               | Password      | Roles        |
| ------------------- | ------------- | ------------ |
| `john@example.com`  | `password123` | USER         |
| `admin@example.com` | `admin123`    | USER, ADMIN  |

Passwords are stored as BCrypt hashes — open the H2 console and look at the `USERS` table.

## The three routes

| Route                      | Rule                      | Expected outcome                          |
| -------------------------- | ------------------------- | ----------------------------------------- |
| `GET /api/public/hello`    | `permitAll()`             | 200 for everyone, no token needed         |
| `GET /api/user/me`         | `authenticated()`         | 401 without token, 200 with any valid JWT |
| `GET /api/admin/dashboard` | `hasRole("ADMIN")`        | 403 for John, 200 for admin               |
| `POST /api/auth/login`     | `permitAll()`             | returns a signed JWT                      |

Run `./demo.sh` to exercise all of them with curl, or by hand:

```bash
# 1. Public
curl http://localhost:8080/api/public/hello

# 2. Protected without a token -> 401 (AuthenticationEntryPoint)
curl -i http://localhost:8080/api/user/me

# 3. Login as John -> JWT
curl -H "Content-Type: application/json" \
     -d '{"email":"john@example.com","password":"password123"}' \
     http://localhost:8080/api/auth/login

# 4. Use the token -> 200
curl -H "Authorization: Bearer <token>" http://localhost:8080/api/user/me

# 5. John tries admin -> 403 (AccessDeniedHandler)
curl -i -H "Authorization: Bearer <token>" http://localhost:8080/api/admin/dashboard

# 6. Login as admin and repeat step 5 -> 200
```

Paste any token into https://jwt.io to see the three parts: header, payload (`sub`, `roles`, `iat`, `exp`), signature.

## Project layout

```
src/main/java/com/example/authjwt
├── AuthJwtApplication.java
├── user/                         # plain JPA, knows nothing about security
│   ├── User.java                 #   step 1  – User entity
│   ├── Role.java                 #           – USER / ADMIN enum
│   ├── UserRepository.java       #   step 2  – UserRepository
│   └── DataSeeder.java           #           – seeds the two demo users (BCrypt)
├── security/                     # ALL Spring Security components
│   ├── SecurityConfig.java       #   steps 4,5,6,9 – SecurityFilterChain, PasswordEncoder,
│   │                             #     AuthenticationManager, JwtEncoder/JwtDecoder, authority mapping
│   ├── CustomUserDetailsService  #   step 3  – bridge between the users table and Spring Security
│   ├── JwtService.java           #   step 8  – generates and signs the access token
│   ├── AuthController.java       #   step 10 – POST /api/auth/login
│   ├── SecurityErrorHandlers     #   3.11    – AuthenticationEntryPoint (401) + AccessDeniedHandler (403)
│   └── RestExceptionHandler      #           – maps a failed login to 401 instead of 500
└── web/
    └── DemoController.java       #   step 11 – the three demo routes
```

## Mapping content.md concepts to code

| Concept (content.md)               | Where it lives                                                                  |
| ---------------------------------- | ------------------------------------------------------------------------------- |
| 3.1 SecurityFilterChain            | `SecurityConfig.securityFilterChain()`                                          |
| 3.2 BearerTokenAuthenticationFilter | installed by `.oauth2ResourceServer(...)`; visible in the startup DEBUG log     |
| 3.3 AuthenticationManager          | `SecurityConfig.authenticationManager()` → `ProviderManager`                    |
| 3.4 DaoAuthenticationProvider      | created in the same bean, used only for login                                   |
| 3.5 / 3.6 UserDetailsService / UserDetails | `CustomUserDetailsService`                                              |
| 3.7 PasswordEncoder                | `SecurityConfig.passwordEncoder()` (BCrypt), used by `DataSeeder` and the provider |
| 3.8 / 3.9 SecurityContextHolder / Authentication | `DemoController.me()` (injected) and `adminDashboard()` (static access) |
| 3.10 AuthorizationManager          | `.authorizeHttpRequests(...)` rules + `@PreAuthorize` on the admin route         |
| 3.11 AuthenticationEntryPoint / AccessDeniedHandler | `SecurityErrorHandlers`                                         |
| 7 Login flow                       | `AuthController.login()` → `AuthenticationManager` → `JwtService`               |
| 8 / 10 Protected request flow      | `BearerTokenAuthenticationFilter` → `JwtAuthenticationProvider` → `JwtDecoder` bean → `JwtAuthenticationConverter` |
| 11 Stateless configuration         | `SessionCreationPolicy.STATELESS` + `csrf.disable()` in `SecurityConfig`        |

## Filters in the chain at startup

`logging.level.org.springframework.security=DEBUG` is enabled so the console prints the
filters that every request passes through, in order:

```
DisableEncodeUrlFilter
WebAsyncManagerIntegrationFilter
SecurityContextHolderFilter
HeaderWriterFilter
LogoutFilter
BearerTokenAuthenticationFilter      <- extracts the JWT, delegates to AuthenticationManager
AuthenticationFilter
RequestCacheAwareFilter
SecurityContextHolderAwareRequestFilter
AnonymousAuthenticationFilter        <- gives unauthenticated requests an "anonymous" identity
SessionManagementFilter
ExceptionTranslationFilter           <- turns exceptions into 401 / 403
AuthorizationFilter                  <- applies the authorizeHttpRequests rules
```

Notice there is **no** `UsernamePasswordAuthenticationFilter`: the login endpoint is a plain
controller that calls `AuthenticationManager` directly (see Section 3.2 note in `content.md`).

## Things worth pointing out live

- **401 vs 403**: no/invalid token → 401 (`AuthenticationEntryPoint`); valid token, wrong role → 403 (`AccessDeniedHandler`).
- **Tampering**: append a character to the token or change the payload → signature check fails → 401.
- **Expiry**: `app.jwt.expiration-seconds` is 900 (15 min). Set it to `10` in `application.properties`, restart, wait, and watch the token get rejected.
- **No DB hit on protected requests**: enable `spring.jpa.show-sql=true`; only `/api/auth/login` queries the `users` table.
- **Roles in the token**: `JwtService` writes `"roles":["USER"]`; `JwtAuthenticationConverter` turns that into `ROLE_USER` so `hasRole("ADMIN")` works.

## Not covered (deliberately kept simple)

Refresh tokens, registration, token revocation, and RS256 key pairs. The HS256 secret is in
`application.properties` for convenience only — in a real app it comes from a secret manager.
