package am.teamtv.pages.components;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;

/**
 * Bottom sheet shown at login when the account has too many devices: "The maximum number of devices has been exceeded.
 * Disconnect one of the devices to log in", the account's devices (name, "ID: n"), and Submit, off until a device is
 * picked. Submit disconnects the picked device: tests never tap it.
 */
public class DeviceLimitSheet {
    private static final String ID = "tv.mediastage.beetv:id/";
    public static final String MESSAGE_START = "The maximum number of devices has been exceeded";

    private final AndroidDriver driver;
    private final By sheet = By.id(ID + "design_bottom_sheet");
    private final By title = By.id(ID + "titleTV");
    private final By items = By.xpath("//*[@resource-id='" + ID + "itemsRv']/*");
    private final By submit = By.id(ID + "actionButton");

    public record Device(String name, String id) { }

    public DeviceLimitSheet(AndroidDriver driver) {
        this.driver = driver;
    }

    public boolean isShownNow() {
        return !driver.findElements(sheet).isEmpty() && message().startsWith(MESSAGE_START);
    }

    public String message() {
        return driver.findElements(title).stream().findFirst().map(WebElement::getText).orElse("");
    }

    /** The devices shown without scrolling. */
    public List<Device> devices() {
        List<Device> list = new ArrayList<>();
        for (WebElement row : driver.findElements(items)) {
            String name = row.findElements(By.id(ID + "nameTV")).stream().findFirst().map(WebElement::getText).orElse("");
            String id = row.findElements(By.id(ID + "idTv")).stream().findFirst().map(WebElement::getText).orElse("");
            list.add(new Device(name, id));
        }
        return list;
    }

    public boolean isSubmitEnabled() {
        return driver.findElement(submit).isEnabled();
    }

    /** Closes the sheet with Back, disconnecting nothing. */
    public void close() {
        driver.navigate().back();
    }
}
