package am.teamtv.tests.shop;

import am.teamtv.api.ShopApi;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Optional;

/**
 * SHOP-011c: on dev/prelive a purchase lasts 5 minutes; after it expires the package is offered in Shop again.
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

    @Test(description = "SHOP-011c: A bought package is back in the Shop's Packages tab after its purchase expires (5 min on prelive)")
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

}
