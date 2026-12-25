package hu.crusoe.standalone;

import java.util.Map;

/** Night and weather, the first day, and what there is to discover. */
final class TextsPart4 {
    private TextsPart4() {}

    static void register(Map<String,String> map) {
        map.put("Besötétedett. Fény nélkül lassabban haladsz: maradj tűz mellett, vagy vigyél fáklyát, lámpást.",
            "Night has fallen. Without a light you walk slower: stay by a fire, or carry a torch or a lantern.");
        map.put("Átáztál, hamarabb elfáradsz. Tűz mellett gyorsan megszáradsz, sátor vagy tető alatt nem ázol tovább.",
            "You are soaked and tire sooner. A fire dries you quickly; a tent or a roof keeps the rain off.");
        map.put("Vizes ruhában fázol, és gyengülsz. Keress tüzet vagy menedéket!",
            "You are cold in wet clothes and growing weaker. Find a fire or shelter!");
        map.put("Kialudt a fáklyád. Tábortűznél gyújthatsz másikat.","Your torch has gone out. You can light another at a campfire.");
        map.put("Fáklyát gyújtottál. Hat játékórán át világít, esőben hamarabb elalszik.",
            "You lit a torch. It burns for six game hours, less in the rain.");
        map.put("Fáklyához tábortűz, egy ág és egy száraz fű kell.","A torch needs a campfire, a branch and some dry grass.");
        map.put("A fáklyát nem sikerült menteni. Próbáld újra.","The torch could not be saved. Try again.");
        map.put("Fáklya","Torch");
        map.put("Csillagos ég","Starry sky");
        map.put("Eső · ","Rain · ");
        map.put(" · átáztál"," · soaked");
        map.put(" · fázol"," · cold");
        map.put(" · sötét van"," · too dark");
        map.put(" · tűz melegít"," · warm by the fire");
        map.put("Esőben átázol: tűznél gyorsan megszáradsz, sátorban, kunyhóban nem ázol. Vizesen hamarabb fáradsz, éjjel fázol is; a gyapjú és a szőrme melegít.",
            "Rain soaks you: a fire dries you quickly, a tent or hut keeps you dry. Wet, you tire sooner and are cold at night; wool and fur keep you warm.");
        map.put("Sötétben fény nélkül lassabban haladsz. Lámpás, fáklya vagy tábortűz világít, a tűz pedig távol tartja a jaguárt és az alligátort.",
            "In the dark you walk slower without a light. A lantern, torch or campfire helps, and a fire keeps jaguars and alligators away.");
    }
}
