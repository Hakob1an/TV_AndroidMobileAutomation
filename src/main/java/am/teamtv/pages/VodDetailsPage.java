package am.teamtv.pages;

import am.teamtv.pages.components.ChannelPlayerComponent;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Movie / cartoon / TV series details (layout fragment_description_vod):
 * trailer player or poster, title, year / IMDb / duration / languages, play button, bookmark (My list),
 * genres, director, cast, country, provider text, description, seasons (series), Recommended row.
 */
public class VodDetailsPage extends BasePage {

    private static final String ID = "tv.mediastage.beetv:id/";

    private final By parent = AppiumBy.id(ID + "vodDescriptionParent");
    private final By title = AppiumBy.id(ID + "titleTV");
    private final By year = AppiumBy.id(ID + "yearTV");
    private final By imdb = AppiumBy.id(ID + "imdbRating");
    private final By duration = AppiumBy.id(ID + "durationTV");
    private final By languages = AppiumBy.id(ID + "availableLanguagesTV");
    private final By playButton = AppiumBy.id(ID + "playFullVod");
    private final By bookmark = AppiumBy.id(ID + "bookmarkButton");
    private final By genres = AppiumBy.id(ID + "genresSecondRowTV");
    private final By director = AppiumBy.id(ID + "directorTV");
    private final By cast = AppiumBy.id(ID + "castTV");
    private final By country = AppiumBy.id(ID + "countryTV");
    private final By description = AppiumBy.id(ID + "descriptionTV");
    /** Play icon on the poster above Watch (its frame playTrailerButtonFrame is not clickable). */
    private final By trailerButton = AppiumBy.id(ID + "playPosterIv");
    private final By scrollView = AppiumBy.id(ID + "scrollView");
    private final By recommendedTitle = AppiumBy.xpath(
            "//*[@resource-id='" + ID + "genreTitle' and @text='Recommended']");
    private final By providerText = AppiumBy.xpath(
            "//*[contains(@text,'Content is provided by')]");

    // Series
    private final By seasonTabs = AppiumBy.id(ID + "seasons_tabslayout");
    private final By episodeName = AppiumBy.id(ID + "seriesNameTV");
    private final By buySeason = AppiumBy.id(ID + "buySeason");

    // Full-screen player and dialogs
    private final By fullPlayer = AppiumBy.id(ID + "fullVodFrame");
    /**
     * "Payment" bottom sheet for a movie, cartoon, episode or season (purchaseParent > purchaseContainer; the VOD
     * filter screen also uses purchaseParent, but has no purchaseContainer). Closed by Back or a swipe down (a tap outside does not close it).
     */
    private final By purchaseDialog = AppiumBy.id(ID + "purchaseContainer");
    private final By purchaseItemTitle = AppiumBy.id(ID + "vodTitle");
    private final By purchasePrice = AppiumBy.id(ID + "priceTitle");
    private final By purchasePayButton = AppiumBy.xpath(
            "//*[@resource-id='" + ID + "purchaseContainer']//*[@resource-id='" + ID + "actionButton']");
    private final By dialogMessage = AppiumBy.id(ID + "msg_textview");
    private final By dialogOk = AppiumBy.id(ID + "actionButton1");
    private final By dialogCancel = AppiumBy.id(ID + "actionButton2");

    public VodDetailsPage(AndroidDriver driver) {
        super(driver);
    }

    public void waitForOpen() {
        waitForVisible(parent);
        waitForVisible(title);
    }

    public boolean isDisplayed() {
        return isVisibleNow(parent);
    }

    public String getTitle() {
        return getText(title).trim();
    }

    /** Text of a field, or "" if the view is not shown. Scrolls the info area once if needed. */
    private String optionalText(By field) {
        if (!isVisibleNow(field)) {
            scrollInfoDown();
        }
        return isVisibleNow(field) ? driver.findElement(field).getText().trim() : "";
    }

    public String getYear() { return optionalText(year); }
    public String getImdbRating() { return optionalText(imdb); }
    public String getDuration() { return optionalText(duration); }
    public String getLanguages() { return optionalText(languages); }
    public String getGenres() { return optionalText(genres); }
    public String getDirector() { return optionalText(director); }
    public String getCast() { return optionalText(cast); }
    public String getCountry() { return optionalText(country); }
    public String getDescription() { return optionalText(description); }

    public boolean isProviderTextDisplayed() {
        if (!isVisibleNow(providerText)) {
            scrollInfoDown();
        }
        return isVisibleNow(providerText);
    }

    public boolean isRecommendedDisplayed() {
        for (int i = 0; i < 3 && !isVisibleNow(recommendedTitle); i++) {
            scrollInfoDown();
        }
        return isVisibleNow(recommendedTitle);
    }

    public void scrollInfoDown() {
        scrollInfo("down");
    }

    public void scrollInfoUp() {
        scrollInfo("up");
    }

    private void scrollInfo(String direction) {
        var views = driver.findElements(scrollView);
        if (views.isEmpty()) {
            return;
        }
        driver.executeScript("mobile: scrollGesture", Map.of(
                "elementId", ((org.openqa.selenium.remote.RemoteWebElement) views.get(0)).getId(),
                "direction", direction, "percent", 0.6));
    }

    //==================== PLAY / PURCHASE ====================

    /** Text on the play button: "Watch Movie" (included), "Watch" / "Buy …" / "Subscribe" (needs purchase). */
    public String getPlayButtonText() {
        return getText(playButton).trim();
    }

    /** Taps Watch once the details page has settled (a tap while it still moves is lost). */
    public void tapPlay() {
        tapWhenStill(playButton);
    }

    public boolean waitForFullPlayer(Duration timeout) {
        return waitFor(timeout, fullPlayer);
    }

    public boolean isFullPlayerDisplayed() {
        return isVisibleNow(fullPlayer);
    }

    /** Player controls of the full-screen VOD player (same controls as the channel player). */
    public ChannelPlayerComponent fullPlayer() {
        return new ChannelPlayerComponent(driver, "playerView");
    }

    /** Player controls of the trailer shown on top of the details screen. */
    public ChannelPlayerComponent trailerPlayer() {
        return new ChannelPlayerComponent(driver, "internalPlayerView");
    }

    public boolean waitForPurchaseDialog(Duration timeout) {
        return waitFor(timeout, purchaseDialog);
    }

    public boolean isPurchaseDialogDisplayed() {
        return isVisibleNow(purchaseDialog);
    }

    /** What the purchase dialog sells: the movie / episode title (or the season for "Buy Season"). */
    public String getPurchaseItemTitle() {
        return isVisibleNow(purchaseItemTitle) ? driver.findElement(purchaseItemTitle).getText().trim() : "";
    }

    /** Price line of the purchase dialog, e.g. "100 ֏ / 24 hours". */
    public String getPurchasePrice() {
        return isVisibleNow(purchasePrice) ? driver.findElement(purchasePrice).getText().trim() : "";
    }

    /** "Pay" button text (never tapped by the tests). */
    public String getPayButtonText() {
        return isVisibleNow(purchasePayButton) ? driver.findElement(purchasePayButton).getText().trim() : "";
    }

    /** Taps above the purchase card (the "outside" area; it does not close the sheet, see swipePurchaseDown). */
    public void tapOutsidePurchase() {
        org.openqa.selenium.Rectangle sheet = driver.findElement(purchaseDialog).getRect();
        // a finger-like tap (100 ms press) on the dimmed area above the sheet
        int x = sheet.getX() + sheet.getWidth() / 2;
        int y = sheet.getY() / 2;
        tapAt(x, y);
    }

    /**
     * Swipes the purchase sheet down from its title band; true if it closed within 5 s. (The sheet's own frame fills
     * the screen above the card, so a tap "outside" lands on the sheet and does not close it, as in the Shop.)
     */
    public boolean swipePurchaseDown() {
        org.openqa.selenium.Rectangle r = driver.findElement(purchaseDialog).getRect();
        driver.executeScript("mobile: swipeGesture", java.util.Map.of(
                "left", r.getX() + 50, "top", r.getY() + 20, "width", r.getWidth() - 100, "height", r.getHeight() / 2,
                "direction", "down", "percent", 0.9, "speed", 2500));
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(5))
                    .until(d -> d.findElements(purchaseDialog).isEmpty());
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    //==================== TRAILER ====================

    public boolean isTrailerButtonDisplayed() {
        return isVisibleNow(trailerButton);
    }

    public void tapTrailer() {
        tap(trailerButton);
    }

    //==================== MY LIST ====================

    public void tapBookmark() {
        tap(bookmark);
    }

    public boolean isBookmarkDisplayed() {
        return isVisibleNow(bookmark);
    }

    //==================== SERIES ====================

    /** Scrolls to the season tabs: down first (below the description), then back up if the page went past them. */
    public boolean isSeasonTabsDisplayed() {
        for (int i = 0; i < 3 && !isVisibleNow(seasonTabs); i++) {
            scrollInfoDown();
        }
        for (int i = 0; i < 4 && !isVisibleNow(seasonTabs); i++) {
            scrollInfoUp();
        }
        return isVisibleNow(seasonTabs);
    }

    public List<String> getSeasonTabs() {
        return driver.findElements(AppiumBy.xpath(
                        "//*[@resource-id='" + ID + "seasons_tabslayout']//android.widget.TextView"))
                .stream().map(e -> e.getText().trim()).filter(t -> !t.isEmpty()).toList();
    }

    public List<String> getVisibleEpisodes() {
        for (int i = 0; i < 3 && driver.findElements(episodeName).isEmpty(); i++) {
            scrollInfoDown();
        }
        return driver.findElements(episodeName).stream().map(e -> e.getText().trim()).toList();
    }

    public void tapEpisode(int index) {
        driver.findElements(episodeName).get(index).click();
    }

    /** Taps the season tab with this name (e.g. "Season 2"); no-op if it is already the only/selected one. */
    public void selectSeason(String name) {
        isSeasonTabsDisplayed();
        String wanted = name.replaceAll("\\s+", " ").trim();
        for (WebElement tab : driver.findElements(AppiumBy.xpath(
                "//*[@resource-id='" + ID + "seasons_tabslayout']//*[@content-desc]"))) {
            if (tab.getAttribute("content-desc").replaceAll("\\s+", " ").trim().equalsIgnoreCase(wanted)) {
                tab.click();
                return;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Season tab not found: " + name + " in " + getSeasonTabs());
    }

    /**
     * Taps episode number n of the selected season: the row whose name ends with "Episode n" (or " n"),
     * otherwise the n-th row. Scrolls down a few times if it is not on screen yet.
     */
    public void tapEpisodeNumber(int n) {
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("(?i)(?<!\\d)0*" + n + "\\s*$");
        for (int attempt = 0; attempt < 4; attempt++) {
            List<WebElement> rows = driver.findElements(episodeName);
            for (WebElement row : rows) {
                if (p.matcher(row.getText().trim()).find()) {
                    row.click();
                    return;
                }
            }
            if (attempt == 0 && rows.size() >= n && rows.stream().noneMatch(r -> r.getText().matches(".*\\d+\\s*$"))) {
                rows.get(n - 1).click();                     // names without numbers: use the position
                return;
            }
            scrollInfoDown();
        }
        throw new org.openqa.selenium.NoSuchElementException("Episode " + n + " not found in " + getVisibleEpisodes());
    }

    /** Name of the season tab that is selected now (e.g. "Season 2"), or empty if none is marked. */
    public String getSelectedSeason() {
        isSeasonTabsDisplayed();
        for (WebElement tab : driver.findElements(AppiumBy.xpath(
                "//*[@resource-id='" + ID + "seasons_tabslayout']//*[@content-desc]"))) {
            if ("true".equals(tab.getAttribute("selected"))) {
                return tab.getAttribute("content-desc").replaceAll("\\s+", " ").trim();
            }
        }
        return "";
    }

    /**
     * Names of all episode rows of the selected season, scrolling down through the list (the page shows only a few
     * at a time); then scrolls back up so the season tabs show again.
     */
    public List<String> getAllEpisodes() {
        java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>(getVisibleEpisodes());
        for (int i = 0; i < 8; i++) {
            int before = names.size();
            scrollInfoDown();
            driver.findElements(episodeName).forEach(e -> names.add(e.getText().trim()));
            if (names.size() == before) {
                break;
            }
        }
        isSeasonTabsDisplayed();
        return new java.util.ArrayList<>(names);
    }

    /**
     * Name of episode row n of the selected season (its name ends with the number), scrolled fully into view: a row
     * at the screen edge (e.g. only 7 px above the bottom bar) shows its name but not its progress bar. Null if not found.
     */
    private WebElement findEpisodeRowName(int n) {
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("(?i)(?<!\\d)0*" + n + "\\s*$");
        WebElement partly = null;
        for (int attempt = 0; attempt < 6; attempt++) {
            for (WebElement row : driver.findElements(episodeName)) {
                if (p.matcher(row.getText().trim()).find()) {
                    if (row.getRect().getHeight() >= 40) {
                        return row;                                // the name is fully shown, so is its row
                    }
                    partly = row;
                }
            }
            scrollInfoDown();
        }
        return partly;
    }

    /**
     * Whether the row of episode n (selected season) shows its watch-progress bar (watchingProgressView, under the
     * episode name). Searched from the whole page: UiAutomator2 cannot search upwards (ancestor::) from an element.
     */
    public boolean episodeHasProgress(int n) {
        WebElement name = findEpisodeRowName(n);
        if (name == null) {
            throw new org.openqa.selenium.NoSuchElementException("Episode " + n + " row not found in " + getVisibleEpisodes());
        }
        String text = name.getText().trim().replaceAll("\\s+", " ");
        By rowWithBar = AppiumBy.xpath("//*[@resource-id='" + ID + "seriesNameTV' and normalize-space(@text)=" + quote(text) + "]"
                + "/ancestor::*[.//*[@resource-id='" + ID + "watchingProgressView']][1]");
        for (WebElement row : driver.findElements(rowWithBar)) {
            // the nearest container holding a bar must be this episode's row alone, not the whole list
            if (row.findElements(episodeName).size() == 1) {
                return true;
            }
        }
        return false;
    }

    /** XPath string literal for any text (also with quotes in it). */
    private static String quote(String s) {
        if (!s.contains("'")) {
            return "'" + s + "'";
        }
        if (!s.contains("\"")) {
            return "\"" + s + "\"";
        }
        return "concat('" + s.replace("'", "', \"'\", '") + "')";
    }

    /** "Buy Season" above the episodes of a season that is not available; scrolls down a little to find it. */
    public void tapBuySeason() {
        isBuySeasonDisplayed();
        tap(buySeason);
    }

    public boolean isBuySeasonDisplayed() {
        for (int i = 0; i < 2 && !isVisibleNow(buySeason); i++) {
            scrollInfoDown();
        }
        return isVisibleNow(buySeason);
    }

    //==================== DIALOGS ====================

    public String waitForDialogMessage(Duration timeout) {
        if (!waitFor(timeout, dialogMessage)) {
            return null;
        }
        return driver.findElement(dialogMessage).getText().trim();
    }

    public void confirmDialog() {
        tap(dialogOk);
        waitUntilHidden(dialogMessage);
    }

    public void cancelDialog() {
        tap(dialogCancel);
        waitUntilHidden(dialogMessage);
    }

    public boolean isDialogDisplayed() {
        return isVisibleNow(dialogMessage);
    }

    public void pressSystemBack() {
        tapSystemBackButton();
    }

    private boolean waitFor(Duration timeout, By locator) {
        try {
            new WebDriverWait(driver, timeout, Duration.ofMillis(300))
                    .until(ExpectedConditions.visibilityOfElementLocated(locator));
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public void waitUntilClosed() {
        waitUntilHidden(parent);
    }

    @SuppressWarnings("unused")
    private WebElement element(By by) {
        return driver.findElement(by);
    }
}
