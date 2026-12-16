package am.teamtv.pages.components;

import am.teamtv.pages.BasePage;
import am.teamtv.pages.VodDetailsPage;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebElement;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Poster rows as the VOD screens show them: a section page (Movies, Cartoons) is a vertical list (vodListRV) of rows,
 * each a title (genreTitle) over a horizontal list of posters (horizontal_list > vodBannerNameTV); a movie's details
 * end with the same kind of row ("Recommended"). The TV Series page is one vertical grid of posters without rows.
 */
public class PosterRows extends BasePage {

    private static final String ID = "tv.mediastage.beetv:id/";
    private final By vertical = AppiumBy.id(ID + "vodListRV");
    private final By rowTitle = AppiumBy.id(ID + "genreTitle");
    private final By posterName = AppiumBy.id(ID + "vodBannerNameTV");

    public PosterRows(AndroidDriver driver) {
        super(driver);
    }

    // ==================== vertical: the rows of a section page ====================

    /** Scrolls the section page from the top to the bottom and returns its row titles in order. */
    public List<String> scrollThroughRows() {
        scrollVerticalToTop();
        LinkedHashSet<String> rows = new LinkedHashSet<>(texts(rowTitle));
        int quietEnds = 0;
        for (int i = 0; i < 40 && quietEnds < 3; i++) {
            if (scrollVertical("down", 0.6)) {
                quietEnds = 0;
            } else {
                // at the end: the app may still be loading more rows, so wait and try again (3 times)
                quietEnds++;
                sleepQuietly(1500);
            }
            int before = rows.size();
            rows.addAll(texts(rowTitle));
            if (rows.size() > before) {
                quietEnds = 0;
            }
        }
        return new ArrayList<>(rows);
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Scrolls the grid (TV Series) from the top to the bottom and returns every poster title in order. */
    public List<String> scrollThroughGrid() {
        scrollVerticalToTop();
        LinkedHashSet<String> titles = new LinkedHashSet<>(texts(posterName));
        for (int i = 0; i < 60 && scrollVertical("down", 0.4); i++) {
            titles.addAll(texts(posterName));
        }
        titles.addAll(texts(posterName));
        return new ArrayList<>(titles);
    }

    /** Opens the poster with this title in the grid (TV Series), scrolling from the top to it. */
    public VodDetailsPage openFromGrid(String title) {
        scrollVerticalToTop();
        for (int i = 0; i < 30; i++) {
            WebElement poster = fullyShownPoster(null, title);
            if (poster != null) {
                return open(poster);
            }
            if (!scrollVertical("down", 0.5)) {
                break;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Poster '" + title + "' not found in the grid");
    }

    /**
     * Scrolls the section page until the row's title and its posters are on screen: from where the page is, down then
     * up until the title shows, then small steps move the posters under it fully onto the screen (big steps can push
     * the title off the top before the posters are in).
     */
    public void bringRowIntoView(String row) {
        // look where the page already is first (after reading all rows it is at the bottom), then down, then up
        boolean found = !rowTitles(row).isEmpty();
        for (String direction : new String[]{"down", "up"}) {
            int quietEnds = 0;
            for (int i = 0; i < 60 && !found && quietEnds < 3; i++) {
                // two step sizes in turn: one fixed step is about one row tall, so a row title can land just above
                // the screen after every step and never be seen (Marvel Universe, 15 Dec)
                if (scrollVertical(direction, i % 2 == 0 ? 0.35 : 0.2)) {
                    quietEnds = 0;
                } else {
                    // "can't scroll" also while the app is still loading the next rows: wait and try again (3 times)
                    quietEnds++;
                    sleepQuietly(1500);
                }
                found = !rowTitles(row).isEmpty();
            }
        }
        if (!found) {
            throw new org.openqa.selenium.NoSuchElementException("Row '" + row + "' not found while scrolling the section");
        }
        for (int i = 0; i < 6; i++) {
            WebElement list = rowList(row);
            if (list != null && list.getRect().getHeight() > 200
                    && list.getRect().getY() + list.getRect().getHeight() < screenHeight() * 0.88) {
                return;
            }
            scrollVertical("down", 0.12);
        }
        if (rowList(row) == null) {
            throw new org.openqa.selenium.NoSuchElementException("Row '" + row + "' title is on screen but its posters are not");
        }
    }

    /**
     * Details page: after its "Recommended" heading shows, scrolls the page a little more until the row under it is
     * fully on screen (posters and names); at the bottom edge only the top of the posters shows.
     */
    public void bringRowFullyIntoView(String row, java.util.function.Consumer<Void> scrollPageDown) {
        for (int i = 0; i < 6; i++) {
            WebElement list = rowList(row);
            // the row must end above the bottom tab bar, with the poster names showing (posters alone are not enough:
            // their names can be hidden under the tab bar, Cartoons 15 Dec)
            if (list != null && list.getRect().getHeight() > 300
                    && list.getRect().getY() + list.getRect().getHeight() < contentBottom() - 10
                    && !rowTexts(row).isEmpty()) {
                return;
            }
            scrollPageDown.accept(null);
        }
    }

    // ==================== horizontal: the posters of one row ====================

    /**
     * Scrolls the row (already on screen) to its end, then back to its start; returns its poster titles in order.
     */
    public List<String> scrollThroughRow(String row) {
        LinkedHashSet<String> titles = new LinkedHashSet<>(rowTexts(row));
        for (int i = 0; i < 40 && scrollRow(row, "right"); i++) {
            titles.addAll(rowTexts(row));
        }
        titles.addAll(rowTexts(row));
        for (int i = 0; i < 40 && scrollRow(row, "left"); i++) {
            // back to the start
        }
        return new ArrayList<>(titles);
    }

    /** Opens the poster with this title in the row (on screen), scrolling the row to it. */
    public VodDetailsPage openFromRow(String row, String title) {
        for (int i = 0; i < 40; i++) {
            WebElement poster = fullyShownPoster(row, title);
            if (poster != null) {
                return open(poster);
            }
            if (!scrollRow(row, "right")) {
                // the last scroll reached the end: the poster may have just come in
                WebElement last = fullyShownPoster(row, title);
                if (last != null) {
                    return open(last);
                }
                break;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Poster '" + title + "' not found in row '" + row + "'");
    }

    // ==================== helpers ====================

    /** The row's title on screen (empty if not). */
    private List<WebElement> rowTitles(String row) {
        return driver.findElements(AppiumBy.xpath("//*[@resource-id='" + ID + "genreTitle' and normalize-space(@text)="
                + xpathLiteral(row.trim()) + "]"));
    }

    /** The horizontal list right under the row title, or null if the row is not on screen. */
    private WebElement rowList(String row) {
        List<WebElement> lists = driver.findElements(AppiumBy.xpath("//*[@resource-id='" + ID + "genreTitle' and normalize-space(@text)="
                + xpathLiteral(row.trim()) + "]/following::*[@resource-id='" + ID + "horizontal_list'][1]"));
        return lists.isEmpty() ? null : lists.get(0);
    }

    private List<String> rowTexts(String row) {
        WebElement list = rowList(row);
        if (list == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        try {
            for (WebElement e : list.findElements(posterName)) {
                String t = clean(e.getText());
                if (!t.isEmpty()) {
                    out.add(t);
                }
            }
        } catch (StaleElementReferenceException ignored) {
            // recycled while reading; the next scroll reads again
        }
        return out;
    }

    private boolean scrollRow(String row, String direction) {
        WebElement list = rowList(row);
        if (list == null) {
            return false;
        }
        return (Boolean) driver.executeScript("mobile: scrollGesture", Map.of(
                "elementId", ((RemoteWebElement) list).getId(), "direction", direction, "percent", 0.6,
                "speed", 1200));
    }

    /** A poster title fully on screen (so a tap hits it), in the row or anywhere if row is null. */
    private WebElement fullyShownPoster(String row, String title) {
        List<WebElement> candidates;
        if (row == null) {
            candidates = driver.findElements(posterName);
        } else {
            WebElement list = rowList(row);
            candidates = list == null ? List.of() : list.findElements(posterName);
        }
        int w = driver.manage().window().getSize().getWidth();
        int h = screenHeight();
        for (WebElement e : candidates) {
            try {
                Rectangle r = e.getRect();
                if (clean(e.getText()).equalsIgnoreCase(clean(title)) && r.getX() >= 0 && r.getX() + r.getWidth() <= w
                        && r.getHeight() >= 30 && r.getY() + r.getHeight() < h * 0.88) {
                    return e;
                }
            } catch (StaleElementReferenceException ignored) {
                // recycled
            }
        }
        return null;
    }

    private VodDetailsPage open(WebElement posterTitle) {
        posterTitle.click();
        VodDetailsPage details = new VodDetailsPage(driver);
        details.waitForOpen();
        return details;
    }

    private void scrollVerticalToTop() {
        for (int i = 0; i < 30 && scrollVertical("up", 1.0); i++) {
            // to the top
        }
    }

    private boolean scrollVertical(String direction, double percent) {
        List<WebElement> v = driver.findElements(vertical);
        if (v.isEmpty()) {
            return false;
        }
        // slow: a fast gesture flings the list on and skips lines that are never on screen
        return (Boolean) driver.executeScript("mobile: scrollGesture", Map.of(
                "elementId", ((RemoteWebElement) v.get(0)).getId(), "direction", direction, "percent", percent,
                "speed", 1200));
    }

    private List<String> texts(By by) {
        List<String> out = new ArrayList<>();
        for (WebElement e : driver.findElements(by)) {
            try {
                String t = clean(e.getText());
                if (!t.isEmpty()) {
                    out.add(t);
                }
            } catch (StaleElementReferenceException ignored) {
                // recycled
            }
        }
        return out;
    }

    /** Top of the bottom tab bar (where the page's content ends), or 90% of the screen if there is no tab bar. */
    private int contentBottom() {
        List<WebElement> bar = driver.findElements(AppiumBy.id(ID + "bottomPanelLayout"));
        try {
            if (!bar.isEmpty()) {
                return bar.get(0).getRect().getY();
            }
        } catch (StaleElementReferenceException ignored) {
            // fall back below
        }
        return (int) (screenHeight() * 0.9);
    }

    private int screenHeight() {
        return driver.manage().window().getSize().getHeight();
    }

    private static String clean(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    private static String xpathLiteral(String s) {
        if (!s.contains("'")) {
            return "'" + s + "'";
        }
        if (!s.contains("\"")) {
            return "\"" + s + "\"";
        }
        return "concat('" + s.replace("'", "', \"'\", '") + "')";
    }
}
