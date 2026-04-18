package com.criticast.criticast_backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Blocks authenticated users who have not verified their email from accessing
 * protected endpoints. Only read-your-own-status calls are allowed through.
 *
 * OAuth users skip this entirely — their email is pre-verified by the provider.
 */
@Component
public class EmailVerificationFilter extends OncePerRequestFilter {

    // Paths an unverified user may still call
    private static final Set<String> EXEMPT_PREFIXES = Set.of(
            "/api/auth/",
            "/oauth2/",
            "/login/oauth2/",
            "/actuator/",
            "/swagger-ui/",
            "/v3/api-docs/"
    );

    private static final Set<String> EXEMPT_EXACT = Set.of(
            "/api/users/me",  // GET — so frontend can read emailVerified status
            "/api/stats"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()
                || !(auth.getPrincipal() instanceof CustomUserDetails userDetails)) {
            filterChain.doFilter(request, response);
            return;
        }

        if (userDetails.isEmailVerified()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();

        // Allow public/exempt paths through
        for (String prefix : EXEMPT_PREFIXES) {
            if (path.startsWith(prefix)) {
                filterChain.doFilter(request, response);
                return;
            }
        }

        // Allow GET /api/users/me (exact match) for status checks
        if (EXEMPT_EXACT.contains(path) && "GET".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        // Also allow HEAD and GET on public idea/user endpoints
        String method = request.getMethod();
        if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)) {
            if (path.startsWith("/api/ideas/") || path.startsWith("/api/users/")) {
                filterChain.doFilter(request, response);
                return;
            }
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.getWriter().write(
                "{\"status\":403,\"error\":\"EMAIL_NOT_VERIFIED\"," +
                "\"message\":\"Please verify your email address to continue.\"}"
        );
    }
}
