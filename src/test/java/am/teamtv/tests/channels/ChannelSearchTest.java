package am.teamtv.tests.channels;

import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.pages.ChannelDetailsPage;
import am.teamtv.pages.ChannelsPage;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

/**
 * Channels tab search. Runs as a signed-in subscriber.
 * Channel names are CMS content and may be Armenian/Russian, so they are read from the list, never hardcoded.
 */
public class ChannelSearchTest extends BaseAuthorizedTest {

    private static final Predicate<String> HAS_LATIN = n -> n.matches(".*[A-Za-z].*");
    private static final Predicate<String> HAS_ARMENIAN = n -> n.matches(".*[\\u0531-\\u058F].*");
    private static final Predicate<String> HAS_CYRILLIC = n -> n.matches(".*[\\u0400-\\u04FF].*");

    private ChannelsPage channels;

    @Test(priority = 1, description = "CH-06: Searching an exact channel name shows that channel")
    public void verifySearchByExactChannelName() {
        channels = openChannelsTab();
        String target = pickChannel(n -> true, "any");

        searchAndVerify(target, target);
        log.info("CH-06 passed");
    }

    @Test(priority = 2, description = "CH-07a: Searching part of a channel name shows that channel")
    public void verifySearchByPartialName() {
        channels = openChannelsTab();
        String target = pickChannel(n -> n.replace(" ", "").length() >= 4, "name of 4+ letters");

        // Beginning of the name; trailing spaces removed so the query is a real fragment.
        String query = target.substring(0, Math.min(3, target.length())).trim();
        searchAndVerify(query, target);
        log.info("CH-07a passed");
    }

    @Test(priority = 3, description = "CH-07b: Search ignores letter case")
    public void verifySearchIsCaseInsensitive() {
        channels = openChannelsTab();
        String target = pickChannel(HAS_LATIN.or(HAS_CYRILLIC), "Latin or Cyrillic name");

        String query = invertCase(target);
        searchAndVerify(query, target);
        log.info("CH-07b passed");
    }

    @Test(priority = 4, description = "CH-07c: Search works with an Armenian channel name")
    public void verifySearchWithArmenianName() {
        channels = openChannelsTab();
        String target = pickChannel(HAS_ARMENIAN, "Armenian name");

        searchAndVerify(target, target);
        log.info("CH-07c passed");
    }

    @Test(priority = 5, description = "CH-07d: Search works with a Russian channel name")
    public void verifySearchWithRussianName() {
        channels = openChannelsTab();
        String target = pickChannel(HAS_CYRILLIC, "Russian name");

        searchAndVerify(target, target);
        log.info("CH-07d passed");
    }

    @Test(priority = 6, description = "CH-08: Search with no match shows a blank list")
    public void verifySearchWithNoMatch() {
        channels = openChannelsTab();
        String query = "zqxw" + ThreadLocalRandom.current().nextInt(1000, 9999);

        channels.searchChannel(query);
        channels.waitForNoSearchResults();

        Assert.assertTrue(channels.getVisibleChannelNames().isEmpty(),
                "Expected no channels for query '" + query + "'");
        Assert.assertTrue(channels.isSearchOpen(), "Search closed unexpectedly after a query with no results");
        log.info("CH-08 passed");
    }

    @Test(priority = 7, description = "CH-09: X clears the query, closes search and restores the full list")
    public void verifyCloseSearchRestoresList() {
        channels = openChannelsTab();
        List<String> before = channels.getVisibleChannelNames();
        String target = pickChannel(n -> true, "any");

        searchAndVerify(target, target);

        channels.closeSearch();
        Assert.assertFalse(channels.isSearchOpen(), "Search is still open after tapping X");

        channels.waitForChannelsToLoad();
        List<String> after = channels.getVisibleChannelNames();
        if (!after.equals(before)) {
            // the app keeps the list scrolled to the channel that was found; the full list is back above it
            log.info("CH-09: after closing search the list shows {} (scrolled to '{}'); scrolling back to the top", after, target);
            channels.scrollChannelListToTop();
            after = channels.getVisibleChannelNames();
        }
        // how many rows fit on screen can differ by one after a scroll (a row partly hidden), so compare the rows
        // both readings show: the same channels in the same order from the top
        int common = Math.min(after.size(), before.size());
        Assert.assertTrue(common >= Math.min(3, before.size()),
                "Channel list was not restored after closing search: before " + before + ", after " + after);
        Assert.assertEquals(after.subList(0, common), before.subList(0, common),
                "Channel list was not restored after closing search (before " + before + ", after " + after + ")");

        channels.openSearch();
        Assert.assertTrue(channels.isSearchQueryEmpty(),
                "Search field still has the old query after reopening: '" + channels.getSearchQuery() + "'");
        log.info("CH-09 passed");
    }

    @Test(priority = 8, description = "CH-10: Opening a channel from search results opens that channel")
    public void verifyOpenChannelFromSearch() {
        channels = openChannelsTab();
        String target = pickChannel(n -> true, "any");

        searchAndVerify(target, target);

        ChannelDetailsPage details = channels.openChannelByName(target);
        try {
            Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel details did not open");
            Assert.assertEquals(details.getChannelName().trim(), target,
                    "Opened channel does not match the search result");
        } finally {
            details.tapBack();
            details.waitUntilClosed();
        }

        // Back from details returns to the search, which stays open; X closes it.
        Assert.assertTrue(channels.isSearchOpen(),
                "Search should still be open after returning from channel details");
        channels.closeSearch();
        Assert.assertFalse(channels.isSearchOpen(), "Search is still open after tapping X");

        channels.waitForChannelsToLoad();
        Assert.assertTrue(channels.isChannelsScreenDisplayed(),
                "Channel list is not displayed after returning from channel details");
        Assert.assertTrue(channels.isBannerDisplayed(),
                "Banner is not displayed after returning from channel details");
        log.info("CH-10 passed");
    }

    // ------------------------------------------------------------------

    private void searchAndVerify(String query, String expectedChannel) {
        log.info("Searching '{}', expecting '{}'", query, expectedChannel);
        channels.searchChannel(query);

        Assert.assertEquals(channels.getSearchQuery(), query, "Search field does not contain the typed query");

        List<String> results = channels.waitForSearchResults(query);
        log.info("Results: {}", results);

        Assert.assertTrue(results.contains(expectedChannel),
                "Channel '" + expectedChannel + "' is not in results for '" + query + "': " + results);
    }

    /** Picks a random visible channel matching the filter, or skips the test if there is none. */
    private String pickChannel(Predicate<String> filter, String what) {
        List<String> names = channels.getVisibleChannelNames().stream()
                .filter(n -> !n.isBlank())
                .filter(filter)
                .toList();
        if (names.isEmpty()) {
            throw new SkipException("No visible channel with " + what);
        }
        return names.get(ThreadLocalRandom.current().nextInt(names.size()));
    }

    private static String invertCase(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            sb.append(Character.isUpperCase(c)
                    ? Character.toLowerCase(c)
                    : Character.toUpperCase(c));
        }
        String inverted = sb.toString();
        // If inverting changed nothing (no cased letters), lower-case as a fallback.
        return inverted.equals(s) ? s.toLowerCase(Locale.ROOT) : inverted;
    }

    @AfterMethod(alwaysRun = true)
    public void closeSearch() {
        if (channels != null) {
            try {
                if (driver.isKeyboardShown()) {
                    driver.hideKeyboard();
                }
                channels.closeSearch();
            } catch (RuntimeException e) {
                log.warn("Could not close search after test", e);
            }
        }
    }
}
