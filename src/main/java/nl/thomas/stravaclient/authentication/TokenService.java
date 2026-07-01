package nl.thomas.stravaclient.authentication;

import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class TokenService {

    private final StravaAuthorizedClientStore stravaAuthorizedClientStore;

    public String getToken(@NonNull String keycloakSubject) {
        OAuth2AuthorizedClient authorizedClient = stravaAuthorizedClientStore.find(keycloakSubject)
                .orElseThrow(() -> new IllegalStateException("No Strava authorization linked to Keycloak subject %s".formatted(keycloakSubject)));
        OAuth2AccessToken accessToken = authorizedClient.getAccessToken();
        throwIfExpired(keycloakSubject, accessToken);
        return accessToken.getTokenValue();
    }

    private void throwIfExpired(String keycloakSubject, OAuth2AccessToken accessToken) {
        Instant expiresAt = accessToken.getExpiresAt();
        if (expiresAt != null && !Instant.now().isBefore(expiresAt)) {
            long minutesExpired = Duration.between(expiresAt, Instant.now()).toMinutes();
            stravaAuthorizedClientStore.remove(keycloakSubject);
            throw new IllegalStateException("Strava access token for Keycloak subject %s is expired %d minute(s) ago. Expired token was removed.".formatted(keycloakSubject, minutesExpired));
        }
    }

    public String logout(@NonNull String keycloakSubject) {
        stravaAuthorizedClientStore.remove(keycloakSubject);
        return "Uitgelogd";
    }
}
