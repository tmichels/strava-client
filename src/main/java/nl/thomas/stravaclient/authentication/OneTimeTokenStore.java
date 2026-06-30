package nl.thomas.stravaclient.authentication;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public class OneTimeTokenStore {

    private static final Logger log = LoggerFactory.getLogger(OneTimeTokenStore.class);

    private final Map<String, String> tokenToKeycloak = new ConcurrentHashMap<>();

    public String createToken(String keycloakSubject) {
        String oneTimeToken = UUID.randomUUID().toString();
        tokenToKeycloak.put(oneTimeToken, keycloakSubject);
        log.debug("Created one-time-token for Keycloak subject {}", keycloakSubject);
        return oneTimeToken;
    }

    public Optional<String> consumeToken(String token) {
        String subject = tokenToKeycloak.remove(token);
        if (subject != null) {
            log.debug("Consumed pending login token for Keycloak subject {}", subject);
        } else {
            log.warn("Attempted to consume unknown or already-used login token");
        }
        return Optional.ofNullable(subject);
    }
}


