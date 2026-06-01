package com.anemiaguard.auth.infrastructure.config;

import com.anemiaguard.auth.application.port.output.JwtPayload;
import com.anemiaguard.auth.application.port.output.TokenPort;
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

import java.io.IOException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenPort tokenPort;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        extractToken(request)
            .flatMap(tokenPort::extractPayload)
            .ifPresent(this::setAuthentication);
        chain.doFilter(request, response);
    }

    private Optional<String> extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return Optional.of(header.substring(7));
        }
        return Optional.empty();
    }

    private void setAuthentication(JwtPayload payload) {
        Set<SimpleGrantedAuthority> authorities = new HashSet<>();
        payload.roles().forEach(r -> authorities.add(new SimpleGrantedAuthority(r)));
        payload.permissions().forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));
        authorities.add(new SimpleGrantedAuthority("STATUS_" + payload.status()));

        var auth = new UsernamePasswordAuthenticationToken(payload.userId(), null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
