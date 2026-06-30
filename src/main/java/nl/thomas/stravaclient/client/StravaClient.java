package nl.thomas.stravaclient.client;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import nl.thomas.strava.model.DetailedActivity;
import nl.thomas.strava.model.DetailedAthlete;
import nl.thomas.strava.model.UpdatableActivity;
import nl.thomas.stravaclient.authentication.TokenService;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.ZonedDateTime;
import java.util.List;

@Component
@Slf4j
public class StravaClient {

    private final RestClient restClient;
    private final TokenService tokenService;

    public StravaClient(RestClient restClient, TokenService tokenService) {
        this.restClient = restClient;
        this.tokenService = tokenService;
    }

    public DetailedAthlete getDetailedAthlete(@NonNull String keycloakSubject) {
        String token = tokenService.getToken(keycloakSubject);
        return restClient.get()
                .uri("athlete")
                .headers(httpHeaders -> httpHeaders.setBearerAuth(token))
                .retrieve()
                .body(DetailedAthlete.class);
    }

    public List<DetailedActivity> getDetailedActivities(
            @NonNull String keycloakSubject,
            @NonNull ZonedDateTime after,
            @NonNull ZonedDateTime before) {
        throwIfInvalidParameters(after, before);
        String token = tokenService.getToken(keycloakSubject);
        List<DetailedActivity> detailedActivities = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("athlete/activities")
                        .queryParam("after", after.toEpochSecond())
                        .queryParam("before", before.toEpochSecond())
                        .queryParam("per_page", 10)
                        .build())
                .headers(httpHeaders -> httpHeaders.setBearerAuth(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        log.info(
                "The following activities were received from Strava: {}",
                detailedActivities != null ?
                        detailedActivities.stream().map(DetailedActivity::getId).toList() :
                        null);
        return detailedActivities;
    }

    private void throwIfInvalidParameters(ZonedDateTime after, ZonedDateTime before) {
        if (before.isBefore(after)) {
            throw new IllegalArgumentException("Incorrect parameters: after %s should be earlier than before %s.".formatted(after, before));
        }
    }

    public DetailedActivity replaceNameForActivity(
            @NonNull String keycloakSubject,
            @NonNull Long activityId,
            @NonNull String newName) {
        String token = tokenService.getToken(keycloakSubject);
        UpdatableActivity updatableActivity = createUpdatableActivity(activityId, newName, token);
        return restClient.put()
                .uri("activities/{id}", activityId)
                .contentType(MediaType.APPLICATION_JSON)
                .body(updatableActivity)
                .headers(httpHeaders -> httpHeaders.setBearerAuth(token))
                .retrieve()
                .body(DetailedActivity.class);
    }

    private UpdatableActivity createUpdatableActivity(Long activityId, String newName, String token) {
        DetailedActivity activity = restClient.get()
                .uri("/activities/{activityId}", activityId)
                .headers(httpHeaders -> httpHeaders.setBearerAuth(token))
                .retrieve()
                .body(DetailedActivity.class);
        log.info("Replacing name \"{}\" with \"{}\" for activity {}", activity.getName(), newName, activity.getId());
        return new UpdatableActivity()
                .name(newName)
                .commute(activity.getCommute())
                .description(activity.getDescription())
                .type(activity.getType())
                .gearId(activity.getGearId())
                .hideFromHome(activity.getHideFromHome())
                .trainer(activity.getTrainer())
                .sportType(activity.getSportType());
    }
}
