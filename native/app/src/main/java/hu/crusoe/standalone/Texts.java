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
    private static List<String> fragments;

    static void registerItems(GameData data) {
        ITEMS.clear();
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
        for (String key : fragments()) {
            if (out.contains(key)) out = out.replace(key, MAP.get(key));
        }
        List<String> names = new ArrayList<>(ITEMS.keySet());
        names.sort((a,b) -> b.length() - a.length());
        for (String name : names) if (out.contains(name)) out = out.replace(name, ITEMS.get(name));
        return out;
    }

    private static List<String> fragments() {
        if (fragments == null) {
            fragments = new ArrayList<>();
            for (String key : MAP.keySet()) if (key.length() >= 4) fragments.add(key);
            fragments.sort((a,b) -> b.length() - a.length());
        }
        return fragments;
    }

    static int dictionarySize() { return MAP.size(); }
    static boolean has(String hu) { return MAP.containsKey(hu); }

    static {
        TextsPart1.register(MAP);
        TextsPart2.register(MAP);
        TextsPart3.register(MAP);
        TextsPart4.register(MAP);
    }
}
