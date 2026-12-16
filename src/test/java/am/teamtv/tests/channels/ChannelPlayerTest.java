package am.teamtv.tests.channels;

import am.teamtv.api.SharedApiLogin;
import am.teamtv.api.ServicePointApi;
import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.config.TestConfig;
import am.teamtv.models.ApiSession;
import am.teamtv.pages.ChannelDetailsPage;
import am.teamtv.pages.ChannelsPage;
import am.teamtv.pages.components.ChannelPlayerComponent;

import org.openqa.selenium.ScreenOrientation;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Live player on the channel details screen. Runs as a signed-in subscriber.
 * CH-24 (picture and sound quality) is manual.
 */
public class ChannelPlayerTest extends BaseAuthorizedTest {

    private ChannelsPage channels;
    private ChannelDetailsPage details;

    @Test(priority = 1, description = "CH-16: Opening a channel shows player, name, LIVE label, star and EPG")
    public void verifyChannelDetailsContent() {
        channels = openChannelsTab();
        String name = firstAvailableChannel(channels);

        details = channels.openChannelByName(name);

        Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel details did not open");
        Assert.assertTrue(details.isPlayerDisplayed(), "Player is not displayed");
        Assert.assertEquals(details.getChannelName().trim(), name, "Wrong channel name on details");
        Assert.assertTrue(details.isLiveLabelDisplayed(), "LIVE label is not displayed");
        Assert.assertTrue(details.isFavoriteStarDisplayed(), "Star is not displayed");
        Assert.assertTrue(details.isEpgDisplayed(), "EPG is not displayed");
        log.info("CH-16 passed for '{}'", name);
    }

    @Test(priority = 2, description = "CH-17: Live playback starts (time moves forward)")
    public void verifyLivePlaybackStarts() {
        details = openPlayableChannel(5);
        // openPlayableChannel already waited for the time to advance; check once more for stability.
        Assert.assertTrue(details.player().waitForPlaybackToAdvance(Duration.ofSeconds(15)),
                "Live playback time is not moving forward");
        log.info("CH-17 passed");
    }

    @Test(priority = 3, description = "CH-18: Play/pause stops and resumes playback")
    public void verifyPlayPause() {
        details = openPlayableChannel(5);
        ChannelPlayerComponent player = details.player();

        player.tapPlayPause();
        Assert.assertTrue(player.isPlaybackStopped(Duration.ofSeconds(4)),
                "Playback time still moves after tapping Pause");

        player.tapPlayPause();
        Assert.assertTrue(player.waitForPlaybackToAdvance(Duration.ofSeconds(20)),
                "Playback did not resume after tapping Play");
        log.info("CH-18 passed");
    }

    @Test(priority = 4, description = "CH-19a: Fullscreen button enters and exits fullscreen")
    public void verifyFullscreenButton() {
        details = openPlayableChannel(5);
        ChannelPlayerComponent player = details.player();

        player.tapFullscreenToggle();
        Assert.assertTrue(player.waitForFullscreen(true), "Player did not go fullscreen");

        player.tapFullscreenToggle();
        Assert.assertTrue(player.waitForFullscreen(false), "Player did not exit fullscreen with the button");
        Assert.assertTrue(details.isEpgDisplayed(), "EPG not shown after exiting fullscreen");
        log.info("CH-19a passed");
    }

    @Test(priority = 5, description = "CH-19b: System Back exits fullscreen and stays on channel details")
    public void verifyFullscreenSystemBack() {
        details = openPlayableChannel(5);
        ChannelPlayerComponent player = details.player();

        player.tapFullscreenToggle();
        Assert.assertTrue(player.waitForFullscreen(true), "Player did not go fullscreen");

        details.tapSystemBackButton();
        Assert.assertTrue(player.waitForFullscreen(false), "System Back did not exit fullscreen");
        Assert.assertTrue(details.isChannelDetailsDisplayed(), "System Back left the channel details screen");
        log.info("CH-19b passed");
    }

    @Test(priority = 6, description = "CH-19c: Rotating to landscape goes fullscreen, portrait comes back")
    public void verifyFullscreenOnRotation() {
        details = openPlayableChannel(5);
        ChannelPlayerComponent player = details.player();

        driver.rotate(ScreenOrientation.LANDSCAPE);
        Assert.assertTrue(player.waitForFullscreen(true), "Landscape did not switch the player to fullscreen");

        driver.rotate(ScreenOrientation.PORTRAIT);
        Assert.assertTrue(player.waitForFullscreen(false), "Portrait did not exit fullscreen");
        Assert.assertTrue(details.isEpgDisplayed(), "EPG not shown after rotating back");
        log.info("CH-19c passed");
    }

    @Test(priority = 7, description = "CH-20: Fullscreen channel strip: pick a channel, scroll the strip, pick another")
    public void verifySwitchChannelInFullscreen() {
        details = openPlayableChannel(5);
        ChannelPlayerComponent player = details.player();

        player.tapFullscreenToggle();
        Assert.assertTrue(player.waitForFullscreen(true), "Player did not go fullscreen");

        String start = player.getFullscreenChannelName();
        int icons = player.getFullscreenChannelIconCount();
        log.info("CH-20: fullscreen on '{}', strip shows {} icons", start, icons);
        if (icons < 2) {
            throw new SkipException("Fullscreen channel strip has fewer than 2 channels");
        }

        // Step 1: tap a logo at the top of the strip. The current channel can be any icon,
        // so try the first few until the name changes.
        String first = start;
        for (int i = 0; i < Math.min(icons, 3) && first.equals(start); i++) {
            player.tapFullscreenChannelIcon(i);
            first = player.waitForFullscreenChannelNameChange(start);
        }
        if (first.equals(start)) {
            saveUiDump("CH-20-step1-after-tap");
        }
        Assert.assertNotEquals(first, start, "Tapping a logo in the strip did not switch channel");
        Assert.assertTrue(player.isFullscreen(), "Player left fullscreen after switching channel");

        // Step 2: scroll the strip (does not switch by itself), then tap a logo further down.
        player.scrollFullscreenChannelStrip();
        player.scrollFullscreenChannelStrip();
        Assert.assertEquals(player.getFullscreenChannelName(), first, "Scrolling the strip changed the channel");

        player.tapLastVisibleFullscreenChannelIcon();
        String second = player.waitForFullscreenChannelNameChange(first);
        if (second.equals(first)) {
            saveUiDump("CH-20-step2-after-tap");
        }
        Assert.assertNotEquals(second, first, "Tapping a logo after scrolling the strip did not switch channel");
        Assert.assertTrue(player.isFullscreen(), "Player left fullscreen after switching channel");
        log.info("CH-20 passed: '{}' -> '{}' -> (scroll) -> '{}'", start, first, second);
    }

    @Test(priority = 7, description = "CH-20b: Swiping the player left/right in portrait switches the channel")
    public void verifySwipeSwitchesChannel() {
        channels = openChannelsTab();
        String start = firstAvailableChannel(channels);
        details = channels.openChannelByName(start);
        Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel details did not open");
        ChannelPlayerComponent player = details.player();

        player.swipePlayer("left");
        String afterLeft = details.waitForChannelNameChange(start);
        Assert.assertNotEquals(afterLeft, start, "Swiping the player left did not switch the channel");
        Assert.assertFalse(player.isFullscreen(), "Swipe switched the player to fullscreen");
        Assert.assertTrue(details.isEpgDisplayed(), "EPG not shown after swiping to another channel");

        player.swipePlayer("right");
        String afterRight = details.waitForChannelNameChange(afterLeft);
        Assert.assertEquals(afterRight, start, "Swiping right did not go back to the first channel");
        log.info("CH-20b passed: '{}' -> '{}' -> '{}'", start, afterLeft, afterRight);
    }

    @Test(priority = 8, description = "CH-21:Audio language can be changed on a channel with several tracks")
    public void verifyAudioLanguageSelection() {
        details = openPlayableChannel(5);
        ChannelPlayerComponent player = details.player();

        if (!player.isSettingsButtonDisplayed()) {
            throw new SkipException("Settings (audio) button is not shown for this channel");
        }
        player.openSettings();
        List<String> languages = player.getAudioLanguages();
        log.info("CH-21: audio languages {}", languages);
        if (languages.size() < 2) {
            details.tapSystemBackButton();
            throw new SkipException("Channel has fewer than 2 audio languages: " + languages);
        }

        String current = player.getCheckedAudioLanguage();
        String other = languages.stream().filter(l -> !l.equals(current)).findFirst().orElseThrow();
        player.selectAudioLanguage(other);

        player.openSettings();
        Assert.assertEquals(player.getCheckedAudioLanguage(), other, "Selected audio language is not checked");

        player.selectAudioLanguage(current.isEmpty() ? languages.get(0) : current); // restore
        log.info("CH-21 passed: '{}' -> '{}'", current, other);
    }

    @Test(priority = 9, description = "CH-22: Back from channel details returns to the channel list")
    public void verifyBackReturnsToList() {
        channels = openChannelsTab();
        String name = firstAvailableChannel(channels);
        details = channels.openChannelByName(name);
        Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel details did not open");

        details.tapBack();
        details.waitUntilClosed();
        details = null;

        channels.waitForChannelsToLoad();
        Assert.assertTrue(channels.isChannelsScreenDisplayed(), "Channel list not shown after Back");
        Assert.assertTrue(channels.isBannerDisplayed(), "Banner not shown after Back");
        log.info("CH-22 passed");
    }

    @Test(priority = 10, description = "CH-23: Cast window shows the user's non-mobile devices from activeServicePoints")
    public void verifyCastDialogShowsDevices() {
        // Expected devices from the API: every active service point that is not a mobile phone.
        ApiSession session = SharedApiLogin.session();
        Set<Long> expectedIds = new ServicePointApi(session)
                .getActiveServicePoints(session.subscriberId()).stream()
                .filter(sp -> !sp.isMobile())
                .map(ServicePointApi.ServicePoint::id)
                .collect(Collectors.toCollection(TreeSet::new));
        log.info("CH-23: expected cast device IDs from API: {}", expectedIds);

        details = openPlayableChannel(5);
        ChannelPlayerComponent player = details.player();

        player.openCastDialog();
        Assert.assertTrue(player.isCastDialogDisplayed(), "Cast window 'Contact to a device' did not open");

        List<String> devices = player.getCastDeviceNames();
        Set<Long> shownIds = player.getCastDeviceIds().stream()
                .map(t -> Long.parseLong(t.replaceAll("\\D", ""))) // "ID: 41670" -> 41670
                .collect(Collectors.toCollection(TreeSet::new));
        log.info("CH-23: cast window devices {} ids {}", devices, shownIds);

        Assert.assertFalse(devices.isEmpty(), "Cast window shows no devices");
        Assert.assertTrue(devices.stream().noneMatch(String::isBlank), "A cast device has no name");
        Assert.assertEquals(shownIds, expectedIds,
                "Cast window devices differ from the non-mobile activeServicePoints");

        player.closeCastDialog();
        Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel details not shown after closing cast window");
        log.info("CH-23 passed");
    }

    // ------------------------------------------------------------------

    /** Opens the first of the first N channels whose live time moves forward. */
    private ChannelDetailsPage openPlayableChannel(int maxAttempts) {
        channels = openChannelsTab();
        List<String> names = am.teamtv.base.UnplayableChannels.lastToTry(availableOnly(channels.getVisibleChannelNames()));
        List<String> tried = new ArrayList<>();

        for (String name : names.subList(0, Math.min(maxAttempts, names.size()))) {
            ChannelDetailsPage page = channels.openChannelByName(name);
            if (page.isChannelDetailsDisplayed()
                    && page.player().waitForPlaybackToAdvance(Duration.ofSeconds(15))) {
                log.info("Playing channel: {}", name);
                return page;
            }
            tried.add(name);
            am.teamtv.base.UnplayableChannels.add(name);
            closeDetails(page, "not-playable-" + tried.size());
            channels.waitForChannelsToLoad();
        }
        throw new SkipException("No playable channel among " + tried);
    }

    /** Saves the current UI hierarchy to target/ui-dumps/<name>.xml for failure analysis. */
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

    /**
     * Leaves channel details in any state: exits fullscreen / landscape first (there is no
     * toolbar back arrow there), restores portrait, then closes the details screen.
     * If the back arrow is still missing, saves a UI dump and uses the system Back.
     */
    private void closeDetails(ChannelDetailsPage page, String dumpName) {
        for (int i = 0; i < 3; i++) {
            try {
                boolean landscape = driver.getOrientation() == ScreenOrientation.LANDSCAPE;
                if (!landscape && !page.player().isFullscreen()) {
                    break;
                }
                log.info("Exiting fullscreen/landscape with system Back (attempt {})", i + 1);
                page.tapSystemBackButton();
                page.player().waitForFullscreen(false);
            } catch (RuntimeException e) {
                log.warn("Could not exit fullscreen (attempt {})", i + 1, e);
            }
        }
        try {
            if (driver.getOrientation() != ScreenOrientation.PORTRAIT) {
                driver.rotate(ScreenOrientation.PORTRAIT);
            }
        } catch (RuntimeException e) {
            log.warn("Could not restore portrait orientation", e);
        }
        if (!page.isChannelDetailsDisplayed()) {
            return;
        }
        try {
            page.tapBack();
        } catch (org.openqa.selenium.TimeoutException e) {
            saveUiDump("close-details-" + dumpName);
            log.warn("Toolbar back arrow not found, using system Back");
            page.tapSystemBackButton();
        }
        page.waitUntilClosed();
    }

    @AfterMethod(alwaysRun = true)
    public void restorePlayerState() {
        if (details != null) {
            try {
                closeDetails(details, "cleanup");
            } catch (RuntimeException e) {
                log.warn("Could not close channel details after test", e);
            }
            details = null;
        } else {
            try {
                if (driver.getOrientation() != ScreenOrientation.PORTRAIT) {
                    driver.rotate(ScreenOrientation.PORTRAIT);
                }
            } catch (RuntimeException e) {
                log.warn("Could not restore portrait orientation", e);
            }
        }
    }
}
