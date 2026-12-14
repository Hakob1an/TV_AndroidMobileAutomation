package am.teamtv.tests.vod;

import am.teamtv.base.BaseTest;
import am.teamtv.config.TestConfig;
import am.teamtv.driver.DriverManager;
import am.teamtv.pages.ProfilePage;
import am.teamtv.pages.VodPage;
import io.appium.java_client.android.AndroidDriver;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * Requires an existing authenticated session for an account without TeamTV Basic.
 * Run independently of the Guest suite; no dependency on a preceding login test.
 */
public class VodTest extends BaseTest {

    private VodPage vodPage;

    // BaseTest initializes the driver first; authentication is checked once per class.
    @BeforeClass(alwaysRun = true)
    public void prepareVodTest() {
        log.info("========== Preparing authenticated VOD test class ==========");

        AndroidDriver driver = DriverManager.getDriver();
        driver.activateApp(TestConfig.appiumAppPackage());

        ProfilePage profilePage = new ProfilePage(driver);
        profilePage.openProfile();

        Assert.assertTrue(
                profilePage.isAuthenticatedProfileDisplayed(),
                "Sign in with an account without TeamTV Basic before running VOD tests"
        );
        Assert.assertFalse(profilePage.getUserId().isBlank(),
                "Authenticated user ID is empty");

        vodPage = new VodPage(driver);
    }

    @Test(
            priority = 1,
            description = "VOD-001: Verify four VOD blocks and banner without TeamTV Basic"
    )
    public void verifyVodBlocksAndSubscriptionBanner() {
        log.info("========== VOD-001: VOD blocks and subscription banner ==========");
        log.info("Account precondition: authenticated, without TeamTV Basic");

        vodPage.openVod();

        Assert.assertTrue(vodPage.isVodDisplayed(), "VOD screen did not open");
        Assert.assertTrue(vodPage.isSubscriptionBannerDisplayed(),
                "TeamTV Basic banner should be displayed for an account without this subscription");
        Assert.assertEquals(vodPage.getBannerTitle(), "TeamTV Basic",
                "Incorrect subscription banner title");
        Assert.assertFalse(vodPage.getBannerPrice().isBlank(),
                "Subscription banner price is missing");
        log.info("TeamTV Basic banner displayed with price: {}", vodPage.getBannerPrice());

        Assert.assertTrue(vodPage.isMoviesBlockDisplayed(), "Movies block is missing");
        Assert.assertTrue(vodPage.isCartoonsBlockDisplayed(), "Cartoons block is missing");

        vodPage.scrollToLowerBlocks();

        Assert.assertTrue(vodPage.isTvSeriesBlockDisplayed(), "TV Series block is missing");
        Assert.assertTrue(vodPage.isMyListBlockDisplayed(), "My List block is missing");

        log.info("VOD-001 passed: all four blocks and the TeamTV Basic banner are displayed");
    }

    @Test(
            priority = 2,
            description = "VOD-002: Verify Movies block opens the Movies section"
    )
    public void verifyMoviesBlockNavigation() {
        verifySectionNavigation(vodPage::openMovies, "Movies");
    }

    @Test(
            priority = 3,
            description = "VOD-003: Verify Cartoons block opens the Cartoons section"
    )
    public void verifyCartoonsBlockNavigation() {
        verifySectionNavigation(vodPage::openCartoons, "Cartoons");
    }

    @Test(
            priority = 4,
            description = "VOD-004: Verify TV Series block opens the TV Series section"
    )
    public void verifyTvSeriesBlockNavigation() {
        verifySectionNavigation(vodPage::openTvSeries, "TV Series");
    }

    @Test(
            priority = 5,
            description = "VOD-005: Verify My List block opens the My list section"
    )
    public void verifyMyListBlockNavigation() {
        verifySectionNavigation(vodPage::openMyList, "My list");
    }

    private void verifySectionNavigation(Runnable openSection, String expectedTitle) {
        log.info("Verifying VOD block navigation: {}", expectedTitle);
        vodPage.openVod();

        Throwable failure = null;
        try {
            openSection.run();

            String actualTitle = vodPage.getSectionTitle();
            log.info("Opened VOD section: {}", actualTitle);

            Assert.assertEquals(actualTitle, expectedTitle,
                    "Incorrect section opened from the " + expectedTitle + " block");
            Assert.assertTrue(vodPage.isSectionContentDisplayed(),
                    expectedTitle + " content area was not displayed");
        } catch (RuntimeException | AssertionError e) {
            failure = e;
            throw e;
        } finally {
            try {
                vodPage.returnToVod();
                Assert.assertTrue(vodPage.isVodDisplayed(),
                        "VOD screen was not restored after leaving " + expectedTitle);
            } catch (RuntimeException | AssertionError cleanupFailure) {
                if (failure != null) {
                    failure.addSuppressed(cleanupFailure);
                    log.warn("Failed to return to VOD after {}", expectedTitle, cleanupFailure);
                } else {
                    throw cleanupFailure;
                }
            }
        }

        log.info("{} block navigation and return to VOD passed", expectedTitle);
    }
}
