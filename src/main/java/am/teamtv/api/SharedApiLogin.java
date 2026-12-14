package am.teamtv.api;

import am.teamtv.config.TestConfig;
import am.teamtv.models.ApiSession;

import io.restassured.path.json.JsonPath;

import java.util.HashMap;
import java.util.Map;

/**
 * One API login per account per test run, shared by every check that needs login data
 * (channel list and countries, EPG day range, subscriber ID, token for other endpoints).
 *
 * Logs in like the Android app (deviceType "mobile", app headers) but as the test's own
 * device {@link AuthApi#TEST_MOBILE_UNIQUE_ID}, so the phone's session is never touched.
 *
 * json()/session() are the main test user; vodJson()/vodSession() the free-VOD account the VOD tests use.
 * Each account logs in as its own test device: sharing one device ID would cancel the other account's token.
 */
public final class SharedApiLogin {

    private static final Map<String, JsonPath> JSON = new HashMap<>();
    private static final Map<String, ApiSession> SESSION = new HashMap<>();

    private SharedApiLogin() {
    }

    /** The full login response of the default account (logs in on first use). */
    public static JsonPath json() {
        return json(TestConfig.testUsername(), TestConfig.testPassword());
    }

    /** Token, subscriber, service point and EPG range of the default account. */
    public static ApiSession session() {
        return session(TestConfig.testUsername(), TestConfig.testPassword());
    }

    /** Session of the account the purchase cases run as. */
    public static ApiSession purchaseSession() {
        return session(TestConfig.purchaseUsername(), TestConfig.purchasePassword());
    }

    /** Login response of the account under secrets.json {@code testUsers.<key>} (e.g. the Shop tests' shop / shop2). */
    public static JsonPath jsonFor(String key) {
        return json(TestConfig.accountUsername(key), TestConfig.accountPassword(key));
    }

    /** Session of the account under secrets.json {@code testUsers.<key>}. */
    public static ApiSession sessionFor(String key) {
        return session(TestConfig.accountUsername(key), TestConfig.accountPassword(key));
    }

    /** Login response of the free-VOD account. */
    public static JsonPath vodJson() {
        return json(TestConfig.vodUsername(), TestConfig.vodPassword());
    }

    /** Session of the free-VOD account (VOD tests). */
    public static ApiSession vodSession() {
        return session(TestConfig.vodUsername(), TestConfig.vodPassword());
    }

    /**
     * Logs the account of an expired session in again and returns its new session (null if the session is not one
     * of these accounts). Every later session() / vodSession() call returns the new one too.
     */
    public static synchronized ApiSession renew(ApiSession expired) {
        for (String[] account : new String[][]{
                {TestConfig.testUsername(), TestConfig.testPassword()},
                {TestConfig.purchaseUsername(), TestConfig.purchasePassword()},
                {TestConfig.vodUsername(), TestConfig.vodPassword()}}) {
            ApiSession cached = SESSION.get(account[0]);
            if (cached != null && cached.subscriberId() != null && cached.subscriberId().equals(expired.subscriberId())) {
                JSON.remove(account[0]);
                SESSION.remove(account[0]);
                return session(account[0], account[1]);
            }
        }
        return null;
    }

    private static synchronized JsonPath json(String username, String password) {
        return JSON.computeIfAbsent(username, u -> new AuthApi().loginJson(
                AuthApi.mobileLoginBody(u, password, u.equals(TestConfig.accountUsername("usernameLogin"))
                        ? AuthApi.TEST_MOBILE_UNIQUE_ID : AuthApi.TEST_MOBILE_UNIQUE_ID_2),
                AuthApi.MOBILE_LOGIN_HEADERS));
    }

    private static synchronized ApiSession session(String username, String password) {
        return SESSION.computeIfAbsent(username, u -> AuthApi.toSession(json(u, password)));
    }
}
