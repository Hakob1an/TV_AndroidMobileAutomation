
package am.teamtv.tests.auth;

import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;

import am.teamtv.pages.AuthenticationNavigator;
import am.teamtv.pages.LoginPage;
import am.teamtv.pages.WelcomePage;
import am.teamtv.pages.ChannelsPage;
import am.teamtv.pages.ProfilePage;

import io.appium.java_client.android.AndroidDriver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;

import org.openqa.selenium.support.ui.WebDriverWait;

public class LoginTest extends BaseTest {

    private static final String APP_PACKAGE =
            "tv.mediastage.beetv";

    private static final Logger log =
            LoggerFactory.getLogger(LoginTest.class);

    private AndroidDriver driver;
    private AuthenticationNavigator authNavigator;
    private LoginPage loginPage;

    // ==================== Setup ====================

    @BeforeMethod(alwaysRun = true)
    public void prepareLoginTest() {

        log.info("========== Preparing Login test ==========");

        driver = DriverManager.getDriver();

        Assert.assertNotNull(
                driver,
                "Appium driver is not initialized"
        );

        driver.activateApp(APP_PACKAGE);

        authNavigator = new AuthenticationNavigator(driver);

        // Navigates to Login if the app is on
        // Welcome or already on the Login screen.
        loginPage = authNavigator.openLogin();

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login page was not displayed"
        );

        loginPage.clearLoginFields();

        log.info("Login test setup completed");
    }

    // ==================== LOG-001 ====================

    @Test(
            priority = 1,
            description = "LOG-001: Verify Login screen UI"
    )
    public void verifyLoginScreenUI() {

        log.info("LOG-001: Verifying Login UI");

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login screen is not displayed"
        );

        Assert.assertTrue(
                loginPage.isPasswordVisibilityButtonDisplayed(),
                "Password visibility control is missing"
        );

        Assert.assertTrue(
                loginPage.isForgotPasswordDisplayed(),
                "Forgot Password control is missing"
        );

        Assert.assertTrue(
                loginPage.isRegistrationButtonDisplayed(),
                "Sign Up control is missing"
        );

        Assert.assertTrue(
                loginPage.isSwitchLoginModeButtonDisplayed(),
                "Username/email switch is missing"
        );

        Assert.assertFalse(
                loginPage.isLoginButtonEnabled(),
                "Login button should be disabled when fields are empty"
        );

        log.info("LOG-001 passed");
    }

    // ==================== LOG-002 ====================

    @Test(
            priority = 2,
            description = "LOG-002: Verify username/email switching"
    )
    public void verifyLoginModeSwitching() {

        log.info("LOG-002: Verifying login mode switching");

        loginPage.switchToUsernameLogin();

        Assert.assertTrue(
                loginPage.isUsernameLoginMode(),
                "Username login mode was not selected"
        );

        loginPage.switchToEmailLogin();

        Assert.assertTrue(
                loginPage.isEmailLoginMode(),
                "Email login mode was not selected"
        );

        loginPage.switchToUsernameLogin();

        Assert.assertTrue(
                loginPage.isUsernameLoginMode(),
                "Username login mode was not restored"
        );

        log.info("LOG-002 passed");
    }

    // ==================== LOG-003 ====================

    @Test(
            priority = 3,
            description = "LOG-003: Verify password visibility toggle"
    )
    public void verifyPasswordVisibility() {

        log.info("LOG-003: Verifying password visibility");

        loginPage.enterPassword("123456");

        Assert.assertTrue(
                loginPage.isPasswordMasked(),
                "Password should initially be masked"
        );

        loginPage.togglePasswordVisibility();

        Assert.assertFalse(
                loginPage.isPasswordMasked(),
                "Password should become visible"
        );

        loginPage.togglePasswordVisibility();

        Assert.assertTrue(
                loginPage.isPasswordMasked(),
                "Password should be masked again"
        );

        log.info("LOG-003 passed");
    }

    // ==================== LOG-004 ====================

    @Test(
            priority = 4,
            description = "LOG-004: Verify back navigation"
    )
    public void verifyLoginBackNavigation() {

        log.info("LOG-004: Verifying back navigation");

        loginPage.returnFromLogin();

        WelcomePage welcomePage = new WelcomePage(driver);

        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not restored"
        );

        log.info("LOG-004 passed");
    }

    @Test(
            priority = 4,
            description = "Verify Android system Back returns from Login to Welcome"
    )
    public void verifyLoginSystemBackNavigation() {
        loginPage.pressSystemBack();

        WelcomePage welcomePage = new WelcomePage(driver);
        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not restored after pressing Android system Back"
        );
    }

    // ==================== LOG-005 ====================

    @Test(
            priority = 5,
            description = "LOG-005: Successful username login"
    )
    public void verifySuccessfulUsernameLogin() {

        log.info("LOG-005: Verifying successful username login");

        loginPage.switchToUsernameLogin();

        Assert.assertTrue(
                loginPage.isUsernameLoginMode(),
                "Username mode was not selected"
        );

        // Login through the Android application.
        // No separate RestAssured request.
        loginPage.login(
                TestConfig.testUsername(),
                TestConfig.testPassword()
        );

        ChannelsPage channelsPage = new ChannelsPage(driver);

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "Channels screen was not displayed after login"
        );

        ProfilePage profilePage = new ProfilePage(driver);

        profilePage.openProfile();

        Assert.assertTrue(
                profilePage.isProfileDisplayed(),
                "Authenticated Profile screen was not displayed"
        );

        Assert.assertFalse(
                profilePage.getUserId().isBlank(),
                "Authenticated user ID is empty"
        );

        Assert.assertTrue(
                profilePage.isLogoutButtonDisplayed(),
                "Logout button is missing"
        );

        log.info("LOG-005 passed: Successful login verified");
    }

    // ==================== Cleanup ====================

    @AfterMethod(alwaysRun = true)
    public void cleanupLoginTest() {

        log.info("Cleaning up Login test");

        if (driver == null) {
            return;
        }

        // If Login is still displayed, return to Welcome.
        if (loginPage != null && loginPage.isVisibleNow()) {

            loginPage.returnFromLogin();

            log.info("Returned to Welcome screen");

            return;
        }

        // If the user is authenticated, attempt UI logout.
        ProfilePage profilePage = new ProfilePage(driver);

        if (profilePage.isProfileDisplayed()) {

            authNavigator.logoutFromProfile();

            WebDriverWait logoutWait = new WebDriverWait(
                    driver,
                    Duration.ofSeconds(15)
            );

            WelcomePage welcomePage = new WelcomePage(driver);

            logoutWait.until(
                    d -> welcomePage.isWelcomePageDisplayed()
            );

            log.info("Logout completed and Welcome displayed");
        }
    }
}
