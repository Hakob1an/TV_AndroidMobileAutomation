package am.teamtv.tests.auth;

import am.teamtv.api.AuthApi;
import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;

import am.teamtv.pages.LoginPage;
import am.teamtv.pages.WelcomePage;
import am.teamtv.pages.ChannelsPage;
import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.components.DeviceLimitSheet;

import io.appium.java_client.android.AndroidDriver;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.List;

import org.openqa.selenium.support.ui.WebDriverWait;

public class LoginTest extends BaseTest {
    private static final String APP_PACKAGE =
            "tv.mediastage.beetv";

    private static final Logger log =
            LoggerFactory.getLogger(LoginTest.class);

    private AndroidDriver driver;
    private LoginPage loginPage;


    @BeforeMethod(alwaysRun = true)
    public void prepareLoginTest() {

        log.info("========== Preparing Login test ==========");

        driver = DriverManager.getDriver();

        Assert.assertNotNull(
                driver,
                "Appium driver is not initialized"
        );

        WelcomePage welcomePage = new WelcomePage(driver);
        driver.activateApp(APP_PACKAGE);
        loginPage = welcomePage.openLogin();

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login page was not displayed"
        );

        loginPage.clearLoginFields();

        log.info("Login test setup completed");
    }

    @Test(
            priority = 1,
            description = "LOG-001: Verify Login screen UI"
    )
    public void verifyLoginScreenUI() {

        log.info("LOG-001: Verifying Login UI");

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login screen is not displayed"
        );

        Assert.assertTrue(
                loginPage.isPasswordVisibilityButtonDisplayed(),
                "Password visibility control is missing"
        );

        Assert.assertTrue(
                loginPage.isForgotPasswordDisplayed(),
                "Forgot Password control is missing"
        );

        Assert.assertTrue(
                loginPage.isRegistrationButtonDisplayed(),
                "Sign Up control is missing"
        );

        Assert.assertTrue(
                loginPage.isSwitchLoginModeButtonDisplayed(),
                "Username/email switch is missing"
        );

        Assert.assertFalse(
                loginPage.isLoginButtonEnabled(),
                "Login button should be disabled when fields are empty"
        );

        log.info("LOG-001 passed");
    }


    @Test(
            priority = 2,
            description = "LOG-002: Verify phone/email switching"
    )
    public void verifyLoginModeSwitching() {

        log.info("LOG-002: Verifying phone/username and email mode switching");
        loginPage.switchToPhoneLogin();

        Assert.assertTrue(
                loginPage.isPhoneLoginMode(),
                "Phone/username mode was not selected"
        );

        loginPage.switchToEmailLogin();

        Assert.assertTrue(
                loginPage.isEmailLoginMode(),
                "Email login mode was not selected"
        );

        loginPage.switchToPhoneLogin();

        Assert.assertTrue(
                loginPage.isPhoneLoginMode(),
                "Phone/username mode was not restored"
        );

        log.info("LOG-002 passed");
    }


    @Test(
            priority = 3,
            description = "LOG-003: Verify password visibility toggle"
    )
    public void verifyPasswordVisibility() {

        log.info("LOG-003: Verifying password visibility");

        loginPage.enterPassword("123456");

        Assert.assertTrue(
                loginPage.isPasswordMasked(),
                "Password should initially be masked"
        );

        loginPage.togglePasswordVisibility();

        Assert.assertFalse(
                loginPage.isPasswordMasked(),
                "Password should become visible"
        );

        loginPage.togglePasswordVisibility();

        Assert.assertTrue(
                loginPage.isPasswordMasked(),
                "Password should be masked again"
        );

        log.info("LOG-003 passed");
    }

    @Test(
            priority = 4,
            description = "LOG-004: Verify back navigation"
    )
    public void verifyLoginBackNavigation() {

        log.info("LOG-004: Verifying back navigation");

        loginPage.returnFromLogin();

        WelcomePage welcomePage = new WelcomePage(driver);

        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not restored"
        );

        log.info("LOG-004 passed");
    }

    @Test(
            priority = 4,
            description = "Verify Android system Back returns from Login to Welcome"
    )
    public void verifyLoginSystemBackNavigation() {
        loginPage.tapSystemBackButton();

        WelcomePage welcomePage = new WelcomePage(driver);
        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not restored after pressing Android system Back"
        );
    }

    @Test(
            priority = 5,
            description = "LOG-005: Successful login with the default account"
    )
    public void verifySuccessfulUsernameLogin() {

        log.info("LOG-005: Verifying successful {} login", accountModeName());

        switchToAccountMode();

        Assert.assertTrue(
                isAccountMode(),
                accountModeName() + " mode was not selected"
        );

        loginPage.login(
                TestConfig.testUsername(),
                TestConfig.testPassword()
        );

        ChannelsPage channelsPage = new ChannelsPage(driver);

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "Channels screen was not displayed after login"
        );

        ProfilePage profilePage = new ProfilePage(driver);

        profilePage.openProfile();

        Assert.assertTrue(
                profilePage.isProfileDisplayed(),
                "Authenticated Profile screen was not displayed"
        );

        Assert.assertFalse(
                profilePage.getUserId().isBlank(),
                "Authenticated user ID is empty"
        );

        Assert.assertTrue(
                profilePage.isLogoutButtonDisplayed(),
                "Logout button is missing"
        );

        log.info("LOG-005 passed: Successful login verified");
    }



    /**
     * The mode the default account logs in with, from what its login looks like: digits (phone numbers, and the
     * 7-digit DEV login) use the shared phone/username mode. Addresses with @ use email mode.
     */
    private static boolean emailAccount() {
        return TestConfig.testUsername().contains("@");
    }

    private String accountModeName() {
        return emailAccount() ? "Email" : "Phone";
    }

    private void switchToAccountMode() {
        if (emailAccount()) loginPage.switchToEmailLogin();
        else loginPage.switchToPhoneLogin();
    }

    private boolean isAccountMode() {
        return emailAccount() ? loginPage.isEmailLoginMode() : loginPage.isPhoneLoginMode();
    }

    // ==================== Login errors (LOG-006 to LOG-013) ====================

    private static final String WRONG_LOGIN = "*Incorrect login or password";
    /** Not an Armenian number: no account can have it. */
    private static final String UNKNOWN_PHONE = "000000000";
    private static final String UNKNOWN_EMAIL = "nobody.autotest@example.com";

    private static String wrongPassword(String correct) {
        return (correct.startsWith("0") ? "1" : "0") + correct.substring(1);
    }

    private void expectRefused(String identifier, String what) {
        String error = loginPage.getPasswordError();
        log.info("{}: '{}'", what, error);
        Assert.assertEquals(error, WRONG_LOGIN, what);
        Assert.assertTrue(loginPage.isVisibleNow(), what + ": should stay on Login");
        Assert.assertEquals(loginPage.getLoginIdentifier(), identifier, what + ": the entered login should stay");
    }

    @Test(priority = 6, description = "LOG-006: Right phone number, wrong password: 'Incorrect login or password', "
            + "stays on Login with the number kept")
    public void wrongPassword() {
        loginPage.switchToPhoneLogin();
        String user = TestConfig.testUsername();
        loginPage.login(user, wrongPassword(TestConfig.testPassword()));
        expectRefused(user, "LOG-006 wrong password");
    }

    @Test(priority = 7, description = "LOG-007: A phone number with no account gets the same 'Incorrect login or password'")
    public void unknownPhone() {
        loginPage.switchToPhoneLogin();
        loginPage.login(UNKNOWN_PHONE, "123456");
        expectRefused(UNKNOWN_PHONE, "LOG-007 unknown number");
    }

    @Test(priority = 8, description = "LOG-008: Log In stays off with no phone, with no password, and with neither")
    public void emptyFields() {
        loginPage.switchToPhoneLogin();
        Assert.assertFalse(loginPage.isLoginButtonEnabled(), "Log In should be off with both fields empty");
        loginPage.enterLoginIdentifier(TestConfig.testUsername());
        Assert.assertFalse(loginPage.isLoginButtonEnabled(), "Log In should be off with no password");
        loginPage.clearLoginIdentifier();
        loginPage.enterPassword("123456");
        Assert.assertFalse(loginPage.isLoginButtonEnabled(), "Log In should be off with no phone number");
    }

    @Test(priority = 9, description = "LOG-009: Phone with 5 digits keeps Log In off with no error; 6 digits turn it on")
    public void shortPhone() {
        loginPage.switchToPhoneLogin();
        loginPage.enterPassword("123456");
        loginPage.enterLoginIdentifier("04362");
        Assert.assertFalse(loginPage.isLoginButtonEnabled(), "Log In should be off with a 5-digit number");
        Assert.assertEquals(loginPage.getPasswordErrorNow(), "", "A short number should show no error");
        loginPage.enterLoginIdentifier("043620");
        Assert.assertTrue(loginPage.isLoginButtonEnabled(), "Log In should turn on with 6 digits");
    }

    @Test(priority = 10, description = "LOG-010: Badly formed emails keep Log In off with no error; a valid one turns it on")
    public void malformedEmail() {
        loginPage.switchToEmailLogin();
        loginPage.enterPassword("123456");
        StringBuilder problems = new StringBuilder();
        for (String email : new String[] {"missing-at", "invalid@", "@example.com", "a@b", "a b@example.com"}) {
            loginPage.enterLoginIdentifier(email);
            if (loginPage.isLoginButtonEnabled()) problems.append("Log In on for '").append(email).append("'; ");
            if (!loginPage.getPasswordErrorNow().isEmpty()) problems.append("error shown for '").append(email).append("'; ");
        }
        loginPage.enterLoginIdentifier("a@b.co");
        if (!loginPage.isLoginButtonEnabled()) problems.append("Log In off for 'a@b.co'; ");
        Assert.assertEquals(problems.toString(), "", "LOG-010 email format");
    }

    @Test(priority = 11, description = "LOG-011: An email with no account gets 'Incorrect login or password'")
    public void unknownEmail() {
        loginPage.switchToEmailLogin();
        loginPage.login(UNKNOWN_EMAIL, "123456");
        expectRefused(UNKNOWN_EMAIL, "LOG-011 unknown email");
    }

    @Test(priority = 12, description = "LOG-012: The password is hidden and the field keeps at most 6 characters")
    public void passwordField() {
        loginPage.enterPassword("1234567");
        Assert.assertTrue(loginPage.isPasswordMasked(), "The password should be hidden");
        Assert.assertEquals(loginPage.getPasswordLength(), 6, "The password field should keep at most 6 characters");
    }

    @Test(priority = 13, description = "LOG-013: At the device limit, login shows the device-limit sheet with the "
            + "account's devices and Submit off until one is picked (closed without disconnecting anything)")
    public void deviceLimit() {
        String key = System.getProperty("account.deviceLimit", "shop2");
        String user = TestConfig.accountUsername(key);
        String password = TestConfig.accountPassword(key);
        // The test device ID already belongs to the test accounts, so this check adds no device.
        String apiError = new AuthApi().loginError(
                AuthApi.mobileLoginBody(user, password), AuthApi.MOBILE_LOGIN_HEADERS);
        if (!"Device limit error".equals(apiError)) {
            throw new SkipException("testUsers." + key + " is not at its device limit (API: " + apiError + ")");
        }
        loginPage.switchToPhoneLogin();
        loginPage.login(user, password);
        DeviceLimitSheet sheet = new DeviceLimitSheet(driver);
        new WebDriverWait(driver, Duration.ofSeconds(15))
                .until(d -> sheet.isShownNow() || !loginPage.getPasswordErrorNow().isEmpty());
        try {
            Assert.assertTrue(sheet.isShownNow(), "BUG-AUTH-01: no device-limit sheet; Login says '"
                    + loginPage.getPasswordErrorNow() + "'");
            List<DeviceLimitSheet.Device> devices = sheet.devices();
            log.info("Device-limit sheet: '{}', devices {}", sheet.message(), devices);
            Assert.assertFalse(devices.isEmpty(), "The sheet should list the account's devices");
            Assert.assertTrue(devices.stream().allMatch(dv -> !dv.name().isBlank() && dv.id().matches("ID: \\d+")),
                    "Every device should have a name and 'ID: n': " + devices);
            Assert.assertFalse(sheet.isSubmitEnabled(), "Submit should be off until a device is picked");
        } finally {
            if (sheet.isShownNow()) sheet.close();
        }
    }

    @AfterMethod(alwaysRun = true)
    public void cleanupLoginTest() {

        log.info("Cleaning up Login test");

        if (driver == null) {
            return;
        }

        if (new WelcomePage(driver).isWelcomePageVisibleNow()) {
            return; // e.g. LOG-004 already went back
        }

        if (loginPage != null && loginPage.isVisibleNow()) {

            loginPage.returnFromLogin();

            log.info("Returned to Welcome screen");

            return;
        }

        ProfilePage profilePage = new ProfilePage(driver);

        if (profilePage.isProfileDisplayed()) {
            profilePage.logout();

            WebDriverWait logoutWait = new WebDriverWait(
                    driver,
                    Duration.ofSeconds(15)
            );

            WelcomePage welcomePage = new WelcomePage(driver);

            logoutWait.until(
                    d -> welcomePage.isWelcomePageVisibleNow()
            );

            log.info("Logout completed and Welcome displayed");
        }
    }
}
