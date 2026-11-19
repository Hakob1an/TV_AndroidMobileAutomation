
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends BasePage {

    private final By loginIdentifierField =
            AppiumBy.id("tv.mediastage.beetv:id/emailET");

    private final By passwordField =
            AppiumBy.id("tv.mediastage.beetv:id/passwordET");

    private final By loginButton =
            AppiumBy.id("tv.mediastage.beetv:id/btnLogIn");

    private final By switchLoginModeButton =
            AppiumBy.id("tv.mediastage.beetv:id/btnChangeType");

    private final By forgotPasswordButton =
            AppiumBy.id("tv.mediastage.beetv:id/forgotText");

    private final By passwordVisibilityButton =
            AppiumBy.id("tv.mediastage.beetv:id/paswwordVisibility");

    private final By registrationButton =
            AppiumBy.id("tv.mediastage.beetv:id/registrationTv");

    private final By backButton =
            AppiumBy.id("tv.mediastage.beetv:id/navigationIcon");

    private static final String USERNAME_HINT = "Username";
    private static final String EMAIL_HINT = "Email";
    private static final String SWITCH_TO_EMAIL = "Log In with email";
    private static final String SWITCH_TO_USERNAME = "Log In with username";

    public LoginPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isLoginPageDisplayed() {
        return isDisplayed(loginIdentifierField)
                && isDisplayed(passwordField);
    }

    public String getLoginIdentifierHint() {
        return waitForVisible(loginIdentifierField)
                .getAttribute("hint");
    }

    public String getSwitchLoginModeText() {
        return waitForVisible(switchLoginModeButton)
                .getText();
    }

    public boolean isUsernameLoginMode() {
        return USERNAME_HINT.equals(getLoginIdentifierHint())
                && SWITCH_TO_EMAIL.equals(getSwitchLoginModeText());
    }

    public boolean isEmailLoginMode() {
        return EMAIL_HINT.equals(getLoginIdentifierHint())
                && SWITCH_TO_USERNAME.equals(getSwitchLoginModeText());
    }

    public void switchToUsernameLogin() {
        if (!isUsernameLoginMode()) {
            tap(switchLoginModeButton);
        }

        wait.until(d -> isUsernameLoginMode());
    }

    public void switchToEmailLogin() {
        if (!isEmailLoginMode()) {
            tap(switchLoginModeButton);
        }

        wait.until(d -> isEmailLoginMode());
    }

    public void enterLoginIdentifier(String identifier) {
        type(loginIdentifierField, identifier);
    }

    public void enterPassword(String password) {
        type(passwordField, password);
    }

    public void tapLogin() {
        tap(loginButton);
    }

    public void login(String identifier, String password) {
        enterLoginIdentifier(identifier);
        enterPassword(password);
        tapLogin();
    }

    public boolean isLoginButtonEnabled() {
        return waitForVisible(loginButton).isEnabled();
    }

    public void togglePasswordVisibility() {
        tap(passwordVisibilityButton);
    }

    public void tapForgotPassword() {
        tap(forgotPasswordButton);
    }

    public void tapRegistration() {
        tap(registrationButton);
    }

    public void tapBack() {
        tap(backButton);
    }

    public boolean isVisibleNow() {
        return isVisibleNow(loginIdentifierField) && isVisibleNow(passwordField);
    }

    public void returnFromLogin() {
        if (isVisibleNow(backButton)) {
            tapBack();
        } else {
            driver.navigate().back();
        }
        waitUntilHidden(loginIdentifierField);
    }

}
