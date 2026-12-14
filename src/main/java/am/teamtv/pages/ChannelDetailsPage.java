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

    /** Waits up to 10 s for the channel name to differ from the given one; returns the new name or the old one. */
    public String waitForChannelNameChange(String previous) {
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end) {
            try {
                String current = getChannelName().trim();
                if (!current.isEmpty() && !current.equals(previous)) {
                    return current;
                }
            } catch (RuntimeException ignored) {
                // name view is redrawn while the channel switches
            }
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return previous;
    }

    public boolean isEpgDisplayed() {
        return isDisplayed(epgDays)
                && isDisplayed(epgList);
    }

    // LIVE label next to the channel name in the current-channel row.
    private final By liveLabel =
            AppiumBy.id("tv.mediastage.beetv:id/nowIcon");

    public boolean isLiveLabelDisplayed() {
        return isDisplayed(liveLabel);
    }

    public boolean isFavoriteStarDisplayed() {
        return isDisplayed(favoriteIcon);
    }

    public void toggleFavorite() {
        tap(favoriteIcon);
    }

    public ChannelEpgComponent epg() {
        return epg;
    }

    public void waitUntilClosed() {
        waitUntilHidden(detailsContainer);
    }
    public ChannelPlayerComponent player() {
        return player;
    }
}
