# auth-jwt

A stateless authentication API built with Spring Boot, Spring Security, and JWT.
It provides a public endpoint, an authenticated endpoint, and an
administrator-only endpoint to demonstrate how login credentials and bearer
tokens are handled.

## What this project demonstrates

- JWT login for a REST API
- Password verification with BCrypt
- Stateless request authentication with bearer tokens
- Role-based authorization with `USER` and `ADMIN`
- Custom `401 Unauthorized` and `403 Forbidden` responses
- An in-memory H2 database for development and demonstration
- Interactive API documentation with OpenAPI and Swagger UI

## Technology

- Java 21
- Spring Boot 4
- Spring Security
- Spring OAuth2 resource server
- Spring Data JPA
- H2 Database
- Nimbus JOSE/JWT
- springdoc-openapi
- Maven Wrapper

## Run locally

### Prerequisites

- JDK 21 or newer
- A terminal
- `curl` for the command-line examples

### Start the application

**macOS, Linux, or Git Bash**

```bash
./mvnw spring-boot:run
```

**Windows Command Prompt or PowerShell**

```powershell
mvnw.cmd spring-boot:run
```

The application starts at `http://localhost:8080`.

The development environment also provides:

| Resource | Address |
| --- | --- |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| H2 Console | http://localhost:8080/h2-console |

For the H2 console, use:

- JDBC URL: `jdbc:h2:mem:authdb`
- User name: `sa`
- Password: leave empty

The database is in memory and is recreated whenever the application starts.

## Demo accounts

| Email | Password | Roles |
| --- | --- | --- |
| `john@example.com` | `password123` | `USER` |
| `admin@example.com` | `admin123` | `USER`, `ADMIN` |

Passwords are stored in H2 as BCrypt hashes, not as plain text.

## API endpoints

| Method | Endpoint | Access |
| --- | --- | --- |
| `POST` | `/api/auth/login` | Public |
| `GET` | `/api/public/hello` | Public |
| `GET` | `/api/user/me` | Any authenticated user |
| `GET` | `/api/admin/dashboard` | Users with the `ADMIN` role |

### Log in

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"john@example.com","password":"password123"}'
```

The response contains an access token and its lifetime:

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

Use the token in the `Authorization` header:

```text
Authorization: Bearer <jwt>
```

### Call the public endpoint

```bash
curl http://localhost:8080/api/public/hello
```

### Call an authenticated endpoint

```bash
curl http://localhost:8080/api/user/me \
  -H "Authorization: Bearer <jwt>"
```

### Call the administrator endpoint

```bash
curl http://localhost:8080/api/admin/dashboard \
  -H "Authorization: Bearer <jwt>"
```

## Try the complete flow

The included script starts at the public endpoint, tries invalid credentials,
logs in as both demo users, and demonstrates token and role errors:

```bash
./demo.sh
```

The script requires Bash and `curl`. On Windows, run it in Git Bash.

You can also run the calls manually. A complete PowerShell example is:

```powershell
$body = @{
  email = "admin@example.com"
  password = "admin123"
} | ConvertTo-Json

$login = Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8080/api/auth/login" `
  -ContentType "application/json" `
  -Body $body

Invoke-RestMethod `
  -Uri "http://localhost:8080/api/admin/dashboard" `
  -Headers @{ Authorization = "Bearer $($login.accessToken)" }
```

## Authentication flow

### Login

1. `POST /api/auth/login` receives an email and password.
2. `AuthController` creates an unauthenticated `UsernamePasswordAuthenticationToken`.
3. `AuthenticationManager` passes the request to `DaoAuthenticationProvider`.
4. `CustomUserDetailsService` loads the user from the JPA repository.
5. `BCryptPasswordEncoder` compares the submitted password with the stored hash.
6. `JwtService` creates a signed HS256 token containing the subject and roles.
7. The API returns the token to the caller.

Invalid login credentials produce `401 Unauthorized`.

### Protected requests

1. The client sends the JWT as a bearer token.
2. `BearerTokenAuthenticationFilter` extracts the token.
3. The JWT decoder verifies the HS256 signature and expiration time.
4. The JWT authentication converter changes claims such as `roles=["ADMIN"]`
   into Spring authorities such as `ROLE_ADMIN`.
5. Spring Security applies the route authorization rule.

Subsequent protected requests do not query the database.

## Authorization behavior

| Situation | HTTP status |
| --- | --- |
| Missing or invalid bearer token | `401 Unauthorized` |
| Expired or tampered token | `401 Unauthorized` |
| Valid token without the required role | `403 Forbidden` |
| Valid token with the required role | `200 OK` |

The application distinguishes authentication from authorization:

- `401` means it could not establish or verify an identity.
- `403` means it established an identity but denied the requested operation.

## Project structure

```text
src/main/java/com/example/authjwt
├── AuthJwtApplication.java
├── OpenApiConfig.java
├── security/
│   ├── AuthController.java
│   ├── CustomUserDetailsService.java
│   ├── JwtService.java
│   ├── RestExceptionHandler.java
│   ├── SecurityConfig.java
│   └── SecurityErrorHandlers.java
├── user/
│   ├── DataSeeder.java
│   ├── Role.java
│   ├── User.java
│   └── UserRepository.java
└── web/
    └── DemoController.java
```

### Important classes

- `SecurityConfig` defines the security filter chain, route rules, password
  encoder, authentication manager, JWT encoder, and JWT decoder.
- `AuthController` validates login credentials and returns a JWT.
- `CustomUserDetailsService` adapts JPA users to Spring Security's
  `UserDetails` interface.
- `JwtService` creates signed tokens and sets subject, roles, issue time, and
  expiration claims.
- `DemoController` provides the public, authenticated, and administrator routes.
- `SecurityErrorHandlers` produces JSON `401` and `403` responses.
- `RestExceptionHandler` converts login authentication failures into `401`
  responses.
- `DataSeeder` creates the two demo accounts at startup.

## Configuration

JWT and database settings are in
`src/main/resources/application.properties`.

```properties
spring.datasource.url=jdbc:h2:mem:authdb
spring.h2.console.enabled=true

app.jwt.secret=<secret>
app.jwt.expiration-seconds=900
```

The default token lifetime is 900 seconds (15 minutes).

The configured secret is suitable only for local development. In a deployed
application, load the secret from an environment variable or secret manager and
do not commit it to source control. The secret must be at least 32 bytes for
HS256.

To shorten the lifetime while testing, change `app.jwt.expiration-seconds`,
restart the application, and log in again.

## Security notes

- The JWT payload is Base64URL-encoded, not encrypted. It should not contain
  sensitive or private data.
- The shared HS256 secret signs and verifies tokens. Anyone who knows the secret
  can create valid tokens.
- CSRF is disabled because the API uses bearer tokens and does not rely on
  browser-managed session cookies.
- The app uses no server session between requests:
  `SessionCreationPolicy.STATELESS`.
- This project is an educational reference API, not a production authentication
  system. A production service would normally add HTTPS, secure secret
  management, key rotation, token revocation or short-lived access tokens,
  refresh-token handling, rate limiting, and stricter account security.

## Build and test

Build the application:

```bash
./mvnw package
```

Run tests:

```bash
./mvnw test
```

On Windows, replace `./mvnw` with `mvnw.cmd`.
