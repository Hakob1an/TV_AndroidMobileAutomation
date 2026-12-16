package am.teamtv.tests.vod;

import am.teamtv.api.SharedApiLogin;
import am.teamtv.api.VodApi;
import am.teamtv.config.TestConfig;
import am.teamtv.models.ApiSession;
import am.teamtv.pages.VodDetailsPage;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Purchase prompt for paid content. Runs on the main test account: on the free-VOD account nothing is paid.
 * Never confirms a purchase.
 */
public class VodPurchaseTest extends BaseVodTest {

    @Override
    protected String accountUsername() {
        return TestConfig.purchaseUsername();
    }

    @Override
    protected String accountPassword() {
        return TestConfig.purchasePassword();
    }

    @Override
    protected ApiSession apiSession() {
        return SharedApiLogin.purchaseSession();
    }

    @DataProvider(name = "allSections")
    public Object[][] allSections() {
        return new Object[][]{{MOVIES}, {CARTOONS}, {TV_SERIES}};
    }

    @Test(dataProvider = "allSections",
            description = "VOD-013: Something paid shows 'Watch' (series: 'Buy Season' if priced); tapping it opens the Payment sheet for that title with the API price and Pay; Back closes it (never paid)")
    public void verifyPaidAsksToBuy(String section) {
        Playable p = pickPlayable(section, false, i -> true);
        VodApi.Price price = vodApi().price(p.item().id());
        VodDetailsPage details = openDetails(p);
        if (p.isEpisode()) {
            // "Buy Season" only when the season has a price and is not bought yet; otherwise episodes one by one.
            VodApi.Season season = p.episode().season();
            boolean expected = vodApi().expectsBuySeason(season);
            Assert.assertEquals(details.isBuySeasonDisplayed(), expected, "'Buy Season' shown should be " + expected
                    + " (API season price " + season.price() + ", owned " + vodApi().seasonOwned(season) + ") for " + p.label());
        } else {
            // Movie / cartoon that is not available: "Watch" (available ones say "Watch Movie").
            Assert.assertEquals(details.getPlayButtonText(), "Watch", "Button of paid " + p.label());
        }
        Assert.assertEquals(startAndSee(p, details), PlayResult.PURCHASE, "Paid " + p.label() + " did not open the purchase dialog");

        String amount = price.price() % 1 == 0 ? String.valueOf((long) price.price()) : String.valueOf(price.price());
        String title = details.getPurchaseItemTitle();
        String priceLine = details.getPurchasePrice();
        log.info("VOD-013 [{}]: purchase dialog '{}' '{}' button '{}' (API price {} {})",
                section, title, priceLine, details.getPayButtonText(), amount, price.currency());
        Assert.assertEquals(VodApi.clean(title).toLowerCase(), p.item().displayTitle().toLowerCase(),
                "Purchase dialog is not for " + p.label());
        assertPrice(priceLine, amount);
        Assert.assertEquals(details.getPayButtonText(), "Pay", "No 'Pay' button in the purchase dialog");

        details.pressSystemBack();
        sleep(800);
        Assert.assertFalse(details.isPurchaseDialogDisplayed(), "Purchase dialog did not close with Back");
        Assert.assertTrue(details.isDisplayed(), "Details screen not shown after closing the purchase dialog");
        log.info("VOD-013 [{}] passed on {}", section, p.label());
    }

    /** The price line starts with the API amount, e.g. "100 ֏ / 24 hours". */
    private static void assertPrice(String priceLine, String amount) {
        Assert.assertTrue(priceLine.matches(java.util.regex.Pattern.quote(amount) + "(\\D.*)?"),
                "Purchase dialog price '" + priceLine + "' is not the API price " + amount);
    }

    @Test(description = "VOD-013b: 'Buy Season' shows for a priced season not bought yet and opens the Payment sheet with its price; a tap outside keeps it open, swiping down closes it;"
            + " a season without a price has no 'Buy Season' (episodes only)")
    public void verifyBuySeason() {
        java.util.function.Predicate<VodApi.Series> latin = s -> s.displayName().matches("[\\p{IsLatin}0-9 .,:!?&'’-]+");

        VodApi.Series priced = vodApi().series().stream().filter(latin)
                .filter(s -> s.seasons().stream().anyMatch(vodApi()::expectsBuySeason)).findFirst()
                .orElseThrow(() -> skip("API: no series with a priced season the user does not own"));
        VodApi.Season season = priced.seasons().stream().filter(vodApi()::expectsBuySeason).findFirst().orElseThrow();
        VodDetailsPage details = openViaSearch(TV_SERIES, priced.displayName(), priced.id());
        details.selectSeason(season.name());
        sleep(800);
        Assert.assertTrue(details.isBuySeasonDisplayed(),
                "No 'Buy Season' for " + priced.displayName() + " / " + season.name() + " (API price " + season.price() + ")");
        details.tapBuySeason();
        Assert.assertTrue(details.waitForPurchaseDialog(seconds(10)), "'Buy Season' did not open the purchase dialog");
        String amount = String.valueOf((long) season.price());
        String priceLine = details.getPurchasePrice();
        log.info("VOD-013b: {} / {} purchase dialog '{}' '{}' (API season price {})",
                priced.displayName(), season.name(), details.getPurchaseItemTitle(), priceLine, amount);
        Assert.assertFalse(details.getPurchaseItemTitle().isEmpty(), "Season purchase dialog shows no title");
        assertPrice(priceLine, amount);
        Assert.assertEquals(details.getPayButtonText(), "Pay", "No 'Pay' button in the season purchase dialog");

        // Same "Payment" sheet as the Shop's Buy sheet: a tap outside does not close it (expected, user 11 Dec),
        // swiping it down does. VOD-013 closes it with Back.
        details.tapOutsidePurchase();
        sleep(800);
        Assert.assertTrue(details.isPurchaseDialogDisplayed(), "Purchase sheet closed on a tap outside (the Shop's same sheet stays open)");
        Assert.assertTrue(details.swipePurchaseDown(), "Purchase sheet did not close when swiped down");
        Assert.assertTrue(details.isDisplayed(), "Details screen not shown after closing the purchase dialog");

        var free = vodApi().series().stream().filter(latin)
                .flatMap(s -> s.seasons().stream().filter(x -> !x.buyable() && !x.episodeIds().isEmpty())
                        .map(x -> java.util.Map.entry(s, x)))
                .findFirst();
        if (free.isEmpty()) {
            log.info("VOD-013b: API has no season without a price; that half is not checked");
        } else {
            backToVodRoot();
            details = openViaSearch(TV_SERIES, free.get().getKey().displayName(), free.get().getKey().id());
            details.selectSeason(free.get().getValue().name());
            sleep(800);
            Assert.assertFalse(details.isBuySeasonDisplayed(), "'Buy Season' shown for " + free.get().getKey().displayName()
                    + " / " + free.get().getValue().name() + ", which has no season price (episodes only)");
        }
        log.info("VOD-013b passed");
    }
}
