package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;

import java.util.List;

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


    public WelcomePage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isWelcomePageDisplayed() {
        return isLoginButtonDisplayed()
                && isSignUpButtonDisplayed()
                && isSkipButtonDisplayed();
    }

    // Instant check without the 20s wait; use inside polling loops and state branches.
    public boolean isWelcomePageVisibleNow() {
        return isVisibleNow(loginButton)
                && isVisibleNow(signUpButton)
                && isVisibleNow(skipButton);
    }

    public boolean isLoginButtonDisplayed() {
        return isDisplayed(loginButton);
    }

    public boolean isSignUpButtonDisplayed() {
        return isDisplayed(signUpButton);
    }

    public boolean isSkipButtonDisplayed() {
        return isDisplayed(skipButton);
    }

    public String getLoginButtonText() {
        return getText(loginButton);
    }

    public String getSignUpButtonText() {
        return getText(signUpButton);
    }

    public String getSkipButtonText() {
        return getText(skipButton);
    }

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

    //checks if english is already selected. If not, selects it
    /**
     * The Welcome language picker shows only the current language (lang1 ՀԱՅ, lang2 РУС or lang3 ENG) until it is
     * tapped; then all three are shown. No option is marked selected, so the current one is the only one shown.
     */
    public void selectEnglishLanguage() {
        if (isEnglishLanguageSelected()) {
            return;
        }
        if (shownLanguages() == 1) {
            tap(firstShownLanguage()); // expand the picker
        }
        wait.until(d -> shownLanguages() == 3);
        tap(englishLanguage);
        wait.until(d -> isEnglishLanguageSelected());
    }

    public boolean isEnglishLanguageSelected() {
        return shownLanguages() == 1 && !driver.findElements(englishLanguage).isEmpty();
    }

    private int shownLanguages() {
        return driver.findElements(armenianLanguage).size()
                + driver.findElements(russianLanguage).size()
                + driver.findElements(englishLanguage).size();
    }

    private By firstShownLanguage() {
        for (By language : List.of(armenianLanguage, russianLanguage, englishLanguage)) {
            if (!driver.findElements(language).isEmpty()) {
                return language;
            }
        }
        throw new IllegalStateException("No language shown on the Welcome screen");
    }
}
