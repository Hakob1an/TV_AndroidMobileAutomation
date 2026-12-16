package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;
import java.util.ArrayList;
import java.time.Duration;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.WebDriverWait;

public class ProfilePage extends BasePage {

    private static final String APP_ID = "tv.mediastage.beetv:id/";

    public enum Language {
        ARMENIAN("armLayout", "lang1Title"),
        RUSSIAN("rusLayout", "lang2Title"),
        ENGLISH("engLayout", "lang3Title");

        private final String layoutId;
        private final String titleId;

        Language(String layoutId, String titleId) {
            this.layoutId = layoutId;
            this.titleId = titleId;
        }

        public String getLayoutId() {
            return layoutId;
        }

        public String getTitleId() {
            return titleId;
        }
    }

    // ==================== Locators ====================

    private final By profileTab =
            AppiumBy.id(APP_ID + "profileTab");

    private final By profileContainer =
            AppiumBy.id(APP_ID + "tabs_profile_container");

    // Personal information

    private final By userId =
            AppiumBy.id(APP_ID + "idTV");

    private final By tariffPlan =
            AppiumBy.id(APP_ID + "tariffPlanTV");

    private final By appVersion =
            AppiumBy.id(APP_ID + "appVersionTV");

    // Settings

    private final By languageSetting =
            AppiumBy.id(APP_ID + "select_lang_layout");

    private final By countrySetting =
            AppiumBy.id(APP_ID + "changeRegionLayout");

    private final By termsSetting =
            AppiumBy.id(APP_ID + "termsOfServiceLayout");

    private final By privacySetting =
            AppiumBy.id(APP_ID + "privacyPolicyLayout");

    private final By devModeSetting =
            AppiumBy.id(APP_ID + "devMode");

    // Country selection screen

    private final By countryList =
            AppiumBy.id(APP_ID + "countriesRV");

    private final By countrySearch =
            AppiumBy.id(APP_ID + "inputEt");

    private final By countryTitles =
            AppiumBy.id(APP_ID + "titleTV");

    private final By selectedCountryIcon =
            AppiumBy.id(APP_ID + "selectedIcon");

    private final By countrySubmit =
            AppiumBy.id(APP_ID + "submitButtonTV");

    private final By countryBack =
            AppiumBy.id(APP_ID + "navigationIcon");

    // Guest authentication

    private final By loginContainer =
            AppiumBy.id(APP_ID + "loginContainer");

    private final By signUpButton =
            AppiumBy.id(APP_ID + "btnSignUp");

    private final By loginButton =
            AppiumBy.id(APP_ID + "btnLogIn");

    // Authenticated user

    private final By logoutButton =
            AppiumBy.id(APP_ID + "signoutButton");

    // Profile tabs

    private final By profileSettingsTab =
            AppiumBy.accessibilityId("Profile");

    private final By notificationsTab =
            AppiumBy.accessibilityId("Notifications");

    // ==================== Constructor ====================

    public ProfilePage(AndroidDriver driver) {
        super(driver);
    }

    // ==================== Navigation ====================

    public void openProfile() {

        // The container also exists on nested Profile screens (e.g. Change Country).
        // Only skip navigation when the actual settings page is visible.
        if (isVisibleNow(profileContainer) && isVisibleNow(languageSetting)) {
            return;
        }

        if (!isVisibleNow(profileContainer)) {
            tap(profileTab);
        }

        // Wait for either settings or the selected Notifications tab to load.
        wait.until(d -> isVisibleNow(languageSetting)
                || (isVisibleNow(notificationsTab) && isNotificationsTabSelected()));

        if (isVisibleNow(notificationsTab) && isNotificationsTabSelected()) {
            tap(profileSettingsTab);
        }

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        languageSetting
                )
        );
    }

    // ==================== Verification ====================

    public boolean isProfileDisplayed() {
        return isDisplayed(profileContainer);
    }

    public boolean isAuthenticatedProfileDisplayed() {
        return isProfileDisplayed() && isDisplayed(userId);
    }

    public String getUserId() {
        return waitForVisible(userId)
                .getText()
                .trim();
    }

    public String getTariffPlan() {
        return waitForVisible(tariffPlan)
                .getText()
                .trim();
    }

    public String getAppVersion() {
        return waitForVisible(appVersion)
                .getText()
                .trim();
    }

    // ==================== Guest Settings ====================

    public boolean isLanguageSettingDisplayed() {
        return isDisplayed(languageSetting);
    }

    public boolean isCountrySettingDisplayed() {
        return isDisplayed(countrySetting);
    }

    public boolean isTermsSettingDisplayed() {
        return isDisplayed(termsSetting);
    }

    public boolean isPrivacySettingDisplayed() {
        return isDisplayed(privacySetting);
    }

    public boolean isDevModeDisplayed() {
        return isDisplayed(devModeSetting);
    }

    public boolean areGuestSettingsDisplayed() {
        return isLanguageSettingDisplayed()
                && isCountrySettingDisplayed()
                && isTermsSettingDisplayed()
                && isPrivacySettingDisplayed()
                && isDevModeDisplayed();
    }

    public boolean areGuestSettingsEnabled() {
        return driver.findElement(languageSetting).isEnabled()
                && driver.findElement(countrySetting).isEnabled()
                && driver.findElement(termsSetting).isEnabled()
                && driver.findElement(privacySetting).isEnabled();
    }

    // ==================== Language Settings ====================

    private By languageLayout(Language language) {
        return AppiumBy.id(
                APP_ID + language.getLayoutId()
        );
    }

    private By languageTitle(Language language) {
        return AppiumBy.id(
                APP_ID + language.getTitleId()
        );
    }

    public void openLanguageSettings() {

        openProfile();

        if (isLanguageOptionsDisplayed()) {
            return;
        }

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        languageSetting
                )
        ).click();

        wait.until(driver ->
                isLanguageOptionsDisplayed()
        );
    }

    public boolean isLanguageOptionsDisplayed() {

        for (Language language : Language.values()) {

            if (!isDisplayed(languageLayout(language))) {
                return false;
            }
        }

        return true;
    }

    public String getLanguageTitle(Language language) {

        openLanguageSettings();

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        languageTitle(language)
                )
        ).getText().trim();
    }

    public boolean isLanguageOptionEnabled(Language language) {

        openLanguageSettings();

        return driver.findElement(
                languageLayout(language)
        ).isEnabled();
    }

    /**
     * Detects the selected language using the checkmark
     * displayed inside the corresponding language row.
     *
     * The supplied XML confirms this structure for English.
     * Verify the same structure for other languages during
     * device execution.
     */
    public boolean isLanguageSelected(Language language) {
        openLanguageSettings();

        // Check the selection indicator inside the requested row, not generic icons.
        By checkedIcon = AppiumBy.xpath(
                ".//*[@resource-id and contains(@resource-id, 'LangCheckedIcon')]"
        );
        try {
            WebElement row = driver.findElement(languageLayout(language));
            return row.findElements(checkedIcon).stream().anyMatch(WebElement::isDisplayed);
        } catch (StaleElementReferenceException e) {
            // Try once more with a newly located row after a locale refresh.
            WebElement row = driver.findElement(languageLayout(language));
            return row.findElements(checkedIcon).stream().anyMatch(WebElement::isDisplayed);
        }
    }

    public Language getSelectedLanguage() {

        openLanguageSettings();

        Language selected = null;

        for (Language language : Language.values()) {

            if (isLanguageSelected(language)) {

                if (selected != null) {
                    throw new IllegalStateException(
                            "Multiple languages appear selected"
                    );
                }

                selected = language;
            }
        }

        if (selected == null) {
            throw new IllegalStateException(
                    "No selected language found in Profile"
            );
        }

        return selected;
    }

    public void selectLanguage(Language language) {

        if (language == null) {
            throw new IllegalArgumentException(
                    "Language must not be null"
            );
        }

        openLanguageSettings();

        if (isLanguageSelected(language)) {
            return;
        }

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        languageLayout(language)
                )
        ).click();

        // Language selection may update or rebuild the Profile UI.
        // Locate elements again rather than reusing old WebElements.

        openLanguageSettings();

        wait.until(driver ->
                isLanguageSelected(language)
        );
    }

    public void closeLanguageSettings() {

        if (!isLanguageOptionsDisplayed()) {
            return;
        }

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        languageSetting
                )
        ).click();

        wait.until(driver ->
                !isLanguageOptionsDisplayed()
        );
    }

    // ==================== Country Settings ====================

    public void openCountrySettings() {
        openProfile();
        wait.until(ExpectedConditions.elementToBeClickable(countrySetting)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(countryList));
    }

    public boolean isCountryScreenDisplayed() {
        return isDisplayed(countryList)
                && isDisplayed(countrySearch)
                && isDisplayed(countrySubmit);
    }

    /**
     * Fetches a fresh snapshot of the currently rendered country rows.
     * RecyclerView recycles views while filtering, so retry the WHOLE read
     * when an element becomes stale. Never keep country WebElements between calls.
     */
    public List<String> getVisibleCountries() {
        WebDriverWait listWait = new WebDriverWait(driver, Duration.ofSeconds(15));
        listWait.ignoring(StaleElementReferenceException.class);

        return listWait.until(d -> {
            List<String> names = new ArrayList<>();
            for (WebElement item : d.findElements(countryTitles)) {
                if (item.isDisplayed()) {
                    String name = item.getText().trim();
                    if (!name.isBlank()) {
                        names.add(name);
                    }
                }
            }
            return names.isEmpty() ? null : names;
        });
    }

    /** Reads the country with selectedIcon, not a fixed row or country name. */
    public String getSelectedCountry() {
        By selectedTitle = AppiumBy.xpath(
                "//*[@resource-id='" + APP_ID + "countriesRV']" +
                        "/*[.//*[@resource-id='" + APP_ID + "selectedIcon']]" +
                        "//*[@resource-id='" + APP_ID + "titleTV']"
        );

        WebDriverWait selectionWait = new WebDriverWait(driver, Duration.ofSeconds(15));
        selectionWait.ignoring(StaleElementReferenceException.class);
        return selectionWait.until(d -> {
            WebElement title = d.findElement(selectedTitle);
            String value = title.getText().trim();
            return value.isBlank() ? null : value;
        });
    }

    /** Search with a locator-based wait; never poll a changing list of cached rows. */
    public void searchCountry(String countryName) {
        if (countryName == null || countryName.isBlank()) {
            throw new IllegalArgumentException("Country search text cannot be empty");
        }

        WebElement searchField = wait.until(
                ExpectedConditions.elementToBeClickable(countrySearch));
        searchField.clear();
        searchField.sendKeys(countryName);

        By matchingTitle = AppiumBy.xpath(
                "//*[@resource-id='" + APP_ID + "countriesRV']" +
                        "//*[@resource-id='" + APP_ID + "titleTV' and @text=" +
                        xpathLiteral(countryName) + "]"
        );
        WebDriverWait searchWait = new WebDriverWait(driver, Duration.ofSeconds(15));
        searchWait.ignoring(StaleElementReferenceException.class);
        searchWait.until(ExpectedConditions.visibilityOfElementLocated(matchingTitle));
    }

    public void clearCountrySearch() {
        wait.until(ExpectedConditions.elementToBeClickable(countrySearch)).clear();
        if (driver.isKeyboardShown()) {
            driver.hideKeyboard();
        }
        // Do not assume the old selected row is visible immediately.
        WebDriverWait clearWait = new WebDriverWait(driver, Duration.ofSeconds(15));
        clearWait.ignoring(StaleElementReferenceException.class);
        // An empty field reports its hint ("Search...") as text, so only the list size shows the search is cleared.
        clearWait.until(d -> d.findElement(countryList).findElements(countryTitles).size() > 1);
    }

    private String xpathLiteral(String text) {
        if (!text.contains("'")) {
            return "'" + text + "'";
        }
        if (!text.contains("\"")) {
            return "\"" + text + "\"";
        }
        String[] parts = text.split("'", -1);
        return "concat('" + String.join("', \"'\", '", parts) + "')";
    }

    public boolean isCountrySubmitEnabled() {
        return driver.findElement(countrySubmit).isEnabled();
    }

    public void returnToProfileFromCountry() {
        wait.until(ExpectedConditions.elementToBeClickable(countryBack)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(languageSetting));
    }

    // ==================== Guest Authentication ====================

    public RegistrationPage openGuestSignUp() {
        tap(signUpButton);
        return new RegistrationPage(driver);
    }

    public LoginPage openGuestLogin() {
        // A hidden copy of btnLogIn may belong to another screen in the hierarchy.
        WebElement button = wait.until(ExpectedConditions.refreshed(d ->
                d.findElements(loginButton).stream()
                        .filter(b -> b.isDisplayed() && b.isEnabled())
                        .findFirst().orElse(null)
        ));
        // The button is one line, "Do you already have an account? Log In": only the "Log In" words at its end
        // open the Login screen, so tap there rather than in the middle.
        Rectangle r = button.getRect();
        int x = r.getX() + r.getWidth() - Math.max(10, r.getWidth() / 12);
        int y = r.getY() + r.getHeight() / 2;
        tapAt(x, y);
        return new LoginPage(driver);
    }

    public boolean isGuestLoginDisplayed() {
        return isDisplayed(loginContainer)
                && isDisplayed(loginButton);
    }

    public boolean isSignUpDisplayed() {
        return isDisplayed(signUpButton);
    }

    public boolean areGuestAuthenticationOptionsDisplayed() {
        return isGuestLoginDisplayed()
                && isSignUpDisplayed();
    }

    // ==================== Guest Restrictions ====================

    public boolean isLogoutAbsent() {
        return driver.findElements(logoutButton).isEmpty();
    }

    // ==================== Notifications ====================

    public void openNotifications() {

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        notificationsTab
                )
        ).click();
    }

    public boolean isNotificationsTabSelected() {

        WebElement tab = driver.findElement(
                notificationsTab
        );

        return Boolean.parseBoolean(
                tab.getAttribute("selected")
        );
    }

    // ==================== Signed-in rows ====================

    private final By username = AppiumBy.id(APP_ID + "loginInfoTV");
    private final By profileTitle = AppiumBy.id(APP_ID + "titleMain");
    private final By notificationsList = AppiumBy.id(APP_ID + "notificationsRV");

    /** Row ids of the signed-in Profile (resource ids of the tappable rows). */
    public static final List<String> SIGNED_IN_ROWS = List.of("select_lang_layout", "changeRegionLayout", "changePassLayout",
            "connectedDevicesLayout", "termsOfServiceLayout", "privacyPolicyLayout", "deleteAccountLayout", "signoutButton");

    public String getUsername() {
        return waitForVisible(username).getText().trim();
    }

    /** The screen title in the toolbar ("Profile" in English). */
    public String getTitle() {
        return waitForVisible(profileTitle).getText().trim();
    }

    /** Scrolls the Profile settings until the row with this resource id is shown; false if there is none. */
    public boolean scrollToRow(String rowId) {
        openProfile();
        try {
            driver.findElement(AppiumBy.androidUIAutomator("new UiScrollable(new UiSelector()"
                    + ".className(\"android.widget.ScrollView\")).scrollIntoView(new UiSelector()"
                    + ".resourceId(\"" + APP_ID + rowId + "\"))"));
        } catch (org.openqa.selenium.NoSuchElementException e) {
            return false;
        }
        return isVisibleNow(AppiumBy.id(APP_ID + rowId));
    }

    private void openRow(String rowId) {
        if (!scrollToRow(rowId)) {
            throw new AssertionError("Profile has no row '" + rowId + "'");
        }
        tap(AppiumBy.id(APP_ID + rowId));
    }

    public ChangePasswordPage openChangePassword() {
        openRow("changePassLayout");
        return new ChangePasswordPage(driver).waitUntilShown();
    }

    public ConnectedDevicesPage openConnectedDevices() {
        openRow("connectedDevicesLayout");
        return new ConnectedDevicesPage(driver).waitUntilShown();
    }

    public DeleteAccountPage openDeleteAccount() {
        openRow("deleteAccountLayout");
        return new DeleteAccountPage(driver).waitUntilShown();
    }

    /** Taps Terms &amp; Conditions (opens outside the app: a PDF download in the browser). */
    public void tapTerms() {
        openRow("termsOfServiceLayout");
    }

    /** Taps Privacy policy (opens telecomarmenia.am in the browser). */
    public void tapPrivacy() {
        openRow("privacyPolicyLayout");
    }

    /** Notifications shown now on the Notifications tab, as "title | date". */
    public List<String> visibleNotifications() {
        waitForVisible(notificationsList);
        List<String> out = new ArrayList<>();
        for (WebElement item : driver.findElements(AppiumBy.xpath("//*[@resource-id='" + APP_ID + "notificationsRV']/*"))) {
            List<WebElement> t = item.findElements(AppiumBy.id(APP_ID + "titleTV"));
            List<WebElement> d = item.findElements(AppiumBy.id(APP_ID + "dateTV"));
            if (!t.isEmpty()) {
                out.add(t.get(0).getText().trim() + " | " + (d.isEmpty() ? "" : d.get(0).getText().trim()));
            }
        }
        return out;
    }

    public boolean isNotificationsListShown() {
        return isVisibleNow(notificationsList);
    }

    public void openProfileSettingsTab() {
        tap(profileSettingsTab);
        waitForVisible(languageSetting);
    }

    public boolean isLogInOrSignUpShown() {
        return isVisibleNow(loginButton) || isVisibleNow(signUpButton);
    }

    // ==================== Logout ====================

    public boolean isLogoutButtonDisplayed() {

        scrollToLogoutButton();

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        logoutButton
                )
        ).isDisplayed();
    }

    public void tapLogout() {

        scrollToLogoutButton();

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        logoutButton
                )
        ).click();
    }

    private final By logoutDialogMessage =
            AppiumBy.id("tv.mediastage.beetv:id/msg_textview");

    private final By dialogOkButton =
            AppiumBy.id("tv.mediastage.beetv:id/actionButton1");

    private final By dialogCancelButton =
            AppiumBy.id("tv.mediastage.beetv:id/actionButton2");

    public boolean isLogoutConfirmationDisplayed() {
        return isDisplayed(logoutDialogMessage)
                && getText(logoutDialogMessage).trim().equals("Are you sure you want to logout?");
    }

    /** Taps OK in the "Are you sure you want to logout?" dialog. */
    public void confirmLogout() {
        waitForVisible(logoutDialogMessage);
        tap(dialogOkButton);
        waitUntilHidden(logoutDialogMessage);
    }

    /** Taps Cancel in the logout dialog; the user stays signed in. */
    public void cancelLogout() {
        waitForVisible(logoutDialogMessage);
        tap(dialogCancelButton);
        waitUntilHidden(logoutDialogMessage);
    }

    /** Opens Profile, taps Logout and confirms with OK. */
    public void logout() {
        openProfile();
        tapLogout();
        confirmLogout();
    }

    public void scrollToLogoutButton() {

        driver.findElement(
                AppiumBy.androidUIAutomator(
                        "new UiScrollable(new UiSelector()" +
                                ".className(\"android.widget.ScrollView\"))" +
                                ".scrollIntoView(new UiSelector()" +
                                ".resourceId(\"tv.mediastage.beetv:id/signoutButton\"))"
                )
        );
    }
}
