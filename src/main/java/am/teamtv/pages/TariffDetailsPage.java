
package am.teamtv.pages;

import am.teamtv.pages.components.GuestSubscriptionPopup;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import org.openqa.selenium.By;

public class TariffDetailsPage extends BasePage {

    private final By detailsContainer =
            AppiumBy.id("tv.mediastage.beetv:id/packageDetailsParent");

    private final By screenTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By tariffName =
            AppiumBy.id("tv.mediastage.beetv:id/packageTitleTV");

    private final By subscribeButton =
            AppiumBy.id("tv.mediastage.beetv:id/buyPackageTV");

    private final By backButton =
            AppiumBy.id("tv.mediastage.beetv:id/navigationIcon");

    public TariffDetailsPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isTariffDetailsDisplayed() {
        return isDisplayed(detailsContainer)
                && "Package details".equals(getText(screenTitle))
                && isDisplayed(subscribeButton);
    }

    public String getTariffName() {
        return getText(tariffName);
    }

    public GuestSubscriptionPopup subscribeAsGuest() {
        tap(subscribeButton);
        return new GuestSubscriptionPopup(driver);
    }

    public void tapBack() {
        tap(backButton);
    }

    public void pressSystemBack() {
        driver.pressKey(new KeyEvent(AndroidKey.BACK));
    }

    public boolean isVisibleNow() {
        return isVisibleNow(detailsContainer);
    }

}
