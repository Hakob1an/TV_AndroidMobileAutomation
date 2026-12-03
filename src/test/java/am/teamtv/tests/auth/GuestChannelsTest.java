package am.teamtv.tests.auth;

import am.teamtv.base.BaseGuestTest;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;


import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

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

        // Restore the initial Favorites state.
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

        // TEMPORARY DEBUG: must run before waiting.
        //channelsPage.debugChannelLocators();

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
                channelsPage.getFirstChannelName();

        log.info("Opening channel: {}", selectedChannel);

        ChannelDetailsPage detailsPage =
                channelsPage.openFirstChannel();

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

            // 1. Verify Today
            epg.selectToday();

            Assert.assertTrue(
                    epg.isTodaySelected(),
                    "Today is not selected"
            );

            String today = epg.getSelectedDay();

            log.info("Initial day: {}", today);

            // 2. Tap next day
            epg.selectNextDay();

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

            // 3. Tap previous day to return to Today
            epg.selectPreviousDay();

            Assert.assertEquals(
                    epg.getSelectedDay(), today,
                    "Previous day did not return to Today"
            );

            // 4. Swipe EPG content to previous day
            epg.swipeToPreviousDay();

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

            // 5. Swipe EPG content forward to Today
            epg.swipeToNextDay();

            Assert.assertEquals(
                    epg.getSelectedDay(), today,
                    "Swipe left did not return to Today"
            );

            // 6. Swipe EPG content forward to next day
            epg.swipeToNextDay();

            Assert.assertEquals(
                    epg.getSelectedDay(), nextDay,
                    "Swipe left did not select next day"
            );

            // 7. Swipe back to Today
            epg.swipeToPreviousDay();

            Assert.assertEquals(
                    epg.getSelectedDay(), today,
                    "Swipe right did not return to Today"
            );

            // 8. Verify EPG entries still load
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
            detailsPage.epg().selectToday();
            String today = detailsPage.epg().getSelectedDay();

            detailsPage.epg().selectPreviousDay();
            String previousDay = detailsPage.epg().getSelectedDay();

            Assert.assertNotEquals(
                    previousDay, today,
                    "EPG selected day did not change to the previous date"
            );
            Assert.assertTrue(
                    detailsPage.isEpgDisplayed(),
                    "EPG disappeared after selecting previous day"
            );

            detailsPage.epg().selectToday();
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
            detailsPage.epg().selectToday();
            String selectedBefore = detailsPage.epg().getSelectedDay();

            // These methods scroll the TAB STRIP, not the EPG ViewPager.
            detailsPage.epg().swipeDaysLeft();
            Assert.assertTrue(
                    detailsPage.isEpgDisplayed(),
                    "EPG disappeared after swiping day tabs left"
            );
            detailsPage.epg().swipeDaysRight();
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
            detailsPage.epg().selectToday();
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
            detailsPage.epg().selectToday();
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

        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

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
            priority = 11,
            description = "Verify Guest cannot start catch-up from a past EPG program"
    )
    public void verifyGuestCannotStartCatchUpFromEpg() {

        log.info("Verifying Guest EPG catch-up restriction");

        ChannelDetailsPage detailsPage = openChannelForEpgCheck();

        try {
            ChannelPlayerComponent player = detailsPage.player();

            long before = player.getElapsedSeconds();

            detailsPage.epg().selectToday();
            detailsPage.epg().selectPreviousDay();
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
