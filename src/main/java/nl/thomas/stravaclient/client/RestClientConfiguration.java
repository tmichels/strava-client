package nl.thomas.stravaclient.client;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;

@Configuration
@Slf4j
public class RestClientConfiguration {

    @Bean
    RestClient restClient(@Value("${strava.baseurl}") @NonNull String stravaBaseUrl) {
        return RestClient.builder()
                .baseUrl(stravaBaseUrl)
                .requestInterceptor(logRequestAndResponse())
                .build();
    }

    private ClientHttpRequestInterceptor logRequestAndResponse() {
        return (request, body, execution) -> {
            var response = execution.execute(request, body);
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            log.info(
                    "{} response for {} from Strava to {} request {}",
                    response.getStatusCode(),
                    authentication != null ? authentication.getPrincipal() : "UNAUTHENTICATED",
                    request.getMethod(),
                    request.getURI());
            return response;
        };
    }
}
