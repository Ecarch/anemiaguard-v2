package com.anemiaguard.auth.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Enriquece el OAuth2User con el email primario de GitHub cuando está oculto
@Slf4j
@Service
public class OAuthUserService extends DefaultOAuth2UserService {

    @Override
    public OAuth2User loadUser(OAuth2UserRequest request) {
        OAuth2User oauthUser = super.loadUser(request);
        String registrationId = request.getClientRegistration().getRegistrationId();

        if ("github".equals(registrationId) && oauthUser.getAttribute("email") == null) {
            String email = fetchGithubPrimaryEmail(request.getAccessToken().getTokenValue());
            if (email != null) {
                Map<String, Object> enriched = new HashMap<>(oauthUser.getAttributes());
                enriched.put("email", email);
                String userNameAttr = request.getClientRegistration()
                        .getProviderDetails().getUserInfoEndpoint().getUserNameAttributeName();
                return new DefaultOAuth2User(oauthUser.getAuthorities(), enriched, userNameAttr);
            }
        }
        return oauthUser;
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
