
package am.teamtv.base;

import am.teamtv.driver.DriverManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public class BaseTest {

    private static final Logger log =
            LoggerFactory.getLogger(BaseTest.class);

    @BeforeMethod
    public void setUp() {

        log.info("Starting Android test");

        DriverManager.initializeDriver();
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {

        DriverManager.quitDriver();

        log.info("Android test finished");
    }
}
