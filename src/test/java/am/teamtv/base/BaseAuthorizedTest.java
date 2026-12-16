package am.teamtv.base;

import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.ChannelsPage;
import am.teamtv.pages.GuestPage;
import am.teamtv.pages.LoginPage;
import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.WelcomePage;

import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;

import java.lang.reflect.Method;
import java.time.Duration;

/**
 * Base for tests that run as a signed-in subscriber.
 * Signs in from Welcome or reuses the active test account.
 */
public abstract class BaseAuthorizedTest extends BaseTest {

    protected AndroidDriver driver;

    // Runs after BaseTest.setUp(): TestNG runs superclass @BeforeClass methods first.
    @BeforeClass(alwaysRun = true)
    public void verifyAuthenticatedSession() {
        driver = DriverManager.getDriver();
        driver.activateApp(TestConfig.appiumAppPackage());
        resetLeftoverUiState();

        ProfilePage profilePage = new ProfilePage(driver);
        WelcomePage welcome = new WelcomePage(driver);
        LoginPage leftOnLogin = new LoginPage(driver);
        new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> {
            // A failed login in an earlier class can leave the app on Login: go back to Welcome.
            if (leftOnLogin.isVisibleNow()) {
                log.info("App was left on the Login screen: going back to Welcome");
                leftOnLogin.returnFromLogin();
            }
            return welcome.isWelcomePageVisibleNow()
                    || !d.findElements(io.appium.java_client.AppiumBy.id("tv.mediastage.beetv:id/profileTab")).isEmpty();
        });
        if (welcome.isWelcomePageVisibleNow()) {
            loginFromWelcome(accountUsername(), accountPassword());
            rememberAccount(accountUsername());
        }
        profilePage.openProfile();
        if (!profilePage.isAuthenticatedProfileDisplayed() && profilePage.isGuestLoginDisplayed()) {
            // A guest class ran before this one (the app is in Guest mode): log in from the guest Profile.
            log.info("App is in Guest mode: logging in from the guest Profile");
            loginOn(profilePage.openGuestLogin(), accountUsername(), accountPassword());
            rememberAccount(accountUsername());
            profilePage.openProfile();
        }
        Assert.assertTrue(
                profilePage.isAuthenticatedProfileDisplayed(),
                "Sign in on the device before running authorized tests"
        );
        String shownId = profilePage.getUserId();
        log.info("Authenticated session detected, user ID: {}", shownId);

        // The profile's user ID does not match any API login field, so the tests remember which account they
        // last signed in to (target/signed-in-account.txt). Without that file the main test user is assumed.
        String wanted = accountUsername();
        if (!wanted.equals(lastAccount())) {
            log.info("This class runs as another account: logging out and signing in with it");
            profilePage.logout();
            loginFromWelcome(wanted, accountPassword());
            profilePage.openProfile();
            log.info("Now signed in, profile user ID {}", profilePage.getUserId());
            rememberAccount(wanted);
        }
    }

    private static final java.nio.file.Path ACCOUNT_FILE = java.nio.file.Path.of("target", "signed-in-account.txt");

    /** Account the tests last signed the app in to; the main test user if unknown. */
    private static String lastAccount() {
        try {
            return java.nio.file.Files.readString(ACCOUNT_FILE).trim();
        } catch (java.io.IOException e) {
            return TestConfig.testUsername();
        }
    }

    private void rememberAccount(String username) {
        try {
            java.nio.file.Files.createDirectories(ACCOUNT_FILE.getParent());
            java.nio.file.Files.writeString(ACCOUNT_FILE, username);
        } catch (java.io.IOException e) {
            log.warn("Could not save the signed-in account", e);
        }
    }

    /** Account this test class runs as (main test user; VOD tests override with the free-VOD account). */
    protected String accountUsername() {
        return TestConfig.testUsername();
    }

    protected String accountPassword() {
        return TestConfig.testPassword();
    }

    @BeforeMethod(alwaysRun = true)
    public void logTestStart(Method method) {
        log.info("========== Starting test: {} ==========", method.getName());
        driver.activateApp(TestConfig.appiumAppPackage());
        resetLeftoverUiState();
    }

    //==================== CHANNEL AVAILABILITY (geo) ====================

    /** Channels and country from the login API; loaded once per run. */
    protected am.teamtv.api.ChannelCatalog channelCatalog() {
        return am.teamtv.api.ChannelCatalog.load();
    }

    /** True unless the API says the channel is geo-blocked in the user's country. */
    protected boolean isChannelAvailable(String name) {
        return channelCatalog().isAvailable(name);
    }

    /** Skips the current test if the channel is geo-blocked for this user. */
    protected void skipIfChannelUnavailable(String name) {
        if (!isChannelAvailable(name)) {
            String reason = "Channel '" + name.trim() + "' is not available in "
                    + channelCatalog().country() + " (API country list)";
            log.warn("SKIPPED: {}", reason);
            throw new org.testng.SkipException(reason);
        }
    }

    /** Keeps only the channels the user can watch in their country, in the given order. */
    protected java.util.List<String> availableOnly(java.util.List<String> names) {
        java.util.List<String> available = names.stream().filter(this::isChannelAvailable).toList();
        if (available.size() < names.size()) {
            log.info("Leaving out geo-blocked channels: {}",
                    names.stream().filter(n -> !isChannelAvailable(n)).toList());
        }
        return available;
    }

    /** First visible channel the user can watch; skips the test if none is visible. */
    protected String firstAvailableChannel(ChannelsPage channels) {
        java.util.List<String> available = availableOnly(channels.getVisibleChannelNames());
        if (available.isEmpty()) {
            log.warn("SKIPPED: no available channel on screen");
            throw new org.testng.SkipException("No channel on screen is available in " + channelCatalog().country());
        }
        return available.get(0);
    }

    /** Hides the keyboard and closes an open channel search left by a previous run. */
    protected void resetLeftoverUiState() {
        try {
            chooseEnglishIfAsked();
            if (driver.isKeyboardShown()) {
                driver.hideKeyboard();
            }
            new ChannelsPage(driver).closeSearch();
        } catch (RuntimeException e) {
            log.warn("Could not reset leftover UI state", e);
        }
    }

    private static final org.openqa.selenium.By LANGUAGE_ENGLISH = io.appium.java_client.AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/dialogParent']//*[@resource-id='tv.mediastage.beetv:id/itemsRv']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/title' and @text='English']");

    /** The "Choose a language" dialog (e.g. after a fresh start or logout): the suite runs in English. */
    protected void chooseEnglishIfAsked() {
        var english = driver.findElements(LANGUAGE_ENGLISH);
        if (!english.isEmpty()) {
            log.info("Language dialog shown: choosing English");
            english.get(0).click();
            try {
                Thread.sleep(1_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * From the Welcome screen (e.g. after logout): Login -> credentials from secrets.json (default username/phone mode).
     * The language chosen before logout is kept, so no language selection here.
     */
    protected void loginFromWelcome() {
        loginFromWelcome(accountUsername(), accountPassword());
    }

    /** Same, with the given account. */
    protected void loginFromWelcome(String username, String password) {
        WelcomePage welcome = new WelcomePage(driver);
        new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> {
            chooseEnglishIfAsked();
            return welcome.isWelcomePageVisibleNow();
        });

        loginOn(welcome.openLogin(), username, password);
    }

    /** Logs in on an open Login screen and waits for Channels (skips if the API refuses the account too). */
    private void loginOn(LoginPage login, String username, String password) {
        Assert.assertTrue(login.isLoginPageDisplayed(), "Login page did not open");
        if (username.contains("@")) login.switchToEmailLogin();
        else login.switchToPhoneLogin();
        login.login(username, password);

        if (!new ChannelsPage(driver).isChannelsScreenDisplayed()) {
            skipIfApiRefuses(username, password, login);
            Assert.fail("Channels screen not shown after login");
        }
        log.info("Logged in{}", new ChannelsPage(driver).hasNoChannels() ? " (this account has no channels)" : "");
    }

    /**
     * The app did not reach Channels. If the login API on this environment also refuses the account (wrong
     * password, unknown on this server, device limit), it is the account, not the app: go back to Welcome and
     * skip, so the class shows as skipped with the reason instead of failing every test.
     * (Called only after a failed login: a refused login issues no token, so it cancels no other API session.)
     */
    private void skipIfApiRefuses(String username, String password, LoginPage login) {
        String apiError;
        try {
            apiError = new am.teamtv.api.AuthApi().loginError(
                    am.teamtv.api.AuthApi.mobileLoginBody(username, password), am.teamtv.api.AuthApi.MOBILE_LOGIN_HEADERS);
        } catch (RuntimeException e) {
            log.warn("Could not check the account with the login API", e);
            return;
        }
        if (apiError == null) {
            return;   // the API accepts it, so the app's failure is real
        }
        String uiError = "";
        try {
            uiError = login.getPasswordErrorNow();
            if (login.isVisibleNow()) login.returnFromLogin();
        } catch (RuntimeException e) {
            log.warn("Could not leave the Login screen", e);
        }
        String reason = "Account " + mask(username) + " cannot log in on " + TestConfig.apiBaseUrl()
                + "': API says '" + apiError + "'" + (uiError.isBlank() ? "" : ", app says '" + uiError + "'");
        log.warn("SKIPPED: {}", reason);
        throw new org.testng.SkipException(reason);
    }

    private static String mask(String login) {
        return login.length() <= 4 ? "****" : login.substring(0, 3) + "****" + login.substring(login.length() - 2);
    }

    /** If a test left the app logged out (on Welcome), log back in so later tests can run. */
    protected void loginIfLoggedOut() {
        if (new WelcomePage(driver).isWelcomePageVisibleNow()) {
            log.warn("App is logged out; logging back in");
            loginFromWelcome();
        }
    }

    /** Opens the Channels tab on the All list and waits for rows. */
    protected ChannelsPage openChannelsTab() {
        ChannelsPage channels = new GuestPage(driver).openChannels();
        channels.closeSearch();
        channels.openAllChannels();
        Assert.assertTrue(channels.isChannelsScreenDisplayed(), "Channels screen did not open");
        if (channels.hasNoChannels()) {
            // allowed: an account can have no channels; tests that need one can't run on it
            throw new org.testng.SkipException("Account " + mask(accountUsername()) + " has no channels on "
                    + TestConfig.apiBaseUrl() + ": nothing to test here");
        }
        return channels;
    }
}
