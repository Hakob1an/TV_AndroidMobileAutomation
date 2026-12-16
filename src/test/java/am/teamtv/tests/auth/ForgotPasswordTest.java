package am.teamtv.tests.auth;

import am.teamtv.api.AuthApi;
import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.CreatePasswordPage;
import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.ChannelsPage;
import am.teamtv.pages.ForgotPasswordPage;
import am.teamtv.pages.LoginPage;
import am.teamtv.pages.VerificationCodePage;
import am.teamtv.pages.WelcomePage;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.security.SecureRandom;
import java.time.Duration;

/** Password recovery on dedicated test accounts. See testng-login.xml. */
public class ForgotPasswordTest extends BaseTest {
    private static final String APP = "tv.mediastage.beetv";


    private AndroidDriver driver;
    private ForgotPasswordPage recovery;

    private void openRecovery() {
        driver = DriverManager.getDriver();
        driver.activateApp(APP);
        LoginPage login = new WelcomePage(driver).openLogin();
        Assert.assertTrue(login.isLoginPageDisplayed(), "Login did not open from Welcome");
        login.clearLoginFields();
        recovery = login.openForgotPassword();
    }

    @AfterMethod(alwaysRun = true)
    public void backToWelcome() {
        if (driver == null || !APP.equals(driver.getCurrentPackage())) return;
        WelcomePage welcome = new WelcomePage(driver);
        VerificationCodePage code = new VerificationCodePage(driver);
        LoginPage login = new LoginPage(driver);
        for (int i = 0; i < 5 && !welcome.isWelcomePageVisibleNow(); i++) {
            if (driver.isKeyboardShown()) driver.hideKeyboard();
            if (code.isShown()) code.leave();
            else if (!driver.findElements(By.id(APP + ":id/newPasswordComponent")).isEmpty()) {
                new CreatePasswordPage(driver).cancelRecovery();
            }
            else if (recovery != null && recovery.isShown()) recovery.tapBack();
            else if (login.isVisibleNow()) login.returnFromLogin();
            else break;
        }
    }

    @Test(priority = 1, description = "FP-001: 'Forgot your password?' opens Password recovery: title, text, one field "
            + "for phone or email, Submit off when empty; its 'Log In' link goes back to Login")
    public void recoveryScreen() {
        openRecovery();
        Assert.assertEquals(recovery.title(), ForgotPasswordPage.TITLE);
        String hint = recovery.identifierHint();
        Assert.assertTrue("Username or email".equals(hint) || "Phone number or email".equals(hint),
                "Unexpected recovery field hint: " + hint);
        String identifier = "Username or email".equals(hint) ? "username" : "phone number";
        Assert.assertEquals(recovery.description(), "Enter your " + identifier + " or email to reset your password.");
        Assert.assertFalse(recovery.canSubmit(), "Submit should be off with the field empty");
        LoginPage login = recovery.openLogin();
        Assert.assertTrue(login.isVisibleNow(), "'Log In' should go back to Login");
    }

    @DataProvider
    public Object[][] unknownAccounts() {
        // None of these can reach a real person: an example.com address, a too-short number, a malformed email.
        return new Object[][] {{"nobody.autotest@example.com"}, {"04362"}, {"a@b"}};
    }

    @Test(priority = 2, dataProvider = "unknownAccounts", description = "FP-002: An unknown or malformed phone/email "
            + "gets 'User not found' and no code screen")
    public void unknownAccount(String value) {
        openRecovery();
        recovery.enterIdentifier(value);
        Assert.assertTrue(recovery.canSubmit(), "Submit should be on once something is typed");
        recovery.submit();
        Assert.assertEquals(recovery.error(), "User not found", "Error for '" + value + "'");
        Assert.assertTrue(recovery.isShown(), "Should stay on Password recovery");
        Assert.assertFalse(new VerificationCodePage(driver).isShown(), "No code screen for '" + value + "'");
    }

    @DataProvider
    public Object[][] recoveryAccounts() {
        return new Object[][] {{"recoveryPhone"}, {"recoveryEmail"}};
    }

    private record Attempt(String user, VerificationCodePage page, DevRecoveryCodes codes) {
        void complete() {
            if (codes == null) page.awaitManualRecovery();
            else {
                page.typeDigits(codes.next());
                page.waitForRecoveryPassword();
            }
        }
    }

    private Attempt requestCode(String key) {
        if (!Boolean.getBoolean("recovery.live")) throw new SkipException("Real delivery disabled");
        if (!TestConfig.hasAccount(key) || !TestConfig.hasAccountPassword(key)) {
            throw new SkipException("Missing dedicated testUsers." + key);
        }
        String user = TestConfig.accountUsername(key);
        boolean email = key.equals("recoveryEmail");
        Assert.assertEquals(user.contains("@"), email, "Wrong recovery account type for " + key);
        Assert.assertFalse(TestConfig.isLive(), "Recovery tests cannot run on production");
        openRecovery();
        driver.setSetting("allowInvisibleElements", true);
        try {
            By label = By.xpath("//*[@resource-id='" + APP + ":id/urlTv']");
            Assert.assertEquals(driver.findElement(label).getAttribute("text"), TestConfig.apiBaseUrl(),
                    "The app and test API must use the same environment");
        } finally {
            driver.setSetting("allowInvisibleElements", false);
        }
        DevRecoveryCodes codes = Boolean.getBoolean("recovery.autoCode") ? new DevRecoveryCodes(email) : null;
        recovery.enterIdentifier(user);
        recovery.submit();
        VerificationCodePage page = new VerificationCodePage(driver);
        page.checkDestination(user, "create new password");
        return new Attempt(user, page, codes);
    }

    @Test(priority = 3, groups = "sends-code", dataProvider = "recoveryAccounts",
            description = "FP-003 Incomplete and rejected codes, countdown and preserved identifier")
    public void codeScreen(String key) {
        Attempt attempt = requestCode(key);
        VerificationCodePage code = attempt.page();
        Assert.assertTrue(code.countdownRunning());
        String invalid = attempt.codes() != null && "1234".equals(attempt.codes().next()) ? "1235" : "1234";
        code.typeDigits(invalid.substring(0, 2));
        Assert.assertTrue(code.hasFilledSlots(2));
        code.typeDigits(invalid.substring(2));
        Assert.assertTrue(code.hasFilledSlots(0));
        Assert.assertTrue(code.resendOfferedWithin(Duration.ofSeconds(60)));
        code.leave();
        recovery.waitUntilShown();
        Assert.assertEquals(recovery.identifier(), attempt.user());
    }

    @Test(priority = 4, groups = "sends-code", dataProvider = "recoveryAccounts",
            description = "FP-006 Resend invalidates the first code and the replacement opens Create Password")
    public void resendCode(String key) {
        Attempt attempt = requestCode(key);
        VerificationCodePage page = attempt.page();
        String first = attempt.codes() == null ? null : attempt.codes().next();
        Assert.assertTrue(page.countdownRunning());
        page.resend();
        Assert.assertTrue(page.countdownRunning(), "Resend must restart the countdown");
        if (first == null) {
            page.awaitRejectedEntry("Enter the FIRST recovery code, not the resent one.");
            page.awaitManualRecovery();
        } else {
            String latest = attempt.codes().next();
            page.typeDigits(first);
            Assert.assertTrue(page.hasFilledSlots(0), "Previous code must be rejected");
            page.checkDestination(attempt.user(), "create new password");
            page.typeDigits(latest);
            page.waitForRecoveryPassword();
        }
        new CreatePasswordPage(driver).cancelRecovery();
    }

    @Test(priority = 5, groups = "sends-code", dataProvider = "recoveryAccounts",
            description = "FP-007 Cancel password creation and sign in with the unchanged password")
    public void cancelReset(String key) {
        Attempt attempt = requestCode(key);
        attempt.complete();
        new CreatePasswordPage(driver).cancelRecovery();
        LoginPage login = new LoginPage(driver);
        WelcomePage welcome = new WelcomePage(driver);
        new WebDriverWait(driver, Duration.ofSeconds(20)).until(d ->
                recovery.isShown() || login.isVisibleNow() || welcome.isWelcomePageVisibleNow());
        if (recovery.isShown()) recovery.openLogin();
        else if (welcome.isWelcomePageVisibleNow()) welcome.openLogin();
        loginAndVerify(attempt.user(), TestConfig.accountPassword(key));
    }

    private void loginAndVerify(String user, String password) {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoginPageDisplayed());
        if (user.contains("@")) login.switchToEmailLogin();
        else login.switchToPhoneLogin();
        login.login(user, password);
        verifyAndLogout(user);
    }

    private void verifyAndLogout(String user) {
        Assert.assertTrue(new ChannelsPage(driver).isChannelsScreenDisplayed(), "Expected authenticated TV Channels");
        ProfilePage profile = new ProfilePage(driver);
        profile.openProfile();
        try {
            Assert.assertTrue(profile.isAuthenticatedProfileDisplayed());
            Assert.assertEquals(profile.getUsername(), user, "Unexpected profile");
        } finally {
            profile.logout();
            Assert.assertTrue(new WelcomePage(driver).isWelcomePageDisplayed());
        }
    }

    @Test(priority = 6, groups = {"sends-code", "changes-password"}, dataProvider = "recoveryAccounts",
            description = "FP-004/005 Password rules and reset. FP-008 phone and FP-009 email fresh login")
    public void resetPassword(String key) {
        Attempt attempt = requestCode(key);
        String user = attempt.user();
        String old = TestConfig.accountPassword(key);
        String changed = newPassword(old);
        attempt.complete();
        // FP-004: the same rules as when creating a password at sign-up
        CreatePasswordPage page = new CreatePasswordPage(driver);
        Assert.assertFalse(page.canSubmit(), "Submit should be off with both fields empty");
        page.fill("12345", "12345");
        Assert.assertFalse(page.canSubmit(), "Submit should be off with a 5-character password");
        for (int i = 0; i < 2; i++) {
            Assert.assertTrue(page.masked(i), "Field " + i + " should start hidden");
            page.toggle(i);
            Assert.assertFalse(page.masked(i), "The eye icon should show field " + i);
            page.toggle(i);
        }
        page.fill(changed, changed.startsWith("0") ? "1" + changed.substring(1) : "0" + changed.substring(1));
        page.submit();
        Assert.assertEquals(page.error(), "Passwords do not match");

        // FP-005: the new password replaces the old one
        page.fill(changed, changed);
        page.submit();

        LoginPage login = new LoginPage(driver);
        WelcomePage welcome = new WelcomePage(driver);
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(d ->
                login.isVisibleNow() || welcome.isWelcomePageVisibleNow()
                        || !d.findElements(By.id(APP + ":id/bottomPanelLayout")).isEmpty());
        new WebDriverWait(driver, Duration.ofSeconds(15)).pollingEvery(Duration.ofSeconds(2))
                .withMessage("New password did not authenticate with the API")
                .until(d -> {
                    String error = apiLogin(user, changed);
                    if ("Invalid user name or password".equals(error)) return false;
                    Assert.assertNull(error, "New password login failed");
                    return true;
                });
        TestConfig.updateAccountPassword(key, changed);
        if (!login.isVisibleNow() && !welcome.isWelcomePageVisibleNow()) verifyAndLogout(user);
        if (welcome.isWelcomePageVisibleNow()) welcome.openLogin();
        loginAndVerify(user, changed);
        Assert.assertEquals(apiLogin(user, old), "Invalid user name or password", "Old password must fail");
    }

    private static String newPassword(String current) {
        SecureRandom random = new SecureRandom();
        String candidate;
        do {
            candidate = String.format("%06d", random.nextInt(1_000_000));
        } while (candidate.equals(current));
        return candidate;
    }

    /** The backend's login error, or null if the login works. Uses the test device ID, so it adds no device. */
    private static String apiLogin(String user, String password) {
        return new AuthApi().loginError(AuthApi.mobileLoginBody(user, password), AuthApi.MOBILE_LOGIN_HEADERS);
    }

}
