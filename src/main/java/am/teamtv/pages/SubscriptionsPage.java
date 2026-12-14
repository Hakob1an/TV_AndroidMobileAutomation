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
