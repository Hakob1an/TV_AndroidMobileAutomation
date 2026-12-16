package am.teamtv.tests.vod;

import am.teamtv.api.VodApi.VodItem;
import am.teamtv.pages.VodDetailsPage;
import am.teamtv.pages.components.ChannelPlayerComponent;

import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import org.openqa.selenium.ScreenOrientation;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

import java.util.Locale;

/**
 * Full VOD player on mobile, for one section (Movies, Cartoons or TV Series; see the subclasses). Signed-in user;
 * the title is picked through the API (included for this user, longer than 10 min) and opened once: all checks run
 * one after another on that same player, as a person would use it. A check that finds the player closed, in
 * landscape or not playing (an earlier check failed) reopens the title first, so one failure does not fail the rest.
 *
 * Order: what shows on opening first, the disruptive checks last (fullscreen, Home, and the end of the movie,
 * which plays to the end and clears the progress).
 *
 * Mobile behaviour (confirmed): opens in portrait, controls hidden at first, a double tap on the left/right side
 * seeks -15/+15 s, Home while playing minimizes the player (picture-in-picture), at the end the player stays
 * open (play button) and the saved progress is cleared. No next-episode / autoplay.
 */
public abstract class BaseVodPlayerTest extends BaseVodTest {

    private static final String APP = "tv.mediastage.beetv";

    /** Movies, Cartoons or TV Series. */
    protected abstract String section();

    private Playable playable;
    private VodDetailsPage details;
    private ChannelPlayerComponent player;

    @Override
    protected boolean resetsBetweenTests() {
        return false;                       // the checks share the open player
    }

    @AfterClass(alwaysRun = true)
    public void closePlayer() {
        try {
            backToVodRoot();
        } catch (RuntimeException e) {
            log.warn("Could not close the player after the class", e);
        }
    }

    @Test(priority = 1, description = "VOD-022: Watch opens the player in portrait with controls hidden; a tap shows progress bar, cast and fullscreen; duration matches the API")
    public void verifyPlayerOpens() {
        String section = section();
        open();                                                   // always a fresh start: checks the opening state
        VodItem item = playable().item();

        boolean controlsAtStart = player.areSeekControlsDisplayed();
        ScreenOrientation orientation = driver.getOrientation();
        log.info("VOD-022 [" + section + "]: orientation {}, controls shown at start {}", orientation, controlsAtStart);
        Assert.assertEquals(orientation, ScreenOrientation.PORTRAIT, "Player did not open in portrait");
        Assert.assertFalse(controlsAtStart, "Controls are shown at start (should be hidden)");

        player.showControls();
        Assert.assertTrue(player.areSeekControlsDisplayed(), "Tap on the player did not show the controls");
        // Mobile VOD controls: progress bar, cast icon, fullscreen button; settings (audio language) only
        // when the title has more than one audio track (checked in VOD-027).
        log.info("VOD-022 [" + section + "]: settings (audio) button shown {}", player.isSettingsButtonDisplayed());
        Assert.assertTrue(player.isCastButtonDisplayed(), "Cast icon missing on the player");
        Assert.assertTrue(player.isFullscreenButtonDisplayed(), "Fullscreen button missing on the player");
        log.info("VOD-022 [" + section + "]: play/pause button shown {}", player.isPlayPauseDisplayed());
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(25)), "Movie does not play");

        long uiMinutes = Math.round(player.getDurationSeconds() / 60.0);
        log.info("VOD-022 [" + section + "]: '{}' UI duration {} min, API {} min", item.displayTitle(), uiMinutes, item.durationMinutes());
        Assert.assertTrue(Math.abs(uiMinutes - item.durationMinutes()) <= 1,
                "Player duration " + uiMinutes + " min differs from API " + item.durationMinutes() + " min");
        log.info("VOD-022 [{}] passed", section);
    }

    @Test(priority = 2, description = "VOD-024: Pause stops the time; Play continues from the same second")
    public void verifyPauseAndPlay() {
        String section = section();
        ChannelPlayerComponent player = playing();
        player.tapPlayPause();
        long pausedAt = player.getElapsedSeconds();
        Assert.assertTrue(player.isPlaybackStopped(seconds(5)), "Time still moves after Pause");

        player.tapPlayPause();
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(15)), "Playback did not continue after Play");
        long resumedAt = player.getElapsedSeconds();
        log.info("VOD-024 [" + section + "]: paused at {} s, after Play {} s", pausedAt, resumedAt);
        Assert.assertTrue(resumedAt >= pausedAt && resumedAt - pausedAt <= 15,
                "Did not continue from the paused second: paused " + pausedAt + ", now " + resumedAt);
        log.info("VOD-024 [{}] passed", section);
    }

    @Test(priority = 3, description = "VOD-025: Dragging the seekbar forward and back moves the time there and keeps playing")
    public void verifySeekbar() {
        String section = section();
        ChannelPlayerComponent player = playing();
        long duration = player.getDurationSeconds();

        player.seekToFraction(0.5);
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(20)), "Playback stopped after seeking forward");
        long forward = player.getElapsedSeconds();
        log.info("VOD-025 [" + section + "]: forward to {} s of {} s", forward, duration);
        Assert.assertTrue(Math.abs(forward - duration * 0.5) <= duration * 0.05,
                "Seek to 50% landed at " + forward + " s of " + duration + " s");

        player.seekToFraction(0.1);
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(20)), "Playback stopped after seeking back");
        long back = player.getElapsedSeconds();
        log.info("VOD-025 [" + section + "]: back to {} s", back);
        Assert.assertTrue(Math.abs(back - duration * 0.1) <= duration * 0.05,
                "Seek to 10% landed at " + back + " s of " + duration + " s");
        log.info("VOD-025 [{}] passed", section);
    }

    @Test(priority = 4, description = "VOD-026: A quick double tap on the right side seeks +15 s, on the left side -15 s")
    public void verifySideTapSeeks() {
        String section = section();
        ChannelPlayerComponent player = playing();
        player.seekToFraction(0.3);                              // room to go both ways
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(20)), "Movie does not play");

        long forwardJump = sideTapJump(player, true);
        long backJump = sideTapJump(player, false);
        log.info("VOD-026 [" + section + "]: right tap {} s, left tap {} s", forwardJump, backJump);
        Assert.assertTrue(Math.abs(forwardJump - 15) <= 5, "Right double tap moved " + forwardJump + " s (expected +15)");
        Assert.assertTrue(Math.abs(backJump + 15) <= 5, "Left double tap moved " + backJump + " s (expected -15)");
        log.info("VOD-026 [{}] passed", section);
    }

    @Test(priority = 5,
            description = "VOD-027: With several audio tracks, settings opens the track list with one selected; switching really changes the audio (player log), keeps playing and stays selected")
    public void verifyAudioLanguage() {
        // The listed languages (API / details) are often more than the real tracks (usually Armenian, or
        // Russian + English), so the dialog is not compared with them.
        String section = section();
        ChannelPlayerComponent player = playing();

        // The settings icon is shown only when the title has more than one audio track.
        if (!player.isSettingsButtonDisplayed()) {
            throw skip(playable().label() + " shows no settings icon: it has a single audio track");
        }
        player.openSettings();
        java.util.List<String> shown = player.getAudioLanguages();
        String checked = player.getCheckedAudioLanguage();
        log.info("VOD-027 [{}]: {} listed languages {}, audio tracks in the dialog {}, selected '{}'",
                section, playable().label(), playable().item().languages(), shown, checked);
        Assert.assertFalse(shown.isEmpty(), "Settings did not open the audio language list");
        Assert.assertFalse(checked.isEmpty(), "No audio language is marked as selected");
        Assert.assertTrue(shown.size() >= 2,
                "Settings icon is shown but the audio list has fewer than two tracks: " + shown);

        // What really plays: the debug build logs ExoPlayer's EventLogger, whose "audioInputFormat" lines name the
        // language of the audio handed to the decoder (e.g. language=ru). The dialog's tick alone does not prove it.
        String playingBefore = lastAudioLanguage(drainDeviceLog());
        log.info("VOD-027 [{}]: audio playing before the switch (player log): {}", section, playingBefore);
        if (playingBefore != null) {
            Assert.assertTrue(sameLanguage(checked, playingBefore),
                    "Settings marks '" + checked + "' but the audio playing is '" + playingBefore + "'");
        }

        String other = shown.stream().filter(l -> !l.equals(checked)).findFirst().orElseThrow();
        player.selectAudioLanguage(other);
        sleep(1_500);
        if (!player.getCheckedAudioLanguage().isEmpty()) {       // dialog still open: close it
            driver.navigate().back();
            sleep(800);
        }
        Assert.assertTrue(details.isFullPlayerDisplayed(), "Player closed after switching the audio language");
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(20)), "Not playing after switching to '" + other + "'");

        String playingAfter = waitForAudioLanguage(seconds(15));
        log.info("VOD-027 [{}]: audio playing after switching to '{}' (player log): {}", section, other, playingAfter);
        if (playingBefore == null && playingAfter == null) {
            log.warn("VOD-027 [{}]: the app writes no player log (not a debug build?): the real audio is not checked", section);
        } else {
            Assert.assertNotNull(playingAfter, "Switched to '" + other + "' but the player did not load another audio track");
            Assert.assertTrue(sameLanguage(other, playingAfter),
                    "Switched to '" + other + "' but the audio playing is '" + playingAfter + "'");
        }

        player.openSettings();
        String nowChecked = player.getCheckedAudioLanguage();
        driver.navigate().back();
        sleep(800);
        Assert.assertEquals(nowChecked, other, "Selected audio language is not the one chosen");
        log.info("VOD-027 [{}] passed: '{}' -> '{}'", section, checked, other);
    }

    @Test(priority = 6, description = "VOD-027b: Switching the audio language while paused keeps it paused at the same second; Play continues there in the new language")
    public void verifyAudioLanguageWhilePaused() {
        String section = section();
        ChannelPlayerComponent player = playing();
        if (!player.isSettingsButtonDisplayed()) {
            throw skip(playable().label() + " shows no settings icon: it has a single audio track");
        }

        player.tapPlayPause();
        long pausedAt = player.getElapsedSeconds();
        Assert.assertTrue(player.isPlaybackStopped(seconds(3)), "Time still moves after Pause");

        drainDeviceLog();                                         // from here on: only what the switch loads
        player.openSettings();
        java.util.List<String> shown = player.getAudioLanguages();
        String checked = player.getCheckedAudioLanguage();
        Assert.assertTrue(shown.size() >= 2, "Audio list while paused has fewer than two tracks: " + shown);
        String other = shown.stream().filter(l -> !l.equals(checked)).findFirst().orElseThrow();
        player.selectAudioLanguage(other);
        sleep(1_500);
        if (!player.getCheckedAudioLanguage().isEmpty()) {       // dialog still open: close it
            driver.navigate().back();
            sleep(800);
        }
        Assert.assertTrue(details.isFullPlayerDisplayed(), "Player closed after switching the audio language while paused");

        // The user paused: switching the language must not start playback or move the position.
        boolean stillPaused = player.isPlaybackStopped(seconds(4));
        long afterSwitch = player.getElapsedSeconds();
        log.info("VOD-027b [{}]: paused at {} s, switched '{}' -> '{}', still paused {}, now at {} s",
                section, pausedAt, checked, other, stillPaused, afterSwitch);
        Assert.assertTrue(stillPaused, "Switching the audio language while paused started playback");
        Assert.assertTrue(Math.abs(afterSwitch - pausedAt) <= 3,
                "Switching the audio while paused moved the position: " + pausedAt + " s -> " + afterSwitch + " s");

        player.tapPlayPause();
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(20)), "Play after switching the audio did not continue");
        long resumedAt = player.getElapsedSeconds();
        Assert.assertTrue(resumedAt >= pausedAt && resumedAt - pausedAt <= 20,
                "Did not continue from the paused second: paused " + pausedAt + ", now " + resumedAt);

        // Everything the player logged from the switch until now, plus up to 15 s more for the new audio.
        java.util.List<String> lines = new java.util.ArrayList<>(drainDeviceLog());
        long logEnd = System.currentTimeMillis() + 15_000;
        while (lastAudioLanguage(lines) == null && System.currentTimeMillis() < logEnd) {
            sleep(1_000);
            lines.addAll(drainDeviceLog());
        }
        String playing = lastAudioLanguage(lines);
        boolean playerLogs = lines.stream().anyMatch(l -> l.contains("EventLogger:"));
        log.info("VOD-027b [{}]: after Play at {} s, audio playing (player log): {}", section, resumedAt, playing);
        if (!playerLogs) {
            log.warn("VOD-027b [{}]: the app writes no player log (not a debug build?): the real audio is not checked", section);
        } else {
            // The player logs (it is playing), so a language switch would show as new audio being decoded.
            Assert.assertNotNull(playing, "Switched to '" + other + "' while paused: the list shows it selected, but the"
                    + " player never loaded another audio track (still the old language after Play)");
            Assert.assertTrue(sameLanguage(other, playing),
                    "Switched to '" + other + "' while paused, but after Play the audio is '" + playing + "'");
        }

        player.openSettings();
        String nowChecked = player.getCheckedAudioLanguage();
        driver.navigate().back();
        sleep(800);
        Assert.assertEquals(nowChecked, other, "Selected audio language is not the one chosen while paused");
        log.info("VOD-027b [{}] passed: '{}' -> '{}' while paused", section, checked, other);
    }

    @Test(priority = 7, description = "VOD-023: Fullscreen button switches to landscape and back to portrait")
    public void verifyFullscreenToggle() {
        String section = section();
        ChannelPlayerComponent player = playing();
        player.tapFullscreenToggle();
        Assert.assertTrue(waitForOrientation(ScreenOrientation.LANDSCAPE), "Fullscreen button did not switch to landscape");
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(15)), "Playback stopped after going fullscreen");

        player.tapFullscreenToggle();
        Assert.assertTrue(waitForOrientation(ScreenOrientation.PORTRAIT), "Fullscreen button did not return to portrait");
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(15)), "Playback stopped after leaving fullscreen");
        log.info("VOD-023 [{}] passed", section);
    }

    @Test(priority = 8, description = "VOD-028: Home while playing minimizes the player to a picture-in-picture window and it keeps playing; tapping the window and its expand button brings it back")
    public void verifyMinimizeOnHome() {
        String section = section();
        ChannelPlayerComponent player = playing();
        long before = player.getElapsedSeconds();
        long start = System.currentTimeMillis();

        driver.pressKey(new KeyEvent(AndroidKey.HOME));
        sleep(3_000);
        // The small window sits on top of the home screen; Appium sees it only with other apps' windows included.
        driver.setSetting("enableMultiWindows", true);
        try {
            org.openqa.selenium.Rectangle pip = findPipWindow();
            saveUiDump("vod-028-home");
            log.info("VOD-028 [" + section + "]: app state while minimized {}, picture-in-picture window {}",
                    driver.queryAppState(APP), pip == null ? "none" : pip.getX() + "," + pip.getY() + " " + pip.getWidth() + "x" + pip.getHeight());
            Assert.assertNotNull(pip, "No picture-in-picture window on the home screen after Home");
            sleep(5_000);                                          // about 8 s minimized in all

            // Back as a user does: tap the small window (Android shows its buttons), then its expand button.
            fingerTap(pip.getX() + pip.getWidth() / 2, pip.getY() + pip.getHeight() / 2);
            sleep(1_000);
            saveUiDump("vod-028-pip-menu");
            org.openqa.selenium.Rectangle expand = findPipExpandButton();
            Assert.assertNotNull(expand, "Tapping the picture-in-picture window showed no expand button"
                    + " (target/ui-dumps/vod-028-pip-menu.xml)");
            log.info("VOD-028 [{}]: tapping the window's expand button at {},{}", section, expand.getX(), expand.getY());
            fingerTap(expand.getX() + expand.getWidth() / 2, expand.getY() + expand.getHeight() / 2);
        } finally {
            driver.setSetting("enableMultiWindows", false);
        }
        Assert.assertTrue(waitForAppInFront(seconds(10)), "Expand button did not bring the app back to full screen");

        Assert.assertTrue(player.isPlayerDisplayed(), "Player not shown after returning to the app");
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(15)), "Playback not running after returning");
        long after = player.getElapsedSeconds();
        long wall = (System.currentTimeMillis() - start) / 1000;
        log.info("VOD-028 [" + section + "]: {} s before Home, {} s after return ({} s passed)", before, after, wall);
        Assert.assertTrue(after - before >= wall - 6,
                "Did not keep playing while minimized: moved " + (after - before) + " s in " + wall + " s");
        log.info("VOD-028 [{}] passed", section);
    }

    @Test(priority = 9, description = "VOD-029: At the end the player stays open and stopped, progress is cleared; Play starts again")
    public void verifyEndOfMovie() {
        String section = section();
        ChannelPlayerComponent player = playing();
        long duration = player.getDurationSeconds();
        player.seekToFraction(0.995);

        // Waits for the real end. (A time that stops changing near the end is not the end: after the seek the
        // stream can buffer for a while, which earlier made the test press Play mid-film at 6303 of 6369 s.)
        long timeoutMs = (long) (duration * 0.01 * 1000) + 90_000;
        long end = System.currentTimeMillis() + timeoutMs;
        long now = player.getElapsedSeconds();
        while (now < duration - 2 && System.currentTimeMillis() < end) {
            sleep(2_000);
            now = player.getElapsedSeconds();
        }
        log.info("VOD-029 [" + section + "]: at {} s of {} s", now, duration);
        Assert.assertTrue(now >= duration - 2,
                "Playback did not reach the end within " + timeoutMs / 1000 + " s (stopped at " + now + " of " + duration + " s)");
        // "Near the end" is up to 2 s before it, and those last seconds still play: let them run out first
        // (an episode at 3432 of 3434 s was still moving and failed the stop check, then sat at 57:14 / 57:14).
        long last = Math.max(0, duration - now) * 1000 + 6_000;
        long until = System.currentTimeMillis() + last;
        while (now < duration && System.currentTimeMillis() < until) {
            sleep(1_000);
            now = player.getElapsedSeconds();
        }
        log.info("VOD-029 [" + section + "]: settled at {} s of {} s", now, duration);
        Assert.assertTrue(player.isPlayerDisplayed(), "Player closed at the end (should stay open)");
        Assert.assertTrue(player.isPlaybackStopped(seconds(4)), "Time still moves after the end (at " + now + " of " + duration + " s)");

        // Rule: once more than 95% is watched, the saved progress is cleared (no "watched" mark). Polled for 30 s
        // with the player still open (the app may save on an interval). Recorded, so the restart is still checked.
        long subscriberId = apiSession().subscriberId();
        double portion = 0;
        long apiEnd = System.currentTimeMillis() + 30_000;
        while (System.currentTimeMillis() < apiEnd) {
            portion = vodApi().progressPortion(subscriberId, playable().item().id());
            if (portion < 0) {
                break;
            }
            sleep(2_000);
        }
        log.info("VOD-029 [" + section + "]: API progress after the end {}", portion);
        String progressProblem = portion < 0 ? null : String.format(Locale.ROOT,
                "saved progress still %.0f%% 30 s after the end (more than 95%% watched: should be cleared)", portion * 100);

        player.tapPlayPause();
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(20)), "Play at the end did not start the movie again");
        long restarted = player.getElapsedSeconds();
        log.info("VOD-029 [" + section + "]: after Play at {} s", restarted);
        Assert.assertTrue(restarted < 60, "Play at the end did not start from the beginning: " + restarted + " s");
        Assert.assertNull(progressProblem, section + " '" + playable().label() + "': restart works, but " + progressProblem);
        log.info("VOD-029 [{}] passed", section);
    }

    // ------------------------------------------------------------------

    /**
     * The app's small picture-in-picture window on the home screen (bounds of its playerView), or null if none.
     * Read from the page source: with other apps' windows included, an element search does not find it reliably.
     */
    private org.openqa.selenium.Rectangle findPipWindow() {
        org.openqa.selenium.Dimension screen = driver.manage().window().getSize();
        long end = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < end) {
            org.openqa.selenium.Rectangle r = boundsInSource("resource-id=\"" + APP + ":id/playerView\"");
            if (r != null && r.getWidth() < screen.getWidth() * 0.9) {
                return r;
            }
            sleep(500);
        }
        return null;
    }

    /** Bounds of Android's expand ("full screen") button on the picture-in-picture window after a tap, or null. */
    private org.openqa.selenium.Rectangle findPipExpandButton() {
        long end = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < end) {
            org.openqa.selenium.Rectangle r = boundsInSource("resource-id=\"com.android.systemui:id/expand_button\"");
            if (r == null) {
                r = boundsInSource("package=\"com.android.systemui\"[^>]*content-desc=\"[^\"]*(?:xpand|ull screen|aximi)");
            }
            if (r == null) {
                r = boundsInSource("content-desc=\"[^\"]*(?:xpand|ull screen|aximi)[^\"]*\"[^>]*package=\"com.android.systemui\"");
            }
            if (r != null) {
                return r;
            }
            sleep(500);
        }
        return null;
    }

    private static final java.util.regex.Pattern BOUNDS =
            java.util.regex.Pattern.compile("bounds=\"\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]\"");

    /** Bounds of the first node in the page source whose tag matches the regex, or null. */
    private org.openqa.selenium.Rectangle boundsInSource(String nodeRegex) {
        var node = java.util.regex.Pattern.compile("<[^>]*" + nodeRegex + "[^>]*>").matcher(driver.getPageSource());
        if (!node.find()) {
            return null;
        }
        var b = BOUNDS.matcher(node.group());
        if (!b.find()) {
            return null;
        }
        int x1 = Integer.parseInt(b.group(1)), y1 = Integer.parseInt(b.group(2));
        int x2 = Integer.parseInt(b.group(3)), y2 = Integer.parseInt(b.group(4));
        return new org.openqa.selenium.Rectangle(x1, y1, y2 - y1, x2 - x1);
    }

    /** Waits until the app is in front again with the full player shown. */
    private boolean waitForAppInFront(java.time.Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            if (driver.queryAppState(APP) == io.appium.java_client.appmanagement.ApplicationState.RUNNING_IN_FOREGROUND
                    && details.isFullPlayerDisplayed()) {
                return true;
            }
            sleep(500);
        }
        return false;
    }

    /** A single finger-like tap (100 ms press) at screen coordinates. */
    private void fingerTap(int x, int y) {
        var finger = new org.openqa.selenium.interactions.PointerInput(
                org.openqa.selenium.interactions.PointerInput.Kind.TOUCH, "finger");
        var tap = new org.openqa.selenium.interactions.Sequence(finger, 1)
                .addAction(finger.createPointerMove(java.time.Duration.ZERO,
                        org.openqa.selenium.interactions.PointerInput.Origin.viewport(), x, y))
                .addAction(finger.createPointerDown(org.openqa.selenium.interactions.PointerInput.MouseButton.LEFT.asArg()))
                .addAction(new org.openqa.selenium.interactions.Pause(finger, java.time.Duration.ofMillis(100)))
                .addAction(finger.createPointerUp(org.openqa.selenium.interactions.PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(java.util.List.of(tap));
    }

    private static final java.util.regex.Pattern AUDIO_INPUT_LANGUAGE =
            java.util.regex.Pattern.compile("EventLogger: audioInputFormat .*?language=([A-Za-z-]+)");

    /** Language code of the last audio handed to the decoder in these lines, or null if none. */
    private static String lastAudioLanguage(java.util.List<String> lines) {
        String language = null;
        for (String line : lines) {
            var m = AUDIO_INPUT_LANGUAGE.matcher(line);
            if (m.find()) {
                language = m.group(1);
            }
        }
        return language;
    }

    /** Waits for the player to load new audio and returns its language code, or null if it did not within the time. */
    private String waitForAudioLanguage(java.time.Duration timeout) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            lines.addAll(drainDeviceLog());
            String language = lastAudioLanguage(lines);
            if (language != null) {
                return language;
            }
            sleep(1_000);
        }
        return null;
    }

    /** Whether a name in the audio dialog ("English", "Русский", "Հայերեն") is the language code ("en", "ru", "hy"). */
    private static boolean sameLanguage(String name, String code) {
        java.util.Locale locale = java.util.Locale.forLanguageTag(code);
        String n = name.trim();
        return n.equalsIgnoreCase(code)
                || n.equalsIgnoreCase(locale.getDisplayLanguage(java.util.Locale.ENGLISH))
                || n.equalsIgnoreCase(locale.getDisplayLanguage(locale));
    }

    /** The title for this section, picked once: included, longer than 10 min (room to seek both ways). */
    private Playable playable() {
        if (playable == null) {
            playable = pickPlayable(section(), true, i -> i.durationMs() > 10 * 60_000);
        }
        return playable;
    }

    /** Goes back to the VOD main page, opens the title's details and starts it; the player must open. */
    private void open() {
        backToVodRoot();
        details = openDetails(playable());
        Assert.assertEquals(startAndSee(playable(), details), PlayResult.PLAYER,
                "Included " + playable().label() + " did not open the player");
        player = details.fullPlayer();
    }

    /**
     * The open player, playing in portrait. If an earlier check left it closed, in landscape or not playing,
     * the title is opened again first.
     */
    private ChannelPlayerComponent playing() {
        if (player != null && details.isFullPlayerDisplayed()
                && driver.getOrientation() == ScreenOrientation.PORTRAIT
                && player.waitForPlaybackToAdvance(seconds(15))) {
            return player;
        }
        if (player != null) {
            log.warn("Reopening {}: an earlier check left the player closed, in landscape or not playing", playable().label());
        }
        open();
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(25)), playable().label() + " does not play");
        log.info("Playing {}", playable().label());
        return player;
    }

    /**
     * Seconds the side tap moved the position, with the normal playback time taken out.
     * Taps while the controls are hidden, as a user would.
     */
    private long sideTapJump(ChannelPlayerComponent player, boolean right) {
        long before = player.getElapsedSeconds();
        long start = System.currentTimeMillis();
        player.waitForControlsHidden(seconds(10));
        player.tapSide(right);
        sleep(1_500);
        long after = player.getElapsedSeconds();
        long played = Math.round((System.currentTimeMillis() - start) / 1000.0);
        return after - before - played;
    }

    private boolean waitForOrientation(ScreenOrientation wanted) {
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end) {
            if (driver.getOrientation() == wanted) {
                return true;
            }
            sleep(500);
        }
        return false;
    }
}
