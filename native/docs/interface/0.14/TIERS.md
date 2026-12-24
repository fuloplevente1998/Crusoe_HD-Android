# Grafikai fokozatok a 2,5D nézetben

Beállítások → **2,5D grafika** → Alacsony, Közepes vagy Ultra. Az alapérték a Közepes. A növények és a sziklák mindhárom fokozaton ugyanolyan kerekek, a fokozatok a felbontásban, a látótávban, az árnyékban és az effektekben térnek el. A Közepes a 0.14-test143 fényeit és vizét tartja meg. A választás a `graphicsQuality` készülékbeállításba kerül. A játékmentés, a játékszabályok és a 2D nézet nem változik.

![Ugyanaz a híd: felül Alacsony, középen Közepes, alul Ultra](tiers-bridge.jpg)

![Dzsungel a tónál: Alacsony, Közepes, Ultra](tiers-jungle.jpg)

![Ultra: a tutajnál délben, alkonyatkor és éjjel, valamint eső a hídnál](tiers-ultra-day.jpg)

## Mi a különbség?

| | Alacsony | Közepes | Ultra |
|---|---|---|---|
| Képpontarány, legfeljebb | 1,25 | 1,75 | 2 |
| Rajzpuffer, legfeljebb | 1,0 M képpont | 2,3 M | 2,6 M |
| Automatikus felbontáscsökkentés | 85%, 70% | 88%, 75% | 88%, 76%, 64% |
| Árnyéktérkép | 512, minden második képkocka | 1024 | 2048, közel 1,8-szoros kiterjedés |
| Festett levélkép oldala | 1024 képpont | 2048 | 2048 |
| Teljes fa, azon túl egyszerűbb alak | 6 mezőig | 9 | 12 |
| Fák látótávja | 52 mező | 64 | 64 |

Csak az Ultrában:

- **Víz.** Átlátszó sekély rész homokos fenékkel és fényhálóval, mélységgel változó szín, az ég és a part tükröződése, csipkés hab. A lapályokon vékony, tiszta vízréteg látszik.
- **Fény.** HDR kép, a lombon átszűrődő fénysugarak, érintkezési árnyékok, felhőárnyékok, ragyogás, ellenfényben áttetsző levelek.
- **Növényzet.** Rövid gyep, nagy hasadt levelek a fák és sziklák tövében, avar, homoki hajnalka. Mind díszítés: nem jelölhető ki, és nem változtat a járható mezőkön.
- **Élet és időjárás.** Látható eső cseppgyűrűkkel és tócsákkal, éjjel szentjánosbogarak, nappal lepkék és virágpor.

## Kerek növények és sziklák

A levél körvonalát nem háromszögek adják, hanem egy festett, átlátszó szélű kép. A növény néhány ívelt lapból áll, ezeken vannak a festett levelek, az árnyékolás pedig az egész lombon puhán fut végig. A törzs, az inda és a szár sima cső. A levélkép az oldal indulásakor egyszer készül el, letöltendő fájl nincs hozzá.

A sziklák lekerekített tömbök. A korábbi repedés- és érrajz kikerült, mert a sima kövön csíknak látszott, helyette foltos kőszín, moha és zuzmó van. Az új szikla az eredeti kő befoglaló méretén belül marad. Robinson, az állatok, a tárgyak, a tutaj és a híd a korábbi modellek.

## Felépítés

A fokozat a WebGL-oldal címében jut el a megjelenítőhöz (`index.html?quality=ultra`), átváltáskor az oldal újratölt, a kameraállás megmarad. A számértékek egy helyen, a [`quality.js`](../../../../art/island/quality.js) fájlban vannak.

| Fájl | Tartalom |
|---|---|
| `quality.js` | A három fokozat értékei |
| `leaf-paint.js` | A levelek, pálmaágak, fűszálak és virágok festése egy közös képre |
| `plant-shapes.js` | Minden növény alakja, közeli és távoli változatban |
| `leaf-cards.js` | A levélkép kivágása és színezése, az árnyékban is |
| `boulder.js` | A sziklák alakja és felülete |
| `post.js` | Az Ultra képfeldolgozása: tükörkép, árnyalás, fénysugarak, ragyogás, színezés |
| `water.js`, `glint.js` | Az Ultra vize és a közös tükröződés |
| `surface.js` | Levél, kő, fa és talaj Ultra-felülete |
| `lush.js`, `air.js` | Az Ultra növényeinek helye, illetve eső, rovarok, virágpor |
| `GraphicsSettings.java` | A választó és a mentett beállítás |

Ha az Ultra oldal az első képkocka előtt leáll, a játék Közepesre vált, újratölt, és üzenetet ír ki.

## Mérés

Háromszögek és rajzolási hívások egy képkockában, délben, 915 × 412 képponton:

| Hely | Alacsony | Közepes | Ultra |
|---|---:|---:|---:|
| Kezdőpart | 335 916 · 53 | 399 330 · 65 | 507 226 · 100 |
| Tábor | 446 683 · 60 | 550 613 · 71 | 818 109 · 115 |
| Híd | 365 626 · 55 | 462 212 · 83 | 559 540 · 126 |
| Tutaj | 265 810 · 53 | 372 850 · 62 | 607 340 · 107 |
| Dzsungel | 445 328 · 66 | 606 090 · 90 | 917 234 · 143 |
| Roncs | 297 129 · 66 | 384 235 · 79 | 666 314 · 148 |

Az Alacsony számai azt a képkockát mutatják, amelyikben az árnyék is frissül. Az Ultra hívásaiból 11 a képfeldolgozásé.

A test143 a dzsungelben 745 189 háromszöget rajzolt 94 hívással, a Közepes most 606 090-et 90 hívással. A Híd az egyetlen hely, ahol a Közepes többet rajzol nála (462 212 a korábbi 423 671 helyett). A levélkép festése a tesztgépen 0,37 másodperc. A mérés Chromium és SwiftShader alatt futott, rögzített órával, a natív HUD nélkül. Telefonos sebesség ebből nem következik.

```bash
cd art/island && npm ci && bash tools/build_island.sh && node android.mjs build/android
QUALITY=ultra VIEW=915x412 SCALE=2 NODE_PATH=$(npm root -g) node tools/shoot_android.cjs build/android/island build/layout.csv <mappa> 12
```

## Telefonos próba

- Mindhárom fokozat ugyanazon az útvonalon, álló és fekvő tájolásban: képkockaütem, melegedés, felbontási skála.
- Az Ultra első indulása (árnyalók fordítása) és memóriaigénye, háttérbe küldés után is.
- Átváltás játék közben, nyitott 2,5D nézetnél.
- Az Ultra vihara a sűrű erdőben.
- Sűrű lomb közvetlenül a kamera előtt: az egymást fedő, átlátszó szélű levelek itt terhelik legjobban a telefont.
- A közeli és a távoli fa váltása séta közben.
