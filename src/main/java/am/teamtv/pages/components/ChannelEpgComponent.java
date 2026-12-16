package am.teamtv.pages.components;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public class ChannelEpgComponent {

    private final AndroidDriver driver;
    private final WebDriverWait wait;

    private final By daysContainer =
            AppiumBy.id("tv.mediastage.beetv:id/epg_days_tabslayout");

    private final By epgViewPager =
            AppiumBy.id("tv.mediastage.beetv:id/epg_viewpager");

    private final By programsContainer =
            AppiumBy.id("tv.mediastage.beetv:id/day_epg_recyclerview");

    private final By todayTab =
            AppiumBy.accessibilityId("Today");

    private final By programRows =
            AppiumBy.xpath(
                    "//*[@resource-id='"
                            + "tv.mediastage.beetv:id/day_epg_recyclerview']"
                            + "/android.widget.LinearLayout"
            );

    private final By selectedDay =
            AppiumBy.xpath(
                    "//*[@resource-id='"
                            + "tv.mediastage.beetv:id/epg_days_tabslayout']"
                            + "/android.widget.LinearLayout"
                            + "/android.widget.LinearLayout[@selected='true']"
            );

    private final By programTitle =
            AppiumBy.id("tv.mediastage.beetv:id/program_title");

    private final By programTime =
            AppiumBy.id("tv.mediastage.beetv:id/program_time");

    private final By reminderIcon =
            AppiumBy.id("tv.mediastage.beetv:id/reminder_icon");

    private final By reminderDialog = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/dialogParent']"
                    + "[.//*[@resource-id='tv.mediastage.beetv:id/titleTV'"
                    + " and @text='Set reminder']]");

    private final By reminderOptions = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/dialogParent']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/itemsRv']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/title']");

    private final By reminderCloseButton = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/dialogParent']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/actionButton']");

    private final By reminderToast =
            AppiumBy.id("tv.mediastage.beetv:id/toastTV");

    public ChannelEpgComponent(AndroidDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(20)
        );
    }

    private void swipe(By locator, String direction) {
        WebElement element = wait.until(
                ExpectedConditions.visibilityOfElementLocated(locator)
        );

        driver.executeScript(
                "mobile: swipeGesture",
                Map.of(
                        "elementId",
                        ((RemoteWebElement) element).getId(),
                        "direction",
                        direction,
                        "percent",
                        0.65
                )
        );
    }

    public void swipeFromDays(String direction) {
        swipe(daysContainer, direction);
    }

    public void swipeFromEpg(String direction) {
        String previousDay = getSelectedDay();

        swipe(epgViewPager, direction);

        wait.until(d -> {
            String currentDay = d.findElement(selectedDay)
                    .getAttribute("content-desc");
            return currentDay != null && !currentDay.equals(previousDay);
        });
    }

    public String getSelectedDay() {

        WebElement selected = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        selectedDay
                )
        );

        return selected.getAttribute("content-desc");
    }

    /** Waits for the day tabs to be drawn, then says whether Today is the selected tab. */
    public boolean isTodaySelected() {
        WebElement today = wait.until(ExpectedConditions.presenceOfElementLocated(todayTab));
        return Boolean.parseBoolean(today.getAttribute("selected"));
    }

    public void selectDay(String dayDescription) {

        By day = AppiumBy.xpath(
                "//*[@resource-id='"
                        + "tv.mediastage.beetv:id/epg_days_tabslayout']"
                        + "//*[@content-desc="
                        + xpathLiteral(dayDescription)
                        + "]"
        );

        WebElement dayElement = wait.until(
                ExpectedConditions.visibilityOfElementLocated(day)
        );

        if (!Boolean.parseBoolean(
                dayElement.getAttribute("selected")
        )) {
            dayElement.click();
        }

        wait.until(d ->
                dayDescription.equals(
                        d.findElement(selectedDay)
                                .getAttribute("content-desc")
                )
        );
    }

    public void scrollProgramsDown() {
        swipe(programsContainer, "up");
    }

    public void scrollProgramsUp() {
        swipe(programsContainer, "down");
    }

    private List<WebElement> getVisiblePrograms() {
        return driver.findElements(programRows);
    }

    public void waitForProgramsToLoad() {

        wait.until(d ->
                !getVisiblePrograms().isEmpty()
        );
    }

    public int getVisibleProgramCount() {
        return getVisiblePrograms().size();
    }

    public String getProgramTitle(int index) {
        return getVisiblePrograms()
                .get(index)
                .findElement(programTitle)
                .getText();
    }

    public String getProgramTime(int index) {
        return getVisiblePrograms()
                .get(index)
                .findElement(programTime)
                .getText();
    }

    public List<String> getVisibleProgramTimes() {
        return getVisiblePrograms()
                .stream()
                .map(row ->
                        row.findElement(programTime).getText()
                )
                .toList();
    }

    public void selectProgram(int index) {
        WebElement program = getVisiblePrograms().get(index);

        program.click();
    }

    public void selectProgramByTitle(String title) {
        WebElement program = getVisiblePrograms()
                .stream()
                .filter(row ->
                        row.findElement(programTitle)
                                .getText()
                                .equals(title)
                )
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Visible EPG program not found: " + title
                        )
                );

        program.click();
    }


    //==================== DAY TABS ====================

    // Each day tab carries its label in content-desc: "Today" or "dd.MM" (e.g. "09.12").
    private final By dayTabs = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/epg_days_tabslayout']"
                    + "/android.widget.LinearLayout/android.widget.LinearLayout");

    private java.util.Set<String> readVisibleDayTabs() {
        java.util.Set<String> labels = new java.util.LinkedHashSet<>();
        for (WebElement tab : driver.findElements(dayTabs)) {
            try {
                String desc = tab.getAttribute("content-desc");
                if (desc != null && !desc.isBlank()) {
                    labels.add(desc.trim());
                }
            } catch (org.openqa.selenium.StaleElementReferenceException ignored) {
                // tab redrawn while scrolling
            }
        }
        return labels;
    }

    /** Every day tab label, scrolling the tab row both ways so off-screen tabs are included. */
    public java.util.Set<String> getAllDayTabs() {
        java.util.Set<String> labels = new java.util.LinkedHashSet<>(readVisibleDayTabs());
        for (int i = 0; i < 2; i++) {          // reveal the oldest days
            swipeFromDays("right");
            labels.addAll(readVisibleDayTabs());
        }
        for (int i = 0; i < 4; i++) {          // reveal the latest days
            swipeFromDays("left");
            labels.addAll(readVisibleDayTabs());
        }
        return labels;
    }

    /** Taps a day tab by its label, scrolling the tab row if the tab is off screen. */
    public void selectDayScrolling(String label) {
        String[] directions = {"none", "right", "right", "left", "left", "left", "left"};
        for (String direction : directions) {
            if (!"none".equals(direction)) {
                swipeFromDays(direction);
            }
            for (WebElement tab : driver.findElements(dayTabs)) {
                if (label.equals(tab.getAttribute("content-desc"))) {
                    selectDay(label);
                    return;
                }
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("Day tab not found: " + label);
    }

    //==================== ROWS ====================

    /** One EPG list row as shown: start time "HH:mm" and title. */
    public record EpgRow(String time, String title) {}

    /** The rows currently rendered for the selected day, top to bottom. */
    public List<EpgRow> getVisibleRows() {
        return wait.until(ExpectedConditions.refreshed(d -> {
            List<EpgRow> rows = new java.util.ArrayList<>();
            for (WebElement row : getVisiblePrograms()) {
                List<WebElement> times = row.findElements(programTime);
                List<WebElement> titles = row.findElements(programTitle);
                rows.add(new EpgRow(
                        times.isEmpty() ? "" : times.get(0).getText().trim(),
                        titles.isEmpty() ? "" : titles.get(0).getText().trim()));
            }
            return rows;
        }));
    }

    /**
     * The row airing at the given time ("HH:mm"): the last row that starts at or before it,
     * scrolling down through the day's list if needed. Null if the list does not reach that time.
     */
    public EpgRow findRowAiringAt(String hhmm, int maxScrolls) {
        EpgRow candidate = null;
        String lastSeen = null;
        for (int i = 0; i <= maxScrolls; i++) {
            List<EpgRow> rows = getVisibleRows();
            for (EpgRow row : rows) {
                if (!row.time().matches("[0-9]{1,2}:[0-9]{2}")) {
                    continue;
                }
                if (toMinutes(row.time()) <= toMinutes(hhmm)) {
                    candidate = row;
                } else if (candidate != null) {
                    return candidate; // next row starts after now: candidate is airing
                }
            }
            String bottom = rows.isEmpty() ? null : rows.get(rows.size() - 1).toString();
            if (bottom != null && bottom.equals(lastSeen)) {
                break; // end of the list
            }
            lastSeen = bottom;
            if (i < maxScrolls) {
                scrollProgramsDown();
            }
        }
        return candidate;
    }

    private static int toMinutes(String hhmm) {
        String[] p = hhmm.trim().split(":");
        return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
    }

    //==================== "NOW WATCHING" HEADER (under the player) ====================

    // Fixed row between the player and the EPG: channel logo + name, program title,
    // LIVE icon when watching live, catch-up icon when watching a past program, star.
    private final By nowWatching = AppiumBy.id("tv.mediastage.beetv:id/current_list_layout");
    private final By nowWatchingLiveIcon = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/current_list_layout']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/nowIcon']");
    private final By nowWatchingCatchupIcon = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/current_list_layout']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/cathup_icon']");
    private final By nowWatchingTitle = AppiumBy.xpath(
            "//*[@resource-id='tv.mediastage.beetv:id/current_list_layout']"
                    + "//*[@resource-id='tv.mediastage.beetv:id/program_title']");

    public String getNowWatchingTitle() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(nowWatchingTitle)).getText().trim();
    }

    public boolean isNowWatchingLive() {
        return driver.findElements(nowWatchingLiveIcon).stream().anyMatch(WebElement::isDisplayed);
    }

    public boolean isNowWatchingCatchup() {
        return driver.findElements(nowWatchingCatchupIcon).stream().anyMatch(WebElement::isDisplayed);
    }

    private String xpathLiteral(String value) {
        if (!value.contains("'")) {
            return "'" + value + "'";
        }

        if (!value.contains("\"")) {
            return "\"" + value + "\"";
        }

        String[] parts = value.split("'", -1);

        return "concat('" +
                String.join("', \"'\", '", parts) +
                "')";
    }
    public record ProgramInfo(String title, String time) {}

    public List<ProgramInfo> getVisibleProgramInfo() {
        return getVisiblePrograms()
                .stream()
                .map(row -> new ProgramInfo(
                        row.findElement(programTitle).getText(),
                        row.findElement(programTime).getText()
                ))
                .toList();
    }

    public void selectFirstVisibleProgram() {
        waitForProgramsToLoad();

        List<WebElement> programs = getVisiblePrograms();

        if (programs.isEmpty()) {
            throw new IllegalStateException(
                    "No visible EPG programs available"
            );
        }

        programs.get(0).click();
    }

    public ProgramInfo getFirstVisibleReminderProgram() {
        return wait.until(ExpectedConditions.refreshed(d -> {
            for (WebElement row : getVisiblePrograms()) {
                if (row.findElements(reminderIcon).stream()
                        .anyMatch(icon -> icon.isDisplayed() && icon.isEnabled())) {
                    return new ProgramInfo(row.findElement(programTitle).getText(),
                            row.findElement(programTime).getText());
                }
            }
            return null;
        }));
    }

    // True means the options opened; false means an existing reminder was removed.
    // The captured bell has no selected/checked state, so use the visible result.
    public boolean tapReminder(ProgramInfo program) {
        // Do not mistake a previous action's toast for this action's result.
        wait.until(ExpectedConditions.invisibilityOfElementLocated(reminderToast));

        By bell = AppiumBy.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/day_epg_recyclerview']"
                        + "/android.widget.LinearLayout"
                        + "[.//*[@resource-id='tv.mediastage.beetv:id/program_time'"
                        + " and @text=" + xpathLiteral(program.time()) + "]]"
                        + "[.//*[@resource-id='tv.mediastage.beetv:id/program_title'"
                        + " and @text=" + xpathLiteral(program.title()) + "]]"
                        + "//*[@resource-id='tv.mediastage.beetv:id/reminder_icon']");
        wait.until(ExpectedConditions.elementToBeClickable(bell)).click();

        wait.until(ExpectedConditions.or(
                ExpectedConditions.visibilityOfElementLocated(reminderDialog),
                ExpectedConditions.and(
                        ExpectedConditions.visibilityOfElementLocated(reminderToast),
                        ExpectedConditions.textToBe(reminderToast,
                                "You will not receive a reminder"))));
        return isReminderDialogDisplayed();
    }

    public List<String> getReminderOptions() {
        return wait.until(ExpectedConditions.visibilityOfAllElementsLocatedBy(reminderOptions))
                .stream().map(WebElement::getText).toList();
    }

    public void selectReminder(int minutesBefore) {
        if (!List.of(5, 15, 30, 60).contains(minutesBefore)) {
            throw new IllegalArgumentException("Unsupported reminder interval: " + minutesBefore);
        }
        By option = AppiumBy.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/dialogParent']"
                        + "//*[@resource-id='tv.mediastage.beetv:id/title' and @text="
                        + xpathLiteral("Remind " + minutesBefore + " mins early")
                        + "]/parent::android.widget.LinearLayout");
        wait.until(ExpectedConditions.elementToBeClickable(option)).click();
        // Read the transient confirmation before waiting for anything else.
        wait.until(ExpectedConditions.and(
                ExpectedConditions.visibilityOfElementLocated(reminderToast),
                ExpectedConditions.textToBe(reminderToast, "You will receive a reminder")));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(reminderDialog));
    }

    public void clearReminder(ProgramInfo program) {
        if (!isReminderDialogDisplayed() && !tapReminder(program)) {
            return; // Removal was confirmed by its toast.
        }
        // An open options dialog means no reminder has been set yet.
        closeReminderOptionsIfOpen();
    }

    public void closeReminderOptionsIfOpen() {
        if (isReminderDialogDisplayed()) {
            wait.until(ExpectedConditions.elementToBeClickable(reminderCloseButton)).click();
            wait.until(ExpectedConditions.invisibilityOfElementLocated(reminderDialog));
        }
    }

    private boolean isReminderDialogDisplayed() {
        return ExpectedConditions.visibilityOfElementLocated(reminderDialog).apply(driver) != null;
    }

}
