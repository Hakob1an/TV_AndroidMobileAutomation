package am.teamtv.tests.auth;

import am.teamtv.base.BaseGuestTest;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;


import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.Duration;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class GuestChannelsTest extends BaseGuestTest {

    @Test(
            priority = 1,
            description = "AUTH-009: Verify Guest navigation UI"
    )
    public void verifyGuestNavigationUI() {
        log.info("Verifying Guest navigation tabs");

        Assert.assertTrue(
                guestPage.isChannelsTabDisplayed(),
                "Channels tab is missing"
        );

        Assert.assertTrue(
                guestPage.isShopTabDisplayed(),
                "Shop tab is missing"
        );

        Assert.assertTrue(
                guestPage.isSubscriptionTabDisplayed(),
                "Subscriptions tab is missing"
        );

        Assert.assertTrue(
                guestPage.isProfileTabDisplayed(),
                "Profile tab is missing"
        );

        Assert.assertFalse(
                guestPage.isVodTabDisplayed(),
                "Unexpected VOD tab in Guest navigation"
        );

        log.info("Guest navigation UI verified");
    }

    @Test(
            priority = 2,
            description = "AUTH-009: Verify channel list in Guest Mode"
    )
    public void verifyGuestChannelList() {
        guestPage.openChannels();
        ChannelsPage channelsPage = new ChannelsPage(DriverManager.getDriver());
        log.info("Checking channels in Guest Mode");

        Assert.assertTrue(
                channelsPage.isSelectedListDisplayed(),
                "Channel list is not displayed"
        );

        Assert.assertTrue(
                channelsPage.hasChannels(),
                "No channels were loaded in Guest Mode"
        );

        log.info("Guest channels loaded successfully");
    }

    @Test(
            priority = 3,
            description = "AUTH-014: Verify Guest can add a channel to Favorites"
    )
    public void verifyGuestCanAddChannelToFavorites() {
        log.info("Verifying Guest Favorites functionality");

        ChannelsPage channelsPage = guestPage.openChannels();

        channelsPage.openAllChannels();

        channelsPage.waitForChannelsToLoad();

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "Channels screen did not open"
        );

        Assert.assertTrue(
                channelsPage.getVisibleChannelCount() > 0,
                "No channels available"
        );

        int count = channelsPage.getVisibleChannelCount();
        int index = ThreadLocalRandom.current().nextInt(0, count);
        String channelName = channelsPage.getChannelName(index);

        log.info("Selected channel: {}", channelName);

        boolean wasAlreadyFavorite =
                channelsPage.isChannelInMyList(channelName);

        channelsPage.openAllChannels();
        channelsPage.waitForChannelsToLoad();

        if (wasAlreadyFavorite) {

            log.info(
                    "Removing existing favorite: {}",
                    channelName
            );

            channelsPage.toggleChannelFavorite(index);
        }

        log.info("Adding channel to Favorites: {}", channelName);

        channelsPage.toggleChannelFavorite(index);

        channelsPage.openMyList();

        Assert.assertTrue(
                channelsPage.isSelectedListDisplayed(),
                "My List did not open"
        );

        Assert.assertTrue(
                channelsPage.containsChannel(channelName),
                "Channel not found in Favorites: " + channelName
        );

        log.info(
                "Channel successfully added to Favorites: {}",
                channelName
        );

        channelsPage.openAllChannels();
        channelsPage.waitForChannelsToLoad();

        if (!wasAlreadyFavorite) {

            channelsPage.toggleChannelFavorite(index);

            log.info(
                    "Removed test channel from Favorites: {}",
                    channelName
            );
        }

        log.info("Favorites test completed");
    }

    @Test(
            priority = 4,
            description = "AUTH-015: Verify Guest can open channel details"
    )
    public void verifyGuestCanOpenChannel() {
        log.info("Verifying channel opening in Guest Mode");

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
                "No channels available"
        );

        String selectedChannel =
                channelsPage.getChannelName(0);

        log.info("Opening channel: {}", selectedChannel);

        ChannelDetailsPage detailsPage =
                channelsPage.openChannel(0);

        Assert.assertTrue(
                detailsPage.isChannelDetailsDisplayed(),
                "Channel details did not open"
        );

        Assert.assertEquals(
                detailsPage.getChannelName(),
                selectedChannel,
                "Incorrect channel opened"
        );

        Assert.assertTrue(
                detailsPage.isPlayerDisplayed(),
                "Channel player view is missing"
        );

        Assert.assertTrue(
                detailsPage.isEpgDisplayed(),
                "Channel EPG is not displayed"
        );

        log.info(
                "Channel details, player view and EPG verified: {}",
                selectedChannel
        );

        detailsPage.tapBack();
        detailsPage.waitUntilClosed();

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "Failed to return to Channels screen"
        );

        Assert.assertTrue(channelsPage.isSelectedListDisplayed(), "Channels list is not active after Back");
    }

    @Test(
            priority = 5,
            description = "AUTH-016: Verify complete Guest EPG day navigation"
    )
    public void verifyGuestEpgDayNavigation() {
        log.info("Verifying complete EPG day navigation");

        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

        try {
            ChannelEpgComponent epg = detailsPage.epg();

            epg.selectDay("Today");

            Assert.assertTrue(
                    epg.isTodaySelected(),
                    "Today is not selected"
            );

            String today = epg.getSelectedDay();

            log.info("Initial day: {}", today);


            LocalDate deviceToday = LocalDate.parse(
                    DriverManager.getDriver().getDeviceTime("YYYY-MM-DD"));
            String tomorrow = deviceToday.plusDays(1)
                    .format(DateTimeFormatter.ofPattern("dd.MM"));
            epg.selectDay(tomorrow);

            String nextDay = epg.getSelectedDay();

            Assert.assertNotEquals(
                    nextDay, today,
                    "Day did not change after tapping Next"
            );

            Assert.assertTrue(
                    detailsPage.isEpgDisplayed(),
                    "EPG disappeared after tapping Next"
            );

            log.info("Tapped next day: {}", nextDay);

            epg.selectDay("Today");

            Assert.assertEquals(
                    epg.getSelectedDay(), today,
                    "Previous day did not return to Today"
            );

            epg.swipeFromEpg("right");

            String previousDay = epg.getSelectedDay();

            Assert.assertNotEquals(
                    previousDay, today,
                    "Swipe right did not select previous day"
            );

            Assert.assertTrue(
                    detailsPage.isEpgDisplayed(),
                    "EPG disappeared after swiping right"
            );

            log.info("Swiped to previous day: {}", previousDay);

            epg.swipeFromEpg("left");

            Assert.assertEquals(
                    epg.getSelectedDay(), today,
                    "Swipe left did not return to Today"
            );

            epg.swipeFromEpg("left");

            Assert.assertEquals(
                    epg.getSelectedDay(), nextDay,
                    "Swipe left did not select next day"
            );

            epg.swipeFromEpg("right");

            Assert.assertEquals(
                    epg.getSelectedDay(), today,
                    "Swipe right did not return to Today"
            );

            epg.waitForProgramsToLoad();

            Assert.assertTrue(
                    epg.getVisibleProgramCount() > 0,
                    "EPG programs are missing after navigation"
            );

            Assert.assertTrue(
                    epg.isTodaySelected(),
                    "Today is not selected after navigation"
            );

            log.info("All EPG day navigation checks passed");

        } finally {
            detailsPage.tapBack();
        }
    }

    @Test(
            priority = 6,
            description = "AUTH-017: Verify Guest can navigate to previous EPG day"
    )
    public void verifyGuestEpgPreviousDayNavigation() {
        log.info("Verifying EPG previous-day navigation");
        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

        try {
            detailsPage.epg().selectDay("Today");
            String today = detailsPage.epg().getSelectedDay();

            LocalDate deviceToday = LocalDate.parse(
                    DriverManager.getDriver().getDeviceTime("YYYY-MM-DD"));
            String yesterday = deviceToday.minusDays(1)
                    .format(DateTimeFormatter.ofPattern("dd.MM"));
            detailsPage.epg().selectDay(yesterday);
            String previousDay = detailsPage.epg().getSelectedDay();

            Assert.assertNotEquals(
                    previousDay, today,
                    "EPG selected day did not change to the previous date"
            );
            Assert.assertTrue(
                    detailsPage.isEpgDisplayed(),
                    "EPG disappeared after selecting previous day"
            );

            detailsPage.epg().selectDay("Today");
            Assert.assertEquals(
                    detailsPage.epg().getSelectedDay(), today,
                    "Failed to return to Today from previous day"
            );
            log.info("EPG previous day verified: {} -> {}", today, previousDay);
        } finally {
            detailsPage.tapBack();
        }
    }

    @Test(
            priority = 7,
            description = "AUTH-018: Verify Guest can horizontally scroll EPG date tabs"
    )
    public void verifyGuestEpgDateTabScrolling() {
        log.info("Verifying horizontal scrolling of EPG date tabs");
        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

        try {
            detailsPage.epg().selectDay("Today");
            String selectedBefore = detailsPage.epg().getSelectedDay();

            detailsPage.epg().swipeFromDays("left");
            Assert.assertTrue(
                    detailsPage.isEpgDisplayed(),
                    "EPG disappeared after swiping day tabs left"
            );
            detailsPage.epg().swipeFromDays("right");
            Assert.assertTrue(
                    detailsPage.isEpgDisplayed(),
                    "EPG disappeared after swiping day tabs right"
            );

            Assert.assertEquals(
                    detailsPage.epg().getSelectedDay(), selectedBefore,
                    "Scrolling date tabs unexpectedly changed the selected day"
            );
            log.info("Horizontal EPG tab gestures completed");
        } finally {
            detailsPage.tapBack();
        }
    }

    @Test(
            priority = 8,
            description = "AUTH-019: Verify EPG program titles and times for Guest"
    )
    public void verifyGuestEpgProgramInformation() {
        log.info("Verifying visible EPG program metadata");
        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

        try {
            detailsPage.epg().selectDay("Today");
            detailsPage.epg().waitForProgramsToLoad();

            var programs = detailsPage.epg().getVisibleProgramInfo();
            Assert.assertFalse(programs.isEmpty(), "No visible EPG programs");

            for (int i = 0; i < programs.size(); i++) {
                var program = programs.get(i);
                String title = program.title();
                String time = program.time();

                Assert.assertNotNull(title, "Null title for EPG row " + i);
                Assert.assertFalse(
                        title.isBlank(), "Blank title for EPG row " + i
                );

                Assert.assertNotNull(time, "Null time for EPG row " + i);
                Assert.assertTrue(
                        time.matches("\\d{1,2}:\\d{2}"),
                        "Unexpected EPG time format at row " + i + ": " + time
                );

                log.info("EPG row {}: {} - {}", i, time, title);
            }
        } finally {
            detailsPage.tapBack();
        }
    }

    @Test(
            priority = 9,
            description = "AUTH-020: Verify Guest can scroll EPG programs vertically"
    )
    public void verifyGuestEpgVerticalScrolling() {
        log.info("Verifying vertical EPG program navigation");
        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

        try {
            detailsPage.epg().selectDay("Today");
            detailsPage.epg().waitForProgramsToLoad();
            List<String> before = detailsPage.epg().getVisibleProgramTimes();
            Assert.assertFalse(before.isEmpty(), "No EPG programs before scrolling");

            detailsPage.epg().scrollProgramsDown();
            List<String> after = detailsPage.epg().getVisibleProgramTimes();
            Assert.assertFalse(after.isEmpty(), "No EPG programs after scrolling");
            log.info("Visible EPG times before scroll: {}", before);
            log.info("Visible EPG times after scroll: {}", after);

            if (before.equals(after)) {
                throw new SkipException(
                        "Visible schedule did not move; the selected channel/day " +
                                "may not contain enough programs to scroll"
                );
            }

            detailsPage.epg().scrollProgramsUp();
            Assert.assertTrue(
                    detailsPage.epg().getVisibleProgramCount() > 0,
                    "EPG programs missing after scrolling back"
            );
        } finally {
            detailsPage.tapBack();
        }
    }

    @Test(
            priority = 10,
            description = "Verify Guest cannot seek backward into catch-up playback"
    )
    public void verifyGuestCannotSeekLivePlayback() {

        log.info("Verifying Guest live playback seek restriction");

        ChannelDetailsPage detailsPage = openChannelWithSeekControls(5);

        try {
            ChannelPlayerComponent player = detailsPage.player();

            player.ensureControlsVisible();

            Assert.assertTrue(
                    player.areSeekControlsDisplayed(),
                    "Player seek controls are missing"
            );

            long before = player.getElapsedSeconds();

            log.info("Playback position before seek: {}", before);

            player.attemptSeekBackward();

            long after = player.getElapsedSeconds();

            log.info("Playback position after seek: {}", after);

            Assert.assertTrue(
                    after >= before - 10,
                    "Guest playback moved backward after seek attempt. "
                            + "Before: " + before + ", after: " + after
            );

            Assert.assertTrue(
                    detailsPage.isPlayerDisplayed(),
                    "Player disappeared after seek attempt"
            );

            log.info("Guest seek restriction verified");

        } finally {
            detailsPage.tapBack();
        }
    }

    @Test(
            priority = 12,
            description = "Verify Guest can set and remove EPG reminders for all intervals"
    )
    public void verifyGuestCanSetAndRemoveProgramReminder() {
        log.info("Verifying Guest EPG reminders: 5, 15, 30 and 60 minutes early");
        ChannelDetailsPage detailsPage = openChannelForEpgCheck();
        ChannelEpgComponent epg = detailsPage.epg();
        ChannelEpgComponent.ProgramInfo program = null;
        boolean reminderNeedsCleanup = false;
        Throwable failure = null;

        try {
            LocalDate deviceToday = LocalDate.parse(
                    DriverManager.getDriver().getDeviceTime("YYYY-MM-DD"));
            String futureDay = deviceToday.plusDays(2)
                    .format(DateTimeFormatter.ofPattern("dd.MM"));
            epg.selectDay(futureDay);
            epg.waitForProgramsToLoad();
            program = epg.getFirstVisibleReminderProgram();
            log.info("Reminder target: {} on {} at {}", program.title(), futureDay, program.time());

            List<String> expectedOptions = List.of("Remind 5 mins early", "Remind 15 mins early",
                    "Remind 30 mins early", "Remind 60 mins early");
            for (int minutes : List.of(5, 15, 30, 60)) {
                reminderNeedsCleanup = true;
                if (!epg.tapReminder(program)) {
                    log.info("Cleared an existing reminder for the selected program");
                    Assert.assertTrue(epg.tapReminder(program),
                            "Reminder options did not open after clearing the existing reminder");
                }
                Assert.assertEquals(epg.getReminderOptions(), expectedOptions,
                        "Unexpected reminder intervals for a future program");

                epg.selectReminder(minutes);
                log.info("Reminder set confirmation received: {} minutes early", minutes);

                Assert.assertFalse(epg.tapReminder(program),
                        "Expected removal confirmation, but reminder options opened instead");
                reminderNeedsCleanup = false;
                log.info("Reminder removed confirmation received: {} minutes early", minutes);
            }
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            try {
                if (reminderNeedsCleanup && program != null) {
                    epg.clearReminder(program);
                }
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

    @Test(
            priority = 13,
            description = "Verify a Guest reminder notification opens its channel"
    )
    public void verifyGuestReminderNotificationOpensChannel() {
        var driver = DriverManager.getDriver();
        ChannelsPage channels = guestPage.openChannels();
        channels.openAllChannels();
        channels.waitForChannelsToLoad();
        Assert.assertTrue(channels.getVisibleChannelCount() > 0, "No channels available");

        int channelIndex = ThreadLocalRandom.current().nextInt(channels.getVisibleChannelCount());
        String channelName = channels.getChannelName(channelIndex);
        ChannelDetailsPage details = channels.openChannel(channelIndex);
        ProgramReminderNotification notification = new ProgramReminderNotification(driver);
        ChannelEpgComponent.ProgramInfo program = null;
        boolean reminderNeedsCleanup = false;
        Throwable failure = null;

        try {
            Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel Details did not open");
            log.info("Checking only channel {} for a reminder due soon", channelName);
            ChannelEpgComponent epg = details.epg();
            epg.selectDay("Today");
            epg.waitForProgramsToLoad();

            OffsetDateTime deviceNow = OffsetDateTime.parse(driver.getDeviceTime());
            OffsetDateTime programStart = null;
            int reminderMinutes = 0;
            Duration shortestWait = Duration.ofMinutes(5).plusSeconds(1);
            for (ChannelEpgComponent.ProgramInfo candidate : epg.getVisibleProgramInfo()) {
                OffsetDateTime start = deviceNow.toLocalDate()
                        .atTime(LocalTime.parse(candidate.time(), DateTimeFormatter.ofPattern("H:mm")))
                        .atOffset(deviceNow.getOffset());
                for (int minutes : List.of(5, 15, 30, 60)) {
                    Duration untilReminder = Duration.between(deviceNow, start.minusMinutes(minutes));
                    if (untilReminder.compareTo(Duration.ofSeconds(30)) >= 0
                            && untilReminder.compareTo(Duration.ofMinutes(5)) <= 0
                            && untilReminder.compareTo(shortestWait) < 0) {
                        program = candidate;
                        programStart = start;
                        reminderMinutes = minutes;
                        shortestWait = untilReminder;
                    }
                }
            }
            if (program == null) {
                throw new SkipException("No visible program has a 5/15/30/60-minute reminder "
                        + "due in 30 seconds–5 minutes on "
                        + channelName + "; no other channels were searched");
            }

            notification.open();
            if (notification.isPresent()) {
                throw new SkipException("A TeamTV reminder notification already exists; "
                        + "cannot safely distinguish it from this test's reminder");
            }
            notification.closeIfOpen();

            reminderNeedsCleanup = true;
            if (!epg.tapReminder(program)) {
                log.info("Cleared an existing reminder for {} at {}", program.title(), program.time());
                Assert.assertTrue(epg.tapReminder(program), "Reminder options did not open");
            }
            OffsetDateTime due = programStart.minusMinutes(reminderMinutes);
            if (!OffsetDateTime.parse(driver.getDeviceTime()).isBefore(due.minusSeconds(10))) {
                throw new SkipException("Too little time remains to set the "
                        + reminderMinutes + "-minute reminder safely");
            }
            epg.selectReminder(reminderMinutes);
            log.info("Selected {}-minute reminder for {} on {}; program starts at {}, notification due at {}",
                    reminderMinutes, program.title(), channelName, programStart, due);

            details.tapBack();
            details.waitUntilClosed();
            Assert.assertTrue(channels.isChannelsScreenDisplayed(), "Channels screen did not return");
            notification.open();

            long waitSeconds = Math.max(1, Duration.between(
                    OffsetDateTime.parse(driver.getDeviceTime()), due.plusSeconds(30)).getSeconds());
            Assert.assertTrue(waitSeconds <= 330, "Device time changed; notification wait exceeds limit");
            notification.waitForDelivery(Duration.ofSeconds(waitSeconds));
            OffsetDateTime received = OffsetDateTime.parse(driver.getDeviceTime());
            Assert.assertFalse(received.isBefore(due.minusSeconds(15)),
                    "Reminder arrived too early: expected " + due + ", observed " + received);
            Assert.assertFalse(received.isAfter(due.plusSeconds(30)),
                    "Reminder arrived too late: expected " + due + ", observed " + received);

            notification.tap();
            Assert.assertTrue(details.isChannelDetailsDisplayed(),
                    "Notification did not open Channel Details");
            Assert.assertEquals(details.getChannelName(), channelName,
                    "Reminder notification opened the wrong channel");
            log.info("Reminder notification arrived and opened the expected channel: {}", channelName);
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            try {
                notification.closeIfOpen();
                details.epg().closeReminderOptionsIfOpen();
                if (details.isChannelDetailsDisplayed()) {
                    details.tapBack();
                    details.waitUntilClosed();
                }
                if (reminderNeedsCleanup && program != null) {
                    // Reopen only the original row; never search other channels during cleanup.
                    channels.openAllChannels();
                    channels.waitForChannelsToLoad();
                    Assert.assertEquals(channels.getChannelName(channelIndex), channelName,
                            "Channel list changed; cannot safely clean up the reminder");
                    ChannelDetailsPage original = channels.openChannel(channelIndex);
                    original.epg().selectDay("Today");
                    original.epg().waitForProgramsToLoad();
                    original.epg().clearReminder(program);
                    original.tapBack();
                    original.waitUntilClosed();
                }
            } catch (RuntimeException | AssertionError cleanupFailure) {
                if (failure != null) {
                    failure.addSuppressed(cleanupFailure);
                } else {
                    throw cleanupFailure;
                }
            }
        }
    }

    @Test(
            priority = 11,
            description = "Verify Guest cannot start catch-up from a past EPG program"
    )
    public void verifyGuestCannotStartCatchUpFromEpg() {
        log.info("Verifying Guest EPG catch-up restriction");

        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

        try {
            ChannelPlayerComponent player = detailsPage.player();

            long before = player.getElapsedSeconds();

            detailsPage.epg().selectDay("Today");
            LocalDate deviceToday = LocalDate.parse(
                    DriverManager.getDriver().getDeviceTime("YYYY-MM-DD"));
            String yesterday = deviceToday.minusDays(1)
                    .format(DateTimeFormatter.ofPattern("dd.MM"));
            detailsPage.epg().selectDay(yesterday);
            detailsPage.epg().waitForProgramsToLoad();

            var programs = detailsPage.epg().getVisibleProgramInfo();

            String selectedTitle = programs.get(0).title();

            log.info("Selecting historical EPG program: {}", selectedTitle);

            detailsPage.epg().selectProgram(0);

            Assert.assertTrue(
                    detailsPage.isChannelDetailsDisplayed(),
                    "Channel Details disappeared after EPG selection"
            );

            long after = player.getElapsedSeconds();

            log.info(
                    "Playback position before: {}, after: {}",
                    before, after
            );

            Assert.assertTrue(
                    after >= before - 10,
                    "Playback unexpectedly moved backward after "
                            + "selecting a historical program"
            );

            Assert.assertTrue(
                    player.isCurrentProgramIndicatorDisplayed(),
                    "Current-program indicator is missing"
            );

            log.info("Guest EPG catch-up restriction verified");

        } finally {
            detailsPage.tapBack();
        }
    }

}
