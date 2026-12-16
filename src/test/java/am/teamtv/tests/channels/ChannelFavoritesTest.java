package am.teamtv.tests.channels;

import am.teamtv.base.BaseAuthorizedTest;
import am.teamtv.pages.ChannelDetailsPage;
import am.teamtv.pages.ChannelsPage;
import am.teamtv.pages.ProfilePage;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * My channels (favourites). Runs as a signed-in subscriber.
 *
 * Precondition: the test account's My channels list is empty. Every test removes what it added,
 * so the list stays empty between tests.
 *
 * The star icon does not expose on/off to Appium, so favourite state is checked through
 * the toast text and the My channels list.
 */
public class ChannelFavoritesTest extends BaseAuthorizedTest {

    private static final String TOAST_ADDED = "Added to My channels";
    private static final String TOAST_REMOVED = "Removed from My channels";
    private static final String EMPTY_STATE = "You haven't added channels to My channels yet";

    private ChannelsPage channels;
    /** Channel this test added to favourites; removed again in cleanup if still there. */
    private String addedChannel;

    @Test(priority = 1, description = "CH-11: My channels shows the empty state when no channels are added")
    public void verifyMyChannelsEmptyState() {
        channels = openChannelsTab();

        if (!channels.isMyChannelsEmpty()) {
            throw new SkipException("Test account already has channels in My channels; CH-11 needs an empty list");
        }

        Assert.assertTrue(channels.isMyChannelsEmptyStateDisplayed(), "Empty state is not displayed");
        // The app ends the sentence with an Armenian full stop, so compare the start only.
        Assert.assertTrue(channels.getMyChannelsEmptyText().startsWith(EMPTY_STATE),
                "Unexpected empty state text: " + channels.getMyChannelsEmptyText());
        log.info("CH-11 passed");
    }

    @Test(priority = 2, description = "CH-12: Adding a channel with the star shows a toast and adds it to My channels")
    public void verifyAddChannelToMyChannels() {
        channels = openChannelsTab();
        String target = pickChannelNotInMyChannels();

        addFromAllList(target);

        channels.openMyList();
        channels.waitForChannelsToLoad();
        Assert.assertTrue(channels.containsChannel(target), "Channel is not in My channels: " + target);
        Assert.assertFalse(channels.isMyChannelsEmptyStateDisplayedNow(),
                "Empty state is still shown after adding a channel");
        log.info("CH-12 passed");
    }

    @Test(priority = 3, description = "CH-13: Removing a channel from My channels shows a toast and removes it")
    public void verifyRemoveChannelFromMyChannels() {
        channels = openChannelsTab();
        String target = pickChannelNotInMyChannels();
        addFromAllList(target);

        channels.openMyList();
        channels.waitForChannelsToLoad();
        Assert.assertTrue(channels.containsChannel(target), "Precondition: channel was not added: " + target);

        channels.toggleChannelFavorite(target);
        Assert.assertTrue(channels.waitForToast(TOAST_REMOVED),
                "Toast '" + TOAST_REMOVED + "' not shown. Visible toast: '" + channels.getToastTextNow() + "'");

        channels.waitUntilChannelGone(target);
        addedChannel = null;
        Assert.assertFalse(channels.containsChannel(target), "Channel is still in My channels: " + target);
        log.info("CH-13 passed");
    }

    @Test(priority = 4, description = "CH-14: Star on the channel details screen and in the list stay in sync")
    public void verifyStarSyncBetweenListAndDetails() {
        channels = openChannelsTab();
        String target = pickChannelNotInMyChannels();

        // 1. Add from the list -> details star must already be "on": tapping it removes.
        addFromAllList(target);

        ChannelDetailsPage details = channels.openChannelByName(target);
        Assert.assertTrue(details.isChannelDetailsDisplayed(), "Channel details did not open");
        details.toggleFavorite();
        Assert.assertTrue(details.waitForToast(TOAST_REMOVED),
                "Details star did not know the channel was added in the list. Visible toast: '"
                        + details.getToastTextNow() + "'");
        addedChannel = null;

        // 2. Add from details -> channel must appear in My channels.
        details.toggleFavorite();
        Assert.assertTrue(details.waitForToast(TOAST_ADDED),
                "Toast '" + TOAST_ADDED + "' not shown on details. Visible toast: '" + details.getToastTextNow() + "'");
        addedChannel = target;

        details.tapBack();
        details.waitUntilClosed();

        channels.openMyList();
        channels.waitForChannelsToLoad();
        Assert.assertTrue(channels.containsChannel(target),
                "Channel added on the details screen is not in My channels: " + target);

        // 3. Remove from the My channels list -> details star must be "off": tapping it adds.
        channels.toggleChannelFavorite(target);
        Assert.assertTrue(channels.waitForToast(TOAST_REMOVED), "Remove toast not shown in My channels");
        channels.waitUntilChannelGone(target);
        addedChannel = null;

        channels.openAllChannels();
        channels.waitForChannelsToLoad();
        details = channels.openChannelByName(target);
        details.toggleFavorite();
        Assert.assertTrue(details.waitForToast(TOAST_ADDED),
                "Details star did not know the channel was removed in the list. Visible toast: '"
                        + details.getToastTextNow() + "'");
        addedChannel = target;

        details.toggleFavorite(); // leave it as it was
        Assert.assertTrue(details.waitForToast(TOAST_REMOVED), "Cleanup remove toast not shown");
        addedChannel = null;

        details.tapBack();
        details.waitUntilClosed();
        log.info("CH-14 passed");
    }

    @Test(priority = 10, description = "CH-15: My channels are kept after logout and login")
    public void verifyMyChannelsKeptAfterRelogin() {
        channels = openChannelsTab();

        ProfilePage profile = new ProfilePage(driver);
        profile.openProfile();
        String userBefore = profile.getUserId();

        channels = openChannelsTab();
        String target = pickChannelNotInMyChannels();
        addFromAllList(target);

        log.info("CH-15: logging out user {}", userBefore);
        profile.logout();

        // Welcome -> Login -> username + password (language stays as before logout).
        loginFromWelcome();

        profile.openProfile();
        Assert.assertEquals(profile.getUserId(), userBefore,
                "Logged back in as a different user. The usernameLogin user in secrets.json"
                        + " must be the same account that is signed in on the device");

        channels = openChannelsTab();
        channels.openMyList();
        channels.waitForChannelsToLoad();
        Assert.assertTrue(channels.containsChannel(target),
                "Channel is not in My channels after logout and login: " + target);
        log.info("CH-15 passed");
    }

    // ------------------------------------------------------------------

    /** Taps the star in the All list and checks the "added" toast. */
    private void addFromAllList(String target) {
        channels.openAllChannels();
        channels.waitForChannelsToLoad();
        log.info("Adding '{}' to My channels", target);
        channels.toggleChannelFavorite(target);
        addedChannel = target;
        Assert.assertTrue(channels.waitForToast(TOAST_ADDED),
                "Toast '" + TOAST_ADDED + "' not shown. Visible toast: '" + channels.getToastTextNow() + "'");
    }

    /** Random visible channel from All that is not already in My channels. Leaves the All list open. */
    private String pickChannelNotInMyChannels() {
        channels.openMyList();
        List<String> favourites = channels.isMyChannelsEmpty() ? List.of() : channels.getVisibleChannelNames();

        channels.openAllChannels();
        channels.waitForChannelsToLoad();
        List<String> candidates = channels.getVisibleChannelNames().stream()
                .filter(n -> !n.isBlank())
                .filter(n -> !favourites.contains(n))
                .toList();
        if (candidates.isEmpty()) {
            throw new SkipException("No visible channel that is not already in My channels");
        }
        return candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
    }

    /** Removes the channel this test added, so My channels stays empty for the next test. */
    @AfterMethod(alwaysRun = true)
    public void removeAddedChannel() {
        if (addedChannel == null) {
            return;
        }
        String name = addedChannel;
        addedChannel = null;
        try {
            loginIfLoggedOut(); // CH-15 may fail between logout and login
            ChannelsPage page = openChannelsTab();
            page.openMyList();
            if (!page.isMyChannelsEmpty() && page.containsChannel(name)) {
                page.toggleChannelFavorite(name);
                page.waitUntilChannelGone(name);
                log.info("Cleanup: removed '{}' from My channels", name);
            }
        } catch (RuntimeException | AssertionError e) {
            log.warn("Cleanup: could not remove '{}' from My channels; remove it manually", name, e);
        }
    }
}
