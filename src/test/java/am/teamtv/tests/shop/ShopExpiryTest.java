package am.teamtv.tests.shop;

import am.teamtv.api.ShopApi;
import am.teamtv.pages.SubscriptionsPage;
import am.teamtv.pages.components.PurchaseSheet;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Optional;

/**
 * SUB-005, SUB-005b, SHOP-011c, SUB-006 (slow: up to ~20 min). SHOP-011c: on dev/prelive a purchase lasts 5 minutes; after it expires the package is offered in Shop again.
 * Runs after the purchase classes (its own &lt;test&gt;, as it waits several minutes) on the account that bought last,
 * and checks the package SHOP-011 bought.
 */
public class ShopExpiryTest extends BaseShopTest {

    private static final long MAX_WAIT_MS = 7 * 60_000L;

    /** The account that bought the package last (set by the purchase classes before this class signs in). */
    @Override
    protected String accountKey() {
        String key = ShopPurchaseCases.boughtPackageAccount;
        return key != null ? key : "shop";
    }

    /** Something bought for 30 days with autorenewal on, waiting to renew. */
    private record Renewing(String name, ShopApi.Purchase first, int rowsBefore) {}

    private Renewing channelRenewing;
    private Renewing packageRenewing;
    /** Prepaid balance after both renewing purchases were bought (null for postpaid). */
    private Double balanceBeforeRenewal;

    @Test(priority = 1, description = "SUB-005 (start): buy a channel for 30 days with autorenewal on, to see it renew")
    public void startRenewingChannel() {
        String channel = openRandomChannelSheet();
        PurchaseSheet sheet = new PurchaseSheet(driver).waitUntilShown();
        PurchaseSheet.Option option = sheet.choose(30);
        Assert.assertNotNull(option, "No 30-day option for '" + channel + "'");
        ShopApi.PackagePrice account = priceInfo();
        if (account.isPrepaid() && (account.balance() == null || account.balance() < 2 * option.price())) {
            throw skip("Prepaid balance " + account.balance() + " can't pay " + option.price() + " twice");
        }
        sheet.tapPay();
        sheet.waitUntilClosed(30);
        channelRenewing = startedRenewing(channel, account);
    }

    @Test(priority = 1, description = "SUB-005b (start): buy the cheapest channel package for 30 days with autorenewal on, "
            + "to see it renew")
    public void startRenewingPackage() {
        ShopApi.PackagePrice account = priceInfo();
        List<String> owned = api.activePurchases().stream().map(ShopApi.Purchase::title).toList();
        ShopApi.ShopPackage pkg = null;
        double cheapest = Double.MAX_VALUE;
        for (ShopApi.ShopPackage p : api.packages()) {
            String n = p.name().toLowerCase();
            if (p.isVod() || owned.contains(p.name()) || n.contains("teamtv max") || n.contains("tv basic")) {
                continue; // channel packages only; TeamTV Max / TV Basic are SHOP-016
            }
            Double monthly = api.packagePrice(p).monthlyPrice();
            if (monthly != null && monthly > 0 && monthly < cheapest) {
                cheapest = monthly;
                pkg = p;
            }
        }
        if (pkg == null) {
            throw skip("No channel package that isn't owned has a 30-day price (owned: " + owned + ")");
        }
        if (account.isPrepaid() && (account.balance() == null || account.balance() < 2 * cheapest)) {
            throw skip("Prepaid balance " + account.balance() + " can't pay " + cheapest + " twice");
        }
        PurchaseSheet sheet = openShop().openPackage(pkg.name()).openBuySheet();
        PurchaseSheet.Option option = sheet.choose(30);
        Assert.assertNotNull(option, "No 30-day option for package '" + pkg.name() + "'");
        log.info("Buying package '{}' for renewal: {}", pkg.name(), option.text());
        sheet.tapPay();
        sheet.waitUntilClosed(30);
        sleep(3_000); // the app opens the package's first channel
        packageRenewing = startedRenewing(pkg.name(), account);
    }

    /** Waits for the new 30-day purchase, checks it renews, and notes its rows and the balance before any renewal. */
    private Renewing startedRenewing(String name, ShopApi.PackagePrice account) {
        ShopApi.Purchase first = null;
        long deadline = System.currentTimeMillis() + 60_000;
        while (first == null && System.currentTimeMillis() < deadline) {
            first = api.activePurchases().stream().filter(p -> p.title().equals(name)).findFirst().orElse(null);
            sleep(3_000);
        }
        Assert.assertNotNull(first, "No active purchase of '" + name + "' after Pay");
        Renewing r = new Renewing(name, first, countRows(name));
        if (!first.recurring()) {
            stopRenewing(name);
            Assert.fail("30-day purchase of '" + name + "' is not renewing");
        }
        balanceBeforeRenewal = account.isPrepaid() ? priceInfo().balance() : null;
        log.info("Bought '{}' for 30 days (expires {}), {} row(s) in Subscriptions; waiting for it to renew",
                name, ShopPurchaseCases.time(first.expiredAt()), r.rowsBefore());
        return r;
    }

    @Test(priority = 2, description = "SHOP-011c: A bought package is back in the Shop's Packages tab after its purchase expires (5 min on DEV)")
    public void packageBackAfterExpiry() {
        String name = ShopPurchaseCases.boughtPackage;
        if (name == null) {
            throw skip("SHOP-011a bought no package in this run");
        }
        Optional<ShopApi.Purchase> purchase = api.activePurchases().stream().filter(p -> p.title().equals(name)).findFirst();
        long until = purchase.map(ShopApi.Purchase::expiredAt).orElse(System.currentTimeMillis()) + 30_000;
        long wait = until - System.currentTimeMillis();
        if (wait > MAX_WAIT_MS) {
            throw skip("Purchase of '" + name + "' expires " + ShopPurchaseCases.time(until) + ", more than 7 minutes away");
        }
        log.info("Waiting {} s for '{}' to expire ({})", Math.max(wait, 0) / 1000, name, ShopPurchaseCases.time(until));
        while (System.currentTimeMillis() < until) {
            sleep(Math.min(30_000, until - System.currentTimeMillis()));
            driver.getPageSource(); // keeps the Appium session from timing out
        }

        // A server job drops expired purchases from the active list every 5-10 minutes, so wait up to 11 more
        // minutes and log how long it took.
        long dropDeadline = System.currentTimeMillis() + 11 * 60_000L;
        while (api.activePurchases().stream().anyMatch(p -> p.title().equals(name))) {
            if (System.currentTimeMillis() > dropDeadline) {
                Assert.fail("API still lists '" + name + "' as active 3.5 minutes after it expired ("
                        + ShopPurchaseCases.time(until - 30_000) + ")");
            }
            sleep(10_000);
            driver.getPageSource();
        }
        log.info("API dropped '{}' from active purchases {} s after expiredAt", name,
                (System.currentTimeMillis() - (until - 30_000)) / 1000);
        List<String> packages = openShop().allPackageNames();
        Assert.assertTrue(packages.contains(name), "Expired package '" + name + "' is not back in Shop: " + packages);
    }

    @Test(priority = 3, dependsOnMethods = "startRenewingChannel",
            description = "SUB-005: A channel bought for 30 days with autorenewal on renews when it ends: a new active purchase, "
                    + "a new row in Subscriptions (switch on), and a prepaid balance drops again (autorenewal turned off afterwards)")
    public void renewalAddsRow() {
        checkRenewal(channelRenewing);
    }

    @Test(priority = 3, dependsOnMethods = "startRenewingPackage",
            description = "SUB-005b: A channel package bought for 30 days with autorenewal on renews when it ends: a new active "
                    + "purchase, a new row in Subscriptions (switch on), and a prepaid balance drops again (autorenewal turned off afterwards)")
    public void packageRenewalAddsRow() {
        checkRenewal(packageRenewing);
    }

    private void checkRenewal(Renewing r) {
        long deadline = r.first().expiredAt() + 11 * 60_000L;
        ShopApi.Purchase renewal = null;
        while (renewal == null) {
            renewal = renewalOf(r);
            if (renewal == null) {
                if (System.currentTimeMillis() > deadline) {
                    stopRenewing(r.name());
                    Assert.fail("'" + r.name() + "' did not renew within 11 minutes after it ended ("
                            + ShopPurchaseCases.time(r.first().expiredAt()) + ")");
                }
                sleep(15_000);
                driver.getPageSource();
            }
        }
        log.info("'{}' renewed {} s after it ended: new purchase {} - {}", r.name(),
                (renewal.purchasedAt() - r.first().expiredAt()) / 1000,
                ShopPurchaseCases.time(renewal.purchasedAt()), ShopPurchaseCases.time(renewal.expiredAt()));
        try {
            Assert.assertTrue(renewal.recurring(), "The renewed purchase should keep renewing");
            Assert.assertTrue(samePrice(renewal.price(), r.first().price()),
                    "Renewal price " + renewal.price() + " vs first " + r.first().price());
            if (balanceBeforeRenewal != null) {
                // the channel and the package may both have renewed by now: expect both renewals taken off
                double taken = 0;
                for (Renewing x : new Renewing[]{channelRenewing, packageRenewing}) {
                    ShopApi.Purchase got = x == null ? null : renewalOf(x);
                    taken += got == null ? 0 : got.price();
                }
                Double now = priceInfo().balance();
                Assert.assertTrue(now != null && Math.abs(now - (balanceBeforeRenewal - taken)) < 0.001,
                        "Prepaid balance should drop by the renewals (" + taken + "): " + balanceBeforeRenewal + " -> " + now);
            }
            int rowsNow = countRows(r.name());
            Assert.assertEquals(rowsNow, r.rowsBefore() + 1, "A renewal should add a new row for '" + r.name() + "' in Subscriptions");
            SubscriptionsPage.Row newest = openSubscriptions().findRow(r.name());
            Assert.assertTrue(newest != null && newest.switchEnabled() && newest.switchOn(),
                    "The renewed row of '" + r.name() + "' should have its switch on: " + newest);
        } finally {
            stopRenewing(r.name());
        }
    }

    /** The purchase that renewed r (bought after r's first purchase), or null. */
    private ShopApi.Purchase renewalOf(Renewing r) {
        return api.purchaseHistory().stream()
                .filter(p -> p.title().equals(r.name()) && p.purchasedAt() > r.first().purchasedAt())
                .findFirst().orElse(null);
    }

    @Test(priority = 4, description = "SUB-006: A channel with autorenewal turned off (SHOP-013) does not renew and is back in the Shop")
    public void offChannelBackInShop() {
        String channel = ShopPurchaseCases.offChannel;
        if (channel == null || !accountKey().equals(ShopPurchaseCases.offChannelAccount)) {
            throw skip("SHOP-013 left no channel off on this account (" + accountKey() + ") in this run");
        }
        long deadline = System.currentTimeMillis() + 11 * 60_000L;
        while (api.activePurchases().stream().anyMatch(p -> p.title().equals(channel))) {
            if (System.currentTimeMillis() > deadline) {
                Assert.fail("'" + channel + "' (autorenewal off) is still active");
            }
            sleep(15_000);
            driver.getPageSource();
        }
        long purchases = api.purchaseHistory().stream().filter(p -> p.title().equals(channel)
                && p.purchasedAt() > System.currentTimeMillis() - 30 * 60_000L).count();
        Assert.assertEquals(purchases, 1, "'" + channel + "' had autorenewal off, so it should not have renewed");
        Assert.assertTrue(openShop().allChannelNames().contains(channel),
                "'" + channel + "' ended (autorenewal off) but is not back in the Shop's Channels tab");
    }

    private int countRows(String title) {
        return (int) openSubscriptions().allRows().stream().filter(r -> r.title().equals(title)).count();
    }

    /** Turns autorenewal off for what this class bought (switch of its newest row). */
    private void stopRenewing(String name) {
        try {
            SubscriptionsPage subs = openSubscriptions();
            if (subs.hasAutorenewToggle(name) && subs.isAutorenewOn(name)) {
                subs.tapAutorenew(name);
            }
        } catch (RuntimeException | AssertionError e) {
            log.warn("Could not turn autorenewal off for '{}': {}", name, e.getMessage());
        }
    }

}
