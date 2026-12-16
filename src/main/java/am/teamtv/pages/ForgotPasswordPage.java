package am.teamtv.pages;

import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;

/**
 * "Password recovery" (Login → Forgot your password?): one field for a phone number or email, Submit, and a "Log In"
 * link back to Login. An unknown account shows "User not found" under the field; a known one opens the code screen
 * ({@link VerificationCodePage}, "... Enter the code to create new password").
 */
public class ForgotPasswordPage extends BasePage {
    private static final String ID = "tv.mediastage.beetv:id/";
    public static final String TITLE = "Password recovery";

    private final By title = By.id(ID + "titleTV");
    private final By description = By.id(ID + "descriptionTV");
    private final By identifier = By.id(ID + "emailET");
    private final By error = By.id(ID + "errorText");
    private final By submit = By.id(ID + "btnSubmit");
    private final By logInLink = By.id(ID + "logInTv");

    public ForgotPasswordPage(AndroidDriver driver) {
        super(driver);
    }

    public ForgotPasswordPage waitUntilShown() {
        wait.until(d -> isShown());
        return this;
    }

    /** The recovery form (not its code screen, which has the same title). */
    public boolean isShown() {
        return isVisibleNow(submit) && TITLE.equals(textNow(title));
    }

    public String title() { return getText(title); }
    public String description() { return getText(description); }
    public String identifierHint() { return waitForVisible(identifier).getAttribute("hint"); }
    public String identifier() { return getText(identifier); }

    public void enterIdentifier(String value) {
        type(identifier, value);
        if (driver.isKeyboardShown()) driver.hideKeyboard();
    }

    public boolean canSubmit() { return waitForVisible(submit).isEnabled(); }
    public void submit() { tap(submit); }

    /** Waits for the error under the field (e.g. "User not found"). */
    public String error() {
        return wait.until(d -> {
            String text = textNow(error);
            return text.isBlank() ? null : text;
        });
    }

    public LoginPage openLogin() {
        tap(logInLink);
        LoginPage login = new LoginPage(driver);
        wait.until(d -> login.isVisibleNow());
        return login;
    }

    private String textNow(By locator) {
        return driver.findElements(locator).stream().findFirst().map(e -> e.getText()).orElse("");
    }
}
