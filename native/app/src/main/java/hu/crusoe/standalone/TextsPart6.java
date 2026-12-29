package hu.crusoe.standalone;

import java.util.Map;

/** Saving to Google Drive, and Friday. */
final class TextsPart6 {
    private TextsPart6() {}

    static void register(Map<String,String> map) {
        map.put("A mentés nem sikerült","The save did not go through");
        map.put("A mentés sikerült","Saved");
        map.put("Nincs bekapcsolva","Not switched on");
        map.put("Bejelentkezve","Signed in");
        map.put("A Drive nem érhető el","Drive is unavailable");
        map.put("A Drive-mentést nem kapcsoltad be. A játékod továbbra is a telefonon van.",
            "You did not switch on saving to Drive. Your game is still on the phone.");
        map.put("Még nincs feltölteni való mentés. Az első alvás után magától felkerül a Drive-ra.",
            "There is no save to upload yet. It goes to Drive by itself after your first sleep.");
        map.put("Mentés feltöltése a Drive-ra…","Uploading the save to Drive…");
        map.put("A játékod a Google Drive-on van. Feltöltve: ","Your game is on Google Drive. Uploaded: ");
        map.put("Innentől minden alvás után magától frissül.","From now on it updates by itself after every sleep.");
        map.put("Korábbi mentések megnyitása","Open earlier saves");
        map.put("Nincs internetkapcsolat, vagy a Google most nem válaszol. A játékod a telefonon megvan, próbáld újra később.",
            "There is no internet connection, or Google is not answering. Your game is safe on the phone; try again later.");
        map.put("A Google nem engedélyezte a bejelentkezést.","Google did not allow the sign-in.");
        map.put("Hibakód: ","Error code: ");
        map.put("Ez másik Google-fiók, mint amelyikhez a mentés tartozik. Válaszd az eredetit, vagy előbb válaszd le a fiókot.",
            "This is not the Google account the save belongs to. Choose the original one, or unlink the account first.");
        map.put("A játék Google-projektjében nincs bekapcsolva a Google Drive API.",
            "The Google Drive API is not switched on in the game's Google project.");
        map.put("Megtelt a Google-tárhelyed.","Your Google storage is full.");
        map.put("A Google Drive most nem fogadta a kérést. Próbáld újra később.",
            "Google Drive did not accept the request. Try again later.");
        map.put("A mentést nem sikerült feldolgozni. A telefonon lévő játékod nem változott.",
            "The save could not be processed. The game on your phone has not changed.");
        map.put("A játék nem kapott engedélyt a Drive-hoz. Próbáld újra, és a Google ablakában pipáld be a Google Drive melletti négyzetet is.",
            "The game was not given access to Drive. Try again and also tick the box next to Google Drive in Google's window.");
        map.put("A Google nem ismeri fel a játéknak ezt a telepítését, ezért nem enged belépni. Ezt a fejlesztő tudja beállítani, a te fiókoddal nincs gond.",
            "Google does not recognise this installation of the game, so it does not let you in. The developer has to set this up; your account is fine.");
        map.put("A bejelentkezés félbeszakadt, ezért mentés nem készült. Ha kiválasztottad a fiókodat, és utána záródott be az ablak, akkor a Google utasította el a játékot, nem te hibáztál.",
            "The sign-in was interrupted, so nothing was saved. If you chose your account and the window closed after that, Google turned the game away; you did nothing wrong.");
        map.put("Idegen lábnyomok látszanak a parton","Strange footprints on the shore");
        map.put("Áll valaki a tűz fényének szélén. Nem fut el, csak figyel.",
            "Someone is standing at the edge of the firelight. They do not run; they only watch.");
        map.put("Lábnyomok","Footprints");
        map.put("Idegen tűzhely","A stranger's hearth");
        map.put("Megszólítás","Speak");
        map.put("Közös máglya","The great fire");
        map.put("Péntek","Friday");
        map.put("Itt nincs mit megnézni.","There is nothing to look at here.");
        map.put("Mezítlábas nyom, és nem a tiéd. Valaki más is él a szigeten! A nyomok a szárazföld felé tartanak",
            "A bare footprint, and it is not yours. Someone else lives on the island! The tracks lead inland");
        map.put("Nincs nálad ennivaló, amit itt hagyhatnál.","You have no food with you to leave here.");
        map.put("Ott hagytad az ételt egy levélen. Aki itt tüzel, érteni fogja: barátként jöttél.",
            "You left the food on a leaf. Whoever lights this fire will understand: you came as a friend.");
        map.put("Nincs itt senki.","There is nobody here.");
        map.put("Már nem vagy egyedül. Péntek a saját táborában vár, nézd meg nappal is.",
            "You are no longer alone. Friday is waiting at his own camp; visit him by day too.");
        map.put("Lépj egy kicsit arrébb, ide kerül a kunyhó.","Step aside a little, the hut goes here.");
        map.put("Együtt húztátok fel a kunyhót. Péntek mától szívesen segít neked is.",
            "You put up the hut together. From today Friday is glad to help you too.");
        map.put("Két hal kell a közös vacsorához.","The meal for two takes two fish.");
        map.put("Megsütöttétek a halat, és jóllaktatok. Péntek terve: gyújtsatok a parton akkora tüzet, amit a tengerről is látni.",
            "You fried the fish and ate your fill. Friday has a plan: a fire on the shore, big enough to be seen from the sea.");
        map.put("Itt nincs mit meggyújtani.","There is nothing to light here.");
        map.put("Gyere vissza sötétedés után, a tűz fénye akkor látszik messzire.",
            "Come back after dark; that is when the fire can be seen from afar.");
        map.put("Lépj egy kicsit arrébb, ide kerül a máglya.","Step aside a little, the fire goes here.");
        map.put("Ég a közös máglya, a fénye messze a tenger fölött is látszik. Már nem egyedül vártok.",
            "The great fire is burning, and its light reaches far across the sea. You no longer wait alone.");
        map.put("Péntek már dolgozik valamin. Holnap nézz vissza hozzá.",
            "Friday is already working on something. Look in on him tomorrow.");
        map.put("Nincs még veteményesed.","You do not have a garden yet.");
        map.put("Péntek hajnalig megöntözi a veteményesedet.","Friday will water your garden before dawn.");
        map.put("Péntek bólint, és nekilát. Holnap nézz vissza hozzá.",
            "Friday nods and sets to work. Look in on him tomorrow.");
        map.put("Péntek még dolgozik rajta.","Friday is still working on it.");
        map.put("Ennyi nem fér a tarisznyádba.","Your bag cannot hold that much.");
        map.put("Halászat","Fishing");
        map.put("Gyümölcsszedés","Picking fruit");
        map.put("Veteményes öntözése","Watering the garden");
        map.put("Péntek a csillagokat mutatja. Mindegyiknek van neve az ő nyelvén is, és most már kettőt te is tudsz.",
            "Friday points at the stars. Each has a name in his language as well, and now you know two of them.");
        map.put("Péntek azt meséli kézzel-lábbal, hogyan sodorta ide a vihar a csónakját. Pontosan tudod, milyen érzés.",
            "With his hands Friday tells how the storm drove his canoe here. You know exactly how that feels.");
        map.put("Péntek nevetve javítja a halászcsomódat. Az övé tényleg jobb.",
            "Friday laughs and corrects your fishing knot. His really is better.");
        map.put("Megtanítottad Pénteknek a sakkot kagylókkal. Harmadszorra már ő nyert.",
            "You taught Friday chess with shells. He won the third game.");
        map.put("Mezítlábas nyomok a homokban. Melléjük állsz: az övé keskenyebb a tiédnél. Friss lehet, a víz még nem mosta el.",
            "Bare footprints in the sand. You stand beside them: they are narrower than yours. They must be fresh, the water has not washed them away.");
        map.put("A nyomok követése","Follow the tracks");
        map.put("Kihűlt tűz, gondosan körberakva kövekkel. Nem te raktad. Aki itt él, fél tőled, vagy óvatos. Talán egy kis ennivaló többet mond minden szónál.",
            "A cold fire, carefully ringed with stones. You did not make it. Whoever lives here is afraid of you, or careful. Perhaps a little food says more than any word.");
        map.put("Étel hagyása","Leave food");
        map.put("A tűz fényénél","By the light of the fire");
        map.put("Előlép a fénybe, és leteszi eléd a levelet, amin az ételt hagytad. Üres. Mosolyog.",
            "He steps into the light and lays down the leaf on which you left the food. It is empty. He smiles.");
        map.put("Magára mutat, és kimondja a nevét. Háromszor próbálod utána, háromszor nevet. Végül a rovásfádra böksz: ma péntek van. Bólint. Itt, a szigeten Péntek lesz, te pedig neki Robin.",
            "He points at himself and says his name. Three times you try to repeat it, three times he laughs. In the end you tap your tally stick: today is Friday. He nods. Here on the island he will be Friday, and to him you will be Robin.");
        map.put("Hellyel kínálod a tűznél","Offer him a seat by the fire");
        map.put("Péntek egy ágakból kirakott rajzot mutat a homokban: egy kunyhó. Rád néz, azután a két kezére. Egyedül nehéz, ketten egy délután.",
            "Friday shows you a picture laid out in twigs: a hut. He looks at you, then at his two hands. Hard for one, an afternoon for two.");
        map.put("Kunyhó építése együtt","Build the hut together");
        map.put("Péntek szárított levelekbe csomagolt sót vesz elő. Hal kellene hozzá, és ma este ünnepi vacsora lesz.",
            "Friday brings out salt wrapped in dry leaves. With some fish there will be a feast tonight.");
        map.put("Péntek terve egyszerű: a parton, ahol először láttad a nyomait, sötétedés után nagy tüzet raktok. Ha jár arra hajó, látni fogja.",
            "Friday's plan is simple: on the shore where you first saw his tracks, you light a great fire after dark. If a ship passes, it will see it.");
        map.put("Hal a vacsorához","Fish for the meal");
        map.put("Közös vacsora","Eat together");
        map.put("A máglya helye","Place of the fire");
        map.put("Segítség","Help");
        map.put("Péntek elkészült a munkával, és elosztja veled, amit hozott.",
            "Friday has finished the work and shares with you what he brought.");
        map.put("Köszönöm, elfogadom","Thank you, I accept");
        map.put("Péntek munkája","Friday's work");
        map.put("Holnap nézz vissza hozzá.","Look in on him tomorrow.");
        map.put("Naponta egy dologban segít. Mi legyen ma?","He helps with one thing a day. What shall it be today?");
        map.put("Péntek már vár. Egymás kezébe adjátok az ágakat, és a máglya magasabb lesz nálatok. A fáklyát együtt fogjátok.",
            "Friday is waiting. You pass the branches from hand to hand until the pile is taller than you are. You hold the torch together.");
        map.put("Itt láttad meg először a nyomait. Sötétedés után Péntek is itt lesz, a tűz fénye akkor látszik messzire.",
            "This is where you first saw his tracks. After dark Friday will be here too; that is when the fire can be seen from afar.");
        map.put("Máglya meggyújtása","Light the fire");
        map.put("Idegen a szigeten","A stranger on the island");
        map.put("Idegen lábnyomok a parton. Nézd meg őket közelről.",
            "Strange footprints on the shore. Look at them closely.");
        map.put("A nyomok a szárazföld felé tartanak. Vigyél magaddal ennivalót.",
            "The tracks lead inland. Take some food with you.");
        map.put("Ételt hagytál a tűzhelynél. Holnap estétől ülj a saját tábortüzedhez, és várj.",
            "You left food at the hearth. From tomorrow evening sit by your own campfire and wait.");
        map.put("Péntek kunyhót szeretne. Vigyél neki 6 ágat, 4 bambuszt és 2 kötelet.",
            "Friday would like a hut. Take him 6 branches, 4 bamboo and 2 ropes.");
        map.put("Péntek közös vacsorára hív. Vigyél két halat.","Friday invites you to a meal. Take two fish.");
        map.put("Sötétedés után gyújtsatok máglyát a parton. 10 ág és 4 száraz fű kell hozzá.",
            "Light the great fire on the shore after dark. It takes 10 branches and 4 dry grass.");
        map.put("Barátok vagytok. Naponta egy dologban segít, és mindig van egy története.",
            "You are friends. He helps with one thing a day, and he always has a story.");
        map.put("Péntek elkészült a mai munkával, várja, hogy benézz hozzá.",
            "Friday has finished his work and is waiting for you to look in.");
        map.put("Péntek tábora","Friday's camp");
        map.put("Merre","Which way");
        map.put("Péntek is a fedélzeten van. Ketten indultok haza.",
            "Friday is aboard as well. The two of you set out for home.");
        map.put("Mérés","Measurement");
        map.put("3D grafika","3D graphics");
        map.put("Egyedi","Custom");
        map.put("Egyedi grafika","Custom graphics");
        map.put("Magadnak állítod össze. A legtöbbet a felbontás, a növényzet és a fények számítanak. A teljes felbontás erős telefonra való.","You put it together yourself. Resolution, plants and lights matter most. Full resolution is for strong phones.");
        map.put("Felbontás","Resolution");
        map.put("Fények és víz","Lights, water");
        map.put("Árnyékok","Shadows");
        map.put("Növényzet","Plants");
        map.put("Látótávolság","View range");
        map.put("Kidolgozás","Detail");
        map.put("Egyszerű","Simple");
        map.put("Szép","Fine");
        map.put("Kicsi","Low");
        map.put("Nagy","High");
        map.put("Teljes","Full");
        map.put("Ritka","Sparse");
        map.put("Dús","Lush");
        map.put("Közeli","Near");
        map.put("Távoli","Far");
        map.put("Indítsd el, és játssz 90 másodpercig ott, ahol akadni szokott. Az eredmény magától megjelenik, másold ki és küldd el.",
            "Start it and play for 90 seconds where it usually stutters. The result appears by itself: copy it and send it.");
        map.put("FPS-mérés fut. Játssz úgy, ahogy akadni szokott, 90 másodperc múlva jön az eredmény.",
            "Measuring FPS. Play the way it usually stutters, the result comes in 90 seconds.");
        map.put("Teszt: Időjárás magától változzon","Test: Let the weather change by itself");
        map.put("Teszt: Legyen napsütés","Test: Make it sunny");
        map.put("Teszt: Legyen eső","Test: Make it rain");
        map.put("Az időjárás újra magától változik.","The weather changes by itself again.");
        map.put("Így marad az idő, amíg vissza nem állítod.","The weather stays like this until you change it back.");
        map.put("Teszt: Grafikus próba","Test: Graphics trial");
        map.put("Grafikus próba","Graphics trial");
        map.put("FPS-mérés eredménye","FPS measurement result");
        map.put("Eredmény másolása","Copy the result");
        map.put("Sok itt a rajzolnivaló: a kép egyenletesen, kevesebb FPS-sel megy. Utána visszaáll.","A lot to draw here: the picture runs evenly at fewer FPS. It goes back afterwards.");
        map.put("Futás","Run");
        map.put("Auto: ha a telefon nem bírja, egyenletesen kevesebbel megy. Szám: mindig annyi.","Auto: fewer pictures, evenly, if the phone cannot keep up. A number: always that many.");
        map.put("Melegszik a telefon: a kép egyenletesen, kevesebb FPS-sel megy. Ha lehűl, visszaáll.","The phone is getting warm: the picture runs evenly at fewer FPS. It goes back once it has cooled.");
        map.put("Teszt: Kunyhó","Test: Hut");
        map.put("Teszt: Sátor","Test: Tent");
        map.put("Teszt: Barlang","Test: Cave");
        map.put("Teszt: Bejárás magától (2,5 perc)","Test: Walk by itself (2.5 min)");
        map.put("Teszt: Bejárás leállítása","Test: Stop the walk");
        map.put("Teszt: Új 3D-motor bekapcsolása","Test: Turn the new 3D engine on");
        map.put("Teszt: Új 3D-motor kikapcsolása","Test: Turn the new 3D engine off");
        map.put("A régi 3D-motor rajzol.","The old 3D engine draws.");
        map.put("Az új 3D-motor rajzol.","The new 3D engine draws.");
        map.put("Az új 3D-motor ezen a telefonon nem indult el, marad a mostani.","The new 3D engine did not start on this phone, the present one stays.");
        map.put("Grafikus próba, kb. egy perc. Tedd le a telefont.","Graphics trial, about a minute. Put the phone down.");
        map.put("Bejárás leállítva.","The walk has been stopped.");
        map.put("A bejárás 3D nézetben, a szabadban indítható.","The walk starts in the 3D view, outdoors.");
        map.put("Innen nincs hová sétálni. Állj nyíltabb helyre.","There is nowhere to walk from here. Stand in a more open place.");
        map.put("Bejárás, kb. 2,5 perc, a sűrű növényzetben. Tedd le a telefont, magától sétál, a játék addig áll.","A walk of about two and a half minutes, in the dense growth. Put the phone down, he walks by himself and the game waits.");
        map.put("A grafikus próba 3D nézetben indítható.","The graphics trial starts in the 3D view.");
        map.put("Grafikus próba, kb. másfél perc. Tedd le a telefont, a kamera magától körbefordul.","Graphics trial, about a minute and a half. Put the phone down, the camera turns around by itself.");
        map.put("Egymásra rakott kövek: valaki elrejtett itt valamit.","Piled stones: someone hid something here.");
        map.put("A kövek alatt egy olajos bőrtok lapul. Egy másik térkép darabja van benne!","Under the stones lies an oiled leather case. A piece of another map is in it!");
        map.put("A beomlott járat mögött, ahová a víz már nem ér el, egy olajos bőrtok lapul: egy másik térkép darabja!","Behind the collapsed passage, where the water no longer reaches, lies an oiled leather case: a piece of another map!");
        map.put("Új térképdarab: ","New map piece: ");
        map.put("Összeállt a második kincsestérkép! A kereszt mutatja, hol áss.","The second treasure map is complete! The cross shows where to dig.");
        map.put("A második kincs","The second treasure");
        map.put("A homok alatt egy másik vasalt láda koppan. Régi érmék és egy hajóra való felszerelés van benne!","Under the sand another iron-bound chest knocks. Old coins and a ship's worth of gear are in it!");
        map.put("Megtaláltad a második kincset!","You found the second treasure!");
    }
}
