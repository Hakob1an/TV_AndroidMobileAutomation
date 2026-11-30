package am.teamtv.pages.components;

import am.teamtv.pages.LoginPage;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Map;

public class ChannelPlayerComponent {

    private static final String APP_ID =
            "tv.mediastage.beetv:id/";

    private final AndroidDriver driver;
    private final WebDriverWait wait;

    private final By playerView =
            AppiumBy.id(APP_ID + "internalPlayerView");

    private final By seekbar =
            AppiumBy.id(APP_ID + "playerSeekbar");

    private final By elapsedTime =
            AppiumBy.id(APP_ID + "elapsedTimeTV");

    private final By durationTime =
            AppiumBy.id(APP_ID + "durationTimeTV");

    private final By playPauseButton =
            AppiumBy.id(APP_ID + "mPausePlay");

    private final By currentProgramIndicator =
            AppiumBy.id(APP_ID + "nowIcon");

    private final By qualityInfoContainer =
            AppiumBy.id(APP_ID + "fullHDPromptLayout");

    private final By qualityInfoLoginButton =
            AppiumBy.id(APP_ID + "loginPromoButton");

    public ChannelPlayerComponent(AndroidDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(
                driver, Duration.ofSeconds(15)
        );
    }

    public boolean isPlayerDisplayed() {
        return !driver.findElements(playerView).isEmpty();
    }

    public void showControls() {
        WebElement player = wait.until(
                ExpectedConditions.visibilityOfElementLocated(playerView)
        );

        player.click();

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(seekbar)
        );
    }

    public boolean areSeekControlsDisplayed() {
        return driver.findElements(seekbar)
                .stream()
                .anyMatch(element -> {
                    try {
                        return element.isDisplayed();
                    } catch (org.openqa.selenium.StaleElementReferenceException e) {
                        return false;
                    }
                });
    }

    public boolean isPlayPauseDisplayed() {
        return !driver.findElements(playPauseButton).isEmpty()
                && driver.findElement(playPauseButton).isDisplayed();
    }

    public boolean isCurrentProgramIndicatorDisplayed() {
        return !driver.findElements(currentProgramIndicator).isEmpty()
                && driver.findElement(currentProgramIndicator).isDisplayed();
    }

    public String getElapsedTime() {
        ensureControlsVisible();

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(elapsedTime)
        ).getText();
    }

    public String getDurationTime() {
        showControls();

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        durationTime
                )
        ).getText();
    }

    public long getElapsedSeconds() {
        return parseTime(getElapsedTime());
    }

    // An advancing elapsed-time label is the playback signal exposed by this UI.
    // Read directly inside the poll so the caller's timeout is not nested.
    public boolean waitForPlaybackToAdvance(Duration timeout) {
        long[] previous = {-1};
        int[] advances = {0};
        try {
            return new WebDriverWait(driver, timeout).until(d -> {
                try {
                    var labels = d.findElements(elapsedTime);
                    if (labels.isEmpty() || !labels.get(0).isDisplayed()) {
                        var players = d.findElements(playerView);
                        if (!players.isEmpty() && players.get(0).isDisplayed()) {
                            players.get(0).click();
                        }
                        return false;
                    }
                    String text = labels.get(0).getText().trim();
                    if (!text.matches("\\d+:\\d{2}(?::\\d{2})?")) {
                        return false;
                    }
                    long current = parseTime(text);
                    if (previous[0] >= 0 && current > previous[0]) {
                        advances[0]++;
                    } else if (current < previous[0]) {
                        advances[0] = 0;
                    }
                    previous[0] = current;
                    return advances[0] >= 2;
                } catch (org.openqa.selenium.StaleElementReferenceException e) {
                    return false;
                }
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public boolean waitForQualityInfoLogin(Duration timeout) {
        try {
            return new WebDriverWait(driver, timeout).until(d -> {
                try {
                    return isQualityInfoDisplayed()
                            && d.findElements(qualityInfoLoginButton).stream()
                            .anyMatch(element -> element.isDisplayed() && element.isEnabled());
                } catch (org.openqa.selenium.StaleElementReferenceException e) {
                    return false;
                }
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public long getDurationSeconds() {
        return parseTime(getDurationTime());
    }

    public void attemptSeekBackward() {
        ensureControlsVisible();

        WebElement bar = wait.until(
                ExpectedConditions.visibilityOfElementLocated(seekbar)
        );

        Rectangle rect = bar.getRect();

        int startX = rect.getX()
                + (int) (rect.getWidth() * 0.85);

        int endX = rect.getX()
                + (int) (rect.getWidth() * 0.25);

        // Upper part of seekbar; avoid the time labels.
        int y = rect.getY()
                + (int) (rect.getHeight() * 0.40);

        driver.executeScript(
                "mobile: dragGesture",
                Map.of(
                        "startX", startX,
                        "startY", y,
                        "endX", endX,
                        "endY", y,
                        "speed", 500
                )
        );
    }

    private long parseTime(String time) {
        String[] parts = time.trim().split(":");

        if (parts.length < 2 || parts.length > 3) {
            throw new IllegalArgumentException(
                    "Unsupported player time: " + time
            );
        }

        long seconds = 0;

        for (String part : parts) {
            seconds = seconds * 60 + Long.parseLong(part);
        }

        return seconds;
    }

    public void ensureControlsVisible() {
        if (!areSeekControlsDisplayed()) {
            showControls();
        }
    }

    public boolean isQualityInfoDisplayed() {
        return driver.findElements(qualityInfoContainer)
                .stream()
                .anyMatch(WebElement::isDisplayed);
    }

    public boolean isQualityInfoLoginButtonDisplayed() {
        return driver.findElements(qualityInfoLoginButton)
                .stream()
                .anyMatch(WebElement::isDisplayed);
    }

    public boolean isQualityInfoLoginButtonEnabled() {
        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        qualityInfoLoginButton
                )
        ).isEnabled();
    }

    public LoginPage openLoginFromQualityInfo() {

        wait.until(
                ExpectedConditions.elementToBeClickable(
                        qualityInfoLoginButton
                )
        ).click();

        LoginPage loginPage = new LoginPage(driver);

        wait.until(d -> loginPage.isLoginPageDisplayed());

        return loginPage;
    }

    public boolean isQualityInfoAbsent() {
        return driver.findElements(qualityInfoContainer)
                .stream()
                .noneMatch(WebElement::isDisplayed)
                && driver.findElements(qualityInfoLoginButton)
                .stream()
                .noneMatch(WebElement::isDisplayed);
    }


}
