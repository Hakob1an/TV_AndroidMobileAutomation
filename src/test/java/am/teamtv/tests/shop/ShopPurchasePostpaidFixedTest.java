package am.teamtv.tests.shop;

/** Buying as a postpaid FIXED account (testUsers.shopFixed): no balance; devices can be bought and cancelled. */
public class ShopPurchasePostpaidFixedTest extends ShopPurchaseCases {

    @Override
    protected String accountKey() {
        return "shopFixed";
    }
}
