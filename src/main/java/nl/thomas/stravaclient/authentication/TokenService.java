package nl.thomas.stravaclient.authentication;

import lombok.NonNull;
import org.springframework.stereotype.Component;

@Component
public class TokenService {

    private final StravaAuthorizedClientStore stravaAuthorizedClientStore;

    public TokenService(StravaAuthorizedClientStore stravaAuthorizedClientStore) {
        this.stravaAuthorizedClientStore = stravaAuthorizedClientStore;
    }

    public String getToken(@NonNull String keycloakSubject) {
        return stravaAuthorizedClientStore.find(keycloakSubject)
                .orElseThrow(() -> new IllegalStateException("No Strava authorization linked to Keycloak subject %s".formatted(keycloakSubject)))
                .getAccessToken()
                .getTokenValue();
    }

    public String logout(@NonNull String keycloakSubject) {
        stravaAuthorizedClientStore.remove(keycloakSubject);
        return "Uitgelogd";
    }
}
