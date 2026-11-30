package am.teamtv.tests.auth;

import am.teamtv.base.BaseGuestTest;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.*;
import am.teamtv.pages.components.*;


import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;


public class GuestProfileTest extends BaseGuestTest {

    @Test(
            priority = 1,
            description = "GUEST-021: Verify Guest Profile UI"
    )
    public void verifyGuestProfileUI() {

        log.info("========== GUEST-021: Guest Profile UI ==========");

        ProfilePage profile =
                new ProfilePage(DriverManager.getDriver());

        profile.openProfile();

        // Profile screen
        boolean profileDisplayed = profile.isProfileDisplayed();

        log.info("Profile screen displayed: {}", profileDisplayed);

        Assert.assertTrue(
                profileDisplayed,
                "Profile screen was not displayed"
        );

        // Personal information
        String tariffPlan = profile.getTariffPlan();
        String appVersion = profile.getAppVersion();

        log.info("Tariff plan: {}", tariffPlan);
        log.info("App version: {}", appVersion);

        Assert.assertEquals(
                tariffPlan,
                "Free",
                "Guest tariff plan should be Free"
        );

        Assert.assertFalse(
                appVersion.isBlank(),
                "App version should not be empty"
        );

        // Guest settings
        boolean languageDisplayed =
                profile.isLanguageSettingDisplayed();

        boolean countryDisplayed =
                profile.isCountrySettingDisplayed();

        boolean termsDisplayed =
                profile.isTermsSettingDisplayed();

        boolean privacyDisplayed =
                profile.isPrivacySettingDisplayed();

        boolean devModeDisplayed =
                profile.isDevModeDisplayed();

        log.info("Language setting displayed: {}", languageDisplayed);
        log.info("Change country displayed: {}", countryDisplayed);
        log.info("Terms & Conditions displayed: {}", termsDisplayed);
        log.info("Privacy policy displayed: {}", privacyDisplayed);
        log.info("Dev mode displayed: {}", devModeDisplayed);

        Assert.assertTrue(
                languageDisplayed,
                "Language setting is missing"
        );

        Assert.assertTrue(
                countryDisplayed,
                "Change country setting is missing"
        );

        Assert.assertTrue(
                termsDisplayed,
                "Terms & Conditions setting is missing"
        );

        Assert.assertTrue(
                privacyDisplayed,
                "Privacy policy setting is missing"
        );

        Assert.assertTrue(
                devModeDisplayed,
                "Dev mode setting is missing"
        );

        boolean settingsEnabled =
                profile.areGuestSettingsEnabled();

        log.info("Guest settings enabled: {}", settingsEnabled);

        Assert.assertTrue(
                settingsEnabled,
                "One or more Guest settings are disabled"
        );

        // Guest authentication options
        boolean signUpDisplayed =
                profile.isSignUpDisplayed();

        boolean loginDisplayed =
                profile.isGuestLoginDisplayed();

        log.info("Sign Up displayed: {}", signUpDisplayed);
        log.info("Log In displayed: {}", loginDisplayed);

        Assert.assertTrue(
                signUpDisplayed,
                "Sign Up option is missing"
        );

        Assert.assertTrue(
                loginDisplayed,
                "Log In option is missing"
        );

        // Guest restrictions
        boolean logoutAbsent =
                profile.isLogoutAbsent();

        log.info("Logout absent for Guest: {}", logoutAbsent);

        Assert.assertTrue(
                logoutAbsent,
                "Logout should not be available for Guest users"
        );

        log.info("========== GUEST-021 PASSED ==========");
    }

    @Test(
            priority = 2,
            description = "GUEST-022: Verify Guest Notifications tab navigation"
    )
    public void verifyGuestNotificationsNavigation() {

        log.info("========== GUEST-022: Notifications Navigation ==========");

        ProfilePage profile =
                new ProfilePage(DriverManager.getDriver());

        profile.openProfile();

        Assert.assertTrue(
                profile.isProfileDisplayed(),
                "Profile screen was not displayed"
        );

        log.info("Profile opened successfully");

        profile.openNotifications();

        boolean notificationsSelected =
                profile.isNotificationsTabSelected();

        log.info("Notifications tab selected: {}", notificationsSelected);

        Assert.assertTrue(
                notificationsSelected,
                "Notifications tab was not selected"
        );

        log.info("GUEST-022 passed: Notifications tab opened successfully");
    }

    @Test(
            priority = 3,
            description = "GUEST-023: Verify Guest language switching"
    )
    public void verifyGuestLanguageSwitching() {

        log.info("========== GUEST-023: Guest Language Switching ==========");

        ProfilePage profile = new ProfilePage(DriverManager.getDriver());

        profile.openProfile();

        Assert.assertTrue(
                profile.isProfileDisplayed(),
                "Guest Profile is not displayed"
        );

        profile.openLanguageSettings();

        Assert.assertTrue(
                profile.isLanguageOptionsDisplayed(),
                "Language options are not displayed"
        );

        // Verify all available languages dynamically.
        for (ProfilePage.Language language : ProfilePage.Language.values()) {

            String title = profile.getLanguageTitle(language);
            boolean enabled = profile.isLanguageOptionEnabled(language);

            log.info(
                    "Language option: {}, title: '{}', enabled: {}",
                    language, title, enabled
            );

            Assert.assertFalse(
                    title.isBlank(),
                    "Language title is empty: " + language
            );

            Assert.assertTrue(
                    enabled,
                    "Language option is disabled: " + language
            );
        }

        // Save the current language so the test does not
        // permanently modify application settings.
        ProfilePage.Language originalLanguage =
                profile.getSelectedLanguage();

        log.info("Original language: {}", originalLanguage);

        // Select a different language regardless of the
        // application's initial language.
        ProfilePage.Language targetLanguage =
                originalLanguage == ProfilePage.Language.RUSSIAN
                        ? ProfilePage.Language.ARMENIAN
                        : ProfilePage.Language.RUSSIAN;

        try {

            log.info("Switching language to: {}", targetLanguage);

            profile.selectLanguage(targetLanguage);

            ProfilePage.Language actualLanguage =
                    profile.getSelectedLanguage();

            log.info("Selected language after switch: {}", actualLanguage);

            Assert.assertEquals(
                    actualLanguage,
                    targetLanguage,
                    "Selected language does not match the requested language"
            );

            log.info("Language selection verified successfully");

        } finally {

            log.info("Restoring original language: {}", originalLanguage);

            profile.selectLanguage(originalLanguage);

            Assert.assertEquals(
                    profile.getSelectedLanguage(),
                    originalLanguage,
                    "Original language was not restored"
            );

            profile.closeLanguageSettings();

            log.info("Original language restored successfully");
        }

        log.info("========== GUEST-023 PASSED ==========");
    }

    @Test(
            priority = 4,
            description = "GUEST-024: Verify Guest Change Country screen and search"
    )
    public void verifyGuestCountrySettings() {

        log.info("========== GUEST-024: Change Country ==========");

        ProfilePage profile = new ProfilePage(
                DriverManager.getDriver()
        );

        profile.openProfile();

        Assert.assertTrue(
                profile.isProfileDisplayed(),
                "Guest Profile is not displayed"
        );

        profile.openCountrySettings();

        try {

            Assert.assertTrue(
                    profile.isCountryScreenDisplayed(),
                    "Change Country screen is not displayed"
            );

            log.info("Change Country screen opened successfully");

            List<String> countries = profile.getVisibleCountries();

            log.info("Visible countries: {}", countries);

            Assert.assertFalse(
                    countries.isEmpty(),
                    "No countries are displayed"
            );

            String selectedCountry = profile.getSelectedCountry();

            log.info("Currently selected country: {}", selectedCountry);

            Assert.assertFalse(
                    selectedCountry.isBlank(),
                    "Selected country name is empty"
            );

            Assert.assertTrue(
                    countries.contains(selectedCountry),
                    "Selected country is not in the visible country list"
            );

            // Choose a different country from actual UI data.
            String searchTarget = countries.stream()
                    .filter(name -> !name.equals(selectedCountry))
                    .findFirst()
                    .orElseThrow(() ->
                            new AssertionError(
                                    "No alternative country available for search"
                            )
                    );

            log.info("Searching for country: {}", searchTarget);

            profile.searchCountry(searchTarget);

            List<String> searchResults =
                    profile.getVisibleCountries();

            log.info("Country search results: {}", searchResults);

            Assert.assertTrue(
                    searchResults.contains(searchTarget),
                    "Search results do not contain: " + searchTarget
            );

            for (String result : searchResults) {

                Assert.assertTrue(
                        result.toLowerCase(java.util.Locale.ROOT)
                                .contains(
                                        searchTarget.toLowerCase(
                                                java.util.Locale.ROOT
                                        )
                                ),
                        "Unexpected country in search results: " + result
                );
            }

            log.info("Country search verified successfully");

            profile.clearCountrySearch();

            // After clearing the search, the original selection
            // should still be present.
            String countryAfterSearch =
                    profile.getSelectedCountry();

            log.info(
                    "Selected country after searching: {}",
                    countryAfterSearch
            );

            Assert.assertEquals(
                    countryAfterSearch,
                    selectedCountry,
                    "Selected country changed without confirmation"
            );

            boolean submitEnabled =
                    profile.isCountrySubmitEnabled();

            log.info("Submit button enabled: {}", submitEnabled);

            Assert.assertTrue(
                    submitEnabled,
                    "Submit button is disabled"
            );

        } finally {

            // No country is submitted or modified by this test.
            profile.returnToProfileFromCountry();

            log.info("Returned to Profile");

        }

        Assert.assertTrue(
                profile.isProfileDisplayed(),
                "Failed to return to Guest Profile"
        );

        log.info("========== GUEST-024 PASSED ==========");
    }

}
