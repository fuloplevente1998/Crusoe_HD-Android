# A 3D-nézet átvitele natív motorra

Kérés: a játék 3D-nézete menjen át a Filamentre, ha a motorpróba beválik. Cél: 60 FPS akadás nélkül Ultrán, változatlan képpel, mentéssel és szabályokkal.

## Miért éri meg

Ugyanazon az úton, 60-as ütemben, Ultrán: a játékban 41 és 12 akadás (40 ms fölött), a próbában 0 és 1 ([mérés](README.md#állapot)). A próbában nincs játéklogika és felület, ezért ez felső becslés: az 1. lépcső mérése dönt.

## Út

A `art/island` 109 fájl, kb. 18 ezer sor. A telefonon a képenkénti saját munka 4 ms, ebből 2,8 ms a kirajzolás és 0,9 ms a növényválogatás; a tárgyak, állatok, Crusoe és a kamera együtt 1 ms alatt marad.

Ezért **a jelenet számítása marad, a rajzolás megy át**:

1. A meglévő JavaScript kiszámolja a jelenetet, de nem rajzol: nincs WebGL-kép, amelyet a rendszernek a játék ablakába kell illesztenie.
2. Képenként csak a változást adja át: mozgás, új vagy eltűnő tárgy, csontok, alakváltás, fény, kamera. A `tools/gather.js` `scene` és `recorder` része ma is pontosan ezt gyűjti, fájlba.
3. A Filament egy saját felületre rajzol a 2D-s kezelőfelület alá. A növényeket natívan válogatja ki (a próbában gépen 1–2 ms).

A Three.js-es rajzoló megmarad tartaléknak, ha a natív motor egy telefonon nem indul el. A mentés és a `GameEngine` nem változik.

## Lépcsők

| # | Mi kerül át | Kész, ha |
|---|---|---|
| 1 | Élő híd: a sziget nappal, napon és esőben, valódi irányítással, a játékon belül, teszt-kapcsolóval | A telefonon ugyanaz a bejárás natívan és a mostani rajzolóval mérve; a natív kevesebbet akad |
| 2 | Éjszaka, alkony, köd, vihar, lámpa, tűz | Képpárok minden időjárásra és napszakra |
| 3 | Tárgyak, állatok és ruhák apró mintái (`coat`, `craft`, `attire`), építmények, tanya, Péntek, tenger, kenu | Képpárok a tárgyleltárról |
| 4 | Kunyhó, sátor, barlang, minijátékok, elhelyezés, koppintás | Minden helyszín bejárva mindkét rajzolóval |
| 5 | Alacsony, Közepes, Magas, Egyedi fokozat; gyenge telefonok; csomagméret | Fokozatonként mérés; a natív az alap, a régi a tartalék |

Minden lépcső külön teszt APK. Mainre csak a felhasználó szavára kerül.

## 1. lépcső, állás

- Kész: a játék oldala képenként egy adatcsomagot adhat (`art/island/native.js`, `?native` címmel): kamera, fény, test a viselt ruhával, tárgyak és állatok változásai, karikák, lábnyomok, kitisztított mezők. A csomag a `drawIsland` válasza, base64-ben. Kapcsoló nélkül a játék nem használja.
- Kész: a natív mag ugyanazzal a `show` hívással rajzol felvételt és élő csomagot (`Moment`, `Island.h`).
- Kész: a böngészőben futó játék 1320 valódi csomagja számítógépen natívan kirajzolva; két napos, álló képen a tárgyak, a kamera, Crusoe és az árnyék egyezik a felvétellel (a szél és a felhők órája tér el). Újra: `node tools/export.cjs <adatmappa> live 720`, majd `LIVE=<adatmappa>/live.bin host …`.
- Egy csomag séta közben jellemzően 3,6 KB (95%: 7,9 KB). Az első 11 MB, és egy-egy új alak 1 MB-ot is elérhet: ezeket előre, képen kívül kell átadni, különben akadnának. Egyetlen csomag sem veszhet el, mert csak a változást viszi.
- Kész: az éjszaka, az alkony és a köd fényei a natív árnyalókban (a 2. lépcsőből előrehozva, mert a játék színei már délután eltérnek a délitől). Párok: `node tools/export.cjs <mappa> pairs <x,z,irány,óra,időjárás> …`, majd `LIVE=<mappa>/live.bin host …`.
- Kész: natív felület a játékban (`NativeIsland.java`, `game/NativeIsland.cpp`), csak teszt buildben, Android 10-től; ott alapból be van kapcsolva, a Teszt menü kikapcsolja. Ha a jelenetben olyan anyag bukkan fel, amelyet a natív motor nem ismer, azt a képet a régi rajzolja, és még egy másodpercig nála marad (`strange` a `native.js`-ben, `fits` a `viewer.js`-ben). A leltár képein ilyen nincs.
- Kész: a kiadási folyamat teszt buildnél becsomagolja a motort (`tools/ci.sh`, `tools/game.sh`), és emulátoron elindít vele egy új játékot (`tools/emulator.sh`, képek a `native-engine-pictures` mellékletben).
- Kész: tábortűz, fáklya, lámpás, kijelölő gyűrű.
- A kép sarkainak sötétítése a `post.js` végéhez igazítva (`Trial.cpp`): a Filament a színezés előtt sötétít, ezért a nagyon világos felhő a sarokban világosabb maradhat.
- Kész (test186-tól): csontos testek (Péntek, kecske, szelíd papagáj, teknős; a test185-ben mereven álltak), Péntek tábora és máglyája, lábnyomai, a teknős fészke, barlangszáj, csillogás, építmény elhelyezése, a Crusoe előtt megnyíló kunyhó és sátor. Az áttetsző lapok közös anyaga a `veil.mat`, fajtái a `native.js` `veils` listájában.
- Emulátoron a test185 67 natív képet rajzolt összeomlás nélkül (szoftveres rajzolás, 2 mp/kép).
- test185 telefonon (Vulkan, 60-as ütem): a képek 26–30%-át a régi motor rajzolta egy név nélküli áttetsző lap miatt. Minden ilyen lapnak neve van, a szárazföldiek mind natívak a test186-tól.
- Kész (test187-től): a többi terület és a megváltozott fősziget, a kunyhó és a sátor belseje, a minijátékok, a harc, a delfinek és a cápa, a tárgyak, bundák és ruhák rajzolt mintái, mind az öt grafikai fokozat. A fokozat növényzete, látótávja, árnyéka és felbontása a szigettel együtt megy át (`native-land.js`); a fény és az anyagok mindenhol az Ultráéi, tükröződés csak ott van, ahol a fokozat kéri (`forNative` a `quality.js`-ben).
- Felbontás (test188-tól): a fokozat saját mérete Ultrán és Magason a kijelző kb. 71%-a soronként a felhasználó telefonján, ennek 1,125; 1,055; 0,985; 0,915; 0,845-szöröse közt lép (`Pace.h`), tehát 80–60% között, ahogy a felhasználó kérte. Kisebbre vált akkor is, ha a képek több mint huszada túllépi a rá jutó időt. Az Egyedi grafika „Teljes” felbontása (a `graphicsParts` első jegye 3) a kijelző 100%-áig megy, a játékmentést nem érinti.
- Új alakok: a lap a címképernyő, a 2D-nézet vagy egy nyitott ablak mögött előre elkészíti a pályán lévő tárgyakat, és képenként egyet ad át (`prepare` a `native.js`-ben). A saját árnyalóit csak akkor fordítja le, ha mégis neki kell rajzolnia.
- A Teszt menü „Grafikus próba” gombja az új motorral kb. egy perc (test189-től, `Parts.h`): három teljes és három csonkolt kép váltja egymást, és csak a szomszédos képeket veti össze. Külön sor mondja meg, mennyit visz el egy-egy rész, és mennyit nyerne egy másik rajzolási mód (növények két menetben, a régi sorrend, kisebb színmélység, 60%-os méret). A váltogatás villogna, ezért közben takaró van a képen. A test187 és a test188 egymás utáni számai nem vethetők össze: a chip órajele kisebb munkánál és melegen lejjebb megy.
- **A test187 mérése telefonon (sűrű, lombos hely, 768×1664):** teljes kép 24,9 ms, ebből a növények és sziklák 12,4 ms, az élsimítás 1,3 ms; az árnyék, a sarokárnyék, a napsugár, az élesítés, a ragyogás és a víz egyenként mérési hibán belül. 60-as ütemben 40–46, 40-esben 39 FPS. A felhasználó megfigyelése: akkor akad, amikor lomb lóg a kamera elé.
- **Amit ebből a test188 javít, azonos képpel:** az anyagok `unlit` árnyalásúak, mert a Filament saját fényszámítása (egy AMD-chipen a növények képpontjainak 27%-a) olyan eredményt adott, amelyet semmi nem használt; a köd, a felhőárnyék és a pára a leveleken sarkonként számolódik (`far.glsl`); a napsugarak képe egyszer simul, nem minden felületen (`soft.mat`); a lencséhez 1,4 egységnél közelebbi levelek és a majdnem láthatatlan pontok kimaradnak (`plant.mat`). Asztali mérőn a sűrű hely 2238 → 1500 ms, pálmakorona a lencse előtt 3088 → 1862 ms. A régi és az új kép 27 beállításban (terek, napszakok, eső, kunyhó, sátor, tárgyak, minijátékok, Alacsony fokozat) a képpontok legfeljebb 0,15%-ában tér el érezhetően (a lencse előtti pálmánál 0,7%).
- A test189-ben, azonos képpel: a talaj köde is sarkonként számolódik (az AMD-becslésben a talaj 7%-a), tiszta égen nincs felhőszámítás (`ground.mat`, `sky.mat`). **A növények a talaj és az ég előtt rajzolódnak:** a Filament mindent, aminek lyukai vannak, az összes tömör dolog után rajzol, bármi az elsőbbsége, ezért a legdrágább felület a lombok mögött is kiszámolódott; saját csatornát (`setChannel`) kaptak. A kép hat beállításban legfeljebb 0,2%-ban tér el.
- **A levelek két menetben rajzolódnak a test192-től:** előbb az alakjuk, aztán csak a látható részük színe (`plantform` és `plantlook` a `plant.mat`-ból, `Trial::forms`, `plants`). A két menet csak akkor talál egymásra, ha a csúcspontok bitre ugyanoda kerülnek, ezért kell mindkettőbe az `invariant gl_Position`. Az első menetnek színt is kell írnia, különben a szoftveres chip elfelejti, mennyit takar egy levél. Az asztali mérőn ez lassabb, mert az a csúcspontokat is processzoron számolja. Árnyékösszehasonlító mintavevőt a Filament anyagban nem enged.
- **Lapos levelek (test192):** a látható növényképpontok nagy része lapos, mintás levél, és mindegyiknél lefutott a tömör növények kérge és a domborítás is, eldobott vagy nulla eredménnyel. Ezek most külön ágon vannak (`plant.mat`). Az AMD-becslésben egy ilyen képpont kb. 460 helyett 285 számítás. A régi és az új növény képe hét beállításban legfeljebb 0,2%-ban tér el.
- **A test191 Grafikus próbája telefonon** (esős dzsungel, 768×1664, melegedés 1/6): teljes kép 21,0 ms; növények és sziklák 8,3 ms, ebből a színezés 5,0; élsimítás 3,7; élesítés 1,2; árnyéktérkép 1,0; sarokárnyék 1,0; talaj 0,9; napsugár 0,4; ragyogás 0,4; víz 0,1. Két menetben 1,3 ms-mal, a kijelző 60%-án 4,3 ms-mal kevesebb. A „kisebb színmélység” 1,6 ms-a nem új nyereség: a játék eddig is azzal ment, csak a próba váltott a nagyobbra, és az újraindításig úgy hagyta (javítva, a sor kikerült).
- Mennyit dolgozna egy telefonhoz hasonló AMD-chip: a Mesa `radv` fordítója chip nélkül is kiírja az árnyalók lépésszámát (`RADV_FORCE_FAMILY=navi23 RADV_DEBUG=shaderstats`), ha egy kis Vulkan-réteg elnyeli a rajzolást. Ez mutatta meg a fölösleges fényszámítást.
- **A test188 mérése telefonon (indulás: 43,90, 768×1664):** 60-as ütemben 48,7 és 48,6 FPS a kijelzőn (test187: 40–46), a képek 95%-a 33,3 ms-on belül, a chip ideje 16,3 ms a legkisebb, 60%-os méreten; 40-es ütemben 39,8 és 39,9 FPS, a chip 18,5 ms. A Grafikus próbában a teljes kép 19,8, a végén 25,5 ms, tehát a sorai nem vethetők össze.
- **A kezelőfelület (test189).** A test188-ban az egész képernyőt fedő felület másodpercenként 67–94-szer rajzolódott újra 40–49 képhez, és amikor a chip torlódott, a fő szál is megállt: a lap válasza 9 helyett néha 32 ms alatt jött. A játék lépése és a kép kérése most a felület rajzolása nélkül megy (`goOn` a `GameView`-ban, amikor `IslandRenderer.alone()`); a felület akkor rajzolódik, ha a kamera, Crusoe, a kar, egy üzenet vagy egy érintés mozgat rajta valamit (legfeljebb 48/mp, 60-as ütemben 30), különben tízszer másodpercenként.
- **Fekete kép a 3D megnyitásakor** (a test188-ban a telefonon is). Két oka volt: folytatott játéknál a kamera már a helyén áll, ezért a felülnézet az első válasznál eltűnt, akármit mondott a motor (`veil` az `IslandRenderer`-ben); és a motor akkor is rajzoltnak mond egy képet, amikor a chip még dolgozik rajta (a `packet` most 2-t ad, ha a chip már két képet be is fejezett). A test189-től a felülnézet addig marad, aztán pár kép alatt áttűnik. Az emulátoros próba az induló másodperceket képről képre nézi (`tools/opening.py`). A test189 emulátoron (futás 52116432544) új játékkal mind a 36 induló képen világos: címképernyő, felülnézet, áttűnés, 3D. A telefonon is megszűnt a fekete kép (test189).
- **A test189 hibája:** a Grafikus próba 48%-nál bezárta a játékot. Ami csak később kell (a próba két anyaga, a kunyhó és a sátor belseje), azt a motor egy indulás után már érvénytelen mutatóval töltötte volna be, tehát a test187–189-ben az első belépés is hibázhatott. Javítva a test190-ben (`Link::assets` a `NativeIsland.cpp`-ben), és az emulátoros próba ezután végigfuttatja a Grafikus próbát, majd bemegy a kunyhóba és a sátorba (`tools/emulator.sh`, a QA-build „Teszt: Kunyhó” és „Teszt: Sátor” gombja).
- **A test189 mérése telefonon** (Bejárás, 43,90, Ultra, 768×1664, melegedés 0→2/6; zárójelben a test188): 60-as ütem 57,7 és 56,8 FPS a kijelzőn (48,7 / 48,6), 40 ms feletti akadás 11 és 8 (52 / 64), grafikus chip 13,7 és 14,8 ms, 95%: 20–21 ms, 60–61%-os felbontáson; 40-es ütem 39,8 és 39,9 FPS, akadás 2 és 1 (10 / 5). A kezelőfelület 10-szer rajzolódik másodpercenként (67–94). A leghosszabb kihagyás 125 ms, 55,113 környékén.
- **Sárga folt a talpa alatt** (test189, viharos éjszaka): a talpárnyék és a lábnyomok állandó színnel rajzolódtak, így éjjel és nedves, sötét talajon világítottak, a régi motorban is. A test191-től a talaj fényét követik (`daylight.js` `ground`, `footprints.js` `shine`, `print.mat` `light`), az árnyék csak sötétít.
- A test190 emulátoron (futás 52119805380): a Grafikus próba összeomlás nélkül végigfut, az induló képek világosak. A kunyhóba a próbaszkript nem jutott be, mert az eredmény ablakát a Vissza gomb szándékosan nem zárja; a test191-től a „Close” gombot nyomja.
- **Akadozás forró telefonon** (test189, 90 mp mérés közvetlenül a Bejárás után, fekvő mód, esős part, melegedés 3/6, hőterhelés 1,01): 34,6 FPS, p95 70 ms, a grafikus chip 23,2 ms ugyanakkora képre, amire hidegebben 14. A szoftveres chipen az eső ugyanott csak 3–12%-kal drágább, tehát a lassulás döntően a hőé. A test191-től a `Stamina.java` ilyenkor egyenletes 40-re (szükség esetén 30-ra) vált, és hűlés után visszatér: 4 mp tartós lemaradásnál vagy Android „SEVERE” hőállapotnál lassít, egy perc nyugalom után próbál vissza, sikertelenség után ritkábban. A Bejárás és a Grafikus próba ütemét nem bántja. Mentett állapota nincs.
- **Kevesebb munka ugyanazért a képért** (a test192-be kerül, a felhasználó kérése):
  1. *Álló helyzet:* 4 mp érintés, lépés és fordulás nélkül 30 kép másodpercenként, az első érintésre azonnal a beállított ütem (`GameView.goOn`, `IslandRenderer.calm`). Mérés és próba közben nem. A felbontás ilyenkor nem változik (`packet` `calm`).
  2. *Árnyékok:* a nagy árnyéktérkép 60-nál minden harmadik, 40-nél és 30-nál minden második képnél készül újra (`Settings::every`). Crusoe, és ami közvetlenül mellette mozog, saját 192-es térképet kap ugyanazzal a rácsponttal, minden képnél (`mHisSun`, `shadowOwn`, `common.glsl` `openAt`). Host: a saját térkép a régihez mérve legfeljebb 0,3%, a három képpel régebbi nagy térkép 0,01% eltérés.
  3. *Köztes képek:* megvolt és kikerült. Az oldal 60-as ütemnél csak minden második képet számolta ki, a köztest a motor (`Blend.h`, `f4a0746`); a kép ettől egy ütemmel (17 ms) később látszott, és a felhasználó nem kér késést.
- Hátra: a test191 mérése telefonon: a Grafikus próba, és egy 90 mp-es mérés melegen. A Grafikus próba dönti el, hogy a növények két menetben menjenek-e, és hogy a színezésük vagy az alakjuk a drága; ha a chip bírja, jöhet a 80%-os felső határ emelése.

## Kockázatok

- **A híd ára.** Az adat a WebView-ból jön, egy képpel késhet. Ha az 1. lépcsőben ez akadást okoz, a számítás külön JavaScript-motorba kerül, WebView nélkül.
- **Vulkan.** A felhasználó telefonján a próba OpenGL-lel futott; az okát a proba3 jelentése mondja meg.
- **Csomagméret.** A natív könyvtár 3 MB processzortípusonként, az anyagok kb. 0,5 MB.
- **minSdk.** A játék 26, a próba 29. Az eltérés okát az 1. lépcsőben tisztázni kell; régebbi telefonon marad a mostani rajzoló.
