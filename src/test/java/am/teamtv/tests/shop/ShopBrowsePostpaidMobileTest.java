package am.teamtv.tests.shop;

/** Shop lists and sheets as a postpaid MOBILE account (testUsers.shop): no balance row, empty Devices. */
public class ShopBrowsePostpaidMobileTest extends ShopBrowseCases {

    @Override
    protected String accountKey() {
        return "shop";
    }
}
