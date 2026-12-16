package am.teamtv.api;

import am.teamtv.config.TestConfig;
import am.teamtv.models.ApiSession;

import io.restassured.path.json.JsonPath;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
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
    private static final Map<String, String> PASSWORDS = new HashMap<>();
    private static final String DEVICE_LIMIT = "Device limit error";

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
        for (Map.Entry<String, ApiSession> cached : new ArrayList<>(SESSION.entrySet())) {
            ApiSession s = cached.getValue();
            String username = cached.getKey();
            if (s != null && s.subscriberId() != null && s.subscriberId().equals(expired.subscriberId())
                    && PASSWORDS.containsKey(username)) {
                JSON.remove(username);
                SESSION.remove(username);
                return session(username, PASSWORDS.get(username));
            }
        }
        return null;
    }

    private static synchronized JsonPath json(String username, String password) {
        PASSWORDS.put(username, password);
        return JSON.computeIfAbsent(username, u -> login(u, password));
    }

    /**
     * Logs in as the account's usual test device; if the account is at its device limit, tries the other test device
     * ID (it may already be one of the account's devices), so a full account does not fail every API call.
     */
    private static JsonPath login(String username, String password) {
        String preferred = username.equals(TestConfig.accountUsername("usernameLogin"))
                ? AuthApi.TEST_MOBILE_UNIQUE_ID : AuthApi.TEST_MOBILE_UNIQUE_ID_2;
        String other = preferred.equals(AuthApi.TEST_MOBILE_UNIQUE_ID)
                ? AuthApi.TEST_MOBILE_UNIQUE_ID_2 : AuthApi.TEST_MOBILE_UNIQUE_ID;
        AuthApi auth = new AuthApi();
        String error = auth.loginError(AuthApi.mobileLoginBody(username, password, preferred), AuthApi.MOBILE_LOGIN_HEADERS);
        String device = preferred;
        if (DEVICE_LIMIT.equals(error)) {
            LoggerFactory.getLogger(SharedApiLogin.class).warn(
                    "API login: account is at its device limit as '{}', trying test device '{}'", preferred, other);
            device = other;
        }
        return auth.loginJson(AuthApi.mobileLoginBody(username, password, device), AuthApi.MOBILE_LOGIN_HEADERS);
    }

    private static synchronized ApiSession session(String username, String password) {
        return SESSION.computeIfAbsent(username, u -> AuthApi.toSession(json(u, password)));
    }
}
