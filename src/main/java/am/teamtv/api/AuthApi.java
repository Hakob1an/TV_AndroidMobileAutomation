
package am.teamtv.api;

import am.teamtv.models.ApiSession;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

public class AuthApi {

    private static final Logger log =
            LoggerFactory.getLogger(AuthApi.class);

    private static final String LOGIN_ENDPOINT =
            "/middleware/stb/api/v3/auth/login";

    private final ApiClient apiClient;

    public AuthApi() {
        this.apiClient = new ApiClient();
    }

    public ApiSession login(Map<String, Object> loginBody) {

        // 1. Start login
        log.info("Starting TeamTV API login");

        // 2. Send login request
        Response response = apiClient.post(
                LOGIN_ENDPOINT,
                loginBody
        );

        int httpStatus = response.getStatusCode();

        log.info("Login HTTP status: {}", httpStatus);

        // 3. Verify HTTP status
        if (httpStatus != 200) {

            log.error(
                    "Login request failed. HTTP status: {}",
                    httpStatus
            );

            throw new IllegalStateException(
                    "Login failed. HTTP status: " + httpStatus
            );
        }

        // 4. Parse JSON response
        JsonPath json = response.jsonPath();

        Integer status = json.getInt("status");

        if (status == null || status != 0) {

            log.error(
                    "Login returned unsuccessful API status: {}",
                    status
            );

            throw new IllegalStateException(
                    "Login returned unsuccessful status: " + status
            );
        }

        // 5. Extract login information
        String accessToken =
                json.getString("result.accessToken");

        String refreshToken =
                json.getString("result.refreshToken");

        Long subscriberId =
                json.getLong("result.subscriberId");

        Long servicePointId =
                json.getLong("result.servicePointId");

        String location =
                json.getString("result.locationDetected");

        String tariff =
                json.getString("result.tariff");

        // 6. Validate required session fields
        if (accessToken == null || accessToken.isBlank()
                || subscriberId == null
                || servicePointId == null
                || location == null || location.isBlank()
                || tariff == null || tariff.isBlank()) {

            log.error(
                    "Login response is missing required session data"
            );

            throw new IllegalStateException(
                    "Login response is missing required session data"
            );
        }

        // 7. Create session
        ApiSession session = new ApiSession(
                accessToken,
                refreshToken,
                subscriberId,
                servicePointId,
                location,
                tariff
        );

        // 8. Log successful authentication
        log.info("TeamTV login successful");
        log.info("Tariff code: {}", session.tariff());
        log.debug("API session created successfully");

        return session;
    }
}
