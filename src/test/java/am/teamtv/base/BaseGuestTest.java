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
import java.util.concurrent.ThreadLocalRandom;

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
            log.info("Preserving authenticated session established by GUEST-019");
            return;
        }

        WelcomePage welcomePage = new WelcomePage(driver);
        ProfilePage profilePage = new ProfilePage(driver);

        WebDriverWait wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(20)
        );

        wait.until(d ->
                welcomePage.isWelcomePageVisibleNow()
                        ||
                        !d.findElements(
                                AppiumBy.id(
                                        "tv.mediastage.beetv:id/bottomPanelLayout"
                                )
                        ).isEmpty()
        );

        if (!welcomePage.isWelcomePageVisibleNow()) {
            log.info("Main application screen detected");

            profilePage.openProfile();

            boolean authenticated;

            try {
                authenticated =
                        profilePage.isLogoutButtonDisplayed();
            } catch (NoSuchElementException |
                     TimeoutException e) {
                authenticated = false;
            }

            if (authenticated) {
                log.info("Authenticated session detected");

                profilePage.tapLogout();
                profilePage.confirmLogout();

                wait.until(d ->
                        welcomePage.isWelcomePageVisibleNow()
                );

                log.info("Logout completed");
            }
        }

        if (welcomePage.isWelcomePageVisibleNow()) {
            log.info("Welcome screen detected");

            welcomePage.selectEnglishLanguage();
            welcomePage.tapSkip();

            log.info("Entered Guest Mode");
        }

        guestPage.openChannels();

        Assert.assertTrue(
                guestPage.isGuestPageDisplayed(),
                "Failed to prepare Guest Mode"
        );

        log.info("Guest Mode setup completed");
    }

    protected ChannelDetailsPage openChannelForEpgCheck() {
        ChannelsPage channelsPage = guestPage.openChannels();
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

        int count = channelsPage.getVisibleChannelCount();
        int index = ThreadLocalRandom.current().nextInt(0, count);
        ChannelDetailsPage detailsPage = channelsPage.openChannel(index);

        Assert.assertTrue(
                detailsPage.isChannelDetailsDisplayed(),
                "Channel Details screen did not open"
        );
        Assert.assertTrue(detailsPage.isEpgDisplayed(), "EPG is missing");

        return detailsPage;
    }

    protected ChannelDetailsPage openPlayableChannel(int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }

        ChannelsPage channels = guestPage.openChannels();
        channels.openAllChannels();
        channels.waitForChannelsToLoad();

        int limit = Math.min(maxAttempts, channels.getVisibleChannelCount());
        List<String> attempts = new java.util.ArrayList<>();

        // rows whose channel did not play earlier in this run are tried last
        List<Integer> order = new java.util.ArrayList<>();
        List<Integer> later = new java.util.ArrayList<>();
        for (int i = 0; i < limit; i++) {
            (UnplayableChannels.contains(channels.getChannelName(i)) ? later : order).add(i);
        }
        order.addAll(later);

        for (int index : order) {
            Assert.assertTrue(
                    channels.getVisibleChannelCount() > index,
                    "Channel list changed while selecting the next candidate"
            );

            ChannelDetailsPage details = channels.openChannel(index);
            boolean selected = false;
            Throwable failure = null;

            try {
                Assert.assertTrue(
                        details.isChannelDetailsDisplayed(),
                        "Channel Details did not open for row " + index
                );

                String name = details.getChannelName();
                log.info("Checking playback for channel {} of {}: {}", index + 1, limit, name);

                if (details.player().waitForPlaybackToAdvance(Duration.ofSeconds(15))) {
                    selected = true;
                    return details;
                }

                attempts.add(name + ": playback did not advance");
                UnplayableChannels.add(name);
            } catch (RuntimeException | AssertionError e) {
                failure = e;
                throw e;
            } finally {
                if (!selected) {
                    returnToAllChannels(channels, details, failure);
                }
            }
        }

        throw new AssertionError(
                "No playable channel among " + limit
                        + " loaded rows. Attempts: " + String.join("; ", attempts)
        );
    }

    protected ChannelDetailsPage openChannelWithSeekControls(int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }

        ChannelsPage channels = guestPage.openChannels();
        channels.openAllChannels();
        channels.waitForChannelsToLoad();

        int limit = Math.min(maxAttempts, channels.getVisibleChannelCount());
        List<String> attempts = new java.util.ArrayList<>();

        for (int index = 0; index < limit; index++) {
            Assert.assertTrue(channels.getVisibleChannelCount() > index,
                    "Channel list changed while selecting the next candidate");
            ChannelDetailsPage details = channels.openChannel(index);
            boolean selected = false;
            Throwable failure = null;
            try {
                Assert.assertTrue(details.isChannelDetailsDisplayed(),
                        "Channel Details did not open for row " + index);
                String name = details.getChannelName();
                log.info("Checking seek controls for channel {} of {}: {}", index + 1, limit, name);

                if (details.player().waitForSeekControls(Duration.ofSeconds(15))) {
                    selected = true;
                    return details;
                }
                attempts.add(name + ": seekbar unavailable");
                log.info("Seekbar unavailable on {}; trying the next channel", name);
            } catch (RuntimeException | AssertionError e) {
                failure = e;
                throw e;
            } finally {
                if (!selected) {
                    returnToAllChannels(channels, details, failure);
                }
            }
        }
        throw new AssertionError("No channel with seek controls among " + limit
                + " loaded rows. Attempts: " + String.join("; ", attempts));
    }

    protected ChannelDetailsPage openChannelWithQualityInfo(int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }

        ChannelsPage channels = guestPage.openChannels();
        channels.openAllChannels();
        channels.waitForChannelsToLoad();

        int limit = Math.min(maxAttempts, channels.getVisibleChannelCount());
        List<String> attempts = new java.util.ArrayList<>();

        for (int index = 0; index < limit; index++) {
            Assert.assertTrue(
                    channels.getVisibleChannelCount() > index,
                    "Channel list changed while selecting the next candidate"
            );

            ChannelDetailsPage details = channels.openChannel(index);
            boolean selected = false;
            Throwable failure = null;

            try {
                Assert.assertTrue(
                        details.isChannelDetailsDisplayed(),
                        "Channel Details did not open for row " + index
                );

                String name = details.getChannelName();
                log.info("Checking Quality Info Login for channel {} of {}: {}",
                        index + 1, limit, name);

                if (details.player().waitForQualityInfoLogin(Duration.ofSeconds(5))) {
                    selected = true;
                    return details;
                }

                attempts.add(name + ": Quality Info Login unavailable");
            } catch (RuntimeException | AssertionError e) {
                failure = e;
                throw e;
            } finally {
                if (!selected) {
                    returnToAllChannels(channels, details, failure);
                }
            }
        }

        throw new AssertionError(
                "No channel with Quality Info Login among " + limit
                        + " loaded rows. Attempts: " + String.join("; ", attempts)
        );
    }

    private void returnToAllChannels(
            ChannelsPage channels,
            ChannelDetailsPage details,
            Throwable originalFailure
    ) {
        try {
            details.tapBack();
            details.waitUntilClosed();

            Assert.assertTrue(
                    channels.isChannelsScreenDisplayed(),
                    "Failed to return to Channels after a candidate"
            );
            Assert.assertTrue(
                    channels.isSelectedListDisplayed(),
                    "All Channels is not active after Back"
            );

            channels.waitForChannelsToLoad();
        } catch (RuntimeException | AssertionError cleanupFailure) {
            if (originalFailure != null) {
                originalFailure.addSuppressed(cleanupFailure);
            } else {
                throw cleanupFailure;
            }
        }
    }
}
