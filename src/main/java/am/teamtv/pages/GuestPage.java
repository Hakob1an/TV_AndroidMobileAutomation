
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class GuestPage extends BasePage {

    private final By channelsList =
            AppiumBy.id("tv.mediastage.beetv:id/rvChannels");

    private final By channelsTab =
            AppiumBy.id("tv.mediastage.beetv:id/channelTab");

    private final By shopTab =
            AppiumBy.id("tv.mediastage.beetv:id/shopTab");

    private final By subscriptionTab =
            AppiumBy.id("tv.mediastage.beetv:id/subscriptionTab");

    private final By profileTab =
            AppiumBy.id("tv.mediastage.beetv:id/profileTab");

    private final By vodTab =
            AppiumBy.id("tv.mediastage.beetv:id/vodTab");

    public GuestPage(AndroidDriver driver) {
        super(driver);
    }

    // Identify the Guest Channels screen
    public boolean isGuestPageDisplayed() {

        return isDisplayed(channelsList)
                && isDisplayed(channelsTab)
                && isDisplayed(shopTab)
                && isDisplayed(subscriptionTab)
                && isDisplayed(profileTab)
                && !isVodTabDisplayed();
    }

    // Verify channel list
    public boolean isChannelsListDisplayed() {
        return isDisplayed(channelsList);
    }

    // Wait for actual channel items
    public boolean hasChannels() {

        By channelItems = AppiumBy.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/rvChannels']"
                        + "/android.widget.LinearLayout"
        );

        try {
            wait.until(
                    ExpectedConditions.numberOfElementsToBeMoreThan(
                            channelItems, 0
                    )
            );

            return true;

        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    // Navigation visibility
    public boolean isChannelsTabDisplayed() {
        return isDisplayed(channelsTab);
    }

    public boolean isShopTabDisplayed() {
        return isDisplayed(shopTab);
    }

    public boolean isSubscriptionTabDisplayed() {
        return isDisplayed(subscriptionTab);
    }

    public boolean isProfileTabDisplayed() {
        return isDisplayed(profileTab);
    }

    public boolean isVodTabDisplayed() {
        return !driver.findElements(vodTab).isEmpty();
    }

    // Navigation actions
    public void openChannels() {
        tap(channelsTab);
    }

    public void openShop() {
        tap(shopTab);
    }

    public void openSubscriptions() {
        tap(subscriptionTab);
    }

    public void openProfile() {
        tap(profileTab);
    }
}
