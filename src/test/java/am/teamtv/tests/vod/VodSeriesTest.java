package am.teamtv.tests.vod;

import am.teamtv.api.VodApi;
import am.teamtv.api.VodApi.Episode;
import am.teamtv.api.VodApi.Season;
import am.teamtv.api.VodApi.Series;
import am.teamtv.pages.VodDetailsPage;

import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Series page: moving between seasons and episodes, and opening different episodes. Free-VOD account (everything
 * included). The series is picked through the API: Latin name, at least two seasons with at least two episodes each.
 * (Seasons, "Buy Season" and episode 1 of a series are also covered by VOD-017; progress on an episode by VOD-014.)
 */
public class VodSeriesTest extends BaseVodTest {

    private static final Pattern NUMBER_AT_END = Pattern.compile("(\\d+)\\s*$");
    private static final Pattern SEASON_IN_NAME = Pattern.compile("(?i)season\\s*(\\d+)");

    private Series series;

    @Test(priority = 1, description = "VOD-030: Season tabs match the API; the first is selected; switching season selects its tab and lists exactly its episodes in order; switching back shows the first list again")
    public void verifySeasonAndEpisodeNavigation() {
        Series s = pickSeries();
        VodDetailsPage details = openViaSearch(TV_SERIES, s.displayName(), s.id());
        Assert.assertTrue(details.isSeasonTabsDisplayed(), "'" + s.displayName() + "' shows no season tabs");

        List<String> tabs = details.getSeasonTabs();
        List<String> apiSeasons = s.seasons().stream().map(x -> VodApi.clean(x.name())).toList();
        log.info("VOD-030: '{}' season tabs {}, API {}", s.displayName(), tabs, apiSeasons);
        Assert.assertEquals(tabs.size(), apiSeasons.size(), "Season tabs differ from the API: " + tabs + " vs " + apiSeasons);
        String first = details.getSelectedSeason();
        Assert.assertTrue(first.equalsIgnoreCase(apiSeasons.get(0)),
                "On opening, the selected season is '" + first + "', expected the first: '" + apiSeasons.get(0) + "'");

        List<String> firstList = null;
        for (Season season : s.seasons().subList(0, Math.min(3, s.seasons().size()))) {
            details.selectSeason(season.name());
            sleep(800);
            String selected = details.getSelectedSeason();
            Assert.assertTrue(selected.equalsIgnoreCase(VodApi.clean(season.name())),
                    "Tapped '" + season.name() + "' but the selected tab is '" + selected + "'");

            List<String> rows = details.getAllEpisodes();
            List<Integer> shown = numbers(rows);
            List<Integer> expected = vodApi().episodes(s, season).stream().map(Episode::number).toList();
            log.info("VOD-030: {} -> {} rows {}, API episode numbers {}", season.name(), rows.size(), rows, expected);
            Assert.assertEquals(shown, expected, season.name() + ": listed episode numbers differ from the API (rows " + rows + ")");

            Integer seasonNo = seasonNumber(season.name());
            for (String row : rows) {
                Integer inRow = seasonNumber(row);
                Assert.assertTrue(inRow == null || inRow.equals(seasonNo),
                        season.name() + " lists an episode of another season: '" + row + "'");
            }
            if (firstList == null) {
                firstList = rows;
            }
        }

        details.selectSeason(s.seasons().get(0).name());
        sleep(800);
        List<String> again = details.getAllEpisodes();
        Assert.assertEquals(again, firstList, "Back on " + s.seasons().get(0).name() + " the episode list is different");
        log.info("VOD-030 passed on '{}'", s.displayName());
    }

    @Test(priority = 2, description = "VOD-031: Opening different episodes (two seasons) plays the episode that was tapped; Back returns to the series page on the same season")
    public void verifyOpenDifferentEpisodes() {
        Series s = pickSeries();
        List<Episode> picks = new ArrayList<>();
        // by episode number (the API and the app list them newest first)
        java.util.Comparator<Episode> byNumber = java.util.Comparator.comparingInt(Episode::number);
        List<Episode> firstSeason = vodApi().episodes(s, s.seasons().get(0)).stream().sorted(byNumber).toList();
        List<Episode> secondSeason = vodApi().episodes(s, s.seasons().get(1)).stream().sorted(byNumber).toList();
        picks.add(firstSeason.get(1));                                   // season 1, episode 2 (other tests use 1)
        picks.add(secondSeason.get(secondSeason.size() - 1));            // last episode of season 2
        picks.add(firstSeason.get(0));                                   // and back to season 1, episode 1

        VodDetailsPage details = openViaSearch(TV_SERIES, s.displayName(), s.id());
        for (Episode e : picks) {
            Assert.assertTrue(vodApi().price(e.item().id()).included(), e.label() + " is not included for this user");
            details.selectSeason(e.season().name());
            sleep(800);
            drainDeviceLog();                                            // from here: only what this tap requests

            Assert.assertEquals(actAndSee(details, () -> details.tapEpisodeNumber(e.number())), PlayResult.PLAYER,
                    "Tapping " + e.label() + " did not open the player");
            Assert.assertTrue(details.fullPlayer().waitForPlaybackToAdvance(seconds(25)), e.label() + " does not play");

            // Which episode plays: the app asks the server for it by id (network log of the debug build).
            List<String> requests = drainDeviceLog().stream()
                    .filter(l -> l.contains("OkHttp") && l.contains("--> ")).map(l -> l.substring(l.indexOf("--> ") + 4))
                    .map(l -> l.replaceAll("subscriberId=\\d+", "subscriberId=…")).toList();
            String id = String.valueOf(e.item().id());
            boolean asked = requests.stream().anyMatch(r -> r.matches(".*/" + id + "(?:[/? ].*|$)"));
            log.info("VOD-031: {} (id {}) plays; requested for it: {}", e.label(), id,
                    requests.stream().filter(r -> r.contains("/" + id)).toList());
            if (requests.isEmpty()) {
                log.warn("VOD-031: the app writes no network log (not a debug build?): which episode plays is not checked");
            } else {
                Assert.assertTrue(asked, "Tapped " + e.label() + " (id " + id + ") but the app did not request it; requests: " + requests);
            }

            exitFullPlayer(details);
            Assert.assertFalse(details.isFullPlayerDisplayed(), "Back did not leave the player of " + e.label());
            String selected = details.getSelectedSeason();
            log.info("VOD-031: back from {} -> selected season '{}'", e.label(), selected);
            Assert.assertTrue(selected.equalsIgnoreCase(VodApi.clean(e.season().name())),
                    "Back from " + e.label() + " shows '" + selected + "' instead of " + e.season().name());
        }
        log.info("VOD-031 passed on '{}'", s.displayName());
    }

    // ------------------------------------------------------------------

    /** Latin name, at least two seasons with at least two numbered episodes each (the most seasons first). */
    private Series pickSeries() {
        if (series == null) {
            series = vodApi().series().stream()
                    .filter(x -> x.displayName().matches("[\\p{IsLatin}0-9 .,:!?&'’-]+"))
                    .filter(x -> x.seasons().size() >= 2
                            && x.seasons().stream().limit(2).allMatch(se -> vodApi().episodes(x, se).size() >= 2))
                    .max(java.util.Comparator.comparingInt(x -> x.seasons().size()))
                    .orElseThrow(() -> skip("API: no series with two seasons of at least two episodes"));
            log.info("Series for VOD-030/031: '{}' (id {}), seasons {}", series.displayName(), series.id(),
                    series.seasons().stream().map(se -> VodApi.clean(se.name()) + " (" + se.episodeIds().size() + ")").toList());
        }
        return series;
    }

    /** Episode numbers at the end of the row names ("... Episode 3" -> 3); a row without one fails the test. */
    private static List<Integer> numbers(List<String> rows) {
        List<Integer> list = new ArrayList<>();
        for (String row : rows) {
            Matcher m = NUMBER_AT_END.matcher(row);
            Assert.assertTrue(m.find(), "Episode row without a number: '" + row + "'");
            list.add(Integer.parseInt(m.group(1)));
        }
        return list;
    }

    private static Integer seasonNumber(String text) {
        Matcher m = SEASON_IN_NAME.matcher(text);
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }
}
