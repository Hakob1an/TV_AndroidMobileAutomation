package am.teamtv.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ShopPage extends BasePage {

    private final By shopTitle =
            AppiumBy.id("tv.mediastage.beetv:id/titleMain");

    private final By tariffsTab =
            AppiumBy.accessibilityId("Tariffs");

    private final By tariffList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_packages_RV");

    private final By tariffCards =
            AppiumBy.id("tv.mediastage.beetv:id/packageLayout");

    private final By tariffNames =
            AppiumBy.id("tv.mediastage.beetv:id/packageTitleTV");
    private final By channelsTab =
            AppiumBy.accessibilityId("Channels");

    private final By channelList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_channels_RV");

    private final By channelLogos =
            AppiumBy.id("tv.mediastage.beetv:id/shopChannelLogoIV");

    private final By channelNames =
            AppiumBy.id("tv.mediastage.beetv:id/shopChannelTitleTV");
    private final By packagesTab =
            AppiumBy.accessibilityId("Packages");

    private final By packagesList =
            AppiumBy.id("tv.mediastage.beetv:id/shop_packages_RV");


    public ShopPage(AndroidDriver driver) {
        super(driver);
    }

    public boolean isShopDisplayed() {
        return isDisplayed(shopTitle)
                && "Shop".equals(getText(shopTitle));
    }

    public void openTariffs() {
        WebElement tab = waitForVisible(tariffsTab);

        if (!tab.isSelected()) {
            tab.click();
        }

        waitForVisible(tariffList);
    }

    public boolean isTariffsDisplayed() {
        return isDisplayed(tariffList)
                && waitForVisible(tariffsTab).isSelected();
    }

    public int getVisibleTariffCount() {
        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        tariffCards, 0
                )
        );

        return driver.findElements(tariffCards).size();
    }


    public TariffDetailsPage openFirstAvailableTariff() {
        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        tariffCards, 0
                )
        );

        List<WebElement> tariffs =
                driver.findElements(tariffCards);

        for (WebElement tariff : tariffs) {

            if (tariff.isDisplayed() && tariff.isEnabled()) {

                tariff.click();

                return new TariffDetailsPage(driver);
            }
        }

        throw new IllegalStateException(
                "No available tariff found"
        );
    }

    public void openChannels() {
        WebElement tab = waitForVisible(channelsTab);

        if (!tab.isSelected()) {
            tab.click();
        }

        waitForVisible(channelList);
    }

    public boolean isChannelsDisplayed() {
        return isDisplayed(channelList)
                && waitForVisible(channelsTab).isSelected();
    }

    public int getVisibleChannelCount() {

        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        channelLogos, 0
                )
        );

        return driver.findElements(channelLogos).size();
    }

    public String openRandomAvailableChannel() {
        int[] staleRetries = {0};
        return new WebDriverWait(driver, Duration.ofSeconds(20))
                .withMessage("No available channel could be opened in Shop")
                .until(d -> {
            try {
                List<WebElement> logos = d.findElements(channelLogos);
                List<WebElement> names = d.findElements(channelNames);
                List<Integer> indexes = new ArrayList<>();
                for (int i = 0; i < logos.size(); i++) {
                    indexes.add(i);
                }
                Collections.shuffle(indexes);

                for (int i : indexes) {
                    WebElement logo = logos.get(i);

                    if (logo.isDisplayed() && logo.isEnabled()) {
                        String name = i < names.size()
                                ? names.get(i).getText() : "Unknown channel";

                        logo.click();
                        return name;
                    }
                }
                return null;
            } catch (StaleElementReferenceException e) {
                if (++staleRetries[0] > 3) {
                    throw e;
                }
                return null;
            }
        });
    }

    public boolean isGooglePlayPaymentToastDisplayed() {

        By toastText = AppiumBy.id(
                "tv.mediastage.beetv:id/toastTV"
        );

        try {
            WebElement toast = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(toastText)
            );

            return toast.getText().trim().equals(
                    "Payment through Google Play is unavailable for this device"
            );

        } catch (TimeoutException e) {
            return false;
        }
    }

    public void openPackages() {
        WebElement tab = waitForVisible(packagesTab);

        if (!tab.isSelected()) {
            tab.click();
        }

        waitForVisible(packagesList);
    }

    public boolean isPackagesDisplayed() {
        return isDisplayed(packagesList)
                && waitForVisible(packagesTab).isSelected();
    }

    public PackageDetailsPage openFirstAvailablePackage() {
        wait.until(
                ExpectedConditions.numberOfElementsToBeMoreThan(
                        tariffCards, 0
                )
        );

        for (WebElement card : driver.findElements(tariffCards)) {
            if (card.isDisplayed() && card.isEnabled()) {
                card.click();
                return new PackageDetailsPage(driver);
            }
        }

        throw new IllegalStateException(
                "No available package found in Shop"
        );
    }


    public boolean isVisibleNow() {
        return isVisibleNow(tariffsTab) && isVisibleNow(channelsTab);
    }

}
