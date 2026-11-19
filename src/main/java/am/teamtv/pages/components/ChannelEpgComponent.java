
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

    private static final String APP_ID = "tv.mediastage.beetv:id/";

    private final By daysContainer =
            AppiumBy.id(APP_ID + "epg_days_tabslayout");

    private final By epgViewPager =
            AppiumBy.id(APP_ID + "epg_viewpager");

    private final By programsContainer =
            AppiumBy.id(APP_ID + "day_epg_recyclerview");

    private final By todayTab =
            AppiumBy.accessibilityId("Today");

    private final By programRows =
            AppiumBy.xpath(
                    "//*[@resource-id='" + APP_ID +
                            "day_epg_recyclerview']" +
                            "/android.widget.LinearLayout"
            );

    private final By selectedDay =
            AppiumBy.xpath(
                    "//*[@resource-id='" + APP_ID +
                            "epg_days_tabslayout']" +
                            "/android.widget.LinearLayout" +
                            "/android.widget.LinearLayout[@selected='true']"
            );

    private final By programTitle =
            AppiumBy.id(APP_ID + "program_title");

    private final By programTime =
            AppiumBy.id(APP_ID + "program_time");

    public ChannelEpgComponent(AndroidDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(20)
        );
    }

    // -------------------------
    // Swipe helper
    // -------------------------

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

    // -------------------------
    // EPG day navigation
    // -------------------------

    public void swipeDaysLeft() {
        swipe(daysContainer, "left");
    }

    public void swipeDaysRight() {
        swipe(daysContainer, "right");
    }

    public void swipeToNextDay() {

        String previousDay = getSelectedDay();

        swipe(epgViewPager, "left");

        wait.until(d -> {
            String currentDay = d.findElement(selectedDay)
                    .getAttribute("content-desc");

            return currentDay != null && !currentDay.equals(previousDay);
        });
    }

    public void swipeToPreviousDay() {

        String previousDay = getSelectedDay();

        swipe(epgViewPager, "right");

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

    public boolean isTodaySelected() {

        return Boolean.parseBoolean(
                driver.findElement(todayTab)
                        .getAttribute("selected")
        );
    }

    public void selectToday() {

        if (!isTodaySelected()) {
            wait.until(
                    ExpectedConditions.elementToBeClickable(todayTab)
            ).click();
        }

        wait.until(d -> isTodaySelected());
    }


    public void selectNextDay() {

        String previousDay = getSelectedDay();

        By nextDay = AppiumBy.xpath(
                "//*[@resource-id='tv.mediastage.beetv:id/epg_days_tabslayout']" +
                        "/android.widget.LinearLayout" +
                        "/android.widget.LinearLayout[@selected='true']" +
                        "/following-sibling::android.widget.LinearLayout[1]"
        );

        wait.until(
                ExpectedConditions.elementToBeClickable(nextDay)
        ).click();

        wait.until(d -> {
            String currentDay = d.findElement(selectedDay)
                    .getAttribute("content-desc");

            return currentDay != null && !currentDay.equals(previousDay);
        });
    }



    public void selectPreviousDay() {

        By dayTabs = AppiumBy.xpath(
                "//*[@resource-id='" + APP_ID +
                        "epg_days_tabslayout']" +
                        "/android.widget.LinearLayout" +
                        "/android.widget.LinearLayout"
        );

        List<WebElement> tabs = driver.findElements(dayTabs);

        int selectedIndex = -1;

        for (int i = 0; i < tabs.size(); i++) {
            if (Boolean.parseBoolean(
                    tabs.get(i).getAttribute("selected")
            )) {
                selectedIndex = i;
                break;
            }
        }

        if (selectedIndex <= 0) {
            throw new IllegalStateException(
                    "No previous EPG day available"
            );
        }

        String expectedDay =
                tabs.get(selectedIndex - 1)
                        .getAttribute("content-desc");

        tabs.get(selectedIndex - 1).click();

        wait.until(d ->
                expectedDay.equals(getSelectedDay())
        );
    }


    public void selectDay(String dayDescription) {

        By day = AppiumBy.xpath(
                "//*[@resource-id='" + APP_ID +
                        "epg_days_tabslayout']" +
                        "//*[@content-desc=" +
                        xpathLiteral(dayDescription) + "]"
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

    // -------------------------
    // EPG program scrolling
    // -------------------------

    public void scrollProgramsDown() {
        swipe(programsContainer, "up");
    }

    public void scrollProgramsUp() {
        swipe(programsContainer, "down");
    }

    // -------------------------
    // Program information
    // -------------------------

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

    // -------------------------
    // Program selection
    // -------------------------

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

    // -------------------------
    // XPath helper
    // -------------------------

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

}
