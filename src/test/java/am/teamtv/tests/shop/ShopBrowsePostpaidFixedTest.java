package am.teamtv.tests.shop;

/** Shop lists and sheets as a postpaid FIXED account (testUsers.shopFixed): no balance row, devices listed, ONLY_FIXED channels. */
public class ShopBrowsePostpaidFixedTest extends ShopBrowseCases {

    @Override
    protected String accountKey() {
        return "shopFixed";
    }
}
