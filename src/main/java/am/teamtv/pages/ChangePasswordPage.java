package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Profile > Change Password: Old password, New password, Confirm password (all id passwordET) and Submit. */
public class ChangePasswordPage extends BasePage {

    private static final String ID = "tv.mediastage.beetv:id/";
    private static final Set<String> SCREEN_TEXTS = Set.of("Change Password", "Old password", "New password",
            "Confirm password", "Submit");

    private final By title = AppiumBy.id(ID + "titleMain");
    private final By submit = AppiumBy.id(ID + "changeButtonTV");

    public ChangePasswordPage(AndroidDriver driver) {
        super(driver);
    }

    private By field(int n) {
        return AppiumBy.xpath("(//*[@resource-id='" + ID + "passwordET'])[" + n + "]");
    }

    public ChangePasswordPage waitUntilShown() {
        wait.until(d -> isShown());
        return this;
    }

    /** True while the Change Password screen is open. */
    public boolean isShown() {
        return isVisibleNow(submit) && isVisibleNow(title) && "Change Password".equals(getText(title).trim());
    }

    public void fill(String oldPassword, String newPassword, String confirmPassword) {
        type(field(1), oldPassword);
        type(field(2), newPassword);
        type(field(3), confirmPassword);
        driver.hideKeyboard();
    }

    public boolean isSubmitEnabled() {
        return driver.findElement(submit).isEnabled();
    }

    public void tapSubmit() {
        driver.findElement(submit).click();
    }

    /** Texts on the screen other than its title, hints and button: error messages under the fields. */
    public List<String> messages() {
        List<String> out = new ArrayList<>();
        for (WebElement e : driver.findElements(AppiumBy.xpath("//android.widget.TextView[@text!='']"))) {
            String t = e.getText().trim();
            if (!t.isEmpty() && !SCREEN_TEXTS.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }
}
