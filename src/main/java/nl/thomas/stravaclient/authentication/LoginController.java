package nl.thomas.stravaclient.authentication;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.view.RedirectView;

/**
 * Browser-facing controller for initiating the Strava OAuth2 login flow.
 */
@Controller
@Slf4j
@RequiredArgsConstructor
public class LoginController {

    private final OneTimeTokenStore oneTimeTokenStore;

    /**
     * Dit endpoint wordt aangeroepen door backend-runs. De one time token wordt via backend-runs en vaadin-frontend teruggegeven aan browser,
     * zodat de browser het endpoint hieronder aan kan roepen met dat token: zo weet je dat de browser bij deze specifieke KeyCloak gebruiker hoort.
     */
    @GetMapping("/prepare-login")
    @ResponseBody
    public String prepareLogin(@AuthenticationPrincipal @NonNull Jwt jwt) {
        String keycloakSubject = jwt.getSubject();
        String oneTimeToken = oneTimeTokenStore.createToken(keycloakSubject);
        log.info("GET /prepare-login: one-time token aangemaakt voor Keycloak subject {}", keycloakSubject);
        return oneTimeToken;
    }

    /**
     * Dit endpoint wordt aangeroepen door de browser, en koppelt de browser-sessie aan de keycloak gebruiker
     * (via het token dat in /prepare-login endpoint werd teruggegeven).
     * De browser moet direct de strava-client aanroepen (ipv via vaadin-frontend) omdat strava-client de service is waar
     * Strava de callback met autorisatiecode naar terugstuurt. De callback (redirect_uri) moet overeenkomen met wat
     * bij Strava voor deze OAuth client is geconfigureerd en door dezelfde client worden afgehandeld.
     */
    @GetMapping("/strava-login")
    public RedirectView initiateStravaLogin(
            @RequestParam String oneTimeToken,
            @RequestParam String returnUri,
            HttpServletRequest request) {
        String keycloakSubject = oneTimeTokenStore.consumeToken(oneTimeToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ongeldig of verlopen login-token"));
        setSessionAttributes(returnUri, request, keycloakSubject);

        String pad = "/oauth2/authorization/strava";
        log.info("Redirect naar {} voor KeyCloak subject {}", pad, keycloakSubject);
        return new RedirectView(pad);
    }

    /**
     * Deze info wordt later door de {@link StravaOAuth2SuccessHandler} gebruikt.
     */
    private static void setSessionAttributes(String returnUri, HttpServletRequest request, String keycloakSubject) {
        HttpSession session = request.getSession();
        session.setAttribute(AuthenticationConstants.KEYCLOAK_SUBJECT, keycloakSubject);
        session.setAttribute(AuthenticationConstants.RETURN_URI_SESSION_ATTRIBUTE, returnUri);
    }
}



