
package am.teamtv.tests.auth;

import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class GuestModeTest extends BaseTest {

    private GuestPage guestPage;

    @BeforeClass(alwaysRun = true)
    public void prepareGuestMode() {

        log.info("Preparing Guest Mode tests");

        AndroidDriver driver = DriverManager.getDriver();

        driver.activateApp(TestConfig.appiumAppPackage());

        guestPage = new GuestPage(driver);
        WelcomePage welcomePage = new WelcomePage(driver);

        // Wait for the app to show a recognizable screen.
        new org.openqa.selenium.support.ui.WebDriverWait(
                driver,
                java.time.Duration.ofSeconds(20)
        ).until(d ->
                !d.findElements(
                        AppiumBy.id("tv.mediastage.beetv:id/signin")
                ).isEmpty()
                        ||
                        !d.findElements(
                                AppiumBy.id("tv.mediastage.beetv:id/bottomPanelLayout")
                        ).isEmpty()
        );

        if (welcomePage.isWelcomePageDisplayed()) {

            log.info("Welcome screen detected");

            welcomePage.selectEnglishLanguage();
            welcomePage.tapSkip();

        } else {

            log.info("Main application screen detected");

            // If a popup or detail screen is open,
            // the bottom navigation may be covered.
            guestPage.openChannels();
        }

        Assert.assertTrue(
                guestPage.isGuestPageDisplayed(),
                "Failed to prepare Guest Mode"
        );

        log.info("Guest Mode setup completed");
    }

    @Test(priority = 1, description = "AUTH-009: Verify Guest navigation UI")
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

    @Test(priority = 2, description = "AUTH-009: Verify channel list in Guest Mode")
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


    @Test(priority = 3, description = "AUTH-010: Verify Guest can open Shop Tariffs")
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

        log.info("Tariffs displayed. Visible cards: {}", tariffCount);
    }


    @Test(priority = 4, description = "AUTH-010: Guest cannot subscribe to a tariff")
    public void verifyGuestCannotSubscribe() {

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

        log.info("Selected tariff: {}", detailsPage.getTariffName());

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

        log.info("AUTH-010 passed: Guest subscription restricted");
        //DriverManager.getDriver().navigate().back();

        //log.info("Closed subscription popup");
    }

    @Test(priority = 6,
            description = "AUTH-010: Verify Google Play payment restriction for Guest channel purchase")
    public void verifyGuestChannelPurchaseRestriction() {

        log.info("Opening Shop in Guest Mode");

        guestPage.openShop();

        ShopPage shopPage =
                new ShopPage(DriverManager.getDriver());

        Assert.assertTrue(
                shopPage.isShopDisplayed(),
                "Shop screen did not open"
        );

        log.info("Opening Channels section");

        shopPage.openChannels();

        Assert.assertTrue(
                shopPage.isChannelsDisplayed(),
                "Shop Channels section was not displayed"
        );

        int channelCount = shopPage.getVisibleChannelCount();

        Assert.assertTrue(
                channelCount > 0,
                "No channels available in Shop"
        );

        log.info("Visible channels: {}", channelCount);

        String selectedChannel =
                shopPage.openFirstAvailableChannel();

        log.info("Attempted to purchase channel: {}", selectedChannel);

        Assert.assertTrue(
                shopPage.isGooglePlayPaymentToastDisplayed(),
                "Expected Google Play payment unavailable message was not displayed"
        );

        log.info("Google Play payment restriction verified");
    }

    @Test(
            priority = 7,
            description = "AUTH-011: Verify Guest package purchase restriction"
    )
    public void verifyGuestCannotPurchasePackage() {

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
        TariffDetailsPage tariffDetailsPage =
                new TariffDetailsPage(DriverManager.getDriver());

        tariffDetailsPage.tapBack();
    }


    @Test(
            priority = 5,
            description = "AUTH-012: Verify Sign Up navigation from tariff popup"
    )
    public void verifySignUpFromTariffPopup() {

        log.info("Verifying Sign Up navigation from tariff popup");

        AndroidDriver driver = DriverManager.getDriver();

        GuestSubscriptionPopup popup =
                new GuestSubscriptionPopup(driver);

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
        log.info("Returning back from registration page");
        Assert.assertTrue(
                guestPage.isShopTabDisplayed(),
                "Guest navigation was not restored"
        );

        log.info("Returned to Guest page");

        // Tariff Details → Shop
        TariffDetailsPage detailsPage =
                new TariffDetailsPage(DriverManager.getDriver());

        detailsPage.tapBack();

        ShopPage shopPage =
                new ShopPage(DriverManager.getDriver());

        Assert.assertTrue(
                shopPage.isShopDisplayed(),
                "Failed to return to Shop"
        );

        log.info("Returned to Shop successfully");
    }

}
