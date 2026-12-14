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
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ChannelPlayerComponent.class);
    private final AndroidDriver driver;
    private final WebDriverWait wait;

    // internalPlayerView: channel player and VOD trailer; playerView: full-screen VOD player.
    private final By playerView;

    private final By seekbar =
            AppiumBy.id("tv.mediastage.beetv:id/playerSeekbar");

    private final By elapsedTime =
            AppiumBy.id("tv.mediastage.beetv:id/elapsedTimeTV");

    private final By durationTime =
            AppiumBy.id("tv.mediastage.beetv:id/durationTimeTV");

    private final By playPauseButton =
            AppiumBy.id("tv.mediastage.beetv:id/mPausePlay");

    private final By currentProgramIndicator =
            AppiumBy.id("tv.mediastage.beetv:id/nowIcon");

    private final By qualityInfoContainer =
            AppiumBy.id("tv.mediastage.beetv:id/fullHDPromptLayout");

    private final By qualityInfoLoginButton =
            AppiumBy.id("tv.mediastage.beetv:id/loginPromoButton");


    public ChannelPlayerComponent(AndroidDriver driver) {
        this(driver, "internalPlayerView");
    }

    /** For another player view on the same controls, e.g. "playerView" (full-screen VOD player). */
    public ChannelPlayerComponent(AndroidDriver driver, String playerViewId) {
        this.playerView = AppiumBy.id("tv.mediastage.beetv:id/" + playerViewId);
        this.driver = driver;
        this.wait = new WebDriverWait(
                driver, Duration.ofSeconds(15)
        );
        // Full VOD player: a tap on the left/right side seeks -15/+15 s, so show its controls from the centre.
        this.controlsTapX = "playerView".equals(playerViewId) ? 0.5 : 0.2;
    }

    /** Where showControls() taps, as a share of the player width. */
    private final double controlsTapX;

    public boolean isPlayerDisplayed() {
        return !driver.findElements(playerView).isEmpty();
    }

    public void showControls() {
        WebElement player = wait.until(
                ExpectedConditions.visibilityOfElementLocated(playerView)
        );

        // Channel player: not the centre (play/pause sits there while the controls fade), so the left side.
        // Full VOD player: the middle column (its sides seek by 15 s), near the top: play/pause sits in the
        // centre and the cast/settings icons in the top-right corner. Not tapped if the controls already show.
        if (!driver.findElements(seekbar).isEmpty() && driver.findElement(seekbar).isDisplayed()) {
            return;
        }
        Rectangle r = player.getRect();
        int x;
        int y;
        if (controlsTapX == 0.5) {
            // Full VOD player: right after Watch the player is still loading and resizes (e.g. 1080x607 at y=904,
            // then 1080x449 at y=983); a tap then is lost, and a person would not tap yet. So wait until its size
            // has stayed the same for 1.5 s, then one finger-like tap (100 ms press) on its centre.
            r = waitForStableRect(player);
            // the app may show the controls by itself meanwhile (after a seek, resize or resume); a tap then
            // would hide them again, so check once more right before tapping
            if (areSeekControlsDisplayed()) {
                LOG.info("Player controls shown by the app itself; no tap needed");
                return;
            }
            x = r.getX() + r.getWidth() / 2;
            y = r.getY() + r.getHeight() / 2;
            fingerTap(x, y);
        } else {
            x = r.getX() + (int) (r.getWidth() * controlsTapX);
            y = r.getY() + (int) (r.getHeight() * 0.4);
            driver.executeScript("mobile: clickGesture", Map.of("x", x, "y", y));
        }

        // One tap must show the controls (they appear about 1 s later); no second tap here. If they do not show within
        // 5 s the tap was lost: logged with a screenshot, and the caller decides whether to show them again.
        long tapped = System.currentTimeMillis();
        long end = tapped + 5_000;
        boolean captured = false;
        while (System.currentTimeMillis() < end) {
            if (areSeekControlsDisplayed()) {
                LOG.info("Player controls shown {} ms after the tap at ({},{})", System.currentTimeMillis() - tapped, x, y);
                return;
            }
            if (!captured && System.currentTimeMillis() > tapped + 2_000) {
                // 2 s after the tap and still nothing: keep what the screen shows now, for comparison with a manual tap
                captureAfterTap(x, y, r);
                captured = true;
            }
            try {
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        String msg = "A single tap on the player at (" + x + "," + y + "), player " + r.getX() + "," + r.getY()
                + " " + r.getWidth() + "x" + r.getHeight() + ", did not show its controls within 5 s"
                + " (screen 2 s after the tap: target/ui-dumps/after-tap.png / .xml)";
        LOG.warn("LOST TAP: {}", msg);
        throw new AssertionError(msg);
    }

    /** A single touch: finger down at (x, y), held 100 ms, then up (as a person taps, unlike an instant click). */
    private void fingerTap(int x, int y) {
        var finger = new org.openqa.selenium.interactions.PointerInput(
                org.openqa.selenium.interactions.PointerInput.Kind.TOUCH, "finger");
        var tap = new org.openqa.selenium.interactions.Sequence(finger, 1)
                .addAction(finger.createPointerMove(Duration.ZERO,
                        org.openqa.selenium.interactions.PointerInput.Origin.viewport(), x, y))
                .addAction(finger.createPointerDown(org.openqa.selenium.interactions.PointerInput.MouseButton.LEFT.asArg()))
                .addAction(new org.openqa.selenium.interactions.Pause(finger, Duration.ofMillis(100)))
                .addAction(finger.createPointerUp(org.openqa.selenium.interactions.PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(java.util.List.of(tap));
    }

    /** Player bounds once they have not changed for 3 reads 500 ms apart (gives up after 10 s, returning the last). */
    private Rectangle waitForStableRect(WebElement player) {
        Rectangle last = player.getRect();
        int same = 0;
        long end = System.currentTimeMillis() + 10_000;
        while (same < 3 && System.currentTimeMillis() < end) {
            pause(500);
            Rectangle now = driver.findElement(playerView).getRect();
            same = now.equals(last) ? same + 1 : 0;
            last = now;
        }
        return last;
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Saves a screenshot and the UI tree as target/ui-dumps/after-tap.png / after-tap.xml. */
    private void captureAfterTap(int x, int y, Rectangle player) {
        try {
            java.nio.file.Path dir = java.nio.file.Paths.get("target", "ui-dumps");
            java.nio.file.Files.createDirectories(dir);
            java.nio.file.Files.write(dir.resolve("after-tap.png"),
                    driver.getScreenshotAs(org.openqa.selenium.OutputType.BYTES));
            java.nio.file.Files.writeString(dir.resolve("after-tap.xml"), driver.getPageSource());
        } catch (Exception e) {
            // diagnostics only
        }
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

    public boolean waitForSeekControls(Duration timeout) {
        WebElement player = wait.until(
                ExpectedConditions.visibilityOfElementLocated(playerView)
        );
        if (areSeekControlsDisplayed()) {
            return true;
        }
        player.click();
        try {
            new WebDriverWait(driver, timeout).until(
                    ExpectedConditions.visibilityOfElementLocated(seekbar)
            );
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            // Only unavailable seek controls make this channel unsuitable.
            return false;
        }
    }

    /** Waits until the controls hide by themselves; false if they are still shown after the timeout. */
    public boolean waitForControlsHidden(Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            if (!areSeekControlsDisplayed()) {
                return true;
            }
            sleepQuietly(300);
        }
        return false;
    }

    /**
     * Single tap on the right (forward) or left (backward) side of the player, at mid height.
     * In the full VOD player this seeks by 15 s.
     */
    /** Quick double tap on the right / left side of the VOD player: seeks +15 / -15 s. */
    public void tapSide(boolean right) {
        Rectangle r = wait.until(ExpectedConditions.visibilityOfElementLocated(playerView)).getRect();
        driver.executeScript("mobile: doubleClickGesture", Map.of(
                "x", r.getX() + (int) (r.getWidth() * (right ? 0.85 : 0.15)),
                "y", r.getY() + (int) (r.getHeight() * 0.5)));
    }

    /** Whether play/pause is on screen now (does not show the controls; safe if they fade while checking). */
    public boolean isPlayPauseDisplayed() {
        return anyDisplayedNow(playPauseButton);
    }

    /** True if an element for the locator is displayed now; false if none, or if it fades away while being read. */
    private boolean anyDisplayedNow(By locator) {
        try {
            return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
        } catch (org.openqa.selenium.StaleElementReferenceException
                 | org.openqa.selenium.NoSuchElementException e) {
            return false;
        }
    }

    /**
     * Whether a control button is shown: shows the controls first, and if the button is not found (the controls
     * fade after a few seconds, possibly just before the check) shows them once more and checks again.
     */
    private boolean isControlShown(By locator) {
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                ensureControlsVisible();
            } catch (AssertionError e) {
                if (attempt == 2) {
                    throw e;
                }
                continue;                        // a lost tap (logged as LOST TAP): show them once more
            }
            if (anyDisplayedNow(locator)) {
                return true;
            }
        }
        return false;
    }

    public boolean isCurrentProgramIndicatorDisplayed() {
        return !driver.findElements(currentProgramIndicator).isEmpty()
                && driver.findElement(currentProgramIndicator).isDisplayed();
    }

    public String getElapsedTime() {
        return readControlText(elapsedTime);
    }

    public String getDurationTime() {
        return readControlText(durationTime);
    }

    /**
     * Text of a label on the player controls. The controls fade after a few seconds, possibly between finding the
     * label and reading it (StaleElementReferenceException): then shows them again and reads once more.
     */
    private String readControlText(By label) {
        for (int attempt = 1; ; attempt++) {
            ensureControlsVisible();
            try {
                // short wait: if the controls faded meanwhile, the label will not come back by itself
                return new WebDriverWait(driver, Duration.ofSeconds(3))
                        .until(ExpectedConditions.visibilityOfElementLocated(label)).getText();
            } catch (org.openqa.selenium.StaleElementReferenceException
                     | org.openqa.selenium.TimeoutException e) {
                if (attempt == 3) {
                    throw e;
                }
            } catch (AssertionError e) {
                // a lost tap (logged as LOST TAP): show the controls once more on the next attempt
                if (attempt == 3) {
                    throw e;
                }
            }
        }
    }

    public long getElapsedSeconds() {
        return parseTime(getElapsedTime());
    }

    /**
     * True once the elapsed time has moved on by at least 2 s between two readings, and by no more than the wall
     * time between them (+5 s), so a seek that is still landing does not count as playback. Readings are about 1.5 s
     * apart; the controls are shown only when they are hidden (one tap), not tapped for every reading.
     */
    public boolean waitForPlaybackToAdvance(Duration timeout) {
        long end = System.currentTimeMillis() + timeout.toMillis();
        long first = -1;
        long firstAt = 0;
        long last = -1;
        while (System.currentTimeMillis() < end) {
            long current;
            try {
                current = getElapsedSeconds();
            } catch (AssertionError | RuntimeException e) {
                LOG.warn("Playback check: could not read the time: {}", e.getMessage());
                sleepQuietly(1000);
                continue;
            }
            long now = System.currentTimeMillis();
            last = current;
            long wall = (now - firstAt) / 1000;
            if (first < 0 || current < first || current - first > wall + 5) {
                first = current;                 // first reading, a jump back, or a seek still landing
                firstAt = now;
            } else if (current - first >= 2) {
                return true;
            }
            sleepQuietly(1500);
        }
        LOG.warn("Playback check: time did not advance within {} s (first read {} s, last read {} s)",
                timeout.toSeconds(), first, last);
        return false;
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

    /**
     * Where the seekbar is, with the controls shown. The controls hide again by themselves after a few seconds, so they
     * can hide right after being checked, or the seekbar found can be gone before its position is read: then shows
     * them again (one tap), up to 3 times.
     */
    private Rectangle seekbarRect() {
        for (int attempt = 1; ; attempt++) {
            ensureControlsVisible();
            try {
                // short wait: the controls were just checked or shown, so a missing seekbar means they hid meanwhile
                return new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(3))
                        .until(ExpectedConditions.visibilityOfElementLocated(seekbar)).getRect();
            } catch (org.openqa.selenium.StaleElementReferenceException | org.openqa.selenium.TimeoutException e) {
                if (attempt >= 3) {
                    throw e;
                }
                LOG.info("Seekbar went away before its position was read (controls hid); showing the controls again");
            }
        }
    }

    /** Drags the seekbar from the middle back to the very start (0:00). */
    public void seekToStart() {
        Rectangle rect = seekbarRect();
        int y = rect.getY() + (int) (rect.getHeight() * 0.40);
        driver.executeScript("mobile: dragGesture", Map.of(
                "startX", rect.getX() + (int) (rect.getWidth() * 0.5),
                "startY", y,
                "endX", rect.getX(),
                "endY", y,
                "speed", 800));
    }

    /** Drags the seekbar thumb from the start to the given share of the length (0.2 = 20%). */
    public void seekToFraction(double fraction) {
        Rectangle rect = seekbarRect();
        int y = rect.getY() + (int) (rect.getHeight() * 0.40);
        driver.executeScript("mobile: dragGesture", Map.of(
                "startX", rect.getX() + (int) (rect.getWidth() * 0.01),
                "startY", y,
                "endX", rect.getX() + (int) (rect.getWidth() * fraction),
                "endY", y,
                "speed", 800));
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

    //==================== PLAY / PAUSE ====================

    public void tapPlayPause() {
        tapControl(playPauseButton);
    }

    /** True if the elapsed time does not move during the given period (controls kept visible). */
    public boolean isPlaybackStopped(Duration period) {
        ensureControlsVisible();
        long first = getElapsedSeconds();
        long end = System.currentTimeMillis() + period.toMillis();
        while (System.currentTimeMillis() < end) {
            ensureControlsVisible();
            if (getElapsedSeconds() != first) {
                return false;
            }
            sleepQuietly(1000);
        }
        return true;
    }

    //==================== SWIPE TO SWITCH CHANNEL (portrait) ====================

    /**
     * Swipes horizontally across the player to switch channel.
     * direction: "left" or "right" (the direction the finger moves).
     * Swipes along the upper part of the player to stay clear of the seekbar.
     */
    public void swipePlayer(String direction) {
        WebElement player = wait.until(ExpectedConditions.visibilityOfElementLocated(playerView));
        Rectangle rect = player.getRect();
        int y = rect.getY() + (int) (rect.getHeight() * 0.35);
        int left = rect.getX() + (int) (rect.getWidth() * 0.15);
        int right = rect.getX() + (int) (rect.getWidth() * 0.85);
        boolean toLeft = "left".equalsIgnoreCase(direction);
        driver.executeScript("mobile: dragGesture", Map.of(
                "startX", toLeft ? right : left,
                "startY", y,
                "endX", toLeft ? left : right,
                "endY", y,
                "speed", 2500));
    }

    //==================== FULLSCREEN ====================

    private final By fullscreenToggle = AppiumBy.id("tv.mediastage.beetv:id/mFullMinIcon");
    private final By epgDayTabs = AppiumBy.id("tv.mediastage.beetv:id/epg_days_tabslayout");
    private final By bottomPanel = AppiumBy.id("tv.mediastage.beetv:id/bottomPanelLayout");
    private final By fullscreenChannelIcons = AppiumBy.id("tv.mediastage.beetv:id/channelIconsRV");
    private final By fullscreenChannelName = AppiumBy.id("tv.mediastage.beetv:id/channelName");

    public void tapFullscreenToggle() {
        tapControl(fullscreenToggle);
    }

    /** Fullscreen = player shown while the EPG and bottom tabs are gone. */
    public boolean isFullscreen() {
        return driver.findElements(epgDayTabs).isEmpty()
                && driver.findElements(bottomPanel).isEmpty()
                && !driver.findElements(playerView).isEmpty();
    }

    public boolean waitForFullscreen(boolean expected) {
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(d -> isFullscreen() == expected);
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    /** Channel name shown in the fullscreen info panel. */
    public String getFullscreenChannelName() {
        // The info panel hides together with the controls, so re-show them while polling.
        long end = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < end) {
            try {
                ensureControlsVisible();
                var names = driver.findElements(fullscreenChannelName);
                if (!names.isEmpty()) {
                    String text = names.get(0).getText().trim();
                    if (!text.isEmpty()) {
                        return text;
                    }
                }
            } catch (RuntimeException ignored) {
                // controls faded or were redrawn; try again
            }
            sleepQuietly(300);
        }
        throw new org.openqa.selenium.TimeoutException("Fullscreen channel name (channelName) did not show");
    }

    // Clickable logos inside the right-side strip (channelIconsRV > FrameLayout > ImageView id=icon).
    private final By fullscreenChannelIconImages = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/channelIconsRV']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/icon']");

    /** Fully visible logos in the strip (the last row is often cut off at the screen edge). */
    private java.util.List<WebElement> getFullyVisibleStripIcons() {
        // The strip redraws itself (e.g. when it scrolls to the playing channel), so found logos
        // can go stale while we read their positions. Re-read the whole strip if that happens.
        org.openqa.selenium.StaleElementReferenceException last = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                WebElement strip = wait.until(ExpectedConditions.visibilityOfElementLocated(fullscreenChannelIcons));
                Rectangle s = strip.getRect();
                java.util.List<WebElement> visible = new java.util.ArrayList<>();
                for (WebElement icon : driver.findElements(fullscreenChannelIconImages)) {
                    Rectangle r = icon.getRect();
                    if (r.getHeight() >= r.getWidth() * 0.9
                            && r.getY() >= s.getY()
                            && r.getY() + r.getHeight() <= s.getY() + s.getHeight()) {
                        visible.add(icon);
                    }
                }
                return visible;
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                last = e;
                sleepQuietly(500);
            }
        }
        throw last;
    }

    /** Taps a fully visible channel logo in the fullscreen strip; index 0 is the top one. */
    public void tapFullscreenChannelIcon(int index) {
        tapStripIcon(icons -> index);
    }

    /** Taps the last fully visible logo in the strip. */
    public void tapLastVisibleFullscreenChannelIcon() {
        tapStripIcon(icons -> icons.size() - 1);
    }

    /** Shows the controls and taps a strip logo straight away; retries if the strip faded meanwhile. */
    private void tapStripIcon(java.util.function.ToIntFunction<java.util.List<WebElement>> pick) {
        RuntimeException last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                ensureControlsVisible();
                java.util.List<WebElement> icons = getFullyVisibleStripIcons();
                int index = pick.applyAsInt(icons);
                if (index < 0 || index >= icons.size()) {
                    throw new IndexOutOfBoundsException(
                            "Fullscreen channel strip shows " + icons.size() + " icons, wanted #" + index);
                }
                icons.get(index).click();
                return;
            } catch (org.openqa.selenium.TimeoutException
                     | org.openqa.selenium.StaleElementReferenceException
                     | IndexOutOfBoundsException e) {
                last = e;
            }
        }
        throw new org.openqa.selenium.TimeoutException("Could not tap a channel in the fullscreen strip", last);
    }

    public int getFullscreenChannelIconCount() {
        RuntimeException last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                ensureControlsVisible();
                return driver.findElements(fullscreenChannelIcons).isEmpty() ? 0 : getFullyVisibleStripIcons().size();
            } catch (org.openqa.selenium.TimeoutException
                     | org.openqa.selenium.StaleElementReferenceException e) {
                last = e;
            }
        }
        throw last;
    }

    /** Scrolls the right-side channel strip down: the finger moves up inside the strip. */
    public void scrollFullscreenChannelStrip() {
        ensureControlsVisible();
        WebElement strip = wait.until(ExpectedConditions.visibilityOfElementLocated(fullscreenChannelIcons));
        Rectangle s = strip.getRect();
        int x = s.getX() + s.getWidth() / 2;
        driver.executeScript("mobile: dragGesture", Map.of(
                "startX", x,
                "startY", s.getY() + (int) (s.getHeight() * 0.85),
                "endX", x,
                "endY", s.getY() + (int) (s.getHeight() * 0.15),
                "speed", 1500));
    }

    /** Waits up to 10 s for the fullscreen channel name to differ from the given one. */
    public String waitForFullscreenChannelNameChange(String previous) {
        long end = System.currentTimeMillis() + 10_000;
        while (System.currentTimeMillis() < end) {
            try {
                ensureControlsVisible();
                var names = driver.findElements(fullscreenChannelName);
                if (!names.isEmpty()) {
                    String current = names.get(0).getText().trim();
                    if (!current.isEmpty() && !current.equals(previous)) {
                        return current;
                    }
                }
            } catch (RuntimeException ignored) {
                // info panel is redrawn while switching
            }
            sleepQuietly(400);
        }
        return previous;
    }

    //==================== AUDIO LANGUAGE (settings) ====================

    private final By settingsButton = AppiumBy.id("tv.mediastage.beetv:id/settingsButton");
    private final By languageTitle = AppiumBy.id("tv.mediastage.beetv:id/title");
    private final By languageCheckedIcon = AppiumBy.id("tv.mediastage.beetv:id/langCheckedIcon");

    public boolean isSettingsButtonDisplayed() {
        return isControlShown(settingsButton);
    }

    public void openSettings() {
        tapControl(settingsButton);
    }

    /** Audio language names in the settings list (rows with a title). */
    public java.util.List<String> getAudioLanguages() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(d -> !d.findElements(languageTitle).isEmpty());
        } catch (org.openqa.selenium.TimeoutException e) {
            return java.util.List.of();
        }
        return driver.findElements(languageTitle).stream()
                .map(e -> e.getText().trim())
                .filter(t -> !t.isEmpty())
                .toList();
    }

    public void selectAudioLanguage(String name) {
        driver.findElements(languageTitle).stream()
                .filter(e -> e.getText().trim().equals(name))
                .findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("Audio language not found: " + name))
                .click();
    }

    /** Name of the language row whose check icon is shown, or empty if none. */
    public String getCheckedAudioLanguage() {
        for (WebElement row : driver.findElements(By.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/title']/.."))) {
            if (!row.findElements(languageCheckedIcon).isEmpty()
                    && row.findElement(languageCheckedIcon).isDisplayed()) {
                return row.findElement(languageTitle).getText().trim();
            }
        }
        return "";
    }

    //==================== CAST ====================

    private final By castButton = AppiumBy.id("tv.mediastage.beetv:id/connectToDevice");
    private final By castDialogTitle = AppiumBy.id("tv.mediastage.beetv:id/titleTV");
    private final By castDeviceName = AppiumBy.id("tv.mediastage.beetv:id/nameTV");
    private final By castDeviceId = AppiumBy.id("tv.mediastage.beetv:id/idTv");
    private final By castCloseButton = AppiumBy.id("tv.mediastage.beetv:id/actionButton");

    /** Cast icon on the player controls (controls are shown first). */
    public boolean isCastButtonDisplayed() {
        return isControlShown(castButton);
    }

    /** Fullscreen button on the player controls (controls are shown first). */
    public boolean isFullscreenButtonDisplayed() {
        return isControlShown(fullscreenToggle);
    }

    public void openCastDialog() {
        tapControl(castButton);
    }

    public boolean isCastDialogDisplayed() {
        try {
            return wait.until(ExpectedConditions.visibilityOfElementLocated(castDialogTitle))
                    .getText().trim().equals("Contact to a device");
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public java.util.List<String> getCastDeviceNames() {
        return driver.findElements(castDeviceName).stream().map(e -> e.getText().trim()).toList();
    }

    public java.util.List<String> getCastDeviceIds() {
        return driver.findElements(castDeviceId).stream().map(e -> e.getText().trim()).toList();
    }

    public void closeCastDialog() {
        wait.until(ExpectedConditions.elementToBeClickable(castCloseButton)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(castDialogTitle));
    }

    /**
     * Player controls hide by themselves after a few seconds, so a single "show then wait" can miss them.
     * Show the controls and try to tap, up to 4 times.
     */
    private void tapControl(By control) {
        RuntimeException last = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                ensureControlsVisible();
                new WebDriverWait(driver, Duration.ofSeconds(3), Duration.ofMillis(200))
                        .until(ExpectedConditions.elementToBeClickable(control))
                        .click();
                return;
            } catch (org.openqa.selenium.TimeoutException
                     | org.openqa.selenium.StaleElementReferenceException e) {
                last = e;
            }
        }
        throw new org.openqa.selenium.TimeoutException("Player control not tappable: " + control, last);
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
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
