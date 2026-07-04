package nl.thomas.stravaclient.authentication;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import static org.assertj.core.api.Assertions.assertThat;

class StravaOAuth2FailureHandlerTest {

    @Test
    void oauth2Failure_redirectsToDefaultErrorPage() throws Exception {
        StravaOAuth2FailureHandler failureHandler = new StravaOAuth2FailureHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/login/oauth2/code/strava");
        request.getSession(true).setAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT, "keycloak-subject");
        request.getSession().setAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE, "http://localhost:8085/strava");
        MockHttpServletResponse response = new MockHttpServletResponse();
        OAuth2AuthenticationException exception = new OAuth2AuthenticationException(
                new OAuth2Error("invalid_client"),
                "Invalid client"
        );

        failureHandler.onAuthenticationFailure(request, response, exception);

        assertThat(response.getRedirectedUrl()).isEqualTo("/login?error");
    }
}
