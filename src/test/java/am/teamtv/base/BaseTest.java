package am.teamtv.base;

import am.teamtv.driver.DriverManager;
import am.teamtv.config.TestConfig;
import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.WelcomePage;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.ITestContext;
import org.testng.annotations.BeforeSuite;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

public class BaseTest {

    protected final Logger log =
            LoggerFactory.getLogger(getClass());

    private static final String DEV = "https://ttv-dev.teamcloud.am";

    @BeforeSuite(alwaysRun = true)
    @Parameters("regressionEnvironment")
    public void checkRegressionEnvironment(@Optional("") String environment) {
        if ("dev".equals(environment)) {
            Assert.assertEquals(TestConfig.apiBaseUrl(), DEV, "Full regression requires the DEV API");
        }
    }

    @BeforeClass(alwaysRun = true)
    public void setUp(ITestContext context) {

        log.info("========== Starting test class: {} ==========",
                getClass().getSimpleName());

        try {
            log.info("Initializing Appium driver.");

            DriverManager.initializeDriver();
            if ("dev".equals(context.getSuite().getParameter("regressionEnvironment"))) {
                prepareDevSession("true".equals(context.getCurrentXmlTest().getParameter("startOnWelcome")));
            }

            log.info("Appium driver initialized successfully.");

        } catch (Exception e) {
            log.error("Failed to initialize test class.", e);
            throw e;
        }
    }

    private void prepareDevSession(boolean startOnWelcome) {
        var driver = DriverManager.getDriver();
        driver.activateApp(TestConfig.appiumAppPackage());
        var wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        // The debug server label can be underneath the Android status bar.
        driver.setSetting("allowInvisibleElements", true);
        try {
            By label = By.xpath("//*[@resource-id='tv.mediastage.beetv:id/urlTv']");
            String server = wait.until(d -> d.findElement(label)).getAttribute("text");
            Assert.assertEquals(server, DEV, "Switch the app to DEV before regression");
        } finally {
            driver.setSetting("allowInvisibleElements", false);
        }
        if (!startOnWelcome) return;
        WelcomePage welcome = new WelcomePage(driver);
        By tabs = By.id("tv.mediastage.beetv:id/bottomPanelLayout");
        wait.until(d -> welcome.isWelcomePageVisibleNow() || !d.findElements(tabs).isEmpty());
        if (!welcome.isWelcomePageVisibleNow()) {
            ProfilePage profile = new ProfilePage(driver);
            profile.openProfile();
            Assert.assertTrue(profile.isAuthenticatedProfileDisplayed(), "Expected a signed-in test account");
            profile.logout();
            wait.until(d -> welcome.isWelcomePageVisibleNow());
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
