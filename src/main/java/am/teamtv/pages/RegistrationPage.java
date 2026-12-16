package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public class RegistrationPage extends BasePage {

    private static By id(String name) {
        return AppiumBy.id("tv.mediastage.beetv:id/" + name);
    }

    public RegistrationPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isRegistrationPageDisplayed() {
        return wait.until(d -> isVisibleNow());
    }

    public boolean isVisibleNow() {
        return isVisibleNow(id("btnRegionNext")) || isVisibleNow(id("privacySwitch"));
    }

    public String country() { return getText(id("countryText")); }
    public void openCountries() { tap(id("regionLayout")); }
    public void next() { tap(id("btnRegionNext")); }
    public String prefix() { return getText(id("countryCode")); }
    public void openLogin() { tap(id("logInTv")); }
    public void switchType() { tap(id("btnChangeType")); }
    public boolean emailShown() { return isDisplayed(id("emailET")); }
    public void enterPhone(String phone) { enter("phoneET", phone); }
    public void enterEmail(String email) { enter("emailET", email); }
    public void toggleTerms() { tap(id("privacySwitch")); }
    public void openTerms() { tap(id("privacyPolicy")); }
    public boolean canSubmit() { return waitForVisible(id("btnSubmit")).isEnabled(); }
    public void submit() { tap(id("btnSubmit")); }
    public String error() { return getText(id("errorText")); }
    public String duplicateMessage() { return getText(id("msg_textview")); }
    public void signInFromDuplicate() {
        By button = id("actionButton1");
        wait.until(d -> "Log In".equals(getText(button)));
        tap(button);
    }

    private void enter(String field, String value) {
        type(id(field), value);
        if (driver.isKeyboardShown()) driver.hideKeyboard();
    }

    public void waitUntilClosed() {
        wait.until(d -> !isVisibleNow());
    }

}
