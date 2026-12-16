package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

public class ChannelsPage extends BasePage {

    public enum ChannelList {
        ALL,
        MY_LIST
    }

    private ChannelList selectedList = ChannelList.ALL;

    private final By screenTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By profileTab =
            AppiumBy.id("tv.mediastage.beetv:id/profileTab");

    private final By allTab =
            AppiumBy.accessibilityId("All");

    private final By myListTab =
            AppiumBy.accessibilityId("My channels");

    private final By allChannelsList =
            AppiumBy.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/channelsParentFrame']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/rvChannels']"
            );

    private final By favoriteChannelsList =
            AppiumBy.xpath(
                    "//*[@resource-id='tv.mediastage.beetv:id/favoriteFrameContainer']" +
                            "//*[@resource-id='tv.mediastage.beetv:id/rvChannels']"
            );

    private final By channelName =
            AppiumBy.id("tv.mediastage.beetv:id/txtChanelProgram");

    private final By favoriteIcon =
            AppiumBy.id("tv.mediastage.beetv:id/my_list_icon");

    private final By searchIcon =
            AppiumBy.id("tv.mediastage.beetv:id/searchIcon");

    private final By searchInput =
            AppiumBy.id("tv.mediastage.beetv:id/inputEt");

    private final By searchCloseIcon =
            AppiumBy.id("tv.mediastage.beetv:id/closeIcon");

    private final By banner =
            AppiumBy.id("tv.mediastage.beetv:id/bannerViewpager");

    public boolean isBannerDisplayed() {
        return isDisplayed(banner);
    }

    public ChannelsPage(AndroidDriver driver) {
        super(driver);
    }

    //======================== SEARCH ==============================

    public void openSearch() {
        if (!isSearchOpen()) {
            tap(searchIcon);
        }
        waitForVisible(searchInput);
    }

    public boolean isSearchOpen() {
        return isVisibleNow(searchInput);
    }

    public void searchChannel(String query) {
        openSearch();
        type(searchInput, query);
    }

    public String getSearchQuery() {
        return getText(searchInput);
    }

    /** An empty EditText reports its hint ("Search for…") as text, so treat the hint as empty. */
    public boolean isSearchQueryEmpty() {
        WebElement input = waitForVisible(searchInput);
        String text = input.getText();
        if (text == null || text.isBlank()) {
            return true;
        }
        String hint;
        try {
            hint = input.getAttribute("hint");
        } catch (RuntimeException e) {
            hint = null;
        }
        return text.equals(hint) || text.equals("Search for…");
    }

    /** Waits until the search shows no channel rows (the app shows a blank list, no message). */
    public void waitForNoSearchResults() {
        wait.until(d -> {
            try {
                return getVisibleChannelNames().isEmpty();
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                return false;
            }
        });
    }

    public ChannelDetailsPage openChannelByName(String name) {
        for (WebElement row : getChannelRows()) {
            List<WebElement> names = row.findElements(channelName);
            if (!names.isEmpty() && names.get(0).getText().trim().equals(name.trim())) {
                row.click();
                return new ChannelDetailsPage(driver);
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Channel row not found: " + name);
    }

    public void closeSearch() {
        if (isSearchOpen()) {
            tap(searchCloseIcon);
            waitUntilHidden(searchInput);
        }
    }

    /** Names of the channel rows currently rendered in the active list, trimmed. */
    public List<String> getVisibleChannelNames() {
        return getChannelRows().stream()
                .map(row -> row.findElements(channelName))
                .filter(names -> !names.isEmpty())
                .map(names -> names.get(0).getText().trim())
                .toList();
    }

    // Second line of a channel row: the program airing now, or "No Program".
    private final By channelProgram = AppiumBy.id("tv.mediastage.beetv:id/txtChannelTitle");

    public static final String NO_PROGRAM = "No Program";

    /** Visible rows as name -> current program text (in list order). */
    public java.util.Map<String, String> getVisibleChannelPrograms() {
        java.util.Map<String, String> result = new java.util.LinkedHashMap<>();
        for (WebElement row : getChannelRows()) {
            try {
                List<WebElement> names = row.findElements(channelName);
                List<WebElement> programs = row.findElements(channelProgram);
                if (!names.isEmpty()) {
                    result.put(names.get(0).getText().trim(),
                            programs.isEmpty() ? "" : programs.get(0).getText().trim());
                }
            } catch (org.openqa.selenium.StaleElementReferenceException ignored) {
                // row recycled while reading
            }
        }
        return result;
    }

    /** Scrolls the active channel list down by about one screen. */
    /** Scrolls the current list (All or My channels) back to its first rows. */
    public void scrollChannelListToTop() {
        scrollListToTop(getActiveListLocator());
    }

    public void scrollChannelListDown() {
        WebElement list = driver.findElement(AppiumBy.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/"
                        + (selectedList == ChannelList.ALL ? "channelsParentFrame" : "favoriteFrameContainer")
                        + "']//*[@resource-id='tv.mediastage.beetv:id/rvChannels']"));
        driver.executeScript("mobile: scrollGesture", java.util.Map.of(
                "elementId", ((org.openqa.selenium.remote.RemoteWebElement) list).getId(),
                "direction", "down",
                "percent", 0.7));
    }

    /**
     * Scrolls the list (up to maxScrolls times) until a visible channel's program text matches.
     * Returns that channel's name with its row on screen, or null if none matched.
     */
    public String findChannelByProgram(java.util.function.Predicate<String> programMatches, int maxScrolls) {
        return findChannel((name, program) -> programMatches.test(program), maxScrolls);
    }

    /** Like findChannelByProgram, but the condition sees both the channel name and its program text. */
    public String findChannel(java.util.function.BiPredicate<String, String> matches, int maxScrolls) {
        for (int i = 0; i <= maxScrolls; i++) {
            var visible = getVisibleChannelPrograms();
            org.slf4j.LoggerFactory.getLogger(ChannelsPage.class)
                    .info("Channel rows (scroll {}): {}", i, visible);
            for (var entry : visible.entrySet()) {
                if (matches.test(entry.getKey(), entry.getValue())) {
                    return entry.getKey();
                }
            }
            if (i < maxScrolls) {
                scrollChannelListDown();
            }
        }
        return null;
    }

    /** Waits until the visible results contain only channels whose name contains the query. */
    public List<String> waitForSearchResults(String query) {
        String expected = query.trim().toLowerCase();
        return wait.until(d -> {
            try {
                List<String> names = getVisibleChannelNames();
                boolean filtered = !names.isEmpty() && names.stream()
                        .allMatch(n -> n.toLowerCase().contains(expected));
                return filtered ? names : null;
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                return null;
            }
        });
    }

    private By getActiveListLocator() {
        return selectedList == ChannelList.ALL
                ? allChannelsList
                : favoriteChannelsList;
    }

    private By getActiveTabLocator() {
        return selectedList == ChannelList.ALL
                ? allTab
                : myListTab;
    }

    public void selectList(ChannelList list) {
        By tab = list == ChannelList.ALL ? allTab : myListTab;
        revealListTabs(tab);

        if (!Boolean.parseBoolean(
                driver.findElement(tab).getAttribute("selected")
        )) {
            tap(tab);
        }

        wait.until(d ->
                Boolean.parseBoolean(
                        d.findElement(tab).getAttribute("selected")
                )
        );

        selectedList = list;

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        getActiveListLocator()
                )
        );
    }

    /**
     * The All / My channels tabs can be missing for a moment (the screen still settling after setup) or
     * scrolled out with the list. Waits for the tab, scrolling the current list back to the top once.
     */
    private void revealListTabs(By tab) {
        org.openqa.selenium.support.ui.WebDriverWait shortWait =
                new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(5));
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                shortWait.until(ExpectedConditions.visibilityOfElementLocated(tab));
                return;
            } catch (org.openqa.selenium.TimeoutException e) {
                if (attempt == 0 && !driver.findElements(getActiveListLocator()).isEmpty()) {
                    scrollListToTop(getActiveListLocator());
                }
            }
        }
        waitForVisible(tab);   // last try with the normal wait; fails with the usual message
    }

    public void openAllChannels() {
        selectList(ChannelList.ALL);
    }

    public void openMyList() {
        selectList(ChannelList.MY_LIST);
    }

    public boolean isChannelsScreenDisplayed() {
        try {
            wait.until(
                    ExpectedConditions.textToBe(
                            screenTitle,
                            "TV Channels"
                    )
            );

            if (isDisplayed(getActiveListLocator())) {
                return true;
            }
            // an account may have no channels at all: the TV Channels screen is still the right screen, with its
            // list area (channelsParentFrame / favoriteFrameContainer) but no rows
            return !driver.findElements(AppiumBy.id("tv.mediastage.beetv:id/"
                    + (selectedList == ChannelList.ALL ? "channelsParentFrame" : "favoriteFrameContainer"))).isEmpty()
                    || !driver.findElements(allTab).isEmpty();

        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    /** True when the current list shows no channel row (checked after a short wait for rows to appear). */
    public boolean hasNoChannels() {
        return !hasChannels();
    }

    public boolean isSelectedListDisplayed() {
        return isDisplayed(getActiveListLocator())
                && Boolean.parseBoolean(
                driver.findElement(getActiveTabLocator())
                        .getAttribute("selected")
        );
    }

    public String getScreenTitle() {
        return getText(screenTitle);
    }

    public int getVisibleChannelCount() {
        return getChannelRows().size();
    }

    private List<WebElement> getChannelRows() {

        String containerId = selectedList == ChannelList.ALL
                ? "channelsParentFrame"
                : "favoriteFrameContainer";

        By rows = AppiumBy.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/" + containerId + "']" +
                        "//*[@resource-id='tv.mediastage.beetv:id/rvChannels']" +
                        "/android.widget.LinearLayout"
        );

        return driver.findElements(rows);
    }

    public String getChannelName(int index) {
        List<WebElement> channelRows = getChannelRows();
        if (index < 0 || index >= channelRows.size()) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + channelRows.size());
        }

        return channelRows.get(index).findElement(channelName).getText();
    }

    public boolean containsChannel(String name) {
        // CMS names can have trailing spaces ("Նոր Հայաստան "), so compare trimmed.
        return getChannelRows().stream()
                .anyMatch(row ->
                        row.findElement(channelName)
                                .getText()
                                .trim()
                                .equals(name.trim())
                );
    }

    //======================== MY CHANNELS =========================

    private final By myChannelsEmptyText =
            AppiumBy.id("tv.mediastage.beetv:id/emptyMyListTextView");

    public boolean isMyChannelsEmptyStateDisplayed() {
        return isDisplayed(myChannelsEmptyText);
    }

    public boolean isMyChannelsEmptyStateDisplayedNow() {
        return isVisibleNow(myChannelsEmptyText);
    }

    public String getMyChannelsEmptyText() {
        return getText(myChannelsEmptyText).trim();
    }

    /** True if My channels has no rows; switches to the My channels tab. */
    public boolean isMyChannelsEmpty() {
        openMyList();
        try {
            wait.until(d -> isVisibleNow(myChannelsEmptyText) || !getChannelRows().isEmpty());
        } catch (org.openqa.selenium.TimeoutException ignored) {
            // fall through to the row check
        }
        return getChannelRows().isEmpty();
    }

    /** Taps the star of the row with this name in the active list. */
    public void toggleChannelFavorite(String name) {
        for (WebElement row : getChannelRows()) {
            List<WebElement> names = row.findElements(channelName);
            if (!names.isEmpty() && names.get(0).getText().trim().equals(name.trim())) {
                row.findElement(favoriteIcon).click();
                return;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Channel row not found: " + name);
    }

    public void waitUntilChannelGone(String name) {
        wait.until(d -> {
            try {
                return !containsChannel(name);
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                return false;
            }
        });
    }

    public ChannelDetailsPage openChannel(int index) {
        List<WebElement> rows = getChannelRows();

        if (index < 0 || index >= rows.size()) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + rows.size());
        }

        rows.get(index).click();
        return new ChannelDetailsPage(driver);
    }

    public void toggleChannelFavorite(int index) {
        getChannelRows().get(index)
                .findElement(favoriteIcon)
                .click();
    }

    public boolean isChannelInMyList(String name) {
        selectList(ChannelList.MY_LIST);
        return containsChannel(name);
    }

    public void openProfile() {
        tap(profileTab);
    }

    public void waitForChannelsToLoad() {
        wait.until(driver ->
                !getChannelRows().isEmpty()
        );
    }

    public boolean hasChannels() {
        try {
            waitForChannelsToLoad();
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    //========================DEBUG=================================
    public void debugChannelLocators() {

        By allContainer = AppiumBy.id(
                "tv.mediastage.beetv:id/channelsParentFrame"
        );

        By recyclerView = AppiumBy.id(
                "tv.mediastage.beetv:id/rvChannels"
        );

        By channelNames = AppiumBy.id(
                "tv.mediastage.beetv:id/txtChanelProgram"
        );

        System.out.println("=== CHANNEL DEBUG ===");

        System.out.println(
                "All container count: " +
                        driver.findElements(allContainer).size()
        );

        System.out.println(
                "RecyclerView count: " +
                        driver.findElements(recyclerView).size()
        );

        System.out.println(
                "Active list count: " +
                        driver.findElements(getActiveListLocator()).size()
        );

        System.out.println(
                "Channel name count: " +
                        driver.findElements(channelNames).size()
        );

        System.out.println(
                "Selected All: " +
                        driver.findElement(allTab).getAttribute("selected")
        );

        System.out.println("=====================");
    }
}
