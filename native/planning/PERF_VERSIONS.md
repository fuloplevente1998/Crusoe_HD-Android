# Tesztbuildek: mi változott, és mit mért a telefon

Készülék: Samsung SM-A576B, Ultra, 120 Hz-es kijelző. A teljes, nyers jelentések a [perf](perf) mappában vannak, a magyarázat a [mérések leírásában](PERF_MEASUREMENT.md).
Egy build pontos változása: `git show <commit>`, két build között: `git diff <régi> <új> -- art/island native/app/src`.

## Módosítások

| Build | Commit | Mi változott | Fő fájlok | A felhasználó szerint |
| --- | --- | --- | --- | --- |
| test165 | `8c350e4` (3D: `b3fd62e`) | Kevesebb háromszög: a növények hamarabb egyszerűsödnek, egyszerűbb árnyékvetők, 2× élsimítás | `quality.js`, `draw-order.js`, `world.js`, `post.js` | |
| test166 | `7decb73` | A növények csak elmozduláskor válogatódnak újra, öt csoportban | `rounds.js`, `world.js`, `levels.js` | |
| test167 | `1371de7` | Tárgyak nyugalmi helyzete, leeső tárgy, időjárás-váltó tesztgomb | `rest-pose.js`, `items.js`, `falling.js` | |
| test168 | `6291792` | Olcsóbb sarokárnyék és napsugár, azonos képpel | `post.js` | |
| test169 | `90e850f` | Olcsóbb eső; dombon sem válogatódnak újra a növények | `rounds.js`, `air.js`, `water.js`, `surface.js`, `world.js` | |
| test170 | `2bcf51c` | Önálló bejárás méréshez; a haj Alacsonyon | `walk-trial.js`, `TestWalk.java`, `viewer.js` | az állatok mérete ugrál |
| test171 | `7f2f861` (állatok: `761c0eb`) | Szigorú, legfeljebb 60 FPS-es ütem; ritkább felbontásváltás; állatméret javítva | `FramePace.java`, `resolution.js`, `draw-order.js` | |
| test172 | `a63dcef` | Az ütem egy frissítésnyi késést behoz; érintésre nem rajzol külön; bejárás 120 és 60 Hz-en | `FramePace.java`, `GameView.java`, `IslandRenderer.java` | „túl szemcsés” |
| test173 | `8aab7e9` | 60 Hz-es kijelző 3D-ben; váltott tárolók; finomabb felbontásfokok; szemcse ellen simább domborítás | `ScreenRate.java`, `refill.js`, `resolution.js`, `surface.js` | az akadás jobban észrevehető, főleg enyhe fordulásnál; kevesebb szemcse; az utolsó 4–5 build romlott |
| test174 | `9c93b05` | Tiszta alap: a 3D rajzolása és ütemezése a test167 szerint. Maradt: állatméret, haj, simább domborítás (tovább javítva), bejárás | `git diff 1371de7 9c93b05` | minimális akadások, főleg az élesebb kanyaroknál |
| test175 | `169da6a` | A test174-re visszakerült a test168 és a test169 gyorsítása (`6291792`, `90e850f`). A szemcse elleni simítás megmaradt. | `post.js`, `rounds.js`, `air.js`, `water.js`, `surface.js`, `world.js` | Kézben nagyjából ugyanolyan, a kanyarokban akad. |
| test176 | `b9ec3d6` | Az akadások aránya a kamera fordulása és a listafrissítés szerint, az adott képen és az utolsó három képen. | `perf.js`, `turn-report.js`, `viewer.js`, `world.js` | Nagyjából ugyanaz, kanyarban még akad. |
| test177 | `49b9263` | Ultrán a talajdomborítás két simított minta helyett egyet használ, a színezés változatlan. | `surface.js` | Telefonos próba előtt |
| test178 | `e1b58da` | Egyenletes képütem: 120 Hz-en minden második frissítésre készül kép, egy frissítésnyi késést a következő behoz. Érintésre nem rajzol külön, ha a 3D úgyis új képet ad. A test172-ből (`a63dcef`), 60 Hz, `refill.js` és a test171–173 felbontás-szabályozása nélkül. | `FramePace.java`, `IslandRenderer.java`, `GameView.java` | Még nem írta meg |
| test179 | `ceb5c80` | A bejárás mindig 36,142-ből indul; négy kör, a talaj mostani és test172-es árnyalással; felbontás-türelem vissza (`a63dcef`). | `TestWalk.java`, `walk-trial.js`, `surface.js`, `resolution.js` | Telefonos próba előtt |
| test180 | `cf4d4c6` | Magas grafikai fokozat a Közepes és az Ultra között. Az Ultra képe nem változott. | `quality.js`, `post.js`, `world.js`, `viewer.js`, `GraphicsSettings.java` | Magason napsütésben 0 és 3, esőben 11 és 20 akadás |
| test181 | `shadow-trail.js` első commitja | Crusoe villogásának javítása (Magas, Alacsony); próbakörök: egyenletes 3D-ütem, ritkább árnyék; bejárás 43,90-ből; a talajkapcsoló kikerült. | `shadow-trail.js`, `IslandPage.java`, `PerfReport.java`, `walk-trial.js` | Telefonon még nincs mérve |
| test182 | `1e25126` | Egyenletes ütem mindig; Ultrán az árnyék minden 2. képnél; a fák, sziklák ritkított alakja újra messze, mint az 1.01-ben; bejárás: Ultrán sarokárnyék és plusz aljnövényzet nélkül, máshol nap és eső. | `IslandPage.java`, `quality.js`, `resolution.js`, `walk-trial.js` | Ultra: 40 akadás két körben (test181: 99) |
| test183 | „Egyedi grafika” kezdetű commit | Olcsóbb sarokárnyék és napsugár azonos képpel; FPS-választó (120 Hz-en 30, 40, 60); Egyedi fokozat; bejárás 2,5 perc, 60 és 40 FPS felváltva. | `post.js`, `FramePace.java`, `GraphicsSettings.java`, `quality.js`, `walk-trial.js` | 60 FPS-nél 21–24 akadás körönként (test182: 20 körül, hosszabb kör). 40-nél 0, ha a kép 0,64-es marad, 15, ha 0,76-ra nő. |
| test184 | „Kímélő ütem” kezdetű commit | A 40 FPS gombja 120 Hz-es kijelzőn mindig látszik; kímélő ütemben két kimaradt kép után a felbontás eggyel lejjebb áll és ott marad. | `FramePace.java`, `GraphicsSettings.java`, `resolution.js` | 40 FPS: két körben 39,9 FPS, 0 és 1 akadás, a képek 100%-a ütemre. 60: 56,0 és 58,8 FPS, 41 és 12 akadás. |

A test174-ben tehát **nincs benne** a test168, test169, test171 (ütem, felbontás), test172 és test173 gyorsítása.

## Bejárások (Ultra)

FPS / 40 ms feletti akadás körönként (kb. 45 mp) / felbontás:

| Build | Innen | Napsütés | Eső | Éjszaka | Teljes képernyő a chipen, átlag |
| --- | --- | --- | --- | --- | --- |
| test170 | 65,104 | 60,9 / 72 / 0,73 | 59,1 / 88 / 0,71 | 59,5 / 51 / 0,73 | nem mérte |
| test171 | 73,115 | 54,8 / 41 / 0,66 | 54,5 / 47 / 0,64 | 55,0 / 38 / 0,64 | nem mérte |
| test172, 120 Hz | 36,142 | 58,4 / 12 / 0,75 | 57,9 / 10 / 0,77 | – | 11–13 ms |
| test172, 60 Hz | 36,142 | 59,3 / 5 / 0,78 | 59,1 / 10 / 0,77 | – | 11–12 ms |
| test173, 60 Hz | 28,134 | 58,7 / 4 / 0,64 | 58,3 / 5 / 0,64 | 58,8 / 1 / 0,64 | 9 ms |
| test174 | 68,102 | 54,6 / 135 / 0,67 | 50,9 / 190 / 0,64 | 50,8 / 162 / 0,65 | 17–19 ms |
| [test175](perf/test175-ultra-bejaras.txt) | 68,102 | 56,8 / 105 / 0,73 | 56,1 / 98 / 0,70 | 54,7 / 121 / 0,69 | 17,2–18,3 ms |
| [test176](perf/test176-ultra-bejaras.txt) | 71,138 | 59,4 / 93 / 0,65 | 53,3 / 141 / 0,66 | 55,1 / 152 / 0,64 | 15,5–17,8 ms |
| [test178](perf/test178-ultra-bejaras.txt), melegedés 3/6 | 43,90 | 55,1 / 60 / 0,66 | 51,9 / 102 / 0,64 | 51,9 / 73 / 0,64 | 12,5–14,5 ms |
| [test179](perf/test179-ultra-bejaras-allo.txt), mostani talaj | 36,142 | 58,0 / 15 / 0,79 | 59,0 / 9 / 0,71 | – | 10,4–12,3 ms |
| test179, test172-es talaj | 36,142 | 58,6 / 13 / 0,77 | 58,2 / 24 / 0,79 | – | 10,4–12,8 ms |
| [test179](perf/test179-ultra-bejaras-fekvo.txt) fekvőben, mostani talaj | 36,142 | 58,5 / 23 / 0,64 | 52,7 / 78 / 0,64 | – | 9,3–15,0 ms |
| test179 fekvőben, test172-es talaj | 36,142 | 57,0 / 30 / 0,64 | 53,8 / 66 / 0,64 | – | 12,2–14,1 ms |
| [test180](perf/test180-magas-bejaras-allo.txt) **Magas**, mostani talaj | 36,142 | 59,9 / 0 / 0,72 | 58,1 / 11 / 0,86 | – | 5,3–11,1 ms |
| test180 Magas, test172-es talaj | 36,142 | 59,3 / 3 / 0,88 | 57,5 / 20 / 0,91 | – | 8,2–12,0 ms |
| [test181](perf/test181-magas-bejaras.txt) Magas, mostani ütem, két kör | 43,90 | 58,4 / 15 / 0,75 és 58,8 / 13 / 0,80 | – | – | 7,4–8,1 ms |
| test181 Magas, egyenletes ütem, két kör | 43,90 | 59,0 / 6 / 0,92 és 58,7 / 23 / 0,87 | – | – | 9,6–10,9 ms |
| [test181](perf/test181-ultra-bejaras.txt) Ultra, mostani, két kör | 43,90 | 55,3 / 53 / 0,68 és 55,2 / 46 / 0,64 | – | – | 13,9–14,2 ms |
| test181 Ultra, ritkább árnyék, két kör | 43,90 | 55,6 / 29 / 0,64 és 56,2 / 33 / 0,64 | – | – | 13,1–13,6 ms |
| test181 Ultra, egyenletes ütem, két kör | 43,90 | 56,2 / 39 / 0,64 és 56,0 / 37 / 0,64 | – | – | 14,1–15,1 ms |
| [test182](perf/test182-ultra-bejaras.txt) Ultra, teljes kép, két kör | 43,90 | 57,8 / 33 / 0,74 és 59,0 / 7 / 0,67 | – | – | 13,6 és 9,9 ms |
| test182 Ultra, sarokárnyék nélkül, két kör | 43,90 | 59,1 / 9 / 0,68 és 58,9 / 16 / 0,65 | – | – | 8,8 és 7,3 ms |
| test182 Ultra, plusz aljnövényzet nélkül, két kör | 43,90 | 59,2 / 14 / 0,68 és 58,9 / 16 / 0,68 | – | – | 8,8 és 9,6 ms |

### test176 · Fordulás és listafrissítés

63 mező oda és vissza, 120 Hz, 2/6 melegedés. A test175 máshonnan indult (68,102), ezért ebből nem lehet a mérőkód hatását megállapítani. A három kör p95 képkockaköze 35,2 / 41,3 / 41,7 ms. Összesen 386/7581 (5,09%) volt legalább 40 ms, ebből 375 a grafikus chip / rendszer kategóriába esett.

| Kamerafordulás | Akadás / kép | Arány |
| --- | ---: | ---: |
| 5°/s alatt | 119/2986 | 3,99% |
| 5-től 45°/s alatt | 258/4380 | 5,89% |
| Legalább 45°/s | 8/212 | 3,77% |
| Ismeretlen | 1/3 | – |

Mindhárom körben az enyhe fordulásnál volt a legnagyobb arány az ismert sebességek között. Kevés a gyors fordulás, a kézi játékban tapasztalt akadást ez a próba nem zárja ki.

| Listafrissítés az adott és a két előző képen | Akadás / kép | Arány |
| --- | ---: | ---: |
| Egyik sem | 42/349 | 12,03% |
| Csak talaj | 42/472 | 8,90% |
| Csak növényzet | 123/2863 | 4,30% |
| Mindkettő | 178/3891 | 4,57% |
| Hiányos előzmény | 1/6 | – |

Legalább egy frissítés mellett 343/7226 (4,75%) az akadások aránya. A 97 ms-os leghosszabb akadásnál a kamera állt, három képen át egyik lista sem frissült. Ebből nem következik, hogy a frissítés segít vagy árt. A test177-ben a listák ütemezése változatlan. Összehasonlításhoz ismét 71,138-ból induljon a bejárás.


### test175 a test174-hez képest

Mindkettő 68,102-ből indult 120 Hz-en, 2/6 melegedés mellett. A test174 útja 62, a test175-é 64 mező volt. Buildenként egy bejárás áll rendelkezésre.

- Az FPS napsütésben 2,2-vel, esőben 5,2-vel, éjjel 3,9-del nőtt. A p95 képkockaköz rendre 41,3-ról 36,7, 43,1-ről 37,0 és 42,0-ról 39,2 ms-ra csökkent. A 60 FPS egyik körben sem teljesült.
- A 40 ms feletti képkockák aránya 487/6917-ről (7,04%) 324/7622-re (4,25%) esett. A felbontás átlagos léptéke 6, 6 és 4 százalékponttal nőtt. A minimum mindhárom körben 0,64.
- A „Kész kép a kirajzolás után” átlagos ideje mindhárom körben nőtt, esőben 30,7-ről 36,8 ms-ra. A felhasználó nagyjából ugyanolyannak érzi a játékot, kanyarban továbbra is akad.
- Éjjel a hat legnagyobb tüske az 58–63, 97–99 körzetbe esett. A mérő 324 akadásból 321-et a grafikus chip / rendszer kategóriába sorolt. A kamerafordulásról nincs adat. A test176 első lépése a fordulás és az akadások együttes mérése.

Más mérések: test165 esőben, 90 mp kézi játék: 41,9 FPS, 385 akadás, 0,64. test168 éjjel: szárazon 50,4 FPS, 16 akadás 16 mp alatt, 0,65; esőben 42,6 FPS, 120 akadás 24 mp alatt, 0,64. Közepes, test170: 62–66 FPS, 35–87 akadás, 0,81–0,89.

## Mit mutatnak együtt

1. **A test168–169 gyorsítása valószínűleg számít.** A test170 és a test174 majdnem ugyanonnan indult, és az útjuk nagyrészt közös (61,99, 57,96 és 26,74 mindkettőben az akadós helyek között van). A test174 6–9 FPS-sel lassabb, 211 helyett 487 akadással. A 3D-ben a fő különbség ez a két változás. Buildenként egy futás, tehát nem bizonyíték.
2. **Az egyenletes ütem csökkenti az akadások számát:** nélküle 51–190 körönként, `FramePace`-szel 120 Hz-en 10–47, 60 Hz-en 1–10. A helyek különböztek.
3. **A szám és az érzet nem ugyanaz.** A felhasználó a test173-at (1–5 akadás) érezte rosszabbnak, a test174-et (135–190) minimálisan akadónak. A 40 ms feletti képkockák száma egyedül nem elég a döntéshez.
4. **A felbontás a régi szabályozással is lent marad** (test174: 0,64–0,67). A test173 állandó 0,64-ét tehát nem magyarázza egyedül az új `resolution.js`.
5. Az akadások szinte mind „grafikus chip / rendszer” jelzésűek, a saját munka közepe 4–5 ms.

### Miért az ütem következik (test178)

Az összes nyers jelentésből, körönként:

| Buildek | Ütem | Legalább 40 ms-os képek | Android képkocka, átlag |
| --- | --- | --- | --- |
| test174, 175, 176 | nincs | 3,5–8,4% | 31,5–37,6 ms |
| test170 | nincs | 1,9–3,3% | nem mérte |
| test172, 120 Hz-es körök | van | 0,4–0,5% | 20,3 és 22,7 ms |

Ütem nélkül a képek a chip előtt sorban állnak, ezért rendszertelenül és később érnek ki. A test172 más helyről indult (36,142), és egy futás, ezért ez erős jel, de nem bizonyíték. Az ütem miatt az FPS legfeljebb 60 lehet: a test178-nál az akadások aránya, az „Android képkocka” és a játékos érzete számít.

### test178 · Egyenletes ütem

65 mező oda és vissza, 120 Hz, **3/6 melegedés** (az Android skáláján erős visszafogás, a korábbi bejárások 2/6-nál készültek). Az út a test176-éval részben közös, a kezdőhely más.

| | test176 | test178 |
| --- | ---: | ---: |
| Legalább 40 ms-os képek | 386/7581 (5,1%) | 235/7412 (3,2%) |
| 5°/s alatt | 119/2986 (4,0%) | 46/4428 (1,0%) |
| 5-től 45°/s alatt | 258/4380 (5,9%) | 185/2760 (6,7%) |
| Legalább 45°/s | 8/212 (3,8%) | 4/221 (1,8%) |
| Android képkocka, átlag | 31,5–35,5 ms | 24,5–29,5 ms |

- A felhasználó szerint a telefon korábban töltőn volt, ez magyarázhatja a melegedést. Hogy melyik mérés készült töltőn, nem tudjuk. A következők töltő nélkül, 0–1/6-nál induljanak.
- A 18 kiírt leghosszabb akadásból 16 a 44,91 és az 51,108 közötti szakaszon volt. Ott az út is kanyarodik, ezért az enyhe fordulás aránya lehet a hely hatása is.
- Gépen számolva (300×650, kész távoli alakokkal) ezen a szakaszon 385–409 ezer háromszög rajzolódik, a sima 57,117–78,136 szakaszon 277–299 ezer. A többlet zöme növény.
- A lépték végig a legalsó fok közelében volt, tehát a sűrű részen a chip kisebb képpel sem végez időben. Hogy a növény, a talaj, az árnyék vagy a fényhatás viszi-e el az időt, azt egy **Grafikus próba a 48,101 mezőn** mutatja meg. Ez a következő lépés.
- Mellékes: a tárgyak távoli, egyszerűbb alakja csak álló kameránál vagy a 3D előtti várakozáskor készül el (`live.js` `detail`, `buildAhead`). Gépen, elkészülésük előtt 51,108-nál 583 ezer háromszög volt 386 ezer helyett. Telefonon nincs igazolva, hogy ez előfordul.
