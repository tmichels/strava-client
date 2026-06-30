package nl.thomas.stravaclient.authentication;

import lombok.NonNull;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class StravaAuthorizedClientStore {

    private final Map<String, OAuth2AuthorizedClient> authorizedClientsByKeycloakSubject = new ConcurrentHashMap<>();

    public void save(@NonNull String keycloakSubject, @NonNull OAuth2AuthorizedClient authorizedClient) {
        authorizedClientsByKeycloakSubject.put(keycloakSubject, authorizedClient);
    }

    public Optional<OAuth2AuthorizedClient> find(@NonNull String keycloakSubject) {
        return Optional.ofNullable(authorizedClientsByKeycloakSubject.get(keycloakSubject));
    }

    public boolean hasAuthorization(@NonNull String keycloakSubject) {
        return authorizedClientsByKeycloakSubject.containsKey(keycloakSubject);
    }

    public void remove(@NonNull String keycloakSubject) {
        authorizedClientsByKeycloakSubject.remove(keycloakSubject);
    }
}


