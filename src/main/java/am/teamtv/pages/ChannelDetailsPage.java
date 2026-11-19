
package am.teamtv.pages;

import am.teamtv.pages.components.ChannelEpgComponent;
import am.teamtv.pages.components.ChannelPlayerComponent;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import org.openqa.selenium.By;

public class ChannelDetailsPage extends BasePage {

    private final By detailsContainer =
            AppiumBy.id("tv.mediastage.beetv:id/channelParentContainer");

    private final By playerView =
            AppiumBy.id("tv.mediastage.beetv:id/internalPlayerView");

    private final By channelName =
            AppiumBy.id("tv.mediastage.beetv:id/channel_name");

    private final By epgDays =
            AppiumBy.id("tv.mediastage.beetv:id/epg_days_tabslayout");

    private final By epgList =
            AppiumBy.id("tv.mediastage.beetv:id/day_epg_recyclerview");

    private final By favoriteIcon =
            AppiumBy.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/current_list_layout']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/my_list_icon']"
            );

    private final By backButton =
            AppiumBy.id("tv.mediastage.beetv:id/navigationIcon");

    private final ChannelEpgComponent epg;
    private final ChannelPlayerComponent player;

    public ChannelDetailsPage(AndroidDriver driver) {
        super(driver);
        this.epg = new ChannelEpgComponent(driver);
        this.player = new ChannelPlayerComponent(driver);
    }

    public boolean isChannelDetailsDisplayed() {
        return isDisplayed(detailsContainer);
    }

    public boolean isPlayerDisplayed() {
        return isDisplayed(playerView);
    }

    public String getChannelName() {
        return getText(channelName);
    }

    public boolean isEpgDisplayed() {
        return isDisplayed(epgDays)
                && isDisplayed(epgList);
    }

    public void toggleFavorite() {
        tap(favoriteIcon);
    }

    public ChannelEpgComponent epg() {
        return epg;
    }

    public void tapBack() {
        tap(backButton);
    }

    public void pressSystemBack() {
        driver.pressKey(new KeyEvent(AndroidKey.BACK));
    }

    public void waitUntilClosed() {
        waitUntilHidden(detailsContainer);
    }
    public ChannelPlayerComponent player() {
        return player;
    }
}
