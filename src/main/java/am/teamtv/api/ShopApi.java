package am.teamtv.api;

import am.teamtv.models.ApiSession;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Read-only Shop endpoints (from the team's Postman collection), for comparing the Shop screens with the server.
 * Nothing here buys, subscribes or changes renewal (buyPackage, buyChannel, buyVodPackage, setRecurring are left
 * out on purpose): the Shop tests buy through the app, like a user.
 *
 * Response shapes (v3; prelive has no v4 shop endpoints, Dec 2026):
 *  - shop/packages?vodSupport=true: result[] {id, name, price, shortPrice, content ("channel" | "vod"), freeVod,
 *    packageCode, packageDescription, availableCountryCodes, ...}; All-in-one has id -1000
 *  - shop/channels: result[] {channelStreamId, channelName, channelCode, logo, availableCountryCodes, ...}; no prices
 *  - shop/searchPurchases?page=&pageSize=&allActive=true: result {total, list[]}
 *  - vod/allInOnePackageInfo/{subscriberId}: result {hasAllInOne, allInOnePackage {name, ...}}
 *  - shop/packagePrice/{id}: result {price (7 days), monthlyPrice (30 days), balance, plan (prepaid|postpaid), currency,
 *    phone}. On dev/prelive the prices are config values (e.g. 1 / 2) and the packages list's price differs: the
 *    Buy sheet follows packagePrice.
 *  - shop/packageChannels/{id}: result[] like shop/channels
 *  - shop/devices: result[] {id, type, name, price, currency, ...}; only FIXED telecom users get devices
 *  - shop/searchPurchases?allActive=false: result {total, list[] {assetType, assetId, assetTitle, price, currency,
 *    recurring, planType, purchasedAt, expiredAt, ...}}: the whole history, which the Subscriptions tab shows
 */
public class ShopApi {

    private static final Logger log = LoggerFactory.getLogger(ShopApi.class);

    private static final String BASE = "/middleware/stb/api/v3";

    private final ApiClient apiClient;
    private final ApiSession session;

    public ShopApi(ApiSession session) {
        this.session = session;
        this.apiClient = new ApiClient();
        this.apiClient.setSession(session);
    }

    /** A package offered in the Shop. */
    /** description: packageDescription from the CMS, "" when it has none. */
    public record ShopPackage(long id, String name, Double price, Double shortPrice, String content, String description) {
        public boolean isVod() {
            return "vod".equalsIgnoreCase(content);
        }
    }

    /**
     * A channel offered in the Shop. countries (availableCountryCodes): empty = available everywhere; country codes;
     * or "ONLY_FIXED" = only for FIXED (home) subscribers, in any country.
     */
    public record ShopChannel(long streamId, String name, String code, List<String> countries) {
        public boolean availableIn(String country) {
            return availableFor(country, false);
        }

        /**
         * Shown in the package's channel list: tags such as ONLY_FIXED / ONLY_MOBILE are ignored, only real country
         * codes limit it (the count message, {@link #availableIn}, counts tagged channels as unavailable).
         */
        public boolean listedIn(String country) {
            List<String> codes = countries.stream().filter(c -> !c.toUpperCase().startsWith("ONLY_")).toList();
            return codes.isEmpty() || country == null || codes.stream().anyMatch(country::equalsIgnoreCase);
        }

        public boolean availableFor(String country, boolean fixedSubscriber) {
            if (countries.isEmpty() || country == null) {
                return true;
            }
            if (fixedSubscriber && countries.stream().anyMatch("ONLY_FIXED"::equalsIgnoreCase)) {
                return true;
            }
            return countries.stream().anyMatch(country::equalsIgnoreCase);
        }
    }

    /** What the Buy Package sheet shows for this account. */
    public record PackagePrice(Double price, Double monthlyPrice, Double balance, String plan, String currency) {
        public boolean isPrepaid() {
            return "prepaid".equalsIgnoreCase(plan);
        }
    }

    /** A purchase (active or past). purchasedAt/expiredAt are epoch milliseconds. */
    /** assetType of a device subscription in searchPurchases. */
    public static final int DEVICE_ASSET_TYPE = 8;

    public record Purchase(String title, long assetId, int assetType, Double price, String currency, boolean recurring,
                           long purchasedAt, long expiredAt) {
        public boolean isActive() {
            return expiredAt > System.currentTimeMillis();
        }
    }

    /** A device offered in the Devices tab. */
    public record ShopDevice(long id, String name, Double price) {
    }

    @SuppressWarnings("unchecked")
    public List<ShopPackage> packages() {
        List<ShopPackage> out = new ArrayList<>();
        for (Map<String, Object> p : (List<Map<String, Object>>) (List<?>) ok("packages",
                apiClient.get(BASE + "/shop/packages?vodSupport=true")).getList("result")) {
            out.add(new ShopPackage(((Number) p.get("id")).longValue(), VodApi.clean(String.valueOf(p.get("name"))),
                    num(p.get("price")), num(p.get("shortPrice")), (String) p.get("content"),
                    p.get("packageDescription") == null ? "" : String.valueOf(p.get("packageDescription")).trim()));
        }
        return out;
    }

    public List<ShopChannel> channels() {
        return channelList("channels", BASE + "/shop/channels");
    }

    /** Channels of a package (package details page), all countries. */
    public List<ShopChannel> packageChannels(long packageId) {
        return channelList("packageChannels/" + packageId, BASE + "/shop/packageChannels/" + packageId);
    }

    /** Prices of a package: channel packages from packagePrice, VOD packages (All-in-one) from vodPackagePrice. */
    public PackagePrice packagePrice(ShopPackage pkg) {
        return pkg.isVod() ? price("vodPackagePrice/" + pkg.id()) : price("packagePrice/" + pkg.id());
    }

    /** Prices of a channel package (packagePrice); for VOD packages use {@link #packagePrice(ShopPackage)}. */
    public PackagePrice packagePrice(long packageId) {
        return price("packagePrice/" + packageId);
    }

    private PackagePrice price(String path) {
        JsonPath j = ok(path, apiClient.get(BASE + "/shop/" + path));
        return new PackagePrice(num(j.get("result.price")), num(j.get("result.monthlyPrice")),
                num(j.get("result.balance")), j.getString("result.plan"), j.getString("result.currency"));
    }

    @SuppressWarnings("unchecked")
    public List<ShopDevice> devices() {
        List<ShopDevice> out = new ArrayList<>();
        for (Map<String, Object> d : (List<Map<String, Object>>) (List<?>) ok("devices",
                apiClient.get(BASE + "/shop/devices")).getList("result")) {
            out.add(new ShopDevice(((Number) d.get("id")).longValue(), VodApi.clean(String.valueOf(d.get("name"))),
                    num(d.get("price"))));
        }
        return out;
    }

    /** Active purchases only. */
    public List<Purchase> activePurchases() {
        return purchases(true);
    }

    /** Every purchase, newest first as the server returns them (what Subscriptions lists). */
    public List<Purchase> purchaseHistory() {
        return purchases(false);
    }

    @SuppressWarnings("unchecked")
    private List<Purchase> purchases(boolean activeOnly) {
        List<Map<String, Object>> list = (List<Map<String, Object>>) (List<?>) ok("searchPurchases",
                apiClient.get(BASE + "/shop/searchPurchases?page=0&pageSize=100&allActive=" + activeOnly))
                .getList("result.list");
        List<Purchase> out = new ArrayList<>();
        if (list != null) {
            for (Map<String, Object> p : list) {
                out.add(new Purchase(VodApi.clean(String.valueOf(p.get("assetTitle"))), longOf(p.get("assetId")),
                        (int) longOf(p.get("assetType")), num(p.get("price")), (String) p.get("currency"),
                        Boolean.TRUE.equals(p.get("recurring")), longOf(p.get("purchasedAt")), longOf(p.get("expiredAt"))));
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<ShopChannel> channelList(String what, String path) {
        List<ShopChannel> out = new ArrayList<>();
        for (Map<String, Object> c : (List<Map<String, Object>>) (List<?>) ok(what, apiClient.get(path)).getList("result")) {
            List<String> countries = new ArrayList<>();
            if (c.get("availableCountryCodes") instanceof List<?> l) {
                l.forEach(x -> countries.add(String.valueOf(x)));
            }
            out.add(new ShopChannel(longOf(c.get("channelStreamId")), VodApi.clean(String.valueOf(c.get("channelName"))),
                    String.valueOf(c.get("channelCode")), countries));
        }
        return out;
    }

    public boolean hasAllInOne() {
        Boolean b = ok("allInOnePackageInfo", apiClient.get(BASE + "/vod/allInOnePackageInfo/" + session.subscriberId()))
                .getBoolean("result.hasAllInOne");
        return Boolean.TRUE.equals(b);
    }

    private static long longOf(Object o) {
        return o instanceof Number n ? n.longValue() : 0L;
    }

    private static Double num(Object o) {
        return o instanceof Number n ? n.doubleValue() : null;
    }

    private static JsonPath ok(String what, Response r) {
        JsonPath json = r.jsonPath();
        log.info("Shop API {} -> HTTP {}, status {}", what, r.getStatusCode(), json.get("status"));
        if (r.getStatusCode() != 200 || !Integer.valueOf(0).equals(json.get("status"))) {
            throw new IllegalStateException("Shop API " + what + " failed: HTTP " + r.getStatusCode() + ", " + r.asString());
        }
        return json;
    }
}
