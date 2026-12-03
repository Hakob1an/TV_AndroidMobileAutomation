package am.teamtv.base;

import am.teamtv.driver.DriverManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

public class BaseTest {

    protected final Logger log =
            LoggerFactory.getLogger(getClass());

    @BeforeClass(alwaysRun = true)
    public void setUp() {

        log.info("========== Starting test class: {} ==========",
                getClass().getSimpleName());

        try {
            log.info("Initializing Appium driver.");

            DriverManager.initializeDriver();

            log.info("Appium driver initialized successfully.");

        } catch (Exception e) {
            log.error("Failed to initialize test class.", e);
            throw e;
        }
    }

    @AfterClass(alwaysRun = true)
    public void tearDown() {

        log.info("Cleaning up test class: {}",
                getClass().getSimpleName());

        try {
            DriverManager.quitDriver();

            log.info("Appium driver closed successfully.");

        } catch (Exception e) {
            log.error("Failed to close Appium driver.", e);
            throw e;
        }
    }
}
