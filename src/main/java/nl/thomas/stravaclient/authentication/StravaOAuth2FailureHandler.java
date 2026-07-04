package nl.thomas.stravaclient.authentication;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
public class StravaOAuth2FailureHandler extends SimpleUrlAuthenticationFailureHandler {

    public StravaOAuth2FailureHandler() {
        setDefaultFailureUrl("/login?error");
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        String keycloakSubject = session == null ? null : (String) session.getAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT);
        String returnUri = session == null ? null : (String) session.getAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE);

        if (exception instanceof OAuth2AuthenticationException oauth2AuthenticationException) {
            log.error(
                    "Strava OAuth login failed. oauth2ErrorCode={}, message={}, requestUri={}, queryString={}, pendingKeycloakSubject={}, returnUri={}",
                    oauth2AuthenticationException.getError().getErrorCode(),
                    oauth2AuthenticationException.getMessage(),
                    request.getRequestURI(),
                    request.getQueryString(),
                    keycloakSubject,
                    returnUri,
                    exception
            );
        } else {
            log.error(
                    "Strava OAuth login failed. message={}, requestUri={}, queryString={}, pendingKeycloakSubject={}, returnUri={}",
                    exception.getMessage(),
                    request.getRequestURI(),
                    request.getQueryString(),
                    keycloakSubject,
                    returnUri,
                    exception
            );
        }

        super.onAuthenticationFailure(request, response, exception);
    }
}
