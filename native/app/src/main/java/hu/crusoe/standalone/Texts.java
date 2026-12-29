package hu.crusoe.standalone;

import java.util.*;

/**
 * Player-facing language. Hungarian is the source language of every string
 * in the game; English is a display-time translation layer so game rules,
 * save format and item ids never depend on the chosen language. The choice
 * lives in SharedPreferences (default English), never in a game save.
 * Item names come from the pack's own English field, registered at load.
 */
final class Texts {
    private Texts() {}

    static boolean english = true;
    private static final Map<String,String> ITEMS = new HashMap<>();
    private static final Map<String,String> MAP = new HashMap<>();
    private static List<String> words;

    static void registerItems(GameData data) {
        ITEMS.clear();
        words = null;
        for (GameData.Item item : data.items)
            if (item.english != null && !item.english.isEmpty()) ITEMS.put(item.name, item.english);
    }

    static String t(String s) {
        if (!english || s == null || s.isEmpty()) return s;
        String exact = MAP.get(s);
        if (exact != null) return exact;
        String item = ITEMS.get(s);
        if (item != null) return item;
        String out = s.replaceAll("^(\\d+)\\. nap", "Day $1");
        for (String key : words()) out = WholeWords.swap(out, key, MAP.containsKey(key) ? MAP.get(key) : ITEMS.get(key));
        return out;
    }

    /** The pieces of the dictionary and the names of the things, the longest first. */
    private static List<String> words() {
        if (words == null) {
            Set<String> all = new HashSet<>(ITEMS.keySet());
            for (String key : MAP.keySet()) if (key.length() >= 4) all.add(key);
            words = new ArrayList<>(all);
            words.sort(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()));
        }
        return words;
    }

    static int dictionarySize() { return MAP.size(); }
    static boolean has(String hu) { return MAP.containsKey(hu); }

    static {
        TextsPart1.register(MAP);
        TextsPart2.register(MAP);
        TextsPart3.register(MAP);
        TextsPart4.register(MAP);
        TextsPart5.register(MAP);
        TextsPart6.register(MAP);TextsPart7.register(MAP);TextsPart8.register(MAP);
    }
}
