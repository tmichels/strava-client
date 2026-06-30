package nl.thomas.stravaclient.controllers;

import lombok.NonNull;
import nl.thomas.strava.model.DetailedActivity;
import nl.thomas.strava.model.DetailedAthlete;
import nl.thomas.stravaclient.client.StravaClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

@RestController
public class StravaController {

    private static final Logger log = LoggerFactory.getLogger(StravaController.class);

    private final StravaClient stravaClient;

    public StravaController(StravaClient stravaClient) {
        this.stravaClient = stravaClient;
    }

    @GetMapping("/athlete")
    public DetailedAthlete getCurrentAthlete(@AuthenticationPrincipal @NonNull Jwt jwt) {
        String keycloakSubject = getKeycloakSubject(jwt);
        log.info("GET request received at /athlete for Keycloak subject {}", keycloakSubject);
        return stravaClient.getDetailedAthlete(keycloakSubject);
    }

    @GetMapping("/athlete/activities")
    public List<DetailedActivity> getDetailedActivities(
            @AuthenticationPrincipal @NonNull Jwt jwt,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime after,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime before,
            @RequestParam ZoneId timeZone
    ) {
        String keycloakSubject = getKeycloakSubject(jwt);
        ZonedDateTime zonedAfter = ZonedDateTime.of(after, timeZone);
        ZonedDateTime zonedBefore = ZonedDateTime.of(before, timeZone);
        log.info(
                "GET request received at /athlete/activities for Keycloak subject {} with runs between {} and {}",
                keycloakSubject,
                zonedAfter,
                zonedBefore);
        return stravaClient.getDetailedActivities(keycloakSubject, zonedAfter, zonedBefore);
    }

    @PutMapping("/activity/name")
    public DetailedActivity updateActivity(
            @AuthenticationPrincipal @NonNull Jwt jwt,
            @RequestBody Map<String, String> body) {
        String keycloakSubject = getKeycloakSubject(jwt);
        Long activityId = getActivityId(body);
        String newName = getNewName(body);
        log.info("PUT request from Keycloak subject {} at /activity/name to replace name for activity {} with \"{}\"",
                keycloakSubject,
                activityId,
                newName);
        return stravaClient.replaceNameForActivity(keycloakSubject, activityId, newName);
    }

    private String getKeycloakSubject(Jwt jwt) {
        return jwt.getSubject();
    }

    private Long getActivityId(Map<String, String> body) {
        try {
            return Long.parseLong(body.get("activityId"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ActivityId must be a number");
        }
    }

    private String getNewName(Map<String, String> body) {
        String newName = body.get("newName");
        if (newName == null) {
            throw new IllegalArgumentException("New name cannot be null");
        }
        return newName;
    }

    @ExceptionHandler
    public ResponseEntity<String> handleWebclientException(HttpStatusCodeException e) {
        log.warn("{} with message \"{}\". Returned {}.",
                e.getClass().getSimpleName(),
                e.getMessage(),
                e.getStatusCode());
        return ResponseEntity.status(e.getStatusCode()).body(e.getMessage());
    }

    @ExceptionHandler
    public ResponseEntity<String> handleException(Exception e) {
        log.warn("{} with message \"{}\". Returned {}.",
                e.getClass().getSimpleName(),
                e.getMessage(),
                HttpStatus.BAD_REQUEST.name());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
    }
}
