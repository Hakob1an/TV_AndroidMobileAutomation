package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

public class ChannelsPage extends BasePage {

    public enum ChannelList {
        ALL,
        MY_LIST
    }

    private ChannelList selectedList = ChannelList.ALL;

    private final By screenTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By profileTab =
            AppiumBy.id("tv.mediastage.beetv:id/profileTab");

    private final By allTab =
            AppiumBy.accessibilityId("All");

    private final By myListTab =
            AppiumBy.accessibilityId("My Channels");

    private final By allChannelsList =
            AppiumBy.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/channelsParentFrame']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/rvChannels']"
            );

    private final By favoriteChannelsList =
            AppiumBy.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/favoriteFrameContainer']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/rvChannels']"
            );

    private final By channelName =
            AppiumBy.id("tv.mediastage.beetv:id/txtChanelProgram");

    private final By favoriteIcon =
            AppiumBy.id("tv.mediastage.beetv:id/my_list_icon");

    public ChannelsPage(AndroidDriver driver) {
        super(driver);
    }

    private By getActiveListLocator() {
        return selectedList == ChannelList.ALL
                ? allChannelsList
                : favoriteChannelsList;
    }

    private By getActiveTabLocator() {
        return selectedList == ChannelList.ALL
                ? allTab
                : myListTab;
    }

    public void selectList(ChannelList list) {
        By tab = list == ChannelList.ALL ? allTab : myListTab;

        if (!Boolean.parseBoolean(
                driver.findElement(tab).getAttribute("selected")
        )) {
            tap(tab);
        }

        wait.until(d ->
                Boolean.parseBoolean(
                        d.findElement(tab).getAttribute("selected")
                )
        );

        selectedList = list;

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        getActiveListLocator()
                )
        );
    }

    public void openAllChannels() {
        selectList(ChannelList.ALL);
    }

    public void openMyList() {
        selectList(ChannelList.MY_LIST);
    }

    public boolean isChannelsScreenDisplayed() {
        try {
            wait.until(
                    ExpectedConditions.textToBe(
                            screenTitle,
                            "TV Channels"
                    )
            );

            return isDisplayed(getActiveListLocator());

        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public boolean isSelectedListDisplayed() {
        return isDisplayed(getActiveListLocator())
                && Boolean.parseBoolean(
                driver.findElement(getActiveTabLocator())
                        .getAttribute("selected")
        );
    }

    public String getScreenTitle() {
        return getText(screenTitle);
    }

    public int getVisibleChannelCount() {
        return getChannelRows().size();
    }

    private List<WebElement> getChannelRows() {

        String containerId = selectedList == ChannelList.ALL
                ? "channelsParentFrame"
                : "favoriteFrameContainer";

        By rows = AppiumBy.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/" + containerId + "']" +
                        "//*[@resource-id='tv.mediastage.beetv:id/rvChannels']" +
                        "/android.widget.LinearLayout"
        );

        return driver.findElements(rows);
    }

    public String getChannelName(int index) {
        List<WebElement> channelRows = getChannelRows();
        if (index < 0 || index >= channelRows.size()) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + channelRows.size());
        }

        return channelRows.get(index).findElement(channelName).getText();
    }

    public boolean containsChannel(String name) {
        return getChannelRows().stream()
                .anyMatch(row ->
                        row.findElement(channelName)
                                .getText()
                                .equals(name)
                );
    }

    public ChannelDetailsPage openChannel(int index) {
        List<WebElement> rows = getChannelRows();

        if (index < 0 || index >= rows.size()) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + rows.size());
        }

        rows.get(index).click();
        return new ChannelDetailsPage(driver);
    }

    public void toggleChannelFavorite(int index) {
        getChannelRows().get(index)
                .findElement(favoriteIcon)
                .click();
    }

    public boolean isChannelInMyList(String name) {
        selectList(ChannelList.MY_LIST);
        return containsChannel(name);
    }

    public void openProfile() {
        tap(profileTab);
    }

    public void waitForChannelsToLoad() {
        wait.until(driver ->
                !getChannelRows().isEmpty()
        );
    }

    public boolean hasChannels() {
        try {
            waitForChannelsToLoad();
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    //========================DEBUG=================================
    public void debugChannelLocators() {

        By allContainer = AppiumBy.id(
                "tv.mediastage.beetv:id/channelsParentFrame"
        );

        By recyclerView = AppiumBy.id(
                "tv.mediastage.beetv:id/rvChannels"
        );

        By channelNames = AppiumBy.id(
                "tv.mediastage.beetv:id/txtChanelProgram"
        );

        System.out.println("=== CHANNEL DEBUG ===");

        System.out.println(
                "All container count: " +
                        driver.findElements(allContainer).size()
        );

        System.out.println(
                "RecyclerView count: " +
                        driver.findElements(recyclerView).size()
        );

        System.out.println(
                "Active list count: " +
                        driver.findElements(getActiveListLocator()).size()
        );

        System.out.println(
                "Channel name count: " +
                        driver.findElements(channelNames).size()
        );

        System.out.println(
                "Selected All: " +
                        driver.findElement(allTab).getAttribute("selected")
        );

        System.out.println("=====================");
    }
}
