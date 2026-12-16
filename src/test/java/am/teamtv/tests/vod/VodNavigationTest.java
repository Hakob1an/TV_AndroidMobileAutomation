package am.teamtv.tests.vod;

import am.teamtv.api.VodApi;
import am.teamtv.pages.VodDetailsPage;
import am.teamtv.pages.components.PosterRows;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Moving around the VOD sections like a user: scrolling down through a section's rows, sideways through a row, and
 * opening a random poster; the same for the "Recommended" row of a movie. Random picks use a seed that is logged;
 * -Dvod.seed=... repeats a run's picks.
 */
public class VodNavigationTest extends BaseVodTest {

    /** Titles a row shows: the app asks for rows of 20 (categoriesWithMovies/{type}/20). */
    private static final int ROW_SIZE = 20;

    private final long seed = Long.getLong("vod.seed", System.nanoTime());
    private final Random random = new Random(seed);

    @DataProvider(name = "rowSections")
    public Object[][] rowSections() {
        return sectionRows(MOVIES, CARTOONS);
    }

    @Test(priority = 1, dataProvider = "rowSections",
            description = "VOD-032: Scrolling down a section shows the API's rows in order; scrolling a random row sideways shows its titles; a random poster opens its details")
    public void verifyScrollSectionRows(String section) {
        log.info("VOD-032 [{}]: random seed {}", section, seed);
        String type = apiType(section);
        openSection(section);
        PosterRows rows = new PosterRows(driver);

        List<String> shown = rows.scrollThroughRows();
        List<String> api = vodApi().rowNames(type);
        log.info("VOD-032 [{}]: rows on screen {}, API rows {}", section, shown, api);
        Assert.assertEquals(lower(shown), lower(api), section + ": rows on screen differ from the API's categories");

        String row = shown.get(random.nextInt(shown.size()));
        rows.bringRowIntoView(row);
        List<String> titles = rows.scrollThroughRow(row);
        // a row shows the category's first ROW_SIZE titles (the rest are under Show All, VOD-007)
        List<String> apiAll = distinct(vodApi().categoryTitles(type, row));
        List<String> apiTitles = apiAll.subList(0, Math.min(ROW_SIZE, apiAll.size()));
        log.info("VOD-032 [{}]: row '{}' shows {} titles {}, API first {} of {}: {}", section, row, titles.size(), titles,
                apiTitles.size(), apiAll.size(), apiTitles);
        Assert.assertFalse(titles.isEmpty(), section + ": row '" + row + "' shows no posters");
        Assert.assertEquals(lower(titles), lower(apiTitles), section + ": row '" + row + "' titles differ from the API's first "
                + ROW_SIZE);

        String pick = titles.get(random.nextInt(titles.size()));
        log.info("VOD-032 [{}]: opening '{}' from row '{}'", section, pick, row);
        VodDetailsPage details = rows.openFromRow(row, pick);
        Assert.assertEquals(VodApi.clean(details.getTitle()).toLowerCase(Locale.ROOT), pick.toLowerCase(Locale.ROOT),
                "Tapped '" + pick + "' in row '" + row + "' but another details page opened");
        log.info("VOD-032 [{}] passed: row '{}' -> '{}'", section, row, pick);
    }

    @Test(priority = 2, description = "VOD-032b: Scrolling the TV Series page shows every API series; a random series opens its series page")
    public void verifyScrollSeries() {
        log.info("VOD-032b: random seed {}", seed);
        openSection(TV_SERIES);
        PosterRows rows = new PosterRows(driver);
        List<String> shown = rows.scrollThroughGrid();
        log.info("VOD-032b: {} series on screen {}", shown.size(), shown);
        // a series with no episodes is rightly not on the page
        List<String> api = vodApi().series().stream()
                .filter(x -> x.seasons().stream().anyMatch(se -> !se.episodeIds().isEmpty()))
                .map(VodApi.Series::displayName).toList();
        log.info("VOD-032b: {} series in the API {}", api.size(), api);
        String pick = shown.get(random.nextInt(shown.size()));
        log.info("VOD-032b: opening '{}'", pick);
        VodDetailsPage details = rows.openFromGrid(pick);
        Assert.assertEquals(VodApi.clean(details.getTitle()).toLowerCase(Locale.ROOT), pick.toLowerCase(Locale.ROOT),
                "Tapped '" + pick + "' but another page opened");
        Assert.assertTrue(details.isSeasonTabsDisplayed(), "'" + pick + "' opened without season tabs");
        // checked after opening a series, so a missing series (BUG-VOD-06) does not hide whether opening works
        List<String> missing = api.stream().filter(x -> !lower(shown).contains(VodApi.clean(x).toLowerCase(Locale.ROOT))).toList();
        if (!missing.isEmpty()) {
            log.warn("VOD-032b: {} API series not on the page: {}", missing.size(), missing);
        }
        Assert.assertEquals(lower(shown), lower(api), "TV Series: the page shows " + shown.size() + " of the API's " + api.size()
                + " series (known: BUG-VOD-06); missing " + missing);

        log.info("VOD-032b passed on '{}'", pick);
    }

    @Test(priority = 3, dataProvider = "rowSections",
            description = "VOD-033: A movie's Recommended row shows titles and scrolls sideways; a random one opens its details; Back returns to the first movie")
    public void verifyRecommended(String section) {
        // The API returns a different random list on every call (also to the app), so the row is not compared with it.
        log.info("VOD-033 [{}]: random seed {}", section, seed);
        List<VodApi.VodItem> items = vodApi().items(apiType(section)).stream()
                .filter(i -> !i.displayTitle().isEmpty()).toList();
        VodApi.VodItem item = items.get(random.nextInt(items.size()));
        log.info("VOD-033 [{}]: '{}' (id {})", section, item.displayTitle(), item.id());

        VodDetailsPage details = openViaSearch(section, item.displayTitle(), item.id());
        Assert.assertTrue(details.isRecommendedDisplayed(), "'" + item.displayTitle() + "' shows no Recommended row");
        PosterRows rows = new PosterRows(driver);
        rows.bringRowFullyIntoView("Recommended", v -> details.scrollInfoDown());
        List<String> titles = rows.scrollThroughRow("Recommended");
        log.info("VOD-033 [{}]: Recommended shows {} titles {}", section, titles.size(), titles);
        Assert.assertFalse(titles.isEmpty(), "Recommended row of '" + item.displayTitle() + "' shows no titles");

        String pick = titles.get(random.nextInt(titles.size()));
        log.info("VOD-033 [{}]: opening '{}' from Recommended", section, pick);
        VodDetailsPage next = rows.openFromRow("Recommended", pick);
        Assert.assertEquals(VodApi.clean(next.getTitle()).toLowerCase(Locale.ROOT), pick.toLowerCase(Locale.ROOT),
                "Tapped '" + pick + "' in Recommended but another details page opened");

        driver.navigate().back();
        details.waitForOpen();
        Assert.assertEquals(VodApi.clean(details.getTitle()).toLowerCase(Locale.ROOT),
                item.displayTitle().toLowerCase(Locale.ROOT), "Back from '" + pick + "' did not return to '" + item.displayTitle() + "'");
        log.info("VOD-033 [{}] passed: '{}' -> '{}' -> back", section, item.displayTitle(), pick);
    }

    // ------------------------------------------------------------------

    private static List<String> lower(List<String> list) {
        return list.stream().map(s -> VodApi.clean(s).toLowerCase(Locale.ROOT)).toList();
    }

    /** Titles without repeats (a title can be in a row twice; the screen list is read without repeats). */
    private static List<String> distinct(List<String> list) {
        return new ArrayList<>(new LinkedHashSet<>(list.stream().map(VodApi::clean).filter(s -> !s.isEmpty()).toList()));
    }
}
