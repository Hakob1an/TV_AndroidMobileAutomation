package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Profile > Connected devices: one row per service point (name, "ID: n", MAC for boxes), a pencil to rename it (dialog
 * "Rename", field limited to 15 characters, Confirm / Cancel) and a bin to remove it (dialog Remove / Cancel). The
 * current device has no bin.
 */
public class ConnectedDevicesPage extends BasePage {

    private static final String ID = "tv.mediastage.beetv:id/";

    public record Device(String name, long id, String mac, boolean canRemove) {}

    private final By title = AppiumBy.id(ID + "titleMain");
    private final By list = AppiumBy.id(ID + "connectedDevicesRV");
    private final By renameDialog = AppiumBy.id(ID + "renameFrame");
    private final By renameField = AppiumBy.xpath("//*[@resource-id='" + ID + "renameFrame']//android.widget.EditText");
    private final By dialogOk = AppiumBy.id(ID + "actionButton1");
    private final By dialogCancel = AppiumBy.id(ID + "actionButton2");

    public ConnectedDevicesPage(AndroidDriver driver) {
        super(driver);
    }

    public ConnectedDevicesPage waitUntilShown() {
        wait.until(d -> isVisibleNow(list) && "Connected devices".equals(getText(title).trim()));
        return this;
    }

    private By row(long id) {
        return AppiumBy.xpath("//*[@resource-id='" + ID + "connectedDevicesRV']/*[.//*[@resource-id='" + ID
                + "servicePointIdTV' and @text='ID: " + id + "']]");
    }

    /** Every device in the list, top to bottom (scrolls through it). */
    public List<Device> devices() {
        scrollListToTop(list);
        Map<Long, Device> all = new LinkedHashMap<>();
        for (int i = 0; i < 15; i++) {
            int before = all.size();
            for (WebElement item : driver.findElements(AppiumBy.xpath("//*[@resource-id='" + ID + "connectedDevicesRV']/*"))) {
                List<WebElement> idTv = item.findElements(AppiumBy.id(ID + "servicePointIdTV"));
                List<WebElement> name = item.findElements(AppiumBy.id(ID + "deviceTitle"));
                if (idTv.isEmpty() || name.isEmpty()) {
                    continue;
                }
                String digits = idTv.get(0).getText().replaceAll("\\D", "");
                if (digits.isEmpty()) {
                    continue;
                }
                List<WebElement> mac = item.findElements(AppiumBy.id(ID + "macTV"));
                long id = Long.parseLong(digits);
                all.put(id, new Device(name.get(0).getText().trim(), id,
                        mac.isEmpty() ? "" : mac.get(0).getText().replaceFirst("^MAC address:\\s*", "").trim(),
                        !item.findElements(AppiumBy.id(ID + "deleteIcon")).isEmpty()));
            }
            // Stop only once a read found nothing new: scrollList may report the end even though it still moved the
            // list, and the rows it brought in must be read before stopping.
            if (all.size() == before && i > 0) {
                break;
            }
            scrollList(list, "down", 0.7);
        }
        return new ArrayList<>(all.values());
    }

    public Device device(long id) {
        return devices().stream().filter(d -> d.id() == id).findFirst().orElse(null);
    }

    private void scrollTo(long id) {
        scrollListToTop(list);
        for (int i = 0; i < 10 && driver.findElements(row(id)).isEmpty(); i++) {
            if (!scrollList(list, "down", 0.7)) {
                break;
            }
        }
        if (driver.findElements(row(id)).isEmpty()) {
            throw new AssertionError("No device with ID " + id + " in Connected devices");
        }
    }

    /** Opens the Rename dialog of the device and returns the name in its field. */
    public String openRename(long id) {
        scrollTo(id);
        driver.findElement(row(id)).findElement(AppiumBy.id(ID + "editIcon")).click();
        waitForVisible(renameDialog);
        return waitForVisible(renameField).getText();
    }

    /** max-text-length of the Rename field, or -1 if the app does not set one. */
    public int renameMaxLength() {
        try {
            return Integer.parseInt(driver.findElement(renameField).getAttribute("max-text-length"));
        } catch (RuntimeException e) {
            // UiAutomator2 does not always serve this attribute through getAttribute; the page source has it.
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                    "<android\\.widget\\.EditText [^>]*max-text-length=\"(\\d+)\"").matcher(driver.getPageSource());
            if (m.find()) {
                return Integer.parseInt(m.group(1));
            }
            return -1;
        }
    }

    public String dialogOkText() {
        return getText(dialogOk).trim();
    }

    public String dialogCancelText() {
        return getText(dialogCancel).trim();
    }

    /** Types the name in the open Rename dialog and taps Confirm. */
    public void confirmRename(String name) {
        type(renameField, name);
        driver.findElement(dialogOk).click();
        waitUntilHidden(renameDialog);
    }

    public void cancelDialog() {
        driver.findElement(dialogCancel).click();
        waitUntilHidden(dialogCancel);
    }

    public boolean canRemove(long id) {
        scrollTo(id);
        return !driver.findElement(row(id)).findElements(AppiumBy.id(ID + "deleteIcon")).isEmpty();
    }

    /** Taps the bin of the device and waits for the Remove / Cancel dialog. */
    public void openRemove(long id) {
        scrollTo(id);
        driver.findElement(row(id)).findElement(AppiumBy.id(ID + "deleteIcon")).click();
        wait.until(d -> isVisibleNow(dialogOk) && "Remove".equals(getText(dialogOk).trim()));
    }

    public void confirmRemove() {
        driver.findElement(dialogOk).click();
        waitUntilHidden(dialogOk);
    }
}
