package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;

import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginPage extends BasePage {

    private static final Logger log = LoggerFactory.getLogger(LoginPage.class);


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

    private final By passwordError =
            By.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/loginPasswordComponent']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/errorText']"
            );

    private static final String USERNAME_HINT = "Username";
    private static final String EMAIL_HINT = "Email";
    private static final String PHONE_HINT = "Phone number";


    public LoginPage(AndroidDriver driver) {
        super(driver);
    }


    public boolean isLoginPageDisplayed() {
        try {
            return wait.until(d -> isVisibleNow(loginIdentifierField)
                    && isVisibleNow(passwordField)
                    && isVisibleNow(loginButton));
        } catch (org.openqa.selenium.TimeoutException e) {
            log.warn("Login screen not detected: identifier={}, password={}, loginButton={}",
                    isVisibleNow(loginIdentifierField), isVisibleNow(passwordField),
                    isVisibleNow(loginButton));
            return false;
        }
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

    public String getLoginIdentifierHint() {
        return waitForVisible(loginIdentifierField)
                .getAttribute("hint");
    }

    public String getSwitchLoginModeText() {
        return waitForVisible(switchLoginModeButton)
                .getText();
    }

    public boolean isUsernameLoginMode() {
        return isPhoneLoginMode();
    }

    /** Email mode: the field hint is "Email" (the switch button then offers phone or username login). */
    public boolean isEmailLoginMode() {
        return EMAIL_HINT.equals(getLoginIdentifierHint());
    }

    public boolean isPhoneLoginMode() {
        String hint = getLoginIdentifierHint();
        return PHONE_HINT.equals(hint) || USERNAME_HINT.equals(hint);
    }

    public void switchToPhoneLogin() {
        switchLoginModeUntil(this::isPhoneLoginMode, "phone/username");
    }

    public void switchToUsernameLogin() {
        switchToPhoneLogin();
    }

    public void switchToEmailLogin() {
        switchLoginModeUntil(this::isEmailLoginMode, "email");
    }

    /**
     * The two modes are phone/username and email. Either can be selected after logout.
     */
    private void switchLoginModeUntil(java.util.function.BooleanSupplier isWantedMode, String modeName) {
        for (int taps = 0; taps < 3; taps++) {
            if (isWantedMode.getAsBoolean()) {
                return;
            }
            String before = getSwitchLoginModeText();
            tap(switchLoginModeButton);
            wait.until(d -> !before.equals(getSwitchLoginModeText()));
        }
        if (!isWantedMode.getAsBoolean()) {
            throw new IllegalStateException("Could not switch login to " + modeName + " mode; button now says: "
                    + getSwitchLoginModeText() + ", field hint: " + getLoginIdentifierHint());
        }
    }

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

    public boolean isPasswordMasked() {
        return Boolean.parseBoolean(
                waitForVisible(passwordField)
                        .getAttribute("password")
        );
    }

    public String getPasswordError() {
        return wait.until(driver -> {
            WebElement error = driver.findElement(passwordError);
            String text = error.getText();

            return text.isBlank() ? null : text;
        });
    }

    public boolean hasPasswordError() {
        return driver.findElements(passwordError)
                .stream()
                .anyMatch(element ->
                        element.isDisplayed()
                                && !element.getText().trim().isEmpty()
                );
    }

    public void tapForgotPassword() {
        tap(forgotPasswordButton);
    }

    public ForgotPasswordPage openForgotPassword() {
        tapForgotPassword();
        return new ForgotPasswordPage(driver).waitUntilShown();
    }

    public String getLoginIdentifier() {
        return waitForVisible(loginIdentifierField).getText();
    }

    /** Characters in the password field (it shows one dot per character while masked). */
    public int getPasswordLength() {
        WebElement field = waitForVisible(passwordField);
        String text = field.getText();
        return text.equals(field.getAttribute("hint")) ? 0 : text.length();
    }

    /** Password error text right now, "" if none (no wait). */
    public String getPasswordErrorNow() {
        return driver.findElements(passwordError).stream()
                .map(WebElement::getText).filter(t -> !t.isBlank()).findFirst().orElse("");
    }

    public void tapRegistration() {
        tap(registrationButton);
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
