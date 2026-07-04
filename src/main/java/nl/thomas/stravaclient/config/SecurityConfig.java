package nl.thomas.stravaclient.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import nl.thomas.stravaclient.authentication.KeycloakTokenFilter;
import nl.thomas.stravaclient.authentication.PendingLoginContextAuthorizationRequestRepository;
import nl.thomas.stravaclient.authentication.StravaOAuth2FailureHandler;
import nl.thomas.stravaclient.authentication.StravaOAuth2SuccessHandler;

@EnableWebSecurity
@Configuration
public class SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain apiSecurityFilterChain(HttpSecurity http, KeycloakTokenFilter keycloakTokenFilter) throws Exception {
        return http
                .securityMatcher("/athlete/**", "/activity/name", "/prepare-login")
                .csrf(csrf -> csrf.ignoringRequestMatchers("/activity/name")) // Required for put requests, otherwise Forbidden status
                .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .addFilterAfter(keycloakTokenFilter, BearerTokenAuthenticationFilter.class)
                .build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain stravaLoginSecurityFilterChain(
            HttpSecurity http,
            StravaOAuth2SuccessHandler stravaOAuth2SuccessHandler,
            StravaOAuth2FailureHandler stravaOAuth2FailureHandler,
            PendingLoginContextAuthorizationRequestRepository pendingLoginContextAuthorizationRequestRepository) throws Exception {
        return http
                .securityMatcher("/oauth2/**", "/login/**", "/strava-login")
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                .oauth2Login(oauth2Login -> oauth2Login
                        .authorizationEndpoint(authorizationEndpoint -> authorizationEndpoint
                                .authorizationRequestRepository(pendingLoginContextAuthorizationRequestRepository))
                        .failureHandler(stravaOAuth2FailureHandler)
                        .successHandler(stravaOAuth2SuccessHandler))
                .build();
    }

    @Bean
    @Order(3)
    public SecurityFilterChain fallbackSecurityFilterChain(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(authorize -> authorize.anyRequest().denyAll())
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${keycloak.issuer-uri}") String issuerUri) {
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withJwkSetUri(issuerUri + "/protocol/openid-connect/certs").build();
        jwtDecoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuerUri));
        return jwtDecoder;
    }

}
