
package am.teamtv.tests.connection_checks;

import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;

import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.support.ui.WebDriverWait;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.time.Duration;

public class AppLaunchTest extends BaseTest {

    private static final Logger log =
            LoggerFactory.getLogger(AppLaunchTest.class);

    @Test
    public void verifyAppLaunch() {

        AndroidDriver driver = DriverManager.getDriver();
        String appPackage = TestConfig.appiumAppPackage();

        log.info("Launching TeamTV application");

        driver.activateApp(appPackage);

        WebDriverWait wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(20)
        );

        try {
            wait.until(d ->
                    appPackage.equals(driver.getCurrentPackage())
            );

        } catch (TimeoutException e) {

            String currentPackage = driver.getCurrentPackage();

            log.error(
                    "TeamTV did not reach the foreground. Current package: {}",
                    currentPackage
            );

            Assert.fail(
                    "TeamTV did not open within 20 seconds. " +
                            "Current package: " + currentPackage,
                    e
            );
        }

        log.info("TeamTV reached the foreground successfully");
    }
}
