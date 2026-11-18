
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public class RegistrationPage extends BasePage {

    private final By registrationScreenElement =
            AppiumBy.id("tv.mediastage.beetv:id/titleTV");

    public RegistrationPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isRegistrationPageDisplayed() {
        return isDisplayed(registrationScreenElement);
    }

    private final By backButton =
            AppiumBy.id("tv.mediastage.beetv:id/navigationIcon");

    public void tapBack() {
        tap(backButton);
    }
}
