package am.teamtv.tests.shop;

/** Shop lists and sheets as a prepaid MOBILE account with 0 balance (testUsers.shop2): funds toasts, empty Devices. */
public class ShopBrowsePrepaidMobileTest extends ShopBrowseCases {

    @Override
    protected String accountKey() {
        return "shop2";
    }
}
