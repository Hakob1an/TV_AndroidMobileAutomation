package am.teamtv.tests.shop;

import am.teamtv.api.SharedApiLogin;
import am.teamtv.api.ShopApi;
import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.config.TestConfig;
import am.teamtv.pages.GuestPage;
import am.teamtv.pages.ShopPage;
import am.teamtv.pages.SubscriptionsPage;

import io.appium.java_client.AppiumBy;

import org.openqa.selenium.By;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;

import java.util.List;

/**
 * Shop tests (DEV by default). Each class runs as one account from secrets.json testUsers, chosen by
 * {@link #accountKey()}; the base signs the app in to it (logout/login when needed) and logs in to the API as the
 * same account, so screens are compared with what the server says for that account.
 *
 * Purchases are allowed here (test accounts). On dev/prelive a "7 days" or "30 days" purchase lasts 5 minutes.
 */
public abstract class BaseShopTest extends BaseAuthorizedTest {

    protected static final String ID = "tv.mediastage.beetv:id/";
    protected static final String NOT_ENOUGH_FUNDS = "Not enough funds on your balance. Please, top up the balance";

    private static final By PURCHASE_SHEET = AppiumBy.id(ID + "purchaseContainer");

    protected ShopApi api;

    /** secrets.json testUsers key this class runs as. */
    protected abstract String accountKey();

    @Override
    protected String accountUsername() {
        return TestConfig.accountUsername(accountKey());
    }

    @Override
    protected String accountPassword() {
        return TestConfig.accountPassword(accountKey());
    }

    @BeforeClass(alwaysRun = true)
    public void shopApi() {
        log.info("Shop tests: API {}, account key '{}'", TestConfig.apiBaseUrl(), accountKey());
        try {
            api = new ShopApi(SharedApiLogin.sessionFor(accountKey()));
        } catch (IllegalStateException e) {
            // Ask the API why (a refused login issues no token, so this cancels no other session). These are account
            // problems, not test or app problems: skip the class with the reason instead of failing every test.
            String error = new am.teamtv.api.AuthApi().loginError(
                    am.teamtv.api.AuthApi.mobileLoginBody(accountUsername(), accountPassword()),
                    am.teamtv.api.AuthApi.MOBILE_LOGIN_HEADERS);
            String who = "testUsers." + accountKey() + " (" + accountUsername().substring(0, 3) + "****)";
            if ("Invalid user name or password".equals(error)) {
                throw new SkipException(who + " has no working login on " + TestConfig.apiBaseUrl()
                        + ": add its devUsername/devPassword to secrets.json");
            }
            if ("Device limit error".equals(error)) {
                throw new SkipException(who + " is at its device limit on " + TestConfig.apiBaseUrl()
                        + " with both test device IDs: free one of its devices (Profile → Connected devices)");
            }
            throw e;
        }
    }

    /** Country the server detected at login (e.g. AM), for package channel counts. */
    protected String country() {
        return SharedApiLogin.jsonFor(accountKey()).getString("result.locationDetected");
    }

    /** Tariff code from login (e.g. BTV_20). */
    protected String tariff() {
        return SharedApiLogin.jsonFor(accountKey()).getString("result.tariff");
    }

    /** subscriberType from login: 1 MOBILE, 2 FIXED, 3 UNIVERSAL. */
    protected int subscriberType() {
        return SharedApiLogin.jsonFor(accountKey()).getInt("result.subscriberType");
    }

    /** Prepaid or postpaid, from packagePrice of any channel package. */
    protected ShopApi.PackagePrice priceInfo() {
        return api.packagePrice(channelPackages().get(0).id());
    }

    /** Packages the Packages tab shows (channel content; All-in-one and VOD packages are sold on the VOD home). */
    protected List<ShopApi.ShopPackage> channelPackages() {
        List<ShopApi.ShopPackage> list = api.packages().stream().filter(p -> !p.isVod()).toList();
        if (list.isEmpty()) {
            throw new SkipException("The account has no channel packages to buy in Shop");
        }
        return list;
    }

    protected ShopPage openShop() {
        closeSheetIfOpen();
        for (int i = 0; i < 3 && !driver.findElements(AppiumBy.id(ID + "packageDetailsParent")).isEmpty(); i++) {
            driver.navigate().back();
            sleep(800);
        }
        ShopPage shop = new GuestPage(driver).openShop();
        shop.openChannels();
        return shop;
    }

    protected SubscriptionsPage openSubscriptions() {
        closeSheetIfOpen();
        SubscriptionsPage subs = new GuestPage(driver).openSubscriptions();
        subs.waitUntilShown();
        return subs;
    }

    /**
     * Opens the Buy sheet of a random channel shown in the Shop and returns the channel's name. A tap right after the
     * list settles can be swallowed (the sheet never opens), so it tries up to 3 channels.
     */
    protected org.testng.SkipException skip(String reason) {
        log.warn("SKIPPED: {}", reason);
        return new SkipException(reason);
    }

    protected String openRandomChannelSheet() {
        if (api.channels().isEmpty()) {
            throw skip("The Shop offers this account no channels (all are in its tariff)");
        }
        for (int attempt = 1; ; attempt++) {
            am.teamtv.pages.ShopPage shop = openShop();
            sleep(1_500);
            if (shop.isNoChannelsMessageShown()) {
                emptyShopChannels();
            }
            String name = shop.openRandomAvailableChannel().trim();
            try {
                new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(8), java.time.Duration.ofMillis(400))
                        .until(d -> !d.findElements(PURCHASE_SHEET).isEmpty());
                return name;
            } catch (org.openqa.selenium.TimeoutException e) {
                log.warn("Tapped '{}' but no Buy sheet opened (attempt {})", name, attempt);
                if (attempt == 3) {
                    saveShopDump("no-buy-sheet");
                    throw new AssertionError("Tapping a Shop channel opened no Buy sheet 3 times (last: '" + name + "', dump: no-buy-sheet)");
                }
            }
        }
    }

    /**
     * The Channels tab says "There are no channels available for purchase". Correct if none of the API's Shop
     * channels is offered in the user's country (skip); otherwise the app hides channels the API offers (fail).
     */
    private void emptyShopChannels() {
        String country = country();
        List<ShopApi.ShopChannel> offered = api.channels();
        List<String> here = offered.stream().filter(c -> c.availableIn(country)).map(ShopApi.ShopChannel::name).toList();
        log.info("Shop shows no channels; API offers {} channels, {} of them in {}: {}",
                offered.size(), here.size(), country, here);
        if (here.isEmpty()) {
            throw skip("The Shop has no channel for sale in " + country + " for this account (API: "
                    + offered.size() + " channels, all limited to other countries)");
        }
        saveShopDump("shop-no-channels");
        throw new AssertionError("Shop says 'There are no channels available for purchase', but the API offers "
                + here.size() + " channels in " + country + ": " + here);
    }

    protected void closeSheetIfOpen() {
        for (int i = 0; i < 3 && !driver.findElements(PURCHASE_SHEET).isEmpty(); i++) {
            driver.navigate().back();
            sleep(800);
        }
    }

    @AfterMethod(alwaysRun = true)
    public void leaveShop(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            saveShopDump("FAILED-" + result.getMethod().getMethodName());
        }
        try {
            closeSheetIfOpen();
            // package details (bottom tabs stay visible there) and other inner pages: back to the Shop tabs
            for (int i = 0; i < 3 && (!driver.findElements(AppiumBy.id(ID + "packageDetailsParent")).isEmpty()
                    || driver.findElements(AppiumBy.id(ID + "shopTab")).isEmpty()); i++) {
                driver.navigate().back();
                sleep(800);
            }
        } catch (RuntimeException e) {
            log.warn("Could not leave the Shop screen cleanly", e);
        }
    }

    /** Saves the screen's UI tree to target/ui-dumps/{name}.xml (for failures and new screens). */
    protected void saveShopDump(String name) {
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

    protected static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** "1 000" / 1000.0 / 1000 compared as numbers. */
    protected static boolean samePrice(double shown, Double api) {
        return api != null && Math.abs(shown - api) < 0.001;
    }
}
