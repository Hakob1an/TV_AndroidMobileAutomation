
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public class GuestSubscriptionPopup extends BasePage {

    private final By popupContainer =
            AppiumBy.id("tv.mediastage.beetv:id/purchaseParent");

    private final By title =
            AppiumBy.id("tv.mediastage.beetv:id/titleTV");

    private final By restrictionMessage =
            AppiumBy.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/loginContainer']"
                            + "/android.widget.TextView[1]"
            );

    private final By signUpButton =
            AppiumBy.id("tv.mediastage.beetv:id/btnSignUp");

    private final By loginButton =
            AppiumBy.id("tv.mediastage.beetv:id/btnLogIn");


    public GuestSubscriptionPopup(AndroidDriver driver) {
        super(driver);
    }

    public boolean isDisplayed() {
        return isDisplayed(popupContainer);
    }

    public String getTitle() {
        return getText(title);
    }

    public String getRestrictionMessage() {
        return getText(restrictionMessage);
    }

    public boolean isSignUpDisplayed() {
        return isDisplayed(signUpButton);
    }

    public boolean isLoginDisplayed() {
        return isDisplayed(loginButton);
    }
    public void waitUntilVisible() {
        waitForVisible(popupContainer);
    }
    public RegistrationPage tapSignUp() {
        tap(signUpButton);
        return new RegistrationPage(driver);
    }
}
