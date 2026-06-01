package com.anemiaguard.auth.infrastructure.config;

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

@Component
public class PendingProfileFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_PATHS = Set.of(
        "/api/v1/auth/complete-profile",
        "/api/v1/auth/logout",
        "/api/v1/auth/logout-all",
        "/api/v1/users/me"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && isPendingProfile(auth)) {
            if (!ALLOWED_PATHS.contains(request.getRequestURI())) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.getWriter().write(
                    "{\"error\":\"profile_incomplete\",\"message\":\"error.auth.profile_incomplete\"}"
                );
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isPendingProfile(Authentication auth) {
        return auth.getAuthorities().stream()
            .anyMatch(a -> "STATUS_PENDING_PROFILE".equals(a.getAuthority()));
    }
}
