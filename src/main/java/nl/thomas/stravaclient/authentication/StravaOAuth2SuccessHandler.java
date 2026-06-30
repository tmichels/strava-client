package nl.thomas.stravaclient.authentication;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Slf4j
@RequiredArgsConstructor
public class StravaOAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final OAuth2AuthorizedClientService authorizedClientService;
    private final StravaAuthorizedClientStore stravaAuthorizedClientStore;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication stravaAuthentication) throws IOException {
        HttpSession session = getSession(request);
        String keycloakSubject = getKeycloakSubject(stravaAuthentication, session);
        OAuth2AuthorizedClient authorizedClient = getStravaAuthorizedClient(stravaAuthentication);

        stravaAuthorizedClientStore.save(keycloakSubject, authorizedClient);

        String returnUri = session.getAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE).toString();
        session.removeAttribute(KeycloakTokenFilter.KEYCLOAK_SUBJECT);
        session.removeAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE);

        log.info("Strava autorisatie opgeslagen voor Keycloak subject {} (Strava principal {}). Terugkeer naar: {}",
                keycloakSubject,
                stravaAuthentication.getName(),
                returnUri);
        getRedirectStrategy().sendRedirect(request, response, returnUri);
    }

    private static HttpSession getSession(HttpServletRequest request) {
        return request.getSession(false);
    }

    private static String getKeycloakSubject(Authentication authentication, HttpSession session) {
        String keycloakSubject = (String) session.getAttribute(KeycloakTokenFilter.KEYCLOAK_SUBJECT);
        if (keycloakSubject == null) {
            throw new IllegalStateException("Strava login succeeded for principal %s but no pending Keycloak subject was found in the session".formatted(authentication.getName()));
        }
        return keycloakSubject;
    }

    private OAuth2AuthorizedClient getStravaAuthorizedClient(Authentication stravaAuthentication) {
        OAuth2AuthorizedClient authorizedClient = authorizedClientService.loadAuthorizedClient("strava", stravaAuthentication.getName());
        if (authorizedClient == null) {
            throw new IllegalStateException("Strava login succeeded for principal %s but no authorized client was stored"
                    .formatted(stravaAuthentication.getName()));
        }
        return authorizedClient;
    }
}
