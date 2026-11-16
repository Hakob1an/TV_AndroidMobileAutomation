
package am.teamtv.api;

import am.teamtv.config.TestConfig;
import am.teamtv.models.ApiSession;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import io.restassured.config.HttpClientConfig;

public class ApiClient {

    private final String baseUrl;
    private ApiSession session;

    public ApiClient() {
        this.baseUrl = TestConfig.apiBaseUrl();
    }

    // Assign session after successful login
    public void setSession(ApiSession session) {
        if (session == null
                || session.accessToken() == null
                || session.accessToken().isBlank()) {
            throw new IllegalArgumentException(
                    "A valid API session is required"
            );
        }

        this.session = session;
    }

    private RequestSpecification request() {

        int timeout = TestConfig.apiTimeoutSeconds() * 1000;

        RequestSpecification request = RestAssured
                .given()
                .baseUri(baseUrl)
                .accept("application/json")
                .contentType("application/json")
                .header("Sp-Locale", "en_US")
                .config(
                        RestAssured.config().httpClient(
                                HttpClientConfig.httpClientConfig()
                                        .setParam(
                                                "http.connection.timeout",
                                                timeout
                                        )
                                        .setParam(
                                                "http.socket.timeout",
                                                timeout
                                        )
                        )
                );

        // Headers used after successful login
        if (session != null) {
            request.auth().oauth2(session.accessToken());

            request.header(
                    "service-point-id",
                    session.servicePointId()
            );

            request.header(
                    "location-selected",
                    session.location()
            );
        }

        return request;
    }

    public Response get(String endpoint) {
        return request()
                .when()
                .get(endpoint);
    }

    public Response post(String endpoint, Object body) {
        return request()
                .body(body)
                .when()
                .post(endpoint);
    }

    public Response put(String endpoint, Object body) {
        return request()
                .body(body)
                .when()
                .put(endpoint);
    }

    public Response delete(String endpoint) {
        return request()
                .when()
                .delete(endpoint);
    }
}
