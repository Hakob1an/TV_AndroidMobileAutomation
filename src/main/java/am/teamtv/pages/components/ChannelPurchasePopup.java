
package am.teamtv.pages.components;

import am.teamtv.pages.BasePage;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class ChannelPurchasePopup extends BasePage {

    private final By popupContainer =
            AppiumBy.id("tv.mediastage.beetv:id/purchaseContainer");

    private final By popupTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleTV");

    private final By channelName =
            AppiumBy.id("tv.mediastage.beetv:id/contentValue");

    private final By price =
            AppiumBy.id("tv.mediastage.beetv:id/price");

    private final By payButton =
            AppiumBy.id("tv.mediastage.beetv:id/actionButton");

    public ChannelPurchasePopup(AndroidDriver driver) {
        super(driver);
    }

    public boolean isDisplayed() {
        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        popupContainer
                )
        ).isDisplayed();
    }

    public String getTitle() {
        return driver.findElement(popupTitle).getText();
    }

    public String getChannelName() {
        return driver.findElement(channelName).getText();
    }

    public String getPrice() {
        return driver.findElement(price).getText();
    }

    public void tapPay() {
        wait.until(
                ExpectedConditions.elementToBeClickable(payButton)
        ).click();
    }

    public boolean isVisibleNow() {
        return isVisibleNow(popupContainer);
    }

    public void close() {
        driver.navigate().back();
        waitUntilHidden(popupContainer);
    }
}
