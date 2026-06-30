# Strava client

## Description
Run `mvn package` to let OpenApi generate the Strava model as per contract published by Strava 
https://developers.strava.com/swagger/swagger.json.

Set `STRAVA_CLIENT_ID` and `STRAVA_CLIENT_SECRET` as environment variables.

## Authentication flow

- The API endpoints accept only a valid Keycloak bearer token.
- The application keeps an in-memory mapping from the Keycloak subject (`sub`) to the linked Strava authorization.
- If a valid Keycloak token is present but no Strava authorization is linked yet, the API redirects the browser to the Strava login flow.
- After a successful Strava login, the mapping is stored in memory and the user is redirected to `STRAVA_LOGIN_SUCCESS_REDIRECT_URI` or `/` by default.

The Keycloak issuer defaults to `http://localhost:9000/realms/hardlopen`, which matches the local compose setup.
