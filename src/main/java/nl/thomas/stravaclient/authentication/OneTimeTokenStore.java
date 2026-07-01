package nl.thomas.stravaclient.authentication;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * De one-time-token wordt door Vaadin aangevraagd en teruggegeven aan browser, zodat browser daarmee direct
 * strava-client aan kan roepen. Deze token uit de request browser -> strava-client wijst dan naar de KeyCloak user.
 */
@Component
@Slf4j
public class OneTimeTokenStore {

    private final Map<String, String> tokenToKeycloak = new ConcurrentHashMap<>();

    public String createToken(String keycloakSubject) {
        String oneTimeToken = UUID.randomUUID().toString();
        tokenToKeycloak.put(oneTimeToken, keycloakSubject);
        log.info("Created one-time-token {} for Keycloak subject {}", oneTimeToken, keycloakSubject);
        return oneTimeToken;
    }

    public Optional<String> consumeToken(String token) {
        String subject = tokenToKeycloak.remove(token);
        if (subject != null) {
            log.info("Consumed pending login token for Keycloak subject {}", subject);
        } else {
            log.warn("Attempted to consume unknown or already-used login token");
        }
        return Optional.ofNullable(subject);
    }
}


