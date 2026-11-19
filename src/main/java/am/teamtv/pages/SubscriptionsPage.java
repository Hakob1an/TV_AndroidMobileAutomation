
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public class SubscriptionsPage extends BasePage {

    private final By pageContainer =
            AppiumBy.id("tv.mediastage.beetv:id/subscriptionParent");

    private final By pageTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By subscriptionsList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_subscriptions_RV");

    private final By emptyLayout =
            AppiumBy.id("tv.mediastage.beetv:id/emptyLayout");

    private final By emptyMessage =
            AppiumBy.id("tv.mediastage.beetv:id/emptyMyListTextView");

    private final By subscriptionTitles =
            AppiumBy.id("tv.mediastage.beetv:id/titleTV");

    private final By subscriptionPrices =
            AppiumBy.id("tv.mediastage.beetv:id/priceTV");

    private final By subscriptionPeriods =
            AppiumBy.id("tv.mediastage.beetv:id/periodTV");

    public SubscriptionsPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isSubscriptionsPageDisplayed() {
        return isDisplayed(pageContainer)
                && getText(pageTitle).equals("Subscriptions");
    }

    public boolean isEmptyStateDisplayed() {
        return isDisplayed(emptyLayout)
                && isDisplayed(emptyMessage);
    }

    public String getEmptyStateMessage() {
        return getText(emptyMessage);
    }

    public boolean hasPurchasedSubscriptions() {
        return !driver.findElements(subscriptionTitles).isEmpty();
    }

    public int getVisibleSubscriptionCount() {
        return driver.findElements(subscriptionTitles).size();
    }

    public boolean areSubscriptionDetailsDisplayed() {
        return !driver.findElements(subscriptionPrices).isEmpty()
                && !driver.findElements(subscriptionPeriods).isEmpty();
    }
}
