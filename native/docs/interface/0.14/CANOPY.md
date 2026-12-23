# A dzsungel lombkoronái 2,5D-ben · első változat

Ez a mérés a #184 első változatát (`b6a1c7b`) mutatja. [Az új, részletesebb fák és a friss mérések](TREES.md).

A felső kép a 0.14 kiadás (`b9c77fd`), alatta az új lomb ugyanabból a kameraállásból. Az álló képpáron balra látszik a 0.14. A képeket az Androidhoz csomagolt WebGL-megjelenítő rajzolta a fősziget pályaadataiból Chromium és SwiftShader alatt, a natív HUD nélkül.

## Dzsungel

![Dzsungel, felül 0.14, alul az új lomb](canopy-jungle.jpg)

## Folyópart a hídnál

![Híd, felül 0.14, alul az új lomb](canopy-bridge.jpg)

## Álló nézet

![Dzsungel álló nézetben, balra 0.14, jobbra az új lomb](canopy-vertical.jpg)

## Mit mértem?

A `viewer.js` által közölt rajzolási hívások és háromszögek azonos kameraállásoknál. Fekvő nézetben 960 × 540, állóban 480 × 960 képpont. Mindegyik jelenetben ugyanannyi hívás maradt. A hely a megjelenítő mezőkoordinátája, a szög radiánban értendő.

| Hely | Irány | Óra | Hívás | 0.14 háromszög | Új háromszög |
|---|---:|---:|---:|---:|---:|
| Dzsungel (67, 82) | 0 | 13 | 90 | 725 151 | 711 438 |
| Híd (90, 90) | 1,3 | 13 | 70 | 496 116 | 484 505 |
| Ösvény (48, 100) | 1,1 | 14 | 70 | 435 754 | 430 118 |
| Dzsungel, vihar (67, 82) | −1,7 | 14 | 70 | 638 227 | 627 521 |
| Híd, alkonyat (90, 90) | 1,3 | 17,4 | 70 | 496 116 | 484 505 |
| Ösvény, éjjel (48, 100) | 1,1 | 21 | 70 | 435 754 | 430 118 |
| Dzsungel, álló (67, 82) | 0 | 13 | 69 | 550 950 | 540 826 |
| Híd, álló (90, 90) | 1,3 | 13 | 60 | 360 165 | 352 628 |

A közeli lombos fa 2418 helyett 2148 háromszögből áll. Az eredeti törzs, az ágak és az indák helye megmaradt. A saját, 256 × 256 képpontos, kétcsatornás levélminta egyszer készül el. A távoli fák ugyanazt a mintát használják csökkenő kontraszttal.

Telefonon még mérendő az első betöltés, az erdei kamerafordulás és a közeli és távoli modellek közötti átmenet. A háromszögszámból a kijelzett FPS nem állapítható meg.
