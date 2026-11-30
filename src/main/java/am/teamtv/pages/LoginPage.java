
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginPage extends BasePage {

    private static final Logger log = LoggerFactory.getLogger(LoginPage.class);

    // ==================== Locators ====================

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

    private final By loginIdentifierError =
            By.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/loginPhoneComponent']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/errorText']"
            );

    private final By passwordError =
            By.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/loginPasswordComponent']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/errorText']"
            );

    // ==================== Constants ====================

    private static final String USERNAME_HINT = "Username";
    private static final String EMAIL_HINT = "Email";

    private static final String SWITCH_TO_EMAIL = "Log In with email";
    private static final String SWITCH_TO_USERNAME = "Log In with username";

    // ==================== Constructor ====================

    public LoginPage(AndroidDriver driver) {
        super(driver);
    }

    // ==================== Screen Verification ====================

    public boolean isLoginPageDisplayed() {
        return isDisplayed(loginIdentifierField)
                && isDisplayed(passwordField);
    }

    public boolean isVisibleNow() {
        return isVisibleNow(loginIdentifierField)
                && isVisibleNow(passwordField);
    }

    public boolean isPasswordVisibilityButtonDisplayed() {
        return isDisplayed(passwordVisibilityButton);
    }

    public boolean isForgotPasswordDisplayed() {
        return isDisplayed(forgotPasswordButton);
    }

    public boolean isRegistrationButtonDisplayed() {
        return isDisplayed(registrationButton);
    }

    public boolean isSwitchLoginModeButtonDisplayed() {
        return isDisplayed(switchLoginModeButton);
    }

    // ==================== Login Mode ====================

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

        wait.until(driver -> isUsernameLoginMode());
    }

    public void switchToEmailLogin() {
        if (!isEmailLoginMode()) {
            tap(switchLoginModeButton);
        }

        wait.until(driver -> isEmailLoginMode());
    }

    // ==================== Input Actions ====================

    public void enterLoginIdentifier(String identifier) {
        type(loginIdentifierField, identifier);
    }

    public void enterPassword(String password) {
        type(passwordField, password);
    }

    public void clearLoginIdentifier() {
        waitForVisible(loginIdentifierField).clear();
    }

    public void clearPassword() {
        waitForVisible(passwordField).clear();
    }

    public void clearLoginFields() {
        clearLoginIdentifier();
        clearPassword();
    }

    // ==================== Login Actions ====================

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

    // ==================== Password Visibility ====================

    public void togglePasswordVisibility() {
        tap(passwordVisibilityButton);
    }

    public boolean isPasswordMasked() {
        return Boolean.parseBoolean(
                waitForVisible(passwordField)
                        .getAttribute("password")
        );
    }

    // ==================== Validation Errors ====================

    public String getLoginIdentifierError() {
        return wait.until(driver -> {
            WebElement error = driver.findElement(loginIdentifierError);
            String text = error.getText();

            return text != null && !text.trim().isEmpty()
                    ? text
                    : null;
        });
    }

    public String getPasswordError() {
        return wait.until(driver -> {
            WebElement error = driver.findElement(passwordError);
            String text = error.getText();

            return text != null && !text.trim().isEmpty()
                    ? text
                    : null;
        });
    }

    public boolean hasLoginIdentifierError() {
        return driver.findElements(loginIdentifierError)
                .stream()
                .anyMatch(element ->
                        element.isDisplayed()
                                && !element.getText().trim().isEmpty()
                );
    }

    public boolean hasPasswordError() {
        return driver.findElements(passwordError)
                .stream()
                .anyMatch(element ->
                        element.isDisplayed()
                                && !element.getText().trim().isEmpty()
                );
    }

    // ==================== Navigation ====================

    public void tapForgotPassword() {
        tap(forgotPasswordButton);
    }

    public void tapRegistration() {
        tap(registrationButton);
    }

    public void tapBack() {
        tap(backButton);
    }

    public void returnFromLogin() {
        if (isVisibleNow(backButton)) {
            log.info("Leaving Login using the toolbar Back button");
            tapBack();
        } else {
            log.info("Leaving Login using Android Back (toolbar Back unavailable)");
            driver.navigate().back();
        }

        waitUntilHidden(loginIdentifierField);
        waitUntilHidden(passwordField);
    }

    public String describeCurrentScreen() {
        // Report screen markers only; never log credentials or the page source.
        return "package=" + driver.getCurrentPackage()
                + ", activity=" + driver.currentActivity()
                + ", login=" + isVisibleNow()
                + ", channelDetails=" + isVisibleNow(AppiumBy.id(
                        "tv.mediastage.beetv:id/channelParentContainer"))
                + ", player=" + isVisibleNow(AppiumBy.id(
                        "tv.mediastage.beetv:id/internalPlayerView"))
                + ", bottomNavigation=" + isVisibleNow(AppiumBy.id(
                        "tv.mediastage.beetv:id/bottomPanelLayout"))
                + ", profile=" + isVisibleNow(AppiumBy.id(
                        "tv.mediastage.beetv:id/tabs_profile_container"))
                + ", welcome=" + isVisibleNow(AppiumBy.id(
                        "tv.mediastage.beetv:id/signin"));
    }
}
