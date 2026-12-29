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
        map.put("Fáklyát gyújtottál. Hat játékórán át világít, esőben hamarabb elalszik. A gombjával el is olthatod.",
            "You lit a torch. It burns for six game hours, less in the rain. Its button puts it out.");
        map.put("Eloltás","Put out");
        map.put("Meggyújtás","Light");
        map.put("Újra ég a fáklyád.","Your torch burns again.");
        map.put("Eloltottad a fáklyát. Így nem fogy, bármikor újra meggyújthatod.","You put the torch out. It lasts until you light it again.");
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
        map.put("Indulj el!","Set off!");
        map.put("A bal oldali karral jársz, jobb oldalt húzva nézel körül.",
            "Walk with the stick on the left, drag on the right to look around.");
        map.put("A karral jársz, vagy koppints oda, ahová menni szeretnél.",
            "Walk with the stick, or tap where you want to go.");
        map.put("A parton hever. A nyíl mutatja az utat.","It lies on the beach. The arrow shows the way.");
        map.put("Gyűjts sátorhoz","Gather for a tent");
        map.put("Állítsd fel a sátrat","Pitch the tent");
        map.put("A tarisznyában van. Válaszd ki, és keress neki szabad helyet.",
            "It is in your backpack. Pick it and find a clear spot.");
        map.put("Készíts sátrat","Make a tent");
        map.put("Nyisd meg a Készítés ablakot jobb oldalt.","Open the Craft window on the right.");
        map.put("Gyűjts tűzrakóhelyhez","Gather for a campfire");
        map.put("Rakd le a tűzrakóhelyet","Place the campfire");
        map.put("A tarisznyában van. Világít, melegít, és távol tartja a nagyvadakat.",
            "It is in your backpack. It gives light and warmth and keeps big beasts away.");
        map.put("Gyújts tüzet","Light a fire");
        map.put("A sátornál készítheted el, még sötétedés előtt.","You can make it at the tent, before it gets dark.");
        map.put("Egyél valamit","Eat something");
        map.put("Nyisd meg a tarisznyát, és válaszd ki az ételt.","Open your backpack and pick the food.");
        map.put("Szerezz ennivalót","Find some food");
        map.put("Szedj gyümölcsöt, vagy dobálj kókuszt egy pálmánál.",
            "Pick fruit, or throw stones at coconuts by a palm.");
        map.put("Aludj egyet","Get some sleep");
        map.put("Válaszd a sátornál az Alvás gombot. Reggelre kipihened magad.",
            "Choose Rest at the tent. By morning you will be fresh.");
        map.put("Kész az első tábor! A következő célt a Naplóban találod.",
            "Your first camp is ready! The Journal shows your next goal.");
        map.put("Első napi útmutató","First day guide");
        map.put("Kihagyod az útmutatót? A következő célt a Naplóban mindig megtalálod.",
            "Skip the guide? The Journal always shows your next goal.");
        map.put("Kihagyom","Skip");
        map.put("Barlang","Cave");
        map.put("Rejtekhely","Stash");
        map.put("Kincs","Treasure");
        map.put("Átkutatás","Search");
        map.put("Előbb nézz szét az előző teremben.","Look around the chamber before this one first.");
        map.put("A láda be van szorulva. Előbb nézz szét az előző teremben.","The chest is stuck. Look around the chamber before this one first.");
        map.put("Ásás","Dig");
        map.put("A kapitány kincse","The captain's treasure");
        map.put("Sötét nyílás a sziklafalban: egy barlang! Bejelöltem a térképen.",
            "A dark opening in the rock: a cave! Marked on the map.");
        map.put("Egymásra rakott kövek: valaki elrejtett itt valamit. Bejelöltem a térképen.",
            "Piled stones: somebody has hidden something here. Marked on the map.");
        map.put("Túl fáradt vagy hozzá. Előbb pihenj egyet.","You are too tired for that. Take a rest first.");
        map.put("Túl fáradt vagy az ásáshoz. Előbb pihenj egyet.","You are too tired to dig. Take a rest first.");
        map.put("Itt nincs mit keresni.","There is nothing to look for here.");
        map.put("A víz új dolgokat mosott be a járatokba.","The water has washed new things into the tunnels.");
        map.put("A bejárat mögött kiszélesedik a járat. A falnál hasznos dolgokat találsz.",
            "Behind the mouth the tunnel widens. You find useful things by the wall.");
        map.put("Mélyebben csepeg a víz, denevérek rebbennek fel a fényre.",
            "Deeper inside water drips, and bats flutter up at the light.");
        map.put("A legbelső teremben egy viaszos vászonba csavart rajz hever: egy térkép darabja!",
            "In the last chamber lies a drawing wrapped in waxed cloth: a piece of a map!");
        map.put("A kövek alatt egy olajos bőrtok lapul. Egy térkép darabja van benne!",
            "Under the stones lies an oiled leather case with a piece of a map in it!");
        map.put("A kövek alatt egy hajótörött holmija lapul. Neki már nem kell.",
            "Under the stones lie the belongings of a castaway. They need them no more.");
        map.put("A homok alatt vasalt láda koppan. A kapitány kabátja és egy egész hajóra való felszerelés van benne!",
            "Under the sand you hit an iron-bound chest. It holds the captain's coat and gear for a whole ship!");
        map.put("Megtaláltad a kapitány kincsét!","You found the captain's treasure!");
        map.put("Összeállt a kincsestérkép! A kereszt a térképen mutatja, hol áss.",
            "The treasure map is whole! The cross on the map shows where to dig.");
        map.put("Térképdarab: ","Map piece: ");
        map.put("Szögekkel teli roncsdarab sodródott partra.","A piece of wreck full of nails drifted ashore.");
        map.put("Palackpostát vetett partra a víz: egy régi rajzot. Bejelöltem a helyet a térképen.",
            "The sea brought a message in a bottle: an old drawing. The place is marked on the map.");
        map.put("délkeletre","to the southeast");
        map.put("délnyugatra","to the southwest");
        map.put("északnyugatra","to the northwest");
        map.put("északkeletre","to the northeast");
        map.put("keletre","to the east");
        map.put("nyugatra","to the west");
        map.put("északra","to the north");
        map.put("délre","to the south");
        map.put("Tovább a mélybe","Go deeper");
        map.put("Vissza a napfényre","Back to daylight");
        map.put("Kincsestérkép · ","Treasure map · ");
        map.put(" darab"," pieces");
        map.put("Barlangok: ","Caves: ");
        map.put("Rejtekhelyek: ","Stashes: ");
        map.put("Felfedezések a térképen","Finds on the map");
        map.put("A következő nyom: ","Next trail: ");
        map.put("A sziget barlangjai és kőrakásai egy régi térkép darabjait rejtik. A barlangokba lámpás vagy fáklya kell.",
            "The caves and stone piles of the island hide the pieces of an old map. The caves need a lantern or a torch.");
        map.put("Rendben","OK");
        // Minigames in the world, the bow and the blow.
        map.put("Sikeres vadászat! +1 ","Successful hunt! +1 ");
        map.put("Kókusz ","Coconut ");
        map.put("A tarisznyád tele van, a jutalom nem fért el: ","Your backpack is full, the reward did not fit: ");
        map.put(" · dobás "," · throw ");
        map.put("Hal ","Fish ");
        map.put("Várd a kapást","Wait for a bite");
        map.put("Kapás! Nyomd meg a gombot","A bite! Press the button");
        map.put("Húzd be a halat","Pull the fish in");
        map.put("Megvan!","Got it!");
        map.put("Kifogtad","Caught");
        map.put("Ugrik a hal! Most könnyebb","It leaps! Pull now");
        map.put("Oldalra húz! Tarts ellen a nyíl felé","It runs! Pull toward the arrows");
        map.put("Észre sem vett. Kétszeres találat!","It never saw you. Double hit!");
        map.put("Megtaláltad a nyilad.","You found your arrow.");
        map.put("Engedj a zsinóron!","Ease off the line!");
        map.put("Még ne! Várj, amíg elmerül az úszó","Not yet! Wait until the float goes under");
        map.put("Elment. Várd a következő kapást","It got away. Wait for the next bite");
        map.put("Húzd és engedd","Pull and let go");
        map.put("Repül a kő","The stone flies");
        map.put("Tartsd, majd engedd","Hold, then let go");
        map.put("Húzod a hálót","Hauling the net");
        map.put("Tartsd nyomva","Hold it");
        map.put("Nyomd meg","Press");
        map.put("Várj","Wait");
        map.put("Zsinór","Line");
        map.put("Elszakadt a zsinór. Engedj rajta, amikor a mutató pirosba ér.",
            "The line snapped. Ease off when the mark gets into the red.");
        map.put("A művelet megszakadt. Az elhasznált csali vagy kő nem jár vissza.",
            "The action was interrupted. Used bait or stone is not returned.");
        map.put("Ütés","Strike");
        map.put("Engedd el","Let go");
        map.put("Nyíl","Arrows");
        map.put("közeledik","coming closer");
        map.put("támad!","attacks!");
        map.put(" elmenekült."," ran away.");
        map.put("Tartsd nyomva a gombot, és engedd el, amikor a kör összeszűkült.",
            "Hold the button, and let go when the ring has closed.");
        map.put("Az íjat a gomb nyomva tartásával feszítsd meg.","Hold the button to draw the bow.");
        map.put("A zsákmányt nem sikerült menteni. Ellenőrizd a tárhelyet, majd lőj újra.",
            "The catch could not be saved. Check the storage, then shoot again.");
        // Older messages that were still Hungarian in the English game.
        map.put("Felvetted: ","Picked up: ");
        map.put("Leraktad: ","Put down: ");
        map.put(". A tarisznyából lerakhatod máshol.",". You can put it down elsewhere from the backpack.");
        map.put(": a Felvétel gombbal felveheted és máshol lerakhatod. Főzni a tűzrakóhely Főzés gombjával tudsz.",
            ": press Pick up to take it and put it down elsewhere. To cook, use the Cook button of the fireplace.");
        map.put("A halcsapda ma már adott halat. Holnap újra megnézheted.",
            "The fish trap has already given a fish today. Check it again tomorrow.");
        map.put("A halcsapdában egy barna hal vár. +1 Barna hal","A brown fish is waiting in the trap. +1 Brown fish");
        map.put("A tarisznyád tele van esővízzel.","Your backpack is full of rainwater.");
        map.put("Fejlesztett láda: a Tároló gombbal nyithatod meg, nagyobb kapacitással.",
            "Reinforced chest: open it with the Storage button, it holds more.");
        map.put("Expedíció a Ködszigetre","Expedition to Fog Island");
        map.put("Visszaút a zátonyra","Back to the reef");
        map.put("Világítótorony javítása","Repair the lighthouse");
        map.put("Mentőhajó jelzése","Signal the rescue ship");
        map.put("Ivás a forrásból","Drink from the spring");
        map.put("A kikötőtől északkeletre, a sziklás magaslaton áll a jelzőállomás. A táborban jelzőfény-alkatrész, a keleti roncsnál lencse vár; a javításhoz faszén és gyanta is kell. A forrás a sziget közepén ivóvizet ad, a barlangban kincs rejtőzik. A kikötőből bármikor visszatérhetsz a Csendes-zátonyra.",
            "The signal station stands on the rocky height northeast of the harbour. A signal-light part waits in the camp and a lens at the eastern wreck; the repair needs charcoal and resin too. The spring in the middle of the island gives drinking water, and a treasure hides in the cave. You can return to Quiet Reef from the harbour at any time.");
        map.put("A világítótorony újra működik. A jelzőállomásnál jelezhetsz a mentőhajónak; a játék utána is folytatódik, a mentésed megmarad.",
            "The lighthouse works again. At the signal station you can signal the rescue ship; the game goes on afterwards and your save stays.");
        map.put("A mentőhajó megkapta a jelzést. A sziget szabadon bejárható; a kikötőből bármikor visszatérhetsz a Csendes-zátonyra.",
            "The rescue ship has seen the signal. The island is yours to explore; you can return to Quiet Reef from the harbour at any time.");
        map.put("A választást nem sikerült menteni. Próbáld újra.","The choice could not be saved. Try again.");
        map.put("A parti fákon érett gyümölcs jelent meg.","Ripe fruit has appeared on the trees by the shore.");
        map.put("Madárraj húzott át a sziget fölött; a part mentén tollak és csigaházak maradtak.",
            "A flock of birds flew over the island and left feathers and snail shells along the shore.");
        map.put("Ma különösen gazdag a haljárás a part menti vizekben.","Today the waters along the shore are especially full of fish.");
        map.put("Új roncsdarab, deszkák sodródtak partra.","New wreckage: planks have washed ashore.");
        map.put("Apálykor kagylók maradtak a homokban.","The low tide left shells in the sand.");
        map.put("Palackpostát vetett partra a víz: „A köd mögött világítótorony áll. A fénye hazavezet.”",
            "A message in a bottle washed ashore: “A lighthouse stands behind the fog. Its light leads home.”");
        map.put("Távoli hajó fényei látszottak az éjjel; a világítótorony fénye felé tartott.",
            "The lights of a distant ship were seen at night; it was heading for the light of the lighthouse.");
        map.put("Távoli hajó fényei látszottak az éjjel, de jelzés nélkül továbbhaladt.",
            "The lights of a distant ship were seen at night, but without a signal it sailed on.");
        map.put("fázol","you are cold");
        map.put("átáztál","you are soaked");
        map.put("beteg vagy","you are ill");
        map.put("sötét van","it is dark");
        map.put("tűz melegít","warmed by the fire");
        // Wild hives.
        map.put("Itt nincs kaptár.","There is no hive here.");
        map.put("A kaptár még üres: a méheknek idő kell, mire újra megtöltik.",
            "The hive is still empty: the bees need time to fill it again.");
        map.put("Ennyi méz és viasz nem fér a tarisznyádba.","That much honey and wax does not fit in your satchel.");
        map.put("A fáklya füstje elkábította a méheket. +2 Méz, +1 Viasz",
            "The torch smoke dazed the bees. +2 Honey, +1 Beeswax");
        map.put("Füst nélkül a méhek szétszéledtek rajtad: csípések mindenütt, és a fejed is zúg. Égő fáklyával gyere vissza.",
            "Without smoke the bees swarmed all over you: stings everywhere, and your head is buzzing too. Come back with a burning torch.");
        // Star watching: names.
        map.put("A Horgony","The Anchor");
        map.put("A Vitorla","The Sail");
        map.put("A Teknős","The Turtle");
        map.put("A Papagáj","The Parrot");
        map.put("A Hullám","The Wave");
        map.put("A Kés","The Knife");
        map.put("A Lámpás","The Lantern");
        map.put("A Kecske","The Goat");
        map.put("A Pálma","The Palm");
        map.put("A Cápauszony","The Shark Fin");
        map.put("A Hordó","The Barrel");
        map.put("A Hajó","The Ship");
        // Star watching: lore.
        map.put("Négy csillag, egy kampó: ahol ez áll az égen, ott vetett horgonyt az öreg hajó.",
            "Four stars and a hook: where this stands in the sky, the old ship dropped anchor.");
        map.put("Háromszög a szélben: ha a Vitorla feszül, jó útja lesz annak, aki nézi.",
            "A triangle in the wind: when the Sail is taut, whoever watches it will sail well.");
        map.put("Lassan úszik körbe az égen, és sosem téved el: a Teknős mindig hazatalál.",
            "It swims slowly around the sky and never gets lost: the Turtle always finds its way home.");
        map.put("Zöld fény a fejed fölött: a Papagáj azt rikoltja, amit a tengerészek suttogtak.",
            "A green light above your head: the Parrot squawks what the sailors whispered.");
        map.put("Hullámvonal a Tejút alatt: aki ezt látja, annak a víz már nem ellensége.",
            "A wavy line under the Milky Way: for whoever sees it, the water is no longer an enemy.");
        map.put("Egyenes penge az északi égen: a Kés mindig a hazafelé vezető utat vágja.",
            "A straight blade in the northern sky: the Knife always cuts the way home.");
        map.put("Egyetlen meleg fény a sötétben: a Lámpás annak világít, aki nem adja fel.",
            "A single warm light in the dark: the Lantern shines for the one who does not give up.");
        map.put("Szarvak a domb fölött: a Kecske ott is felmászik, ahol út nincs.",
            "Horns above the hill: the Goat climbs even where there is no path.");
        map.put("Öt csillag, egy korona: a Pálma alatt mindig akad árnyék és víz.",
            "Five stars, one crown: under the Palm there is always shade and water.");
        map.put("Éles ív a déli égen: a Cápauszony alatt csak óvatosan fürödj.",
            "A sharp arc in the southern sky: bathe carefully under the Shark Fin.");
        map.put("Kerek gyűrű az égen: a Hordó azt őrzi, ami a hajótöröttnek a legdrágább.",
            "A round ring in the sky: the Barrel keeps what a castaway holds dearest.");
        map.put("Teljes hajó a csillagokból: ha ezt megtalálod, az ég is hazavezet.",
            "A whole ship made of stars: once you find it, the sky itself leads you home.");
        // Star watching: messages and Friday.
        map.put("Most nem látszanak a csillagok: felhő, eső vagy pára takarja az eget.",
            "The stars cannot be seen now: cloud, rain or haze covers the sky.");
        map.put("Mind a tizenkét csillagképet ismered már. Az ég többé nem idegen.",
            "You know all twelve constellations now. The sky is a stranger no more.");
        map.put("Új csillagkép: ","New constellation: ");
        map.put("Péntek az eget nézi: „A nagyapám is ezeket számolta. Aki ismeri őket, sosem téved el igazán.”",
            "Friday looks at the sky: “My grandfather counted these too. Whoever knows them never truly gets lost.”");
        map.put("Péntek bólint: „Hat képet ismersz már. Az én népem a csillagokkal hajózott, térkép nélkül.”",
            "Friday nods: “You know six pictures now. My people sailed by the stars, without any map.”");
        map.put("Péntek elmosolyodik: „Most már te is úgy olvasod az eget, ahogy mi. Rajzold le, hogy megmaradjon!”",
            "Friday smiles: “Now you read the sky the way we do. Draw it, so it stays!”");
        // Discovery cooking.
        map.put("Tenger gyümölcsei fazék","Seafood pot");
        map.put("Gombás tojásrántotta","Mushroom omelette");
        map.put("Trópusi gyümölcskeverék","Tropical fruit medley");
        map.put("Kígyós burgonyapörkölt","Snake and potato stew");
        map.put("Rák és kagyló egy fazékban: a leve sós, a húsa puha. Ezt érdemes megjegyezni.",
            "Crab and clam in one pot: the broth is salty, the meat tender. Worth remembering.");
        map.put("Tojás gombával összesütve: egyszerű, mégis ünnepi íz ezen a szigeten.",
            "Egg fried together with mushroom: simple, yet a festive taste on this island.");
        map.put("Banán, ananász és papaja együtt, tűznél átmelegítve: édesebb, mint nyersen bármelyik.",
            "Banana, pineapple and papaya together, warmed at the fire: sweeter than any of them raw.");
        map.put("Kígyóhús burgonyával: sűrű, fűszeres pörkölt lett belőle, nem is gondolná az ember.",
            "Snake meat with potato: it turned into a thick, spiced stew, who would have thought.");
        map.put("Újra elkészült: ","Made again: ");
        // Rope bridges.
        map.put("Itt nem épülhet híd.","No bridge can be built here.");
        map.put("A kötélhíd már áll: feszes kötél, biztos deszkák.","The rope bridge already stands: taut rope, steady planks.");
        map.put("A hídhoz hiányzik: ","The bridge still needs: ");
        map.put("Átfeszítetted a kötélhidat a szoros fölött. Az út most percek, nem órák.",
            "You stretched the rope bridge across the gorge. The way is minutes now, not hours.");
    }
}
