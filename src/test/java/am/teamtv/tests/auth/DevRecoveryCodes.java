package am.teamtv.tests.auth;

import am.teamtv.api.AuthApi;
import am.teamtv.config.TestConfig;
import am.teamtv.database.DatabaseClient;
import org.openqa.selenium.support.ui.FluentWait;

import java.sql.SQLException;
import java.time.Duration;
import java.util.Objects;

/** Only for the two dedicated DEV fixtures. Never print codes or include them in assertion messages. */
final class DevRecoveryCodes {
    private final DatabaseClient db = new DatabaseClient();
    private final long subscriber;
    private final String identity;
    private final String column;
    private String previous;

    DevRecoveryCodes(boolean email) {
        if (!"https://ttv-dev.teamcloud.am".equals(TestConfig.apiBaseUrl())) {
            throw new IllegalStateException("Automatic code entry requires DEV");
        }
        String key = email ? "recoveryEmail" : "recoveryPhone";
        identity = TestConfig.accountUsername(key);
        column = email ? "login_email" : "login_phone";
        Long id = new AuthApi().loginJson(AuthApi.mobileLoginBody(identity, TestConfig.accountPassword(key)),
                AuthApi.MOBILE_LOGIN_HEADERS).getLong("result.subscriberId");
        if (id == null || id <= 0) throw new IllegalStateException("No authenticated DEV fixture");
        subscriber = id;
        previous = read();
    }

    private String read() {
        try {
            return db.queryOne("subscription_management",
                    "SELECT verification_code FROM subscription_management_copy4.subscriber WHERE id = ? AND "
                            + column + " = ?", row -> row.getString(1), subscriber, identity);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read the authenticated DEV fixture", e);
        }
    }

    static boolean fresh(String value, String prior) {
        return value != null && value.matches("[0-9]{4}") && !Objects.equals(value, prior);
    }

    String next() {
        previous = new FluentWait<>(this).withTimeout(Duration.ofSeconds(30))
                .pollingEvery(Duration.ofSeconds(1))
                .withMessage("No fresh four-digit code for the DEV recovery request")
                .until(source -> {
                    String candidate = source.read();
                    return fresh(candidate, previous) ? candidate : null;
                });
        return previous;
    }
}
