package hu.crusoe.standalone;

import java.util.Map;

/** English of what the things at the camp are good for: water, food, clothes, the torch and the ship's instruments. */
final class TextsPart8 {
    private TextsPart8() {}

    static void register(Map<String,String> map) {
        map.put("Megtaláltad a Ködsziget kincsét: egy vasalt láda, tele régi érmékkel. +1 Kincsesláda",
            "You found the treasure of Fog Island: an iron-bound chest full of old coins. +1 Treasure chest");
        map.put("Éjjel egy széttört láda sodródott partra a közelben. Szedd össze, ami benne volt.",
            "A broken crate washed ashore nearby during the night. Gather up what was in it.");
        map.put("Cápa! Íjjal nem ejtheted el. Maradj távol tőle.","A shark! Your bow cannot bring it down. Stay away from it.");
        map.put("Iránytű, térkép és lámpás egy csomagban: mindhármat pótolja.","Compass, map and lantern in one pack: it stands in for all three.");
        map.put("A Ködsziget elrejtett kincse. Emléke a kunyhód polcán áll.","The hidden treasure of Fog Island. A keepsake of it stands on the shelf of your hut.");
    }
}
