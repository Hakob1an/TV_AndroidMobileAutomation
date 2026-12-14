package am.teamtv.tests.auth;

import am.teamtv.base.BaseGuestTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;

import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;

public class GuestAuthenticationTest extends BaseGuestTest {

    @Test(priority = 1,
            description = "Verify Quality Info Login redirects Guest to Login"
    )
    public void verifyGuestQualityInfoLoginNavigation() {
        log.info("Verifying Guest Quality Info + Login navigation");

        AndroidDriver driver = DriverManager.getDriver();

        ChannelDetailsPage detailsPage = openPlayableChannel(5);
        ChannelPlayerComponent player = detailsPage.player();

        Assert.assertTrue(
                player.isQualityInfoDisplayed(),
                "Quality Info container was not displayed"
        );

        Assert.assertTrue(
                player.isQualityInfoLoginButtonDisplayed(),
                "Quality Info Login button was not displayed"
        );

        Assert.assertTrue(
                player.isQualityInfoLoginButtonEnabled(),
                "Quality Info Login button should be enabled"
        );

        LoginPage loginPage =
                player.openLoginFromQualityInfo();

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login screen did not open after tapping Login"
        );

        try {
            loginPage.returnFromLogin();
            Assert.assertTrue(detailsPage.isChannelDetailsDisplayed(),
                    "Expected Channel Details after leaving Login");
        } catch (RuntimeException | AssertionError failure) {
            try {
                log.error("Unexpected screen after leaving Login: {}",
                        loginPage.describeCurrentScreen());
            } catch (RuntimeException diagnosticFailure) {
                failure.addSuppressed(diagnosticFailure);
            }
            throw failure;
        }

        detailsPage.tapBack();
        detailsPage.waitUntilClosed();
        Assert.assertTrue(new ChannelsPage(driver).isChannelsScreenDisplayed(),
                "Failed to return to Channels");

        log.info("Guest Quality Info Login navigation verified");
    }

    @Test(priority = 2,
            description = "Verify Guest can open Sign Up from Quality Info Login"
    )
    public void verifyGuestQualityInfoSignUpNavigation() {
        log.info("Verifying Guest Quality Info -> Login -> Sign Up navigation");

        AndroidDriver driver = DriverManager.getDriver();
        ChannelDetailsPage detailsPage = openChannelWithQualityInfo(5);
        LoginPage loginPage = new LoginPage(driver);
        RegistrationPage registrationPage = new RegistrationPage(driver);

        Throwable failure = null;
        boolean signUpTapped = false;
        try {
            detailsPage.player().openLoginFromQualityInfo();
            Assert.assertTrue(loginPage.isLoginPageDisplayed(),
                    "Login screen did not open from Quality Info");
            Assert.assertTrue(loginPage.isRegistrationButtonDisplayed(),
                    "Sign Up option is missing from Login");

            loginPage.tapRegistration();
            signUpTapped = true;
            new WebDriverWait(driver, Duration.ofSeconds(20))
                    .until(d -> !loginPage.isVisibleNow());
            Assert.assertTrue(registrationPage.isRegistrationPageDisplayed(),
                    "Registration screen did not open from Login");

            log.info("Guest reached Sign Up through Quality Info Login");
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            try {
                if (signUpTapped && !loginPage.isVisibleNow()
                        && registrationPage.isVisibleNow()) {
                    registrationPage.tapBack();
                    // Back can return directly to the channel, bypassing Login.
                    registrationPage.waitUntilClosed();
                }
                if (loginPage.isVisibleNow()) {
                    loginPage.returnFromLogin();
                }
                if (detailsPage.isChannelDetailsDisplayed()) {
                    detailsPage.tapBack();
                    detailsPage.waitUntilClosed();
                }
                Assert.assertTrue(new ChannelsPage(driver).isChannelsScreenDisplayed(),
                        "Failed to return to Channels after Sign Up navigation");
            } catch (RuntimeException | AssertionError cleanupFailure) {
                if (failure != null) {
                    failure.addSuppressed(cleanupFailure);
                } else {
                    throw cleanupFailure;
                }
            }
        }
    }

    @Test(priority = 3,
            description = "GUEST-019: Successful login from Quality Info"
    )
    public void verifySuccessfulLoginFromQualityInfo() {
        loginFromQualityInfo();
    }

    @Test(
            priority = 4,
            groups = "preserve-authenticated-session",
            // Relies on the session GUEST-019 creates; skip instead of running as a Guest.
            dependsOnMethods = "verifySuccessfulLoginFromQualityInfo",
            description = "GUEST-020: Quality Info is absent after login"
    )
    public void verifyQualityInfoAbsentAfterLogin() {

        log.info("GUEST-020: Verifying Quality Info is absent");

        // Wait for real playback, as GUEST-019 does, so the overlay has had
        // time to appear before its absence is checked.
        ChannelDetailsPage detailsPage = openPlayableChannel(5);

        Throwable failure = null;
        try {
            ChannelPlayerComponent player = detailsPage.player();

            Assert.assertTrue(
                    player.isQualityInfoAbsent(),
                    "Quality Info + Login should not be displayed after login"
            );

            log.info("GUEST-020 passed: Quality Info is absent");
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            try {
                detailsPage.tapBack();
                detailsPage.waitUntilClosed();
            } catch (RuntimeException | AssertionError cleanupFailure) {
                if (failure != null) {
                    failure.addSuppressed(cleanupFailure);
                } else {
                    throw cleanupFailure;
                }
            }
        }
    }

    private void loginFromQualityInfo() {

        log.info("Authenticating from Quality Info");

        AndroidDriver driver = DriverManager.getDriver();

        ChannelDetailsPage detailsPage = openPlayableChannel(5);
        ChannelPlayerComponent player = detailsPage.player();

        Assert.assertTrue(
                player.isQualityInfoLoginButtonDisplayed(),
                "Quality Info Login button is not displayed"
        );

        LoginPage loginPage =
                player.openLoginFromQualityInfo();

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login screen was not displayed"
        );

        loginPage.switchToPhoneLogin();

        // The username credential contains the phone number used for this login.
        loginPage.login(
                TestConfig.testUsername(),
                TestConfig.testPassword()
        );

        ChannelsPage channelsPage =
                new ChannelsPage(driver);

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "Channels screen was not displayed after login"
        );

        ProfilePage profilePage = new ProfilePage(driver);

        profilePage.openProfile();

        Assert.assertTrue(
                profilePage.isProfileDisplayed(),
                "Authenticated Profile was not displayed"
        );

        Assert.assertFalse(
                profilePage.getUserId().isBlank(),
                "User ID should be present after login"
        );

        Assert.assertTrue(
                profilePage.isLogoutButtonDisplayed(),
                "Logout button should be available after login"
        );

        log.info("User successfully authenticated");
    }
}
