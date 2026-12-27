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
- Kész: natív felület a játékban (`NativeIsland.java`, `game/NativeIsland.cpp`), teszt-kapcsolóval, csak teszt buildben, Ultrán, Android 10-től. A lap képenként dönt: amit a natív motor még nem tud (kunyhó belseje, másik terület, minijáték, vízi állatok, célzás jelei), azt a régi rajzolja, és még egy másodpercig nála marad (`strange` a `native.js`-ben, `fits` a `viewer.js`-ben).
- Kész: a kiadási folyamat teszt buildnél becsomagolja a motort (`tools/ci.sh`, `tools/game.sh`), és emulátoron elindít vele egy új játékot (`tools/emulator.sh`, képek a `native-engine-pictures` mellékletben).
- Kész: tábortűz, fáklya, lámpás, kijelölő gyűrű.
- Ismert eltérés: a kép sarkai a játékban legfeljebb 8%-kal sötétebbek.
- Kész (test186-tól): csontos testek (Péntek, kecske, szelíd papagáj, teknős; a test185-ben mereven álltak), Péntek tábora és máglyája, lábnyomai, a teknős fészke, barlangszáj, csillogás, építmény elhelyezése, a Crusoe előtt megnyíló kunyhó és sátor. Az áttetsző lapok közös anyaga a `veil.mat`, fajtái a `native.js` `veils` listájában.
- Emulátoron a test185 67 natív képet rajzolt összeomlás nélkül (szoftveres rajzolás, 2 mp/kép).
- test185 telefonon (Vulkan, 60-as ütem): a képek 26–30%-át a régi motor rajzolta egy név nélküli áttetsző lap miatt. Minden ilyen lapnak neve van, a szárazföldiek mind natívak a test186-tól.
- Felbontás: a teljes lépték (1) a kijelző 71%-a soronként, legfeljebb 2,6 millió képpont; a lépcsők 1; 0,88; 0,76; 0,64. A test186-tól akkor próbál finomabbat, ha a mért idő szerint éppen beleférne, és csak a chip lassúsága miatt lép lejjebb. Számítógépes szimulációban egy lépcsővel finomabb, több késés nélkül; telefonon még nincs mérve.
- Hátra: a barlang köveinek rajzolt felülete, a tutaj körüli delfinek, cápa és vízpermet;
- Hátra: a tárgyak, bundák és ruhák rajzolt mintái (`craft`, `coat`, `attire`, Péntek kéregruhája);
- Hátra: mérés telefonon; az új alakok előre, képen kívüli átadása.
- Felhasználói kérés (5. lépcső): az Egyedi grafika „Felbontás” fokozata a natív motorban is hasson. Ma csak a régi rajzolóban állítható.

## Kockázatok

- **A híd ára.** Az adat a WebView-ból jön, egy képpel késhet. Ha az 1. lépcsőben ez akadást okoz, a számítás külön JavaScript-motorba kerül, WebView nélkül.
- **Vulkan.** A felhasználó telefonján a próba OpenGL-lel futott; az okát a proba3 jelentése mondja meg.
- **Csomagméret.** A natív könyvtár 3 MB processzortípusonként, az anyagok kb. 0,5 MB.
- **minSdk.** A játék 26, a próba 29. Az eltérés okát az 1. lépcsőben tisztázni kell; régebbi telefonon marad a mostani rajzoló.
