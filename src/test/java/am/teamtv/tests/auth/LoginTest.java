
package am.teamtv.tests.auth;

import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.WelcomePage;
import am.teamtv.pages.LoginPage;
import am.teamtv.pages.ChannelsPage;

import io.appium.java_client.android.AndroidDriver;

import org.testng.Assert;
import org.testng.annotations.Test;

public class LoginTest extends BaseTest {

    @Test
    public void verifySuccessfulUsernameLogin() {

        AndroidDriver driver = DriverManager.getDriver();

        WelcomePage welcomePage = new WelcomePage(driver);

        // Verify the Welcome screen
        Assert.assertTrue(
                welcomePage.isWelcomePageDisplayed(),
                "Welcome screen was not displayed"
        );

        // Navigate to login
        LoginPage loginPage = welcomePage.openLogin();

        Assert.assertTrue(
                loginPage.isLoginPageDisplayed(),
                "Login screen was not displayed"
        );

        // Select username mode
        loginPage.switchToUsernameLogin();

        Assert.assertTrue(
                loginPage.isUsernameLoginMode(),
                "Username login mode was not displayed"
        );

        // Perform UI login
        loginPage.login(
                TestConfig.testUsername(),
                TestConfig.testPassword()
        );

        // Verify successful login
        ChannelsPage channelsPage = new ChannelsPage(driver);

        Assert.assertTrue(
                channelsPage.isChannelsScreenDisplayed(),
                "TV Channels screen was not displayed after login"
        );
    }
}
