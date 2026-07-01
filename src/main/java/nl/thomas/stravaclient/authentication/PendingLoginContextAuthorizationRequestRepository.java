package nl.thomas.stravaclient.authentication;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;

@Component
public class PendingLoginContextAuthorizationRequestRepository implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private final HttpSessionOAuth2AuthorizationRequestRepository delegate = new HttpSessionOAuth2AuthorizationRequestRepository();

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        return delegate.loadAuthorizationRequest(request);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request,
            HttpServletResponse response) {
        if (authorizationRequest == null) {
            delegate.saveAuthorizationRequest(null, request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        OAuth2AuthorizationRequest authorizationRequestWithPendingContext = OAuth2AuthorizationRequest.from(authorizationRequest)
                .attributes(attributes -> {
                    if (session != null) {
                        copyIfPresent(
                                session,
                                attributes,
                                AuthenticationConstants.KEYCLOAK_SUBJECT,
                                AuthenticationConstants.KEYCLOAK_SUBJECT_AUTH_REQUEST_ATTRIBUTE);
                        copyIfPresent(
                                session,
                                attributes,
                                AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE,
                                AuthenticationConstants.RETURN_URI_AUTH_REQUEST_ATTRIBUTE);
                    }
                })
                .build();
        delegate.saveAuthorizationRequest(authorizationRequestWithPendingContext, request, response);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request, HttpServletResponse response) {
        OAuth2AuthorizationRequest authorizationRequest = delegate.removeAuthorizationRequest(request, response);
        restorePendingLoginContext(request, authorizationRequest);
        return authorizationRequest;
    }

    private void restorePendingLoginContext(HttpServletRequest request, OAuth2AuthorizationRequest authorizationRequest) {
        if (authorizationRequest == null) {
            return;
        }

        HttpSession session = request.getSession(true);
        restoreIfPresent(
                session,
                authorizationRequest,
                AuthenticationConstants.KEYCLOAK_SUBJECT_AUTH_REQUEST_ATTRIBUTE,
                AuthenticationConstants.KEYCLOAK_SUBJECT);
        restoreIfPresent(
                session,
                authorizationRequest,
                AuthenticationConstants.RETURN_URI_AUTH_REQUEST_ATTRIBUTE,
                AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE);
    }

    private static void copyIfPresent(
            HttpSession session,
            java.util.Map<String, Object> attributes,
            String sessionAttributeName,
            String authorizationRequestAttributeName) {
        Object value = session.getAttribute(sessionAttributeName);
        if (value != null) {
            attributes.put(authorizationRequestAttributeName, value);
        }
    }

    private static void restoreIfPresent(
            HttpSession session,
            OAuth2AuthorizationRequest authorizationRequest,
            String authorizationRequestAttributeName,
            String sessionAttributeName) {
        Object value = authorizationRequest.getAttribute(authorizationRequestAttributeName);
        if (value != null) {
            session.setAttribute(sessionAttributeName, value);
        }
    }
}

