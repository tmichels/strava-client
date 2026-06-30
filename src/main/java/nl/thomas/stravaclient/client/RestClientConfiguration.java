package nl.thomas.stravaclient.client;

import lombok.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfiguration {

    private static final Logger log = LoggerFactory.getLogger(RestClientConfiguration.class);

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
            log.info(
                    "{} response for {} from Strava to {} request {}",
                    response.getStatusCode(),
                    SecurityContextHolder.getContext().getAuthentication().getPrincipal(),
                    request.getMethod(),
                    request.getURI());
            return response;
        };
    }
}
