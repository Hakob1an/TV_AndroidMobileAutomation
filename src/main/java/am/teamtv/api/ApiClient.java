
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
        return send(r -> r.when().get(endpoint));
    }

    public Response post(String endpoint, Object body) {
        return send(r -> r.body(body).when().post(endpoint));
    }

    public Response post(String endpoint, Object body, java.util.Map<String, String> headers) {
        return send(r -> r.headers(headers).body(body).when().post(endpoint));
    }

    public Response put(String endpoint, Object body) {
        return send(r -> r.body(body).when().put(endpoint));
    }

    public Response delete(String endpoint) {
        return send(r -> r.when().delete(endpoint));
    }

    /**
     * Sends the request; if the API says the token has expired (status 3), logs the same account in again
     * (SharedApiLogin) and repeats it once. Long test runs outlive the login token.
     */
    private Response send(java.util.function.Function<RequestSpecification, Response> call) {
        Response response = call.apply(request());
        if (session != null && tokenExpired(response)) {
            ApiSession renewed = SharedApiLogin.renew(session);
            if (renewed != null) {
                session = renewed;
                response = call.apply(request());
            }
        }
        return response;
    }

    private static boolean tokenExpired(Response response) {
        try {
            Object status = response.jsonPath().get("status");
            return status instanceof Number n && n.intValue() == 3;
        } catch (RuntimeException notJson) {
            return false;
        }
    }
}
