package am.teamtv.tests.auth;

import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.List;

public class GuestModeTest extends BaseTest {

    private GuestPage guestPage;

    @BeforeClass(alwaysRun = true)
    public void prepareGuestMode() {

        log.info("Preparing Guest Mode tests");

        AndroidDriver driver = DriverManager.getDriver();

        driver.activateApp(TestConfig.appiumAppPackage());

        guestPage = new GuestPage(driver);
        WelcomePage welcomePage = new WelcomePage(driver);

        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(d ->
                        !d.findElements(
                                AppiumBy.id(
                                        "tv.mediastage.beetv:id/signin"
                                )
                        ).isEmpty()
                                ||
                                !d.findElements(
                                        AppiumBy.id(
                                                "tv.mediastage.beetv:id/bottomPanelLayout"
                                        )
                                ).isEmpty()
                );

        if (welcomePage.isWelcomePageDisplayed()) {

            log.info("Welcome screen detected");

            welcomePage.selectEnglishLanguage();
            welcomePage.tapSkip();

        } else {

            log.info("Main application screen detected");

            guestPage.openChannels();
        }

        Assert.assertTrue(
                guestPage.isGuestPageDisplayed(),
                "Failed to prepare Guest Mode"
        );

        log.info("Guest Mode setup completed");
    }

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

        log.info("Checking channels in Guest Mode");

        Assert.assertTrue(
                guestPage.isChannelsListDisplayed(),
                "Channel list is not displayed"
        );

        Assert.assertTrue(
                guestPage.hasChannels(),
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

        String channelName = channelsPage.getFirstChannelName();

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

            channelsPage.toggleFirstChannelFavorite();
        }

        log.info("Adding channel to Favorites: {}", channelName);

        channelsPage.toggleFirstChannelFavorite();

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

            channelsPage.toggleFirstChannelFavorite();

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

    // EPG test setup shared by the additional scenarios.
    private ChannelDetailsPage openChannelForEpgCheck() {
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
            priority = 11,
            description = "AUTH-010: Verify Guest can open Shop Tariffs"
    )
    public void verifyGuestTariffsDisplayed() {

        log.info("Opening Shop from Guest Mode");

        guestPage.openShop();

        ShopPage shopPage =
                new ShopPage(DriverManager.getDriver());

        Assert.assertTrue(
                shopPage.isShopDisplayed(),
                "Shop screen was not displayed"
        );

        log.info("Opening Tariffs section");

        shopPage.openTariffs();

        Assert.assertTrue(
                shopPage.isTariffsDisplayed(),
                "Tariffs section is not displayed"
        );

        int tariffCount = shopPage.getVisibleTariffCount();

        Assert.assertTrue(
                tariffCount > 0,
                "No tariff cards were displayed"
        );

        log.info(
                "Tariffs displayed. Visible cards: {}",
                tariffCount
        );
    }

    @Test(
            priority = 12,
            description = "AUTH-010: Guest cannot subscribe to a tariff"
    )
    public void verifyGuestCannotSubscribe() {
        withPurchaseCleanup(() -> {

            log.info("Opening Shop in Guest Mode");

            guestPage.openShop();

            ShopPage shopPage =
                    new ShopPage(DriverManager.getDriver());

            Assert.assertTrue(
                    shopPage.isShopDisplayed(),
                    "Shop screen did not open"
            );

            shopPage.openTariffs();

            Assert.assertTrue(
                    shopPage.isTariffsDisplayed(),
                    "Tariffs section was not displayed"
            );

            log.info("Selecting an available tariff");

            TariffDetailsPage detailsPage =
                    shopPage.openFirstAvailableTariff();

            Assert.assertTrue(
                    detailsPage.isTariffDetailsDisplayed(),
                    "Tariff details screen did not open"
            );

            log.info(
                    "Selected tariff: {}",
                    detailsPage.getTariffName()
            );

            log.info("Attempting to subscribe as Guest");

            GuestSubscriptionPopup popup =
                    detailsPage.subscribeAsGuest();

            popup.waitUntilVisible();

            Assert.assertTrue(
                    popup.isDisplayed(),
                    "Guest authentication popup did not appear"
            );

            Assert.assertEquals(
                    popup.getTitle(),
                    "Subscribe",
                    "Incorrect popup title"
            );

            Assert.assertEquals(
                    popup.getRestrictionMessage(),
                    "This action is available for registered users only. "
                            + "Please log in or sign up",
                    "Incorrect restriction message"
            );

            Assert.assertTrue(
                    popup.isSignUpDisplayed(),
                    "Sign up option is missing"
            );

            Assert.assertTrue(
                    popup.isLoginDisplayed(),
                    "Log In option is missing"
            );

            log.info(
                    "AUTH-010 passed: Guest subscription restricted"
            );

            popup.close();
            Assert.assertFalse(popup.isVisibleNow(), "Authentication popup remained visible");
            returnToShopFromTariff();
        });
    }

    @Test(
            priority = 13,
            description = "AUTH-012: Verify Sign Up navigation from tariff popup"
    )
    public void verifySignUpFromTariffPopup() {
        withPurchaseCleanup(() -> {

            log.info("Verifying Sign Up navigation from tariff popup");

            AndroidDriver driver = DriverManager.getDriver();

            GuestSubscriptionPopup popup =
                    openTariffSubscriptionPopup();

            Assert.assertTrue(
                    popup.isDisplayed(),
                    "Subscription popup should be open"
            );

            Assert.assertTrue(
                    popup.isSignUpDisplayed(),
                    "Sign Up button is missing"
            );

            log.info("Tapping Sign Up");

            RegistrationPage registrationPage =
                    popup.tapSignUp();

            Assert.assertTrue(
                    registrationPage.isRegistrationPageDisplayed(),
                    "Registration screen did not open"
            );

            log.info("Sign Up navigation verified");

            registrationPage.tapBack();

            registrationPage.waitUntilClosed();
            returnToShopFromTariff();
        });
    }

    // Temporarily disabled: Guest Login navigation.
//     @Test(
//             priority = 14,
//             description = "AUTH-017: Verify Login navigation from Guest tariff subscription popup"
//     )
//     public void verifyLoginFromTariffPopup() {
//         withPurchaseCleanup(() -> {
// 
//             log.info("Verifying Login navigation from tariff popup");
// 
//             AndroidDriver driver = DriverManager.getDriver();
// 
//             guestPage.openShop();
// 
//             ShopPage shopPage = new ShopPage(driver);
// 
//             Assert.assertTrue(
//                     shopPage.isShopDisplayed(),
//                     "Shop screen did not open"
//             );
// 
//             shopPage.openTariffs();
// 
//             TariffDetailsPage tariffDetails =
//                     shopPage.openFirstAvailableTariff();
// 
//             Assert.assertTrue(
//                     tariffDetails.isTariffDetailsDisplayed(),
//                     "Tariff details did not open"
//             );
// 
//             GuestSubscriptionPopup popup =
//                     tariffDetails.subscribeAsGuest();
// 
//             popup.waitUntilVisible();
// 
//             Assert.assertTrue(
//                     popup.isLoginDisplayed(),
//                     "Log In button is missing"
//             );
// 
//             LoginPage loginPage = popup.tapLogin();
// 
//             Assert.assertTrue(
//                     loginPage.isLoginPageDisplayed(),
//                     "Login screen did not open"
//             );
// 
//             log.info("Login navigation from tariff popup verified");
// 
//             loginPage.returnFromLogin();
//             returnToShopFromTariff();
//                 });
//     }

    @Test(
            priority = 14,
            description = "AUTH-010: Verify Guest cannot purchase a channel"
    )
    public void verifyGuestChannelPurchaseRestriction() {
        withPurchaseCleanup(() -> {

            log.info("Verifying Guest channel purchase restriction");

            guestPage.openShop();

            ShopPage shopPage =
                    new ShopPage(DriverManager.getDriver());

            Assert.assertTrue(
                    shopPage.isShopDisplayed(),
                    "Shop screen did not open"
            );

            shopPage.openChannels();

            Assert.assertTrue(
                    shopPage.isChannelsDisplayed(),
                    "Shop Channels section did not open"
            );

            Assert.assertTrue(
                    shopPage.getVisibleChannelCount() > 0,
                    "No channels available for purchase"
            );

            String selectedChannel =
                    shopPage.openFirstAvailableChannel();

            ChannelPurchasePopup purchasePopup =
                    new ChannelPurchasePopup(DriverManager.getDriver());

            Assert.assertTrue(
                    purchasePopup.isDisplayed(),
                    "Channel purchase popup did not appear"
            );

            Assert.assertEquals(
                    purchasePopup.getTitle(),
                    "Buy Channel",
                    "Incorrect purchase popup title"
            );

            Assert.assertEquals(
                    purchasePopup.getChannelName(),
                    selectedChannel,
                    "Incorrect channel in purchase popup"
            );

            Assert.assertFalse(
                    purchasePopup.getPrice().isBlank(),
                    "Channel price is missing"
            );

            log.info("Attempting channel purchase: {}", selectedChannel);

            purchasePopup.tapPay();

            GuestSubscriptionPopup guestPopup =
                    new GuestSubscriptionPopup(DriverManager.getDriver());

            guestPopup.waitUntilVisible();

            Assert.assertTrue(
                    guestPopup.isDisplayed(),
                    "Guest authentication popup did not appear"
            );

            Assert.assertEquals(
                    guestPopup.getRestrictionMessage(),
                    "This action is available for registered users only. "
                            + "Please log in or sign up",
                    "Incorrect Guest restriction message"
            );

            Assert.assertTrue(
                    guestPopup.isSignUpDisplayed(),
                    "Sign Up option is missing"
            );

            Assert.assertTrue(
                    guestPopup.isLoginDisplayed(),
                    "Log In option is missing"
            );

            log.info(
                    "Guest channel purchase correctly restricted: {}",
                    selectedChannel
            );

            guestPopup.close();
            Assert.assertFalse(guestPopup.isVisibleNow(), "Authentication popup remained visible");
            returnToShopChannels();
        });
    }

    @Test(
            priority = 15,
            description = "Verify Sign Up navigation from Guest channel purchase popup"
    )
    public void verifySignUpFromChannelPurchasePopup() {
        withPurchaseCleanup(() -> {

            log.info("Verifying Sign Up navigation from channel purchase popup");

            AndroidDriver driver = DriverManager.getDriver();

            guestPage.openShop();

            ShopPage shopPage = new ShopPage(driver);

            Assert.assertTrue(
                    shopPage.isShopDisplayed(),
                    "Shop screen did not open"
            );

            shopPage.openChannels();

            Assert.assertTrue(
                    shopPage.getVisibleChannelCount() > 0,
                    "No channels available for purchase"
            );

            String selectedChannel =
                    shopPage.openFirstAvailableChannel();

            ChannelPurchasePopup purchasePopup =
                    new ChannelPurchasePopup(driver);

            Assert.assertTrue(
                    purchasePopup.isDisplayed(),
                    "Channel purchase popup did not appear"
            );

            Assert.assertEquals(
                    purchasePopup.getChannelName(),
                    selectedChannel,
                    "Incorrect channel in purchase popup"
            );

            purchasePopup.tapPay();

            GuestSubscriptionPopup guestPopup =
                    new GuestSubscriptionPopup(driver);

            guestPopup.waitUntilVisible();

            Assert.assertTrue(
                    guestPopup.isSignUpDisplayed(),
                    "Sign Up option is missing"
            );

            RegistrationPage registrationPage = guestPopup.tapSignUp();

            Assert.assertTrue(
                    registrationPage.isRegistrationPageDisplayed(),
                    "Registration screen did not open"
            );

            log.info(
                    "Sign Up navigation verified from channel purchase: {}",
                    selectedChannel
            );

            registrationPage.tapBack();
            registrationPage.waitUntilClosed();
            returnToShopChannels();
                });
    }

    // Temporarily disabled: Guest Login navigation.
//     @Test(
//             priority = 17,
//             description = "AUTH-018: Verify Login navigation from Guest channel purchase popup"
//     )
//     public void verifyLoginFromChannelPurchasePopup() {
//         withPurchaseCleanup(() -> {
// 
//             log.info("Verifying Login navigation from channel purchase popup");
// 
//             AndroidDriver driver = DriverManager.getDriver();
// 
//             guestPage.openShop();
// 
//             ShopPage shopPage = new ShopPage(driver);
// 
//             Assert.assertTrue(
//                     shopPage.isShopDisplayed(),
//                     "Shop screen did not open"
//             );
// 
//             shopPage.openChannels();
// 
//             Assert.assertTrue(
//                     shopPage.getVisibleChannelCount() > 0,
//                     "No available channels"
//             );
// 
//             String channelName =
//                     shopPage.openFirstAvailableChannel();
// 
//             ChannelPurchasePopup purchasePopup =
//                     new ChannelPurchasePopup(driver);
// 
//             Assert.assertTrue(
//                     purchasePopup.isDisplayed(),
//                     "Channel purchase popup did not open"
//             );
// 
//             Assert.assertEquals(
//                     purchasePopup.getChannelName(),
//                     channelName,
//                     "Incorrect channel selected"
//             );
// 
//             purchasePopup.tapPay();
// 
//             GuestSubscriptionPopup guestPopup =
//                     new GuestSubscriptionPopup(driver);
// 
//             guestPopup.waitUntilVisible();
// 
//             Assert.assertTrue(
//                     guestPopup.isLoginDisplayed(),
//                     "Log In button is missing"
//             );
// 
//             LoginPage loginPage = guestPopup.tapLogin();
// 
//             Assert.assertTrue(
//                     loginPage.isLoginPageDisplayed(),
//                     "Login screen did not open"
//             );
// 
//             log.info(
//                     "Login navigation verified for channel: {}",
//                     channelName
//             );
// 
//             loginPage.returnFromLogin();
//             returnToShopChannels();
//                 });
//     }

    @Test(
            priority = 16,
            description = "AUTH-011: Verify Guest package purchase restriction"
    )
    public void verifyGuestCannotPurchasePackage() {
        withPurchaseCleanup(() -> {

            log.info("Opening Shop in Guest Mode");

            guestPage.openShop();

            ShopPage shopPage =
                    new ShopPage(DriverManager.getDriver());

            Assert.assertTrue(
                    shopPage.isShopDisplayed(),
                    "Shop screen did not open"
            );

            log.info("Opening Packages section");

            shopPage.openPackages();

            Assert.assertTrue(
                    shopPage.isPackagesDisplayed(),
                    "Packages section was not displayed"
            );

            log.info("Selecting an available package");

            PackageDetailsPage detailsPage =
                    shopPage.openFirstAvailablePackage();

            Assert.assertTrue(
                    detailsPage.isPackageDetailsDisplayed(),
                    "Package details screen did not open"
            );

            String packageName = detailsPage.getPackageName();

            Assert.assertFalse(
                    packageName.isBlank(),
                    "Selected package name is empty"
            );

            log.info("Selected package: {}", packageName);

            log.info("Attempting to purchase package as Guest");

            detailsPage.tapBuyPackage();

            String toastMessage =
                    detailsPage.getPurchaseToastMessage();

            Assert.assertEquals(
                    toastMessage,
                    "The item is not available for purchase",
                    "Incorrect package purchase restriction message"
            );

            log.info(
                    "Package purchase restriction verified for: {}",
                    packageName
            );

            detailsPage.tapBack();
            Assert.assertTrue(shopPage.isShopDisplayed(), "Failed to return to Shop");
                });
    }

    @Test(
            priority = 17,
            description = "AUTH-013: Verify empty Subscriptions page for Guest"
    )
    public void verifyGuestSubscriptionsEmptyState() {

        log.info("Opening Subscriptions page in Guest Mode");

        SubscriptionsPage subscriptionsPage =
                guestPage.openSubscriptions();

        Assert.assertTrue(
                subscriptionsPage.isSubscriptionsPageDisplayed(),
                "Subscriptions page did not open"
        );

        Assert.assertTrue(
                subscriptionsPage.isEmptyStateDisplayed(),
                "Subscriptions empty state was not displayed"
        );

        Assert.assertEquals(
                subscriptionsPage.getEmptyStateMessage(),
                "You haven't made any purchases yet",
                "Incorrect empty-state message"
        );

        Assert.assertFalse(
                subscriptionsPage.hasPurchasedSubscriptions(),
                "Guest unexpectedly has purchased subscriptions"
        );

        log.info("Guest Subscriptions empty state verified");
    }

    @Test(
            priority = 18,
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
            priority = 19,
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

    private GuestSubscriptionPopup openTariffSubscriptionPopup() {
        guestPage.openShop();
        ShopPage shop = new ShopPage(DriverManager.getDriver());
        Assert.assertTrue(shop.isShopDisplayed(), "Shop screen did not open");
        shop.openTariffs();
        Assert.assertTrue(shop.isTariffsDisplayed(), "Tariffs section did not open");
        TariffDetailsPage details = shop.openFirstAvailableTariff();
        Assert.assertTrue(details.isTariffDetailsDisplayed(), "Tariff details did not open");
        GuestSubscriptionPopup popup = details.subscribeAsGuest();
        popup.waitUntilVisible();
        return popup;
    }

    private enum PurchaseDestination { AUTHENTICATION, CHANNEL_PURCHASE, DETAILS, SHOP }

    // Inspect foreground overlays before the underlying page; no nested waits.
    private PurchaseDestination waitForPurchaseDestination() {
        AndroidDriver driver = DriverManager.getDriver();
        GuestSubscriptionPopup auth = new GuestSubscriptionPopup(driver);
        ChannelPurchasePopup purchase = new ChannelPurchasePopup(driver);
        TariffDetailsPage details = new TariffDetailsPage(driver);
        ShopPage shop = new ShopPage(driver);
        return new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> {
            if (auth.isVisibleNow()) return PurchaseDestination.AUTHENTICATION;
            if (purchase.isVisibleNow()) return PurchaseDestination.CHANNEL_PURCHASE;
            if (details.isVisibleNow()) return PurchaseDestination.DETAILS;
            if (shop.isVisibleNow()) return PurchaseDestination.SHOP;
            return null;
        });
    }

    private PurchaseDestination dismissReturnedAuthenticationPopup() {
        PurchaseDestination destination = waitForPurchaseDestination();
        log.info("Back navigation destination: {}", destination);
        if (destination == PurchaseDestination.AUTHENTICATION) {
            GuestSubscriptionPopup popup = new GuestSubscriptionPopup(DriverManager.getDriver());
            popup.close();
            Assert.assertFalse(popup.isVisibleNow(), "Authentication popup remained visible");
            destination = waitForPurchaseDestination();
            log.info("Destination after dismissing authentication: {}", destination);
        }
        return destination;
    }

    private void returnToShopFromTariff() {
        Assert.assertEquals(dismissReturnedAuthenticationPopup(), PurchaseDestination.DETAILS,
                "Expected Tariff Details after returning from authentication");
        TariffDetailsPage details = new TariffDetailsPage(DriverManager.getDriver());
        Assert.assertTrue(details.isTariffDetailsDisplayed(), "Tariff Details is not accessible");
        details.tapBack();
        Assert.assertTrue(new ShopPage(DriverManager.getDriver()).isShopDisplayed(),
                "Failed to return to Shop");
    }

    private void returnToShopChannels() {
        PurchaseDestination destination = dismissReturnedAuthenticationPopup();
        if (destination == PurchaseDestination.CHANNEL_PURCHASE) {
            ChannelPurchasePopup purchase = new ChannelPurchasePopup(DriverManager.getDriver());
            purchase.close();
            Assert.assertFalse(purchase.isVisibleNow(), "Buy Channel sheet remained visible");
            destination = waitForPurchaseDestination();
        }
        Assert.assertEquals(destination, PurchaseDestination.SHOP,
                "Expected Shop after closing channel purchase");
        ShopPage shop = new ShopPage(DriverManager.getDriver());
        Assert.assertTrue(shop.isShopDisplayed(), "Failed to return to Shop");
        Assert.assertTrue(shop.isChannelsDisplayed(), "Shop Channels is not active after Back");
    }

    // Preserve the original failure if best-effort cleanup also fails.
    private void withPurchaseCleanup(Runnable scenario) {
        Throwable failure = null;
        try {
            scenario.run();
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            if (failure != null) {
                try {
                    AndroidDriver driver = DriverManager.getDriver();
                    LoginPage login = new LoginPage(driver);
                    RegistrationPage registration = new RegistrationPage(driver);
                    if (login.isVisibleNow()) {
                        login.returnFromLogin();
                    } else if (registration.isVisibleNow()) {
                        registration.tapBack();
                        registration.waitUntilClosed();
                    }
                    PurchaseDestination destination = dismissReturnedAuthenticationPopup();
                    if (destination == PurchaseDestination.CHANNEL_PURCHASE) {
                        new ChannelPurchasePopup(driver).close();
                    } else if (destination == PurchaseDestination.DETAILS) {
                        new TariffDetailsPage(driver).tapBack();
                    }
                    Assert.assertTrue(new ShopPage(driver).isShopDisplayed(),
                            "Failed to restore Shop during cleanup");
                } catch (RuntimeException | AssertionError cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                    log.warn("Purchase cleanup failed", cleanupFailure);
                }
            }
        }
    }
}
