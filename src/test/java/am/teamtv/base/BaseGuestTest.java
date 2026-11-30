package am.teamtv.base;

import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import java.lang.reflect.Method;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;

import java.time.Duration;
import java.util.List;

public abstract class BaseGuestTest extends BaseTest {

    protected GuestPage guestPage;

    @BeforeMethod(alwaysRun = true)
    public void prepareGuestMode(Method method) {

        log.info("========== Preparing test: {} ==========",
                method.getName());

        AndroidDriver driver = DriverManager.getDriver();

        driver.activateApp(TestConfig.appiumAppPackage());

        guestPage = new GuestPage(driver);

        Test test = method.getAnnotation(Test.class);
        if (test != null && java.util.Arrays.asList(test.groups())
                .contains("preserve-authenticated-session")) {
            // GUEST-020 relies on GUEST-019 in this same driver session.
            // Return before any Profile navigation or logout.
            log.info("Preserving authenticated session established by GUEST-019");
            return;
        }

        WelcomePage welcomePage = new WelcomePage(driver);
        ProfilePage profilePage = new ProfilePage(driver);

        WebDriverWait wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(20)
        );

        // Wait for Welcome or main application screen.
        wait.until(d ->
                welcomePage.isWelcomePageDisplayed()
                        ||
                        !d.findElements(
                                AppiumBy.id(
                                        "tv.mediastage.beetv:id/bottomPanelLayout"
                                )
                        ).isEmpty()
        );

        // If the app is on its main screen, determine
        // whether the user is authenticated.
        if (!welcomePage.isWelcomePageDisplayed()) {

            log.info("Main application screen detected");

            profilePage.openProfile();

            boolean authenticated;

            try {
                authenticated =
                        profilePage.isLogoutButtonDisplayed();

            } catch (NoSuchElementException |
                     TimeoutException e) {

                // Logout control was not found in Profile.
                authenticated = false;
            }

            if (authenticated) {

                log.info("Authenticated session detected");

                profilePage.tapLogout();

                // This expects logout to return to Welcome.
                // A confirmation dialog must be handled
                // separately if TeamTV displays one.
                wait.until(d ->
                        welcomePage.isWelcomePageDisplayed()
                );

                log.info("Logout completed");
            }
        }

        // Enter Guest Mode from Welcome.
        if (welcomePage.isWelcomePageDisplayed()) {

            log.info("Welcome screen detected");

            welcomePage.selectEnglishLanguage();
            welcomePage.tapSkip();

            log.info("Entered Guest Mode");
        }

        // Navigate to Channels and verify Guest Mode.
        guestPage.openChannels();

        Assert.assertTrue(
                guestPage.isGuestPageDisplayed(),
                "Failed to prepare Guest Mode"
        );

        log.info("Guest Mode setup completed");
    }

    protected ChannelDetailsPage openChannelForEpgCheck() {
        guestPage.openChannels();

        ChannelsPage channelsPage =
                new ChannelsPage(DriverManager.getDriver());
        channelsPage.openAllChannels();
        channelsPage.waitForChannelsToLoad();

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "Channels screen did not open"
        );
        Assert.assertTrue(
                channelsPage.getVisibleChannelCount() > 0,
                "No channels available for EPG testing"
        );

        ChannelDetailsPage detailsPage = channelsPage.openFirstChannel();
        Assert.assertTrue(
                detailsPage.isChannelDetailsDisplayed(),
                "Channel Details screen did not open"
        );
        Assert.assertTrue(detailsPage.isEpgDisplayed(), "EPG is missing");
        return detailsPage;
    }

    protected ChannelDetailsPage openPlayableChannel(int maxAttempts, boolean requireQualityInfo) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }
        AndroidDriver driver = DriverManager.getDriver();
        guestPage.openChannels();
        ChannelsPage channels = new ChannelsPage(driver);
        channels.openAllChannels();
        channels.waitForChannelsToLoad();

        int limit = Math.min(maxAttempts, channels.getVisibleChannelCount());
        java.util.List<String> attempts = new java.util.ArrayList<>();
        for (int index = 0; index < limit; index++) {
            // Re-query rows after each return; do not reuse stale WebElements.
            Assert.assertTrue(channels.getVisibleChannelCount() > index,
                    "Channel list changed while selecting the next candidate");
            ChannelDetailsPage details = channels.openChannel(index);
            boolean selected = false;
            Throwable failure = null;
            try {
                Assert.assertTrue(details.isChannelDetailsDisplayed(),
                        "Channel Details did not open for row " + index);
                String name = details.getChannelName();
                log.info("Trying channel {} of {}: {}", index + 1, limit, name);
                ChannelPlayerComponent player = details.player();
                boolean playing = player.waitForPlaybackToAdvance(Duration.ofSeconds(15));
                boolean suitable = playing && (!requireQualityInfo
                        || player.waitForQualityInfoLogin(Duration.ofSeconds(5)));
                if (suitable) {
                    selected = true;
                    log.info("Selected playable channel: {}", name);
                    return details;
                }
                String reason = playing ? "Quality Info Login unavailable" : "playback did not advance";
                attempts.add(name + ": " + reason);
                log.info("Trying next channel because {}: {}", name, reason);
            } catch (RuntimeException | AssertionError e) {
                failure = e;
                throw e;
            } finally {
                if (!selected) {
                    try {
                        details.tapBack();
                        details.waitUntilClosed();
                        Assert.assertTrue(channels.isChannelsScreenDisplayed(),
                                "Failed to return to Channels after a candidate");
                        Assert.assertTrue(channels.isSelectedListDisplayed(),
                                "All Channels is not active after Back");
                        channels.waitForChannelsToLoad();
                    } catch (RuntimeException | AssertionError cleanupFailure) {
                        if (failure != null) {
                            failure.addSuppressed(cleanupFailure);
                        } else {
                            throw cleanupFailure;
                        }
                    }
                }
            }
        }
        throw new AssertionError("No suitable playable channel among " + limit
                + " loaded rows. Attempts: " + String.join("; ", attempts));
    }
}
