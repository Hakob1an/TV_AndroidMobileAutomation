
package am.teamtv.driver;

import am.teamtv.config.TestConfig;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;

public class DriverManager {

    private static final Logger log =
            LoggerFactory.getLogger(DriverManager.class);

    private static AndroidDriver driver;

    public static void initializeDriver() {

        if (driver != null) {
            throw new IllegalStateException(
                    "Android driver is already initialized"
            );
        }

        log.info("Initializing Android driver");


        UiAutomator2Options options = new UiAutomator2Options();

        options.setPlatformName(TestConfig.appiumPlatformName());
        options.setAutomationName(TestConfig.appiumAutomationName());
        options.setDeviceName(TestConfig.appiumDeviceName());
        options.setUdid(TestConfig.appiumUdid());
        options.setAppPackage(TestConfig.appiumAppPackage());

        options.setNoReset(TestConfig.appiumNoReset());

        options.setCapability(
                "appium:dontStopAppOnReset",
                TestConfig.appiumDontStopAppOnReset()
        );
        options.setCapability("appium:enableNotificationListener", true);

        options.setNewCommandTimeout(
                Duration.ofSeconds(
                        TestConfig.appiumNewCommandTimeout()
                )
        );

        try {
            driver = new AndroidDriver(
                    new URL(TestConfig.appiumServerUrl()),
                    options
            );

            log.info("Android driver initialized successfully");

        } catch (MalformedURLException e) {
            log.error("Invalid Appium server URL", e);

            throw new IllegalStateException(
                    "Invalid Appium server URL",
                    e
            );
        }
        driver.setSetting(
                io.appium.java_client.Setting.ENABLE_NOTIFICATION_LISTENER,
                true
        );
    }

    public static AndroidDriver getDriver() {

        if (driver == null) {
            throw new IllegalStateException(
                    "Android driver is not initialized"
            );
        }

        return driver;
    }

    public static void quitDriver() {

        if (driver != null) {

            log.info("Closing Android driver");

            driver.quit();
            driver = null;
        }
    }
}
