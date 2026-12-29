package hu.crusoe.standalone;

/**
 * Hungarian player-facing texts for the catalog and the journal.
 *
 * The pinned world.pack still carries the original English descriptions and
 * tutorial texts (its checksum is part of the save identity), so the native
 * game replaces them at load time instead of rewriting the data file. Item
 * names in the pack are already Hungarian and are used unchanged, which keeps
 * one name per item across the map, backpack, recipes and journal.
 */
final class HungarianTexts {
    private HungarianTexts() {}

    static final String[] DESCRIPTIONS = {
        "Ó, ez a gyümölcs nagyon finom.", // 0 Mangó
        "Hogyan törjem fel ezt a kókuszt? Talán egy kővel.", // 1 Kókusz
        "Nicsak, egy kis hal, de azok a szemek!", // 2 Szürke hal
        "Csak egy lapos kő. Még jól jöhet.", // 3 Kő
        "Milyen aranyos kis kecske. Gyere ide, kicsim, gyere ide!", // 4 Vadkecske
        "Most már van egy nagyon hasznos fejszém.", // 5 Fejsze
        "Ez egy lián.", // 6 Lián
        "Vajon mire használhatnám még?", // 7 Száraz fű
        "Tudom, hogy később szükségem lesz erre az ágra.", // 8 Ág
        "Az első házam! Ez önbizalmat ad. Tennem kell bele néhány extrát, hogy kényelmesebb legyen.", // 9 Sátor
        "Na, ezt nevezem lakásfelújításnak!", // 10 Kunyhó
        "Egy újabb jól gyökerező farönk. A fejsze elbánik vele.", // 11 Farönk
        "Egy darab vitorla az Amber Queen roncsából.", // 12 Vitorlavászon
        "Egy kis vasszög. Micsoda szerencse!", // 13 Szög
        "Ezzel a remek horgászbottal a halaknak esélyük sincs.", // 14 Horgászbot
        "Ez egy igazi ágy.", // 15 Egyszemélyes ágy
        "Remek! Most már bármikor rakhatok tüzet.", // 16 Tűzrakóhely
        "Nem igazán tábor, de megteszi.", // 17 Zászló
        "Egy régi hajóroncs… koponyával és keresztbe tett csontokkal!", // 18 Kalózhajóroncs
        "Most, hogy újjáépítettem a hajót, elhagyhatom ezt a szigetet…", // 19 Kalózhajó
        "Ebből az agyagból fazekat készíthetek! De kell hozzá egy fazekaskorong.", // 20 Agyag
        "El kell tüntetnem azt a sziklatömböt az útból. Talán egy hordó puskaporral…", // 21 Sziklatömb
        "A kalózhajóhoz kell. Ha nálad van, a Napló a holnapi időjárást is megmutatja.", // 22 Szextáns
        "A kalózhajóhoz kell. Ha nálad van, a nagy térkép a sátradat, kunyhódat, menedékedet, ládádat és esővízgyűjtődet is jelöli.", // 23 Térkép
        "Nem számít, hol vagy: az érett banán mindig érett banán marad!", // 24 Banán
        "Ez egyszerűen finom!", // 25 Papaja
        "Burgonyának látszik. Meg kell főznöm.", // 26 Burgonya
        "A kedvenc gyümölcsöm!", // 27 Ananász
        "Miért ne, elég ehetőnek látszik.", // 28 Piros bogyó
        "Jó, szívós nyersbőr…", // 29 Nyersbőr
        "Érdekes gomba. Ehetőnek látszik.", // 30 Fehér gomba
        "Hmm, csak egyféleképpen deríthetem ki.", // 31 Piros gomba
        "Elég jó íze van…", // 32 Krémszínű gomba
        "Ismerem ezt a gombát… jó főzéshez.", // 33 Narancssárga gomba
        "Gép mindenféle szőnyeg készítéséhez.", // 34 Szövőkeret
        "Biztosan tudom valamire használni.", // 35 Fagyökér
        "Sok minden készítéséhez jó lesz.", // 36 Bot
        "Hihetetlenül hasznos.", // 37 Deszka
        "Mire használhatnám? Talán ha lenne egy bozótvágóm…", // 38 Bambusz
        "Puha anyag, tökéletes ágynak!", // 39 Moha
        "Ízletes hal.", // 40 Barna hal
        "Egy rák… milyen furcsa, vicces teremtmény.", // 41 Rák
        "Ez ijesztő.", // 42 Aligátor
        "Olyan szép… mégis vad és veszélyes.", // 43 Jaguár
        "Nicsak, olyan, mint egy disznóféle.", // 44 Pekari
        "Néhány nyílvesszővel vadászni mehetek.", // 45 Nyílvessző
        "Hé, kit szurkálsz azokkal a tüskékkel!", // 46 Tarajos sül
        "Azok a teknősök biztosan nagyon öregek.", // 47 Teknős
        "Brrr, én innen elmegyek!", // 48 Zöld kígyó
        "Hűha, az az óriáskígyó hatalmas… a szeme szinte hipnotikus!", // 49 Óriáskígyó
        "Húsz adag vizet tárol. Esőben ide folyik, ami a szigeten álló, teli esővízgyűjtőből kicsordul. Tömlőt is tölthetsz belőle.", // 50 Hordó
        "Milyen aranyos kis papagáj. Mondj valamit!", // 51 Zöld papagáj
        "Biztosan jobban horgászik nálam.", // 52 Sirály
        "Szép madár vagy, de ne edd meg az összes halamat, hallod!", // 53 Pelikán
        "Egy nagy vitorla.", // 54 Nagy vitorla
        "Segítség!!! Egy cápa!!!", // 55 Cápa
        "Kóstoljuk meg!", // 56 Kék hal
        "Furcsa hal. Még sosem láttam ilyet!", // 57 Sárga hal
        "Hmm, furcsán néz ki. Remélem, nem mérgező.", // 58 Gömbhal
        "Lehet, hogy kicsi hal, de hogy bűzlik!", // 59 Aranyhal
        "Szőnyeg a házamba. Bent a kunyhóban lerakva otthonosabb lesz, és lassabban fáradsz.", // 60 Szőnyeg
        "Hé! Gyere ide, zöld szörnyeteg!", // 61 Zöld leguán
        "Micsoda pompás madár!", // 62 Tukán
        "Elegáns madár…", // 63 Vörös íbisz
        "Talán ha megsütném a kagylót a tűz felett.", // 64 Spirálcsiga
        "Meg kell próbálnom megenni… a főzés segítene.", // 65 Tengeri csiga
        "Ezek a finom osztrigák sok energiát adnak, de kés kell a felnyitásukhoz.", // 66 Osztriga
        "Hé, ezt megehetem! De előbb meg kell főznöm.", // 67 Kagyló
        "Furcsa kagyló. Megpróbálhatnám megfőzni.", // 68 Kürtcsiga
        "Szép szőrme…", // 69 Szőrme
        "Meg kellene főznöm a tűz felett.", // 70 Tengeri csigaház
        "Ah, finom lesz, ha megfőzöm fazékban a tűz felett.", // 71 Feketekagyló
        "Szép adag. Könnyű lesz megfőzni.", // 72 Fésűkagyló
        "Mint szinte mindent, ezt is valószínűleg megfőzhetem.", // 73 Tengeri csillag
        "Ehető? A tűz felett kell megfőznöm, hogy kiderüljön.", // 74 Tengeri sün
        "Gyorsan elveszem, mielőtt a szülei meglátnak.", // 75 Tojás
        "Jó, régi és rozsdás! Ez az én késem. A hajómról származik.", // 76 Kés
        "Remek! Egy kalapács! Ez felbecsülhetetlen a készítéshez.", // 77 Kalapács
        "Ezzel bármilyen fát elvághatok!", // 78 Fűrész
        "A kalózhajóhoz kell. Ha nálad van, a kikötött tutajod mellett mindig gazdag a horgászhely.", // 79 Horgony
        "A kalózhajóhoz kell. Ha nálad van, a kis térkép széle mutatja, merre van a legközelebbi táborod.", // 80 Iránytű
        "Íjásznak és ügyes vadásznak érzem magam ezzel az íjjal!", // 81 Íj
        "Tűzrakóhely mellé való. Amit ott a nyárson sütsz és helyben megeszel, negyedével laktatóbb.", // 82 Nyárs
        "Ez a háló nagyon hasznos lesz apró halak fogásához.", // 83 Háló
        "Egy kis tutaj, amit biztosan kalózok hagytak itt. Talán átkelhetek a mocsarakon, ha megjavítom.", // 84 Törött tutaj
        "Nagy, kényelmes ágy. Mellette a hosszú pihenés csak 1 perc. A kunyhóba is beviheted.", // 85 Kétszemélyes ágy
        "Ah, egy tű! Ezzel ruhát készíthetek.", // 86 Tű
        "Gyógytea főzéséhez kell. Tűzrakóhely mellett a benne főtt, ott megevett étel +5 vizet is ad.", // 87 Fazék
        "Ezzel fazekat készíthetek.", // 88 Fazekaskorong
        "Ez tökéletes lesz deszkák készítéséhez.", // 89 Gyalú
        "Fúj! De szükségem van erre a gilisztára a horgászathoz.", // 90 Giliszta
        "Készítettem egy kötelet.", // 91 Kötél
        "Ez az! Egy hordó igazi puskapor! Biztosan kalózok hagyták itt!", // 92 Puskapor
        "El kell tüntetnem azt a nagy rönköt az útból. Egy fűrész szépen elbánik vele.", // 93 Óriásrönk
        "Most, hogy megjavítottam, itt az ideje egy napnak a mangrovemocsarakban.", // 94 Tutaj
        "Használaton kívüli eredeti helykitöltő.", // 95 Helykitöltő
        "A tökéletes szerszám a bambusz vágásához.", // 96 Bozótvágó
        "Használhatom ezt a régi ollót szövet vágásához?", // 97 Olló
        "Egy gyapotvirág! Most pamutfonalat készíthetek.", // 98 Gyapot
        "Könnyű póló a szigeti hőség ellen.", // 99 Póló
        "Kalózkabát, talán a roncs egykori legénységéé volt.", // 100 Kalózkabát
        "Meleg gyapjúkabát a hűvös éjszakákra.", // 101 Gyapjúkabát
        "Szívós bőrkabát, a vadonban is véd.", // 102 Bőrkabát
        "Pamutnadrág, könnyű és kényelmes.", // 103 Pamutnadrág
        "Egyszerű ágyékkötő, jobb a semminél.", // 104 Ágyékkötő
        "Meleg szőrmenadrág.", // 105 Szőrmenadrág
        "Gyapjúnadrág a hidegebb napokra.", // 106 Gyapjúnadrág
        "Bőrcipő, megvédi a lábamat a kövektől.", // 107 Bőrcipő
        "Könnyű pamutcipő.", // 108 Pamutcipő
        "Szalma lábbeli, a parton is jó szolgálatot tesz.", // 109 Szalma lábbeli
        "Meleg szőrmecipő.", // 110 Szőrmecipő
        "Bőrsapka az eső ellen.", // 111 Bőrsapka
        "Egyszerű kalap, árnyékot ad a fejemnek.", // 112 Kalap
        "Szalmakalap a tűző nap ellen.", // 113 Szalmakalap
        "Meleg szőrmesapka.", // 114 Szőrmesapka
        "Gyapjúfonal, nagyon hasznos…", // 115 Gyapjúfonal
        "Pamutfonal szövet készítéséhez.", // 116 Pamutfonal
        "Végre! A szövet készítése gyerekjáték volt.", // 117 Szövőszék
        "Ebből a szövetből érdekes ruhákat készíthetek.", // 118 Szövet
        "Ebből a gyapjúból fonalat készíthetek.", // 119 Gyapjú
    };

    /**
     * The 13 tutorial entries, in world.pack order. The instructions name the
     * native touch controls (action buttons, joystick) instead of the
     * original keypad and stylus wording.
     */
    static final String[] EVENT_TEXTS = {
        "Hol vagyok? Hol van a hajóm, az Amber Queen? Úgy tűnik, a sors erre az ismeretlen, isten háta mögötti szigetre vetett, és magamra maradtam… A feladás nem lehetőség. Túl kell élnem!",
        "A roncsokkal borított parton sétálva emlékek villannak fel arról a borzalmas éjszakáról. Hajónkat elkapta egy heves vihar, és az Amber Queent a veszélyes sziklákra sodorta…",
        "Hé, mi az a tárgy ott a földön?\nÁllj a tárgy elé, és a helyzetfüggő gombbal nézd meg a lehetséges műveleteket.",
        "Ha elég tárgyat találok, talán felbecsülhetetlen szerszámokat készíthetek.\nNyisd meg a Készítést, és válaszd ki a receptet.",
        "Ha elfáradok, aludnom kell, különben meghalok a kimerültségtől.\nA táborodnál a Pihenés gombbal pihenhetsz.",
        "Ezeknek a pálmafáknak a tetején kókuszok vannak. Talán le tudok dobni néhányat.\nÁllj a kókuszos pálma elé, és válaszd a Kókusz gombot. Húzd lefelé a nagy gombot, mint egy csúzlit: a pontsor mutatja, hová repül a kő. Engedd el, és már száll is. Egy kő egy kókuszt ver le. Minden dobás egy követ visz el, és annyi kókuszt kapsz, amennyi leesik.",
        "Rengeteg hal van errefelé. Bárcsak készíthetnék egy hálót…\nHa van hálód és burgonyád csaléteknek, állj a sekély víz elé, és válaszd a Hálózás gombot. Tartsd nyomva a gombot, húzd az ujjad a halak felé, és engedd el, amikor a háló kinyílt.",
        "A távolabbi halakhoz horgászbotot kell készítened…\nHa van horgászbotod és gilisztád, állj a mély víz elé, és válaszd a Horgászat gombot. Várd meg, amíg az úszó elmerül, és nyomd meg a gombot. Tartva húzod be a halat, de lazíts, mielőtt a zsinór elszakad.",
        "Hmm, sok állat van errefelé… Bárcsak lenne íjam!\nHa van íjad és nyílvessződ, tartsd nyomva a Vadászat gombot, és engedd el, amikor a kör összeszűkült az állaton. A közelről támadó állatot egy szerszám ütése is elűzi.",
        "Szegény Amber Queen… ez a zászló minden, ami megmaradt belőle. A táboromra tűzöm, és emlékére Amber Queennek nevezem el a tábort.\nÁllj a tábor elé, és a Készítésben építsd tovább.",
        "A hajótörésben minden ruhámat elvesztettem. Készítenem kell újakat.\nNyisd meg a Tarisznyát, és a ruhadarab adatlapján válaszd a Felveszem gombot.",
        "Össze kellene gyűjtenem a roncs megmaradt tárgyait, és készleteket felhalmoznom, ha túl akarok élni ezen a szigeten.",
        "Úgy tűnik, az árapály erősen hat erre a szigetre. A javamra kell fordítanom, hogy új részeket fedezzek fel és érjek el. Jobb, ha figyelem az időt, hogy tudjam, mikor van apály.\nAz Uszadék-öböl térképén és a játékóra mellett látod a következő árapályváltást.",
    };
}
