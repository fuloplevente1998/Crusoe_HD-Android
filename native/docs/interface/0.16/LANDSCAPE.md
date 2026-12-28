# Dombok, kamera, növények és látótáv a 3D nézetben

A változás csak a megjelenítést és az irányítást érinti. A járható mezők, a receptek, a játékszabályok és a mentés formátuma változatlan.

![Fent: homokos domb, sziklafal, liget. Lent: tutaj, éjszaka, híd](landscape.jpg)

## Domborzat

A talaj magassága a mezők fajtájából és a sziklás mezőkből számolódik (`relief.js`). Egy sziklatömb közepe 3,5–7,2, a dzsungel 1,3, a partközeli homok 0,55 egységgel emeli a földet. Víz, vízpart és híd marad az eredeti szintjén.

Két szomszédos mező között ösvényen legfeljebb 0,66, növényzettel benőtt mezőn 1,3 egység a különbség, így ott lejtő lesz. Sziklás mezőnél a fal 4,6 egységig emelkedhet, a meredek felület réteges sziklát kap (`cliffs.js`). A tárgyak, az állatok és a jelölőgyűrűk a lejtőre simulnak (`slopeAt`, `layOn`).

## Kamera

Egyetlen érték, a `lift` adja a magasságot: 0 a váll mögötti, 1 a klasszikus magas nézet. Az alap 0,3. A domb és a sziklafal följebb emeli (`clearLift`), a köztes lomb és kő Crusoe körül kinyílik.

![40%, 100% és 200% távolságból](zoom.jpg)

A `zoom` a szokásos távolság arányában közelít vagy távolít (0,4–2). A kamera Crusoe szeme felé mozog, ezért a feje minden távolságból ugyanott marad a képen (`followCamera`). Állítható két ujjal (`PinchZoom.java`) és a Beállítások csúszkáján. A magasság, a távolság és a legutóbbi nézet (2D vagy 3D) a beállítások között tárolódik (`cameraLift`, `cameraZoom`, `view3d`), nem a játékmentésben.

A kar irányát a `Course.java` őrzi: a kamera elfordulása nem módosítja a haladást, csak új érintés vagy új karirány. Az automata követés 0,6 másodpercnyi oldalirányú séta után indul (`IslandCamera.chase`).

## Növények és tárgyak a 2D arányai szerint

![Balra a 2D rajz, jobbra a 3D alak, a vonal Crusoe magassága](growth.jpg)

| Tárgy | 2D, Crusoe-magasság | 3D, test151 | 3D, most |
|---|---:|---:|---:|
| Bambusznád | 1,43 | 0,62 | 1,45 |
| Lián | 1,13 | 0,12 | 1,2 |
| Száraz fű | 0,76 | 0,44 | 0,6 |
| Sátor, kunyhó | 1,3–1,5 | 0,9 | 1,2–1,3 |

A lián két fás száron átívelő, földig lógó lombfüzér, a nád levágott végű, vastag bambuszbozót (`items-grown.js`). Mindkettő tömör anyagként kinyílik, ha Crusoe és a kamera közé kerül. A gyapot, a moha, az agyag, a gyökér, a rönk, a rák és a teknős is nagyobb lett (`itemScale` a `world.js` fájlban). A felvétel feltételei és a mezők nem változtak.

## Látótáv

| Elem, közepes fokozat | 0.15, mező | test151 | Most |
|---|---:|---:|---:|
| Fák, pálmák | 64 | 74 | 112 |
| Sziklák | 60 | 66 | 100 |
| Bambusz | – | 56 | 86 |
| Páfrányok | 22 | 36 | 54 |
| Virágok | 23 | 40 | 60 |
| Fű | 12 | 23 | 38 |

A párát ehhez a távolsághoz ritkítottuk, eső és köd idején változatlan. A fű a távolság kétötödétől fokozatosan ritkul, minden növény a földből nő ki, a tárgyak pedig lépésről lépésre érik el a teljes méretüket. Így semmi nem ugrik be.

## Távoli növények és sziklák

![Fent a korábbi, lent a mostani távoli növényzet](distance.jpg)

Eddig a fák Crusoe-tól mért hét mezőn túl ritkább lombot kaptak, a pálma például 17 levél helyett 12-t, kókusz nélkül. Ez közeledéskor látványosan átváltott. Most:

- **Minden levél megvan a távoli alakon is**, csak kevesebb hajtással (`plant-shapes.js`). A lomb árnyékot is kap, így a fényessége sem ugrik.
- **A képernyőn látszó méret dönt**, nem a mezőtávolság (`detail` a `quality.js` fájlban). Közepesen egy fa akkor vált, ha egy világegység 27 képpontnál kisebb, a láthatár alakjára 12-nél. Közelített kameránál így magától finomabb minden.
- **A két alak áttűnik egymásba** (`levels.js`): a határ körül képpontonként osztoznak, összesen mindig egy teljes növény látszik.

A tárgyak és az állatok távoli alakja a teljes modelltől átlagosan 0,03 színfokozatnál kevesebbel tér el a 255-ből, ott nem kellett változtatni.

A láthatáron minden növény egy harmadik, 45–350 háromszögből álló alakot kap (`far-shapes.js`): néhány megnövelt levél marad a lomb színével, magasságával és szélességével. A talaj 105 egységen túl negyedannyi háromszögből áll. Az értékek a `quality.js` fájlban vannak.

## Talaj

![Fent a korábbi, lent a mostani talaj](ground.jpg)

A homok, a föld és a sekély víz alja szabályos szinuszhullámokból kapta a rajzát, ez látszott csíknak. Helyette egyszer megfestett, ismétlődő kép adja a felületet (`ground-paint.js`): lágy mélyedések a homokban, rögök és kavicsok a földben, egymásra fekvő fűszálak a réten, elszórt kagyló- és kőszemcsék. A képnek nincs iránya. Két méretben, egymáshoz elforgatva rétegződik, ezért az ismétlődés sem látszik. A nap felőli oldal világosabb, az Ultra a felületet domborítja is. A sziklafal vízszintes sávjai helyett foltos a kő.

## Part és víz

![Fent a korábbi, lent a mostani part. Jobbra az Ultra](shore.jpg)

A homok a víz alatt folytatódik (`shore.js`). A tenger a vízvonalnál átlátszó, és a mélységgel fokozatosan takarja el a feneket, így a száraz homok, a nedves homok, a sekély víz és a lagúna él nélkül megy át egymásba. A fehér szegély helyett vékony, megszakadó hab mozog. A járható lapály a tenger felé mélyül és kékül, a szélén nincs homokgerinc. A térkép szélén és 70–120 egységen túl a tenger zárt, mert ott nem rajzolódik fenék. A járható mezők és az árapály változatlanok.

## Járás

A lépés hossza a megtett útból jön, így a talp nem csúszik (`gait.js`). Teljes sebességnél hosszú, nyugodt lépésekkel halad: percenként 180-at lép a korábbi 259 helyett, kisebb láb- és karlendítéssel. A sétatempó és a játékbeli sebesség nem változott. Félig döntött karral vagy fáradtan (másodpercenként 3,6 egységig) valódi séta, az egyik talp mindig a földön; 5,2 egységtől futás, a kettő között gyorsan átvált. A letett talp induláskor, kanyarban és megálláskor is a helyén marad, megállás után apró lépéssel áll rendesen. A csípő és a váll egymás ellen fordul, a fej minden lépésnél kissé biccent és oldalra dől; a kamera ettől nem mozog. A láb térdben hajlik, és a talp a lejtő magasságára kerül. Homokon és földön halványuló lábnyom marad (`footprints.js`).

## Gyors nézetváltás

Az `IslandStandby.java` a kezdőlapon, 0,7 másodperccel az indulás után betölti a rejtett 3D oldalt, és az aktuális játékállással kirajzoltatja az első képet. A gomb ezt a kész nézetet nyitja meg. Visszaváltáskor az oldal a memóriában marad, háttérbe kerüléskor és kevés memóriánál törlődik. Asztali gépen, szoftveres rajzolással az első kép 6,1 másodperc helyett 0,8 másodperc alatt készül el.

## Mérés

Szoftveres WebGL (SwiftShader), 915 × 412 képpont, alapnézet. A telefon GPU-ja más arányokat ad, ezért ez csak irányt mutat.

| Hely, közepes fokozat | 0.15 | test151 | Most |
|---|---:|---:|---:|
| Híd | 258 ms, 505 ezer háromszög | 386 ms, 698 ezer | 373 ms, 626 ezer |
| Dzsungel | 577 ms, 564 ezer | 697 ms, 696 ezer | 663 ms, 683 ezer |
| Roncs | 339 ms, 386 ezer | 363 ms, 462 ezer | 367 ms, 479 ezer |

A nagyobb látótáv a test151-hez képest nem lassít. A forduló kamera JavaScript-ideje is a régi maradt (1,9 és 2,7 ms).

A kidolgozottabb távoli növények, az új talaj és az új part ára, külön mérésben, azonos körülmények között:

| Hely és fokozat | test152 | 0.16 |
|---|---:|---:|
| Híd, Közepes | 349 ms, 663 ezer háromszög | 417 ms, 676 ezer |
| Dzsungel, Közepes | 652 ms, 686 ezer | 786 ms, 768 ezer |
| Dzsungel, Ultra | 982 ms, 1088 ezer | 1353 ms, 1318 ezer |

Az egyes mérések szórása nagyjából 5%. A rajzolás a csökkenő képkockaütemre kisebb felbontással válaszol (`scales`, `quality.js`). Telefonon a 90 másodperces mérés dönt.
