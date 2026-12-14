package am.teamtv.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;

public final class TestConfig {

    private static final JsonNode CONFIG;
    private static final JsonNode SECRETS;

    static {
        try {
            ObjectMapper mapper = new ObjectMapper();

            CONFIG = mapper.readTree(
                    Path.of("config", "config.json").toFile()
            );

            SECRETS = mapper.readTree(
                    Path.of("config", "secrets.json").toFile()
            );

        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private TestConfig() {
    }

    private static JsonNode requiredNode(
            JsonNode root,
            String key
    ) {
        JsonNode node = root.path(key);

        if (node.isMissingNode() || node.isNull()) {
            throw new IllegalStateException(
                    "Missing configuration key: " + key
            );
        }

        return node;
    }

    private static String requiredText(
            JsonNode root,
            String key
    ) {
        JsonNode node = requiredNode(root, key);

        if (!node.isTextual() || node.asText().isBlank()) {
            throw new IllegalStateException(
                    "Invalid configuration value: " + key
            );
        }

        return node.asText();
    }

    /** True with -Denv=live: the live server (api.liveBaseUrl) and the live account (secrets testUsers.live). */
    public static boolean isLive() {
        return "live".equalsIgnoreCase(System.getProperty("env", ""));
    }

    /** True with -Denv=prelive: the prelive server (api.preliveBaseUrl) and its account (secrets testUsers.shop). */
    public static boolean isPrelive() {
        return "prelive".equalsIgnoreCase(System.getProperty("env", ""));
    }

    public static String apiBaseUrl() {
        JsonNode api = requiredNode(CONFIG, "api");
        return requiredText(api, isLive() ? "liveBaseUrl" : isPrelive() ? "preliveBaseUrl" : "baseUrl");
    }

    public static int apiTimeoutSeconds() {
        JsonNode api = requiredNode(CONFIG, "api");

        JsonNode timeout = requiredNode(
                api, "timeoutSeconds"
        );

        if (!timeout.isIntegralNumber()
                || timeout.asInt() <= 0) {
            throw new IllegalStateException(
                    "Invalid API timeout"
            );
        }

        return timeout.asInt();
    }

    public static JsonNode database(String alias) {
        JsonNode databases =
                requiredNode(CONFIG, "databases");

        return requiredNode(databases, alias);
    }

    public static JsonNode databaseCredentials(
            String credentialsKey
    ) {
        JsonNode databases =
                requiredNode(SECRETS, "databases");

        return requiredNode(databases, credentialsKey);
    }

    public static String dbUsername(String credentialsKey) {
        return requiredText(
                databaseCredentials(credentialsKey),
                "username"
        );
    }

    public static String dbPassword(String credentialsKey) {
        return requiredText(
                databaseCredentials(credentialsKey),
                "password"
        );
    }

    public static String appiumServerUrl() {
        JsonNode appium =
                requiredNode(CONFIG, "appium");

        return requiredText(appium, "serverUrl");
    }


    public static String appiumPlatformName() {
        return requiredText(
                requiredNode(CONFIG, "appium"),
                "platformName"
        );
    }

    public static String appiumAutomationName() {
        return requiredText(
                requiredNode(CONFIG, "appium"),
                "automationName"
        );
    }

    public static String appiumDeviceName() {
        return requiredText(
                requiredNode(CONFIG, "appium"),
                "deviceName"
        );
    }

    public static String appiumUdid() {
        return requiredText(
                requiredNode(CONFIG, "appium"),
                "udid"
        );
    }

    public static String appiumAppPackage() {
        return requiredText(
                requiredNode(CONFIG, "appium"),
                "appPackage"
        );
    }

    public static boolean appiumNoReset() {
        JsonNode node = requiredNode(
                requiredNode(CONFIG, "appium"),
                "noReset"
        );

        if (!node.isBoolean()) {
            throw new IllegalStateException(
                    "Invalid Appium noReset value"
            );
        }

        return node.asBoolean();
    }

    public static boolean appiumDontStopAppOnReset() {
        JsonNode node = requiredNode(
                requiredNode(CONFIG, "appium"),
                "dontStopAppOnReset"
        );

        if (!node.isBoolean()) {
            throw new IllegalStateException(
                    "Invalid Appium dontStopAppOnReset value"
            );
        }

        return node.asBoolean();
    }

    public static int appiumNewCommandTimeout() {
        JsonNode node = requiredNode(
                requiredNode(CONFIG, "appium"),
                "newCommandTimeout"
        );

        if (!node.isIntegralNumber() || node.asInt() <= 0) {
            throw new IllegalStateException(
                    "Invalid Appium newCommandTimeout value"
            );
        }

        return node.asInt();
    }

    /*
     * Accounts are entries under secrets.json testUsers, chosen by key:
     *  - default account: every non-VOD test (-Daccount.default=..., now usernameLogin); VOD tests use freeVod
 *    (BaseVodTest), except the VOD purchase cases;
     *  - purchase account: the purchase cases, where items must not be included (-Daccount.purchase=..., now usernameLogin).
     */

    /** secrets.json testUsers key of the account most tests run as. */
    public static String defaultAccountKey() {
        if (isLive()) {
            return "live";
        }
        if (isPrelive()) {
            return System.getProperty("account.default", "shop");
        }
        return System.getProperty("account.default", "usernameLogin");
    }

    /** secrets.json testUsers key of the account the purchase cases run as. */
    public static String purchaseAccountKey() {
        if (isLive()) {
            return "live";
        }
        if (isPrelive()) {
            return System.getProperty("account.purchase", "shop");
        }
        return System.getProperty("account.purchase", "usernameLogin");
    }

    public static String accountUsername(String key) {
        return requiredText(requiredNode(requiredNode(SECRETS, "testUsers"), key), "username");
    }

    public static String accountPassword(String key) {
        return requiredText(requiredNode(requiredNode(SECRETS, "testUsers"), key), "password");
    }

    /** Username of the default account (see defaultAccountKey()). */
    public static String testUsername() {
        return accountUsername(defaultAccountKey());
    }

    public static String testPassword() {
        return accountPassword(defaultAccountKey());
    }

    /** Username of the account for purchase cases (see purchaseAccountKey()). */
    public static String purchaseUsername() {
        return accountUsername(purchaseAccountKey());
    }

    public static String purchasePassword() {
        return accountPassword(purchaseAccountKey());
    }

    /** Account with free VOD (everything included), used by the VOD tests: secrets.json testUsers.freeVod. */
    public static String vodUsername() {
        return accountUsername(isLive() ? "live" : isPrelive() ? "shop" : "freeVod");
    }

    public static String vodPassword() {
        return accountPassword(isLive() ? "live" : isPrelive() ? "shop" : "freeVod");
    }


}
