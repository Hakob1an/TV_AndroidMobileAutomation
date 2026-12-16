package am.teamtv.tests.auth;

import am.teamtv.base.BaseGuestTest;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;

import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;

public class GuestShopTest extends BaseGuestTest {

    @Test(
            priority = 1,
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
            priority = 2,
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
            priority = 3,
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

    @Test(
            priority = 4,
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
                    shopPage.openRandomAvailableChannel();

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
            priority = 5,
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
                    shopPage.openRandomAvailableChannel();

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

    @Test(
            priority = 6,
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
            priority = 7,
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
