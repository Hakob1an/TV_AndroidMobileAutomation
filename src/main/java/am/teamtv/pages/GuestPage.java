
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

        try {
            wait.until(
                    ExpectedConditions.visibilityOfElementLocated(
                            channelsList
                    )
            );

            return isDisplayed(channelsTab)
                    && isDisplayed(shopTab)
                    && isDisplayed(subscriptionTab)
                    && isDisplayed(profileTab)
                    && driver.findElements(vodTab).isEmpty();

        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }
}
