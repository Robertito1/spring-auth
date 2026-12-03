**Presentation Module:** Spring Boot Security and JWT

**Example Project:** Social Media Feed Application

**Focus:** Architecture, concepts, components and request lifecycle

---

# PART 1 — SPRING SECURITY ARCHITECTURE

## 1. What is Spring Security?

Spring Security is a Java security framework that provides authentication, authorization and protection against common security attacks for Spring applications.

It integrates with Spring Boot to protect application resources, including REST APIs, web pages and individual Java methods.

Its two fundamental responsibilities are:

### Authentication — Who are you?

Authentication verifies the identity of a user.

**Social media example:**

John wants to log into our social media application.

- John enters his email and password.
- The application checks whether the credentials are valid.
- If they match an existing user, John is authenticated.

### Authorization — What are you allowed to do?

Authorization determines what an authenticated user is permitted to access or perform.

**Social media example:**

- John can view the social media feed.
- John can create a post.
- John cannot access administrative endpoints.
- An ADMIN user can access administrative operations.

### Authentication vs Authorization

| Authentication | Authorization |
| --- | --- |
| Verifies identity | Checks permissions |
| Happens before access decisions | Happens after authentication |
| Who are you? | What can you do? |
| Example: John logs in | Example: John creates a post |

**Key takeaway:** Authentication establishes identity. Authorization determines access.

---

## 2. Understanding Spring Security Architecture

Spring Security uses a filter-based architecture.

Incoming HTTP requests pass through a security filter chain before reaching the application's controllers.

The filters intercept requests and perform security-related operations such as authentication, authorization and protection against attacks.

### High-level architecture

```
       CLIENT
  (Browser / Mobile App)
           |
           | HTTP Request
           v
  +----------------------+
  |  Spring Security     |
  |  Filter Architecture |
  +----------------------+
           |
           v
  +----------------------+
  | Authentication       |
  | Who is the user?     |
  +----------------------+
           |
           v
  +----------------------+
  | Authorization        |
  | Is access permitted? |
  +----------------------+
           |
           v
  +----------------------+
  | Spring MVC           |
  | Controller           |
  +----------------------+
           |
           v
  +----------------------+
  | Service Layer        |
  +----------------------+
           |
           v
  +----------------------+
  | Repository Layer     |
  +----------------------+
           |
           v
        DATABASE
```

**Important:** Authentication and authorization are security responsibilities. The controller and service layers handle the application's business functionality.

### The big picture

![image.png](image.png)

### Example: Social media feed

John wants to view the social media feed.

`GET /api/posts/feed`

Before the request reaches `PostController`, Spring Security checks:

1. Is John authenticated?
2. Does he have permission to access the feed?
3. Is the request allowed under the application's security rules?

If the request passes these checks, it reaches the controller.

If not, Spring Security rejects the request.

---

## 3. Main Components of Spring Security

Understanding the components is important because they work together to implement authentication and authorization.

### 3.1 SecurityFilterChain

**Responsibility:** Defines the security filters and rules applied to incoming HTTP requests.

Think of it as the security checkpoint at the entrance of your application.

Example:

- `/api/auth/**` — Public endpoints.
- `/api/posts/**` — Requires authentication.
- `/api/admin/**` — Requires ADMIN role.

### 3.2 Security Filters

**Responsibility:** Intercept and process HTTP requests.

Some important filters include:

| Filter | Responsibility |
| --- | --- |
| UsernamePasswordAuthenticationFilter | Processes username/password form login |
| BasicAuthenticationFilter | Processes HTTP Basic authentication |
| BearerTokenAuthenticationFilter | Processes OAuth2 bearer tokens, commonly JWTs |
| ExceptionTranslationFilter | Handles authentication and authorization exceptions |
| AuthorizationFilter | Evaluates request authorization |

Not every application uses every filter. The filters depend on the security configuration.

**Note:** In our login flow (Part 4), the login endpoint is a controller that calls AuthenticationManager directly, so UsernamePasswordAuthenticationFilter is not involved. That filter handles form-login posts.

### 3.3 AuthenticationManager

**Responsibility:** Coordinates the authentication process.

It receives an authentication request and delegates it to an appropriate AuthenticationProvider.

In practice, the usual implementation is `ProviderManager`, which loops through its AuthenticationProviders until one can authenticate the request.

Think of it as the authentication coordinator.

### 3.4 AuthenticationProvider

**Responsibility:** Performs the actual authentication.

For username/password authentication, a common implementation is `DaoAuthenticationProvider`.

It:

1. Retrieves the user through UserDetailsService.
2. Verifies the password through PasswordEncoder.
3. Returns an authenticated Authentication object if successful.

Different authentication mechanisms can use different providers.

### 3.5 UserDetailsService

**Responsibility:** Loads user information from the application.

It provides the bridge between your user database and Spring Security.

Important method:

```
UserDetails loadUserByUsername(String username);
```

**Social media example:**

When John logs in, UserDetailsService retrieves his account from the users table.

### 3.6 UserDetails

**Responsibility:** Represents the user's security-related information.

It contains information such as:

- Username.
- Password hash.
- Granted authorities.
- Account status.

Spring Security uses this information during authentication.

### 3.7 PasswordEncoder

**Responsibility:** Hashes passwords and verifies submitted passwords against stored hashes.

Example:

```
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

Never store plain-text passwords in your database.

BCrypt is a one-way password hashing algorithm, not encryption.

### 3.8 SecurityContextHolder and SecurityContext

These components hold and provide access to the current authenticated user's security information.

Their relationship:

```
SecurityContextHolder
       |
       v
SecurityContext
       |
       v
Authentication
       |
       +--- Principal (who is the user?)
       |
       +--- Authorities (what permissions?)
       |
       +--- Authenticated (is authentication successful?)
```

**Social media example:**

When John successfully authenticates, Spring Security makes his Authentication object available through the SecurityContext.

### 3.9 Authentication

Represents the authenticated user's identity and authorities.

It typically contains:

- Principal — User identity.
- Authorities — Roles and permissions.
- Authenticated — Whether authentication succeeded.
- Credentials — Authentication credentials, where applicable.

### 3.10 AuthorizationManager

**Responsibility:** Evaluates whether a user has permission to access a resource.

Example:

```
.requestMatchers("/api/admin/**").hasRole("ADMIN")
.anyRequest().authenticated()
```

### 3.11 ExceptionTranslationFilter

**Responsibility:** Handles security exceptions and translates them into appropriate HTTP responses or authentication actions.

Two important components:

| Component | Responsibility |
| --- | --- |
| AuthenticationEntryPoint | Handles unauthenticated access, commonly HTTP 401 |
| AccessDeniedHandler | Handles authenticated users without sufficient permissions, commonly HTTP 403 |

### 3.12 DelegatingFilterProxy and FilterChainProxy

These components connect Spring Security to the Java Servlet architecture.

- `DelegatingFilterProxy` delegates from the servlet container to a Spring-managed filter.
- `FilterChainProxy` selects and manages the appropriate SecurityFilterChain.

They are mostly framework infrastructure rather than components you need to implement yourself.

### The architecture in one diagram

![](image2.png)

---

# PART 2 — STATELESS AUTHENTICATION

## 4. What Is Stateless Authentication?

Stateless authentication is an authentication approach where the server does not rely on a stored HTTP session to remember an authenticated user between requests.

Instead, the client provides authentication credentials with each protected request.

The server validates those credentials and establishes the authenticated identity for that request.

### What is a session?

In traditional session-based authentication:

1. User logs in.
2. Server creates a session.
3. Server stores authentication information in the session.
4. Client receives a session ID.
5. Client sends that session ID with subsequent requests.
6. Server retrieves the session to identify the user.

The server maintains the authenticated session state.

### What does stateless mean?

In stateless authentication:

1. User logs in.
2. Server verifies credentials.
3. Server issues an authentication token.
4. Client stores the token.
5. Client sends the token with every protected request.
6. Server validates the token and establishes the user's identity.

The server does not need to maintain an HTTP session for authentication.

### Session-based vs Stateless authentication

| Session-based | Stateless |
| --- | --- |
| Server maintains HTTP session state | No HTTP authentication session required |
| Client sends session ID | Client sends authentication token |
| Server retrieves session | Server validates credentials/token |
| Authentication state persists in session | Identity is reconstructed for each request |
| Session management required | Token lifecycle management required |

**Important:** Stateless does not mean the application has no database or server-side state. User accounts, posts, permissions and other business information still live in the database.

---

# PART 3 — JSON WEB TOKEN (JWT)

## 5. What Is JWT?

JWT stands for **JSON Web Token**.

It is a compact, digitally signed token that carries information (claims) about a user or another subject.

JWT is commonly used to implement stateless authentication in REST APIs.

Think of it as a digitally signed identity pass.

Instead of sending an email and password with every request, the client sends a JWT.

### Why use JWT?

In our social media application:

- John logs in once with his credentials.
- The server issues a JWT.
- John uses that token to access protected endpoints.
- The server validates the token on each request.

The token allows the server to establish John's identity without depending on a stored HTTP authentication session.

---

## 6. Structure of a JWT

A JWT consists of three parts separated by dots:

`HEADER.PAYLOAD.SIGNATURE`

### 6.1 Header

Specifies the token type and signing algorithm.

Example:

```
{
  "alg": "HS256",
  "typ": "JWT"
}
```

Common signing algorithms:

- HS256 — HMAC with SHA-256, using a shared secret.
- RS256 — RSA with SHA-256, using a private/public key pair.
- ES256 — Elliptic Curve signing with SHA-256.

### 6.2 Payload

Contains claims about the token subject.

Example:

```
{
  "sub": "john@example.com",
  "roles": ["USER"],
  "iat": 1794400000,
  "exp": 1794400900
}
```

Common claims:

| Claim | Meaning |
| --- | --- |
| `sub` | Subject, usually the user identifier |
| `iss` | Issuer |
| `aud` | Intended audience |
| `iat` | Issued-at time |
| `exp` | Expiration time |
| `nbf` | Not valid before |
| `jti` | Unique token identifier |

You can also include custom claims, such as roles.

### 6.3 Signature

The signature protects the integrity of the token.

It allows the server to verify that the token has not been modified.

If someone changes the payload from:

```
{
  "roles": ["USER"]
}
```

to:

```
{
  "roles": ["ADMIN"]
}
```

signature verification will fail.

**Important security distinction:**

JWT payloads are encoded, not encrypted. Anyone who obtains a typical signed JWT can decode and read its payload.

Never store passwords, signing secrets or sensitive personal information inside a JWT.

---

# PART 4 — JWT AUTHENTICATION IN THE SOCIAL MEDIA APPLICATION

## 7. Login and Token Generation

Let's follow John as he logs into the social media application.

### Step 1 — Client submits credentials

```
POST /api/auth/login
Content-Type: application/json
```

```
{
  "email": "john@example.com",
  "password": "password123"
}
```

### Step 2 — Spring Security authenticates John

The authentication process uses:

- AuthenticationManager.
- DaoAuthenticationProvider.
- UserDetailsService.
- UserRepository.
- PasswordEncoder.

The server retrieves John from the database and verifies his password.

### Step 3 — Authentication succeeds

Spring Security confirms John's identity.

### Step 4 — JWT is generated

An application component, commonly called `JwtService`, generates and signs an access token.

Example claims:

```
{
  "sub": "john@example.com",
  "roles": ["USER"],
  "exp": 1794400900
}
```

### Step 5 — Server returns the token

```
{
  "accessToken": "eyJhbGciOi...",
  "tokenType": "Bearer",
  "expiresIn": 900
}
```

John is now able to access protected endpoints using the token.

### Login flow

```
CLIENT
  |
  | Email + Password
  v
AUTHENTICATION MANAGER
  |
  v
DAO AUTHENTICATION PROVIDER
  |
  +---- UserDetailsService
  |          |
  |          v
  |      UserRepository
  |          |
  |          v
  |       DATABASE
  |
  +---- PasswordEncoder
  |
  v
AUTHENTICATION SUCCESS
  |
  v
JWT SERVICE
  |
  v
GENERATE AND SIGN JWT
  |
  v
RETURN TOKEN TO CLIENT
```

---

## 8. Accessing a Protected Endpoint

John now wants to view his social media feed.

### Client request

```
GET /api/posts/feed
Authorization: Bearer eyJhbGciOi...
```

`Bearer` identifies the token as a bearer authentication credential.

### Request processing

1. SecurityFilterChain intercepts the request.
2. BearerTokenAuthenticationFilter extracts the JWT.
3. AuthenticationManager coordinates token authentication.
4. JwtAuthenticationProvider receives the authentication request.
5. JwtDecoder verifies the token's signature and configured claims.
6. Spring Security creates an authenticated Authentication object.
7. SecurityContextHolder makes the authentication available for the request.
8. AuthorizationManager checks access permissions.
9. PostController processes the request.
10. PostService retrieves the feed.
11. PostRepository accesses the database.
12. The API returns the feed to John.

### Protected request flow

```
CLIENT
  |
  | GET /api/posts/feed
  | Authorization: Bearer JWT
  v
SECURITY FILTER CHAIN
  |
  v
BEARER TOKEN AUTHENTICATION FILTER
  |
  v
AUTHENTICATION MANAGER
  |
  v
JWT AUTHENTICATION PROVIDER
  |
  v
JWT DECODER
  |
  | Verify signature and claims
  v
AUTHENTICATED AUTHENTICATION
  |
  v
SECURITY CONTEXT HOLDER
  |
  v
AUTHORIZATION MANAGER
  |
  v
POST CONTROLLER
  |
  v
POST SERVICE
  |
  v
POST REPOSITORY
  |
  v
DATABASE
  |
  v
RETURN FEED
```

The server does not necessarily query the database to authenticate every JWT request. A self-contained token can be validated cryptographically and its claims used to establish the identity.

Additional database or cache checks may be needed for account deactivation, immediate permission changes or token revocation.

---

## 9. Access Tokens vs Refresh Tokens

A common JWT implementation uses two types of tokens.

### Access Token

- Used to access protected APIs.
- Short-lived.
- Example lifetime: 15 minutes.
- Sent in the Authorization header.

### Refresh Token

- Used to obtain a new access token.
- Longer-lived.
- Example lifetime: 7 days.
- Requires careful storage and lifecycle management.

### Example

1. John logs in at 9:00 AM.
2. His access token expires at 9:15 AM.
3. John is still using the application.
4. The client sends a valid refresh token.
5. The server verifies it.
6. The server issues a new access token.

Refresh tokens are commonly stored and tracked server-side to support revocation and rotation.

These lifetimes are examples, not universal standards.

---

## 10. How Spring Security Handles JWT

**Class connection (confirm against lesson 2.32):** In FeedApp, our class project, the `JwtAuthorizationFilter` (built with the `java-jwt` library) does the job that `BearerTokenAuthenticationFilter` and `JwtDecoder` do below. OAuth2 Resource Server is Spring's built-in way to get the same result.

In a typical Spring Security REST API using OAuth2 Resource Server support:

| Component | Responsibility |
| --- | --- |
| SecurityFilterChain | Defines security filters and rules |
| BearerTokenAuthenticationFilter | Extracts bearer tokens |
| AuthenticationManager | Coordinates authentication |
| JwtAuthenticationProvider | Authenticates JWT bearer tokens |
| JwtDecoder | Verifies and decodes JWT |
| JwtAuthenticationConverter | Converts JWT claims into authorities and authentication details |
| SecurityContextHolder | Provides access to current security context |
| AuthorizationManager | Evaluates access permissions |

### Important distinction between providers

| DaoAuthenticationProvider | JwtAuthenticationProvider |
| --- | --- |
| Username/password authentication | JWT bearer-token authentication |
| Uses UserDetailsService | Uses JwtDecoder |
| Uses PasswordEncoder | Validates JWT signature and claims |
| Commonly used during login | Commonly used on subsequent API requests |

---

## 11. Stateless Configuration in Spring Security

Spring Security supports stateless authentication through:

```
http
    .sessionManagement(session ->
        session.sessionCreationPolicy(
            SessionCreationPolicy.STATELESS
        )
    );
```

This tells Spring Security not to use an HTTP session to maintain the security context.

A simplified configuration:

```
http
    .sessionManagement(session ->
        session.sessionCreationPolicy(
            SessionCreationPolicy.STATELESS
        )
    )
    .csrf(csrf -> csrf.disable()) // the JWT travels in the Authorization header, not a cookie
    .authorizeHttpRequests(auth -> auth
        .requestMatchers("/api/auth/**").permitAll()
        .anyRequest().authenticated()
    );
```

For standard JWT APIs, Spring Security's OAuth2 Resource Server support is generally preferable to implementing a custom JWT authentication filter.

CSRF protection should be configured based on the credential transport mechanism. Disabling CSRF is not automatically safe just because JWT is used.

In this example the JWT travels in the `Authorization` header, which browsers do not attach automatically, so CSRF protection can be disabled. Without that line, Spring Security's default CSRF protection would reject POST requests such as `/api/auth/login` with a 403. If the JWT were stored in a cookie, keep CSRF protection on.

---

## 12. Security Best Practices

| Security risk | Recommended approach |
| --- | --- |
| Plain-text passwords | Use BCrypt or another suitable password hashing algorithm |
| JWT manipulation | Validate signatures |
| Stolen tokens | Use HTTPS and secure client-side storage |
| Long-lived access tokens | Use appropriate expiration |
| Exposed signing secrets | Use secret management |
| Unauthorized role changes | Trust only validated claims |
| Account deactivation | Consider server-side account checks |
| Token revocation | Implement revocation or refresh-token rotation |
| Sensitive information in JWT | Keep claims minimal |

A JWT is a bearer credential. Anyone who steals a valid token may use it until it expires or is invalidated.

---

# PART 5 — COMPLETE ARCHITECTURAL SUMMARY

## 13. Login Flow vs Protected Request Flow

### Login

```
CLIENT
  |
  v
LOGIN ENDPOINT
  |
  v
AUTHENTICATION MANAGER
  |
  v
DAO AUTHENTICATION PROVIDER
  |
  +---- UserDetailsService
  |
  +---- PasswordEncoder
  |
  v
AUTHENTICATION SUCCESS
  |
  v
JWT SERVICE
  |
  v
SIGNED JWT
  |
  v
CLIENT
```

### Subsequent request

```
CLIENT
  |
  v
PROTECTED API REQUEST + JWT
  |
  v
SECURITY FILTER CHAIN
  |
  v
BEARER TOKEN FILTER
  |
  v
AUTHENTICATION MANAGER
  |
  v
JWT AUTHENTICATION PROVIDER
  |
  v
JWT DECODER
  |
  v
SECURITY CONTEXT HOLDER
  |
  v
AUTHORIZATION MANAGER
  |
  v
CONTROLLER
  |
  v
SERVICE
  |
  v
REPOSITORY
  |
  v
DATABASE
```

![](image3.png)

### Final mental model

**Spring Security** is the framework that handles authentication and authorization.

**Stateless authentication** is the approach where the server does not rely on a stored HTTP session to maintain authentication between requests.

**JWT** is the signed token commonly used to carry identity and claims between the client and server.

Together, they allow our social media application to authenticate users and protect REST API endpoints without maintaining traditional HTTP authentication sessions.

**Components recap:**

| Component | Think of it as |
| --- | --- |
| SecurityFilterChain | Security checkpoint |
| Security Filters | Individual security guards |
| AuthenticationManager | Authentication coordinator |
| AuthenticationProvider | Credential verifier |
| UserDetailsService | User information loader |
| PasswordEncoder | Password hashing and verification |
| SecurityContextHolder | Current security context access point |
| SecurityContext | Current authentication container |
| Authentication | Current user's identity and authorities |
| AuthorizationManager | Permission evaluator |
| AuthenticationEntryPoint | Handles unauthenticated access |
| AccessDeniedHandler | Handles forbidden access |

---

# PART 6 — KNOWLEDGE CHECK & IMPLEMENTATION MODULE

## 14. Knowledge Checklist

- [ ]  What is Spring Security?
**Answer:** A Java security framework that handles authentication, authorization and protection against common attacks for Spring applications, using a filter-based design.
- [ ]  What is the difference between authentication and authorization?
**Answer:** Authentication verifies who you are (login). Authorization decides what you may do once you are identified (roles and permissions).
- [ ]  What is SecurityFilterChain?
**Answer:** The configured set of security filters and request rules (public, authenticated, role-restricted) that every HTTP request passes through before it reaches a controller.
- [ ]  What is the responsibility of AuthenticationManager?
**Answer:** It coordinates authentication: it receives an authentication request and delegates it to an AuthenticationProvider (usually through ProviderManager) until one can authenticate it.
- [ ]  What is the difference between AuthenticationProvider and UserDetailsService?
**Answer:** The provider performs the authentication (for example, DaoAuthenticationProvider checks the password). UserDetailsService only loads the user's data from the database for the provider to use.
- [ ]  What is SecurityContextHolder?
**Answer:** The place that stores the SecurityContext, which holds the current user's Authentication for the request, so any code can ask who the current user is.
- [ ]  What does stateless authentication mean?
**Answer:** The server keeps no HTTP session for authentication. The client sends a token with every protected request, and the server rebuilds the user's identity from it.
- [ ]  What is JWT?
**Answer:** JSON Web Token: a compact, digitally signed token that carries claims (such as user ID and roles), commonly used for stateless authentication in REST APIs.
- [ ]  What are the three parts of a JWT?
**Answer:** Header (token type and signing algorithm), payload (claims such as `sub`, `roles`, `exp`) and signature (proves the token was not modified), separated by dots.
- [ ]  What is the difference between encoding and encryption?
**Answer:** Encoding (such as Base64URL) only changes the format, and anyone can reverse it. Encryption needs a key to read the data. A typical signed JWT payload is encoded, not encrypted, so never put secrets in it.
- [ ]  What is the difference between access and refresh tokens?
**Answer:** An access token is short-lived (for example 15 minutes) and is sent with API requests. A refresh token lives longer, is used only to get a new access token, and is tracked server-side to support revocation.
- [ ]  What is Bearer authentication?
**Answer:** The client sends the token in the header `Authorization: Bearer JWT`. Whoever holds ("bears") a valid token is treated as the user, so the token must be protected like a password.
- [ ]  What is the difference between DaoAuthenticationProvider and JwtAuthenticationProvider?
**Answer:** DaoAuthenticationProvider checks a username and password (UserDetailsService plus PasswordEncoder), typically at login. JwtAuthenticationProvider validates a bearer JWT (through JwtDecoder) on later requests.
- [ ]  What does JwtDecoder do?
**Answer:** It verifies the token's signature and configured claims (such as expiry) and decodes it into a Jwt object that Spring Security turns into an Authentication.
- [ ]  How does a protected request reach the controller?
**Answer:** The filter chain runs, BearerTokenAuthenticationFilter extracts the JWT, AuthenticationManager and JwtAuthenticationProvider validate it with JwtDecoder, the Authentication is stored in SecurityContextHolder, then AuthorizationManager checks permissions and the controller runs. If any step fails, the request is rejected (401 or 403) before the controller.

## 15. Implementing Spring Security and JWT

**Objective:** Build the social media authentication architecture using actual Spring Boot classes.

### Technology stack

- Java
- Spring Boot
- Spring Security
- Spring Data JPA
- PostgreSQL
- JWT
- Maven

### Implementation sequence

| Step | Component | Purpose |
| --- | --- | --- |
| 1 | User Entity | Represent application users |
| 2 | UserRepository | Retrieve and persist users |
| 3 | CustomUserDetailsService | Connect user database to Spring Security |
| 4 | PasswordEncoder | Secure password hashing |
| 5 | AuthenticationManager | Coordinate login authentication |
| 6 | SecurityConfig | Configure security rules and stateless sessions |
| 7 | AuthenticationService | Implement registration and login |
| 8 | JwtService | Generate access tokens |
| 9 | JwtDecoder | Validate incoming JWTs |
| 10 | AuthController | Expose authentication endpoints |
| 11 | PostController | Expose protected social media endpoints |
| 12 | PostService and PostRepository | Retrieve and manage posts |

**Implementation philosophy:** Build one component at a time. Understand its responsibility, dependencies and interactions before moving to the next component.