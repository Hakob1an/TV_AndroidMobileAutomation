package am.teamtv.tests.auth;

import am.teamtv.base.BaseTest;
import am.teamtv.driver.DriverManager;

import am.teamtv.pages.WelcomePage;
import am.teamtv.pages.LoginPage;
import am.teamtv.pages.RegistrationPage;
import am.teamtv.pages.GuestPage;

import io.appium.java_client.android.AndroidDriver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.Assert;
import org.testng.annotations.Test;

public class WelcomePageTest extends BaseTest {

    private static final Logger log =
            LoggerFactory.getLogger(WelcomePageTest.class);

    @Test(priority = 1, description = "WEL-001: Verify Welcome screen UI")
    public void verifyWelcomeScreenUI() {

        WelcomePage welcomePage = new WelcomePage(
                DriverManager.getDriver()
        );

        log.info("Verifying Welcome screen elements");

        Assert.assertTrue(
                welcomePage.isLoginButtonDisplayed(),
                "Log In button is not visible"
        );

        Assert.assertTrue(
                welcomePage.isSignUpButtonDisplayed(),
                "Sign up button is not visible"
        );

        Assert.assertTrue(
                welcomePage.isSkipButtonDisplayed(),
                "Skip button is not visible"
        );

        log.info("Welcome screen UI verified successfully");
    }

    @Test(priority = 2, description = "WEL-002: Verify Login navigation")
    public void verifyLoginNavigation() {

        AndroidDriver driver = DriverManager.getDriver();

        WelcomePage welcomePage = new WelcomePage(driver);

        log.info("Navigating from Welcome to Login");

        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not displayed"
        );

        LoginPage loginPage = welcomePage.openLogin();

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login page did not open"
        );

        loginPage.returnFromLogin();
        Assert.assertTrue(welcomePage.isWelcomePageDisplayed());
        log.info("Login navigation verified successfully");
    }

    @Test(priority = 3, description = "WEL-003: Verify Registration navigation")
    public void verifyRegistrationNavigation() {

        AndroidDriver driver = DriverManager.getDriver();

        WelcomePage welcomePage = new WelcomePage(driver);

        log.info("Navigating from Welcome to Registration");

        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not displayed"
        );

        welcomePage.tapSignUp();

        RegistrationPage registrationPage =
                new RegistrationPage(driver);

        Assert.assertTrue(
                registrationPage.isRegistrationPageDisplayed(),
                "Registration page did not open"
        );

        registrationPage.tapBack();
        Assert.assertTrue(welcomePage.isWelcomePageDisplayed());
        log.info("Registration navigation verified successfully");
    }

    @Test(priority = 4, description = "WEL-004: Verify Skip navigation")
    public void verifySkipNavigation() {

        AndroidDriver driver = DriverManager.getDriver();

        WelcomePage welcomePage = new WelcomePage(driver);

        log.info("Verifying Skip navigation");

        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not displayed"
        );

        welcomePage.tapSkip();

        GuestPage guestPage = new GuestPage(driver);

        Assert.assertTrue(
                guestPage.isGuestPageDisplayed(),
                "Expected screen did not open after Skip"
        );

        log.info("Skip navigation verified successfully");
    }
}
