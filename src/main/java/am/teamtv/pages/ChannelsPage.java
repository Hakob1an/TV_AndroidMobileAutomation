
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class ChannelsPage extends BasePage {

    private final By screenTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By channelsList =
            AppiumBy.id("tv.mediastage.beetv:id/rvChannels");

    private final By profileTab =
            AppiumBy.id("tv.mediastage.beetv:id/profileTab");

    public ChannelsPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isChannelsScreenDisplayed() {
        try {
            wait.until(
                    ExpectedConditions.textToBe(
                            screenTitle,
                            "TV Channels"
                    )
            );

            return isDisplayed(channelsList);

        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public String getScreenTitle() {
        return getText(screenTitle);
    }

    public void openProfile() {
        tap(profileTab);
    }
}
