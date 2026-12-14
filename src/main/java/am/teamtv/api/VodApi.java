package am.teamtv.api;

import am.teamtv.models.ApiSession;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Read-only VOD endpoints (from the team's Postman collection), called with the shared API login.
 * Nothing here buys, bookmarks or starts playback; those stay in the UI tests.
 *
 * Response shapes (dev, Dec 2026):
 *  - categoriesWithMovies/{type}/{count}: result.categories[] {id, name, children[] (series seasons), movieIds[]},
 *    result.movies[] {id, title, movieType, price, duration (ms), year, genre, directors, actors, trailerPath, ...}
 *  - shop/moviePrice/{id}/0: result {price, owned, currency, ...}
 *  - vod/watched/progress/list?subscriberId=: result.watchedMovieList[] {movieId, portion 0..1}
 *  - vod/movies?type=mylist: result[] of movies
 *  - search/vod/hint: result[] of title strings (many CMS titles end in a tab)
 *  - vod/allInOnePackageInfo/{subscriberId}: result.hasAllInOne, result.allInOnePackage.name ("TeamTV Basic")
 */
public class VodApi {

    private static final Logger log = LoggerFactory.getLogger(VodApi.class);

    private static final String BASE = "/middleware/stb/api/v3";

    /** movieType values the API accepts in categoriesWithMovies. */
    public static final String MOVIE = "movie";
    public static final String CARTOON = "cartoon";
    public static final String TV_SERIES = "tvseries";

    private final ApiClient apiClient;

    public VodApi() {
        this(SharedApiLogin.vodSession());
    }

    public VodApi(ApiSession session) {
        this.apiClient = new ApiClient();
        this.apiClient.setSession(session);
    }

    // ==================== Raw endpoints ====================

    /** Section rows with their first {@code count} items. type: movie, cartoon or tvseries. */
    public JsonPath categoriesWithMovies(String type, int count) {
        return ok("categoriesWithMovies/" + type, apiClient.get(BASE + "/vod/categoriesWithMovies/" + type + "/" + count));
    }

    /** Watch progress of every started movie or episode. */
    public JsonPath watchedProgress(long subscriberId) {
        return ok("watched/progress/list", apiClient.get(BASE + "/vod/watched/progress/list?subscriberId=" + subscriberId));
    }

    /** Search hints, the same request the app sends while typing. movieType: all, movie, cartoon, tvseries. */
    public JsonPath searchHint(String text, String movieType) {
        return ok("search/vod/hint", apiClient.get(BASE + "/search/vod/hint?categoryId=0&movieType=" + movieType
                + "&locale=en_US&text=" + URLEncoder.encode(text, StandardCharsets.UTF_8)));
    }

    /** The user's My list (bookmarks). */
    public JsonPath myList(int count) {
        return ok("movies?type=mylist", apiClient.get(BASE + "/vod/movies?type=mylist&categoryId=0&startPosition=0&count=" + count));
    }

    /** Price info of one movie; shows whether it is included or must be bought. */
    public JsonPath moviePrice(long movieId) {
        return ok("shop/moviePrice/" + movieId, apiClient.get(BASE + "/shop/moviePrice/" + movieId + "/0"));
    }

    /**
     * Whether the user owns this season (shop/moviePrice with the season's category ID; owned after buying the
     * season or with a package such as TeamTV Max). Empty when the API gives no answer for this account
     * (seen: status 1 for the main test user).
     */
    public java.util.Optional<Boolean> seasonOwned(long seasonId) {
        var r = apiClient.get(BASE + "/shop/moviePrice/" + seasonId + "/1");
        JsonPath j = r.jsonPath();
        if (r.statusCode() != 200 || j.getInt("status") != 0 || j.get("result") == null) {
            log.info("Season {} ownership unknown (HTTP {}, status {})", seasonId, r.statusCode(), j.get("status"));
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(j.getBoolean("result.owned"));
    }

    /**
     * Whether the user owns the season: from the season itself when the API answers, otherwise from its episodes
     * (a bought season makes every episode owned; the series screens' own requests carry no ownership).
     */
    public boolean seasonOwned(Season season) {
        return seasonOwned(season.id()).orElseGet(() -> !season.episodeIds().isEmpty()
                && season.episodeIds().stream().allMatch(id -> price(id).owned()));
    }

    /** "Buy Season" should show: the season has a price and the user does not own it. */
    public boolean expectsBuySeason(Season season) {
        return season.buyable() && !seasonOwned(season);
    }

    /** The banner slider at the top of the VOD screen. */
    public JsonPath slider() {
        return ok("movies/slider", apiClient.get(BASE + "/vod/movies/slider"));
    }

    /** The "Recommended" row of a movie's details screen. */
    public JsonPath recommended(String movieType, long movieId) {
        return ok("movies/recommended", apiClient.get(BASE + "/vod/movies/recommended?movieType=" + movieType + "&movieId=" + movieId));
    }

    /** Whether the subscriber has the all-in-one (TeamTV Basic) VOD package. */
    public JsonPath allInOnePackageInfo(long subscriberId) {
        return ok("allInOnePackageInfo", apiClient.get(BASE + "/vod/allInOnePackageInfo/" + subscriberId));
    }

    private static JsonPath ok(String name, Response response) {
        int http = response.getStatusCode();
        if (http != 200) {
            throw new IllegalStateException(name + " HTTP status " + http + ": " + response.asString());
        }
        JsonPath json = response.jsonPath();
        Object status = json.get("status");
        log.info("VOD API {} -> HTTP {}, status {}", name, http, status);
        if (status != null && !"0".equals(String.valueOf(status))) {
            throw new IllegalStateException(name + " API status " + status + ": " + json.get("error"));
        }
        return json;
    }

    // ==================== Typed helpers used by the UI tests ====================

    /** One movie, cartoon or episode from categoriesWithMovies.result.movies. */
    public record VodItem(long id, String title, String movieType, double listPrice, long durationMs,
                          String year, String genre, String directors, String actors, String trailerPath,
                          String availableLanguages) {

        /** Title as the app shows it: CMS titles often end in a tab, so whitespace is trimmed and collapsed. */
        public String displayTitle() {
            return clean(title);
        }

        public long durationMinutes() {
            return Math.round(durationMs / 60_000.0);
        }

        public boolean hasTrailer() {
            return trailerPath != null && !trailerPath.isBlank();
        }

        /** genre "Action, Comedy" -> [Action, Comedy] */
        public List<String> genres() {
            return splitList(genre);
        }

        /** availableLanguages "Armenian, English" -> [Armenian, English] (empty for most movies) */
        public List<String> languages() {
            return splitList(availableLanguages);
        }

        public List<String> actorList() {
            return splitList(actors);
        }
    }

    /** One series (category) with its seasons (children) and their episode IDs. */
    public record Series(long id, String name, List<Season> seasons) {
        public String displayName() {
            return clean(name);
        }
    }

    /** A season; price > 0 means the whole season can be bought ("Buy Season"), 0 = episodes only. */
    public record Season(long id, String name, List<Long> episodeIds, double price) {
        public boolean buyable() {
            return price > 0;
        }
    }

    /** shop/moviePrice result: price 0 or owned means the user can play it without buying. */
    public record Price(double price, boolean owned, String currency) {
        public boolean included() {
            return owned || price == 0;
        }
    }

    private final Map<String, JsonPath> catalogCache = new HashMap<>();
    private final Map<Long, Price> priceCache = new HashMap<>();

    /** Items of a section (movie, cartoon, tvseries) as categoriesWithMovies returns them. */
    public List<VodItem> items(String type) {
        List<Map<String, Object>> movies = catalog(type).getList("result.movies");
        List<VodItem> items = new ArrayList<>();
        if (movies != null) {
            for (Map<String, Object> m : movies) {
                items.add(new VodItem(
                        num(m.get("id")),
                        str(m.get("title")),
                        str(m.get("movieType")),
                        m.get("price") == null ? 0 : ((Number) m.get("price")).doubleValue(),
                        num(m.get("duration")),
                        str(m.get("year")),
                        str(m.get("genre")),
                        str(m.get("directors")),
                        str(m.get("actors")),
                        str(m.get("trailerPath")),
                        str(m.get("availableLanguages"))));
            }
        }
        return items;
    }

    /** Series of the TV Series section: categories that have seasons. */
    @SuppressWarnings("unchecked")
    public List<Series> series() {
        List<Map<String, Object>> categories = catalog(TV_SERIES).getList("result.categories");
        List<Series> list = new ArrayList<>();
        if (categories != null) {
            for (Map<String, Object> c : categories) {
                List<Map<String, Object>> children = (List<Map<String, Object>>) c.get("children");
                if (children == null || children.isEmpty()) {
                    continue;
                }
                List<Season> seasons = new ArrayList<>();
                for (Map<String, Object> ch : children) {
                    List<Long> ids = new ArrayList<>();
                    if (ch.get("movieIds") instanceof List<?> l) {
                        l.forEach(o -> ids.add(num(o)));
                    }
                    seasons.add(new Season(num(ch.get("id")), str(ch.get("name")), ids,
                            ch.get("price") instanceof Number n ? n.doubleValue() : 0));
                }
                list.add(new Series(num(c.get("id")), str(c.get("name")), seasons));
            }
        }
        return list;
    }

    private final Map<String, JsonPath> fullCatalogCache = new HashMap<>();

    /**
     * Titles in a category (genre row) of a section, as the filter should show them; up to 300 per category.
     * Empty if the category is not in the API's list for that section.
     */
    public List<String> categoryTitles(String type, String categoryName) {
        JsonPath json = fullCatalogCache.computeIfAbsent(type, t -> categoriesWithMovies(t, 300));
        List<Map<String, Object>> categories = json.getList("result.categories");
        List<Map<String, Object>> movies = json.getList("result.movies");
        Map<Long, String> titleById = new HashMap<>();
        if (movies != null) {
            movies.forEach(m -> titleById.put(num(m.get("id")), clean(str(m.get("title")))));
        }
        List<String> titles = new ArrayList<>();
        if (categories != null) {
            for (Map<String, Object> c : categories) {
                if (clean(str(c.get("name"))).equalsIgnoreCase(clean(categoryName)) && c.get("movieIds") instanceof List<?> ids) {
                    ids.forEach(id -> titles.add(titleById.getOrDefault(num(id), "")));
                }
            }
        }
        return titles;
    }

    /** Names of the section's rows (categories that have at least one title), in API order. */
    @SuppressWarnings("unchecked")
    public List<String> rowNames(String type) {
        List<Map<String, Object>> categories = fullCatalogCache.computeIfAbsent(type, t -> categoriesWithMovies(t, 300))
                .getList("result.categories");
        List<String> names = new ArrayList<>();
        if (categories != null) {
            for (Map<String, Object> c : categories) {
                if (c.get("movieIds") instanceof List<?> ids && !ids.isEmpty()) {
                    names.add(clean(str(c.get("name"))));
                }
            }
        }
        return names;
    }

    /** Titles of a movie's "Recommended" row, in API order. */
    public List<String> recommendedTitles(String movieType, long movieId) {
        List<Map<String, Object>> list = recommended(movieType, movieId).getList("result");
        List<String> titles = new ArrayList<>();
        if (list != null) {
            list.forEach(m -> titles.add(clean(str(m.get("title")))));
        }
        return titles;
    }

    /** IDs of everything with saved progress for the subscriber (movies, cartoons, episodes). */
    public java.util.Set<Long> watchedIds(long subscriberId) {
        List<Map<String, Object>> list = watchedProgress(subscriberId).getList("result.watchedMovieList");
        java.util.Set<Long> ids = new java.util.HashSet<>();
        if (list != null) {
            list.forEach(m -> ids.add(num(m.get("movieId"))));
        }
        return ids;
    }

    /** An episode with where to find it in the app: series name, season tab, episode number. */
    public record Episode(Series series, Season season, int number, VodItem item) {
        public String label() {
            return series.displayName() + " / " + clean(season.name()) + " / Episode " + number;
        }
    }

    /**
     * First episode that is (or is not) included for this user and matches the filter, checking at most
     * maxPriceChecks prices. The episode number comes from the API title ("... Season 1 Episode 3").
     * Series whose names can't be typed reliably (non-Latin) are skipped.
     */
    public Optional<Episode> findEpisode(boolean included, Predicate<VodItem> filter, int maxPriceChecks) {
        Map<Long, VodItem> byId = new HashMap<>();
        items(TV_SERIES).forEach(i -> byId.put(i.id(), i));
        java.util.regex.Pattern number = java.util.regex.Pattern.compile("(?i)episode\\s*(\\d+)");
        int checks = 0;
        for (Series s : series()) {
            if (!s.displayName().matches("[\\p{IsLatin}0-9 .,:!?&'’-]+")) {
                continue;
            }
            for (Season season : s.seasons()) {
                for (Long id : season.episodeIds()) {
                    VodItem item = byId.get(id);
                    if (item == null || !filter.test(item)) {
                        continue;
                    }
                    java.util.regex.Matcher m = number.matcher(item.displayTitle());
                    if (!m.find()) {
                        continue;
                    }
                    if (checks++ >= maxPriceChecks) {
                        log.warn("VOD API: no {} episode among {} price checks", included ? "included" : "paid", maxPriceChecks);
                        return Optional.empty();
                    }
                    Price p = price(id);
                    if (p.included() == included) {
                        Episode e = new Episode(s, season, Integer.parseInt(m.group(1)), item);
                        log.info("VOD API pick: episode {} (id {}) price {} {}, owned {}", e.label(), id,
                                p.price(), p.currency(), p.owned());
                        return Optional.of(e);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Episodes of a season in list order, with their number from the API title ("... Episode 3"); untitled ones left out. */
    public List<Episode> episodes(Series series, Season season) {
        Map<Long, VodItem> byId = new HashMap<>();
        items(TV_SERIES).forEach(i -> byId.put(i.id(), i));
        java.util.regex.Pattern number = java.util.regex.Pattern.compile("(?i)episode\\s*(\\d+)");
        List<Episode> list = new ArrayList<>();
        for (Long id : season.episodeIds()) {
            VodItem item = byId.get(id);
            if (item == null) {
                continue;
            }
            java.util.regex.Matcher m = number.matcher(item.displayTitle());
            if (m.find()) {
                list.add(new Episode(series, season, Integer.parseInt(m.group(1)), item));
            }
        }
        return list;
    }

    public Optional<Series> findSeries(String displayName) {
        String wanted = clean(displayName);
        return series().stream().filter(s -> s.displayName().equalsIgnoreCase(wanted)).findFirst();
    }

    /** Price and ownership for this user (cached for the run). */
    public Price price(long movieId) {
        return priceCache.computeIfAbsent(movieId, id -> {
            JsonPath json = moviePrice(id);
            Object price = json.get("result.price");
            return new Price(price == null ? 0 : ((Number) price).doubleValue(),
                    Boolean.TRUE.equals(json.get("result.owned")),
                    json.getString("result.currency"));
        });
    }

    /**
     * First item of the section that matches the filter and is (or is not) included for this user,
     * checking at most maxPriceChecks prices. Titles that appear more than once are skipped,
     * because the tests open items by title.
     */
    public Optional<VodItem> findItem(String type, boolean included, Predicate<VodItem> filter, int maxPriceChecks) {
        List<VodItem> all = items(type);
        Map<String, Integer> titleCount = new HashMap<>();
        all.forEach(i -> titleCount.merge(key(i.displayTitle()), 1, Integer::sum));
        // Paid: priced titles first. Included: regular (priced) titles first too, so an account that owns everything
        // (the free-VOD test account) plays a normal movie; free titles (e.g. the concert "Avet Terterian - Symphony
        // No․ 3", whose title search cannot find) are the fallback for accounts that own nothing.
        List<VodItem> ordered = new ArrayList<>(all);
        ordered.sort(java.util.Comparator.comparing(i -> i.listPrice() == 0));
        int checks = 0;
        for (VodItem item : ordered) {
            if (item.displayTitle().isEmpty() || titleCount.get(key(item.displayTitle())) > 1 || !filter.test(item)) {
                continue;
            }
            if (checks++ >= maxPriceChecks) {
                break;
            }
            Price p = price(item.id());
            if (p.included() == included) {
                log.info("VOD API pick: '{}' (id {}) price {} {}, owned {}", item.displayTitle(), item.id(),
                        p.price(), p.currency(), p.owned());
                return Optional.of(item);
            }
        }
        log.warn("VOD API: no {} {} among {} price checks", included ? "included" : "paid", type, maxPriceChecks);
        return Optional.empty();
    }

    /** Watched portion (0..1) of a movie for the subscriber, or -1 if it has no saved progress. */
    public double progressPortion(long subscriberId, long movieId) {
        List<Map<String, Object>> list = watchedProgress(subscriberId).getList("result.watchedMovieList");
        if (list != null) {
            for (Map<String, Object> m : list) {
                if (num(m.get("movieId")) == movieId) {
                    return ((Number) m.get("portion")).doubleValue();
                }
            }
        }
        return -1;
    }

    /** IDs in the user's My list. */
    public List<Long> myListIds() {
        List<Object> ids = myList(500).getList("result.id");
        List<Long> result = new ArrayList<>();
        if (ids != null) {
            ids.forEach(o -> result.add(num(o)));
        }
        return result;
    }

    /** Search hints for the text, cleaned like the app shows them. */
    public List<String> searchHints(String text) {
        return searchHints(text, "all");
    }

    /** Search hints in one section (movie, cartoon, tvseries); series hints are series names. */
    public List<String> searchHints(String text, String movieType) {
        List<Object> hints = searchHint(text, movieType).getList("result");
        List<String> result = new ArrayList<>();
        if (hints != null) {
            hints.forEach(h -> result.add(clean(String.valueOf(h))));
        }
        return result;
    }

    /** True if the subscriber has the all-in-one VOD package (TeamTV Basic). */
    public boolean hasAllInOne(long subscriberId) {
        return Boolean.TRUE.equals(allInOnePackageInfo(subscriberId).get("result.hasAllInOne"));
    }

    private JsonPath catalog(String type) {
        return catalogCache.computeIfAbsent(type, t -> categoriesWithMovies(t, 10));
    }

    /** Trims and collapses whitespace (tabs included). */
    public static String clean(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    private static String key(String s) {
        return s.toLowerCase(Locale.ROOT);
    }

    private static long num(Object o) {
        return o == null ? 0 : ((Number) o).longValue();
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static List<String> splitList(String s) {
        List<String> parts = new ArrayList<>();
        if (s != null) {
            for (String p : s.split(",")) {
                if (!p.isBlank()) {
                    parts.add(p.trim());
                }
            }
        }
        return parts;
    }
}
