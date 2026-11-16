
package am.teamtv.base;

import am.teamtv.driver.AppStateManager;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.WelcomePage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public class BaseTest {

    private static final Logger log =
            LoggerFactory.getLogger(BaseTest.class);

    @BeforeMethod(alwaysRun = true)
    public void setUp() {

        log.info("Preparing Android test");

        // 1. Clear app data to ensure a clean state
        AppStateManager.resetAppState();

        // 2. Connect to Appium and initialize driver
        DriverManager.initializeDriver();

        // 3. Select English localization
        WelcomePage welcomePage =
                new WelcomePage(DriverManager.getDriver());

        welcomePage.selectEnglishLanguage();

        // 4. Verify language selection
        if (!welcomePage.isEnglishLanguageSelected()) {
            throw new IllegalStateException(
                    "Failed to configure TeamTV in English"
            );
        }

        log.info("Android test setup completed successfully");
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {

        log.info("Cleaning up Android test");

        try {
            // Close Appium session
            DriverManager.quitDriver();

        } finally {
            // Clear data after the test
            AppStateManager.resetAppState();
        }

        log.info("Android test cleanup completed");
    }
}
