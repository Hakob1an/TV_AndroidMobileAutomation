package am.teamtv.tests.profile;

import am.teamtv.api.AuthApi;
import am.teamtv.api.ServicePointApi;
import am.teamtv.api.SharedApiLogin;
import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.config.TestConfig;
import am.teamtv.models.ApiSession;
import am.teamtv.pages.ChangePasswordPage;
import am.teamtv.pages.ConnectedDevicesPage;
import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.WelcomePage;

import io.appium.java_client.AppiumBy;
import io.restassured.path.json.JsonPath;

import org.testng.Assert;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Profile tab of a signed-in user (DEV by default). Runs as secrets.json testUsers.&lt;account.profile&gt; (default shop2, the
 * prepaid account with no balance, so a password problem does not block the purchase tests).
 *
 * PROF-007 really changes the password and changes it back; every change is written to config/secrets.json at once
 * and logged by account key, so a failed change-back leaves the right password there. Dev mode is not tested.
 */
public class ProfileTest extends BaseAuthorizedTest {

    private static final String APP = "tv.mediastage.beetv";
    private static final String ID = APP + ":id/";

    private final Random random = new Random();

    protected String accountKey() {
        return System.getProperty("account.profile", "shop2");
    }

    @Override
    protected String accountUsername() {
        return TestConfig.accountUsername(accountKey());
    }

    @Override
    protected String accountPassword() {
        return TestConfig.accountPassword(accountKey());
    }

    private ProfilePage profile() {
        backToTabs();
        ProfilePage p = new ProfilePage(driver);
        p.openProfile();
        return p;
    }

    // ==================== PROF-001..005 ====================

    @Test(priority = 1, description = "PROF-001: Personal info: Username is the account's phone, ID is the service point "
            + "of this device, Tariff plan is the tariff list name of the account's tariff, App Version is shown")
    public void personalInfo() {
        ProfilePage p = profile();
        JsonPath login = SharedApiLogin.jsonFor(accountKey());
        String tariff = login.getString("result.tariff");
        String shownTariff = p.getTariffPlan();
        String username = p.getUsername();
        String id = p.getUserId();
        String version = p.getAppVersion();
        log.info("Profile: tariff '{}' (API {}), username {}, ID {}, version '{}'", shownTariff, tariff, mask(username), id, version);

        Assert.assertEquals(username.replaceAll("\\D", ""), accountUsername().replaceAll("\\D", ""),
                "Username on Profile vs the account's phone");
        Assert.assertTrue(id.matches("\\d+"), "Profile ID should be a number: '" + id + "'");
        List<Long> points = new ServicePointApi(SharedApiLogin.sessionFor(accountKey()))
                .getActiveServicePoints(SharedApiLogin.sessionFor(accountKey()).subscriberId())
                .stream().map(ServicePointApi.ServicePoint::id).toList();
        Assert.assertTrue(points.contains(Long.parseLong(id)), "Profile ID " + id + " is not one of the account's service points " + points);
        String expected = Tariffs.DISPLAY_NAME.get(tariff);
        Assert.assertNotNull(expected, "Tariff " + tariff + " is not in the tariff list (Tariffs.java)");
        Assert.assertEquals(shownTariff, expected, "Tariff plan on Profile for tariff " + tariff);
        Assert.assertTrue(version.matches("\\d+\\.\\d+.*"), "App Version should start with a version number: '" + version + "'");
    }

    @Test(priority = 2, description = "PROF-002: A signed-in Profile shows Language, Change country, Change Password, "
            + "Connected devices, Terms, Privacy, Delete account and Log out, and no Log In / Sign Up")
    public void signedInRows() {
        ProfilePage p = profile();
        Assert.assertFalse(p.isLogInOrSignUpShown(), "A signed-in Profile should not offer Log In / Sign Up");
        List<String> missing = ProfilePage.SIGNED_IN_ROWS.stream().filter(r -> !p.scrollToRow(r)).toList();
        Assert.assertTrue(missing.isEmpty(), "Profile rows not shown: " + missing);
    }

    @Test(priority = 3, description = "PROF-003: Language: Armenian and Russian change the Profile texts, the choice stays "
            + "after restarting the app, and English brings the English texts back")
    public void language() {
        ProfilePage p = profile();
        Assert.assertEquals(p.getSelectedLanguage(), ProfilePage.Language.ENGLISH, "The tests run in English");
        String english = p.getTitle();
        try {
            for (ProfilePage.Language lang : new ProfilePage.Language[]{ProfilePage.Language.ARMENIAN, ProfilePage.Language.RUSSIAN}) {
                p.selectLanguage(lang);
                p.openProfile();
                String title = p.getTitle();
                log.info("{}: Profile title '{}'", lang, title);
                Assert.assertNotEquals(title, english, "Profile title did not change for " + lang);
                Assert.assertEquals(p.getSelectedLanguage(), lang, "Selected language after choosing " + lang);
            }
            driver.terminateApp(APP);
            driver.activateApp(APP);
            sleep(3000);
            p = profile();
            Assert.assertEquals(p.getSelectedLanguage(), ProfilePage.Language.RUSSIAN, "Language after an app restart");
        } finally {
            p = profile();
            p.selectLanguage(ProfilePage.Language.ENGLISH);
            p.openProfile();
        }
        Assert.assertEquals(p.getTitle(), english, "English Profile title after switching back");
    }

    @Test(priority = 4, description = "PROF-004: Change country: the current country is ticked, search filters the list, "
            + "and Back keeps the country")
    public void changeCountry() {
        ProfilePage p = profile();
        String code = SharedApiLogin.jsonFor(accountKey()).getString("result.locationDetected");
        String expected = new Locale("", code).getDisplayCountry(Locale.ENGLISH);
        p.openCountrySettings();
        Assert.assertTrue(p.isCountryScreenDisplayed(), "Change country screen did not open");
        String selected = p.getSelectedCountry();
        log.info("Country: ticked '{}', login country {} ({})", selected, code, expected);
        Assert.assertEquals(selected, expected, "Ticked country vs the country login detected");
        Assert.assertEquals(p.getVisibleCountries().get(0), selected, "The ticked country should be first");

        p.searchCountry("France"); // waits until France is listed
        List<String> found = p.getVisibleCountries();
        log.info("Search 'France': {}", found);
        Assert.assertTrue(found.stream().allMatch(c -> c.toLowerCase().contains("france")), "Search 'France' shows other countries: " + found);
        p.clearCountrySearch();
        p.returnToProfileFromCountry();
        p.openCountrySettings();
        Assert.assertEquals(p.getSelectedCountry(), selected, "Country after Back without Submit");
        p.returnToProfileFromCountry();
    }

    @Test(priority = 5, description = "PROF-005: Terms & Conditions and Privacy policy open outside the app (browser); "
            + "the app comes back to Profile")
    public void termsAndPrivacy() {
        ProfilePage p = profile();
        p.tapTerms();
        String termsApp = waitForOtherApp();
        log.info("Terms & Conditions opened in {}", termsApp);
        Assert.assertNotNull(termsApp, "Terms & Conditions did not open anything within 15 s");
        backToApp();

        p = profile();
        p.tapPrivacy();
        String privacyApp = waitForOtherApp();
        Assert.assertNotNull(privacyApp, "Privacy policy did not open anything within 15 s");
        String url = browserUrl();
        log.info("Privacy policy opened in {}: '{}'", privacyApp, url);
        Assert.assertTrue(url.contains("privacy"), "Privacy policy page URL: '" + url + "'");
        backToApp();
        Assert.assertTrue(profile().isLanguageSettingDisplayed(), "Profile after coming back from the browser");
    }

    // ==================== PROF-006/007: password ====================

    @Test(priority = 6, description = "PROF-006: Change Password refuses a wrong old password, a confirmation that does "
            + "not match and a too-short password; the password stays the same")
    public void changePasswordErrors() {
        String current = accountPassword();
        String good = newPassword();
        Map<String, String[]> cases = new java.util.LinkedHashMap<>();
        // Same length as the real values: the password fields keep only 6 characters, so an extra character would be
        // cut off and the "wrong" value would be the right one.
        cases.put("wrong old password", new String[]{otherLastDigit(current), good, good});
        cases.put("confirmation does not match", new String[]{current, good, otherLastDigit(good)});
        cases.put("too short", new String[]{current, "12", "12"});
        StringBuilder problems = new StringBuilder();
        for (Map.Entry<String, String[]> c : cases.entrySet()) {
            ChangePasswordPage page = profile().openChangePassword();
            String[] v = c.getValue();
            page.fill(v[0], v[1], v[2]);
            boolean enabled = page.isSubmitEnabled();
            String toast = "";
            if (enabled) {
                page.tapSubmit();
                sleep(1500);
                toast = page.getToastTextNow();
            }
            List<String> messages = page.isShown() ? page.messages() : List.of();
            log.info("{}: Submit {}, toast '{}', messages {}, still on screen {}", c.getKey(),
                    enabled ? "tapped" : "disabled", toast, messages, page.isShown());
            if (!page.isShown()) {
                problems.append(c.getKey()).append(": the screen closed as if the password changed; ");
            } else if (enabled && toast.isBlank() && messages.isEmpty()) {
                problems.append(c.getKey()).append(": no error shown; ");
            }
            driver.navigate().back();
            sleep(800);
            if (canLogIn(v[1]) && !v[1].equals(current)) {
                // The app took a password it should have refused: save it at once, then change it back.
                TestConfig.updateAccountPassword(accountKey(), v[1]);
                log.warn("Case '{}' CHANGED the password of {}: changing it back", c.getKey(), accountKey());
                problems.append(c.getKey()).append(": the password WAS changed (toast '").append(toast).append("'); ");
                changeTo(v[1], current);
            }
        }
        Assert.assertTrue(canLogIn(current), "The old password of " + accountKey() + " no longer works");
        Assert.assertEquals(problems.toString(), "", "Change Password errors");
    }

    @Test(priority = 7, description = "PROF-007: Change Password works: log in again with the new password, then change it "
            + "back (each change saved to secrets.json)")
    public void changePassword() {
        String original = accountPassword();
        String changed = newPassword();
        changeTo(original, changed);
        try {
            new ProfilePage(driver).logout();
            loginFromWelcome(accountUsername(), changed);
            Assert.assertTrue(profile().isAuthenticatedProfileDisplayed(), "Profile after logging in with the new password");
        } finally {
            changeTo(changed, original);
        }
    }

    /** Changes the password in the app, checks it with an API login and saves it to secrets.json. */
    void changeTo(String from, String to) {
        if (new WelcomePage(driver).isWelcomePageVisibleNow()) {
            loginFromWelcome(accountUsername(), from);
        }
        ChangePasswordPage page = profile().openChangePassword();
        page.fill(from, to, to);
        Assert.assertTrue(page.isSubmitEnabled(), "Submit is off with a valid old and new password");
        page.tapSubmit();
        long end = System.currentTimeMillis() + 15_000;
        String toast = "";
        while (System.currentTimeMillis() < end && page.isShown()) {
            toast = toast.isBlank() ? page.getToastTextNow() : toast;
            sleep(500);
        }
        log.info("Change Password submitted: toast '{}', screen closed {}", toast, !page.isShown());
        boolean works = false;
        for (int i = 0; i < 5 && !works; i++) {
            works = canLogIn(to);
            if (!works) {
                sleep(2000);
            }
        }
        if (works) {
            TestConfig.updateAccountPassword(accountKey(), to);
            log.warn("Password of account '{}' ({}) changed by PROF-007", accountKey(), mask(accountUsername()));
        }
        Assert.assertTrue(works, "The new password of " + accountKey() + " does not log in (old one still works: " + canLogIn(from)
                + "; messages " + (page.isShown() ? page.messages() : List.of()) + ")");
        if (page.isShown()) {
            driver.navigate().back();
        }
        if (new WelcomePage(driver).isWelcomePageVisibleNow()) {
            log.info("Changing the password logged the app out");
            loginFromWelcome(accountUsername(), to);
        }
    }

    // ==================== PROF-008..010: connected devices ====================

    private static final String API_DEVICE_ID = "autotest-profile-01";

    @Test(priority = 8, description = "PROF-008: Connected devices list the account's active service points; this device "
            + "has no remove button, the others do")
    public void connectedDevices() {
        String current = profile().getUserId();
        ConnectedDevicesPage page = profile().openConnectedDevices();
        List<ConnectedDevicesPage.Device> devices = page.devices();
        log.info("Connected devices: {}", devices);
        ApiSession session = SharedApiLogin.sessionFor(accountKey());
        Set<Long> api = new ServicePointApi(session).getActiveServicePoints(session.subscriberId()).stream()
                .map(ServicePointApi.ServicePoint::id).collect(Collectors.toSet());
        Set<Long> shown = devices.stream().map(ConnectedDevicesPage.Device::id).collect(Collectors.toSet());
        Assert.assertEquals(shown, api, "Connected devices vs API activeServicePoints");
        for (ConnectedDevicesPage.Device d : devices) {
            Assert.assertEquals(d.canRemove(), d.id() != Long.parseLong(current),
                    "Remove button of '" + d.name() + "' (ID " + d.id() + "; this device is " + current + ")");
        }
        driver.navigate().back();
    }

    @Test(priority = 9, description = "PROF-009: Rename a device (one the test adds by an API login): the field takes at "
            + "most 15 characters, Cancel keeps the name, Confirm shows the new name")
    public void renameDevice() {
        long id = addApiDevice();
        ConnectedDevicesPage page = profile().openConnectedDevices();
        String before = page.device(id).name();
        String field = page.openRename(id);
        log.info("Rename dialog of '{}' (ID {}): field '{}', max length {}, buttons '{}' / '{}'", before, id, field,
                page.renameMaxLength(), page.dialogOkText(), page.dialogCancelText());
        Assert.assertEquals(page.dialogOkText(), "Confirm", "Rename dialog button");
        Assert.assertEquals(page.renameMaxLength(), 15, "Rename field length limit");
        page.cancelDialog();
        Assert.assertEquals(page.device(id).name(), before, "Cancel should keep the name");

        String name = "AutoRen" + (1000 + random.nextInt(9000));
        page.openRename(id);
        page.confirmRename(name);
        sleep(1500);
        String after = page.device(id).name();
        log.info("Renamed device {}: '{}' -> '{}'", id, before, after);
        Assert.assertEquals(after, name, "Name after Rename");
        driver.navigate().back();
        Assert.assertEquals(profile().openConnectedDevices().device(id).name(), name, "Name after reopening Connected devices");
        driver.navigate().back();
    }

    @Test(priority = 10, description = "PROF-010: Remove a device (the test's API device): Cancel keeps it, Remove takes "
            + "it off the list and off the API's active service points")
    public void removeDevice() {
        long id = addApiDevice();
        ConnectedDevicesPage page = profile().openConnectedDevices();
        Assert.assertTrue(page.canRemove(id), "The test's API device " + id + " has no remove button");
        page.openRemove(id);
        log.info("Remove dialog: '{}' / '{}'", page.dialogOkText(), page.dialogCancelText());
        page.cancelDialog();
        Assert.assertNotNull(page.device(id), "Cancel should keep device " + id);

        page.openRemove(id);
        page.confirmRemove();
        sleep(2000);
        Assert.assertNull(page.device(id), "Device " + id + " still listed after Remove");
        ApiSession session = SharedApiLogin.sessionFor(accountKey());
        List<Long> api = new ServicePointApi(session).getActiveServicePoints(session.subscriberId()).stream()
                .map(ServicePointApi.ServicePoint::id).toList();
        Assert.assertFalse(api.contains(id), "Device " + id + " still an active service point in the API: " + api);
        driver.navigate().back();
    }

    /** Logs in from the API as a test device (adds it to Connected devices if new) and returns its service point ID. */
    private long addApiDevice() {
        Map<String, Object> body = AuthApi.mobileLoginBody(accountUsername(), accountPassword(), API_DEVICE_ID);
        long id = new AuthApi().loginJson(body, AuthApi.MOBILE_LOGIN_HEADERS).getLong("result.servicePointId");
        log.info("API test device '{}' is service point {}", API_DEVICE_ID, id);
        return id;
    }

    // ==================== PROF-011/012 ====================

    @Test(priority = 11, description = "PROF-011: Notifications tab opens, lists notifications (title and date) and goes "
            + "back to the Profile tab")
    public void notifications() {
        ProfilePage p = profile();
        p.openNotifications();
        Assert.assertTrue(p.isNotificationsTabSelected(), "Notifications tab not selected");
        List<String> shown = p.visibleNotifications();
        log.info("Notifications: {}", shown);
        for (String n : shown) {
            Assert.assertTrue(n.matches(".+ \\| \\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"), "Notification without title or date: '" + n + "'");
        }
        p.openProfileSettingsTab();
        Assert.assertTrue(p.isLanguageSettingDisplayed(), "Profile tab after Notifications");
    }

    @Test(priority = 12, description = "PROF-012: Log out asks first; Cancel keeps the user signed in, OK goes to Welcome "
            + "as a guest (signed in again afterwards)")
    public void logout() {
        ProfilePage p = profile();
        p.tapLogout();
        Assert.assertTrue(p.isLogoutConfirmationDisplayed(), "No 'Are you sure you want to logout?' dialog");
        p.cancelLogout();
        Assert.assertTrue(profile().isAuthenticatedProfileDisplayed(), "Cancel should keep the user signed in");
        p.tapLogout();
        p.confirmLogout();
        try {
            Assert.assertTrue(new WelcomePage(driver).isWelcomePageDisplayed(), "Welcome screen after Log out");
        } finally {
            loginIfLoggedOut();
        }
    }

    // ==================== helpers ====================

    @AfterMethod(alwaysRun = true)
    public void afterProfileTest(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            saveDump("FAILED-" + result.getMethod().getMethodName());
        }
        try {
            if (!APP.equals(driver.getCurrentPackage())) {
                driver.activateApp(APP);
            }
            loginIfLoggedOut();
            backToTabs();
        } catch (RuntimeException e) {
            log.warn("Could not return to the app after {}: {}", result.getMethod().getMethodName(), e.getMessage());
        }
    }

    /**
     * Leaves inner Profile screens (Change country, Change Password, Connected devices, Delete account: all have a
     * back arrow) and open dialogs, so a failed test does not leave the next one on the wrong screen.
     */
    private void backToTabs() {
        for (int i = 0; i < 4; i++) {
            boolean inner = !driver.findElements(AppiumBy.id(ID + "navigationIcon")).isEmpty()
                    || !driver.findElements(AppiumBy.id(ID + "actionButton2")).isEmpty()
                    || !driver.findElements(AppiumBy.id(ID + "renameFrame")).isEmpty();
            if (!inner) {
                return;
            }
            if (driver.isKeyboardShown()) {
                driver.hideKeyboard();
            }
            driver.navigate().back();
            sleep(800);
        }
    }

    /** A password the tests can set: letters and digits, 10 characters. */
    /** Six digits, like every app password (the Login password field keeps at most 6 characters). */
    /** The same value with its last character changed (a digit to the next digit), so its length stays the same. */
    private static String otherLastDigit(String value) {
        char last = value.charAt(value.length() - 1);
        char other = Character.isDigit(last) ? (char) ('0' + (last - '0' + 1) % 10) : (last == 'a' ? 'b' : 'a');
        return value.substring(0, value.length() - 1) + other;
    }

    private String newPassword() {
        String current = accountPassword();
        String candidate;
        do {
            candidate = String.format("%06d", random.nextInt(1_000_000));
        } while (candidate.equals(current));
        return candidate;
    }

    private boolean canLogIn(String password) {
        try {
            new AuthApi().loginJson(AuthApi.mobileLoginBody(accountUsername(), password), AuthApi.MOBILE_LOGIN_HEADERS);
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    /** Package of the app that came to the front within 15 s, or null if the TeamTV app stayed. */
    private String waitForOtherApp() {
        long end = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < end) {
            String pkg = driver.getCurrentPackage();
            if (pkg != null && !APP.equals(pkg)) {
                return pkg;
            }
            sleep(500);
        }
        return null;
    }

    /**
     * Brings the app back from the browser. Chrome may be showing its own dialog (e.g. "Download file again?" for
     * the Terms file): it is closed with Back (never "Download"), and activateApp is retried until the app is in front.
     */
    private void backToApp() {
        for (int i = 0; i < 4 && !APP.equals(driver.getCurrentPackage()); i++) {
            if (!driver.findElements(AppiumBy.id("com.android.chrome:id/negative_button")).isEmpty()) {
                log.info("Closing a Chrome dialog before going back to the app");
                driver.navigate().back();
                sleep(500);
            }
            driver.activateApp(APP);
            sleep(1500);
        }
        Assert.assertEquals(driver.getCurrentPackage(), APP, "The app did not come back from the browser");
    }

    /**
     * The address in Chrome's address bar, waiting up to 15 s for it. Chrome may come up on its Downloads page (left
     * there by the Terms file download): it is closed with its own Close button, which shows the page that opened.
     */
    private String browserUrl() {
        long end = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < end) {
            List<org.openqa.selenium.WebElement> bar = driver.findElements(AppiumBy.id("com.android.chrome:id/url_bar"));
            if (!bar.isEmpty() && !bar.get(0).getText().isBlank()) {
                return bar.get(0).getText();
            }
            List<org.openqa.selenium.WebElement> closeDownloads =
                    driver.findElements(AppiumBy.id("com.android.chrome:id/close_menu_id"));
            if (!closeDownloads.isEmpty()) {
                log.info("Chrome is on its Downloads page: closing it");
                closeDownloads.get(0).click();
            }
            sleep(1000);
        }
        return "";
    }

    private static String mask(String phone) {
        return phone.length() <= 3 ? "***" : phone.substring(0, 3) + "******";
    }

    private void saveDump(String name) {
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get("target", "ui-dumps");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path file = dir.resolve(name + ".xml");
            java.nio.file.Files.writeString(file, driver.getPageSource(), java.nio.charset.StandardCharsets.UTF_8);
            log.info("UI dump saved: {}", file.toAbsolutePath());
        } catch (Exception e) {
            log.warn("Could not save UI dump {}", name, e);
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
