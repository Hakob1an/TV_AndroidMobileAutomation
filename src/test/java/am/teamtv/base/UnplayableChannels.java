package am.teamtv.base;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Channels whose live time did not move during this run (no stream on this server for this account, a purchase
 * overlay, ...). Tests looking for "any playing channel" try them last, so each one costs its ~45 s check once per
 * run instead of once per test. They are only moved to the back, never dropped: if nothing else plays they are
 * tried again.
 */
public final class UnplayableChannels {

    private static final Set<String> NAMES = ConcurrentHashMap.newKeySet();

    private UnplayableChannels() {
    }

    public static void add(String name) {
        NAMES.add(name.trim());
    }

    public static boolean contains(String name) {
        return NAMES.contains(name.trim());
    }

    /** The same names, the ones that did not play earlier in this run moved to the end. */
    public static List<String> lastToTry(List<String> names) {
        List<String> ordered = new ArrayList<>(names.stream().filter(n -> !contains(n)).toList());
        ordered.addAll(names.stream().filter(UnplayableChannels::contains).toList());
        return ordered;
    }
}
