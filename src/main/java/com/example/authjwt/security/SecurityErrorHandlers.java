package com.example.authjwt.security;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;

/**
 * Section 3.11 - ExceptionTranslationFilter delegates to these two components:
 *
 *   AuthenticationEntryPoint -> not authenticated (no/invalid/expired token)       -> 401
 *   AccessDeniedHandler      -> authenticated but lacking the required role         -> 403
 *
 * Both write a small JSON body so the difference is obvious when demoing with curl.
 */
@Component
public class SecurityErrorHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public SecurityErrorHandlers(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /** 401 - "Who are you?" could not be answered. */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {
        write(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized",
                "Authentication required: send a valid 'Authorization: Bearer <jwt>' header", request);
    }

    /** 403 - We know who you are, but you are not allowed to do this. */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {
        write(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
                "You are authenticated but do not have permission for this resource", request);
    }

    private void write(HttpServletResponse response, int status, String error, String message,
                       HttpServletRequest request) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), Map.of(
                "status", status,
                "error", error,
                "message", message,
                "path", request.getRequestURI()));
    }
}
