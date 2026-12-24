# Dombok, kamera, növények és látótáv a 3D nézetben

A változás csak a megjelenítést és az irányítást érinti. A járható mezők, a receptek, a játékszabályok és a mentés formátuma változatlan.

![Fent: homokos domb, sziklafal, liget. Lent: tutaj, éjszaka, híd](landscape.jpg)

## Domborzat

A talaj magassága a mezők fajtájából és a sziklás mezőkből számolódik (`relief.js`). Egy sziklatömb közepe 3,5–7,2, a dzsungel 1,3, a partközeli homok 0,55 egységgel emeli a földet. Víz, vízpart és híd marad az eredeti szintjén.

Két szomszédos mező között ösvényen legfeljebb 0,66, növényzettel benőtt mezőn 1,3 egység a különbség, így ott lejtő lesz. Sziklás mezőnél a fal 4,6 egységig emelkedhet, a meredek felület réteges sziklát kap (`cliffs.js`). A tárgyak, az állatok és a jelölőgyűrűk a lejtőre simulnak (`slopeAt`, `layOn`).

## Kamera

Egyetlen érték, a `lift` adja a magasságot: 0 a váll mögötti, 1 a klasszikus magas nézet. Az alap 0,3. A domb és a sziklafal följebb emeli (`clearLift`), a köztes lomb és kő Crusoe körül kinyílik.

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

A láthatáron minden fa egy harmadik, 60–210 háromszögből álló alakot kap (`far-shapes.js`): néhány megnövelt levél marad a lomb színével, magasságával és szélességével. Akkor vált, amikor egy világegység 14 képpontnál kisebb. A talaj 105 egységen túl negyedannyi háromszögből áll. Az értékek a `quality.js` fájlban vannak.

## Járás

A lépés hossza a megtett útból jön, így a talp nem csúszik (`gait.js`). A láb térdben hajlik, és a talp a lejtő magasságára kerül. Homokon és földön halványuló lábnyom marad (`footprints.js`).

## Gyors nézetváltás

Az `IslandStandby.java` a kezdőlapon, 0,7 másodperccel az indulás után betölti a rejtett 3D oldalt, és az aktuális játékállással kirajzoltatja az első képet. A gomb ezt a kész nézetet nyitja meg. Visszaváltáskor az oldal a memóriában marad, háttérbe kerüléskor és kevés memóriánál törlődik. Asztali gépen, szoftveres rajzolással az első kép 6,1 másodperc helyett 0,8 másodperc alatt készül el.

## Mérés

Szoftveres WebGL (SwiftShader), 915 × 412 képpont, alapnézet. A telefon GPU-ja más arányokat ad, ezért ez csak irányt mutat.

| Hely, közepes fokozat | 0.15 | test151 | Most |
|---|---:|---:|---:|
| Híd | 258 ms, 505 ezer háromszög | 386 ms, 698 ezer | 373 ms, 626 ezer |
| Dzsungel | 577 ms, 564 ezer | 697 ms, 696 ezer | 663 ms, 683 ezer |
| Roncs | 339 ms, 386 ezer | 363 ms, 462 ezer | 367 ms, 479 ezer |

A nagyobb látótáv a test151-hez képest nem lassít. A forduló kamera JavaScript-ideje is a régi maradt (1,9 és 2,7 ms). Telefonon a 90 másodperces mérés dönt.
