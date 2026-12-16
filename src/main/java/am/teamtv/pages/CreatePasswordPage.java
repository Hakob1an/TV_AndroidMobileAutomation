package am.teamtv.pages;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

public class CreatePasswordPage extends BasePage {
    private static final String ID = "tv.mediastage.beetv:id/";
    private final By submit = By.id(ID + "submitBtn");

    public CreatePasswordPage(AndroidDriver driver) {
        super(driver);
    }

    private WebElement component(int index, String child) {
        String parent = index == 0 ? "newPasswordComponent" : "confirmPasswordComponent";
        return waitForVisible(By.id(ID + parent)).findElement(By.id(ID + child));
    }

    public void fill(String password, String confirmation) {
        String[] values = {password, confirmation};
        for (int i = 0; i < values.length; i++) {
            WebElement field = component(i, "passwordET");
            field.clear();
            field.sendKeys(values[i]);
        }
        if (driver.isKeyboardShown()) driver.hideKeyboard();
    }

    public boolean masked(int index) {
        return Boolean.parseBoolean(component(index, "passwordET").getAttribute("password"));
    }

    public void toggle(int index) { component(index, "paswwordVisibility").click(); }
    public int length(int index) { return component(index, "passwordET").getText().length(); }
    public boolean canSubmit() { return waitForVisible(submit).isEnabled(); }
    public void submit() { tap(submit); }
    public String error() { return getText(By.id(ID + "errorText")); }

    public void cancelCreation() {
        confirmCancellation();
        waitForVisible(By.id(ID + "privacySwitch"));
    }

    public void cancelRecovery() {
        confirmCancellation();
        waitUntilHidden(submit);
    }

    private void confirmCancellation() {
        if (driver.isKeyboardShown()) driver.hideKeyboard();
        tapBack();
        By message = By.id(ID + "msg_textview");
        wait.until(d -> getText(message).contains("cancel your password creation"));
        By yes = By.id(ID + "actionButton1");
        wait.until(d -> "Yes".equals(getText(yes)));
        tap(yes);
    }
}
