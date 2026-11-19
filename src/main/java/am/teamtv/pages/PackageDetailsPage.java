
package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class PackageDetailsPage extends BasePage {

    private final By detailsContainer =
            AppiumBy.id("tv.mediastage.beetv:id/packageDetailsParent");

    private final By packageTitle =
            AppiumBy.id("tv.mediastage.beetv:id/packageTitleTV");

    private final By buyPackageButton =
            AppiumBy.id("tv.mediastage.beetv:id/buyPackageTV");

    private final By toastParent =
            AppiumBy.id("tv.mediastage.beetv:id/toastParent");

    private final By toastText =
            AppiumBy.id("tv.mediastage.beetv:id/toastTV");
    private final By backButton =
            AppiumBy.id("tv.mediastage.beetv:id/navigationIcon");


    public PackageDetailsPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isPackageDetailsDisplayed() {
        return isDisplayed(detailsContainer);
    }

    public String getPackageName() {
        return getText(packageTitle);
    }

    public void tapBuyPackage() {
        tap(buyPackageButton);
    }

    public String getPurchaseToastMessage() {
        wait.until(
                ExpectedConditions.visibilityOfElementLocated(toastParent)
        );

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(toastText)
        ).getText().trim();
    }
    public void tapBack() {
        tap(backButton);
    }
}
