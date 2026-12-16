package am.teamtv.tests.profile;

import java.util.Map;

/**
 * Tariff names the Profile shows (tariff list "description"), by the tariff code login returns (result.tariff =
 * "socname"). Copied from the prelive tariff list on 14 Dec 2026; replace with the API call once its URL is known.
 */
final class Tariffs {

    static final Map<String, String> DISPLAY_NAME = Map.ofEntries(
            Map.entry("BTV_15", "Bee15"),
            Map.entry("BTV_20", "Bee20"),
            Map.entry("BTV_100", "Bee100"),
            Map.entry("BTV_20NM", "Bee20"),
            Map.entry("BTV_20QS", "Bee20"),
            Map.entry("BTV_A100", "Bee100A"),
            Map.entry("BTV_BSC", "Combo Basic"),
            Map.entry("BTV_BST", "Combo Plus"),
            Map.entry("BTV_MAX", "Combo Max"),
            Map.entry("BTV_RG", "Combo Regional"),
            Map.entry("BTV_4F4", "Combo 4 Special"),
            Map.entry("BTV_EBST", "Combo Employee"),
            Map.entry("BTV_CB", "Combo 2&3 TV"),
            Map.entry("BTV_CBC", "Combo 2&3 TV Contract"),
            Map.entry("BTV_B2B1", "BeeTV 30 - B2B"),
            Map.entry("BTV_B2B2", "BeeTV 60 - B2B"),
            Map.entry("BTV_B2B3", "BeeTV 100 - B2B"),
            Map.entry("Distance Learning", "Distance Learning"),
            Map.entry("Test Tariff", "Test Tariff"),
            Map.entry("BTV_10_QA", "Promo"),
            Map.entry("IPTV_A", "TV COMBO A"),
            Map.entry("IPTV_BB", "TV COMBO B"),
            Map.entry("IPTV_VP", "TV COMBO 4 VP"),
            Map.entry("IPTV_B2B", "TV B2B"),
            Map.entry("IPTV_B1", "IPTV_B1"),
            Map.entry("IPTV_B2", "IPTV_B2"),
            Map.entry("IPTV_110", "Cosmo Regional"),
            Map.entry("BTV_DG", "DigiTec"),
            Map.entry("STTRIAL", "Smart TV Trial"),
            Map.entry("SMARTBONUS", "Smart Bonus"),
            Map.entry("SMARTBONUS205", "Smart Bonus 205"),
            Map.entry("ALLARM", "All Armenian"),
            Map.entry("pack_30_a_premium", "teamTV Max"),
            Map.entry("pack_30_a_standard", "teamTV Public"),
            Map.entry("pack_30_a_basic", "teamTV Start"),
            Map.entry("FREE", "Free"),
            Map.entry("Digital", "Digital"),
            Map.entry("Test_company", "Test_company"),
            Map.entry("BTV_10", "Bee10"),
            Map.entry("SMARTBONUS3", "Smart Bonus"),
            Map.entry("BTV_25", "Team TV 60"),
            Map.entry("new_tariff", "New tariff telecom"),
            Map.entry("300", "test"));

    private Tariffs() {
    }
}
