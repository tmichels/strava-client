package nl.thomas.stravaclient.authentication;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenServiceTest {

    private static final String KEYCLOAK_SUBJECT = "thomas";

    private final StravaAuthorizedClientStore store = mock(StravaAuthorizedClientStore.class);
    private final TokenService tokenService = new TokenService(store);

    @Test
    void getToken_returnsTokenValue_whenTokenIsValid() {
        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "my-access-token",
                Instant.now().minusSeconds(3600),
                Instant.now().plusSeconds(3600)
        );
        when(store.find(KEYCLOAK_SUBJECT)).thenReturn(Optional.of(authorizedClientWith(token)));

        assertThat(tokenService.getToken(KEYCLOAK_SUBJECT)).isEqualTo("my-access-token");
    }

    @Test
    void getToken_throwsException_whenTokenIsExpired() {
        OAuth2AccessToken expiredToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "expired-token",
                Instant.now().minusSeconds(7200),
                Instant.now().minusSeconds(3600)
        );
        when(store.find(KEYCLOAK_SUBJECT)).thenReturn(Optional.of(authorizedClientWith(expiredToken)));

        assertThatThrownBy(() -> tokenService.getToken(KEYCLOAK_SUBJECT))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(KEYCLOAK_SUBJECT)
                .hasMessageContaining("minute(s) ago");
    }

    @Test
    void getToken_throwsException_whenNoAuthorizationFound() {
        when(store.find(KEYCLOAK_SUBJECT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> tokenService.getToken(KEYCLOAK_SUBJECT))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(KEYCLOAK_SUBJECT);
    }

    private static OAuth2AuthorizedClient authorizedClientWith(OAuth2AccessToken token) {
        ClientRegistration registration = ClientRegistration.withRegistrationId("strava")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .clientId("client-id")
                .redirectUri("http://localhost/callback")
                .authorizationUri("https://www.strava.com/oauth/authorize")
                .tokenUri("https://www.strava.com/oauth/token")
                .build();
        return new OAuth2AuthorizedClient(registration, "strava-principal", token);
    }
}
