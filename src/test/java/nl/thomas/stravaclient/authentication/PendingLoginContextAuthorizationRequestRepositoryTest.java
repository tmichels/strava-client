package nl.thomas.stravaclient.authentication;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import static org.assertj.core.api.Assertions.assertThat;

class PendingLoginContextAuthorizationRequestRepositoryTest {

    private final PendingLoginContextAuthorizationRequestRepository repository = new PendingLoginContextAuthorizationRequestRepository();

    @Test
    void removeAuthorizationRequest_restoresPendingLoginContextToSession() {
        MockHttpServletRequest authorizationRequest = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        authorizationRequest.getSession(true).setAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT, "thomas");
        authorizationRequest.getSession().setAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE, "http://localhost:8085/strava");

        repository.saveAuthorizationRequest(createAuthorizationRequest(), authorizationRequest, response);

        MockHttpServletRequest callbackRequest = new MockHttpServletRequest();
        callbackRequest.setSession((MockHttpSession) authorizationRequest.getSession(false));
        callbackRequest.setParameter("state", "oauth-state-123");

        OAuth2AuthorizationRequest removedAuthorizationRequest = repository.removeAuthorizationRequest(callbackRequest, response);

        assertThat(removedAuthorizationRequest).isNotNull();
        assertThat(callbackRequest.getSession(false).getAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT)).isEqualTo("thomas");
        assertThat(callbackRequest.getSession(false).getAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE))
                .isEqualTo("http://localhost:8085/strava");
    }

    @Test
    void saveAuthorizationRequest_withoutPendingContext_doesNotInventValues() {
        MockHttpServletRequest authorizationRequest = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        repository.saveAuthorizationRequest(createAuthorizationRequest(), authorizationRequest, response);

        MockHttpServletRequest callbackRequest = new MockHttpServletRequest();
        callbackRequest.setSession((MockHttpSession) authorizationRequest.getSession(false));
        callbackRequest.setParameter("state", "oauth-state-123");

        repository.removeAuthorizationRequest(callbackRequest, response);

        assertThat(callbackRequest.getSession(false).getAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT)).isNull();
        assertThat(callbackRequest.getSession(false).getAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE)).isNull();
    }

    private OAuth2AuthorizationRequest createAuthorizationRequest() {
        return OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://www.strava.com/oauth/authorize")
                .clientId("strava-client-id")
                .redirectUri("http://localhost:8082/login/oauth2/code/strava")
                .state("oauth-state-123")
                .build();
    }
}

