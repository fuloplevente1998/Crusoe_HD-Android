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
        map.put("Tűzrakóhely mellé való. Amit ott a nyárson sütsz és helyben megeszel, negyedével laktatóbb.",
            "It belongs beside a campfire. What you roast on the spit and eat right there fills you a quarter more.");
        map.put("Gyógytea főzéséhez kell. Tűzrakóhely mellett a benne főtt, ott megevett étel +5 vizet is ad.",
            "You need it to brew herbal tea. Beside a campfire, food boiled in it and eaten there gives +5 water too.");
        map.put("Szőnyeg a házamba. Bent a kunyhóban lerakva otthonosabb lesz, és lassabban fáradsz.",
            "A rug for my house. Put it down inside the hut: it feels more like home and you tire more slowly.");
        map.put("Nagy, kényelmes ágy. Mellette a hosszú pihenés csak 1 perc. A kunyhóba is beviheted.",
            "A large, comfortable bed. Beside it a long rest takes only 1 minute. You can take it into the hut too.");
        map.put("A nyárson sült falat itt a tűznél laktatóbb: +25% élelem.","Roasted on the spit it fills you more here by the fire: +25% food.");
        map.put("A fazékban főtt étel leve itt a tűznél +5 vizet ad.","The broth from the pot gives +5 water here by the fire.");
        map.put("Itt már van szőnyeg. Ezt a szabadban rakhatod le.","There is a rug here already. You can put this one down outdoors.");
        map.put("Nincs nálad szőnyeg.","You have no rug with you.");
        map.put("A helyére került a szőnyeged! Otthonosabb lett a kunyhó, és lassabban fáradsz.","Your rug is in its place! The hut feels more like home, and you tire more slowly.");
        map.put("Bőrsapka az eső ellen.","A leather cap against the rain.");
        map.put("Meleg, és 20%-kal lassítja az ázást.","Warm, and slows getting wet by 20%.");
        map.put("Hőségben a többletszomjúság negyedét elveszi.","In the heat it takes away a quarter of the extra thirst.");
        map.put("20%-kal lassítja az ázást, a többi ruha csak 12%-kal.","Slows getting wet by 20%, other clothes only by 12%.");
        map.put("Meleg: átázva, hideg éjszakán kevésbé fázol benne.","Warm: soaked on a cold night, you are less cold in it.");
        map.put("Szextánssal, holnap","By sextant, tomorrow");
        map.put("A kalózhajóhoz kell. Ha nálad van, a Napló a holnapi időjárást is megmutatja.",
            "Needed for the pirate ship. While you carry it, the Journal also shows the weather of tomorrow.");
        map.put("A kalózhajóhoz kell. Ha nálad van, a kikötött tutajod mellett mindig gazdag a horgászhely.",
            "Needed for the pirate ship. While you carry it, fishing beside your moored raft is always rich.");
        map.put("A kalózhajóhoz kell. Ha nálad van, a kis térkép széle mutatja, merre van a legközelebbi táborod.",
            "Needed for the pirate ship. While you carry it, the edge of the little map shows the way to your nearest camp.");
        map.put("A kalózhajóhoz kell. Ha nálad van, a nagy térkép a sátradat, kunyhódat, menedékedet, ládádat és esővízgyűjtődet is jelöli.",
            "Needed for the pirate ship. While you carry it, the big map also marks your tent, hut, shelter, chest and rain collector.");
    }
}
