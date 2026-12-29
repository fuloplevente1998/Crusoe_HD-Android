package hu.crusoe.standalone;

import java.util.Map;

/** English of what the things at the camp are good for: water, food, clothes, the torch and the ship's instruments. */
final class TextsPart8 {
    private TextsPart8() {}

    static void register(Map<String,String> map) {
        // What the newer things say of themselves has its English beside it.
        for (ExpansionCatalog.ItemDef item : ExpansionCatalog.ITEMS) map.putIfAbsent(item.descHu(), item.descEn());
        map.put("Megtaláltad a Ködsziget kincsét: egy vasalt láda, tele régi érmékkel. +1 Kincsesláda",
            "You found the treasure of Fog Island: an iron-bound chest full of old coins. +1 Treasure chest");
        map.put("Éjjel egy széttört láda sodródott partra a közelben. Szedd össze, ami benne volt.",
            "A broken crate washed ashore nearby during the night. Gather up what was in it.");
        map.put("Cápa! Íjjal nem ejtheted el. Maradj távol tőle.","A shark! Your bow cannot bring it down. Stay away from it.");
        map.put("Húsz adag vizet tárol. Esőben ide folyik, ami a szigeten álló, teli esővízgyűjtőből kicsordul. Tömlőt is tölthetsz belőle.",
            "Holds twenty portions of water. In the rain, what a full rain collector on the same island spills runs into it. You can fill a water skin from it too.");
        map.put("A hordó üres. Esőben ide folyik, ami a teli esővízgyűjtőből kicsordul.","The barrel is empty. In the rain, what a full rain collector spills runs into it.");
        map.put("Az esővízgyűjtő üres. Esőben óránként egy adag víz gyűlik benne.","The rain collector is empty. Every hour of rain brings one portion of water.");
        map.put("Vizet veszek","Take water");
        map.put("Tömlő megtöltése","Fill water skin");
        map.put("Tömlőt esővízgyűjtőnél, hordónál vagy a Ködsziget forrásánál tölthetsz.","You can fill a skin at a rain collector, a barrel or the spring of Fog Island.");
        map.put("Megtöltötted a víztömlőt.","You filled the water skin.");
        map.put("Üres tömlő","Empty skins");
        map.put("üres ×","empty ×");
        map.put("Az öntözéshez esővíz kell: a tarisznyádból vagy a szigeten álló hordódból. Vagy várj egy esőre.",
            "Watering needs rainwater: from your bag or from your barrel on the island. Or wait for rain.");
        map.put("Az esővízgyűjtőből és a hordóból vehetsz, eső után is.","Take it from the rain collector or the barrel, also after the rain.");
        map.put("A halcsapdában két barna hal vár. +2 Barna hal","Two brown fish are waiting in the trap. +2 Brown fish");
        map.put(" · A horgászbot megrepedt. A javítókészlettel rendbe hoztad."," · The fishing rod cracked. You mended it with the repair kit.");
    }
}
