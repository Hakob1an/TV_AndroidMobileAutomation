package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ShopPage extends BasePage {

    private final By shopTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By tariffsTab =
            AppiumBy.accessibilityId("Tariffs");

    private final By tariffList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_packages_RV");

    private final By tariffCards =
            AppiumBy.id("tv.mediastage.beetv:id/packageLayout");

    private final By tariffNames =
            AppiumBy.id("tv.mediastage.beetv:id/packageTitleTV");
    private final By channelsTab =
            AppiumBy.accessibilityId("Channels");

    private final By channelList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_channels_RV");

    private final By channelLogos =
            AppiumBy.id("tv.mediastage.beetv:id/shopChannelLogoIV");

    private final By channelNames =
            AppiumBy.id("tv.mediastage.beetv:id/shopChannelTitleTV");
    private final By packagesTab =
            AppiumBy.accessibilityId("Packages");

    private final By packagesList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_packages_RV");


    public ShopPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isShopDisplayed() {
        return isDisplayed(shopTitle)
                && "Shop".equals(getText(shopTitle));
    }

    public void openTariffs() {
        WebElement tab = waitForVisible(tariffsTab);

        if (!tab.isSelected()) {
            tab.click();
        }

        waitForVisible(tariffList);
    }

    public boolean isTariffsDisplayed() {
        return isDisplayed(tariffList)
                && waitForVisible(tariffsTab).isSelected();
    }

    public int getVisibleTariffCount() {
        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        tariffCards, 0
                )
        );

        return driver.findElements(tariffCards).size();
    }


    public TariffDetailsPage openFirstAvailableTariff() {
        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        tariffCards, 0
                )
        );

        List<WebElement> tariffs =
                driver.findElements(tariffCards);

        for (WebElement tariff : tariffs) {

            if (tariff.isDisplayed() && tariff.isEnabled()) {

                tariff.click();

                return new TariffDetailsPage(driver);
            }
        }

        throw new IllegalStateException(
                "No available tariff found"
        );
    }

    public void openChannels() {
        WebElement tab = waitForVisible(channelsTab);

        if (!tab.isSelected()) {
            tab.click();
        }

        waitForVisible(channelList);
    }

    public boolean isChannelsDisplayed() {
        return isDisplayed(channelList)
                && waitForVisible(channelsTab).isSelected();
    }

    public int getVisibleChannelCount() {

        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        channelLogos, 0
                )
        );

        return driver.findElements(channelLogos).size();
    }

    /**
     * Taps a random channel fully shown in the Channels tab and returns its name. Picks whole list items (logo and
     * name in the same item), so the name always belongs to the tapped channel: a half-shown row at the bottom can
     * show logos without names, so logos and names can't be paired by position.
     */
    public String openRandomAvailableChannel() {
        By items = AppiumBy.xpath("//*[@resource-id='tv.mediastage.beetv:id/shop_channels_RV']/*"
                + "[.//*[@resource-id='tv.mediastage.beetv:id/shopChannelTitleTV' and string-length(normalize-space(@text))>0]]");
        By openedSheet = AppiumBy.id("tv.mediastage.beetv:id/design_bottom_sheet");
        int[] staleRetries = {0};
        String[] tapped = {null};
        return new WebDriverWait(driver, Duration.ofSeconds(20))
                .withMessage("No available channel could be opened in Shop")
                .until(d -> {
            // A channel was already tapped and its sheet is up: never tap again. (A tap that went through but
            // came back as a stale element used to be retried on a row behind the sheet, which closed it.)
            if (tapped[0] != null && !d.findElements(openedSheet).isEmpty()) {
                return tapped[0];
            }
            try {
                List<WebElement> found = new ArrayList<>(d.findElements(items));
                Collections.shuffle(found);
                for (WebElement item : found) {
                    if (!item.isDisplayed() || !item.isEnabled()) {
                        continue;
                    }
                    String name = item.findElement(channelNames).getText().trim();
                    WebElement logo = item.findElements(channelLogos).stream().findFirst().orElse(item);
                    tapped[0] = name;
                    logo.click();
                    return name;
                }
                return null;
            } catch (StaleElementReferenceException e) {
                if (++staleRetries[0] > 3) {
                    throw e;
                }
                return null;
            }
        });
    }

    /** "There are no channels available for purchase" shown in the Channels tab (no wait). */
    public boolean isNoChannelsMessageShown() {
        return !driver.findElements(AppiumBy.xpath("//*[@resource-id='tv.mediastage.beetv:id/emptyLayout']"
                + "//*[@text='There are no channels available for purchase']")).isEmpty();
    }

    public boolean isGooglePlayPaymentToastDisplayed() {

        By toastText = AppiumBy.id(
                "tv.mediastage.beetv:id/toastTV"
        );

        try {
            WebElement toast = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(toastText)
            );

            return toast.getText().trim().equals(
                    "Payment through Google Play is unavailable for this device"
            );

        } catch (TimeoutException e) {
            return false;
        }
    }

    public void openPackages() {
        WebElement tab = waitForVisible(packagesTab);

        if (!tab.isSelected()) {
            tab.click();
        }

        waitForVisible(packagesList);
    }

    public boolean isPackagesDisplayed() {
        return isDisplayed(packagesList)
                && waitForVisible(packagesTab).isSelected();
    }

    public PackageDetailsPage openFirstAvailablePackage() {
        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        tariffCards, 0
                )
        );

        for (WebElement card : driver.findElements(tariffCards)) {
            if (card.isDisplayed() && card.isEnabled()) {
                card.click();
                return new PackageDetailsPage(driver);
            }
        }

        throw new IllegalStateException(
                "No available package found in Shop"
        );
    }


    public boolean isVisibleNow() {
        return isVisibleNow(tariffsTab) && isVisibleNow(channelsTab);
    }

    //==================== SIGNED-IN SHOP (Shop tests) ====================

    private static final String ID = "tv.mediastage.beetv:id/";

    private final By devicesTab = AppiumBy.accessibilityId("Devices");
    private final By devicesList = AppiumBy.id(ID + "devices_RV");
    private final By devicesEmptyMessage = AppiumBy.id(ID + "emptyMyListTextView");
    private final By deviceTexts = AppiumBy.xpath("//*[@resource-id='" + ID + "devices_RV']//android.widget.TextView");
    private final By tabsContainer = AppiumBy.id(ID + "tabContainer");

    /** Tab names in the order shown (content descriptions of the tab strip's tabs). */
    public List<String> tabNames() {
        waitForVisible(tabsContainer);
        List<String> names = new ArrayList<>();
        for (WebElement t : driver.findElements(AppiumBy.xpath(
                "//*[@resource-id='" + ID + "tabContainer']//*[@content-desc!='']"))) {
            String d = t.getAttribute("content-desc");
            if (d != null && !d.isBlank() && !names.contains(d.trim())) {
                names.add(d.trim());
            }
        }
        return names;
    }

    public boolean isTabSelected(String name) {
        return waitForVisible(AppiumBy.accessibilityId(name)).isSelected();
    }

    public boolean hasTab(String name) {
        return !driver.findElements(AppiumBy.accessibilityId(name)).isEmpty();
    }

    /** Every channel name in the Channels tab, top to bottom. */
    public List<String> allChannelNames() {
        openChannels();
        return collectTexts(channelList, channelNames);
    }

    /** Every package name in the Packages tab, top to bottom. */
    public List<String> allPackageNames() {
        openPackages();
        return collectTexts(packagesList, tariffNames);
    }

    /** Scrolls the Channels tab to the channel and taps its logo; returns the Buy sheet. */
    public am.teamtv.pages.components.PurchaseSheet openChannel(String name) {
        openChannels();
        By item = AppiumBy.xpath("//*[@resource-id='" + ID + "shop_channels_RV']/*[.//*[@resource-id='" + ID
                + "shopChannelTitleTV' and normalize-space(@text)=" + xpathLiteral(name) + "]]");
        scrollUntilVisible(channelList, item, name);
        tap(item);
        return new am.teamtv.pages.components.PurchaseSheet(driver).waitUntilShown();
    }

    /** Scrolls the Packages tab to the package and opens its details. */
    public PackageDetailsPage openPackage(String name) {
        openPackages();
        By card = AppiumBy.xpath("//*[@resource-id='" + ID + "packageLayout'][.//*[@resource-id='" + ID
                + "packageTitleTV' and normalize-space(@text)=" + xpathLiteral(name) + "]]");
        scrollUntilVisible(packagesList, card, name);
        tap(card);
        PackageDetailsPage details = new PackageDetailsPage(driver);
        details.waitUntilShown();
        return details;
    }

    public void openDevices() {
        WebElement tab = waitForVisible(devicesTab);
        if (!tab.isSelected()) {
            tab.click();
        }
        waitForVisible(devicesList);
    }

    /** Devices tab's empty message, or "" when it lists devices. */
    public String devicesEmptyMessage() {
        openDevices();
        // the tab loads its list after opening: wait for the empty message or a device
        for (int i = 0; i < 20; i++) {
            if (isVisibleNow(devicesEmptyMessage)) {
                return getText(devicesEmptyMessage).trim();
            }
            if (!driver.findElements(deviceTexts).isEmpty()) {
                return "";
            }
            pauseMs(500);
        }
        return "";
    }

    /** Opens a device from the Devices tab; its details use the package details layout ("Subscribe", price line). */
    public PackageDetailsPage openDevice(String name) {
        openDevices();
        By item = AppiumBy.xpath("//*[@resource-id='" + ID + "devices_RV']//*[normalize-space(@text)=" + xpathLiteral(name) + "]");
        scrollUntilVisible(devicesList, item, name);
        tap(item);
        PackageDetailsPage details = new PackageDetailsPage(driver);
        details.waitUntilShown();
        return details;
    }

    /** Every text inside the Devices list (names, prices, ...), top to bottom. */
    public List<String> deviceTexts() {
        openDevices();
        return collectTexts(devicesList, deviceTexts);
    }

    private void scrollUntilVisible(By list, By item, String what) {
        if (isVisibleNow(item)) {
            return;
        }
        scrollListToTop(list);
        int quiet = 0;
        for (int i = 0; i < 60 && quiet < 3; i++) {
            if (isVisibleNow(item)) {
                return;
            }
            if (scrollList(list, "down", 0.5)) {
                quiet = 0;
            } else {
                quiet++;
                pauseMs(1_500);
            }
        }
        if (!isVisibleNow(item)) {
            throw new org.openqa.selenium.NoSuchElementException("'" + what + "' not found while scrolling the Shop list");
        }
    }

    static String xpathLiteral(String s) {
        if (!s.contains("'")) {
            return "'" + s + "'";
        }
        return "concat('" + s.replace("'", "',\"'\",'") + "')";
    }
}
