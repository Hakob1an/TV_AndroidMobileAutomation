package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class PackageDetailsPage extends BasePage {

    private final By detailsContainer =
            AppiumBy.id("tv.mediastage.beetv:id/packageDetailsParent");

    private final By packageTitle =
            AppiumBy.id("tv.mediastage.beetv:id/packageTitleTV");

    private final By buyPackageButton =
            AppiumBy.id("tv.mediastage.beetv:id/buyPackageTV");

    private final By toastParent =
            AppiumBy.id("tv.mediastage.beetv:id/toastParent");

    private final By toastText =
            AppiumBy.id("tv.mediastage.beetv:id/toastTV");


    public PackageDetailsPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isPackageDetailsDisplayed() {
        return isDisplayed(detailsContainer);
    }

    public String getPackageName() {
        return getText(packageTitle);
    }

    public void tapBuyPackage() {
        tap(buyPackageButton);
    }

    public String getPurchaseToastMessage() {
        wait.until(
                ExpectedConditions.visibilityOfElementLocated(toastParent)
        );

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(toastText)
        ).getText().trim();
    }

    //==================== SIGNED-IN PACKAGE DETAILS (Shop tests) ====================

    private static final String ID = "tv.mediastage.beetv:id/";

    private final By description = AppiumBy.id(ID + "packageDescription");
    private final By countMessage = AppiumBy.id(ID + "msgTv");
    private final By channelGrid = AppiumBy.id(ID + "shop_package_channels_RV");
    private final By channelNames = AppiumBy.xpath("//*[@resource-id='" + ID + "shop_package_channels_RV']//*[@resource-id='"
            + ID + "shopChannelTitleTV']");
    private final By pageTitle = AppiumBy.id(ID + "titleMain");
    private final By includedChannels = AppiumBy.id(ID + "includedChannelsTV");
    private final By priceLine = AppiumBy.id(ID + "packagePrice");

    /**
     * Channel packages list their channels ("Channels" + grid) and have "Buy Package". Subscription packages such as
     * TeamTV Max mobile show a price line ("1000 ֏ /  30 days"), a "Subscribe" button and no channel list.
     */
    public boolean hasChannelList() {
        return isVisibleNow(includedChannels) || isVisibleNow(channelGrid);
    }

    /** Price line of a subscription package, or "" if none. */
    public String priceLine() {
        return isVisibleNow(priceLine) ? getText(priceLine).trim() : "";
    }

    public String buyButtonText() {
        return getText(buyPackageButton).trim();
    }

    public void waitUntilShown() {
        waitForVisible(detailsContainer);
        waitForVisible(packageTitle);
    }

    public String description() {
        return isVisibleNow(description) ? getText(description).trim() : "";
    }

    /** "The count of channels available in your country: 35" → 35; -1 if the message isn't shown. */
    public int availableChannelCount() {
        if (!isVisibleNow(countMessage)) {
            return -1;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*$").matcher(getText(countMessage).trim());
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    public String countMessage() {
        return isVisibleNow(countMessage) ? getText(countMessage).trim() : "";
    }

    /** Every channel name in the package's grid (the page scrolls as a whole, so this scrolls the grid). */
    public java.util.List<String> channelNames() {
        return collectTexts(channelGrid, channelNames);
    }

    /** Taps the first channel visible in the grid; returns its name. */
    public String tapFirstVisibleChannel() {
        scrollListToTop(channelGrid);
        org.openqa.selenium.WebElement first = wait.until(d -> d.findElements(channelNames).stream()
                .filter(org.openqa.selenium.WebElement::isDisplayed).findFirst().orElse(null));
        String name = first.getText().trim();
        first.click();
        return name;
    }

    /** Still on this package's details (title "Package details", same package name). */
    public boolean isShowing(String packageName) {
        return isVisibleNow(detailsContainer) && "Package details".equals(getText(pageTitle).trim())
                && packageName.equals(getPackageName().trim());
    }

    /** Taps Buy Package and waits for the purchase sheet. */
    public am.teamtv.pages.components.PurchaseSheet openBuySheet() {
        tapBuyPackage();
        return new am.teamtv.pages.components.PurchaseSheet(driver).waitUntilShown();
    }
}
