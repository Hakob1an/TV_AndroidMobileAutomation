
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;

public class WelcomePage extends BasePage {

    private final By loginButton =
            AppiumBy.id("tv.mediastage.beetv:id/signin");

    private final By signUpButton =
            AppiumBy.id("tv.mediastage.beetv:id/signup");

    private final By skipButton =
            AppiumBy.id("tv.mediastage.beetv:id/skipBtn");


    private final By armenianLanguage =
            AppiumBy.id("tv.mediastage.beetv:id/lang1");

    private final By russianLanguage =
            AppiumBy.id("tv.mediastage.beetv:id/lang2");

    private final By englishLanguage =
            AppiumBy.id("tv.mediastage.beetv:id/lang3");
    private final By languageMenuButton =
            AppiumBy.id("tv.mediastage.beetv:id/lang1");


    public WelcomePage(AndroidDriver driver) {
        super(driver);
    }

    // Verify the complete Welcome screen
    public boolean isWelcomePageDisplayed() {
        return isLoginButtonDisplayed()
                && isSignUpButtonDisplayed()
                && isSkipButtonDisplayed();
    }

    // Verify individual buttons
    public boolean isLoginButtonDisplayed() {
        return isDisplayed(loginButton);
    }

    public boolean isSignUpButtonDisplayed() {
        return isDisplayed(signUpButton);
    }

    public boolean isSkipButtonDisplayed() {
        return isDisplayed(skipButton);
    }

    // Read displayed button text
    public String getLoginButtonText() {
        return getText(loginButton);
    }

    public String getSignUpButtonText() {
        return getText(signUpButton);
    }

    public String getSkipButtonText() {
        return getText(skipButton);
    }

    // Navigation actions
    public LoginPage openLogin() {
        tap(loginButton);
        return new LoginPage(driver);
    }

    public void tapSignUp() {
        tap(signUpButton);
    }

    public void tapSkip() {
        tap(skipButton);
    }

    public void selectEnglishLanguage() {

        // If English is already selected, do nothing
        if (isEnglishLanguageSelected()) {
            return;
        }

        // Open the language selector
        tap(languageMenuButton);

        // Wait for ENG to appear and select it
        tap(englishLanguage);

        // Verify that English was applied
        wait.until(d -> isEnglishLanguageSelected());
    }

    public boolean isEnglishLanguageSelected() {
        return "Log In".equals(getLoginButtonText());
    }

}
