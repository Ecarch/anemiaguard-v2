package com.anemiaguard.auth.infrastructure.config;

import com.anemiaguard.auth.application.port.input.ManageAuthUseCase;
import com.anemiaguard.auth.domain.model.AuthTokenPair;
import com.anemiaguard.auth.domain.model.OAuthProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuthSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final ManageAuthUseCase authUseCase;
    private final OAuth2AuthorizedClientService clientService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                         Authentication authentication) throws IOException, jakarta.servlet.ServletException {
        if (!(authentication instanceof OAuth2AuthenticationToken oauth2)) {
            super.onAuthenticationSuccess(request, response, authentication);
            return;
        }

        OAuth2User principal   = oauth2.getPrincipal();
        String registrationId  = oauth2.getAuthorizedClientRegistrationId();
        OAuthProvider provider = OAuthProvider.from(registrationId);

        String sub   = extractSub(principal, provider);
        String email = resolveEmail(principal, provider, oauth2);
        String name  = principal.getAttribute("name");
        String ip    = request.getRemoteAddr();

        AuthTokenPair tokens = authUseCase.loginWithOAuth(provider, sub, email, name, ip, null);

        String redirectUrl = UriComponentsBuilder
                .fromUriString(frontendUrl + "/oauth/callback")
                .queryParam("access_token", tokens.accessToken())
                .queryParam("refresh_token", tokens.refreshToken())
                .build().toUriString();

        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }

    private String extractSub(OAuth2User user, OAuthProvider provider) {
        return switch (provider) {
            case GOOGLE, MICROSOFT -> user.getAttribute("sub");
            case GITHUB -> String.valueOf((Integer) user.getAttribute("id"));
        };
    }

    private String resolveEmail(OAuth2User user, OAuthProvider provider,
                                OAuth2AuthenticationToken token) {
        String email = user.getAttribute("email");
        if (email == null && provider == OAuthProvider.GITHUB) {
            var client = clientService.loadAuthorizedClient(
                    token.getAuthorizedClientRegistrationId(), token.getName());
            if (client != null) {
                email = fetchGithubPrimaryEmail(client.getAccessToken().getTokenValue());
            }
        }
        return email;
    }

    private String fetchGithubPrimaryEmail(String accessToken) {
        try {
            List<Map<String, Object>> emails = RestClient.create()
                    .get()
                    .uri("https://api.github.com/user/emails")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Accept", "application/vnd.github+json")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (emails == null) return null;

            return emails.stream()
                    .filter(e -> Boolean.TRUE.equals(e.get("primary"))
                              && Boolean.TRUE.equals(e.get("verified")))
                    .map(e -> (String) e.get("email"))
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Could not fetch GitHub primary email: {}", e.getMessage());
            return null;
        }
    }
}
