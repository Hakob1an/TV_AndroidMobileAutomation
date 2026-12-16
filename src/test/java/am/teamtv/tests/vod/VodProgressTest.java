package am.teamtv.tests.vod;

import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.VodDetailsPage;
import am.teamtv.pages.components.ChannelPlayerComponent;

import io.appium.java_client.AppiumBy;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Watch progress, for Movies, Cartoons and TV Series episodes (free-VOD account).
 *
 * Rules (confirmed): progress is saved only after more than 5% was watched; Back from the player returns to
 * details; reopening continues from the saved place without asking; watching more than 95% clears the progress;
 * the progress is kept after logout/login and app restart; seeking to the start plays from the start.
 *
 * Each test sets up the progress state it needs on the same item (none: play to the end; some: watch 20%).
 */
public class VodProgressTest extends BaseVodTest {

    private static final String APP = "tv.mediastage.beetv";

    @DataProvider(name = "allSections")
    public Object[][] allSections() {
        return sectionRows(MOVIES, CARTOONS, TV_SERIES);
    }

    @Test(priority = 1, dataProvider = "allSections", description = "VOD-014a: Watching a little (<5%) and going back saves no progress")
    public void verifyShortWatchSavesNothing(String section) {
        Playable p = target(section);
        clearProgress(p);

        VodDetailsPage details = openDetails(p);
        ChannelPlayerComponent player = play(p, details);
        sleep(10_000);
        long watched = player.getElapsedSeconds();
        long duration = player.getDurationSeconds();
        log.info("VOD-014a [{}]: watched {} s of {} s ({}%)", section, watched, duration, watched * 100 / Math.max(1, duration));
        Assert.assertTrue(watched < duration * 0.05, "Watched too much for this check: " + watched + " of " + duration + " s");
        backToDetails(details);

        sleep(5_000);
        double portion = portion(p);
        log.info("VOD-014a [{}]: API progress {}", section, portion);
        Assert.assertTrue(portion < 0, "Progress saved after watching under 5%: " + portion);
        if (p.isEpisode()) {
            Assert.assertFalse(episodeRowHasProgress(p, details, false),
                    "Episode row shows a progress bar after watching under 5%");
        } else {
            Assert.assertFalse(posterHasProgress(p), "Poster shows progress after watching under 5%");
        }
        log.info("VOD-014a [{}] passed on {}", section, p.label());
    }

    @Test(priority = 2, dataProvider = "allSections", description = "VOD-014b: Without progress it starts from the beginning")
    public void verifyStartsFromBeginning(String section) {
        Playable p = target(section);
        clearProgress(p);

        ChannelPlayerComponent player = play(p, openDetails(p));
        long at = player.getElapsedSeconds();
        log.info("VOD-014b [{}]: started at {} s", section, at);
        Assert.assertTrue(at <= 20, "Without progress it did not start from the beginning: " + at + " s");
        log.info("VOD-014b [{}] passed on {}", section, p.label());
    }

    @Test(priority = 3, dataProvider = "allSections",
            description = "VOD-014c: Watching more than 5% and going back saves the progress (API; poster, or the episode row for a series)")
    public void verifyProgressSaved(String section) {
        Playable p = target(section);
        clearProgress(p);

        VodDetailsPage details = openDetails(p);
        ChannelPlayerComponent player = play(p, details);
        long duration = player.getDurationSeconds();
        player.seekToFraction(0.20);
        player.waitForPlaybackToAdvance(seconds(20));
        long watched = player.getElapsedSeconds();
        Assert.assertTrue(watched > duration * 0.05, "Could not get past 5% (" + watched + " of " + duration + " s)");

        backToDetails(details);
        Assert.assertTrue(details.isDisplayed(), "Back did not return to the details screen");
        Assert.assertFalse(details.isDialogDisplayed(), "A dialog was shown on Back (TV-only behaviour)");

        double portion = waitForPortion(p, true);
        double expected = (double) watched / duration;
        log.info("VOD-014c [{}]: watched {} s of {} s, API progress {}", section, watched, duration, portion);
        Assert.assertTrue(portion > 0.05, "No progress saved after watching " + watched + " of " + duration + " s");
        Assert.assertTrue(Math.abs(portion - expected) < 0.05, "API progress " + portion + " differs from the player position " + expected);
        if (p.isEpisode()) {
            Assert.assertTrue(episodeRowHasProgress(p, details, true),
                    "Episode row shows no progress bar (target/ui-dumps/episode-row-progress.xml)");
        } else {
            Assert.assertTrue(posterHasProgress(p), "Poster shows no progress bar");
        }
        log.info("VOD-014c [{}] passed on {}", section, p.label());
    }

    @Test(priority = 4, dataProvider = "allSections", description = "VOD-015a: With progress, opening again continues from the saved place")
    public void verifyResumes(String section) {
        Playable p = target(section);
        double saved = ensureProgress(p);
        assertResumesAt(p, saved, "VOD-015a [" + section + "]");
    }

    @Test(priority = 5, dataProvider = "allSections", description = "VOD-015b: Progress is kept after the app is killed and started again")
    public void verifyResumesAfterAppRestart(String section) {
        Playable p = target(section);
        double saved = ensureProgress(p);

        driver.terminateApp(APP);
        sleep(2_000);
        driver.activateApp(APP);
        chooseEnglishIfAsked();
        waitForAppReady();
        backToVodRoot();

        assertResumesAt(p, saved, "VOD-015b [" + section + "]");
    }

    @Test(priority = 6, dataProvider = "allSections", description = "VOD-015c: Progress is kept after logout and login")
    public void verifyResumesAfterRelogin(String section) {
        Playable p = target(section);
        double saved = ensureProgress(p);

        new ProfilePage(driver).logout();
        loginFromWelcome(accountUsername(), accountPassword());
        backToVodRoot();

        assertResumesAt(p, saved, "VOD-015c [" + section + "]");
    }

    @Test(priority = 7, dataProvider = "allSections",
            description = "VOD-015d: With progress, seeking to the start plays from the start")
    public void verifySeekToStartWithProgress(String section) {
        Playable p = target(section);
        double portion = ensureProgress(p);

        ChannelPlayerComponent player = play(p, openDetails(p));
        long resumedAt = player.getElapsedSeconds();
        long saved = Math.round(portion * player.getDurationSeconds());
        Assert.assertTrue(resumedAt >= saved - 10, "Did not resume first (" + resumedAt + " s, saved " + saved + " s)");

        long seekedAt = System.currentTimeMillis();
        player.seekToStart();
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(20)), "Playback did not continue after seeking to the start");
        long at = player.getElapsedSeconds();
        // it keeps playing while the check runs: allow the seconds since the seek, plus where the drag lands. One pixel
        // of the seek bar is several seconds of a long film (~7 s for 1 h 45 min), so allow 1% of the duration, at least 15 s
        long played = (System.currentTimeMillis() - seekedAt) / 1000;
        long landing = Math.max(15, Math.round(player.getDurationSeconds() * 0.01));
        log.info("VOD-015d [{}]: resumed at {} s, after seeking to the start {} s ({} s since the seek, {} s allowed for the drag)",
                section, resumedAt, at, played, landing);
        Assert.assertTrue(at <= played + landing && at < resumedAt / 2, "Seeking to the start did not play from the start: " + at
                + " s, " + played + " s after the seek (resumed at " + resumedAt + " s, " + landing + " s allowed for the drag)");
        log.info("VOD-015d [{}] passed on {}", section, p.label());
    }

    // ------------------------------------------------------------------

    /** The same included item for every test of a section (longer than 5 min, so 10 s stays under 5%). */
    private Playable target(String section) {
        return pickPlayable(section, true, i -> i.durationMs() > 5 * 60_000);
    }

    private double portion(Playable p) {
        return vodApi().progressPortion(apiSession().subscriberId(), p.item().id());
    }

    /** Polls the API up to 15 s until progress is saved (over 5%) or gone. */
    private double waitForPortion(Playable p, boolean saved) {
        double portion = portion(p);
        long end = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < end && (saved ? portion <= 0.05 : portion >= 0)) {
            sleep(1_500);
            portion = portion(p);
        }
        return portion;
    }

    /** Starts it from its details and waits until it plays. */
    private ChannelPlayerComponent play(Playable p, VodDetailsPage details) {
        Assert.assertEquals(startAndSee(p, details), PlayResult.PLAYER, "Included " + p.label() + " did not open the player");
        Assert.assertFalse(details.isDialogDisplayed(), "A question was asked when opening (should play directly)");
        ChannelPlayerComponent player = details.fullPlayer();
        Assert.assertTrue(player.waitForPlaybackToAdvance(seconds(25)), p.label() + " does not play");
        return player;
    }

    /** System Back from the player and wait until the details screen is back. */
    /**
     * Whether the episode's row shows a progress bar on the series page that Back from the player returns to (the
     * app updates the row as soon as the player is left); waits up to 8 s for it to be what is expected.
     */
    private boolean episodeRowHasProgress(Playable p, VodDetailsPage details, boolean expected) {
        boolean has = pollEpisodeProgress(details, p.episode().number(), expected);
        saveUiDump("episode-row-progress");
        log.info("{}: episode row shows a progress bar after leaving the player: {}", p.label(), has);
        return has;
    }

    private boolean pollEpisodeProgress(VodDetailsPage details, int n, boolean expected) {
        boolean has = details.episodeHasProgress(n);
        for (long end = System.currentTimeMillis() + 8_000; has != expected && System.currentTimeMillis() < end; ) {
            sleep(500);
            has = details.episodeHasProgress(n);
        }
        return has;
    }

    private void backToDetails(VodDetailsPage details) {
        driver.navigate().back();
        long end = System.currentTimeMillis() + 8_000;
        while (System.currentTimeMillis() < end && details.isFullPlayerDisplayed()) {
            sleep(300);
        }
        Assert.assertFalse(details.isFullPlayerDisplayed(), "Back did not leave the player");
    }

    /** No progress: if there is some, play it to the end (finishing clears it). */
    private void clearProgress(Playable p) {
        if (portion(p) < 0) {
            return;
        }
        log.info("Clearing progress of {} by playing to the end", p.label());
        VodDetailsPage details = openDetails(p);
        ChannelPlayerComponent player = play(p, details);
        long duration = player.getDurationSeconds();
        player.seekToFraction(0.995);
        // The real end: a time that stops changing near the end is buffering after the seek, not the end.
        long end = System.currentTimeMillis() + (long) (duration * 0.01 * 1000) + 90_000;
        long now = player.getElapsedSeconds();
        while (now < duration - 2 && System.currentTimeMillis() < end) {
            sleep(2_000);
            now = player.getElapsedSeconds();
        }
        log.info("Clearing progress of {}: at {} s of {} s", p.label(), now, duration);
        backToDetails(details);
        double portion = waitForPortion(p, false);
        Assert.assertTrue(portion < 0, "Could not clear the progress of " + p.label() + " (still " + portion + ")");
        backToVodRoot();
    }

    /**
     * Some progress (about 20%): watches it if the API has none. Returns the saved portion (0..1); the second it
     * means is worked out with the player's duration, as the catalog duration can be wrong (BUG-VOD-04).
     */
    private double ensureProgress(Playable p) {
        double portion = portion(p);
        if (portion <= 0.05) {
            VodDetailsPage details = openDetails(p);
            ChannelPlayerComponent player = play(p, details);
            player.seekToFraction(0.20);
            player.waitForPlaybackToAdvance(seconds(20));
            backToDetails(details);
            portion = waitForPortion(p, true);
            Assert.assertTrue(portion > 0.05, "Could not save progress for " + p.label() + ": " + portion);
            backToVodRoot();
        }
        log.info("{} has progress {}", p.label(), portion);
        return portion;
    }

    /** Opens it again: it must continue near the saved second, without a question. */
    private void assertResumesAt(Playable p, double portion, String tag) {
        ChannelPlayerComponent player = play(p, openDetails(p));
        long at = player.getElapsedSeconds();
        long saved = Math.round(portion * player.getDurationSeconds());
        log.info("{}: resumed at {} s, saved ~{} s", tag, at, saved);
        Assert.assertTrue(at >= saved - 15 && at <= saved + 45,
                "Did not continue from the saved place: at " + at + " s, saved ~" + saved + " s");
        log.info("{} passed on {}", tag, p.label());
    }

    /** Progress bar on the poster in the section's search results. */
    private boolean posterHasProgress(Playable p) {
        backToVodRoot();
        openSearchIn(p.section());
        vod.search(p.searchTitle());
        vod.waitForSearchResults();
        // the results show first, their progress bars a moment later
        boolean has = false;
        for (long end = System.currentTimeMillis() + 8_000; !has && System.currentTimeMillis() < end; ) {
            has = vod.hasWatchingProgress(p.searchTitle());
            if (!has) {
                sleep(500);
            }
        }
        vod.closeSearch();
        return has;
    }

    /** After a cold start: wait until the bottom bar or the Welcome screen shows (up to 30 s). */
    private void waitForAppReady() {
        long end = System.currentTimeMillis() + 30_000;
        while (System.currentTimeMillis() < end) {
            if (!driver.findElements(AppiumBy.id(ID + "vodTab")).isEmpty()) {
                return;
            }
            sleep(1_000);
        }
        Assert.fail("App did not show its tabs within 30 s after restart");
    }
}
