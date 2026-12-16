package am.teamtv.pages.components;

import am.teamtv.pages.BasePage;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

public class ProgramReminderNotification extends BasePage {

    private final By notificationPanel =
            AppiumBy.id("com.android.systemui:id/notification_panel");

    // Scope both labels to the same notification, then tap its clickable row.
    private final By reminder = AppiumBy.xpath(
            "//*[@resource-id='android:id/status_bar_latest_event_content']"
                    + "[.//*[@resource-id='android:id/app_name_text' and @text='TeamTV']]"
                    + "[.//*[@resource-id='android:id/title' and @text='Program reminder']]"
                    + "/ancestor::*[@clickable='true'][1]");

    public ProgramReminderNotification(AndroidDriver driver) {
        super(driver);
    }

    public void open() {
        driver.openNotifications();
        waitForVisible(notificationPanel);
    }

    public boolean isPresent() {
        return isVisibleNow(reminder);
    }

    public void waitForDelivery(Duration timeout) {
        // Regular driver calls keep the Appium session alive during the wait.
        new WebDriverWait(driver, timeout).pollingEvery(Duration.ofSeconds(1))
                .withMessage("TeamTV Program reminder notification was not delivered in time")
                .until(ExpectedConditions.refreshed(d -> uniqueVisibleReminder()));
    }

    public void tap() {
        wait.until(ExpectedConditions.refreshed(d -> uniqueVisibleReminder())).click();
        waitUntilHidden(notificationPanel);
    }

    public void closeIfOpen() {
        if (isVisibleNow(notificationPanel)) {
            tapSystemBackButton();
            waitUntilHidden(notificationPanel);
        }
    }

    private WebElement uniqueVisibleReminder() {
        List<WebElement> reminders = driver.findElements(reminder).stream()
                .filter(WebElement::isDisplayed).toList();
        if (reminders.size() > 1) {
            throw new IllegalStateException(
                    "Multiple TeamTV reminders are visible; cannot identify this test's notification");
        }
        return reminders.isEmpty() ? null : reminders.get(0);
    }
}
