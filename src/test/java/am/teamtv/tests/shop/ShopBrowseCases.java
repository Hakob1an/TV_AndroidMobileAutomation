package am.teamtv.tests.shop;

import am.teamtv.api.ShopApi;
import am.teamtv.pages.PackageDetailsPage;
import am.teamtv.pages.ShopPage;
import am.teamtv.pages.components.PurchaseSheet;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * SHOP-001 ... SHOP-010: Shop lists and Buy sheets. Run once per account type (one small subclass per account); what
 * is expected follows the account: balance row and funds toast for prepaid, devices and ONLY_FIXED channels for FIXED.
 * Nothing gets bought: Pay is only tapped where the balance is too low.
 *
 * The Tariffs tab (guests and EXTERNAL users) is left out on purpose: its logic is going to change.
 */
public abstract class ShopBrowseCases extends BaseShopTest {

    private static final String DEVICES_EMPTY = "There are no devices available for purchase";

    private final Random random = new Random();

    @Test(priority = 1, description = "SHOP-001: Shop opens on Channels; tabs Channels, Packages, Devices; no Tariffs for TELECOM users")
    public void shopTabs() {
        ShopPage shop = openShop();
        List<String> tabs = shop.tabNames();
        log.info("Account tariff {}, subscriberType {}; tabs shown {}", tariff(), subscriberType(), tabs);

        Assert.assertEquals(tabs, List.of("Channels", "Packages", "Devices"), "Shop tabs for a TELECOM user");
        Assert.assertFalse(shop.hasTab("Tariffs"), "Tariffs tab shown for a TELECOM user (only guests/EXTERNAL)");
        Assert.assertTrue(shop.isTabSelected("Channels"), "Shop did not open on the Channels tab");
    }

    @Test(priority = 2, description = "SHOP-002: Channels tab lists every Shop channel of the API, in its order")
    public void channelsMatchApi() {
        List<String> expected = distinct(api.channels().stream().map(ShopApi.ShopChannel::name).toList());
        List<String> shown = openShop().allChannelNames();
        log.info("Channels: API {}, screen {}", expected.size(), shown.size());

        assertSameList("Shop channels", shown, expected);
    }

    @Test(priority = 3, description = "SHOP-003: Packages tab lists every package of the API (All-in-one included), in its order")
    public void packagesMatchApi() {
        List<String> expected = api.packages().stream().map(ShopApi.ShopPackage::name).toList();
        List<String> shown = openShop().allPackageNames();
        log.info("Packages: API {}, screen {}", expected, shown);

        assertSameList("Shop packages", shown, expected);
    }

    @Test(priority = 4, description = "SHOP-004: Devices tab lists the API's devices (FIXED users) or shows the empty message (MOBILE users)")
    public void devicesTab() {
        List<ShopApi.ShopDevice> devices = api.devices();
        ShopPage shop = openShop();
        log.info("API devices for subscriberType {}: {}", subscriberType(), devices.stream().map(ShopApi.ShopDevice::name).toList());

        if (devices.isEmpty()) {
            Assert.assertEquals(shop.devicesEmptyMessage(), DEVICES_EMPTY, "Devices empty message");
        } else {
            List<String> texts = shop.deviceTexts();
            for (ShopApi.ShopDevice d : devices) {
                Assert.assertTrue(texts.contains(d.name()), "Device '" + d.name() + "' missing; Devices tab shows " + texts);
            }
        }
    }

    @Test(priority = 5, description = "SHOP-005: Buy Channel sheet shows the channel, phone, balance (prepaid only) and the 7 and 30 day options")
    public void buyChannelSheet() {
        String channel = openRandomChannelSheet();
        PurchaseSheet sheet = new PurchaseSheet(driver).waitUntilShown();
        ShopApi.PackagePrice account = priceInfo();
        log.info("Opened '{}'; account plan {}, balance {}", channel, account.plan(), account.balance());

        Assert.assertEquals(sheet.title(), "Buy Channel", "Sheet title");
        Assert.assertEquals(sheet.content(), channel, "Channel on the sheet");
        assertPhone(sheet.phone());
        assertBalanceRow(sheet, account);

        PurchaseSheet.Option first = sheet.firstOption();
        PurchaseSheet.Option second = sheet.secondOption();
        log.info("Options: '{}', '{}' {}", first.text(), second.text(), sheet.secondOptionNote());
        Assert.assertEquals(first.days(), 7, "First option period: " + first.text());
        Assert.assertEquals(second.days(), 30, "Second option period: " + second.text());
        Assert.assertTrue(first.price() > 0 && second.price() > 0, "Prices must be above 0: " + first.text() + ", " + second.text());
        Assert.assertEquals(sheet.secondOptionNote(), "(with autorenewal)", "30-day option note");
    }

    @Test(priority = 6, description = "SHOP-006: Only one option is chosen at a time; Back closes the sheet and buys nothing")
    public void chooseOptionAndClose() {
        int before = api.purchaseHistory().size();
        String channel = openRandomChannelSheet();
        PurchaseSheet sheet = new PurchaseSheet(driver).waitUntilShown();

        sheet.chooseFirst();
        boolean firstOnly = sheet.isFirstChosen() && !sheet.isSecondChosen();
        sheet.chooseSecond();
        boolean secondOnly = sheet.isSecondChosen() && !sheet.isFirstChosen();
        if (!firstOnly || !secondOnly) {
            saveShopDump("SHOP-006-options");
        }
        Assert.assertTrue(firstOnly, "After choosing 7 days, only 7 days should be chosen (dump: SHOP-006-options)");
        Assert.assertTrue(secondOnly, "After choosing 30 days, only 30 days should be chosen");

        sheet.closeWithBack();
        Assert.assertFalse(sheet.isShownNow(), "Back did not close the sheet");
        Assert.assertEquals(api.purchaseHistory().size(), before, "Closing the Buy sheet must not buy anything");
    }

    @Test(priority = 6, description = "SHOP-006b: Swiping the Buy sheet down closes it and buys nothing (tapping outside does not close it)")
    public void swipeDownClosesSheet() {
        int before = api.purchaseHistory().size();
        openRandomChannelSheet();
        PurchaseSheet sheet = new PurchaseSheet(driver).waitUntilShown();
        boolean closed = sheet.swipeDown();
        if (!closed) {
            saveShopDump("SHOP-006b-after-swipe");
        }
        Assert.assertTrue(closed, "Swiping down did not close the Buy Channel sheet (dump: SHOP-006b-after-swipe)");
        Assert.assertEquals(api.purchaseHistory().size(), before, "Swiping the sheet away must not buy anything");
    }

    @Test(priority = 7, description = "SHOP-007: Pay with too little balance (prepaid) shows the funds toast and buys nothing")
    public void payWithoutFundsShowsToast() {
        ShopApi.PackagePrice account = priceInfo();
        if (!account.isPrepaid()) {
            throw skip("Account is " + account.plan() + ": postpaid has no balance check");
        }
        int before = api.purchaseHistory().size();
        openRandomChannelSheet();
        PurchaseSheet sheet = new PurchaseSheet(driver).waitUntilShown();
        PurchaseSheet.Option first = sheet.chooseCheapestShown();
        if (account.balance() != null && account.balance() >= first.price()) {
            throw skip("Balance " + account.balance() + " covers " + first.text() + "; needs a prepaid account with less");
        }

        sheet.chooseFirst();
        sheet.tapPay();
        Assert.assertTrue(sheet.waitForToast(NOT_ENOUGH_FUNDS),
                "Expected toast '" + NOT_ENOUGH_FUNDS + "', got '" + sheet.getToastTextNow() + "'");
        Assert.assertEquals(api.purchaseHistory().size(), before, "Nothing may be bought without funds");
    }

    @Test(priority = 9, description = "SHOP-009: Package details match the API: name, channel count for the country, channels; tapping a channel does nothing")
    public void packageDetails() {
        List<ShopApi.ShopPackage> packages = channelPackages();
        // Skip the CMS's empty test packages (e.g. 'tetsinggggg': no channels, no description) when real ones exist.
        List<ShopApi.ShopPackage> real = packages.stream().filter(p -> !api.packageChannels(p.id()).isEmpty()).toList();
        if (!real.isEmpty() && real.size() < packages.size()) {
            log.info("Not picking packages without channels: {}", packages.stream()
                    .filter(p -> !real.contains(p)).map(ShopApi.ShopPackage::name).toList());
            packages = real;
        }
        ShopApi.ShopPackage pkg = packages.get(random.nextInt(packages.size()));
        List<ShopApi.ShopChannel> all = api.packageChannels(pkg.id());
        String country = country();
        // the count message counts channels by country only: ONLY_FIXED is not a country, so those never count
        List<ShopApi.ShopChannel> availableChannels = all.stream().filter(c -> c.availableIn(country)).toList();
        // a package can hold two streams with the same name (Movies: Киномикс twice): count channels, compare names
        // the channel list shows every channel of the package (other countries' and ONLY_FIXED too);
        // only the count message is by country
        List<String> available = distinct(all.stream().map(ShopApi.ShopChannel::name).toList());
        log.info("Package '{}' (id {}): {} channels, {} available in {}", pkg.name(), pkg.id(), all.size(),
                availableChannels.size(), country);

        PackageDetailsPage details = openShop().openPackage(pkg.name());
        Assert.assertEquals(details.getPackageName().trim(), pkg.name(), "Package name on details");
        // The description comes from the CMS (packageDescription); some packages have none (e.g. Sport on dev).
        String shownDescription = details.description();
        log.info("Description: API {} characters, app {} characters", pkg.description().length(), shownDescription.length());
        if (!pkg.description().isEmpty()) {
            Assert.assertFalse(shownDescription.isEmpty(), "The API has a description for '" + pkg.name() + "' but the app shows none");
        }

        if (!details.hasChannelList()) {
            // subscription package (e.g. TeamTV Max mobile): "Subscribe" and a price line, no channel list
            ShopApi.PackagePrice price = api.packagePrice(pkg);
            String line = details.priceLine();
            log.info("'{}' is a subscription package: button '{}', price line '{}', API monthlyPrice {}",
                    pkg.name(), details.buyButtonText(), line, price.monthlyPrice());
            Assert.assertFalse(line.isEmpty(), "Subscription package without a price line");
            Assert.assertTrue(samePrice(PurchaseSheet.number(line), price.monthlyPrice()),
                    "Price line '" + line + "' vs API monthlyPrice " + price.monthlyPrice());
            Assert.assertTrue(line.contains("30 days"), "Price line should say '30 days': '" + line + "'");
            return;
        }

        // The count message only shows when some of the package's channels are not available in the country.
        int count = details.availableChannelCount();
        if (availableChannels.size() < all.size()) {
            Assert.assertEquals(count, availableChannels.size(),
                    "'" + details.countMessage() + "' vs channels of the package available in " + country);
        } else {
            log.info("All {} channels available in {}: count message {}", all.size(), country,
                    count < 0 ? "hidden" : "'" + details.countMessage() + "'");
            Assert.assertTrue(count < 0 || count == all.size(), "Count message '" + details.countMessage() + "' vs " + all.size());
        }

        Set<String> shown = new LinkedHashSet<>(details.channelNames().stream().map(String::trim).toList());
        Set<String> expected = new LinkedHashSet<>(available.stream().map(String::trim).toList());
        Set<String> extra = new LinkedHashSet<>(shown);
        extra.removeAll(expected);
        Set<String> missing = new LinkedHashSet<>(expected);
        missing.removeAll(shown);
        Assert.assertTrue(extra.isEmpty() && missing.isEmpty(), "Channels on package details vs packageChannels/" + pkg.id()
                + ": shown but not expected " + extra + "; expected but not shown " + missing);

        String tapped = details.tapFirstVisibleChannel();
        sleep(1_500);
        Assert.assertTrue(details.isShowing(pkg.name()), "Tapping channel '" + tapped + "' left the package details");
        Assert.assertFalse(new PurchaseSheet(driver).isShownNow(), "Tapping channel '" + tapped + "' opened a Buy sheet");
    }

    @Test(priority = 10, description = "SHOP-010: Buy Package sheet shows the package and packagePrice's prices; with too little balance Pay shows the funds toast")
    public void buyPackageSheet() {
        List<ShopApi.ShopPackage> packages = channelPackages();
        ShopApi.ShopPackage pkg = packages.get(random.nextInt(packages.size()));
        ShopApi.PackagePrice price = api.packagePrice(pkg);
        log.info("Package '{}' (id {}): price {}, monthly {}, plan {}, balance {}",
                pkg.name(), pkg.id(), price.price(), price.monthlyPrice(), price.plan(), price.balance());
        int before = api.purchaseHistory().size();

        PurchaseSheet sheet = openShop().openPackage(pkg.name()).openBuySheet();
        Assert.assertEquals(sheet.content(), pkg.name(), "Package on the sheet");
        assertPhone(sheet.phone());
        assertBalanceRow(sheet, price);
        // 7 days = packagePrice.price, 30 days = monthlyPrice; a package with price 0 has only the 30-day option
        PurchaseSheet.Option week = sheet.optionFor(7);
        PurchaseSheet.Option month = sheet.optionFor(30);
        log.info("Sheet options: 7 days {}, 30 days {}", week, month);
        if (price.price() != null && price.price() > 0) {
            Assert.assertNotNull(week, "API has a 7-day price " + price.price() + " but the sheet has no 7-day option");
            Assert.assertTrue(samePrice(week.price(), price.price()), "7-day price '" + week.text() + "' vs API price " + price.price());
        }
        if (price.monthlyPrice() != null && price.monthlyPrice() > 0) {
            Assert.assertNotNull(month, "API has a 30-day price " + price.monthlyPrice() + " but the sheet has no 30-day option");
            Assert.assertTrue(samePrice(month.price(), price.monthlyPrice()),
                    "30-day price '" + month.text() + "' vs API monthlyPrice " + price.monthlyPrice());
        }
        PurchaseSheet.Option first = sheet.chooseCheapestShown();

        if (price.isPrepaid() && price.balance() != null && price.balance() < first.price()) {
            sheet.tapPay();
            Assert.assertTrue(sheet.waitForToast(NOT_ENOUGH_FUNDS),
                    "Expected toast '" + NOT_ENOUGH_FUNDS + "', got '" + sheet.getToastTextNow() + "'");
            Assert.assertEquals(api.purchaseHistory().size(), before, "Nothing may be bought without funds");
        } else {
            log.info("Funds toast not checked: plan {}, balance {}", price.plan(), price.balance());
        }
    }

    //==================== helpers ====================

    /** Balance row only for prepaid, showing the API balance. */
    private void assertBalanceRow(PurchaseSheet sheet, ShopApi.PackagePrice account) {
        if (account.isPrepaid()) {
            Assert.assertTrue(sheet.isBalanceShown(), "Prepaid account: the sheet must show the balance");
            Assert.assertTrue(samePrice(sheet.balance(), account.balance()),
                    "Balance on the sheet " + sheet.balance() + " vs API " + account.balance());
        } else {
            Assert.assertFalse(sheet.isBalanceShown(), "Postpaid account: the sheet must not show a balance");
        }
    }

    /** The sheet's phone ends with the account's number (format differs: +374 / 0 prefix, spaces). */
    private void assertPhone(String shown) {
        String digits = shown.replaceAll("\\D", "");
        String account = accountUsername().replaceAll("\\D", "");
        String tail = account.substring(Math.max(0, account.length() - 8));
        Assert.assertTrue(digits.endsWith(tail), "Phone on the sheet is not the account's number (last 8 digits differ)");
    }

    private void assertSameList(String what, List<String> shown, List<String> expected) {
        List<String> missing = new ArrayList<>(expected);
        missing.removeAll(shown);
        List<String> extra = new ArrayList<>(shown);
        extra.removeAll(expected);
        Assert.assertTrue(missing.isEmpty() && extra.isEmpty(),
                what + ": missing on screen " + missing + ", not in API " + extra);
        Assert.assertEquals(shown, expected, what + ": same items, different order");
    }

    private static List<String> distinct(List<String> names) {
        Set<String> set = new LinkedHashSet<>(names);
        return new ArrayList<>(set);
    }

}
