package am.teamtv.tests.vod;

import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.pages.VodDetailsPage;
import am.teamtv.pages.VodPage;

import am.teamtv.api.SharedApiLogin;
import am.teamtv.api.VodApi;
import am.teamtv.config.TestConfig;
import am.teamtv.models.ApiSession;

import io.appium.java_client.AppiumBy;
import org.testng.Assert;
import org.openqa.selenium.By;
import org.openqa.selenium.ScreenOrientation;
import org.testng.ITestResult;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.time.Duration;
import java.util.List;
import java.util.function.Predicate;

/** Shared VOD helpers: back to the VOD screen, toasts, "does this play or ask to buy?". */
public abstract class BaseVodTest extends BaseAuthorizedTest {

    protected static final String ID = "tv.mediastage.beetv:id/";

    private static final By STOP_WATCHING = AppiumBy.xpath("//*[@text='Stop watching?']");
    private static final By DIALOG_OK = AppiumBy.id(ID + "actionButton1");
    private static final By PURCHASE = AppiumBy.id(ID + "purchaseParent");
    private static final By FILTER = AppiumBy.xpath("//*[@resource-id='" + ID + "titleTV' and @text='Filter']");

    protected VodPage vod;

    public enum PlayResult { PLAYER, PURCHASE, NOTHING }

    @BeforeMethod(alwaysRun = true)
    public void openVodScreen() {
        vod = new VodPage(driver);
        if (resetsBetweenTests()) {
            backToVodRoot();
        }
    }

    /**
     * True (default): every test starts and ends on the VOD main page. A class whose tests share one open screen
     * (e.g. one player for all checks of a section) returns false and handles its own state.
     */
    protected boolean resetsBetweenTests() {
        return true;
    }

    @AfterMethod(alwaysRun = true)
    public void leaveVod(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            saveUiDump("FAILED-" + result.getMethod().getMethodName());
        }
        if (!resetsBetweenTests()) {
            return;
        }
        try {
            backToVodRoot();
        } catch (RuntimeException e) {
            log.warn("Could not return to VOD after test", e);
        }
    }

    /**
     * Closes dialogs, the player, filter, filter results and search, and goes back until the VOD main page shows.
     * If that still fails (an unexpected screen), the app is restarted, so one broken test does not skip the rest.
     */
    protected void backToVodRoot() {
        try {
            tryBackToVodRoot();
        } catch (RuntimeException e) {
            log.warn("Could not reach the VOD main page ({}); restarting the app", e.getClass().getSimpleName());
            restartApp();
            tryBackToVodRoot();
        }
    }

    /** Kills and starts the app, then waits for its tabs. */
    protected void restartApp() {
        driver.terminateApp(APP_PACKAGE);
        sleep(2_000);
        driver.activateApp(APP_PACKAGE);
        long end = System.currentTimeMillis() + 30_000;
        while (System.currentTimeMillis() < end && driver.findElements(AppiumBy.id(ID + "vodTab")).isEmpty()) {
            chooseEnglishIfAsked();
            sleep(1_000);
        }
    }

    private static final String APP_PACKAGE = "tv.mediastage.beetv";

    private void tryBackToVodRoot() {
        for (int i = 0; i < 8; i++) {
            if (!driver.findElements(STOP_WATCHING).isEmpty()) {
                driver.findElement(DIALOG_OK).click();          // "Stop watching?" -> OK
                continue;
            }
            if (!driver.findElements(PURCHASE).isEmpty() || !driver.findElements(FILTER).isEmpty()) {
                driver.navigate().back();
                continue;
            }
            if (vod.isSearchOpen()) {
                vod.closeSearch();
                continue;
            }
            if (vod.isFilterResultDisplayed()) {
                driver.navigate().back();                       // filter results look like VOD (same title)
                sleep(700);
                continue;
            }
            if (vod.isVodDisplayed()) {
                break;                                          // VOD main screen (title "VOD")
            }
            boolean bottomBar = !driver.findElements(AppiumBy.id(ID + "vodTab")).isEmpty();
            boolean backArrow = !driver.findElements(AppiumBy.id(ID + "navigationIcon")).isEmpty();
            if (bottomBar && !backArrow) {
                break;                                          // another tab's main screen: openVod() switches
            }
            // Sub-screen (section, Show All, details, player): the bottom bar may still show, so go back.
            driver.navigate().back();
            sleep(700);
        }
        try {
            if (driver.getOrientation() != ScreenOrientation.PORTRAIT) {
                driver.rotate(ScreenOrientation.PORTRAIT);
            }
        } catch (RuntimeException e) {
            log.warn("Could not restore portrait", e);
        }
        if (vod.isVodDisplayed()) {
            vod.scrollToTop();
        } else {
            vod.openVod();
        }
    }

    /** Taps play and reports whether the full player or the purchase dialog opened. */
    protected PlayResult tapPlayAndSee(VodDetailsPage details) {
        return actAndSee(details, details::tapPlay);
    }

    /** Runs the action (Watch, an episode row) and reports whether the player or the purchase dialog opened. */
    protected PlayResult actAndSee(VodDetailsPage details, Runnable action) {
        action.run();
        // Waits up to 30 s, and logs how long it took: once a player took longer than 15 s to open.
        long start = System.currentTimeMillis();
        long end = start + 30_000;
        while (System.currentTimeMillis() < end) {
            if (details.isFullPlayerDisplayed()) {
                long took = (System.currentTimeMillis() - start) / 1000;
                if (took > 10) {
                    log.warn("Player took {} s to open", took);
                } else {
                    log.info("Player opened after {} s", took);
                }
                return PlayResult.PLAYER;
            }
            if (details.isPurchaseDialogDisplayed()) {
                return PlayResult.PURCHASE;
            }
            sleep(300);
        }
        saveUiDump("nothing-opened");
        try {
            java.nio.file.Files.write(java.nio.file.Paths.get("target", "ui-dumps", "nothing-opened.png"),
                    driver.getScreenshotAs(org.openqa.selenium.OutputType.BYTES));
        } catch (Exception ignored) {
            // diagnostics only
        }
        log.warn("Neither the player nor the purchase dialog opened within 30 s (target/ui-dumps/nothing-opened.png)");
        return PlayResult.NOTHING;
    }

    /** Leaves the full player: system Back, then OK on "Stop watching?" if it is asked. */
    protected void exitFullPlayer(VodDetailsPage details) {
        for (int i = 0; i < 3 && details.isFullPlayerDisplayed(); i++) {
            driver.navigate().back();
            sleep(700);
            if (!driver.findElements(STOP_WATCHING).isEmpty()) {
                driver.findElement(DIALOG_OK).click();
                sleep(700);
            }
        }
    }

    /** Opens a VOD section by name: Movies, Cartoons, TV Series, My list. */
    protected void openSection(String name) {
        switch (name) {
            case MOVIES -> vod.openMovies();
            case CARTOONS -> vod.openCartoons();
            case TV_SERIES -> vod.openTvSeries();
            case "My list" -> vod.openMyList();
            default -> throw new IllegalArgumentException(name);
        }
    }

    // ==================== API-driven picks ====================

    /** Sections and the API movieType behind them. */
    protected static final String MOVIES = "Movies";
    protected static final String CARTOONS = "Cartoons";
    protected static final String TV_SERIES = "TV Series";

    protected static String apiType(String section) {
        return switch (section) {
            case MOVIES -> VodApi.MOVIE;
            case CARTOONS -> VodApi.CARTOON;
            case TV_SERIES -> VodApi.TV_SERIES;
            default -> throw new IllegalArgumentException(section);
        };
    }

    /** VOD tests run on the free-VOD account (everything included); see accountUsername(). */
    @Override
    protected String accountUsername() {
        return TestConfig.vodUsername();
    }

    @Override
    protected String accountPassword() {
        return TestConfig.vodPassword();
    }

    /** API session of the account this class runs as (must match accountUsername()). */
    protected ApiSession apiSession() {
        return SharedApiLogin.vodSession();
    }

    private static final java.util.Map<Long, VodApi> VOD_APIS = new java.util.HashMap<>();

    /** VOD API for this class's account, one per account per run (its catalog and prices are cached). */
    protected synchronized VodApi vodApi() {
        ApiSession session = apiSession();
        return VOD_APIS.computeIfAbsent(session.subscriberId(), id -> new VodApi(session));
    }

    /**
     * Something to watch: a movie or cartoon (episode == null), or a series episode.
     * item is the API entry of what actually plays (the movie, or the episode).
     */
    protected record Playable(String section, VodApi.VodItem item, VodApi.Episode episode) {
        boolean isEpisode() {
            return episode != null;
        }

        /** Title searched for and shown on the details screen: the movie title or the series name. */
        String searchTitle() {
            return isEpisode() ? episode.series().displayName() : item.displayTitle();
        }

        String label() {
            return section + " '" + (isEpisode() ? episode.label() : item.displayTitle()) + "'";
        }
    }

    /**
     * A movie, cartoon or episode the API says is included (true) or must be bought (false) for this user.
     * Skips the test if the section has none.
     */
    /**
     * Series whose episodes the tests play when it is included for the user: it has more than one audio language, so
     * the audio checks (VOD-027/027b) run on TV Series too. If it is missing or not included, the first included
     * episode of any series is used instead.
     */
    protected static final String PREFERRED_SERIES = "Severance";

    protected Playable pickPlayable(String section, boolean included, Predicate<VodApi.VodItem> filter) {
        String what = (included ? "included" : "paid") + " " + section.toLowerCase();
        if (TV_SERIES.equals(section)) {
            if (included) {
                java.util.Optional<VodApi.Episode> preferred = vodApi().findSeries(PREFERRED_SERIES).flatMap(s -> s.seasons().stream()
                        .flatMap(se -> vodApi().episodes(s, se).stream()
                                .sorted(java.util.Comparator.comparingInt(VodApi.Episode::number)))
                        .filter(e -> filter.test(e.item()) && vodApi().price(e.item().id()).included())
                        .findFirst());
                if (preferred.isPresent()) {
                    log.info("VOD pick: {} (id {})", preferred.get().label(), preferred.get().item().id());
                    return new Playable(section, preferred.get().item(), preferred.get());
                }
                log.warn("'{}' has no included episode for this user; using another series", PREFERRED_SERIES);
            }
            return vodApi().findEpisode(included, filter, 40)
                    .map(e -> new Playable(section, e.item(), e))
                    .orElseThrow(() -> skip("API: no " + what + " episode for this user"));
        }
        return vodApi().findItem(apiType(section), included, filter, 40)
                .map(i -> new Playable(section, i, null))
                .orElseThrow(() -> skip("API: no " + what + " for this user"
                        + (included ? " (all paid; needs a TeamTV Basic/Max user)" : "")));
    }

    /** Movie shortcut used by older cases. */
    protected VodApi.VodItem pickMovie(boolean included, Predicate<VodApi.VodItem> filter) {
        return pickPlayable(MOVIES, included, filter).item();
    }

    /** Opens the details screen of the movie, or of the episode's series with its season tab selected. */
    protected VodDetailsPage openDetails(Playable p) {
        VodDetailsPage details = openViaSearch(p.section(), p.searchTitle(), p.item().id());
        if (p.isEpisode()) {
            details.selectSeason(p.episode().season().name());
        }
        return details;
    }

    /** Starts it: Watch on a movie's details, or tapping the episode row on a series. */
    protected PlayResult startAndSee(Playable p, VodDetailsPage details) {
        if (p.isEpisode()) {
            return actAndSee(details, () -> details.tapEpisodeNumber(p.episode().number()));
        }
        return tapPlayAndSee(details);
    }

    /** Search lives inside a section (the VOD main screen has only the filter), so open Movies first. */
    protected void openSearchInMovies() {
        openSearchIn(MOVIES);
    }

    /** Opens the section (Movies, Cartoons, TV Series) from the VOD main screen, then its search. */
    protected void openSearchIn(String section) {
        // Only search where we already are if that is this section; otherwise (another section, Profile after an
        // app restart, ...) go to the VOD main page and open the section first.
        if (!section.equalsIgnoreCase(currentSectionTitle())) {
            if (!vod.isVodDisplayed()) {
                backToVodRoot();
            }
            openSection(section);
            // right after returning from the player the VOD page can still be settling and ignore the tap:
            // wait for the section, and tap once more if the main page is still shown
            if (!waitForSection(section, 8) && vod.isVodDisplayed()) {
                log.warn("{} did not open from the VOD page; tapping it again", section);
                openSection(section);
                waitForSection(section, 8);
            }
        }
        Assert.assertTrue(section.equalsIgnoreCase(currentSectionTitle()),
                "Expected to be in " + section + " to search, but the screen is '" + currentSectionTitle() + "'");
        vod.openSearch();
    }

    private boolean waitForSection(String section, int seconds) {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < end) {
            if (section.equalsIgnoreCase(currentSectionTitle())) {
                return true;
            }
            sleep(500);
        }
        return false;
    }

    /** Title of the screen shown now (e.g. "Movies"), or empty if it has none. */
    private String currentSectionTitle() {
        try {
            return vod.getSectionTitle().trim();
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** Opens a movie's details through search in Movies (works wherever the poster is in the catalog). */
    protected VodDetailsPage openViaSearch(VodApi.VodItem item) {
        return openViaSearch(MOVIES, item.displayTitle(), item.id());
    }

    /** Searches the title in the section, checks it is listed, and opens its details. */
    protected VodDetailsPage openViaSearch(String section, String title, long idForDump) {
        openSearchIn(section);
        vod.search(title);
        List<String> found = vod.waitForSearchResults();
        log.info("Search in {} '{}' -> {}", section, title, found);
        if (found.stream().noneMatch(t -> VodApi.clean(t).equalsIgnoreCase(title))) {
            saveUiDump("search-" + idForDump);
            // Titles with odd characters (e.g. "No․ 3" with U+2024, or a double space in the CMS) are not found by the
            // full title; search by its longest plain word instead, as a user would.
            String word = java.util.Arrays.stream(title.split("[^\\p{L}\\p{N}]+"))
                    .max(java.util.Comparator.comparingInt(String::length)).orElse(title);
            if (!word.equalsIgnoreCase(title) && !TV_SERIES.equals(section)) {
                log.warn("Search in {} for the full title '{}' found {}; retrying with '{}'", section, title, found, word);
                vod.closeSearch();
                vod.openSearch();
                vod.search(word);
                found = vod.waitForSearchResults();
                log.info("Search in {} '{}' -> {}", section, word, found);
                if (found.stream().anyMatch(t -> VodApi.clean(t).equalsIgnoreCase(title))) {
                    return vod.openSearchResult(found.stream().filter(t -> VodApi.clean(t).equalsIgnoreCase(title)).findFirst().get());
                }
            }
            if (TV_SERIES.equals(section)) {
                // The backend search (search/vod) finds no series, although the hints suggest them; VOD-009 reports
                // that. Other tests only need the series' page, so they open it from the TV Series grid.
                log.warn("Search in TV Series did not list '{}' (VOD-009 covers it); opening it from the grid", title);
                vod.closeSearch();
                return vod.openItemScrolling(title);
            }
            Assert.fail("Search in " + section + " for '" + title + "' (id " + idForDump + ") did not list it: " + found);
        }
        return vod.openSearchResult(title);
    }

    /** Waits up to 5 s for a toast that starts with the prefix; returns its text or null. */
    protected String waitForToastStartingWith(String prefix) {
        long end = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < end) {
            String text = vod.getToastTextNow();
            if (text != null && text.trim().startsWith(prefix)) {
                return text.trim();
            }
            sleep(200);
        }
        return null;
    }

    /**
     * Device log lines (logcat) since the last read; Appium keeps collecting them during the session. The debug build
     * writes its player log (EventLogger) and network log (OkHttp) there.
     */
    protected List<String> drainDeviceLog() {
        try {
            return driver.manage().logs().get("logcat").getAll().stream()
                    .map(org.openqa.selenium.logging.LogEntry::getMessage).toList();
        } catch (RuntimeException e) {
            log.warn("Could not read the device log: {}", e.getMessage());
            return List.of();
        }
    }

    /**
     * Data provider rows for these sections, limited to the ones named in -Dvod.sections (comma-separated, e.g.
     * -Dvod.sections="TV Series") when it is set, to rerun one section only.
     */
    protected static Object[][] sectionRows(String... sections) {
        String only = System.getProperty("vod.sections", "").trim();
        java.util.List<String> wanted = java.util.Arrays.stream(only.split(",")).map(String::trim)
                .filter(x -> !x.isEmpty()).map(x -> x.toLowerCase(java.util.Locale.ROOT)).toList();
        return java.util.Arrays.stream(sections)
                .filter(x -> wanted.isEmpty() || wanted.contains(x.toLowerCase(java.util.Locale.ROOT)))
                .map(x -> new Object[]{x}).toArray(Object[][]::new);
    }

    protected SkipException skip(String reason) {
        log.warn("SKIPPED: {}", reason);
        return new SkipException(reason);
    }

    protected void saveUiDump(String name) {
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get("target", "ui-dumps");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Path file = dir.resolve(name + ".xml");
            java.nio.file.Files.writeString(file, driver.getPageSource(), java.nio.charset.StandardCharsets.UTF_8);
            log.info("UI dump saved: {}", file.toAbsolutePath());
        } catch (Exception e) {
            log.warn("Could not save UI dump {}", name, e);
        }
    }

    protected static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    protected static Duration seconds(long s) {
        return Duration.ofSeconds(s);
    }
}
