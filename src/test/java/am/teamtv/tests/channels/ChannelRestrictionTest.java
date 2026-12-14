package am.teamtv.tests.channels;

import am.teamtv.api.ChannelCatalog.ApiChannel;
import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.pages.ChannelDetailsPage;
import am.teamtv.pages.ChannelsPage;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.ScreenOrientation;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.List;

/**
 * Geo restrictions. The blocked channel is chosen from the login API: a channel whose
 * allowed-country list does not contain the user's detected country.
 */
public class ChannelRestrictionTest extends BaseAuthorizedTest {

    private static final String GEO_MESSAGE = "This content is not available in your country";
    private static final By GEO_MESSAGE_TEXT = AppiumBy.xpath(
            "//*[contains(@text,'not available in your country')]");

    private ChannelsPage channels;
    private ChannelDetailsPage details;

    @Test(priority = 1, description = "CH-36: A geo-blocked channel shows 'This content is not available in your country'")
    public void verifyGeoBlockedChannelMessage() {
        List<ApiChannel> blocked = channelCatalog().blockedChannels();
        if (blocked.isEmpty()) {
            log.warn("SKIPPED: no geo-blocked channel for country {}", channelCatalog().country());
            throw new org.testng.SkipException("No channel is geo-blocked in " + channelCatalog().country());
        }
        ApiChannel channel = blocked.get(0);
        log.info("CH-36: '{}' allowed in {}, user is in {}", channel.name(), channel.countries(), channelCatalog().country());

        details = openViaSearch(channel.name());

        String shown = waitForGeoMessage(Duration.ofSeconds(20));
        Assert.assertNotNull(shown, "Geo-blocked message did not appear for '" + channel.name() + "'");
        Assert.assertEquals(shown, GEO_MESSAGE, "Geo-blocked message text");
        Assert.assertFalse(details.player().waitForPlaybackToAdvance(Duration.ofSeconds(8)),
                "Geo-blocked channel '" + channel.name() + "' is playing");
        log.info("CH-36 passed on '{}'", channel.name());
    }

    @Test(priority = 2, description = "CH-36b: An allowed channel plays without the geo-blocked message")
    public void verifyAllowedChannelHasNoGeoMessage() {
        channels = openChannelsTab();
        String name = firstAvailableChannel(channels);
        details = channels.openChannelByName(name);
        Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel details did not open");

        Assert.assertNull(waitForGeoMessage(Duration.ofSeconds(8)),
                "Geo-blocked message shown on allowed channel '" + name + "'");
        log.info("CH-36b passed on '{}'", name);
    }

    // ------------------------------------------------------------------

    /** Finds the channel with search (it may be far down the list) and opens it. */
    private ChannelDetailsPage openViaSearch(String name) {
        channels = openChannelsTab();
        channels.openSearch();
        channels.searchChannel(name.trim());
        channels.waitForSearchResults(name.trim());
        if (driver.isKeyboardShown()) {
            driver.hideKeyboard();
        }
        ChannelDetailsPage page = channels.openChannelByName(name);
        Assert.assertTrue(page.isChannelDetailsDisplayed(), "Channel details did not open for '" + name + "'");
        return page;
    }

    /** Text of the geo message if it appears within the timeout (also in fullscreen), else null. */
    private String waitForGeoMessage(Duration timeout) {
        try {
            return new WebDriverWait(driver, timeout, Duration.ofMillis(500)).until(d -> {
                var found = d.findElements(GEO_MESSAGE_TEXT);
                return found.isEmpty() ? null : found.get(0).getText().trim();
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            return null;
        }
    }

    private void saveUiDump(String name) {
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get("target", "ui-dumps");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path file = dir.resolve(name + ".xml");
            java.nio.file.Files.writeString(file, driver.getPageSource(), java.nio.charset.StandardCharsets.UTF_8);
            log.info("UI dump saved: {}", file.toAbsolutePath());
        } catch (Exception e) {
            log.warn("Could not save UI dump {}", name, e);
        }
    }

    @AfterMethod(alwaysRun = true)
    public void leaveChannel(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            saveUiDump("FAILED-" + result.getMethod().getMethodName());
        }
        try {
            if (details != null) {
                // A blocked channel can jump to fullscreen, where only the system Back works.
                for (int i = 0; i < 3 && (driver.getOrientation() == ScreenOrientation.LANDSCAPE
                        || details.player().isFullscreen()); i++) {
                    details.tapSystemBackButton();
                    details.player().waitForFullscreen(false);
                }
                if (details.isChannelDetailsDisplayed()) {
                    try {
                        details.tapBack();
                    } catch (org.openqa.selenium.TimeoutException e) {
                        details.tapSystemBackButton();
                    }
                    details.waitUntilClosed();
                }
            }
            if (channels != null) {
                if (driver.isKeyboardShown()) {
                    driver.hideKeyboard();
                }
                channels.closeSearch(); // after Back from search results the search stays open
            }
        } catch (RuntimeException e) {
            log.warn("Could not leave the channel after test", e);
        }
        details = null;
        channels = null;
    }
}
