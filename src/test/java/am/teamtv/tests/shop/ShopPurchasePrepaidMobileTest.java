package am.teamtv.tests.shop;

/** Buying as a prepaid MOBILE account with money (testUsers.shopPrepaid): the balance drops by each price; no devices. */
public class ShopPurchasePrepaidMobileTest extends ShopPurchaseCases {

    @Override
    protected String accountKey() {
        return "shopPrepaid";
    }
}
