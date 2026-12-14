package am.teamtv.api;

import io.restassured.path.json.JsonPath;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The user's channels from the login response (result.channelsArray) plus the detected country
 * (result.locationDetected), so tests can tell which channels are geo-blocked.
 *
 * channelsArray rows are positional: [0] id, [1] name, [19] countries the channel is allowed in
 * (e.g. Նոր Հայաստան ['US','GE'] is blocked in AM, TV XXI ['AM'] plays).
 * An empty country list means no geo restriction.
 */
public final class ChannelCatalog {

    private static final Logger log = LoggerFactory.getLogger(ChannelCatalog.class);

    private static final int ID = 0;
    private static final int NAME = 1;
    private static final int COUNTRIES = 19;

    public record ApiChannel(String id, String name, List<String> countries) {
        public boolean isAllowedIn(String country) {
            return countries.isEmpty() || countries.contains(country.toUpperCase(Locale.ROOT));
        }
    }

    private static ChannelCatalog cached;

    private final String country;
    private final List<ApiChannel> channels;

    private ChannelCatalog(String country, List<ApiChannel> channels) {
        this.country = country;
        this.channels = channels;
    }

    /** Built once per test run from the shared API login. */
    public static synchronized ChannelCatalog load() {
        if (cached == null) {
            JsonPath json = SharedApiLogin.json();
            String country = json.getString("result.locationDetected");
            List<List<Object>> rows = json.getList("result.channelsArray");
            List<ApiChannel> channels = new ArrayList<>();
            if (rows != null) {
                for (List<Object> row : rows) {
                    channels.add(new ApiChannel(
                            str(row, ID),
                            str(row, NAME).trim(),
                            countries(row.size() > COUNTRIES ? row.get(COUNTRIES) : null)));
                }
            }
            cached = new ChannelCatalog(country == null ? "" : country.trim().toUpperCase(Locale.ROOT), channels);
            log.info("Channel catalog: country {}, {} channels, blocked here: {}",
                    cached.country, channels.size(), cached.blockedChannels().stream().map(ApiChannel::name).toList());
        }
        return cached;
    }

    public String country() {
        return country;
    }

    public List<ApiChannel> channels() {
        return Collections.unmodifiableList(channels);
    }

    public Optional<ApiChannel> find(String uiName) {
        String wanted = uiName.trim();
        return channels.stream().filter(c -> c.name().equals(wanted)).findFirst();
    }

    /** True unless the API says this channel is not allowed in the user's country. Unknown names count as available. */
    public boolean isAvailable(String uiName) {
        return find(uiName).map(c -> c.isAllowedIn(country)).orElse(true);
    }

    public List<ApiChannel> blockedChannels() {
        return channels.stream().filter(c -> !c.isAllowedIn(country)).toList();
    }

    public List<ApiChannel> availableChannels() {
        return channels.stream().filter(c -> c.isAllowedIn(country)).toList();
    }

    private static String str(List<Object> row, int index) {
        Object value = index < row.size() ? row.get(index) : null;
        return value == null ? "" : String.valueOf(value);
    }

    /** Accepts ["US","GE"], "US,GE" or null. */
    private static List<String> countries(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (Object o : list) {
                if (o != null && !String.valueOf(o).isBlank()) {
                    result.add(String.valueOf(o).trim().toUpperCase(Locale.ROOT));
                }
            }
        } else if (value instanceof String s && !s.isBlank()) {
            for (String part : s.split("[,;\\s]+")) {
                if (!part.isBlank()) {
                    result.add(part.trim().toUpperCase(Locale.ROOT));
                }
            }
        } else if (value instanceof Map<?, ?>) {
            log.warn("Unexpected country field format: {}", value);
        }
        return result;
    }
}
