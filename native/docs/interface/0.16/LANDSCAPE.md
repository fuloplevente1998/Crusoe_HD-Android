# Dombok, 3D kamera és járás a 2,5D nézetben

A változás csak a megjelenítést és az irányítást érinti. A járható mezők, a receptek, a játékszabályok és a mentés formátuma változatlan.

![Fent: homokos domb, sziklafal, liget. Lent: tutaj, éjszaka, híd](landscape.jpg)

## Domborzat

A talaj magassága a mezők fajtájából és a sziklás mezőkből számolódik (`relief.js`). Egy sziklatömb közepe 3,5–7,2, a dzsungel 1,3, a partközeli homok 0,55 egységgel emeli a földet. Víz, vízpart és híd marad az eredeti szintjén.

Két szomszédos mező között ösvényen legfeljebb 0,66, növényzettel benőtt mezőn 1,3 egység a különbség, így ott lejtő lesz. Sziklás mezőnél a fal 4,6 egységig emelkedhet, a meredek felület réteges sziklát kap (`cliffs.js`). A tárgyak, az állatok és a jelölőgyűrűk a lejtőre simulnak (`slopeAt`, `layOn`).

## Kamera

Egyetlen érték, a `lift` adja a magasságot: 0 a váll mögötti, 1 a klasszikus magas nézet. Az alap 0,3. A domb és a sziklafal följebb emeli (`clearLift`), a köztes lomb és kő Crusoe körül kinyílik.

## Látótáv

| Elem, közepes fokozat | 0.15, mező | Most, mező |
|---|---:|---:|
| Fák, pálmák | 64 | 74 |
| Sziklák | 60 | 66 |
| Páfrányok | 22 | 36 |
| Virágok | 23 | 40 |
| Fű | 12 | 23 |

A növények a határon a földből nőnek ki, ezért nem ugranak be. Az értékek a `quality.js` fájlban vannak. A távoli sziklák 80 háromszögből állnak, ha egy sarok már vékonyabb egy képpontnál.

## Járás

A lépés hossza a megtett útból jön, így a talp nem csúszik (`gait.js`). A láb térdben hajlik, és a talp a lejtő magasságára kerül. Homokon és földön halványuló lábnyom marad (`footprints.js`).

## Mérés

Szoftveres WebGL (SwiftShader), 915 × 412 képpont, alapnézet. A telefon GPU-ja más arányokat ad, ezért ez csak irányt mutat.

| Hely | Közepes, 0.15 | Közepes, most | Alacsony, 0.15 | Alacsony, most |
|---|---:|---:|---:|---:|
| Híd | 258 ms, 505 ezer háromszög | 371 ms, 696 ezer | 215 ms, 322 ezer | 287 ms, 411 ezer |
| Dzsungel | 577 ms, 564 ezer | 662 ms, 694 ezer | 475 ms, 365 ezer | 524 ms, 418 ezer |
| Roncs | 339 ms, 386 ezer | 356 ms, 485 ezer | 276 ms, 285 ezer | 287 ms, 333 ezer |

A többlet az alacsonyabb kamerából és a nagyobb látótávból jön. A JavaScript-idő nem nőtt mérhetően. Telefonon a 90 másodperces mérés dönt.
