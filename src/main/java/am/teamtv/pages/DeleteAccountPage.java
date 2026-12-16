package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/** Profile > Delete account: "Account deletion details", the warning, a Password field and "Delete account" (off until a password is typed). */
public class DeleteAccountPage extends BasePage {

    private static final String ID = "tv.mediastage.beetv:id/";

    private final By title = AppiumBy.id(ID + "titleMain");
    private final By password = AppiumBy.id(ID + "passwordET");
    private final By deleteButton = AppiumBy.id(ID + "deleteButtonTV");

    public DeleteAccountPage(AndroidDriver driver) {
        super(driver);
    }

    public DeleteAccountPage waitUntilShown() {
        wait.until(d -> isShown());
        return this;
    }

    public boolean isShown() {
        return isVisibleNow(password) && isVisibleNow(title) && "Delete account".equals(getText(title).trim());
    }

    /** The heading and warning texts above the Password field. */
    public String warningText() {
        StringBuilder sb = new StringBuilder();
        for (WebElement e : driver.findElements(AppiumBy.xpath("//android.widget.TextView[@text!='' and not(@resource-id)]"
                + " | //android.widget.TextView[@text!='' and @resource-id='']"))) {
            sb.append(e.getText().trim()).append('\n');
        }
        return sb.toString().trim();
    }

    public void typePassword(String text) {
        type(password, text);
        driver.hideKeyboard();
    }

    public boolean isPasswordMasked() {
        return Boolean.parseBoolean(driver.findElement(password).getAttribute("password"));
    }

    public boolean isDeleteEnabled() {
        return driver.findElement(deleteButton).isEnabled();
    }

    public String deleteButtonText() {
        return getText(deleteButton).trim();
    }

    public void tapDelete() {
        driver.findElement(deleteButton).click();
    }

    public void confirmDeletion() {
        By confirm = By.id(ID + "actionButton1");
        if (!"Delete account".equals(getText(confirm))) {
            throw new IllegalStateException("Unexpected confirmation dialog");
        }
        tap(confirm);
    }

    public void cancelDeletion() {
        By cancel = By.id(ID + "actionButton2");
        if (!"Cancel".equals(getText(cancel))) {
            throw new IllegalStateException("Unexpected deletion dialog");
        }
        tap(cancel);
        waitUntilHidden(cancel);
        waitUntilShown();
    }

    /**
     * Types a password that differs from correct in its first digit, taps Delete and confirms; returns the error shown
     * (e.g. "Wrong password"). Delete must turn on once the password is typed.
     */
    public String submitWrongPassword(String correct) {
        typePassword((correct.startsWith("0") ? "1" : "0") + correct.substring(1));
        if (!isDeleteEnabled()) {
            throw new IllegalStateException("'Delete account' stayed off after typing a password");
        }
        tapDelete();
        confirmDeletion();
        return passwordError();
    }

    public String passwordError() {
        return getText(By.id(ID + "errorText"));
    }
}
