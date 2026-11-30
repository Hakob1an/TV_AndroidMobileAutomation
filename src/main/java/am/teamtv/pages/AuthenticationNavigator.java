
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class AuthenticationNavigator {

    private static final String APP_PACKAGE =
            "tv.mediastage.beetv";

    private final AndroidDriver driver;
    private final WebDriverWait wait;

    // ==================== Locators ====================

    private final By welcomeLoginButton =
            AppiumBy.id(APP_PACKAGE + ":id/signin");

    private final By loginIdentifierField =
            AppiumBy.id(APP_PACKAGE + ":id/emailET");

    private final By profileTab =
            AppiumBy.id(APP_PACKAGE + ":id/profileTab");

    private final By logoutButton =
            AppiumBy.id(APP_PACKAGE + ":id/signoutButton");

    // ==================== Constructor ====================

    public AuthenticationNavigator(AndroidDriver driver) {
        this.driver = driver;

        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(15)
        );
    }

    // ==================== Helpers ====================

    private boolean isVisible(By locator) {

        for (WebElement element : driver.findElements(locator)) {
            if (element.isDisplayed()) {
                return true;
            }
        }

        return false;
    }

    // ==================== Login Navigation ====================

    public LoginPage openLogin() {

        LoginPage loginPage = new LoginPage(driver);

        // Case 1: Already on Login
        if (isVisible(loginIdentifierField)) {
            return loginPage;
        }

        // Case 2: Welcome screen
        if (isVisible(welcomeLoginButton)) {

            WelcomePage welcomePage =
                    new WelcomePage(driver);

            LoginPage openedLogin = welcomePage.openLogin();

            wait.until(
                    d -> openedLogin.isLoginPageDisplayed()
            );

            return openedLogin;
        }

        // Case 3: Unknown or authenticated state
        throw new IllegalStateException(
                "Cannot open Login screen. " +
                        "Application is not currently on " +
                        "the Welcome or Login screen. " +
                        "Guest and authenticated state handling " +
                        "have not been implemented yet."
        );
    }

    // ==================== Logout Navigation ====================

    public void logoutFromProfile() {

        ProfilePage profilePage = new ProfilePage(driver);

        // Navigate to Profile if needed
        if (!isVisible(logoutButton)) {

            if (!isVisible(profileTab)) {
                throw new IllegalStateException(
                        "Cannot navigate to Profile. " +
                                "Profile tab is not available."
                );
            }

            profilePage.openProfile();
        }

        // Tap the actual logout control
        profilePage.tapLogout();

        // Do not assume the user is logged out yet.
        // The app may show a confirmation dialog.
    }
}
