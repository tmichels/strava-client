package nl.thomas.stravaclient.authentication;

public class AuthenticationConstants {
    public static final String KEYCLOAK_SUBJECT_AUTH_REQUEST_ATTRIBUTE = "strava-login-keycloak-subject";
    public static final String RETURN_URI_AUTH_REQUEST_ATTRIBUTE = "strava-login-return-uri-auth-request";
    public static final String RETURN_URI_SESSION_ATTRIBUTE = "strava-login-return-uri";
    public static final String KEYCLOAK_SUBJECT = "pending-keycloak-subject";

    private AuthenticationConstants() {
        // Utility class
    }
}


