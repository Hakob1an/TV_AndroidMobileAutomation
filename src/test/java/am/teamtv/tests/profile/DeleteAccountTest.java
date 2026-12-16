package am.teamtv.tests.profile;

import am.teamtv.api.AuthApi;
import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.config.TestConfig;
import am.teamtv.pages.DeleteAccountPage;
import am.teamtv.pages.LoginPage;
import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.WelcomePage;

import am.teamtv.pages.VerificationCodePage;


import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

/**
 * PROF-013/014: deletes a real account. Runs only as secrets.json testUsers.deleteAccount, an account the user gave
 * for this; skipped while that entry is missing. Never point it at another account. After a run the account is gone:
 * remove the entry (or put a new number in it) before running again.
 */
public class DeleteAccountTest extends BaseAuthorizedTest {

    private static final String KEY = "deleteAccount";


    private boolean deleted;

    @Override
    protected String accountUsername() {
        if (!TestConfig.hasAccount(KEY)) {
            throw new SkipException("No secrets.json testUsers." + KEY + " (the account to delete)");
        }
        if (!TestConfig.hasAccountPassword(KEY)) {
            throw new SkipException("secrets.json testUsers." + KEY + " has no password yet");
        }
        String username = TestConfig.accountUsername(KEY);
        // Only the number given for deletion: never one of the other test accounts.
        for (String other : TestConfig.accountKeys()) {
            if (!other.equals(KEY) && TestConfig.hasAccount(other) && TestConfig.accountUsername(other).equals(username)) {
                throw new IllegalStateException("testUsers." + KEY + " is the same number as testUsers." + other
                        + ": refusing to delete it");
            }
        }
        return username;
    }

    @Override
    protected String accountPassword() {
        return TestConfig.accountPassword(KEY);
    }

    private DeleteAccountPage openDeleteAccount() {
        ProfilePage p = new ProfilePage(driver);
        p.openProfile();
        Assert.assertEquals(p.getUsername(), accountUsername(), "Refusing to delete a different account");
        return p.openDeleteAccount();
    }

    @Test(priority = 1, description = "PROF-013a: Delete account screen: warning text, masked Password field, Delete off "
            + "without a password; a wrong password deletes nothing")
    public void deleteScreen() {
        DeleteAccountPage page = openDeleteAccount();
        String warning = page.warningText();
        log.info("Delete account screen: '{}'", warning.replace('\n', ' '));
        Assert.assertTrue(warning.contains("Account deletion details"), "Heading on Delete account: " + warning);
        Assert.assertTrue(warning.contains("cannot be reverted"), "Warning on Delete account: " + warning);
        Assert.assertTrue(page.isPasswordMasked(), "Password field should hide what is typed");
        Assert.assertFalse(page.isDeleteEnabled(), "'" + page.deleteButtonText() + "' should be off with no password");

        Assert.assertEquals(page.submitWrongPassword(accountPassword()), "Wrong password");
        log.info("Wrong password: toast '{}', still on Delete account {}", page.getToastTextNow(), page.isShown());
        Assert.assertTrue(canLogIn(), "A wrong password must not delete the account");
        Assert.assertFalse(new WelcomePage(driver).isWelcomePageVisibleNow(), "A wrong password logged the app out");
        driver.navigate().back();
    }

    @Test(priority = 2, dependsOnMethods = "deleteScreen", description = "PROF-013: Deleting the account with its password "
            + "logs the app out, and the account can no longer log in (API and app)")
    public void deleteAccount() {
        Assert.assertTrue(canLogIn(), "The account to delete does not log in before the test");
        DeleteAccountPage page = openDeleteAccount();
        page.typePassword(accountPassword());
        page.tapDelete();
        log.warn("DELETING account testUsers.{} ({})", KEY, mask(accountUsername()));

        page.confirmDeletion();
        WelcomePage welcome = new WelcomePage(driver);
        VerificationCodePage code = new VerificationCodePage(driver);
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(30))
                .until(d -> welcome.isWelcomePageVisibleNow() || code.isShown());
        if (code.isShown()) {
            code.checkDestination(accountUsername(), "delete your account");
            code.awaitCompletion(true);
        }
        deleted = !canLogIn();
        log.warn("Account testUsers.{} deleted: {}", KEY, deleted);
        Assert.assertTrue(welcome.isWelcomePageVisibleNow(), "The app should go to Welcome after deleting the account");
        Assert.assertTrue(deleted, "The deleted account still logs in through the API");

        LoginPage login = welcome.openLogin();
        login.login(accountUsername(), accountPassword());
        Assert.assertTrue(login.getPasswordError().contains("Incorrect login or password"));
        login.returnFromLogin();
    }

    // PROF-014 is covered by RegistrationTest.lifecycle on DEV with a dedicated test identity.
    private boolean canLogIn() {
        try {
            new AuthApi().loginJson(AuthApi.mobileLoginBody(accountUsername(), accountPassword()), AuthApi.MOBILE_LOGIN_HEADERS);
            return true;
        } catch (IllegalStateException e) {
            if (!e.getMessage().startsWith("Login returned unsuccessful status: ")) throw e;
            return false;
        }
    }

    private static String mask(String phone) {
        return phone.length() <= 3 ? "***" : phone.substring(0, 3) + "******";
    }

}
