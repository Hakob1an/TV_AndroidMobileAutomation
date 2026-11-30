package am.teamtv.tests.auth;

import am.teamtv.base.BaseGuestTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;

import io.appium.java_client.android.AndroidDriver;

import org.testng.Assert;
import org.testng.annotations.Test;


public class GuestAuthenticationTest extends BaseGuestTest {

    @Test(priority = 1,
            description = "Verify Quality Info Login redirects Guest to Login"
    )
    public void verifyGuestQualityInfoLoginNavigation() {

        log.info("Verifying Guest Quality Info + Login navigation");

        AndroidDriver driver = DriverManager.getDriver();


        ChannelDetailsPage detailsPage = openPlayableChannel(5, true);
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

        // Return without authenticating.
        try {
            loginPage.returnFromLogin();
            Assert.assertTrue(detailsPage.isChannelDetailsDisplayed(),
                    "Expected Channel Details after leaving Login");
        } catch (RuntimeException | AssertionError failure) {
            // Diagnostic failures must not replace the navigation failure.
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
            description = "GUEST-019: Successful login from Quality Info"
    )
    public void verifySuccessfulLoginFromQualityInfo() {
        loginFromQualityInfo();
    }

    @Test(
            priority = 3,
            dependsOnMethods = "verifySuccessfulLoginFromQualityInfo",
            groups = "preserve-authenticated-session",
            description = "GUEST-020: Quality Info is absent after login"
    )
    public void verifyQualityInfoAbsentAfterLogin() {

        log.info("GUEST-020: Verifying Quality Info is absent");

        // Requires GUEST-019 to establish authentication in the same session.
        // TestNG skips this test if that prerequisite fails; do not log in again.

        AndroidDriver driver = DriverManager.getDriver();

        // Step 1: Navigate to Channels.
        guestPage.openChannels();

        ChannelsPage channelsPage = new ChannelsPage(driver);

        channelsPage.openAllChannels();
        channelsPage.waitForChannelsToLoad();

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "Channels screen was not displayed"
        );

        Assert.assertTrue(
                channelsPage.getVisibleChannelCount() > 0,
                "No channels are available"
        );

        // Step 2: Open the first channel.
        ChannelDetailsPage detailsPage =
                channelsPage.openFirstChannel();

        Throwable failure = null;
        try {
            Assert.assertTrue(
                    detailsPage.isChannelDetailsDisplayed(),
                    "Channel Details screen was not displayed"
            );

            Assert.assertTrue(
                    detailsPage.isPlayerDisplayed(),
                    "Channel player was not displayed"
            );

            // Step 3: Verify Quality Info + Login is absent.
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

    // GUEST-019 authenticates once; GUEST-020 reuses that session.
    private void loginFromQualityInfo() {

        log.info("Authenticating from Quality Info");

        AndroidDriver driver = DriverManager.getDriver();

        ChannelDetailsPage detailsPage = openPlayableChannel(5, true);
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

        loginPage.switchToUsernameLogin();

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
