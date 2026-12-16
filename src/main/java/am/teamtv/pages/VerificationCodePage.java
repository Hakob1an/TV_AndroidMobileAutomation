package am.teamtv.pages;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.nativekey.AndroidKey;
import io.appium.java_client.android.nativekey.KeyEvent;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class VerificationCodePage extends BasePage {
    private static final String ID = "tv.mediastage.beetv:id/";

    public VerificationCodePage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isShown() { return isVisibleNow(By.id(ID + "code_1_tv")); }

    public void leaveSignUp() {
        // With the keyboard open the first Back can dismiss only the keyboard.
        if (driver.isKeyboardShown()) driver.hideKeyboard();
        if (isShown()) tapBack();
        wait.until(d -> !isShown() && isVisibleNow(By.id(ID + "privacySwitch")));
    }

    /** Leaves the code screen with Back (any flow: sign up, password recovery, deletion). */
    public void leave() {
        if (driver.isKeyboardShown()) driver.hideKeyboard();
        if (isShown()) tapBack();
        wait.until(d -> !isShown());
    }

    /** True once the "Resend code" link is shown (the countdown has run out); waits up to the given time. */
    public boolean resendOfferedWithin(Duration timeout) {
        By resend = By.id(ID + "requestSms");
        try {
            new WebDriverWait(driver, timeout).until(d -> isVisibleNow(resend));
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public void checkDestination(String destination, String purpose) {
        wait.until(d -> isShown() && getText(By.id(ID + "descriptionTV")).contains(destination)
                && getText(By.id(ID + "descriptionTV")).contains(purpose));
    }

    public boolean countdownRunning() {
        By timer = By.id(ID + "timerTV");
        By resend = By.id(ID + "requestSms");
        String initial = getText(timer);
        return wait.until(d -> isVisibleNow(timer) && !isVisibleNow(resend)
                && !initial.equals(d.findElement(timer).getText()));
    }

    public void resend() {
        By resend = By.id(ID + "requestSms");
        new WebDriverWait(driver, Duration.ofSeconds(60)).until(d ->
                isVisibleNow(resend) && d.findElement(resend).isEnabled());
        tap(resend);
        waitForVisible(By.id(ID + "timerTV"));
    }

    public void typeDigits(String digits) {
        if (!driver.isKeyboardShown()) tap(By.id(ID + "clickContainer"));
        for (char digit : digits.toCharArray()) {
            driver.pressKey(new KeyEvent(AndroidKey.valueOf("DIGIT_" + digit)));
        }
    }

    public void waitForRecoveryPassword() {
        waitForVisible(By.id(ID + "newPasswordComponent"));
    }

    public void awaitManualRecovery() {
        System.out.println("Enter the latest recovery code on the device.");
        new WebDriverWait(driver, Duration.ofMinutes(3)).until(d ->
                isVisibleNow(By.id(ID + "newPasswordComponent")));
    }

    /** Waits (20 s) until exactly the first count slots are filled and the rest show "-". */
    public boolean hasFilledSlots(int count) {
        return hasFilledSlots(count, Duration.ofSeconds(20));
    }

    /** Same, with the given wait. If the code screen closes (a code was accepted), the wait fails. */
    public boolean hasFilledSlots(int count, Duration timeout) {
        return new WebDriverWait(driver, timeout).until(d -> slotsFilled(count));
    }

    private boolean slotsFilled(int count) {
        for (int i = 1; i <= 4; i++) {
            String slot = driver.findElement(By.id(ID + "code_" + i + "_tv")).getText();
            if (slot.isBlank() || "-".equals(slot) != (i > count)) return false;
        }
        return true;
    }

    /** Observe manual negative cases without recording any digits. A blank initial screen
     * is insufficient evidence: the operator must enter three digits before the last one. */
    public void awaitRejectedEntry(String instruction) {
        System.out.println(instruction + " Enter three digits, pause, then enter the fourth.");
        By third = By.id(ID + "code_3_tv");
        new WebDriverWait(driver, Duration.ofMinutes(3)).until(d -> {
            String text = d.findElement(third).getText();
            return !text.isBlank() && !"-".equals(text);
        });
        // The operator types the fourth digit after the third: give them a minute before expecting the slots cleared.
        hasFilledSlots(0, Duration.ofSeconds(60));
    }

    // The user enters the code on the device. Never collect or log it.
    public void awaitCompletion(boolean deletion) {
        System.out.println("Enter the " + (deletion ? "deletion" : "registration") + " code on the device.");
        new WebDriverWait(driver, Duration.ofMinutes(3)).until(d -> deletion
                ? new WelcomePage(driver).isWelcomePageVisibleNow()
                : isVisibleNow(By.id(ID + "newPasswordComponent")));
    }
}
