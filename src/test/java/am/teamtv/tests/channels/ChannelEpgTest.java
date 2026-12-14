package am.teamtv.tests.channels;

import am.teamtv.api.SharedApiLogin;
import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.models.ApiSession;
import am.teamtv.pages.ChannelDetailsPage;
import am.teamtv.pages.ChannelsPage;
import am.teamtv.pages.components.ChannelEpgComponent;
import am.teamtv.pages.components.ChannelEpgComponent.EpgRow;

import org.openqa.selenium.ScreenOrientation;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * EPG on the channel details screen. Runs as a signed-in subscriber.
 * Day tabs are labelled "Today" or "dd.MM" (content-desc).
 */
public class ChannelEpgTest extends BaseAuthorizedTest {

    private static final DateTimeFormatter TAB_FORMAT = DateTimeFormatter.ofPattern("dd.MM");

    private ChannelDetailsPage details;

    @Test(priority = 1, description = "CH-25: Day tabs are epgBackDays back, Today, epgForwardDays forward; Today selected")
    public void verifyDayTabs() {
        ApiSession session = SharedApiLogin.session();
        int back = session.epgBackDays();
        int forward = session.epgForwardDays();
        Assert.assertTrue(back >= 0 && forward >= 0,
                "Login response has no epgBackDays/epgForwardDays: " + back + "/" + forward);

        LocalDate today = deviceDate();
        Set<String> expected = new TreeSet<>();
        for (int d = -back; d <= forward; d++) {
            expected.add(d == 0 ? "Today" : today.plusDays(d).format(TAB_FORMAT));
        }

        details = openFirstChannel();
        ChannelEpgComponent epg = details.epg();
        Assert.assertTrue(epg.isTodaySelected(), "Today is not selected when the channel opens");

        Set<String> shown = new TreeSet<>(epg.getAllDayTabs());
        log.info("CH-25: API back={} forward={}, expected tabs {}, shown {}", back, forward, expected, shown);

        Assert.assertEquals(shown, expected, "Day tabs differ from epgBackDays/epgForwardDays");
        Assert.assertTrue(epg.isTodaySelected(), "Scrolling the day tabs changed the selected day");
        log.info("CH-25 passed");
    }

    @Test(priority = 2, description = "CH-26: Switching days loads that day's programs")
    public void verifySwitchingDaysLoadsPrograms() {
        details = openChannelWithEpg();
        ChannelEpgComponent epg = details.epg();
        epg.waitForProgramsToLoad();
        List<EpgRow> todayRows = epg.getVisibleRows();

        LocalDate today = deviceDate();
        List<String> days = new ArrayList<>();
        for (String label : epg.getAllDayTabs()) {
            if (!label.equals("Today")) {
                days.add(label);
            }
        }
        Assert.assertFalse(days.isEmpty(), "No day tabs besides Today");
        log.info("CH-26: Today rows {}", todayRows);

        for (String day : days) {
            epg.selectDayScrolling(day);
            Assert.assertEquals(epg.getSelectedDay(), day, "Tapped day tab is not selected");
            epg.waitForProgramsToLoad();
            List<EpgRow> rows = epg.getVisibleRows();
            log.info("CH-26: {} rows {}", day, rows);
            Assert.assertFalse(rows.isEmpty(), "No programs loaded for " + day);
            // Generated "No Program" days can look alike, so only compare days with real titles.
            boolean realTitles = rows.stream().anyMatch(r -> !r.title().equals(ChannelsPage.NO_PROGRAM))
                    || todayRows.stream().anyMatch(r -> !r.title().equals(ChannelsPage.NO_PROGRAM));
            if (realTitles) {
                Assert.assertNotEquals(rows, todayRows, "Programs for " + day + " are the same as Today's");
            }
        }

        epg.selectDayScrolling("Today");
        Assert.assertTrue(epg.isTodaySelected(), "Could not switch back to Today");
        log.info("CH-26 passed on {} days (today {})", days.size(), today);
    }

    @Test(priority = 3, description = "CH-27: The program airing now is shown as LIVE")
    public void verifyAiringProgramIsLive() {
        ChannelsPage channels = openChannelsTab();
        String name = channels.findChannel((n, program) -> hasEpg(program) && isChannelAvailable(n), 5);
        if (name == null) {
            throw skip("No channel row shows a program line");
        }
        String listProgram = channels.getVisibleChannelPrograms().get(name);
        details = openReady(channels, name);
        ChannelEpgComponent epg = details.epg();

        Assert.assertTrue(epg.isTodaySelected(), "Today is not selected when the channel opens");
        Assert.assertTrue(epg.isNowWatchingLive(), "LIVE icon is not shown in the 'now watching' row");
        String headerTitle = epg.getNowWatchingTitle();

        String now = driver.getDeviceTime("HH:mm").trim();
        EpgRow airing = epg.findRowAiringAt(now, 15);
        log.info("CH-27: '{}' at {}: list says '{}', header '{}', EPG row {}", name, now, listProgram, headerTitle, airing);

        Assert.assertNotNull(airing, "No EPG row covers the current time " + now);
        Assert.assertEquals(headerTitle, airing.title(), "LIVE row title differs from the program airing now in the EPG");
        Assert.assertEquals(listProgram, airing.title(), "Channel list shows a different current program");
        log.info("CH-27 passed");
    }

    @Test(priority = 4, description = "CH-28: A channel without EPG shows 'No Program' rows")
    public void verifyNoProgramChannel() {
        ChannelsPage channels = openChannelsTab();
        String name = channels.findChannel((n, program) -> ChannelsPage.NO_PROGRAM.equals(program) && isChannelAvailable(n), 5);
        if (name == null) {
            throw skip("Every channel in the list has EPG");
        }
        details = openReady(channels, name);
        ChannelEpgComponent epg = details.epg();

        Assert.assertEquals(epg.getNowWatchingTitle(), ChannelsPage.NO_PROGRAM, "'Now watching' row title");
        assertAllNoProgram(epg, "Today");

        String tomorrow = deviceDate().plusDays(1).format(TAB_FORMAT);
        epg.selectDayScrolling(tomorrow);
        assertAllNoProgram(epg, tomorrow);
        log.info("CH-28 passed on '{}'", name);
    }

    @Test(priority = 5, description = "CH-26b: Swiping the EPG left/right changes the day")
    public void verifySwipeChangesEpgDay() {
        details = openFirstChannel();
        ChannelEpgComponent epg = details.epg();
        Assert.assertTrue(epg.isTodaySelected(), "Today is not selected when the channel opens");
        String today = epg.getSelectedDay();

        // Finger moves left -> next day (tomorrow).
        epg.swipeFromEpg("left");
        String next = epg.getSelectedDay();
        Assert.assertNotEquals(next, today, "Swiping the EPG left did not change the day");

        // Back to Today.
        epg.swipeFromEpg("right");
        Assert.assertTrue(epg.isTodaySelected(), "Swiping right did not return to Today");

        // Finger moves right -> previous day (yesterday).
        epg.swipeFromEpg("right");
        String previous = epg.getSelectedDay();
        Assert.assertNotEquals(previous, today, "Swiping the EPG right did not change the day");
        Assert.assertNotEquals(previous, next, "Swiping right from Today opened the same day as swiping left");

        epg.swipeFromEpg("left");
        Assert.assertTrue(epg.isTodaySelected(), "Swiping left did not return to Today");
        log.info("CH-26b passed: {} <- {} -> {}", previous, today, next);
    }

    // ------------------------------------------------------------------

    private static final org.openqa.selenium.By EPG_DAYS =
            io.appium.java_client.AppiumBy.id("tv.mediastage.beetv:id/epg_days_tabslayout");

    /**
     * Opens a channel and waits until its EPG is on screen. A channel that cannot play
     * (e.g. geo-blocked) may jump to fullscreen, which hides the EPG; system Back brings it back.
     */
    private ChannelDetailsPage openReady(ChannelsPage channels, String name) {
        ChannelDetailsPage page = channels.openChannelByName(name);
        details = page; // so cleanup closes it even if we fail below
        long end = System.currentTimeMillis() + 20_000;
        while (System.currentTimeMillis() < end) {
            if (!driver.findElements(EPG_DAYS).isEmpty()) {
                log.info("Opened '{}' with EPG shown", name);
                return page;
            }
            if (driver.getOrientation() == ScreenOrientation.LANDSCAPE || page.player().isFullscreen()) {
                log.info("'{}' opened in fullscreen, leaving it with system Back", name);
                page.tapSystemBackButton();
                page.player().waitForFullscreen(false);
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        saveUiDump("open-" + name.trim().replaceAll("[^A-Za-z0-9]+", "_"));
        Assert.fail("EPG did not appear after opening '" + name + "'");
        return page;
    }

    /** Saves the current UI hierarchy to target/ui-dumps/<name>.xml. */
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

    private SkipException skip(String reason) {
        log.warn("SKIPPED: {}", reason);
        return new SkipException(reason);
    }

    /**
     * A channel has EPG if its row shows any program line. "No Program" counts: when a channel
     * has no EPG the app generates hourly "No Program" rows, which behave like normal EPG.
     */
    private static boolean hasEpg(String program) {
        return program != null && !program.isBlank();
    }

    private ChannelDetailsPage openFirstChannel() {
        ChannelsPage channels = openChannelsTab();
        return openReady(channels, firstAvailableChannel(channels));
    }

    private ChannelDetailsPage openChannelWithEpg() {
        ChannelsPage channels = openChannelsTab();
        String name = channels.findChannel((n, program) -> hasEpg(program) && isChannelAvailable(n), 5);
        if (name == null) {
            throw skip("No channel row shows a program line");
        }
        log.info("Channel with EPG: {}", name);
        return openReady(channels, name);
    }

    private void assertAllNoProgram(ChannelEpgComponent epg, String day) {
        epg.waitForProgramsToLoad();
        List<EpgRow> rows = epg.getVisibleRows();
        Assert.assertFalse(rows.isEmpty(), "No rows on " + day);
        for (EpgRow row : rows) {
            Assert.assertEquals(row.title(), ChannelsPage.NO_PROGRAM, "Row " + row + " on " + day);
        }
    }

    /** The phone's date, so the expected tab labels match what the app shows. */
    private LocalDate deviceDate() {
        return LocalDate.parse(driver.getDeviceTime("YYYY-MM-DD").trim());
    }

    @AfterMethod(alwaysRun = true)
    public void closeDetails(org.testng.ITestResult result) {
        if (result.getStatus() == org.testng.ITestResult.FAILURE) {
            saveUiDump("FAILED-" + result.getMethod().getMethodName());
        }
        if (details == null) {
            return;
        }
        try {
            // Unavailable channels can end up fullscreen, where only the system Back works.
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
        } catch (RuntimeException e) {
            log.warn("Could not close channel details after test", e);
        }
        details = null;
    }
}
