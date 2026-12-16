package am.teamtv.pages.components;

import am.teamtv.pages.BasePage;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The bottom sheet a signed-in user gets from Shop: "Buy Channel" (tap a channel) or the package purchase sheet
 * ("Buy Package" on package details). Prepaid accounts see a Balance row, postpaid accounts don't.
 *
 * Options: first = short period ("7 days / 50 ֏"), second = 30 days ("30 days / 100 ֏", "(with autorenewal)").
 * On dev/prelive both last 5 minutes.
 */
public class PurchaseSheet extends BasePage {

    private static final String ID = "tv.mediastage.beetv:id/";

    private final By container = AppiumBy.id(ID + "purchaseContainer");
    private final By title = AppiumBy.xpath("//*[@resource-id='" + ID + "purchaseContainer']//*[@resource-id='" + ID + "titleTV']");
    private final By balanceRow = AppiumBy.id(ID + "balanceTitle");
    private final By balanceValue = AppiumBy.id(ID + "balanceValue");
    private final By phoneValue = AppiumBy.id(ID + "phoneValue");
    private final By contentValue = AppiumBy.id(ID + "contentValue");
    private final By firstLayout = AppiumBy.id(ID + "firstLayout");
    private final By firstPrice = AppiumBy.id(ID + "firstPrice");
    private final By firstCheck = AppiumBy.id(ID + "firstPriceCheckState");
    private final By secondLayout = AppiumBy.id(ID + "secondLayout");
    private final By secondPrice = AppiumBy.id(ID + "secondPrice");
    private final By secondCheck = AppiumBy.id(ID + "secondPriceCheckState");
    private final By secondSubName = AppiumBy.id(ID + "secondSubPriceName");
    private final By payButton = AppiumBy.id(ID + "actionButton");
    /** Single-option sheets (device "Subscribe"): one row vodLayout with price "2500 ֏ / Monthly". */
    private final By singlePrice = AppiumBy.xpath("//*[@resource-id='" + ID + "vodLayout']//*[@resource-id='" + ID + "price']"
            + " | //*[@resource-id='" + ID + "allInOnePrice']");
    private final By outside = AppiumBy.id(ID + "touch_outside");

    /** "7 days / 50 ֏" → days 7, price 50. */
    private static final Pattern OPTION = Pattern.compile("(\\d+)\\s*days?\\s*/\\s*([\\d.,\\s]+)");

    public record Option(int days, double price, String text) {
    }

    public PurchaseSheet(AndroidDriver driver) {
        super(driver);
    }

    public PurchaseSheet waitUntilShown() {
        waitForVisible(container);
        waitForVisible(payButton);
        return this;
    }

    public boolean isShownNow() {
        return isVisibleNow(container);
    }

    public String title() {
        return getText(title).trim();
    }

    public boolean isBalanceShown() {
        return isVisibleNow(balanceRow);
    }

    /** Balance as a number ("0 ֏" → 0). */
    public double balance() {
        return number(getText(balanceValue));
    }

    public String phone() {
        return getText(phoneValue).trim();
    }

    /** The channel or package the sheet sells. */
    public String content() {
        return getText(contentValue).trim();
    }

    public Option firstOption() {
        return option(getText(firstPrice));
    }

    /** The option with this period (7 or 30 days), whichever row shows it; null if the sheet has none. */
    public Option optionFor(int days) {
        for (By b : new By[]{firstPrice, secondPrice, singlePrice}) {
            if (isVisibleNow(b)) {
                Option o = option(getText(b));
                if (o.days() == days) {
                    return o;
                }
            }
        }
        return null;
    }

    /** Chooses the option with this period (7 or 30 days); returns it, or null if the sheet doesn't offer it. */
    public Option choose(int days) {
        if (isVisibleNow(firstPrice) && option(getText(firstPrice)).days() == days) {
            chooseFirst();
            return firstOption();
        }
        if (isVisibleNow(secondPrice) && option(getText(secondPrice)).days() == days) {
            chooseSecond();
            return secondOption();
        }
        if (isVisibleNow(singlePrice) && option(getText(singlePrice)).days() == days) {
            return option(getText(singlePrice)); // the only option is already chosen
        }
        return null;
    }

    /**
     * The option a test buys: the first of two options (chosen), or the only one of a single-option sheet
     * ("30 days / 500 ֏", already chosen).
     */
    public Option chooseCheapestShown() {
        if (isVisibleNow(firstPrice)) {
            chooseFirst();
            return firstOption();
        }
        return option(getText(singlePrice));
    }

    /** Text of the only price row of a single-option sheet ("2500 ֏ / Monthly"), or "" if the sheet has options. */
    public String singlePriceText() {
        return isVisibleNow(singlePrice) ? getText(singlePrice).trim() : "";
    }

    public Option secondOption() {
        return option(getText(secondPrice));
    }

    public boolean hasSecondOption() {
        return isVisibleNow(secondPrice);
    }

    public String secondOptionNote() {
        return isVisibleNow(secondSubName) ? getText(secondSubName).trim() : "";
    }

    public void chooseFirst() {
        tap(firstLayout);
    }

    public void chooseSecond() {
        tap(secondLayout);
    }

    /**
     * Whether the option shows as chosen. The check image has no checked attribute, so this reads "selected" on the
     * row and on the check image; if neither is ever true the dumps show which other attribute changes.
     */
    public boolean isFirstChosen() {
        return chosen(firstLayout, firstCheck);
    }

    public boolean isSecondChosen() {
        return chosen(secondLayout, secondCheck);
    }

    public void tapPay() {
        tap(payButton);
    }

    /** Closes the sheet with the system Back key. */
    public void closeWithBack() {
        tapSystemBackButton();
        waitUntilHidden(container);
    }

    /** Swipes the sheet down (drag from its top part towards the bottom); returns true if it closed within 5 s. */
    public boolean swipeDown() {
        WebElement sheet = waitForVisible(container);
        org.openqa.selenium.Rectangle r = sheet.getRect();
        // a band at the top of the sheet (title area), so the drag starts on the sheet and not on a button
        driver.executeScript("mobile: swipeGesture", java.util.Map.of(
                "left", r.getX() + 50, "top", r.getY() + 20, "width", r.getWidth() - 100, "height", r.getHeight() / 2,
                "direction", "down", "percent", 0.9, "speed", 2500));
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(5))
                    .until(d -> d.findElements(container).isEmpty());
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    /** Taps the dimmed area above the sheet; returns true if the sheet closed within 5 s. */
    public boolean tapOutside() {
        WebElement sheet = waitForVisible(container);
        int y = Math.max(sheet.getRect().getY() / 2, 300);
        driver.executeScript("mobile: clickGesture", java.util.Map.of("x", sheet.getRect().getWidth() / 2, "y", y));
        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(5))
                    .until(d -> d.findElements(container).isEmpty());
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public void waitUntilClosed(int seconds) {
        new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(seconds))
                .until(d -> d.findElements(container).isEmpty());
    }

    private boolean chosen(By row, By check) {
        for (By b : new By[]{row, check}) {
            for (WebElement e : driver.findElements(b)) {
                if ("true".equals(e.getAttribute("selected")) || "true".equals(e.getAttribute("checked"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static final Pattern PRICE_FIRST = Pattern.compile("([\\d.,\\s]+)\\D*/\\s*(\\d+)\\s*days?");

    /** Parses "7 days / 50 ֏", "1000 ֏ / 30 days" (subscription sheet, prepaid) or "1000 ֏ / Monthly" (= 30 days). */
    private static Option option(String text) {
        Matcher m = OPTION.matcher(text);
        if (m.find()) {
            return new Option(Integer.parseInt(m.group(1)), number(m.group(2)), text.trim());
        }
        m = PRICE_FIRST.matcher(text);
        if (m.find()) {
            return new Option(Integer.parseInt(m.group(2)), number(m.group(1)), text.trim());
        }
        if (text.contains("Monthly")) {
            return new Option(30, number(text), text.trim());
        }
        throw new IllegalStateException("Price option not in a known form ('N days / price', 'price / N days', "
                + "'price / Monthly'): '" + text + "'");
    }

    /** First number in the text, ignoring spaces and commas used as thousand separators. */
    public static double number(String text) {
        Matcher m = Pattern.compile("\\d[\\d\\s,]*(\\.\\d+)?").matcher(text);
        if (!m.find()) {
            throw new IllegalStateException("No number in '" + text + "'");
        }
        return Double.parseDouble(m.group().replaceAll("[\\s,]", ""));
    }
}
