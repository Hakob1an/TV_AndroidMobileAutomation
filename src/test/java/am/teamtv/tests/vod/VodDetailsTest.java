package am.teamtv.tests.vod;

import am.teamtv.api.ServicePointApi;
import am.teamtv.api.SharedApiLogin;
import am.teamtv.api.VodApi;
import am.teamtv.api.VodApi.VodItem;
import am.teamtv.models.ApiSession;
import am.teamtv.pages.VodDetailsPage;
import am.teamtv.pages.components.ChannelPlayerComponent;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * VOD details, trailer, playback, My list, series, cast, for Movies, Cartoons and TV Series.
 * Runs on the free-VOD account. Purchase prompt: VodPurchaseTest (main account); progress: VodProgressTest.
 * What to open is picked through the VOD API (included / paid / has a trailer) and opened through search
 * in its section. For TV Series the playable unit is an episode: search the series name, pick the season
 * tab, tap the episode row.
 */
public class VodDetailsTest extends BaseVodTest {

    /** Items with full info, so the details screen can be compared field by field. */
    private static final Predicate<VodItem> FULL_INFO = i -> notBlank(i.year()) && notBlank(i.genre())
            && notBlank(i.directors()) && notBlank(i.actors()) && i.durationMs() > 0;

    @DataProvider(name = "titleSections")
    public Object[][] titleSections() {
        return new Object[][]{{MOVIES}, {CARTOONS}};
    }

    @DataProvider(name = "allSections")
    public Object[][] allSections() {
        return new Object[][]{{MOVIES}, {CARTOONS}, {TV_SERIES}};
    }

    @Test(priority = 1, dataProvider = "titleSections",
            description = "VOD-010: Details match the API (title, year, duration, genre, director, cast)")
    public void verifyDetails(String section) {
        VodItem item = vodApi().items(apiType(section)).stream().filter(FULL_INFO).findFirst()
                .orElseThrow(() -> skip("API: no " + section + " item with year, genre, director, cast and duration"));
        VodDetailsPage details = openViaSearch(section, item.displayTitle(), item.id());

        Assert.assertEquals(VodApi.clean(details.getTitle()).toLowerCase(Locale.ROOT),
                item.displayTitle().toLowerCase(Locale.ROOT), section + ": details title differs from the API");
        String year = details.getYear();
        String duration = details.getDuration();
        log.info("VOD-010 [{}]: '{}' (id {}) UI year '{}', duration '{}', IMDb '{}', languages '{}', play '{}'",
                section, item.displayTitle(), item.id(), year, duration, details.getImdbRating(), details.getLanguages(),
                details.getPlayButtonText());
        Assert.assertTrue(year.contains(item.year()), "Year '" + year + "' differs from API '" + item.year() + "'");
        Assert.assertTrue(duration.matches("\\d+ min\\.?"), "Duration not like '[N] min.': '" + duration + "'");
        long minutes = Long.parseLong(duration.replaceAll("\\D", ""));
        Assert.assertTrue(Math.abs(minutes - item.durationMinutes()) <= 1,
                "Duration " + minutes + " min differs from API " + item.durationMinutes() + " min");
        Assert.assertFalse(details.getPlayButtonText().isBlank(), "Play button has no text");
        Assert.assertTrue(details.isBookmarkDisplayed(), "My list (bookmark) button is missing");

        String genres = details.getGenres();
        String director = details.getDirector();
        String cast = details.getCast();
        if (director.isBlank() || cast.isBlank()) {
            details.scrollInfoDown();
            genres = genres.isBlank() ? details.getGenres() : genres;
            director = details.getDirector();
            cast = details.getCast();
        }
        log.info("VOD-010 [{}]: UI genres '{}', director '{}', cast '{}', country '{}'",
                section, genres, director, cast, details.getCountry());
        log.info("VOD-010 [{}]: API genre '{}', directors '{}', actors '{}'", section, item.genre(), item.directors(), item.actors());
        Assert.assertTrue(genres.startsWith("Genre:"), "Genre line missing: '" + genres + "'");
        for (String g : item.genres()) {
            Assert.assertTrue(containsIgnoreCase(genres, g), "Genre '" + g + "' from the API not shown: '" + genres + "'");
        }
        Assert.assertTrue(containsIgnoreCase(director, item.directors().split(",")[0].trim()),
                "Director differs: UI '" + director + "', API '" + item.directors() + "'");
        Assert.assertTrue(containsIgnoreCase(cast, item.actorList().get(0)),
                "Cast differs: UI '" + cast + "', API '" + item.actors() + "'");
        Assert.assertTrue(details.isProviderTextDisplayed(), "'Content is provided by \"TEAM\" CJSC' missing");
        Assert.assertTrue(details.isRecommendedDisplayed(), "'Recommended' row missing");
        log.info("VOD-010 [{}] passed", section);
    }

    @Test(priority = 2, dataProvider = "allSections", description = "VOD-011: Trailer: the poster above Watch has a play button; tapping it plays the trailer")
    public void verifyTrailer(String section) {
        String title;
        long id;
        if (TV_SERIES.equals(section)) {
            VodApi.Episode e = vodApi().findEpisode(true, VodItem::hasTrailer, 40)
                    .or(() -> vodApi().findEpisode(false, VodItem::hasTrailer, 40))
                    .orElseThrow(() -> skip("API: no series episode with a trailer"));
            title = e.series().displayName();
            id = e.item().id();
        } else {
            VodItem item = vodApi().items(apiType(section)).stream().filter(VodItem::hasTrailer).findFirst()
                    .orElseThrow(() -> skip("API: no " + section + " item with a trailer"));
            title = item.displayTitle();
            id = item.id();
        }
        VodDetailsPage details = openViaSearch(section, title, id);
        Assert.assertTrue(details.isTrailerButtonDisplayed(),
                section + ": API has a trailer for '" + title + "' but the poster above Watch has no play button");
        details.tapTrailer();
        Assert.assertTrue(details.trailerPlayer().waitForPlaybackToAdvance(seconds(20)),
                section + ": trailer of '" + title + "' does not play");
        log.info("VOD-011 [{}] passed on '{}'", section, title);
    }

    @Test(priority = 3, dataProvider = "allSections", description = "VOD-012: What the API says is included shows 'Watch Movie' (movies, cartoons) and plays in the full player")
    public void verifyIncludedPlays(String section) {
        Playable p = pickPlayable(section, true, i -> true);
        VodDetailsPage details = openDetails(p);
        if (!p.isEpisode()) {
            // Available movie / cartoon: "Watch Movie"; one that is not available: "Watch".
            Assert.assertEquals(details.getPlayButtonText(), "Watch Movie", "Button of included " + p.label());
        }
        Assert.assertEquals(startAndSee(p, details), PlayResult.PLAYER, "Included " + p.label() + " did not open the player");
        Assert.assertTrue(details.fullPlayer().waitForPlaybackToAdvance(seconds(25)), p.label() + " does not play");
        log.info("VOD-012 [{}] passed on {}", section, p.label());
    }

    @Test(priority = 7, dataProvider = "titleSections", description = "VOD-016: Add to My list and remove again (toast, My list screen, API)")
    public void verifyMyList(String section) {
        Set<Long> before = new TreeSet<>(vodApi().myListIds());
        VodItem item = vodApi().items(apiType(section)).stream()
                .filter(i -> !before.contains(i.id()) && !i.displayTitle().isEmpty())
                .findFirst().orElseThrow(() -> skip("API: every " + section + " item is already in My list"));
        String title = item.displayTitle();
        long id = item.id();
        VodDetailsPage details = openViaSearch(section, title, id);

        details.tapBookmark();
        String added = waitForToastStartingWith("Added");
        Assert.assertNotNull(added, "No 'Added to My list' toast");
        Set<Long> afterAdd = waitForMyListChange(before, true);
        log.info("VOD-016 [{}]: '{}' added; API My list {} -> {}", section, title, before, afterAdd);
        Assert.assertNotEquals(afterAdd, before, "API My list did not change after adding '" + title + "'");
        Assert.assertTrue(afterAdd.contains(id), "API My list does not contain '" + title + "' (id " + id + ")");

        backToVodRoot();
        openSection("My list");
        Assert.assertTrue(cleanTitles(vod.getVisibleItemTitles()).contains(title.toLowerCase(Locale.ROOT)),
                "'" + title + "' not shown in My list after adding");

        backToVodRoot();
        details = openViaSearch(section, title, id);
        details.tapBookmark();
        String removed = waitForToastStartingWith("Removed");
        Assert.assertNotNull(removed, "No 'Removed from My list' toast");
        Set<Long> afterRemove = waitForMyListChange(before, false);
        Assert.assertEquals(afterRemove, before, "API My list not back to how it was after removing '" + title + "'");

        backToVodRoot();
        openSection("My list");
        Assert.assertFalse(cleanTitles(vod.getVisibleItemTitles()).contains(title.toLowerCase(Locale.ROOT)),
                "'" + title + "' still shown in My list after removing");
        log.info("VOD-016 [{}] passed on '{}' ('{}' / '{}')", section, title, added, removed);
    }

    @Test(priority = 7, description = "VOD-016b: A series cannot be added to My list: its details have no My list button")
    public void verifySeriesHasNoMyList() {
        VodApi.Series series = vodApi().series().stream()
                .filter(s -> s.displayName().matches("[\\p{IsLatin}0-9 .,:!?&'’-]+"))
                .findFirst().orElseThrow(() -> skip("API: no series with a Latin name"));
        VodDetailsPage details = openViaSearch(TV_SERIES, series.displayName(), series.id());
        Assert.assertTrue(details.isSeasonTabsDisplayed(), "'" + series.displayName() + "' did not open its series page");
        for (int i = 0; i < 3; i++) {
            details.scrollInfoUp();                               // the button would sit in the header, by the title
        }
        boolean shown = details.isBookmarkDisplayed();
        log.info("VOD-016b: '{}' series page shows a My list button: {}", series.displayName(), shown);
        Assert.assertFalse(shown, "Series '" + series.displayName() + "' shows a My list button (series cannot be added)");
        log.info("VOD-016b passed");
    }

    @Test(priority = 8, description = "VOD-017: A series shows the API's seasons and episodes; 'Buy Season' only for priced seasons not owned; an episode plays or asks to buy")
    public void verifySeries() {
        VodApi.Series series = vodApi().series().stream()
                .filter(s -> s.displayName().matches("[\\p{IsLatin}0-9 .,:!?&'’-]+"))
                .max(java.util.Comparator.comparingInt(s -> s.seasons().size()))
                .orElseThrow(() -> skip("API: no series with a Latin name"));
        VodDetailsPage details = openViaSearch(TV_SERIES, series.displayName(), series.id());

        Assert.assertEquals(VodApi.clean(details.getTitle()).toLowerCase(Locale.ROOT),
                series.displayName().toLowerCase(Locale.ROOT), "Series details title differs from the API");
        Assert.assertTrue(details.isSeasonTabsDisplayed(), "No season tabs for series '" + series.displayName() + "'");
        List<String> seasons = details.getSeasonTabs();
        List<String> apiSeasons = series.seasons().stream().map(s -> VodApi.clean(s.name())).toList();
        log.info("VOD-017: '{}' UI seasons {}, API seasons {} (episodes {}), Buy Season shown: {}",
                series.displayName(), seasons, apiSeasons,
                series.seasons().stream().map(s -> s.episodeIds().size()).toList(), details.isBuySeasonDisplayed());
        Assert.assertEquals(seasons.size(), apiSeasons.size(), "Season count differs from the API: " + seasons + " vs " + apiSeasons);

        for (VodApi.Season season : series.seasons()) {
            details.selectSeason(season.name());
            sleep(800);
            List<String> episodes = details.getVisibleEpisodes();
            log.info("VOD-017: {} -> visible episodes {}", season.name(), episodes);
            Assert.assertFalse(episodes.isEmpty(), "No episodes listed in " + season.name());
            Assert.assertTrue(episodes.size() <= season.episodeIds().size(),
                    season.name() + " shows " + episodes.size() + " episodes, API has " + season.episodeIds().size());
            // "Buy Season" only for a priced season the user does not own (it disappears once bought).
            boolean expected = vodApi().expectsBuySeason(season);
            Assert.assertEquals(details.isBuySeasonDisplayed(), expected, season.name() + ": 'Buy Season' shown should be "
                    + expected + " (API price " + season.price() + ", owned " + vodApi().seasonOwned(season) + ")");
        }

        details.selectSeason(series.seasons().get(0).name());
        sleep(800);
        PlayResult result = actAndSee(details, () -> details.tapEpisodeNumber(1));
        Assert.assertNotEquals(result, PlayResult.NOTHING, "Tapping an episode opened neither the player nor the purchase dialog");
        log.info("VOD-017 passed: episode 1 -> {}", result);
    }

    @Test(priority = 9, dataProvider = "allSections", description = "VOD-020: Cast from the VOD player lists the user's non-mobile devices")
    public void verifyCastFromVodPlayer(String section) {
        ApiSession session = apiSession();
        Set<Long> expected = new ServicePointApi(session).getActiveServicePoints(session.subscriberId()).stream()
                .filter(sp -> !sp.isMobile()).map(ServicePointApi.ServicePoint::id)
                .collect(Collectors.toCollection(TreeSet::new));

        Playable p = pickPlayable(section, true, i -> true);
        VodDetailsPage details = openDetails(p);
        if (!p.isEpisode()) {
            // Available movie / cartoon: "Watch Movie"; one that is not available: "Watch".
            Assert.assertEquals(details.getPlayButtonText(), "Watch Movie", "Button of included " + p.label());
        }
        Assert.assertEquals(startAndSee(p, details), PlayResult.PLAYER, "Included " + p.label() + " did not open the player");
        ChannelPlayerComponent player = details.fullPlayer();
        player.openCastDialog();
        Assert.assertTrue(player.isCastDialogDisplayed(), "Cast window did not open from the VOD player");
        Set<Long> shown = player.getCastDeviceIds().stream()
                .map(t -> Long.parseLong(t.replaceAll("\\D", "")))
                .collect(Collectors.toCollection(TreeSet::new));
        log.info("VOD-020 [{}]: API {} / shown {}", section, expected, shown);
        Assert.assertEquals(shown, expected, "Cast devices differ from the non-mobile activeServicePoints");
        player.closeCastDialog();
        log.info("VOD-020 [{}] passed", section);
    }

    // ------------------------------------------------------------------

    /** Polls the API My list (up to 10 s) until it differs from (added) or equals (removed) the starting list. */
    private Set<Long> waitForMyListChange(Set<Long> before, boolean added) {
        Set<Long> now = before;
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end) {
            now = new TreeSet<>(vodApi().myListIds());
            if (now.equals(before) != added) {
                return now;
            }
            sleep(1_000);
        }
        return now;
    }

    private static List<String> cleanTitles(List<String> titles) {
        return titles.stream().map(t -> VodApi.clean(t).toLowerCase(Locale.ROOT)).toList();
    }

    private static boolean containsIgnoreCase(String text, String part) {
        return text.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT));
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank() && !"null".equals(s);
    }
}
