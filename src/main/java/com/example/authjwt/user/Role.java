package com.example.authjwt.user;

/**
 * Application roles. Spring Security's hasRole("ADMIN") expects the authority
 * "ROLE_ADMIN", so the "ROLE_" prefix is added when we build authorities.
 */
public enum Role {
    USER,
    ADMIN
}
