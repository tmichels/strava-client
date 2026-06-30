package nl.thomas.stravaclient.authentication;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Ieder functioneel request dat onder de
 * {@link nl.thomas.stravaclient.config.SecurityConfig#apiSecurityFilterChain(HttpSecurity, KeycloakTokenFilter)} valt,
 * komt door deze filter. Alleen voor paden waarvoor {@link #shouldFilter(HttpServletRequest)} true is,
 * wordt de Strava-authorisatiecontrole uitgevoerd.
 */
@Component
@Slf4j
public class KeycloakTokenFilter extends OncePerRequestFilter {

    public static final String KEYCLOAK_SUBJECT = "pending-keycloak-subject";

    private final StravaAuthorizedClientStore stravaAuthorizedClientStore;

    public KeycloakTokenFilter(StravaAuthorizedClientStore stravaAuthorizedClientStore) {
        this.stravaAuthorizedClientStore = stravaAuthorizedClientStore;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !shouldFilter(request);
    }

    private boolean shouldFilter(HttpServletRequest request) {
        String requestPath = request.getRequestURI();
        return requestPath.equals("/athlete")
                || requestPath.startsWith("/athlete/")
                || requestPath.equals("/activity/name");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String keycloakSubject = getKeycloakSubject();
        if (isSubjectIsAuthorized(keycloakSubject)) {
            authorized(request, response, filterChain);
        } else {
            unAuthorized(request, response, keycloakSubject);
        }
    }

    private static String getKeycloakSubject() {
        JwtAuthenticationToken keycloakAuthenticationToken = (JwtAuthenticationToken) SecurityContextHolder
                .getContext()
                .getAuthentication();
        return keycloakAuthenticationToken
                .getToken()
                .getSubject();
    }

    private boolean isSubjectIsAuthorized(String keycloakSubject) {
        return stravaAuthorizedClientStore.hasAuthorization(keycloakSubject);
    }

    private static void authorized(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws IOException, ServletException {
        filterChain.doFilter(request, response);
    }

    private static void unAuthorized(HttpServletRequest request, HttpServletResponse response, String keycloakSubject) throws IOException {
        log.info("No Strava authorization found for Keycloak subject {}. Returning 401 for {} {}",
                keycloakSubject,
                request.getMethod(),
                request.getRequestURI());
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "User is not authenticated with Strava");
    }
}
