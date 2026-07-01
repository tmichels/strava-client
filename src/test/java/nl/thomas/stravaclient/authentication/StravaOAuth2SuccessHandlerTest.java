package nl.thomas.stravaclient.authentication;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StravaOAuth2SuccessHandlerTest {

    @Mock
    private OAuth2AuthorizedClientService authorizedClientService;
    @Mock
    private StravaAuthorizedClientStore stravaAuthorizedClientStore;
    @Mock
    private OAuth2AuthorizedClient authorizedClient;
    @Mock
    private Authentication authentication;

    @Test
    void pendingKeycloakSubject_storesStravaAuthorizationAndRedirects() throws Exception {
        StravaOAuth2SuccessHandler successHandler = new StravaOAuth2SuccessHandler(
                authorizedClientService,
                stravaAuthorizedClientStore
        );
        MockHttpServletRequest request = new MockHttpServletRequest();
        HttpSession session = request.getSession(true);
        session.setAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT, "thomas");
        session.setAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE, "/linked");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authentication.getName()).thenReturn("strava-user");
        when(authorizedClientService.loadAuthorizedClient("strava", "strava-user")).thenReturn(authorizedClient);

        successHandler.onAuthenticationSuccess(request, response, authentication);

        verify(stravaAuthorizedClientStore).save("thomas", authorizedClient);
        assertThat(response.getRedirectedUrl()).isEqualTo("/linked");
        assertThat(session.getAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT)).isNull();
    }

    @Test
    void missingPendingKeycloakSubject_returnsBadRequest() throws Exception {
        StravaOAuth2SuccessHandler successHandler = new StravaOAuth2SuccessHandler(
                authorizedClientService,
                stravaAuthorizedClientStore
        );
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE, "/linked");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authentication.getName()).thenReturn("strava-user");

        assertThatThrownBy(() -> successHandler.onAuthenticationSuccess(request, response, authentication))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Strava login succeeded for principal strava-user but no pending Keycloak subject was found in the session");

        verify(stravaAuthorizedClientStore, never()).save("thomas", authorizedClient);
    }

    @Test
    void missingReturnUri_throwsClearException() throws Exception {
        StravaOAuth2SuccessHandler successHandler = new StravaOAuth2SuccessHandler(
                authorizedClientService,
                stravaAuthorizedClientStore
        );
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT, "thomas");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authentication.getName()).thenReturn("strava-user");
        when(authorizedClientService.loadAuthorizedClient("strava", "strava-user")).thenReturn(authorizedClient);

        assertThatThrownBy(() -> successHandler.onAuthenticationSuccess(request, response, authentication))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Strava login succeeded for principal strava-user but no return URI was found in the session");
    }
}
