package com.anemiaguard.security;

import com.anemiaguard.infrastructure.persistence.TokenBlacklistRepository;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import org.slf4j.MDC;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistRepository tokenBlacklistRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String requestId = request.getHeader("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }
        MDC.put("request_id", requestId);
        response.setHeader("X-Request-Id", requestId);

        try {
            extractBearerToken(request)
                    .flatMap(jwtTokenProvider::verify)
                    .filter(jwt -> !"refresh".equals(jwt.getClaim("type").asString()))
                    .filter(jwt -> !tokenBlacklistRepository.existsByTokenJti(jwt.getId()))
                    .ifPresent(this::setAuthentication);

            chain.doFilter(request, response);
        } finally {
            MDC.remove("request_id");
        }
    }

    private Optional<String> extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return Optional.of(header.substring(7));
        }
        return Optional.empty();
    }

    private void setAuthentication(DecodedJWT jwt) {
        List<String> roles = jwt.getClaim("roles").asList(String.class);
        List<SimpleGrantedAuthority> authorities = roles == null ? List.of() :
                roles.stream()
                     .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                     .collect(Collectors.toList());

        var auth = new UsernamePasswordAuthenticationToken(jwt.getSubject(), null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
