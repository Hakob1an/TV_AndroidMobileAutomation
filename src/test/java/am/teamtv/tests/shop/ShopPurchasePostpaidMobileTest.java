package am.teamtv.tests.shop;

/** Buying as a postpaid MOBILE account (testUsers.shop): no balance; no devices. */
public class ShopPurchasePostpaidMobileTest extends ShopPurchaseCases {

    @Override
    protected String accountKey() {
        return "shop";
    }
}
