# A közeli lombos fák és pálmák részletei

A #184 előző változata (`b6a1c7b`) felül, a részletesebb fák alul láthatók. Az álló képen balra van a korábbi változat. A [0.14 és az első lombváltozat összevetése](CANOPY.md) külön is megmaradt.

## A hídnál

![A hídnál a kép bal oldalán lombos fa, jobbra pálma](trees-bridge.jpg)

## Dzsungel

![Dzsungel, felül az előző ág, alul a részletesebb fák](trees-jungle.jpg)

## Déli part

![Pálmalevelek és támasztógyökerek a parton](trees-south.jpg)

## Álló nézet

![Dzsungel, balra az előző ág, jobbra a részletesebb lomb](trees-vertical.jpg)

## Felépítés

A lombos fákon minden elágazás külön levélcsoportokat tart. A pálma ívelt levélgerincén két sorban helyezkednek el a hajlított levélkék. A kéreg barázdákat és a tövénél mohos színezést kap. Az ellenfény a nap irányát és a felhőzetet követi.

| Egy fa háromszögei | Közeli | Középtávoli | Alapmodell | Távoli |
|---|---:|---:|---:|---:|
| Lombos fa | 14 064 | 4 920 | 2 148 | 747 |
| Pálma | 14 110 | 5 830 | 3 970 | 891 |

A közeli és középtávoli szám az alapmodellt is tartalmazza. A többlet két példányosított rétegből áll fafajonként. A kamera távolodásával a hajtások fokozatosan a rögzítési pontjukhoz húzódnak vissza. A pálmák és a lombos fák árnyékát az alapmodell veti, így az apró levelek nem rajzolódnak ki ismét az árnyéktérképbe. A távoli modell és a távoli rajzolás határa változatlan.

## Mérés

A képek a játék Androidhoz csomagolt WebGL-megjelenítőjéből készültek Chromium és SwiftShader alatt, a natív HUD nélkül. A kamera és a fény azonos a képpárokon. A táblázat a megjelenítő teljes jelenetre vonatkozó számait mutatja. A bal oldali érték a #184 első változata. Fekvő nézetben 960 × 540, állóban 480 × 960 képpont.

| Hely | Hívások | Háromszögek |
|---|---:|---:|
| Híd | 70 → 74 | 484 505 → 546 941 |
| Dzsungel | 90 → 92 | 711 438 → 772 134 |
| Ösvény | 70 → 74 | 430 118 → 536 618 |
| Part a pálmánál | 59 → 62 | 346 101 → 360 873 |
| Part a ládánál | 63 → 65 | 411 459 → 421 599 |
| Déli part | 30 → 34 | 165 896 → 198 092 |
| Pálmák a tisztáson | 82 → 86 | 550 597 → 597 517 |
| Dzsungel viharban | 70 → 73 | 627 521 → 816 437 |
| Híd alkonyatkor | 70 → 74 | 484 505 → 546 941 |
| Ösvény éjjel | 70 → 74 | 430 118 → 536 618 |
| Dzsungel álló nézetben | 69 → 72 | 540 826 → 603 382 |
| Híd álló nézetben | 60 → 64 | 352 628 → 410 432 |
| Part álló nézetben | 44 → 47 | 272 526 → 285 438 |

A legnagyobb többlet a viharos erdőben jelentkezett, közel 30%. A háromszögszám nem mutatja meg a telefon képkockaidejét. Készüléken külön mérendő az indulás, az erdei kameraforgás és a nézetváltás, továbbá ellenőrizendő a szél és a részletek átmenete.
