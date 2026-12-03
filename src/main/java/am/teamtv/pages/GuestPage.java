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

    public boolean isGuestPageDisplayed() {

        return isDisplayed(channelsList)
                && isDisplayed(channelsTab)
                && isDisplayed(shopTab)
                && isDisplayed(subscriptionTab)
                && isDisplayed(profileTab)
                && !isVodTabDisplayed();
    }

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

    public ChannelsPage openChannels() {
        tap(channelsTab);
        return new ChannelsPage(driver);
    }

    public ShopPage openShop() {
        tap(shopTab);
        return new ShopPage(driver);
    }

    public SubscriptionsPage openSubscriptions() {
        tap(subscriptionTab);
        return new SubscriptionsPage(driver);
    }
}
