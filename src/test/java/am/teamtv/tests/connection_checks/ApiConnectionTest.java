
package am.teamtv.tests.connection_checks;

import am.teamtv.api.ApiClient;
import am.teamtv.config.TestConfig;
import am.teamtv.api.AuthApi;
import am.teamtv.models.ApiSession;

import io.restassured.response.Response;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

public class ApiConnectionTest {

    @Test
    public void verifyApiConnection() {

        // 1. Device information

        Map<String, Object> deviceInfo = new HashMap<>();

        deviceInfo.put("applicationId", "pc_telecom");
        deviceInfo.put("deviceModelName", "Win32");
        deviceInfo.put("name", "Desctop -");
        deviceInfo.put("mac", "12");
        deviceInfo.put("uniqueId", "12");
        deviceInfo.put("deviceType", "pc");

        Map<String, Object> loginBody = new HashMap<>();

        loginBody.put("deviceInfo", deviceInfo);
        loginBody.put("locale", "hy_AM");
        loginBody.put("userName", TestConfig.testUsername());
        loginBody.put("password", TestConfig.testPassword());
        loginBody.put("servicePointId", 0);
        loginBody.put("epgVersion", null);

        // 3. Login using AuthApi
        AuthApi authApi = new AuthApi();

        ApiSession session = authApi.login(loginBody);

        // 4. Verify session information
        Assert.assertNotNull(
                session.accessToken(),
                "Access token is missing"
        );

        Assert.assertFalse(
                session.accessToken().isBlank(),
                "Access token is empty"
        );

        Assert.assertNotNull(
                session.subscriberId(),
                "Subscriber ID is missing"
        );

        Assert.assertNotNull(
                session.servicePointId(),
                "Service Point ID is missing"
        );

        Assert.assertNotNull(
                session.tariff(),
                "Tariff code is missing"
        );

        Assert.assertFalse(
                session.tariff().isBlank(),
                "Tariff code is empty"
        );

        System.out.println("Login successful!");
        System.out.println(
                "Subscriber ID: " + session.subscriberId()
        );
        System.out.println(
                "Service Point ID: " + session.servicePointId()
        );
        System.out.println(
                "Location: " + session.location()
        );
        System.out.println(
                "Tariff: " + session.tariff()
        );

        // 5. Create an authenticated API client
        ApiClient apiClient = new ApiClient();

        apiClient.setSession(session);

        // 6. Call the Home API
        Response homeResponse = apiClient.get(
                "/middleware/stb/api/v3/device/home/get"
        );

        System.out.println(
                "Home API HTTP status: "
                        + homeResponse.getStatusCode()
        );

        // 7. Verify Home API response
        Assert.assertEquals(
                homeResponse.getStatusCode(),
                200,
                "Home API request failed"
        );

        Assert.assertEquals(
                homeResponse.jsonPath().getInt("status"),
                0,
                "Home API returned an unsuccessful status"
        );

        Assert.assertNotNull(
                homeResponse.jsonPath().get("result"),
                "Home API result is missing"
        );

        System.out.println(
                "API connection and authentication tests PASSED!"
        );
    }
}
