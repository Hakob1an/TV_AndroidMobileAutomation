package am.teamtv.pages;

import io.appium.java_client.android.AndroidDriver;

import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;

import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public abstract class BasePage {

    protected final AndroidDriver driver;
    protected final WebDriverWait wait;

    protected final By backButton = By.id("tv.mediastage.beetv:id/navigationIcon");

    protected BasePage(AndroidDriver driver) {

        this.driver = driver;

        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(20)
        );
    }

    protected WebElement waitForVisible(By locator) {
        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(locator)
        );
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(
                ExpectedConditions.elementToBeClickable(locator)
        );
    }

    /**
     * Finds the element by its locator and taps it. If the app redraws the screen between the find and the tap
     * (StaleElementReferenceException), it finds the element again with the same locator and taps again (3 tries).
     */
    protected void tap(By locator) {
        for (int attempt = 1; ; attempt++) {
            try {
                waitForClickable(locator).click();
                return;
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                if (attempt == 3) {
                    throw e;
                }
            }
        }
    }

    /**
     * Taps the element once it has stopped moving: its position is the same for 3 reads 300 ms apart (at most 6 s).
     * Right after a screen opens or the keyboard closes the layout still shifts, and a tap then is lost.
     */
    protected void tapWhenStill(By locator) {
        org.openqa.selenium.Rectangle last = waitForVisible(locator).getRect();
        int same = 0;
        long end = System.currentTimeMillis() + 6_000;
        while (same < 3 && System.currentTimeMillis() < end) {
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            try {
                org.openqa.selenium.Rectangle now = driver.findElement(locator).getRect();
                same = now.equals(last) ? same + 1 : 0;
                last = now;
            } catch (org.openqa.selenium.StaleElementReferenceException
                     | org.openqa.selenium.NoSuchElementException e) {
                same = 0;
            }
        }
        tap(locator);
    }

    /** A finger tap at screen coordinates (see {@link Gestures#tap}). */
    protected void tapAt(int x, int y) {
        Gestures.tap(driver, x, y);
    }

    public void tapBack() {
        tap(backButton);
    }

    public void tapSystemBackButton() {
        driver.pressKey(new KeyEvent(AndroidKey.BACK));
    }

    protected void type(By locator, String text) {
        WebElement element = waitForVisible(locator);

        element.clear();
        element.sendKeys(text);
    }

    protected String getText(By locator) {
        return waitForVisible(locator).getText();
    }

    protected boolean isDisplayed(By locator) {
        try {
            return waitForVisible(locator).isDisplayed();
        } catch (TimeoutException e) {
            return false;
        }
    }

    protected boolean isVisibleNow(By locator) {
        try {
            return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
        } catch (org.openqa.selenium.StaleElementReferenceException e) {
            return false;
        }
    }

    private final By toastText = By.id("tv.mediastage.beetv:id/toastTV");

    /** Waits up to 5 s for the app's custom toast to show the expected text. */
    public boolean waitForToast(String expected) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5), Duration.ofMillis(200))
                    .until(d -> d.findElements(toastText).stream()
                            .anyMatch(t -> {
                                try {
                                    return t.getText().trim().equals(expected);
                                } catch (org.openqa.selenium.StaleElementReferenceException e) {
                                    return false;
                                }
                            }));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Text of the toast visible right now, or empty string. */
    public String getToastTextNow() {
        try {
            return driver.findElements(toastText).stream()
                    .map(WebElement::getText)
                    .findFirst()
                    .orElse("");
        } catch (org.openqa.selenium.StaleElementReferenceException e) {
            return "";
        }
    }

    protected void waitUntilHidden(By locator) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }


    /**
     * Scrolls inside the given list (mobile: scrollGesture). Returns false when it can't scroll further; a list that
     * is still loading rows can also say false for a moment, so callers retry before deciding they reached the end.
     */
    protected boolean scrollList(By list, String direction, double percent) {
        WebElement el = waitForVisible(list);
        Object more = driver.executeScript("mobile: scrollGesture", java.util.Map.of(
                "elementId", ((org.openqa.selenium.remote.RemoteWebElement) el).getId(),
                "direction", direction, "percent", percent, "speed", 1200));
        return Boolean.TRUE.equals(more);
    }

    /** Scrolls the list back to its first rows. */
    protected void scrollListToTop(By list) {
        for (int i = 0; i < 40 && scrollList(list, "up", 1.0); i++) {
            // keep going
        }
    }

    /**
     * Texts of every item (by itemText) in a recycled list, top to bottom, scrolling through it once. Stops after
     * the list stops moving 3 times in a row (1.5 s apart) or no new text shows up 3 times.
     */
    protected java.util.List<String> collectTexts(By list, By itemText) {
        scrollListToTop(list);
        java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>();
        int quiet = 0;
        for (int i = 0; i < 80 && quiet < 3; i++) {
            int before = seen.size();
            for (WebElement t : driver.findElements(itemText)) {
                try {
                    String text = t.getText().trim();
                    if (!text.isEmpty()) {
                        seen.add(text);
                    }
                } catch (org.openqa.selenium.StaleElementReferenceException ignored) {
                    // redrawn while reading; the next pass reads it again
                }
            }
            boolean moved = scrollList(list, "down", 0.6);
            if (!moved || seen.size() == before) {
                quiet++;
                pauseMs(1_500);
            } else {
                quiet = 0;
            }
        }
        return new java.util.ArrayList<>(seen);
    }

    protected static void pauseMs(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
