# Távolabbi erdő és part a 2,5D nézetben

A test142 grafikai változata (`3dd79c0`) felül, az új kép alul látható. Az álló képeknél balra található a régi változat. Azonos pálya, kamera, napszak és időjárás mellett az Androidhoz csomagolt WebGL-kód futott Chromium és SwiftShader alatt, a natív HUD nélkül.

![A lagúna túlsó partja és a távoli pálmák](distance-lagoon.jpg)

![Álló nézet a parton](distance-portrait.jpg)

## Mi töltődik be előbb?

| Elem | Korábban, mező | Most, mező |
|---|---:|---:|
| Lombos fák és pálmák | 52 | 64 |
| Sziklák | 48 | 60 |
| Bambusz | 24 | 39 |
| Páfrányok és nagy levelek | 11 | 22 és 28 |
| Táborépítmények és nagy tárgyak előrefelé, álló / fekvő | 48 / 40 | 59 / 50 |
| Előre előkészített további sorok | 4 | 8 |

Ezek felső távolsághatárok. A tényleges látótávolság függ a kamera szögétől és a tereptől. A gyorsítótár egy frissítésben legfeljebb hat új tárgyat készít elő. Ezek a tárgyak csak a rajzolási tartományba érve választhatók ki. A kisebb tárgyak és az állatok rajzolási határa változatlan.

A távoli fák koronáját és pálmaíveit külön modell rajzolja 330, illetve 258 háromszögből. A közeli lomb, a szél és a kéreg részletei megmaradtak. Tiszta időben 18%-kal kisebb a ködsűrűség. A csapadékos és ködös idő saját sűrűsége változatlan.

![Az erdő széle a híd mögött](distance-bridge.jpg)

![Az ösvény melletti növényzet](distance-path.jpg)

## Azonos beállítású képkockák

| Jelenet | Háromszögek korábban → most | Rajzolási hívások korábban → most |
|---|---:|---:|
| Lagúna | 425 303 → 389 946 | 65 → 65 |
| Híd | 592 326 → 520 131 | 74 → 75 |
| Dzsungel | 856 658 → 680 921 | 92 → 93 |
| Ösvény | 600 261 → 500 526 | 74 → 77 |
| Déli part | 206 206 → 179 870 | 34 → 34 |
| Viharos erdő | 922 265 → 773 494 | 73 → 74 |
| Dzsungel, álló | 686 818 → 524 355 | 72 → 74 |
| Híd, álló | 455 385 → 389 088 | 65 → 66 |
| Lagúna, álló | 289 142 → 263 729 | 47 → 47 |

Ezek rajzolási költségek egy-egy rögzített nézetben. A telefonos test142 mérés 97,3 natív frissítést és 54,9 WebGL-rajzolást jelzett másodpercenként. A megjelenített képkockák száma ezekből külön nem állapítható meg.

A külön QA-ágon a következő próbán ugyanazon a 90 másodperces útvonalon érdemes figyelni az erdőbe belépést és a gyors fordulásokat mindkét tájolásban. Hasonlítsuk össze a WebGL-rajzolás ütemét, a 33,3 ms feletti közöket és a felbontási skálát is.
