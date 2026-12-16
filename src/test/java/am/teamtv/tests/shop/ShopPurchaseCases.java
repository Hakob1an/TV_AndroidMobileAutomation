package am.teamtv.tests.shop;

import am.teamtv.api.ShopApi;
import am.teamtv.pages.ShopPage;
import am.teamtv.pages.SubscriptionsPage;
import am.teamtv.pages.components.PurchaseSheet;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.text.SimpleDateFormat;
import java.time.Duration;
import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * SHOP-008, SHOP-011 ... SHOP-013, SHOP-015: buying. Run once per account type (one small subclass per account):
 * prepaid accounts must have money and the balance must drop by the price; postpaid accounts have no balance.
 * These tests really buy (allowed on test accounts); on dev/prelive a purchase lasts 5 minutes, then the item is back
 * in the Shop (checked by {@link ShopExpiryTest}).
 */
public abstract class ShopPurchaseCases extends BaseShopTest {

    /** Package SHOP-011 bought last, and the account that bought it, for ShopExpiryTest (null if none). */
    static volatile String boughtPackage;
    static volatile String boughtPackageAccount;
    /** Channel SHOP-013 left with autorenewal off, and its account, for ShopExpiryTest (SUB-006). */
    static volatile String offChannel;
    static volatile String offChannelAccount;

    private final Random random = new Random();
    private String boughtChannel;

    @Test(priority = 2, description = "SHOP-008a: Buying a channel for 7 days: opens it, no autorenewal, in Subscriptions, gone from Shop")
    public void buyChannelFor7Days() {
        buyChannelFor(7);
    }

    @Test(priority = 3, description = "SHOP-008: Buying a channel for 30 days: opens it, autorenewal on, in Subscriptions, gone from Shop")
    public void buyChannel() {
        boughtChannel = buyChannelFor(30);
    }

    @Test(priority = 4, dependsOnMethods = "buyChannel",
            description = "SHOP-013: The autorenewal toggle in Subscriptions turns off and on, and the API follows (left off)")
    public void autorenewToggle() {
        SubscriptionsPage subs = openSubscriptions();
        Assert.assertTrue(subs.hasAutorenewToggle(boughtChannel),
                "No autorenewal toggle on '" + boughtChannel + "' in Subscriptions");
        Assert.assertTrue(subs.isAutorenewOn(boughtChannel), "Autorenewal should be on after a 30-day purchase");

        subs.tapAutorenew(boughtChannel);
        waitForRecurring(boughtChannel, false);
        Assert.assertFalse(subs.isAutorenewOn(boughtChannel), "Toggle still on after turning it off");

        subs.tapAutorenew(boughtChannel);
        waitForRecurring(boughtChannel, true);
        Assert.assertTrue(subs.isAutorenewOn(boughtChannel), "Toggle still off after turning it on");

        // leave it off, so the test account doesn't keep renewing the channel every 5 minutes
        subs.tapAutorenew(boughtChannel);
        waitForRecurring(boughtChannel, false);
        offChannel = boughtChannel;
        offChannelAccount = accountKey();
    }

    @Test(priority = 4, dependsOnMethods = "autorenewToggle",
            description = "SUB-008: The autorenewal switch keeps its state after leaving the tab and after restarting the app")
    public void autorenewStatePersists() {
        SubscriptionsPage subs = openSubscriptions();
        subs.findRow(boughtChannel);
        subs.tapAutorenew(boughtChannel);
        waitForRecurring(boughtChannel, true);

        openShop();
        subs = openSubscriptions();
        subs.findRow(boughtChannel);
        Assert.assertTrue(subs.isAutorenewOn(boughtChannel), "Switch turned on, but off again after leaving the tab");

        driver.terminateApp(APP_PACKAGE);
        driver.activateApp(APP_PACKAGE);
        sleep(6_000);
        subs = openSubscriptions();
        subs.findRow(boughtChannel);
        Assert.assertTrue(subs.isAutorenewOn(boughtChannel), "Switch turned on, but off after restarting the app");

        subs.tapAutorenew(boughtChannel);
        waitForRecurring(boughtChannel, false);
        subs = openSubscriptions();
        subs.findRow(boughtChannel);
        Assert.assertFalse(subs.isAutorenewOn(boughtChannel), "Switch turned off, but on again after reopening the tab");
    }

    @Test(priority = 4, dependsOnMethods = "buyChannel",
            description = "SUB-010: Tapping a channel row opens that channel; tapping a package or device row does nothing")
    public void tapSubscriptionRows() {
        SubscriptionsPage subs = openSubscriptions();
        subs.tapRow(boughtChannel);
        String opened = waitForOpenedChannel();
        Assert.assertEquals(opened, boughtChannel, "Tapping the channel's row in Subscriptions should open that channel");

        List<ShopApi.Purchase> history = api.purchaseHistory();
        for (int type : new int[]{PACKAGE_ASSET_TYPE, ShopApi.DEVICE_ASSET_TYPE}) {
            Optional<ShopApi.Purchase> item = history.stream().filter(p -> p.assetType() == type).findFirst();
            if (item.isEmpty()) {
                log.info("No purchase of asset type {} in the history: not tapped", type);
                continue;
            }
            String title = item.get().title();
            subs = openSubscriptions();
            subs.tapRow(title);
            sleep(2_000);
            Assert.assertTrue(subs.isShownNow(), "Tapping the row of '" + title + "' (asset type " + type + ") left Subscriptions");
            Assert.assertTrue(driver.findElements(io.appium.java_client.AppiumBy.id("tv.mediastage.beetv:id/purchaseContainer")).isEmpty(),
                    "Tapping the row of '" + title + "' opened a Buy sheet");
            log.info("Tapped '{}' (asset type {}): stayed on Subscriptions", title, type);
        }
    }

    @Test(priority = 5, description = "SHOP-011a: Buying a package for 7 days: a channel package opens its first channel, a VOD "
            + "package opens VOD > Movies; no autorenewal; in Subscriptions; gone from Packages")
    public void buyPackageFor7Days() {
        String name = buyPackageFor(7, n -> { });
        boughtPackage = name;            // not renewed: ShopExpiryTest waits for it to come back
        boughtPackageAccount = accountKey();
    }

    @Test(priority = 5, description = "SHOP-011b: Buying a package for 30 days: same, with autorenewal on (turned off afterwards)")
    public void buyPackageFor30Days() {
        String[] bought = {null};
        try {
            bought[0] = buyPackageFor(30, name -> bought[0] = name);
        } finally {
            // stop it renewing every 5 minutes on the test account, even when a check above failed
            if (bought[0] != null) {
                stopRenewing(bought[0]);
            }
        }
    }

    @Test(priority = 6, description = "SHOP-012: Subscriptions lists the purchase history (name, price, period), newest first like the API")
    public void subscriptionsMatchHistory() {
        List<ShopApi.Purchase> history = api.purchaseHistory();
        SubscriptionsPage subs = openSubscriptions();
        if (history.isEmpty()) {
            Assert.assertTrue(subs.isEmptyStateDisplayed(), "No purchases: Subscriptions should show its empty state");
            return;
        }
        subs.scrollToTop(); // the tab keeps its scroll position between visits
        List<SubscriptionsPage.Row> rows = subs.fullyVisibleRows();
        log.info("API history {} purchases; screen shows {} rows: {}", history.size(), rows.size(), rows);
        Assert.assertFalse(rows.isEmpty(), "Subscriptions shows no rows, API has " + history.size());

        List<String> problems = new ArrayList<>();
        for (int i = 0; i < rows.size() && i < history.size(); i++) {
            SubscriptionsPage.Row row = rows.get(i);
            ShopApi.Purchase p = history.get(i);
            if (!row.title().equals(p.title())) {
                problems.add("row " + (i + 1) + ": '" + row.title() + "' vs API '" + p.title() + "'");
                continue;
            }
            if (!samePrice(PurchaseSheet.number(row.price()), p.price())) {
                problems.add("'" + row.title() + "' price '" + row.price() + "' vs API " + p.price());
            }
            String bought = new SimpleDateFormat("dd.MM").format(new Date(p.purchasedAt()));
            if (!row.period().contains(bought)) {
                problems.add("'" + row.title() + "' period '" + row.period() + "' lacks purchase date " + bought);
            }
        }
        Assert.assertTrue(problems.isEmpty(), "Subscriptions vs purchase history: " + problems);
    }

    @Test(priority = 6, description = "SUB-001: The whole Subscriptions history matches the API (count, order, name, price, "
            + "period start and end); expired rows have a disabled switch and no Cancel; Cancel only on active purchases")
    public void wholeHistoryMatchesApi() {
        List<ShopApi.Purchase> history = api.purchaseHistory();
        List<String> active = api.activePurchases().stream().map(ShopApi.Purchase::title).toList();
        List<SubscriptionsPage.Row> rows = openSubscriptions().allRows();
        log.info("API history {} purchases ({} active); Subscriptions shows {} rows", history.size(), active.size(), rows.size());

        List<String> problems = new ArrayList<>();
        if (rows.size() != history.size()) {
            problems.add("row count " + rows.size() + " vs API " + history.size());
        }
        SimpleDateFormat day = new SimpleDateFormat("dd.MM");
        long longAgo = System.currentTimeMillis() - 15 * 60_000L; // past the server job that drops expired purchases
        // Purchases made at the same moment (a package bought with its channels, a renewal run) have no fixed order:
        // the app and the API may list them differently. Such ties are lined up with the screen before comparing.
        List<ShopApi.Purchase> expected = new ArrayList<>(history);
        int reordered = 0;
        for (int i = 0; i < rows.size() && i < expected.size(); i++) {
            SubscriptionsPage.Row row = rows.get(i);
            ShopApi.Purchase p = expected.get(i);
            String where = "row " + (i + 1) + " '" + row.title() + "'";
            if (!row.title().equals(p.title())) {
                for (int j = i + 1; j < expected.size(); j++) {
                    ShopApi.Purchase tie = expected.get(j);
                    if (Math.abs(tie.purchasedAt() - p.purchasedAt()) > 60_000L) {
                        break;
                    }
                    if (tie.title().equals(row.title())) {
                        java.util.Collections.rotate(expected.subList(i, j + 1), 1);
                        p = tie;
                        reordered++;
                        break;
                    }
                }
            }
            if (!row.title().equals(p.title())) {
                problems.add(where + " vs API '" + p.title() + "'");
                continue;
            }
            if (!samePrice(PurchaseSheet.number(row.price()), p.price())) {
                problems.add(where + " price '" + row.price() + "' vs API " + p.price());
            }
            String[] period = row.period().split("\\s*-\\s*");
            String from = day.format(new Date(p.purchasedAt()));
            if (!period[0].startsWith(from)) {
                problems.add(where + " period '" + row.period() + "' should start " + from);
            }
            if (period.length == 2 && !period[1].startsWith(day.format(new Date(p.expiredAt())))) {
                problems.add(where + " period '" + row.period() + "' should end " + day.format(new Date(p.expiredAt())));
            }
            if (p.expiredAt() < longAgo && (row.switchEnabled() || row.hasCancel())) {
                problems.add(where + " expired " + time(p.expiredAt()) + " but has an enabled switch or Cancel: " + row);
            }
            if (row.hasCancel() && !active.contains(row.title())) {
                problems.add(where + " has Cancel but is not an active purchase");
            }
        }
        if (reordered > 0) {
            log.info("SUB-001: {} rows bought at the same moment as a neighbour are listed in another order than the API", reordered);
        }
        Assert.assertTrue(problems.isEmpty(), "Subscriptions vs purchase history: " + problems);
    }

    @Test(priority = 7, description = "SHOP-015: Subscribing to a device (FIXED users): details and Subscribe sheet match the API, "
            + "Pay goes to Subscriptions, the device is listed there and a postpaid user can cancel it with Cancel (dialog; Close keeps it)")
    public void buyDevice() {
        ShopApi.PackagePrice account = priceInfo();
        ShopApi.Purchase owned = api.activePurchases().stream()
                .filter(p -> p.assetType() == ShopApi.DEVICE_ASSET_TYPE).findFirst().orElse(null);
        boolean ownedAtStart = owned != null;
        if (ownedAtStart) {
            if (account.isPrepaid()) {
                throw skip("Device '" + owned.title() + "' is owned and a prepaid user can't cancel it");
            }
            log.info("Device '{}' is owned: cancelling it first (postpaid), then subscribing again", owned.title());
            cancelDeviceChecked(owned.title());
            waitForDevicesOffered();
        }
        List<ShopApi.ShopDevice> free = api.devices();
        if (free.isEmpty()) {
            throw skip("API offers no devices to this account (only FIXED telecom users get devices)");
        }
        ShopApi.ShopDevice device = free.get(random.nextInt(free.size()));
        log.info("Device '{}' (id {}), API price {}; account {}", device.name(), device.id(), device.price(), account.plan());

        am.teamtv.pages.PackageDetailsPage details = openShop().openDevice(device.name());
        Assert.assertEquals(details.getPackageName().trim(), device.name(), "Device name on its details");
        Assert.assertEquals(details.buyButtonText(), "Subscribe", "Device details button");
        String line = details.priceLine();
        log.info("Device details price line '{}'", line);
        Assert.assertTrue(samePrice(PurchaseSheet.number(line), device.price()), "Price line '" + line + "' vs API " + device.price());
        Assert.assertTrue(line.contains("Monthly"), "Device price line should say 'Monthly': '" + line + "'");

        PurchaseSheet sheet = details.openBuySheet();
        Assert.assertEquals(sheet.title(), "Subscribe", "Sheet title");
        Assert.assertEquals(sheet.isBalanceShown(), account.isPrepaid(), "Balance row only for prepaid accounts");
        String price = sheet.singlePriceText();
        Assert.assertTrue(samePrice(PurchaseSheet.number(price), device.price()), "Sheet price '" + price + "' vs API " + device.price());
        // Checked last, so a wrong name does not hide the rest (known: BUG-SHOP-01, name shown 3 times in a row)
        String content = sheet.content();
        Double balanceBefore = balanceIfPrepaid(device.price());

        sheet.tapPay();
        sheet.waitUntilClosed(30);
        log.info("After Pay: toast '{}'", sheet.getToastTextNow());

        SubscriptionsPage subs = new SubscriptionsPage(driver);
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30), Duration.ofMillis(500)).until(d -> subs.isShownNow());
        } catch (org.openqa.selenium.TimeoutException e) {
            saveShopDump("after-device-pay");
            Assert.fail("After subscribing to a device the app should open Subscriptions (dump: after-device-pay)");
        }
        ShopApi.Purchase bought = waitForActivePurchase(device.name());
        log.info("API purchase: price {}, recurring {}, expires {}", bought.price(), bought.recurring(), time(bought.expiredAt()));
        assertBalanceDropped(balanceBefore, device.price());

        subs.waitUntilShown();
        SubscriptionsPage.Row row = subs.findRow(device.name());
        log.info("Subscriptions row: {}", row);
        Assert.assertNotNull(row, "Subscribed device '" + device.name() + "' not in Subscriptions");
        Assert.assertTrue(samePrice(PurchaseSheet.number(row.price()), device.price()), "Subscriptions price '" + row.price() + "'");

        if (!account.isPrepaid()) {
            Assert.assertTrue(row.hasCancel() && !row.hasSwitch(), "Postpaid device row should have Cancel, no switch: " + row);
            if (!ownedAtStart) {
                cancelDeviceChecked(device.name()); // leave the account as it was
            }
        }

        Assert.assertEquals(content, device.name(), "Device name on the Subscribe sheet (known: BUG-SHOP-01)");
    }

    @Test(priority = 8, description = "SHOP-016: Subscription package (TeamTV Max mobile: MOBILE users; TV Basic: all): "
            + "postpaid cancels it with Cancel (dialog; ends at once, back in the Shop); prepaid can only turn autorenewal off")
    public void cancelSubscriptionPackage() {
        List<String> owned = api.activePurchases().stream().map(ShopApi.Purchase::title).toList();
        List<ShopApi.ShopPackage> offered = api.packages().stream().filter(this::isSubscriptionPackage).toList();
        log.info("Subscription packages offered: {}; owned now: {}", offered.stream().map(ShopApi.ShopPackage::name).toList(), owned);
        if (subscriberType() == 2) {
            Assert.assertTrue(offered.stream().noneMatch(p -> p.name().toLowerCase().contains("max")),
                    "TeamTV Max is for MOBILE users only, but the Shop offers it to a FIXED user: " + offered);
        }
        List<ShopApi.ShopPackage> free = offered.stream().filter(p -> !owned.contains(p.name())).toList();
        if (free.isEmpty()) {
            throw skip("No TeamTV Max / TV Basic package to subscribe to (offered " + offered.size() + ", owned " + owned + ")");
        }
        ShopApi.PackagePrice account = priceInfo();

        // A subscription package has "Subscribe" and no channel list. Some servers sell the same name as an ordinary
        // channel package (dev: TeamTV Max with "Buy Package" and 131 channels): that one isn't for this case.
        List<ShopApi.ShopPackage> shuffled = new ArrayList<>(free);
        java.util.Collections.shuffle(shuffled, random);
        ShopApi.ShopPackage chosen = null;
        am.teamtv.pages.PackageDetailsPage details = null;
        List<String> soldAsChannelPackage = new ArrayList<>();
        for (ShopApi.ShopPackage candidate : shuffled) {
            am.teamtv.pages.PackageDetailsPage page = openShop().openPackage(candidate.name());
            String button = page.buyButtonText();
            if (page.hasChannelList() && !"Subscribe".equals(button)) {
                log.info("'{}' is sold here as a channel package (button '{}', channel list shown)", candidate.name(), button);
                soldAsChannelPackage.add(candidate.name());
                continue;
            }
            chosen = candidate;
            details = page;
            break;
        }
        if (chosen == null) {
            throw skip("On this server " + soldAsChannelPackage + " are ordinary channel packages ('Buy Package' with a "
                    + "channel list), not subscriptions: no subscription package to test");
        }
        final ShopApi.ShopPackage pkg = chosen;
        Assert.assertEquals(details.buyButtonText(), "Subscribe", "'" + pkg.name() + "' details button");
        PurchaseSheet sheet = details.openBuySheet();
        PurchaseSheet.Option option = sheet.choose(30);
        Assert.assertNotNull(option, "'" + pkg.name() + "' sheet has no 30-day option");
        Double balanceBefore = balanceIfPrepaid(option.price());
        log.info("Subscribing to '{}': {} ({})", pkg.name(), option.text(), account.plan());
        sheet.tapPay();
        sheet.waitUntilClosed(30);
        log.info("After Pay: toast '{}'", sheet.getToastTextNow());
        closeSubscribedDialog();

        ShopApi.Purchase bought = waitForActivePurchase(pkg.name());
        assertBalanceDropped(balanceBefore, option.price());
        log.info("API purchase: price {}, recurring {}, expires {}", bought.price(), bought.recurring(), time(bought.expiredAt()));

        if (account.isPrepaid()) {
            // prepaid: like channels and packages: autorenewal switch on, no Cancel; turning it off keeps the package
            SubscriptionsPage subs = openSubscriptions();
            SubscriptionsPage.Row row = subs.findRow(pkg.name());
            Assert.assertNotNull(row, "'" + pkg.name() + "' not in Subscriptions");
            log.info("Subscriptions row: {}", row);
            Assert.assertFalse(row.hasCancel(), "Prepaid: '" + pkg.name() + "' should have no Cancel button");
            Assert.assertTrue(row.hasSwitch() && row.switchEnabled() && row.switchOn(),
                    "Prepaid: '" + pkg.name() + "' should have an enabled autorenewal switch, on: " + row);
            subs.tapAutorenew(pkg.name());
            waitForRecurring(pkg.name(), false);
            Assert.assertTrue(api.activePurchases().stream().anyMatch(p -> p.title().equals(pkg.name())),
                    "Turning autorenewal off must keep '" + pkg.name() + "' active until its period ends");
            Assert.assertFalse(openShop().allPackageNames().contains(pkg.name()),
                    "'" + pkg.name() + "' is still active, so the Shop should not offer it");
        } else {
            cancelChecked(pkg.name(), null);
            waitForPackageInShop(pkg.name());
        }
    }

    //==================== helpers ====================

    private static final String APP_PACKAGE = "tv.mediastage.beetv";
    /** assetType of a package purchase in searchPurchases. */
    private static final int PACKAGE_ASSET_TYPE = 3;

    /** TeamTV Max and TV Basic: subscription packages ("Subscribe"); postpaid users cancel them with Cancel. */
    private boolean isSubscriptionPackage(ShopApi.ShopPackage p) {
        String n = p.name().toLowerCase();
        return n.contains("teamtv max") || n.contains("tv basic");
    }

    /** After a cancel, the Packages tab offers the package again within 60 s. */
    private void waitForPackageInShop(String name) {
        for (int i = 0; i < 4; i++) {
            if (openShop().allPackageNames().contains(name)) {
                log.info("'{}' is offered in the Shop again", name);
                return;
            }
            sleep(15_000);
        }
        Assert.fail("Cancelled '" + name + "' is not offered in the Shop's Packages tab again within 60 s");
    }

    /**
     * Postpaid device cancel from Subscriptions: Cancel button (no switch); dialog texts; Close keeps it; Cancel in
     * the dialog deactivates it at once (API) and the row loses its Cancel button.
     */
    private void cancelDeviceChecked(String device) {
        cancelChecked(device, "If you deactivate your \"" + device + "\", it will be deactivated immediately");
    }

    /**
     * Postpaid cancel from Subscriptions (devices, TeamTV Max, TV Basic): Cancel button (no switch); dialog texts
     * (description checked exactly when given, else it must name the item); Close keeps it; Cancel in the dialog
     * deactivates it at once (API) and the row loses its Cancel button.
     */
    private void cancelChecked(String device, String exactDescription) {
        SubscriptionsPage subs = openSubscriptions();
        SubscriptionsPage.Row row = subs.findRow(device);
        Assert.assertNotNull(row, "'" + device + "' not in Subscriptions");
        Assert.assertTrue(row.hasCancel(), "Postpaid subscription '" + device + "' should have a Cancel button: " + row);
        Assert.assertFalse(row.hasSwitch(), "Postpaid subscription '" + device + "' should have no autorenewal switch: " + row);

        subs.tapCancel(device);
        Assert.assertEquals(subs.cancelDialogTitle(), "Do you want to cancel the service?", "Cancel dialog title");
        String description = subs.cancelDialogDescription();
        log.info("Cancel dialog for '{}': '{}'", device, description);
        if (exactDescription != null) {
            Assert.assertEquals(description, exactDescription, "Cancel dialog text");
        } else {
            Assert.assertTrue(description.contains(device), "Cancel dialog text should name '" + device + "': '" + description + "'");
        }
        Assert.assertEquals(subs.cancelDialogConfirmText(), "Cancel", "Cancel dialog confirm button");
        Assert.assertEquals(subs.cancelDialogCloseText(), "Close", "Cancel dialog close button");

        subs.closeCancelDialog();
        sleep(1500);
        Assert.assertFalse(subs.isCancelDialogShown(), "Close should close the cancel dialog");
        Assert.assertTrue(api.activePurchases().stream().anyMatch(p -> p.title().equals(device)),
                "Close must keep '" + device + "' active");

        subs.tapCancel(device);
        subs.confirmCancel();
        waitForNoActivePurchase(device);
        Assert.assertFalse(openSubscriptions().hasCancelButton(device), "Cancelled '" + device + "' still has a Cancel button in Subscriptions");
    }

    private void waitForDevicesOffered() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30), Duration.ofSeconds(3)).until(d -> !api.devices().isEmpty());
        } catch (org.openqa.selenium.TimeoutException e) {
            Assert.fail("After cancelling, the API still offers no device to subscribe to");
        }
    }

    /** Turns autorenewal off for a 30-day purchase (UI switch), so the test account doesn't renew every 5 minutes. */
    private void stopRenewing(String name) {
        try {
            SubscriptionsPage subs = openSubscriptions();
            if (subs.hasAutorenewToggle(name) && subs.isAutorenewOn(name)) {
                subs.tapAutorenew(name);
                waitForRecurring(name, false);
            }
        } catch (RuntimeException | AssertionError e) {
            log.warn("Could not turn autorenewal off for '{}': {}", name, e.getMessage());
        }
    }

    /** Within 60 s the API's active purchases no longer list this title. */
    private void waitForNoActivePurchase(String title) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(60), Duration.ofSeconds(3))
                    .until(d -> api.activePurchases().stream().noneMatch(p -> p.title().equals(title)));
            log.info("'{}' is no longer an active purchase", title);
        } catch (org.openqa.selenium.TimeoutException e) {
            Assert.fail("'" + title + "' is still an active purchase 60 s after cancelling");
        }
    }

    /**
     * Buys a random Shop channel for 7 or 30 days and checks: the app opens it, the API lists it (30 days: renewing),
     * a prepaid balance drops by the price, Subscriptions shows it (30 days: switch on) and the Shop no longer offers it.
     */
    private String buyChannelFor(int days) {
        String channel = openRandomChannelSheet();
        PurchaseSheet sheet = new PurchaseSheet(driver).waitUntilShown();
        PurchaseSheet.Option option = sheet.choose(days);
        Assert.assertNotNull(option, "Buy Channel sheet for '" + channel + "' has no " + days + "-day option");
        Double balanceBefore = balanceIfPrepaid(option.price());
        log.info("Buying channel '{}': {}", channel, option.text());

        sheet.tapPay();
        sheet.waitUntilClosed(30);
        log.info("After Pay: toast '{}'", sheet.getToastTextNow());

        String opened = waitForOpenedChannel();
        Assert.assertEquals(opened, channel, "After buying, the app should open the bought channel on the Channels page");

        ShopApi.Purchase bought = waitForActivePurchase(channel);
        assertBalanceDropped(balanceBefore, option.price());
        log.info("API purchase: price {}, recurring {}, expires {}", bought.price(), bought.recurring(), time(bought.expiredAt()));
        Assert.assertTrue(samePrice(option.price(), bought.price()), "API price " + bought.price() + " vs paid " + option.text());
        Assert.assertEquals(bought.recurring(), days == 30, days + "-day purchase: API recurring");

        SubscriptionsPage.Row row = openSubscriptions().findRow(channel);
        Assert.assertNotNull(row, "Bought channel '" + channel + "' not in Subscriptions");
        log.info("Subscriptions row: {}", row);
        Assert.assertTrue(samePrice(PurchaseSheet.number(row.price()), option.price()),
                "Subscriptions price '" + row.price() + "' vs paid " + option.text());
        if (days == 30) {
            Assert.assertTrue(row.hasSwitch() && row.switchEnabled(), "30-day channel's row has no usable autorenewal switch");
            Assert.assertTrue(row.switchOn(), "30-day purchase: autorenewal switch should be on in Subscriptions");
        } else {
            Assert.assertFalse(row.switchOn(), "7-day purchase: autorenewal switch should not be on");
        }

        List<String> stillInShop = openShop().allChannelNames();
        Assert.assertFalse(stillInShop.contains(channel), "Bought channel '" + channel + "' is still offered in Shop");
        return channel;
    }

    /**
     * Buys a random package not owned yet that the API prices for this period (7 days: packagePrice.price,
     * 30 days: monthlyPrice) and checks the redirect, API, balance, Subscriptions and that Packages no longer offers it.
     */
    private String buyPackageFor(int days, java.util.function.Consumer<String> onPaid) {
        List<String> owned = api.activePurchases().stream().map(ShopApi.Purchase::title).toList();
        List<ShopApi.ShopPackage> candidates = new ArrayList<>();
        String here = country();
        for (ShopApi.ShopPackage p : api.packages()) {
            if (owned.contains(p.name()) || isSubscriptionPackage(p)) {
                continue;
            }
            // after Pay the app opens the package's first channel: a channel package with no channel in the user's
            // country gives nothing to open or compare, so it isn't picked
            if (!p.isVod() && api.packageChannels(p.id()).stream().noneMatch(c -> c.listedIn(here))) {
                log.info("Not picking package '{}': no channel of it is listed in {}", p.name(), here);
                continue;
            }
            ShopApi.PackagePrice price = api.packagePrice(p);
            Double periodPrice = days == 7 ? price.price() : price.monthlyPrice();
            if (periodPrice != null && periodPrice > 0) {
                candidates.add(p);
            }
        }
        if (candidates.isEmpty()) {
            throw skip("No package that isn't owned has a " + days + "-day price (owned: " + owned + ")");
        }
        ShopApi.ShopPackage pkg = candidates.get(random.nextInt(candidates.size()));

        am.teamtv.pages.PackageDetailsPage details = openShop().openPackage(pkg.name());
        boolean channelPackage = details.hasChannelList();
        PurchaseSheet sheet = details.openBuySheet();
        PurchaseSheet.Option option = sheet.choose(days);
        Assert.assertNotNull(option, "Sheet for '" + pkg.name() + "' has no " + days + "-day option, though the API prices it");
        Double balanceBefore = balanceIfPrepaid(option.price());
        log.info("Buying {} package '{}': {}", channelPackage ? "channel" : "VOD", pkg.name(), option.text());
        sheet.tapPay();
        sheet.waitUntilClosed(30);
        log.info("After Pay: toast '{}'", sheet.getToastTextNow());
        onPaid.accept(pkg.name());

        if (channelPackage) {
            String opened = waitForOpenedChannel();
            String country = country();
            String first = api.packageChannels(pkg.id()).stream().filter(c -> c.listedIn(country))
                    .map(ShopApi.ShopChannel::name).findFirst().orElse(null);
            log.info("After buying '{}' the app opened channel '{}' (package's first channel '{}')", pkg.name(), opened, first);
            Assert.assertEquals(opened, first, "After buying a channel package the app should open its first channel");
        } else {
            String section = waitForVodSection();
            log.info("After buying '{}' the app opened VOD section '{}'", pkg.name(), section);
            Assert.assertEquals(section, "Movies", "After buying a VOD package the app should open VOD > Movies");
        }

        ShopApi.Purchase bought = waitForActivePurchase(pkg.name());
        assertBalanceDropped(balanceBefore, option.price());
        log.info("API purchase: price {}, recurring {}, expires {}", bought.price(), bought.recurring(), time(bought.expiredAt()));
        Assert.assertTrue(samePrice(option.price(), bought.price()), "API price " + bought.price() + " vs paid " + option.text());
        Assert.assertEquals(bought.recurring(), days == 30, days + "-day purchase: API recurring");

        SubscriptionsPage.Row row = openSubscriptions().findRow(pkg.name());
        Assert.assertNotNull(row, "Bought package '" + pkg.name() + "' not in Subscriptions");
        log.info("Subscriptions row: {}", row);

        List<String> packages = openShop().allPackageNames();
        Assert.assertFalse(packages.contains(pkg.name()), "Bought package '" + pkg.name() + "' is still offered in Shop");
        return pkg.name();
    }

    /**
     * Prepaid: the balance now (skips the test when it can't pay the price). Postpaid: null (no balance to check).
     */
    private Double balanceIfPrepaid(double price) {
        ShopApi.PackagePrice account = priceInfo();
        if (!account.isPrepaid()) {
            return null;
        }
        if (account.balance() == null || account.balance() < price) {
            throw skip("Prepaid balance " + account.balance() + " can't pay " + price + "; top up the account");
        }
        return account.balance();
    }

    /** Prepaid: within 30 s the API balance is the old one minus the price. */
    private void assertBalanceDropped(Double before, double price) {
        if (before == null) {
            return;
        }
        double expected = before - price;
        double[] now = {Double.NaN};
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30), Duration.ofSeconds(2)).until(d -> {
                now[0] = priceInfo().balance();
                return Math.abs(now[0] - expected) < 0.001;
            });
            log.info("Balance {} -> {} (price {})", before, now[0], price);
        } catch (org.openqa.selenium.TimeoutException e) {
            Assert.fail("Prepaid balance should drop by " + price + ": was " + before + ", now " + now[0] + ", expected " + expected);
        }
    }

    /** After buying a VOD package the app goes to VOD > Movies: waits for a VOD section and returns its title. */
    private String waitForVodSection() {
        am.teamtv.pages.VodPage vod = new am.teamtv.pages.VodPage(driver);
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(30), Duration.ofMillis(500)).until(d -> {
                try {
                    String title = vod.getSectionTitle();
                    return title.isEmpty() ? null : title;
                } catch (RuntimeException e) {
                    return null;
                }
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            saveShopDump("after-pay-no-vod-section");
            Assert.fail("After Pay the app did not open a VOD section within 30 s (dump: after-pay-no-vod-section)");
            return null;
        }
    }

    /** After Pay the app goes to the Channels page and opens a channel: waits for it and returns its name. */
    private String waitForOpenedChannel() {
        am.teamtv.pages.ChannelDetailsPage details = new am.teamtv.pages.ChannelDetailsPage(driver);
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(30), Duration.ofMillis(500)).until(d -> {
                try {
                    if (!details.isChannelDetailsDisplayed()) {
                        return null;
                    }
                    String name = details.getChannelName().trim();
                    return name.isEmpty() ? null : name;
                } catch (RuntimeException e) {
                    return null;
                }
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            saveShopDump("after-pay-no-channel");
            Assert.fail("After Pay the app did not open a channel on the Channels page within 30 s (dump: after-pay-no-channel)");
            return null;
        }
    }

    /** Waits up to 60 s for the API to list an active purchase with this name. */
    private ShopApi.Purchase waitForActivePurchase(String title) {
        Optional<ShopApi.Purchase>[] found = new Optional[]{Optional.empty()};
        try {
            new WebDriverWait(driver, Duration.ofSeconds(60), Duration.ofSeconds(3)).until(d -> {
                found[0] = api.activePurchases().stream().filter(p -> p.title().equals(title)).findFirst();
                return found[0].isPresent();
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            Assert.fail("After Pay, the API has no active purchase '" + title + "' within 60 s");
        }
        return found[0].get();
    }

    private void waitForRecurring(String title, boolean expected) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(30), Duration.ofSeconds(2)).until(d -> api.activePurchases().stream()
                    .anyMatch(p -> p.title().equals(title) && p.recurring() == expected));
        } catch (org.openqa.selenium.TimeoutException e) {
            Assert.fail("API recurring for '" + title + "' did not become " + expected + " within 30 s");
        }
    }

    static String time(long epochMs) {
        return new SimpleDateFormat("dd.MM HH:mm:ss").format(new Date(epochMs));
    }


    /** After subscribing to TeamTV Max / TV Basic the app shows "You have subscribed to the package" with "Start watching". */
    private void closeSubscribedDialog() {
        By ok = AppiumBy.id(ID + "actionOk");
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end && driver.findElements(ok).isEmpty()) {
            sleep(500);
        }
        if (driver.findElements(ok).isEmpty()) {
            log.info("No 'You have subscribed' dialog after Pay");
            return;
        }
        String title = textOrEmpty(AppiumBy.id(ID + "titleTV"));
        log.info("After Pay dialog: '{}' / '{}', button '{}'", title, textOrEmpty(AppiumBy.id(ID + "description")),
                textOrEmpty(ok));
        Assert.assertEquals(title, "You have subscribed to the package", "Dialog after subscribing");
        driver.findElement(ok).click();
        sleep(2000);
    }

    private String textOrEmpty(By by) {
        List<org.openqa.selenium.WebElement> e = driver.findElements(by);
        return e.isEmpty() ? "" : e.get(0).getText();
    }

}
