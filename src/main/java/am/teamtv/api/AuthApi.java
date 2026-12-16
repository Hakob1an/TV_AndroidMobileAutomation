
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

    /**
     * Login body for API-only checks. Uses the same "pc" device (uniqueId "12") as ApiConnectionTest:
     * the backend reuses the existing service point for a known uniqueId, so no new device is created.
     */
    public static Map<String, Object> pcLoginBody(String userName, String password) {
        Map<String, Object> deviceInfo = new java.util.HashMap<>();
        deviceInfo.put("applicationId", "pc_telecom");
        deviceInfo.put("deviceModelName", "Win32");
        deviceInfo.put("name", "Desctop -");
        deviceInfo.put("mac", "12");
        deviceInfo.put("uniqueId", "12");
        deviceInfo.put("deviceType", "pc");

        Map<String, Object> body = new java.util.HashMap<>();
        body.put("deviceInfo", deviceInfo);
        body.put("locale", "hy_AM");
        body.put("userName", userName);
        body.put("password", password);
        body.put("servicePointId", 0);
        body.put("epgVersion", null);
        return body;
    }

    /**
     * Fixed ID of the test's own "phone". Never the real phone's uniqueId: logging in with that
     * could replace the app's session. The backend registers this device once and reuses it.
     */
    public static final String TEST_MOBILE_UNIQUE_ID = "autotest-android-01";

    /**
     * Device ID for a second test account (free-VOD). One device ID belongs to one account at a time: logging a
     * second account in with the same ID cancels the first account's token (its calls then return status 1).
     */
    public static final String TEST_MOBILE_UNIQUE_ID_2 = "autotest-android-02";

    /** Headers the Android app sends with login (captured with Proxyman). */
    public static final Map<String, String> MOBILE_LOGIN_HEADERS = Map.of(
            "application-id", "tv.mediastage.beetv",
            "location-selected", "AM");

    /** Login body in the same shape as the Android app's (captured with Proxyman), with the test's own device. */
    public static Map<String, Object> mobileLoginBody(String userName, String password) {
        return mobileLoginBody(userName, password, TEST_MOBILE_UNIQUE_ID);
    }

    /** Same, with the given test device ID. */
    public static Map<String, Object> mobileLoginBody(String userName, String password, String uniqueId) {
        Map<String, Object> deviceInfo = new java.util.HashMap<>();
        deviceInfo.put("appVersion", 604);
        deviceInfo.put("deviceModelName", "Autotest");
        deviceInfo.put("deviceType", "mobile");
        deviceInfo.put("name", "Autotest");
        deviceInfo.put("os", "Android");
        deviceInfo.put("osApiVersion", 30);
        deviceInfo.put("uniqueId", uniqueId);

        Map<String, Object> body = new java.util.HashMap<>();
        body.put("deviceInfo", deviceInfo);
        body.put("epgVersion", null);
        body.put("userName", userName);
        body.put("password", password);
        return body;
    }

    /** Logs in and returns the whole login response (for data beyond ApiSession, e.g. channelsArray). */
    public JsonPath loginJson(Map<String, Object> loginBody) {
        return loginJson(loginBody, Map.of());
    }

    public JsonPath loginJson(Map<String, Object> loginBody, Map<String, String> headers) {
        log.info("Starting TeamTV API login ({})", loginBody.get("deviceInfo") instanceof Map<?, ?> d ? d.get("deviceType") : "?");
        Response response = apiClient.post(LOGIN_ENDPOINT, loginBody, headers);
        log.info("Login HTTP status: {}", response.getStatusCode());
        if (response.getStatusCode() != 200) {
            throw new IllegalStateException("Login failed. HTTP status: " + response.getStatusCode());
        }
        JsonPath json = response.jsonPath();
        Integer status = json.getInt("status");
        if (status == null || status != 0) {
            throw new IllegalStateException("Login returned unsuccessful status: " + status);
        }
        return json;
    }

    /**
     * The backend's error for this login, e.g. "Device limit error" or "Invalid user name or password"; null when the
     * login succeeds. Does not throw for a refused login.
     */
    public String loginError(Map<String, Object> loginBody, Map<String, String> headers) {
        Response response = apiClient.post(LOGIN_ENDPOINT, loginBody, headers);
        if (response.getStatusCode() != 200) {
            return "HTTP " + response.getStatusCode();
        }
        JsonPath json = response.jsonPath();
        Integer status = json.getInt("status");
        if (status != null && status == 0) {
            return null;
        }
        String error = json.getString("error");
        return error == null || error.isBlank() ? "status " + status : error;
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
                tariff,
                findInt(json.get("result"), "epgBackDays"),
                findInt(json.get("result"), "epgForwardDays")
        );

        // 8. Log successful authentication
        log.info("TeamTV login successful");
        log.info("Tariff code: {}", session.tariff());
        log.debug("API session created successfully");

        return session;
    }

    /** Builds an ApiSession from a login response read with loginJson. */
    public static ApiSession toSession(JsonPath json) {
        String accessToken = json.getString("result.accessToken");
        Long subscriberId = json.getLong("result.subscriberId");
        Long servicePointId = json.getLong("result.servicePointId");
        String location = json.getString("result.locationDetected");
        if (accessToken == null || accessToken.isBlank() || subscriberId == null || servicePointId == null) {
            throw new IllegalStateException("Login response is missing required session data");
        }
        return new ApiSession(
                accessToken,
                json.getString("result.refreshToken"),
                subscriberId,
                servicePointId,
                location,
                json.getString("result.tariff"),
                findInt(json.get("result"), "epgBackDays"),
                findInt(json.get("result"), "epgForwardDays"));
    }

    /** Finds the first value of the given key anywhere in a parsed JSON tree; -1 if absent or not a number. */
    private static int findInt(Object node, String key) {
        if (node instanceof Map<?, ?> map) {
            if (map.containsKey(key) && map.get(key) != null) {
                try {
                    return Integer.parseInt(String.valueOf(map.get(key)).trim());
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
            for (Object child : map.values()) {
                int found = findInt(child, key);
                if (found != -1) {
                    return found;
                }
            }
        } else if (node instanceof java.util.List<?> list) {
            for (Object child : list) {
                int found = findInt(child, key);
                if (found != -1) {
                    return found;
                }
            }
        }
        return -1;
    }
}
