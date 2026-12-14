package am.teamtv.tests.vod;

import am.teamtv.api.SharedApiLogin;
import am.teamtv.api.VodApi;
import am.teamtv.pages.VodDetailsPage;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Locale;

/** VOD browsing: sections, Show All, filter, search, My packages. Signed-in user. */
public class VodBrowseTest extends BaseVodTest {

    @Test(priority = 1, description = "VOD-006: Movies, Cartoons and TV Series show posters with titles")
    public void verifySectionsShowItems() {
        for (String section : List.of("Movies", "Cartoons", "TV Series")) {
            openSection(section);
            Assert.assertEquals(vod.getSectionTitle(), section, "Wrong section opened");
            List<String> titles = vod.getVisibleItemTitles();
            log.info("VOD-006: {} shows {}", section, titles);
            Assert.assertFalse(titles.isEmpty(), section + " shows no items");
            Assert.assertTrue(titles.stream().noneMatch(String::isBlank), section + " has an item without a title");
            backToVodRoot();
        }
        log.info("VOD-006 passed");
    }

    /** Show All rows exist in Movies and Cartoons; TV Series lists all series directly (VOD-007b). */
    @DataProvider(name = "showAllSections")
    public Object[][] showAllSections() {
        return new Object[][]{{MOVIES}, {CARTOONS}};
    }

    @Test(priority = 2, dataProvider = "showAllSections", description = "VOD-007: 'Show All' opens the full list of a row")
    public void verifyShowAll(String section) {
        openSection(section);
        Assert.assertTrue(vod.isShowAllDisplayed(), section + " section shows no 'Show All' within 10 s");
        String row = vod.getFirstRowTitle();
        vod.tapFirstShowAll();

        Assert.assertEquals(vod.getSectionTitle(), row, "Show All list title differs from the row title");
        List<String> titles = vod.getVisibleItemTitles();
        log.info("VOD-007 [{}]: '{}' -> {}", section, row, titles);
        Assert.assertFalse(titles.isEmpty(), "Show All list is empty");

        vod.goBack();
        Assert.assertEquals(vod.getSectionTitle(), section, "Back from Show All did not return to " + section);
        log.info("VOD-007 [{}] passed", section);
    }

    @Test(priority = 2, description = "VOD-007b: TV Series lists the series directly (no rows / Show All); they are API series")
    public void verifySeriesPage() {
        openSection(TV_SERIES);
        Assert.assertEquals(vod.getSectionTitle(), TV_SERIES, "Wrong section opened");
        Assert.assertFalse(vod.isShowAllDisplayed(), "TV Series shows 'Show All' (series have no category rows yet)");
        List<String> shown = vod.getVisibleItemTitles();
        List<String> apiNames = vodApi().series().stream().map(s -> s.displayName().toLowerCase(Locale.ROOT)).toList();
        log.info("VOD-007b: TV Series shows {}", shown);
        Assert.assertFalse(shown.isEmpty(), "TV Series shows no series");
        List<String> unknown = shown.stream()
                .filter(t -> !apiNames.contains(VodApi.clean(t).toLowerCase(Locale.ROOT))).toList();
        Assert.assertTrue(unknown.isEmpty(), "Shown but not in the API's series: " + unknown);
        log.info("VOD-007b passed");
    }

    /**
     * The filter is on the main VOD page and in every section, and lets you pick any category and genre
     * wherever you are: every start place x every category.
     */
    @DataProvider(name = "filterCases")
    public Object[][] filterCases() {
        List<Object[]> cases = new java.util.ArrayList<>();
        for (String from : List.of("VOD", MOVIES, CARTOONS, TV_SERIES)) {
            for (String category : List.of(MOVIES, CARTOONS, TV_SERIES)) {
                cases.add(new Object[]{from, category});
            }
        }
        return cases.toArray(new Object[0][]);
    }

    @Test(priority = 3, dataProvider = "filterCases",
            description = "VOD-008: Filter from anywhere: pick category + genre, results match the API; Clear removes the filter")
    public void verifyFilter(String from, String category) {
        String where = from + " -> " + category;
        if (!"VOD".equals(from)) {
            openSection(from);
        }
        Assert.assertTrue(vod.isFilterIconDisplayed(), "No filter icon on " + from);
        vod.openFilter();
        List<String> categories = vod.getFilterCategories();
        log.info("VOD-008 [{}]: categories {}", where, categories);
        // Categories are multi-select and a section's own category is preselected: start from a cleared filter.
        vod.clearFilter();
        sleep(800);
        vod.selectFilterCategory(category);
        sleep(1_000);
        List<String> genres = vod.getFilterGenres();
        log.info("VOD-008 [{}]: genres {}", where, genres);
        Assert.assertFalse(genres.isEmpty(), "Filter shows no genres for " + category);

        // Prefer a genre the API knows for this category, so the results can be compared.
        String type = apiType(category);
        // The genre list is the same for every category; TV Series has no genre categories in the API, so it
        // may get no match: then the app's results are only logged (nothing to compare them with).
        String genre = genres.stream().filter(g -> !vodApi().categoryTitles(type, g).isEmpty()).findFirst()
                .orElse(genres.get(0));
        List<String> apiTitles = vodApi().categoryTitles(type, genre).stream()
                .map(t -> t.toLowerCase(Locale.ROOT)).toList();
        vod.selectFilterGenre(genre);
        vod.applyFilter();

        List<String> active = vod.getActiveFilters();
        List<String> results = vod.getVisibleItemTitles();
        log.info("VOD-008 [{}]: genre '{}', active {}, results {}, API has {} titles", where, genre, active, results, apiTitles.size());
        Assert.assertEquals(active.stream().map(a -> a.toLowerCase(Locale.ROOT)).sorted().toList(),
                java.util.stream.Stream.of(category, genre).map(a -> a.toLowerCase(Locale.ROOT)).sorted().toList(),
                "Active filters should be exactly the chosen category and genre");
        if (!apiTitles.isEmpty()) {
            Assert.assertFalse(results.isEmpty(), "No results for " + category + " / " + genre
                    + " (API has " + apiTitles.size() + ")");
            List<String> notInApi = results.stream()
                    .filter(t -> !apiTitles.contains(VodApi.clean(t).toLowerCase(Locale.ROOT))).toList();
            Assert.assertTrue(notInApi.isEmpty(), "Results not in the API's '" + genre + "' " + category + ": " + notInApi);
        } else {
            log.warn("VOD-008 [{}]: API has no '{}' category for {}; results {} not compared", where, genre, category, results);
        }

        vod.openFilter();
        vod.clearFilter();
        vod.applyFilter();
        Assert.assertTrue(vod.getActiveFilters().isEmpty(), "Clear did not remove the active filters");
        log.info("VOD-008 [{}] passed with genre '{}'", where, genre);
    }

    /** Each search check runs in every section; series are searched by series name (that is what the API hints return). */
    @DataProvider(name = "searchSections")
    public Object[][] searchSections() {
        return new Object[][]{
                {"Movies", VodApi.MOVIE},
                {"Cartoons", VodApi.CARTOON},
                {"TV Series", VodApi.TV_SERIES}};
    }

    @Test(priority = 4, dataProvider = "searchSections",
            description = "VOD-009: Search in a section: suggestions match the API, search key shows results; nonsense shows the empty state")
    public void verifySearch(String section, String type) {
        String title = searchCandidate(type);
        String word = longestWord(title);
        List<String> hints = vodApi().searchHints(word, type);
        log.info("VOD-009 [{}]: API hints for '{}': {}", section, word, hints);
        Assert.assertFalse(hints.isEmpty(), "API search hint returns nothing for '" + word + "' (from '" + title + "')");

        openSearchIn(section);
        vod.typeSearch(word);
        List<String> shownHints = vod.getSearchHints();
        log.info("VOD-009 [{}]: suggestions while typing {}", section, shownHints);
        Assert.assertFalse(shownHints.isEmpty(), "No suggestion layer while typing '" + word + "' in " + section);
        List<String> apiHintsLower = hints.stream().map(h -> h.toLowerCase(Locale.ROOT)).toList();
        Assert.assertTrue(shownHints.stream().allMatch(h -> apiHintsLower.contains(h.toLowerCase(Locale.ROOT))),
                section + ": suggestions " + shownHints + " are not all in the API hints " + hints);

        vod.submitSearch();
        List<String> found = vod.waitForSearchResults();
        // UI problems after the search key are recorded and the test goes on, so the results and the empty state
        // are still checked; they fail the test at the end, all listed together. Checked before the test touches the
        // keyboard (hiding it may close the suggestion list itself).
        List<String> uiProblems = new java.util.ArrayList<>();
        if (!vod.searchHintsStayHidden(java.time.Duration.ofSeconds(3))) {
            uiProblems.add("suggestions " + vod.getSearchHints() + " still shown over the results after the search key");
        }
        if (vod.isKeyboardShown()) {
            uiProblems.add("keyboard still open after the search key");
        }

        // A fast user presses search before the suggestions load: they must not appear over the results afterwards.
        vod.typeAndSubmitAtOnce(word);
        vod.waitForSearchResults();
        if (!vod.searchHintsStayHidden(java.time.Duration.ofSeconds(5))) {
            uiProblems.add("suggestions " + vod.getSearchHints() + " shown over the results when search was pressed right after typing");
        }
        vod.hideKeyboardIfShown();
        log.info("VOD-009 [{}]: '{}' (from '{}') -> {}", section, word, title, found);
        Assert.assertFalse(found.isEmpty(), section + ": no results for '" + word + "'");
        Assert.assertTrue(found.stream().anyMatch(t -> t.toLowerCase(Locale.ROOT).contains(word.toLowerCase(Locale.ROOT))),
                section + ": no result contains '" + word + "': " + found);
        Assert.assertTrue(found.stream().anyMatch(t -> VodApi.clean(t).equalsIgnoreCase(title)),
                section + ": '" + title + "' not in the results " + found);
        Assert.assertTrue(found.stream().anyMatch(t -> apiHintsLower.contains(VodApi.clean(t).toLowerCase(Locale.ROOT))),
                section + ": none of the results " + found + " is in the API hints " + hints);

        vod.search("zzqx" + System.currentTimeMillis() % 1000);
        List<String> none = vod.waitForSearchResults();
        Assert.assertTrue(none.isEmpty(), section + ": nonsense query returned results: " + none);
        Assert.assertTrue(vod.isSearchEmptyStateDisplayed(), section + ": empty state not shown for a nonsense query");
        log.info("VOD-009 [{}]: empty state text '{}'", section, vod.getEmptyStateText());

        vod.closeSearch();
        Assert.assertFalse(vod.isSearchOpen(), "Search field still shown after closing search");
        Assert.assertTrue(uiProblems.isEmpty(), section + ": results and empty state are correct, but " + uiProblems);
        log.info("VOD-009 [{}] passed", section);
    }

    @Test(priority = 4, dataProvider = "searchSections",
            description = "VOD-009b: Picking a title from the suggestions shows it in the results and opens its details")
    public void verifySearchHintPick(String section, String type) {
        String title = searchCandidate(type);
        String word = longestWord(title);

        openSearchIn(section);
        vod.typeSearch(word);
        List<String> shownHints = vod.getSearchHints();
        log.info("VOD-009b [{}]: '{}' -> suggestions {}", section, word, shownHints);
        Assert.assertTrue(shownHints.stream().anyMatch(h -> h.equalsIgnoreCase(title)),
                section + ": '" + title + "' not among the suggestions " + shownHints);

        vod.tapSearchHint(title);
        List<String> found = vod.waitForSearchResults();
        log.info("VOD-009b [{}]: results after picking '{}': {}", section, title, found);
        Assert.assertTrue(vod.searchHintsStayHidden(java.time.Duration.ofSeconds(3)),
                "Suggestion layer still shown after picking a title");
        Assert.assertTrue(found.stream().anyMatch(t -> VodApi.clean(t).equalsIgnoreCase(title)),
                section + ": picked '" + title + "' not in the results " + found);

        VodDetailsPage details = vod.openSearchResult(title);
        Assert.assertEquals(VodApi.clean(details.getTitle()).toLowerCase(Locale.ROOT),
                title.toLowerCase(Locale.ROOT), section + ": details title differs from the picked title");
        log.info("VOD-009b [{}] passed on '{}'", section, title);
    }

    /**
     * A title from the API to search for in the section: movie/cartoon titles, series names for TV Series.
     * Needs a Latin word of 4+ letters, so the query types the same on any keyboard.
     */
    private String searchCandidate(String type) {
        List<String> titles = VodApi.TV_SERIES.equals(type)
                ? vodApi().series().stream().map(VodApi.Series::displayName).toList()
                : vodApi().items(type).stream().map(VodApi.VodItem::displayTitle).toList();
        return titles.stream()
                .filter(t -> longestWord(t).matches("[A-Za-z0-9]{4,}"))
                .filter(t -> titles.stream().filter(t::equalsIgnoreCase).count() == 1)
                .findFirst()
                .orElseThrow(() -> skip("API: no " + type + " title with a 4+ letter Latin word"));
    }

    @Test(priority = 5, description = "VOD-018: 'My packages' tab (TeamTV Basic users) lists owned VOD packages or an empty state")
    public void verifyMyPackages() {
        // Currently shown only to fixed users with a TeamTV Basic subscription (may change later).
        boolean hasBasic = vodApi().hasAllInOne(apiSession().subscriberId());
        boolean tabShown = vod.isMyPackagesTabDisplayed();
        log.info("VOD-018: API hasAllInOne {}, 'My packages' tab shown {}", hasBasic, tabShown);
        if (!hasBasic) {
            Assert.assertFalse(tabShown, "'My packages' tab shown although the API says the user has no TeamTV Basic");
            throw skip("User has no TeamTV Basic (API hasAllInOne=false): tab correctly hidden, contents not checked");
        }
        if (!tabShown) {
            throw skip("User has TeamTV Basic but no 'My packages' tab: maybe not a fixed user; check manually");
        }
        vod.openMyPackages();
        List<String> packages = vod.getMyPackageTitles();
        log.info("VOD-018: my packages {}", packages);
        Assert.assertTrue(!packages.isEmpty() || vod.isSearchEmptyStateDisplayed(),
                "My packages shows neither packages nor an empty state");
        Assert.assertTrue(packages.stream().noneMatch(String::isBlank), "A package has no title");
        vod.openSections();
        log.info("VOD-018 passed");
    }

    /** Longest word of 3+ letters in the title (search query); the whole title if there is none. */
    private static String longestWord(String title) {
        String best = "";
        for (String w : title.split("[^\\p{L}\\p{N}]+")) {
            if (w.length() >= 3 && w.length() > best.length()) {
                best = w;
            }
        }
        return best.isEmpty() ? title.trim() : best;
    }
}
