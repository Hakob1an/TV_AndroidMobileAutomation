package am.teamtv.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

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

    /**
     * Login of testUsers.&lt;key&gt;. The same subscriber can have another login on dev (shop2 is 043510169 on prelive,
     * 0435101 on dev): an entry's optional "devUsername" / "devPassword" are used on dev instead.
     */
    public static String accountUsername(String key) {
        return accountField(key, "username");
    }

    public static String accountPassword(String key) {
        return accountField(key, "password");
    }

    private static String accountField(String key, String field) {
        JsonNode account = requiredNode(requiredNode(SECRETS, "testUsers"), key);
        if (isDev()) {
            String devField = "dev" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
            String devValue = account.path(devField).asText("");
            if (!devValue.isBlank()) {
                return devValue;
            }
        }
        return requiredText(account, field);
    }

    /** Neither live nor prelive: the dev backend. */
    public static boolean isDev() {
        return !isLive() && !isPrelive();
    }

    /** True when secrets.json testUsers has an entry for key. */
    /** Every key under secrets.json testUsers. */
    public static List<String> accountKeys() {
        List<String> keys = new ArrayList<>();
        SECRETS.path("testUsers").fieldNames().forEachRemaining(keys::add);
        return keys;
    }

    /** True when secrets.json testUsers.key has a non-empty password. */
    public static boolean hasAccountPassword(String key) {
        return !SECRETS.path("testUsers").path(key).path("password").asText("").isBlank();
    }

    public static boolean hasAccount(String key) {
        JsonNode node = SECRETS.path("testUsers").path(key);
        return !node.isMissingNode() && !node.path("username").asText("").isBlank();
    }

    /**
     * Changes the password of testUsers.&lt;key&gt; in memory and in config/secrets.json (git-ignored), so a password
     * the tests changed is never lost. Logs only the key, never the password.
     */
    public static synchronized void updateAccountPassword(String key, String password) {
        // Write the field this account is read from (devPassword on DEV when it has a dev login), and do the same for
        // every other account that signs in with the same login, so they never hold a stale password.
        String login = accountUsername(key);
        JsonNode users = requiredNode(SECRETS, "testUsers");
        List<String> updated = new ArrayList<>();
        users.fieldNames().forEachRemaining(k -> {
            JsonNode account = users.get(k);
            if (k.equals(key) || login.equals(accountField(k, "username"))) {
                boolean dev = isDev() && !account.path("devUsername").asText("").isBlank();
                ((com.fasterxml.jackson.databind.node.ObjectNode) account).put(dev ? "devPassword" : "password", password);
                updated.add(k);
            }
        });
        try {
            new ObjectMapper().writerWithDefaultPrettyPrinter()
                    .writeValue(Path.of("config", "secrets.json").toFile(), SECRETS);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save the new password of testUsers." + key + " to secrets.json", e);
        }
        org.slf4j.LoggerFactory.getLogger(TestConfig.class)
                .warn("secrets.json: password of testUsers.{} updated", updated);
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
