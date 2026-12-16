package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.Map;

public class VodPage extends BasePage {

    private static final String APP_ID = "tv.mediastage.beetv:id/";

    private final By vodTab = AppiumBy.id(APP_ID + "vodTab");
    private final By vodContainer = AppiumBy.id(APP_ID + "tabsVodContainer");
    private final By title = AppiumBy.id(APP_ID + "titleMain");
    private final By contentScroll = AppiumBy.xpath(
            "//*[@resource-id='" + APP_ID + "sectionsFrame']//android.widget.ScrollView");

    private final By sectionContainer = AppiumBy.id(APP_ID + "listInListContainer");
    private final By sectionTitle = AppiumBy.xpath(
            "//*[@resource-id='" + APP_ID + "listInListContainer']"
                    + "//*[@resource-id='" + APP_ID + "titleMain']");
    private final By sectionContent = AppiumBy.xpath(
            "//*[@resource-id='" + APP_ID + "listInListContainer']"
                    + "//*[@resource-id='" + APP_ID + "vodListRV']");

    private final By moviesBlock = AppiumBy.id(APP_ID + "moviesBlock");
    private final By cartoonsBlock = AppiumBy.id(APP_ID + "cartoonsBlock");
    private final By tvSeriesBlock = AppiumBy.id(APP_ID + "tvseriesBlock");
    private final By myListBlock = AppiumBy.id(APP_ID + "myListBlock");

    private final By subscriptionBanner = AppiumBy.id(APP_ID + "sVodSection");
    private final By bannerTitle = AppiumBy.id(APP_ID + "sVodSectionTV");
    private final By bannerPrice = AppiumBy.id(APP_ID + "allInOnePrice");

    public VodPage(AndroidDriver driver) {
        super(driver);
    }

    public void openVod() {
        tap(vodTab);
        waitForVisible(vodContainer);
        wait.until(d -> "VOD".equals(getText(title)));
        // Returning to VOD may preserve the previous scroll position.
        scrollToEdge("up");
    }

    /** Scrolls the VOD main screen back to the top (it keeps the previous scroll position). */
    public void scrollToTop() {
        scrollToEdge("up");
    }

    /**
     * The VOD main page: title "VOD" and its blocks. Filter results also have the title "VOD", but no blocks
     * (only chips and a grid), so the blocks are required.
     */
    public boolean isVodDisplayed() {
        return isDisplayed(vodContainer) && "VOD".equals(getText(title))
                && isVisibleNow(contentScroll) && driver.findElements(activeFilterChip).isEmpty();
    }

    /** Filter results (chips above a grid) are shown. */
    public boolean isFilterResultDisplayed() {
        return !driver.findElements(activeFilterChip).isEmpty();
    }

    public boolean isMoviesBlockDisplayed() {
        return isDisplayed(moviesBlock);
    }

    public boolean isCartoonsBlockDisplayed() {
        return isDisplayed(cartoonsBlock);
    }

    public boolean isTvSeriesBlockDisplayed() {
        return isDisplayed(tvSeriesBlock);
    }

    public boolean isMyListBlockDisplayed() {
        return isDisplayed(myListBlock);
    }

    public void openMovies() {
        tap(moviesBlock);
    }

    public void openCartoons() {
        tap(cartoonsBlock);
    }

    public void openTvSeries() {
        scrollToLowerBlocks();
        tap(tvSeriesBlock);
    }

    public void openMyList() {
        scrollToLowerBlocks();
        tap(myListBlock);
    }

    public String getSectionTitle() {
        return getText(sectionTitle).trim();
    }

    public boolean isSectionContentDisplayed() {
        return isDisplayed(sectionContent);
    }

    public void returnToVod() {
        if (isVisibleNow(sectionContainer)) {
            tapBack();
        }

        wait.until(ExpectedConditions.and(
                ExpectedConditions.textToBe(title, "VOD"),
                ExpectedConditions.visibilityOfElementLocated(contentScroll)
        ));
    }

    public boolean isSubscriptionBannerDisplayed() {
        return isDisplayed(subscriptionBanner);
    }

    public String getBannerTitle() {
        return getText(bannerTitle).trim();
    }

    public String getBannerPrice() {
        return getText(bannerPrice).trim();
    }

    //==================== SECTION CONTENT (rows / grid of posters) ====================

    private final By itemTitle = AppiumBy.id(APP_ID + "vodBannerNameTV");
    private final By rowTitle = AppiumBy.id(APP_ID + "genreTitle");
    private final By showAll = AppiumBy.id(APP_ID + "show_all");

    /** Titles of the posters currently on screen (rows or grid), trimmed, in screen order. */
    public java.util.List<String> getVisibleItemTitles() {
        try {
            wait.until(d -> !d.findElements(itemTitle).isEmpty());
        } catch (org.openqa.selenium.TimeoutException e) {
            return java.util.List.of();
        }
        java.util.List<String> titles = new java.util.ArrayList<>();
        for (WebElement e : driver.findElements(itemTitle)) {
            try {
                titles.add(e.getText().trim());
            } catch (org.openqa.selenium.StaleElementReferenceException ignored) {
                // poster recycled while reading
            }
        }
        return titles;
    }

    /** Opens the poster with this title (must be on screen). */
    public VodDetailsPage openItem(String title) {
        for (WebElement e : driver.findElements(itemTitle)) {
            if (e.getText().trim().equals(title.trim())) {
                e.click();
                VodDetailsPage details = new VodDetailsPage(driver);
                details.waitForOpen();
                return details;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("VOD item not on screen: " + title);
    }

    /**
     * Opens the poster with this title in a section grid: scrolls the grid back to the top first (it may still be
     * scrolled from earlier), then down to the poster if needed (up to 8 swipes).
     */
    public VodDetailsPage openItemScrolling(String title) {
        for (int up = 0; up < 10; up++) {
            java.util.List<WebElement> grid = driver.findElements(AppiumBy.id(APP_ID + "vodListRV"));
            if (grid.isEmpty() || !(Boolean) driver.executeScript("mobile: scrollGesture", Map.of(
                    "elementId", ((RemoteWebElement) grid.get(0)).getId(), "direction", "up", "percent", 1.0))) {
                break;
            }
        }
        for (int i = 0; i <= 8; i++) {
            for (WebElement e : driver.findElements(itemTitle)) {
                if (e.getText().replaceAll("\\s+", " ").trim().equalsIgnoreCase(title.replaceAll("\\s+", " ").trim())) {
                    e.click();
                    VodDetailsPage details = new VodDetailsPage(driver);
                    details.waitForOpen();
                    return details;
                }
            }
            java.util.List<WebElement> grid = driver.findElements(AppiumBy.id(APP_ID + "vodListRV"));
            if (grid.isEmpty()) {
                break;
            }
            boolean more = (Boolean) driver.executeScript("mobile: scrollGesture", Map.of(
                    "elementId", ((RemoteWebElement) grid.get(0)).getId(), "direction", "down", "percent", 0.6));
            if (!more) {
                break;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("VOD item not in the section grid: " + title);
    }

    /**
     * True if the poster with this title shows the watching-progress bar
     * (saved when more than 5% of a movie was watched).
     */
    public boolean hasWatchingProgress(String title) {
        By posterWithProgress = AppiumBy.xpath(
                // normalize-space: CMS titles can carry a trailing tab or double spaces ("Lilo & Stitch\t")
                "//*[@resource-id='" + APP_ID + "vodBannerNameTV' and normalize-space(@text)="
                        + quote(title.trim().replaceAll("\\s+", " ")) + "]"
                        + "/ancestor::*[.//*[@resource-id='" + APP_ID + "watchingProgressView']][1]");
        for (WebElement poster : driver.findElements(posterWithProgress)) {
            // The nearest container holding a progress bar must be this poster alone, not the whole row.
            if (poster.findElements(itemTitle).size() == 1) {
                return true;
            }
        }
        return false;
    }

    private static String quote(String s) {
        return s.contains("'") ? "\"" + s + "\"" : "'" + s + "'";
    }

    /** Title of the first row in a section ("Show All" row), or empty if the section is a plain grid. */
    public String getFirstRowTitle() {
        var rows = driver.findElements(rowTitle);
        return rows.isEmpty() ? "" : rows.get(0).getText().trim();
    }

    /** Waits up to 10 s for a section's rows to load and reports whether a "Show All" link shows. */
    public boolean isShowAllDisplayed() {
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(10))
                    .until(d -> isVisibleNow(showAll));
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    /** "Show All" right now, without waiting (for pages that never have it, e.g. TV Series). */
    public boolean isShowAllDisplayedNow() {
        return isVisibleNow(showAll);
    }

    public boolean isKeyboardShown() {
        return driver.isKeyboardShown();
    }

    public void tapFirstShowAll() {
        tap(showAll);
    }

    /** Back from a sub-screen (details, Show All list, filter results) one level. */
    public void goBack() {
        tapBack();
    }

    //==================== SEARCH (toolbar) ====================

    private final By searchIcon = AppiumBy.id(APP_ID + "searchIcon");
    private final By searchInput = AppiumBy.id(APP_ID + "inputEt");
    private final By searchClose = AppiumBy.id(APP_ID + "closeIcon");
    private final By emptyLayout = AppiumBy.id(APP_ID + "emptyLayout");

    /** Suggestion layer shown while typing (plain title rows); it covers the results until search is submitted. */
    private static final String HINT_ROWS =
            "//*[@resource-id='" + APP_ID + "vodSearchHintsListRV']//android.widget.TextView";
    private final By hintsList = AppiumBy.id(APP_ID + "vodSearchHintsListRV");

    /** Result posters after submitting: poster titles inside the search layout (not the hint rows). */
    private static final String SEARCH_RESULT_TITLES =
            "//*[contains(@resource-id,'" + APP_ID + "vodSearch') and not(@resource-id='" + APP_ID + "vodSearchHintsListRV')]"
                    + "//*[@resource-id='" + APP_ID + "vodBannerNameTV']";

    /** Taps the search icon; taps once more if the field does not open (a tap during a screen change is lost). */
    public void openSearch() {
        tapUntilVisible(searchIcon, searchInput);
    }

    private void tapUntilVisible(By target, By expected) {
        for (int attempt = 1; ; attempt++) {
            tap(target);                                        // BasePage.tap re-finds a redrawn icon
            try {
                new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(attempt == 1 ? 6 : 15))
                        .until(d -> isVisibleNow(expected));
                return;
            } catch (org.openqa.selenium.TimeoutException e) {
                if (attempt == 2) {
                    throw e;
                }
            }
        }
    }

    /** Types the query only: the suggestion layer appears, results are not shown yet. */
    public void typeSearch(String query) {
        WebElement input = waitForVisible(searchInput);
        input.clear();
        input.sendKeys(query);
    }

    /** Suggestions under the search field while typing (waits up to 8 s for them). */
    public java.util.List<String> getSearchHints() {
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(8))
                    .until(d -> !d.findElements(AppiumBy.xpath(HINT_ROWS)).isEmpty());
        } catch (org.openqa.selenium.TimeoutException e) {
            return java.util.List.of();
        }
        return driver.findElements(AppiumBy.xpath(HINT_ROWS)).stream()
                .map(e -> e.getText().replaceAll("\\s+", " ").trim()).filter(t -> !t.isEmpty()).toList();
    }

    public boolean isSearchHintsDisplayed() {
        return !driver.findElements(AppiumBy.xpath(HINT_ROWS)).isEmpty() || isVisibleNow(hintsList);
    }

    /**
     * The suggestion layer stays hidden for the whole period (checked every 300 ms): it must not come back over the
     * results after the search key or a picked suggestion.
     */
    public boolean searchHintsStayHidden(java.time.Duration period) {
        long end = System.currentTimeMillis() + period.toMillis();
        while (System.currentTimeMillis() < end) {
            if (isSearchHintsDisplayed()) {
                return false;
            }
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return !isSearchHintsDisplayed();
    }

    /** Taps a suggestion row (the user picks a movie before submitting). */
    public void tapSearchHint(String title) {
        String wanted = title.replaceAll("\\s+", " ").trim();
        driver.findElements(AppiumBy.xpath(HINT_ROWS)).stream()
                .filter(e -> e.getText().replaceAll("\\s+", " ").trim().equalsIgnoreCase(wanted))
                .findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("Search hint not shown: " + title))
                .click();
    }

    /**
     * Presses the keyboard's search key, like the user. The keyboard stays open: hiding it can also close the
     * suggestion list, which would hide a bug where the list stays over the results.
     */
    public void submitSearch() {
        driver.executeScript("mobile: performEditorAction", java.util.Map.of("action", "search"));
    }

    /** Types the query and presses the search key at once, before the suggestions have loaded (a fast user). */
    public void typeAndSubmitAtOnce(String query) {
        WebElement input = waitForVisible(searchInput);
        input.clear();
        input.sendKeys(query);
        submitSearch();
    }

    public void hideKeyboardIfShown() {
        if (driver.isKeyboardShown()) {
            driver.hideKeyboard();
        }
    }

    /** Types the query, submits it with the keyboard's search key and hides the keyboard (for tests that only need results). */
    public void search(String query) {
        typeSearch(query);
        submitSearch();
        waitForSearchResults();
        hideKeyboardIfShown();
    }

    /** Waits for results; returns their titles (empty if the empty state shows instead). */
    public java.util.List<String> waitForSearchResults() {
        try {
            wait.until(d -> !d.findElements(AppiumBy.xpath(
                    SEARCH_RESULT_TITLES)).isEmpty()
                    || isVisibleNow(emptyLayout));
        } catch (org.openqa.selenium.TimeoutException e) {
            return java.util.List.of();
        }
        return driver.findElements(AppiumBy.xpath(
                        SEARCH_RESULT_TITLES))
                .stream().map(e -> e.getText().trim()).toList();
    }

    public boolean isSearchEmptyStateDisplayed() {
        return isVisibleNow(emptyLayout);
    }

    /** Visible texts inside the empty state (e.g. "No results"). */
    public String getEmptyStateText() {
        return driver.findElements(AppiumBy.xpath(
                        "//*[@resource-id='" + APP_ID + "emptyLayout']//android.widget.TextView"))
                .stream().map(e -> e.getText().trim()).filter(t -> !t.isEmpty())
                .collect(java.util.stream.Collectors.joining(" "));
    }

    /** An XPath string literal for any text (handles both quote kinds). */
    private static String xpathLiteral(String s) {
        if (!s.contains("'")) {
            return "'" + s + "'";
        }
        if (!s.contains("\"")) {
            return "\"" + s + "\"";
        }
        return "concat('" + s.replace("'", "', \"'\", '") + "')";
    }

    /** Taps the search result whose title equals this one (whitespace collapsed, case ignored). */
    public VodDetailsPage openSearchResult(String title) {
        String wanted = title.replaceAll("\\s+", " ").trim();
        for (WebElement e : driver.findElements(AppiumBy.xpath(
                SEARCH_RESULT_TITLES))) {
            if (e.getText().replaceAll("\\s+", " ").trim().equalsIgnoreCase(wanted)) {
                if (driver.isKeyboardShown()) {
                    driver.hideKeyboard();
                }
                // The grid moves while the keyboard closes; a tap then is lost. Re-find this title and tap it
                // once it is still.
                String text = e.getText();
                tapWhenStill(AppiumBy.xpath(SEARCH_RESULT_TITLES + "[@text=" + xpathLiteral(text) + "]"));
                VodDetailsPage details = new VodDetailsPage(driver);
                details.waitForOpen();
                return details;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Search result not on screen: " + title);
    }

    public boolean isSearchOpen() {
        return isVisibleNow(searchInput);
    }

    public void closeSearch() {
        if (driver.isKeyboardShown()) {
            driver.hideKeyboard();
        }
        if (isSearchOpen()) {
            tap(searchClose);
            waitUntilHidden(searchInput);
        }
    }

    //==================== FILTER ====================

    private final By filterIcon = AppiumBy.id(APP_ID + "filterIcon");
    private final By filterTitle = AppiumBy.xpath("//*[@resource-id='" + APP_ID + "titleTV' and @text='Filter']");
    private final By filterCategories = AppiumBy.xpath(
            "//*[@resource-id='" + APP_ID + "movieTypesRV']//android.widget.TextView");
    private final By filterGenres = AppiumBy.id(APP_ID + "vodFilterGenreTV");
    private final By filterApply = AppiumBy.id(APP_ID + "btnSubmit");
    private final By filterClear = AppiumBy.id(APP_ID + "clearTV");
    private final By filterClose = AppiumBy.id(APP_ID + "closeTV");
    private final By activeFilterChip = AppiumBy.id(APP_ID + "filterNameTv");

    /** Whether the filter icon shows; waits up to 5 s (right after opening a section the toolbar is still loading). */
    public boolean isFilterIconDisplayed() {
        for (long end = System.currentTimeMillis() + 5_000; ; ) {
            if (isVisibleNow(filterIcon)) {
                return true;
            }
            if (System.currentTimeMillis() > end) {
                return false;
            }
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
    }

    public void openFilter() {
        tapUntilVisible(filterIcon, filterTitle);
    }

    public java.util.List<String> getFilterCategories() {
        return driver.findElements(filterCategories).stream()
                .map(e -> e.getText().trim()).filter(t -> !t.isEmpty()).toList();
    }

    public java.util.List<String> getFilterGenres() {
        return driver.findElements(filterGenres).stream()
                .map(e -> e.getText().trim()).filter(t -> !t.isEmpty()).toList();
    }

    public void selectFilterGenre(String genre) {
        for (WebElement e : driver.findElements(filterGenres)) {
            if (e.getText().trim().equals(genre)) {
                e.click();
                return;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Genre not in filter: " + genre);
    }

    /** Picks the category (Movies, Cartoons, TV Series) in the filter; the genre list reloads for it. */
    public void selectFilterCategory(String category) {
        for (WebElement e : driver.findElements(filterCategories)) {
            if (e.getText().trim().equalsIgnoreCase(category.trim())) {
                e.click();
                return;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Category not in filter: " + category
                + " (shown: " + getFilterCategories() + ")");
    }

    public void applyFilter() {
        tap(filterApply);
        waitUntilHidden(filterTitle);
    }

    public void clearFilter() {
        tap(filterClear);
    }

    public void closeFilter() {
        if (isVisibleNow(filterTitle)) {
            tap(filterClose);
            waitUntilHidden(filterTitle);
        }
    }

    /** Active filter chips shown above the results after Apply (they appear a moment after Apply). */
    public java.util.List<String> getActiveFilters() {
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(6))
                    .until(d -> !d.findElements(activeFilterChip).isEmpty());
        } catch (org.openqa.selenium.TimeoutException e) {
            return java.util.List.of();
        }
        return driver.findElements(activeFilterChip).stream()
                .map(e -> e.getText().trim()).filter(t -> !t.isEmpty()).toList();
    }

    //==================== TABS: Sections / My packages ====================

    private final By myPackagesTab = AppiumBy.accessibilityId("My packages");
    private final By sectionsTab = AppiumBy.accessibilityId("Sections");
    private final By packagesList = AppiumBy.id(APP_ID + "shop_packages_RV");
    private final By packageTitle = AppiumBy.id(APP_ID + "packageTitleTV");

    public boolean isMyPackagesTabDisplayed() {
        return isVisibleNow(myPackagesTab);
    }

    public void openMyPackages() {
        tap(myPackagesTab);
    }

    public void openSections() {
        if (isVisibleNow(sectionsTab)) {
            tap(sectionsTab);
        }
    }

    /** Owned VOD packages, or an empty list (then check the empty state). */
    public java.util.List<String> getMyPackageTitles() {
        try {
            wait.until(d -> !d.findElements(packagesList).isEmpty() || isVisibleNow(emptyLayout));
        } catch (org.openqa.selenium.TimeoutException e) {
            return java.util.List.of();
        }
        return driver.findElements(packageTitle).stream().map(e -> e.getText().trim()).toList();
    }

    public void scrollToLowerBlocks() {
        scrollToEdge("down");
    }

    private void scrollToEdge(String direction) {
        for (int attempt = 0; attempt < 5; attempt++) {
            WebElement scroll = waitForVisible(contentScroll);
            boolean canScrollMore = (Boolean) driver.executeScript(
                    "mobile: scrollGesture",
                    Map.of(
                            "elementId", ((RemoteWebElement) scroll).getId(),
                            "direction", direction,
                            "percent", 0.8
                    )
            );

            if (!canScrollMore) {
                return;
            }
        }

        throw new IllegalStateException("VOD did not reach the " + direction
                + " scroll boundary after 5 attempts");
    }
}
