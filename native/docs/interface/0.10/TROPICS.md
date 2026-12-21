# Trópusi sziget · 2,5D · #165

Balra a test114 forrása (`3f866a6`), jobbra a test115 (`9c0b9dd`). A képeken a játék Androidhoz csomagolt WebGL-motorja fut, az Android menürétege nélkül. A jeleneteket azonos kameraállásból rögzítettük.

[**Kamerafordulás a dzsungelben, a szikláknál és alkonyatkor**](tropics-test115.mp4) · [Álló nézet](tropics-portrait.jpg)

## Dzsungel, tisztás és vihar

![A dzsungel, a tisztás és a vihar összehasonlítása](tropics-jungle.jpg)

A támasztógyökerek, a banánlevélhez hasonló levéllegyezők, a piros heliconiavirágok és az íves pálmalevelek a modellkészlet betöltésekor épülnek fel. A lombkoronák formáját a törzs helye határozza meg. Ugyanaz a forma jelenik meg a közeli és távoli modellen, az indákon és a vetett árnyékban. A szél csak a leveleket mozgatja a fákon. A talaj és a növények közös textúráját használjuk. Új külső modell, textúra vagy más licencköteles forrás nem került be.

## Strand és sziklás part

![A strand és a sziklás part összehasonlítása](tropics-coast.jpg)

A part csak a mezőközéppontok között változik. A nedves föveny, a fénytörést utánzó vízminta és a hullámtarajok a meglévő vízmélységhez igazodnak. A kisebb szikladarabok a nagy kövekkel együtt rajzolódnak. A távoli modelleknél az összevont pontokból képződő ismétlődő háromszögek kiesnek. A vízrács oldalanként 200 helyett 112 szakaszból áll. Az ismétlődő elemek továbbra is példányosítottak, a kamera látóterén kívüli távoli elemek kimaradnak. A bővebb lombhoz igazítottuk a láthatósági határt.

## Tábor, naplemente és éjszaka

![Nappali tábor, naplemente és éjszaka](tropics-light.jpg)

## Mérés

A nyíl bal oldalán a test114, jobb oldalán a test115 értéke szerepel. A hívások és háromszögek a Three.js `renderer.info.render` adatai. A képkockaidő szoftveres Chromium / SwiftShader mérés, képkockánként egy képpont szinkron visszaolvasásával. Jelenetenként az első képkocka után három minta mediánját közöljük. Az időbe nem számítottuk bele a JPEG-kódolást. A rövid minták érzékenyek a felhőgép terhelésére. A táblázatból nem becsülhető meg az androidos FPS vagy az akadás menet közben.

| Jelenet | x, z · irány (rad) · óra | Hívás | Háromszög | Idő (ms) |
|---|---|---:|---:|---:|
| Dzsungel | 40, 54 · 0 · 12 | 83 → 81 | 758757 → 595273 | 1637 → 2716 |
| Tisztás | 36, 24 · 1,3 · 12 | 80 → 81 | 746470 → 528318 | 1854 → 1897 |
| Strand | 16, 153 · 0,52 · 11 | 47 → 47 | 399850 → 214076 | 1020 → 1051 |
| Sziklás part | 7, 147 · 1,27 · 11 | 30 → 30 | 294474 → 168365 | 780 → 836 |
| Tábor | 17, 147 · 0,42 · 14 | 52 → 51 | 451848 → 246229 | 1024 → 892 |
| Naplemente | 8, 148 · 1,95 · 18,3 | 26 → 26 | 279977 → 157370 | 698 → 809 |
| Éjszaka | 17, 147 · 0,42 · 23 | 52 → 51 | 451848 → 246229 | 847 → 892 |
| Vihar | 36, 24 · 0,4 · 10 | 59 → 59 | 679627 → 488707 | 2745 → 2129 |
| Álló part | 7, 147 · 1,27 · 12 | 29 → 30 | 285230 → 158804 | 614 → 598 |

A kilenc összehasonlított kép összesen 4 348 081 helyett 2 803 371 háromszöget igényelt (−35,5%). A hívások összege 458-ról 456-ra változott. Hat rövid mérésben nőtt a képkockaidő. A dzsungel első mérésével részben egy időben zajlott a videókódolás. Azonos kamerával, más munka nélkül, verziónként nyolc új mintával megismételve a dzsungel mediánja 1643 → 1605 ms lett. Ebből készülékes gyorsulás nem állapítható meg.

A rögzítés az `android.mjs` csomagot használta a fősziget exportált `IslandFrame` állapotával. Azonos, csak a próbában elhelyezett sátor (17,145), tűz (16,146), zászló (18,145) és farönk (18,146) szerepel mindkét változatban. A játék pályafájlját és a mentéseket nem módosítottuk. A kamera döntése 1, a látható sorok száma 15. A képméret 800×450, illetve 432×800. Az időlépés 16,666 ms. A vihar időjáráskódja 3, a többié 0. A videó három 34 képkockás, 0,65 radiános kamerafordulás 640×360 felbontásban. A dinamikus felbontás 59 képnél 640×360, 43 képnél 563×316 volt. Utóbbiakat azonos kimeneti méretre skáláztuk. A 15 kép/s a rögzítés időalapja.

## Telefonos ellenőrzés

A stabil 60 FPS célérték. Középkategóriás készüléken még mérni kell a medián és a 95. percentilis képkockaidőt, az első bejárás megakadásait, valamint a melegedés hatását. Ugyanazzal a mentéssel próbáld ki az erdőben a követő és kézi módot, a szikláknál az érintési célokat és a gázlót, majd álló és fekvő módban az alkonyati tábort. A többi sziget anyagai közösek, a képsor a főszigetet mutatja.

A külön települő QA csomag neve `hu.crusoe.standalone.fresh.qatest`, verziója `0.10-162-163-test115`. A helyi APK aláírását az apksigner ellenőrizte. A csomagolt JS és GLB egyezik a felvétel forrásával.

APK SHA-256 · `739f8fbebb34af6459caa788b334262d64938af30e539cfc604a5a4f2edeb754`
