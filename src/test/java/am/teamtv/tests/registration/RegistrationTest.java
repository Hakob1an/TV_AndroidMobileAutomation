package am.teamtv.tests.registration;

import am.teamtv.base.BaseTest;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.*;

import java.time.Duration;

/** English DEV build, starting on Welcome. Real delivery and deletion require explicit opt-in. */
public class RegistrationTest extends BaseTest {
    private AndroidDriver driver;
    private WelcomePage welcome;
    private RegistrationPage form;
    private WebDriverWait wait;
    private static final String APP = "tv.mediastage.beetv";

    private By id(String name) { return By.id(APP + ":id/" + name); }

    private void requireDev() {
        // The debug label overlaps the status bar on some devices.
        driver.setSetting("allowInvisibleElements", true);
        try {
            By label = By.xpath("//*[@resource-id='" + APP + ":id/urlTv']");
            String url = wait.until(d -> d.findElement(label)).getAttribute("text");
            Assert.assertEquals(url, "https://ttv-dev.teamcloud.am");
        } finally {
            driver.setSetting("allowInvisibleElements", false);
        }
    }

    @BeforeClass(alwaysRun = true)
    public void prepare() {
        driver = DriverManager.getDriver();
        welcome = new WelcomePage(driver);
        form = new RegistrationPage(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    private void start() {
        Assert.assertTrue(welcome.isWelcomePageDisplayed());
        welcome.tapSignUp();
        Assert.assertEquals(form.country(), "Armenia");
    }

    private void openForm() {
        start();
        form.next();
        Assert.assertEquals(form.prefix(), "+374");
    }

    @AfterMethod(alwaysRun = true)
    public void returnToWelcome() {
        if (driver == null || !APP.equals(driver.getCurrentPackage())) return;
        for (int i = 0; i < 4 && !welcome.isWelcomePageVisibleNow(); i++) {
            if (driver.isKeyboardShown()) driver.hideKeyboard();
            if (form.isVisibleNow() || new LoginPage(driver).isVisibleNow()) form.tapBack();
            else break;
        }
    }

    @Test(description = "REG-001 Sign up, Back and Log In")
    public void navigation() {
        openForm();
        form.tapBack();
        Assert.assertEquals(form.country(), "Armenia");
        form.openLogin();
        Assert.assertTrue(new LoginPage(driver).isLoginPageDisplayed());
    }

    @Test(description = "REG-002 Changing country keeps the Armenian-only registration prefix")
    public void changeCountry() {
        start();
        form.openCountries();
        selectCountry("Georgia");
        try {
            form.next();
            Assert.assertEquals(form.prefix(), "+374");
        } finally {
            if (!driver.findElements(id("btnChangeType")).isEmpty()) form.tapBack();
            form.openCountries();
            selectCountry("Armenia");
        }
    }

    private void selectCountry(String country) {
        new ProfilePage(driver).searchCountry(country);
        if (driver.isKeyboardShown()) driver.hideKeyboard();
        By row = By.xpath("//*[@resource-id='" + APP + ":id/countriesRV']"
                + "//*[@resource-id='" + APP + ":id/titleTV' and @text='" + country + "']");
        wait.until(d -> d.findElement(row)).click();
        wait.until(d -> d.findElement(id("submitButtonTV"))).click();
        wait.until(d -> d.findElements(id("countriesRV")).isEmpty() && country.equals(form.country()));
    }

    @Test(description = "REG-003 Switch between phone and email")
    public void switchRegistrationType() {
        openForm();
        form.switchType();
        Assert.assertTrue(form.emailShown());
        form.switchType();
        Assert.assertEquals(form.prefix(), "+374");
    }

    @DataProvider
    public Object[][] invalidIdentifiers() {
        return new Object[][] {{false, "7"}, {false, "7722425"}, {true, "missing-at"},
                {true, "invalid@"}, {true, "@example.com"}};
    }

    @Test(dataProvider = "invalidIdentifiers", description = "REG-004/005 Empty and invalid identifiers")
    public void invalidIdentifier(boolean email, String value) {
        openForm();
        if (email) form.switchType();
        form.toggleTerms();
        Assert.assertFalse(form.canSubmit(), "Empty field");
        if (email) form.enterEmail(value);
        else form.enterPhone(value);
        if (form.canSubmit()) {
            requireDev();
            form.submit();
            Assert.assertFalse(form.error().isBlank(), "Expected validation message");
        }
        Assert.assertTrue(form.isVisibleNow());
    }

    @Test(description = "REG-006 Consent gates submission and terms open")
    public void terms() {
        openForm();
        form.switchType();
        form.enterEmail("registration@example.com");
        Assert.assertFalse(form.canSubmit());
        form.toggleTerms();
        Assert.assertTrue(form.canSubmit());
        form.toggleTerms();
        Assert.assertFalse(form.canSubmit());
        form.openTerms();
        try {
            wait.until(d -> !APP.equals(driver.getCurrentPackage()) || !form.isVisibleNow());
        } finally {
            if (!APP.equals(driver.getCurrentPackage())) driver.activateApp(APP);
            else if (!form.isVisibleNow()) driver.navigate().back();
        }
        Assert.assertTrue(form.emailShown());
    }

    private void request(String identity) {
        openForm();
        if (identity.contains("@")) {
            form.switchType();
            form.enterEmail(identity);
        } else {
            form.enterPhone(identity.substring(4));
        }
        form.toggleTerms();
        Assert.assertTrue(form.canSubmit());
        requireDev();
        form.submit();
    }

    private void checkPassword(CreatePasswordPage page, String password) {
        Assert.assertFalse(page.canSubmit());
        String shortValue = password.substring(0, 5);
        page.fill(shortValue, shortValue);
        Assert.assertFalse(page.canSubmit());
        for (int i = 0; i < 2; i++) {
            Assert.assertTrue(page.masked(i));
            page.toggle(i);
            Assert.assertFalse(page.masked(i));
            Assert.assertTrue(page.masked(1 - i));
            page.toggle(i);
        }
        page.fill(password, password.startsWith("0") ? "1" + shortValue : "0" + shortValue);
        Assert.assertTrue(page.canSubmit());
        page.submit();
        Assert.assertEquals(page.error(), "Passwords do not match");
        page.fill(password + "1", password + "2");
        Assert.assertEquals(page.length(0), 6);
        Assert.assertEquals(page.length(1), 6);
    }

    private ProfilePage verifyProfile(String identity) {
        Assert.assertTrue(new ChannelsPage(driver).isChannelsScreenDisplayed());
        ProfilePage profile = new ProfilePage(driver);
        profile.openProfile();
        requireDev();
        Assert.assertTrue(profile.isAuthenticatedProfileDisplayed());
        wait.until(d -> identity.equals(d.findElement(id("loginInfoTV")).getText()));
        return profile;
    }

    private void login(String identity, String password) {
        LoginPage login = welcome.openLogin();
        if (identity.contains("@")) login.switchToEmailLogin();
        login.login(identity, password);
    }

    /**
     * REG-031 (first round): Delete account screen: masked Password field, Delete off without a password, and a wrong
     * password is refused without deleting or logging out.
     * REG-032: deletion with the right password and the emailed/texted code; the account can no longer log in.
     * (PROF-013/013a are DeleteAccountTest, the dedicated account deletion of the account the user gave.)
     */
    private void delete(String identity, String password, boolean firstRound) {
        ProfilePage profile = verifyProfile(identity);
        DeleteAccountPage page = profile.openDeleteAccount();
        Assert.assertTrue(page.isPasswordMasked(), "REG-031 Password field should hide what is typed");
        Assert.assertFalse(page.isDeleteEnabled(), "REG-031 Delete should be off with no password");
        if (firstRound) {
            requireDev();
            Assert.assertEquals(page.submitWrongPassword(password), "Wrong password", "REG-031 Wrong password message");
            Assert.assertTrue(page.isShown(), "REG-031 A wrong password should stay on Delete account");
            Assert.assertFalse(welcome.isWelcomePageVisibleNow(), "REG-031 A wrong password logged the app out");
            Assert.assertFalse(new VerificationCodePage(driver).isShown(), "REG-031 A wrong password asked for a code");
        }
        page.typePassword(password);
        requireDev();
        page.tapDelete();
        if (firstRound) {
            // REG-022 Confirm the account is still usable after dismissing the warning.
            page.cancelDeletion();
            page.tapBack();
            Assert.assertEquals(profile.getUsername(), identity);
            profile.logout();
            Assert.assertTrue(welcome.isWelcomePageDisplayed());
            login(identity, password);
            page = verifyProfile(identity).openDeleteAccount();
            page.typePassword(password);
            requireDev();
            page.tapDelete();
        }
        page.confirmDeletion();
        VerificationCodePage code = new VerificationCodePage(driver);
        code.checkDestination(identity, "delete your account");
        if (firstRound) {
            code.awaitRejectedEntry("REG-023 Use an intentionally incorrect deletion code.");
            code.checkDestination(identity, "delete your account");
            Assert.assertFalse(welcome.isWelcomePageVisibleNow());
        }
        code.awaitCompletion(true);
        login(identity, password);
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.getPasswordError().contains("Incorrect login or password"));
        Assert.assertTrue(login.isVisibleNow());
        login.returnFromLogin();
    }

    @DataProvider
    public Object[][] destinations() { return new Object[][] {{"PHONE"}, {"EMAIL"}}; }

    private String livePhone() {
        String phone = System.getenv("REGISTRATION_PHONE");
        if (!Boolean.getBoolean("registration.live") || phone == null) {
            throw new SkipException("Requires an opted-in DEV phone");
        }
        Assert.assertTrue(phone.matches("[+]374[0-9]{8}"));
        return phone;
    }

    private VerificationCodePage startVerification(String phone) {
        request(phone);
        VerificationCodePage code = new VerificationCodePage(driver);
        code.checkDestination(phone, "sign up");
        return code;
    }

    @Test(groups = "destructive", description = "REG-014 Reject an expired sign-up code without resending")
    public void expiredRegistrationCode() {
        int ttl = Integer.getInteger("registration.codeTtlSeconds", 0);
        if (ttl <= 0) throw new SkipException("Set the confirmed DEV registration.codeTtlSeconds");
        String phone = livePhone();
        VerificationCodePage code = startVerification(phone);
        long deadline = System.nanoTime() + Duration.ofSeconds(ttl + 1L).toNanos();
        new WebDriverWait(driver, Duration.ofSeconds(ttl + 30L))
                .pollingEvery(Duration.ofSeconds(2)).until(d -> {
                    Assert.assertTrue(code.isShown(), "Verification closed before expired code entry");
                    return System.nanoTime() >= deadline;
                });
        code.awaitRejectedEntry("REG-014 Enter the original expired code.");
        code.checkDestination(phone, "sign up");
        code.leaveSignUp();
    }

    @Test(groups = "destructive", description = "REG-015 Previous sign-up code after resend")
    public void supersededRegistrationCode() {
        if (!Boolean.getBoolean("registration.resendInvalidatesPrevious")) {
            throw new SkipException("Requires confirmed resend invalidation policy");
        }
        String phone = livePhone();
        VerificationCodePage code = startVerification(phone);
        code.resend();
        code.awaitRejectedEntry("REG-015 Enter the previous code, before the new one.");
        code.checkDestination(phone, "sign up");
        code.awaitCompletion(false);
        new CreatePasswordPage(driver).cancelCreation();
    }

    @Test(groups = "destructive", description = "REG-017 Leave verification and restart with the same phone. "
            + "REG-016 Cancel password creation and restart again")
    public void interruptedRegistration() {
        String phone = livePhone();
        VerificationCodePage code = startVerification(phone);
        code.leaveSignUp();
        returnToWelcome();
        startVerification(phone).awaitCompletion(false);
        new CreatePasswordPage(driver).cancelCreation();
        returnToWelcome();
        startVerification(phone).leaveSignUp();
    }

    @Test(groups = "destructive", dataProvider = "destinations",
            description = "REG-007–013, REG-018, REG-022, REG-023, REG-031, REG-032 Register, cancel deletion, "
                    + "delete and re-register on DEV")
    public void lifecycle(String kind) {
        String identity = System.getenv("REGISTRATION_" + kind);
        String password = System.getenv("REGISTRATION_PASSWORD");
        if (!Boolean.getBoolean("registration.live") || identity == null) {
            throw new SkipException("Opt in with -Dregistration.live=true and a dedicated DEV destination");
        }
        Assert.assertTrue(kind.equals("PHONE") ? identity.matches("[+]374[0-9]{8}") : identity.contains("@"));
        Assert.assertTrue(password != null && password.matches("[0-9]{6}"), "Set six-digit REGISTRATION_PASSWORD");
        for (int round = 0; round < 2; round++) {
            request(identity);
            VerificationCodePage code = new VerificationCodePage(driver);
            code.checkDestination(identity, "sign up");
            if (round == 0) {
                Assert.assertTrue(code.countdownRunning());
                code.typeDigits("12");
                Assert.assertTrue(code.hasFilledSlots(2), "Incomplete input should remain on screen");
                code.typeDigits("34");
                Assert.assertTrue(code.hasFilledSlots(0), "Rejected code should clear all four slots");
                code.checkDestination(identity, "sign up");
                code.resend();
                Assert.assertTrue(code.countdownRunning());
            }
            code.awaitCompletion(false);
            CreatePasswordPage page = new CreatePasswordPage(driver);
            if (round == 0) checkPassword(page, password);
            page.fill(password, password);
            Assert.assertTrue(page.canSubmit());
            page.submit();
            ProfilePage profile = verifyProfile(identity);
            try {
                profile.logout();
                Assert.assertTrue(welcome.isWelcomePageDisplayed());
                if (round == 0) {
                    request(identity);
                    Assert.assertEquals(form.duplicateMessage(), "User already exists. Please sign in");
                    form.signInFromDuplicate();
                    LoginPage login = new LoginPage(driver);
                    Assert.assertTrue(login.isLoginPageDisplayed());
                    Assert.assertEquals(driver.findElement(id("emailET")).getText(), identity);
                    login.enterPassword(password);
                    login.tapLogin();
                }
            } finally {
                if (form.isVisibleNow()) returnToWelcome();
                if (welcome.isWelcomePageVisibleNow()) login(identity, password);
                delete(identity, password, round == 0);
            }
        }
    }
}
