package am.teamtv.api;

import am.teamtv.models.ApiSession;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/** Service points (devices) registered for a subscriber. */
public class ServicePointApi {

    private static final Logger log = LoggerFactory.getLogger(ServicePointApi.class);

    private static final String ACTIVE_SERVICE_POINTS =
            "/middleware/stb/api/v3/service-point/activeServicePoints/";

    /** One entry of result.list. deviceType is e.g. "pc", "android" (STB) or "mobile". */
    public record ServicePoint(long id, String deviceType, String uuid) {
        public boolean isMobile() {
            return "mobile".equalsIgnoreCase(deviceType);
        }
    }

    private final ApiClient apiClient;

    public ServicePointApi(ApiSession session) {
        this.apiClient = new ApiClient();
        this.apiClient.setSession(session);
    }

    public List<ServicePoint> getActiveServicePoints(long subscriberId) {
        Response response = apiClient.get(ACTIVE_SERVICE_POINTS + subscriberId);

        if (response.getStatusCode() != 200) {
            throw new IllegalStateException("activeServicePoints HTTP status: " + response.getStatusCode());
        }

        JsonPath json = response.jsonPath();
        Integer status = json.getInt("status");
        if (status == null || status != 0) {
            throw new IllegalStateException("activeServicePoints API status: " + status);
        }

        List<Map<String, Object>> list = json.getList("result.list");
        List<ServicePoint> points = list.stream()
                .map(m -> new ServicePoint(
                        ((Number) m.get("id")).longValue(),
                        String.valueOf(m.get("deviceType")),
                        String.valueOf(m.get("uuid"))))
                .toList();

        log.info("activeServicePoints for subscriber {}: {} (total field: {})",
                subscriberId, points.size(), json.getInt("result.total"));
        return points;
    }
}
