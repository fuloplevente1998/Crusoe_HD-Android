package hu.crusoe.standalone;

import java.util.Map;

/** English of what the things at the camp are good for: water, food, clothes, the torch and the ship's instruments. */
final class TextsPart8 {
    private TextsPart8() {}

    static void register(Map<String,String> map) {
        // What the newer things say of themselves has its English beside it.
        for (ExpansionCatalog.ItemDef item : ExpansionCatalog.ITEMS) map.putIfAbsent(item.descHu(), item.descEn());
        map.put(ExpansionCatalog.TORCH_ITEM.descHu(),ExpansionCatalog.TORCH_ITEM.descEn());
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
        map.put("Kialudt a fáklyád. Van még a tarisznyádban: a Fáklya gombbal meggyújthatod a következőt.",
            "Your torch has gone out. There is another in your bag: light it with the Torch button.");
        map.put("Kialudt a fáklyád. Egy ágból és egy száraz fűből bárhol készíthetsz másikat.",
            "Your torch has gone out. You can make another anywhere from a branch and some dry grass.");
        map.put("Fáklyához egy ág és egy száraz fű kell.",
            "A torch needs a branch and some dry grass.");
        map.put("Koromsötét van odabent. Lámpás vagy égő fáklya kell. Fáklyát bárhol készíthetsz egy ágból és egy száraz fűből.",
            "It is pitch dark inside. You need a lantern or a burning torch. You can make a torch anywhere from a branch and some dry grass.");
        map.put("Meggyújtom",
            "Light it");
        map.put("Most is van égő vagy eloltott fáklyád. A következőt akkor gyújthatod meg, ha az már majdnem leégett.",
            "You still have a torch burning or put out. You can light the next one when it has almost burned down.");
        map.put("A papagáj","The parrot");
        map.put("A tűz pattog, és eszedbe jut a kikötő, ahonnan elindultál. Apád azt mondta, a tenger mindenkinek mesél. Most te mesélsz neki.",
            "The fire crackles, and you think of the harbour you set out from. Your father said the sea tells everyone a story. Now you tell it one.");
        map.put("Megszámolod a szikrákat, ahogy fölszállnak. Száznál feladod. Annyi csillag van fölötted, hogy egyik se hiányzik senkinek.",
            "You count the sparks as they rise. At a hundred you give up. There are so many stars above you that nobody would miss one.");
        map.put("Régi matróztörténet jut eszedbe a bálnáról, amelyik hazakísért egy eltévedt hajót. Gyerekként nevettél rajta. Ma este elhiszed.",
            "You remember an old sailor's tale of a whale that led a lost ship home. As a child you laughed at it. Tonight you believe it.");
        map.put("Hangosan mondod el a napodat a tűznek. A tűz jó hallgatóság: sosem vág közbe, és a végén mindig bólint egyet.",
            "You tell the fire about your day, out loud. The fire is a good listener: it never interrupts, and at the end it always nods.");
        map.put("A hajótörés éjszakájára gondolsz. Akkor azt hitted, mindennek vége. Azóta tüzet raksz, tetőt építesz, és holnapra is van terved.",
            "You think of the night of the shipwreck. Back then you thought everything was over. Since then you have made fires, built a roof, and you have plans for tomorrow.");
        map.put("Anyád kenyerének az illata jut eszedbe. A sült hal nem olyan, de a parázs melege igen.",
            "You remember the smell of your mother's bread. Roasted fish is not the same, but the warmth of the embers is.");
        map.put("Kitalálsz egy történetet a barlangok régi lakójáról, aki kincset rejtett el, aztán elfelejtette, hová. Kicsit te is keresed.",
            "You make up a story about someone who once lived in the caves, hid a treasure and then forgot where. In a way you are looking for it too.");
        map.put("Dúdolsz egy hajósdalt. A harmadik versszakot elfelejtetted, hát költesz helyette egy újat, a szigetről.",
            "You hum a sea shanty. You have forgotten the third verse, so you make up a new one, about the island.");
        map.put("Péntek botot vesz a kezébe, és a homokba rajzolja a népe szigeteit. A legkisebbre rámutat, aztán magára. Onnan jött.",
            "Friday takes a stick and draws the islands of his people in the sand. He points at the smallest one, then at himself. That is where he came from.");
        map.put("Elmeséled Pénteknek, milyen a hó. Hosszan néz rád, azután nevetve megrázza a fejét. Ezt az egyet nem hiszi el.",
            "You tell Friday what snow is like. He looks at you for a long time, then shakes his head, laughing. This one thing he does not believe.");
        map.put("Péntek arról a halról mesél, amelyik elvitte a csónakját. A keze egyre nagyobbra nyílik. A végén már akkora volt, mint a kunyhód.",
            "Friday tells of the fish that took his canoe. His hands open wider and wider. By the end it was as big as your hut.");
        map.put("Felváltva mondjátok a csillagok nevét, te a tiédet, ő a magáét. Ugyanaz az ég, kétszer annyi szóval.",
            "You take turns naming the stars, you in your words, he in his. The same sky, with twice as many words.");
        map.put("Péntek énekel, halkan, hogy a tűz is hallja. Egy szavát sem érted, mégis tudod, hogy a hazaútról szól.",
            "Friday sings, softly, so that the fire can hear it too. You do not understand a word, yet you know it is about the way home.");
        map.put("Arról beszélgettek, mit visztek magatokkal, ha egyszer hajó jön. Péntek hosszan gondolkodik. Aztán azt mondja: téged.",
            "You talk about what you would take with you if a ship came one day. Friday thinks for a long time. Then he says: you.");
        map.put("rikolt","screeches");
        map.put("nyugtalan: vihar közeleg.","is restless: a storm is coming.");
        map.put("kecske","goat");
        map.put("nevet adok","give a name");
        map.put("átnevezem","rename");
        map.put("Név","Name");
        map.put("Hogy hívják? Legfeljebb 16 betű. Üresen hagyva nem lesz neve.","What is it called? At most 16 letters. Left empty, it has no name.");
        map.put("Mese a tűznél","A story by the fire");
        map.put("Mese","Story");
        map.put("Holnap este új mese jön.","There will be a new story tomorrow evening.");
        map.put("Kötélhíd","Rope bridge");
        map.put("Viaszt tettél a lámpába és letörölted a lencsét. A torony három éjjelen át világít.","You put wax in the lamp and wiped the lens clean. The tower will shine for three nights.");
        map.put("Ma éjjel már felfedeztél egy csillagképet. A következő tiszta éjszakán keresd a többit.","You have already found a constellation tonight. Look for the others on the next clear night.");
        map.put("A sólepárlóhoz tengervíz kell. Vidd a partra, közvetlenül a víz mellé.","The salt pan needs seawater. Take it to the shore, right beside the water.");
        map.put("A veteményesben most nincs mit trágyázni.","There is nothing to fertilise in the garden now.");
        map.put("Nincs nálad guanó. A barlang mélyén, a földalatti tónál gyűjtheted.","You have no guano. You can gather it deep in the cave, by the underground lake.");
        map.put("Guanót szórtál a veteményesbe. Ami most nő, abból ágyásonként hatot szedhetsz négy helyett.","You spread guano on the garden. What grows now will give six from each bed instead of four.");
        map.put("Trágyázás","Fertilise");
        map.put("trágyázva","fertilised");
        map.put("Keskeny szoros zárja el az utat. Egy kötélhíddal egyenesen átjuthatsz a túloldalra.","A narrow gorge blocks the way. A rope bridge would take you straight across.");
        map.put("A legmélyebb teremben földalatti tó fekszik. A sötét vízben vakhalak úsznak, a fal tövében guanó gyűlik.","An underground lake lies in the deepest chamber. Blind fish swim in the dark water, and guano gathers at the foot of the wall.");
        map.put("Földalatti tó","Underground lake");
        map.put("Kikísérletezett ételek","Dishes you came upon");
        map.put("Ha a tűznél összeillő alapanyagok vannak nálad, a Főzés ablakban kísérletezhetsz velük.","When you have ingredients that go together at a fire, you can experiment with them in the Cooking window.");
        map.put("Kincsestérkép","Treasure map");
        map.put("Második kincsestérkép","Second treasure map");
        map.put("A levél hátoldalán egy másik térkép darabja van. Új térképdarab: ","There is a piece of another map on the back of the letter. New map piece: ");
        map.put("Három darabja van: egy kőrakás alatt, a legkeletibb barlang mélyén az első kincs után, és egy palackban.","It has three pieces: one under a cairn, one deep in the easternmost cave once the first treasure is found, and one in a bottle.");
    }
}
