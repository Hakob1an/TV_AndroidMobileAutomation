package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

public class SubscriptionsPage extends BasePage {

    private final By pageContainer =
            AppiumBy.id("tv.mediastage.beetv:id/subscriptionParent");

    private final By pageTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By subscriptionsList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_subscriptions_RV");

    private final By emptyLayout =
            AppiumBy.id("tv.mediastage.beetv:id/emptyLayout");

    private final By emptyMessage =
            AppiumBy.id("tv.mediastage.beetv:id/emptyMyListTextView");

    private final By subscriptionTitles =
            AppiumBy.id("tv.mediastage.beetv:id/titleTV");

    private final By subscriptionPrices =
            AppiumBy.id("tv.mediastage.beetv:id/priceTV");

    private final By subscriptionPeriods =
            AppiumBy.id("tv.mediastage.beetv:id/periodTV");

    public SubscriptionsPage(AndroidDriver driver) {
        super(driver);
    }

    /** Subscriptions shown right now (no waiting). */
    public boolean isShownNow() {
        return isVisibleNow(pageContainer);
    }

    public boolean isSubscriptionsPageDisplayed() {
        return isDisplayed(pageContainer)
                && getText(pageTitle).equals("Subscriptions");
    }

    public boolean isEmptyStateDisplayed() {
        return isDisplayed(emptyLayout)
                && isDisplayed(emptyMessage);
    }

    public String getEmptyStateMessage() {
        return getText(emptyMessage);
    }

    public boolean hasPurchasedSubscriptions() {
        return !driver.findElements(subscriptionTitles).isEmpty();
    }

    public int getVisibleSubscriptionCount() {
        return driver.findElements(subscriptionTitles).size();
    }

    public boolean areSubscriptionDetailsDisplayed() {
        return !driver.findElements(subscriptionPrices).isEmpty()
                && !driver.findElements(subscriptionPeriods).isEmpty();
    }

    //==================== ROWS AND AUTORENEWAL (Shop tests) ====================

    private static final String ID = "tv.mediastage.beetv:id/";

    /**
     * One row: name, price ("150 AMD"), period ("11.12 - 11.12"), the renewal label next to the switch ("Monthly";
     * empty if none) and the autorenewal switch (prolongSwitch): checked, and enabled (disabled on rows that can no
     * longer renew, e.g. expired ones).
     */
    public record Row(String title, String price, String period, String renewal, boolean hasSwitch,
                      boolean switchOn, boolean switchEnabled, boolean hasCancel) {
    }

    public void waitUntilShown() {
        waitForVisible(pageContainer);
        wait.until(d -> !d.findElements(subscriptionTitles).isEmpty() || !d.findElements(emptyMessage).isEmpty());
    }

    /** Rows visible now, top to bottom. */
    public java.util.List<Row> visibleRows() {
        java.util.List<Row> rows = new java.util.ArrayList<>();
        for (org.openqa.selenium.WebElement item : driver.findElements(AppiumBy.xpath(
                "//*[@resource-id='" + ID + "shop_subscriptions_RV']/*[.//*[@resource-id='" + ID + "titleTV']]"))) {
            java.util.List<org.openqa.selenium.WebElement> sw = item.findElements(AppiumBy.id(ID + "prolongSwitch"));
            boolean has = !sw.isEmpty();
            rows.add(new Row(textIn(item, "titleTV"), textIn(item, "priceTV"), textIn(item, "periodTV"),
                    textIn(item, "prolongText"), has,
                    has && "true".equals(sw.get(0).getAttribute("checked")),
                    has && "true".equals(sw.get(0).getAttribute("enabled")),
                    !item.findElements(AppiumBy.id(ID + "cancelButton")).isEmpty()));
        }
        return rows;
    }

    /**
     * Top row whose name is the given text, scrolling down from the top; null if none. The list is history, so the
     * same name can show several times (newest first); a row with an enabled switch wins over older ones.
     */
    public Row findRow(String title) {
        scrollListToTop(subscriptionsList);
        Row firstMatch = null;
        for (int i = 0; i < 30; i++) {
            for (Row r : visibleRows()) {
                if (r.title().equals(title)) {
                    if (r.switchEnabled() || r.hasCancel()) {
                        return r;
                    }
                    if (firstMatch == null) {
                        firstMatch = r;
                    }
                }
            }
            if (firstMatch != null) {
                return firstMatch;
            }
            if (!scrollList(subscriptionsList, "down", 0.6)) {
                break;
            }
        }
        return null;
    }

    /** The enabled autorenewal switch (prolongSwitch) of the newest row with this name. */
    private By autorenewSwitch(String title) {
        return AppiumBy.xpath("(//*[@resource-id='" + ID + "shop_subscriptions_RV']/*[.//*[@resource-id='" + ID
                + "titleTV' and normalize-space(@text)=" + ShopPage.xpathLiteral(title) + "]]//*[@resource-id='" + ID
                + "prolongSwitch' and @enabled='true'])[1]");
    }

    /** True if the row (found by name) shows an autorenewal toggle. */
    public boolean hasAutorenewToggle(String title) {
        findRow(title);
        return isVisibleNow(autorenewSwitch(title));
    }

    public boolean isAutorenewOn(String title) {
        return "true".equals(waitForVisible(autorenewSwitch(title)).getAttribute("checked"));
    }

    public void tapAutorenew(String title) {
        tap(autorenewSwitch(title));
    }

    /**
     * Every row of the history, top to bottom, scrolling to the end. Only rows fully inside the list are read on each
     * screen; screens are joined where the rows overlap.
     */
    /**
     * Every row, top to bottom. The list is dragged slowly by a known distance, so the rows already collected are
     * found by position as well as by text: rows with the same texts (several "TeamTV Max, 1 AMD, 04.11 - 04.11")
     * used to be merged when the overlap was found by text alone.
     */
    public java.util.List<Row> allRows() {
        scrollListToTop(subscriptionsList);
        org.openqa.selenium.Rectangle list = waitForVisible(subscriptionsList).getRect();
        int x = list.getX() + list.getWidth() / 2;
        int from = list.getY() + list.getHeight() * 85 / 100;
        int to = list.getY() + list.getHeight() * 30 / 100;
        Object ratio = driver.getCapabilities().getCapability("appium:pixelRatio");
        double density = ratio == null ? 2.75 : Double.parseDouble(ratio.toString());
        int slop = (int) Math.round(8 * density);   // RecyclerView ignores the first 8 dp of a drag
        int expectedShift = from - to - slop;

        java.util.List<Placed> shown = placedRows();
        java.util.List<Row> all = new java.util.ArrayList<>(shown.stream().map(Placed::row).toList());
        for (int i = 0; i < 80; i++) {
            Gestures.drag(driver, x, from, x, to, 1_200);
            pauseMs(500);
            java.util.List<Placed> now = placedRows();
            if (now.equals(shown)) {
                break;                                // nothing moved: the end of the list
            }
            int k = overlap(shown, now, expectedShift);
            now.subList(k, now.size()).forEach(p -> all.add(p.row()));
            shown = now;
        }
        return all;
    }

    /** A fully shown row and the y of its top edge. */
    private record Placed(Row row, int top, int height) {
    }

    /** Rows shown now with all their texts, top to bottom (a half-shown row at the edge is left out). */
    public java.util.List<Row> fullyVisibleRows() {
        return placedRows().stream().map(Placed::row).toList();
    }

    private java.util.List<Placed> placedRows() {
        java.util.List<Placed> rows = new java.util.ArrayList<>();
        for (org.openqa.selenium.WebElement item : driver.findElements(AppiumBy.xpath(
                "//*[@resource-id='" + ID + "shop_subscriptions_RV']/*[.//*[@resource-id='" + ID + "titleTV']]"))) {
            java.util.List<org.openqa.selenium.WebElement> sw = item.findElements(AppiumBy.id(ID + "prolongSwitch"));
            boolean has = !sw.isEmpty();
            Row row = new Row(textIn(item, "titleTV"), textIn(item, "priceTV"), textIn(item, "periodTV"),
                    textIn(item, "prolongText"), has,
                    has && "true".equals(sw.get(0).getAttribute("checked")),
                    has && "true".equals(sw.get(0).getAttribute("enabled")),
                    !item.findElements(AppiumBy.id(ID + "cancelButton")).isEmpty());
            org.openqa.selenium.Rectangle r = item.getRect();
            rows.add(new Placed(row, r.getY(), r.getHeight()));
        }
        // a half-shown row at the edge has no price or period yet
        rows.removeIf(p -> p.row().title().isEmpty() || p.row().price().isEmpty() || p.row().period().isEmpty());
        rows.sort(java.util.Comparator.comparingInt(Placed::top));
        return rows;
    }

    /**
     * How many rows at the start of {@code now} were already shown at the end of {@code before}. Of the overlaps
     * whose texts match, takes the one whose implied movement is closest to the drag distance (at the end of the
     * list the list moves less than the drag, so only movements up to the drag distance count).
     */
    private static int overlap(java.util.List<Placed> before, java.util.List<Placed> now, int expectedShift) {
        int rowHeight = now.isEmpty() ? 1 : Math.max(1, now.get(0).height());
        int best = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (int k = Math.min(before.size(), now.size()); k > 0; k--) {
            boolean sameTexts = true;
            for (int j = 0; j < k; j++) {
                if (!before.get(before.size() - k + j).row().equals(now.get(j).row())) {
                    sameTexts = false;
                    break;
                }
            }
            if (!sameTexts) {
                continue;
            }
            int shift = before.get(before.size() - k).top() - now.get(0).top();
            if (shift > expectedShift + rowHeight / 2) {
                continue;
            }
            int distance = Math.abs(expectedShift - shift);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = k;
            }
        }
        return best;
    }

    public void scrollToTop() {
        scrollListToTop(subscriptionsList);
    }

    /** Taps the newest row with this name (on its title). */
    public void tapRow(String title) {
        findRow(title);
        tap(AppiumBy.xpath("(//*[@resource-id='" + ID + "shop_subscriptions_RV']//*[@resource-id='" + ID
                + "titleTV' and normalize-space(@text)=" + ShopPage.xpathLiteral(title) + "])[1]"));
    }

    /** The Cancel button (postpaid device subscriptions have it instead of a switch) of the newest row with this name. */
    private By cancelButton(String title) {
        return AppiumBy.xpath("(//*[@resource-id='" + ID + "shop_subscriptions_RV']/*[.//*[@resource-id='" + ID
                + "titleTV' and normalize-space(@text)=" + ShopPage.xpathLiteral(title) + "]]//*[@resource-id='" + ID
                + "cancelButton'])[1]");
    }

    private final By cancelDialogTitle = AppiumBy.xpath("//*[@resource-id='" + ID + "renameFrame']//*[@resource-id='" + ID + "titleTV']");
    private final By cancelDialogDescription = AppiumBy.xpath("//*[@resource-id='" + ID + "renameFrame']//*[@resource-id='" + ID + "description']");
    private final By cancelDialogConfirm = AppiumBy.id(ID + "actionOk");
    private final By cancelDialogClose = AppiumBy.id(ID + "actionClose");

    public boolean hasCancelButton(String title) {
        findRow(title);
        return isVisibleNow(cancelButton(title));
    }

    /** Taps the row's Cancel; the "Do you want to cancel the service?" dialog opens. */
    public void tapCancel(String title) {
        tap(cancelButton(title));
        waitForVisible(cancelDialogConfirm);
    }

    public boolean isCancelDialogShown() {
        return isVisibleNow(cancelDialogConfirm);
    }

    public String cancelDialogTitle() {
        return getText(cancelDialogTitle).trim();
    }

    public String cancelDialogDescription() {
        return getText(cancelDialogDescription).trim();
    }

    public String cancelDialogConfirmText() {
        return getText(cancelDialogConfirm).trim();
    }

    public String cancelDialogCloseText() {
        return getText(cancelDialogClose).trim();
    }

    /** Dialog's "Cancel": cancels the service. */
    public void confirmCancel() {
        tap(cancelDialogConfirm);
    }

    /** Dialog's "Close": keeps the service. */
    public void closeCancelDialog() {
        tap(cancelDialogClose);
    }

    private static String textIn(org.openqa.selenium.WebElement item, String id) {
        java.util.List<org.openqa.selenium.WebElement> found = item.findElements(AppiumBy.id(ID + id));
        return found.isEmpty() ? "" : found.get(0).getText().trim();
    }
}
