package nl.thomas.stravaclient.controllers;

import nl.thomas.stravaclient.client.StravaClient;
import nl.thomas.stravaclient.authentication.StravaAuthorizedClientStore;
import nl.thomas.stravaclient.authentication.OneTimeTokenStore;
import nl.thomas.stravaclient.authentication.KeycloakTokenFilter;
import nl.thomas.stravaclient.authentication.PendingLoginContextAuthorizationRequestRepository;
import nl.thomas.stravaclient.config.SecurityConfig;
import nl.thomas.stravaclient.authentication.StravaOAuth2SuccessHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest
@Import({SecurityConfig.class, KeycloakTokenFilter.class})
@ExtendWith(OutputCaptureExtension.class)
class StravaControllerTest {

    private static final String KEYCLOAK_SUBJECT = "thomas";

    @Autowired
    MockMvc mockMvc;
    @MockitoBean
    StravaClient stravaClient;
    @MockitoBean
    StravaAuthorizedClientStore stravaAuthorizedClientStore;
    @MockitoBean
    JwtDecoder jwtDecoder;
    @MockitoBean
    StravaOAuth2SuccessHandler stravaOAuth2SuccessHandler;
    @MockitoBean
    OneTimeTokenStore oneTimeTokenStore;
    @MockitoBean
    PendingLoginContextAuthorizationRequestRepository pendingLoginContextAuthorizationRequestRepository;

    @Test
    void linkedKeycloakSubject_athleteRequest_clientCalled(CapturedOutput output) throws Exception {
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(true);

        mockMvc.perform(get("/athlete")
                .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT))));

        assertThat(output).contains("GET request received at /athlete for Keycloak subject thomas");
        verify(stravaClient).getDetailedAthlete(KEYCLOAK_SUBJECT);
    }

    @Test
    void missingKeycloakToken_athleteRequest_unauthorized() {
        assertThatThrownBy(() -> mockMvc.perform(get("/athlete")))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("keycloakAuthenticationToken");
    }

    @Test
    void keycloakSubjectWithoutStravaLink_athleteRequest_unauthorized() throws Exception {
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(false);

        mockMvc.perform(get("/athlete")
                        .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT))))
                .andExpect(status().isUnauthorized());

        verify(stravaClient, never()).getDetailedAthlete(any());
    }

    @Test
    void linkedKeycloakSubject_activitiesRequest_clientCalled(CapturedOutput output) throws Exception {
        String url = "/athlete/activities?after=2025-05-01T10:02&before=2025-05-08T10:02&timeZone=Europe/Amsterdam";
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(true);

        mockMvc.perform(get(url)
                .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT))));

        assertThat(output).contains("GET request received at /athlete/activities for Keycloak subject thomas with runs between 2025-05-01T10:02+02:00[Europe/Amsterdam] and 2025-05-08T10:02+02:00[Europe/Amsterdam]");
        ZonedDateTime afterExpected = ZonedDateTime.of(LocalDateTime.parse("2025-05-01T10:02"), ZoneId.of("Europe/Amsterdam"));
        ZonedDateTime beforeExpected = ZonedDateTime.of(LocalDateTime.parse("2025-05-08T10:02"), ZoneId.of("Europe/Amsterdam"));
        verify(stravaClient).getDetailedActivities(eq(KEYCLOAK_SUBJECT), eq(afterExpected), eq(beforeExpected));
    }

    @Test
    void invalidKeycloakToken_activitiesRequest_unauthorized() throws Exception {
        String url = "/athlete/activities?after=2025-05-01T10:02&before=2025-05-08T10:02&timeZone=Europe/Amsterdam";
        when(jwtDecoder.decode("invalid-token")).thenThrow(new JwtException("Bad token"));

        assertThatThrownBy(() -> mockMvc.perform(get(url)
                        .header("Authorization", "Bearer invalid-token")))
                .hasRootCauseInstanceOf(JwtException.class)
                .hasMessageContaining("Bad token");
    }

    @Test
    void linkedKeycloakSubject_activitiesRequestWithClientException_errorMessage(CapturedOutput output) throws Exception {
        String url = "/athlete/activities?after=2025-05-01T10:02&before=2025-05-08T10:02&timeZone=Europe/Amsterdam";
        IllegalArgumentException exception = new IllegalArgumentException("Foutje");
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(true);
        when(stravaClient.getDetailedActivities(eq(KEYCLOAK_SUBJECT), any(), any())).thenThrow(exception);

        mockMvc.perform(get(url)
                        .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT))))
                .andExpect(content().string("Foutje"))
                .andExpect(status().is(HttpStatus.BAD_REQUEST.value()));
        assertThat(output).contains("IllegalArgumentException with message \"Foutje\". Returned BAD_REQUEST.");
    }

    @Test
    void linkedKeycloakSubject_nameChangeRequest_clientCalled(CapturedOutput output) throws Exception {
        String newName = "This Is The New Name";
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(true);

        mockMvc.perform(put("/activity/name")
                        .with(csrf())
                        .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activityId\": 1155632529, \"newName\": \"This Is The New Name\"}"))
                .andExpect(status().is2xxSuccessful());
        assertThat(output).contains("PUT request from Keycloak subject thomas at /activity/name to replace name for activity 1155632529 with \"This Is The New Name\"");
        verify(stravaClient).replaceNameForActivity(KEYCLOAK_SUBJECT, 1155632529L, newName);
    }

    @Test
    void linkedKeycloakSubject_activityIdNotLong_exception(CapturedOutput output) throws Exception {
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(true);

        mockMvc.perform(put("/activity/name")
                        .with(csrf())
                        .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activityId\": \"1f155632529\", \"newName\": \"This Is The New Name\"}"))
                .andExpect(status().is(HttpStatus.BAD_REQUEST.value()))
                .andExpect(content().string("ActivityId must be a number"));
        assertThat(output).contains("IllegalArgumentException with message \"ActivityId must be a number\". Returned BAD_REQUEST.");
    }

    @Test
    void linkedKeycloakSubject_activityIdMissing_exception(CapturedOutput output) throws Exception {
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(true);

        mockMvc.perform(put("/activity/name")
                        .with(csrf())
                        .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newName\": \"This Is The New Name\"}"))
                .andExpect(status().is(HttpStatus.BAD_REQUEST.value()))
                .andExpect(content().string("ActivityId must be a number"));
        assertThat(output).contains("IllegalArgumentException with message \"ActivityId must be a number\". Returned BAD_REQUEST.");
    }

    @Test
    void linkedKeycloakSubject_newNameMissing_exception(CapturedOutput output) throws Exception {
        when(stravaAuthorizedClientStore.hasAuthorization(KEYCLOAK_SUBJECT)).thenReturn(true);

        mockMvc.perform(put("/activity/name")
                        .with(csrf())
                        .with(jwt().jwt(jwt -> jwt.subject(KEYCLOAK_SUBJECT)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"activityId\": \"1155632529\"}"))
                .andExpect(status().is(HttpStatus.BAD_REQUEST.value()))
                .andExpect(content().string("New name cannot be null"));
        assertThat(output).contains("IllegalArgumentException with message \"New name cannot be null\". Returned BAD_REQUEST.");
    }
}