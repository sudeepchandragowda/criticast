package com.criticast.criticast_backend.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * Extends Spring's User to carry emailVerified so the EmailVerificationFilter
 * can check it without a second DB query per request.
 */
public class CustomUserDetails extends User {

    private final boolean emailVerified;

    public CustomUserDetails(String username, String password,
                             Collection<? extends GrantedAuthority> authorities,
                             boolean emailVerified) {
        super(username, password, authorities);
        this.emailVerified = emailVerified;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }
}
