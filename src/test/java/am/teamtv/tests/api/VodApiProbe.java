package am.teamtv.tests.api;

import am.teamtv.api.SharedApiLogin;
import am.teamtv.api.VodApi;

import io.restassured.path.json.JsonPath;

import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * API only, no phone needed. Saves each VOD response to target/api-dumps so the UI tests
 * can be written against the real field names. Not part of any suite.
 */
public class VodApiProbe {

    @Test
    public void dumpVodResponses() throws Exception {
        VodApi api = new VodApi();
        long subscriberId = SharedApiLogin.session().subscriberId();
        Path dir = Files.createDirectories(Path.of("target", "api-dumps"));

        save(dir, "categories-movie", () -> api.categoriesWithMovies(VodApi.MOVIE, 10));
        save(dir, "categories-cartoon", () -> api.categoriesWithMovies(VodApi.CARTOON, 10));
        save(dir, "categories-tvseries", () -> api.categoriesWithMovies(VodApi.TV_SERIES, 10));
        save(dir, "progress", () -> api.watchedProgress(subscriberId));
        save(dir, "price-paid-5350", () -> api.moviePrice(5350));
        save(dir, "price-free-5206", () -> api.moviePrice(5206));
        save(dir, "price-episode-5368", () -> api.moviePrice(5368));
        save(dir, "recommended-5350", () -> api.recommended("movie", 5350));
        save(dir, "search-the", () -> api.searchHint("the", "all"));
        save(dir, "mylist", () -> api.myList(50));
        save(dir, "slider", api::slider);
        save(dir, "allinone", () -> api.allInOnePackageInfo(subscriberId));

        // What the UI tests would pick on this account.
        System.out.println("included: " + api.findItem(VodApi.MOVIE, true, i -> true, 40).map(VodApi.VodItem::displayTitle));
        System.out.println("paid:     " + api.findItem(VodApi.MOVIE, false, i -> true, 40).map(VodApi.VodItem::displayTitle));
        System.out.println("series:   " + api.series().size() + ", my list " + api.myListIds().size()
                + ", hasAllInOne " + api.hasAllInOne(subscriberId));
    }

    private static void save(Path dir, String name, Supplier<JsonPath> call) throws Exception {
        String body;
        try {
            body = call.get().prettify();
        } catch (RuntimeException e) {
            body = "ERROR: " + e.getMessage();
        }
        Files.writeString(dir.resolve(name + ".json"), body);
    }
}
