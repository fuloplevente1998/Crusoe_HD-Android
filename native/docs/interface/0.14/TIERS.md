# Grafikai fokozatok a 2,5D nézetben

Beállítások → **2,5D grafika** → Alacsony, Közepes vagy Ultra. Az alapérték a Közepes, ez a 0.14-test143 látványa. A választás a `graphicsQuality` készülékbeállításba kerül. A játékmentés, a játékszabályok és a 2D nézet nem változik.

![Ugyanaz a híd: felül Alacsony, középen Közepes, alul Ultra](tiers-bridge.jpg)

![Dzsungel a tónál: Alacsony, Közepes, Ultra](tiers-jungle.jpg)

![Ultra: reggel a Ködszigeten, alkonyat a hídnál, éjszaka a tábornál, vihar a tónál](tiers-ultra-day.jpg)

## Mi a különbség?

| | Alacsony | Közepes (test143) | Ultra |
|---|---|---|---|
| Képpontarány, legfeljebb | 1,25 | 1,75 | 2 |
| Rajzpuffer, legfeljebb | 1,0 M képpont | 2,3 M | 2,6 M |
| Automatikus felbontáscsökkentés | 85%, 70% | 88%, 75% | 88%, 76%, 64% |
| Árnyéktérkép | 512, minden második képkocka | 1024 | 2048, közel 1,8-szoros kiterjedés |
| Külön hajtás- és levélréteg a fákon | nincs | 29 és 22 egységig | 36 és 27 egységig, a hajtások árnyékot is vetnek |
| Fák látótávja | 52 mező | 64 | 64 |

Csak az Ultrában:

- **Víz.** Átlátszó sekély rész homokos fenékkel és fényhálóval, mélységgel változó szín, az ég és a part tükröződése, csipkés hab. A lapályokon vékony, tiszta vízréteg látszik.
- **Fény.** HDR kép, a lombon átszűrődő fénysugarak, érintkezési árnyékok, felhőárnyékok, ragyogás, ellenfényben áttetsző levelek.
- **Növényzet.** Rövid gyep, nagy hasadt levelek a fák és sziklák tövében, avar, homoki hajnalka. Mind díszítés: nem jelölhető ki, és nem változtat a járható mezőkön.
- **Élet és időjárás.** Látható eső cseppgyűrűkkel és tócsákkal, éjjel szentjánosbogarak, nappal lepkék és virágpor.

## Felépítés

A fokozat a WebGL-oldal címében jut el a megjelenítőhöz (`index.html?quality=ultra`), átváltáskor az oldal újratölt, a kameraállás megmarad. A számértékek egy helyen, a [`quality.js`](../../../../art/island/quality.js) fájlban vannak.

| Fájl | Tartalom |
|---|---|
| `quality.js` | A három fokozat értékei |
| `post.js` | Az Ultra képfeldolgozása: tükörkép, árnyalás, fénysugarak, ragyogás, színezés |
| `water.js`, `glint.js` | Az Ultra vize és a közös tükröződés |
| `surface.js` | Levél, kő, fa és talaj Ultra-felülete |
| `lush.js`, `air.js` | Az Ultra növényei, illetve eső, rovarok, virágpor |
| `GraphicsSettings.java` | A választó és a mentett beállítás |

Ha az Ultra oldal az első képkocka előtt leáll, a játék Közepesre vált, újratölt, és üzenetet ír ki.

## Mérés

Háromszögek és rajzolási hívások egy képkockában, délben, 915 × 412 képponton:

| Hely | Alacsony | Közepes | Ultra |
|---|---:|---:|---:|
| Kezdőpart | 346 297 · 53 | 415 857 · 68 | 579 642 · 106 |
| Tábor | 464 275 · 60 | 699 643 · 75 | 1 115 700 · 121 |
| Híd | 338 193 · 55 | 423 671 · 83 | 556 684 · 128 |
| Tutaj | 264 089 · 53 | 463 433 · 66 | 861 441 · 113 |
| Dzsungel | 493 876 · 66 | 745 189 · 94 | 1 300 269 · 149 |
| Roncs | 307 555 · 66 | 499 406 · 81 | 900 663 · 153 |

Az Alacsony számai azt a képkockát mutatják, amelyikben az árnyék is frissül. Az Ultra hívásaiból 11 a képfeldolgozásé.

A Közepes képei képpontra azonosak a test143 forrásából (`5b364be`) készített csomaggal hat helyszínen, délben, alkonyatkor és viharban, összesen 18 képpáron. A mérés Chromium és SwiftShader alatt futott, rögzített órával, a natív HUD nélkül. Telefonos sebesség ebből nem következik.

```bash
cd art/island && npm ci && bash tools/build_island.sh && node android.mjs build/android
QUALITY=ultra VIEW=915x412 SCALE=2 NODE_PATH=$(npm root -g) node tools/shoot_android.cjs build/android/island build/layout.csv <mappa> 12
```

## Telefonos próba

- Mindhárom fokozat ugyanazon az útvonalon, álló és fekvő tájolásban: képkockaütem, melegedés, felbontási skála.
- Az Ultra első indulása (árnyalók fordítása) és memóriaigénye, háttérbe küldés után is.
- Átváltás játék közben, nyitott 2,5D nézetnél.
- Az Ultra vihara a sűrű erdőben.
