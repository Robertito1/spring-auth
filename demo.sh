#!/usr/bin/env bash
# Walks through every access scenario against a running app (./mvnw spring-boot:run).
# Works in Git Bash on Windows as well as Linux/macOS. Requires curl.
set -u
BASE=${BASE:-http://localhost:8080}

step() { printf '\n=== %s ===\n' "$1"; }
call() { curl -s -w '\nHTTP %{http_code}\n' "$@"; }
login() {
  curl -s -H 'Content-Type: application/json' -d "{\"email\":\"$1\",\"password\":\"$2\"}" "$BASE/api/auth/login" \
    | sed -E 's/.*"accessToken":"([^"]+)".*/\1/'
}

step "1. Public route, no token -> 200"
call "$BASE/api/public/hello"

step "2. Authenticated route, no token -> 401 (AuthenticationEntryPoint)"
call "$BASE/api/user/me"

step "3. Login with a wrong password -> 401"
call -H 'Content-Type: application/json' -d '{"email":"john@example.com","password":"wrong"}' "$BASE/api/auth/login"

step "4. Login as john (USER) -> JWT"
JOHN=$(login john@example.com password123)
echo "$JOHN"
echo "-- decoded payload:"
echo "$JOHN" | cut -d. -f2 | tr '_-' '/+' | base64 -d 2>/dev/null; echo

step "5. john -> /api/user/me -> 200"
call -H "Authorization: Bearer $JOHN" "$BASE/api/user/me"

step "6. john -> /api/admin/dashboard -> 403 (AccessDeniedHandler)"
call -H "Authorization: Bearer $JOHN" "$BASE/api/admin/dashboard"

step "7. Login as admin (USER + ADMIN) -> /api/admin/dashboard -> 200"
ADMIN=$(login admin@example.com admin123)
call -H "Authorization: Bearer $ADMIN" "$BASE/api/admin/dashboard"

step "8. Tampered token (signature no longer matches) -> 401"
call -H "Authorization: Bearer ${JOHN}x" "$BASE/api/user/me"
