# Grafikai fokozatok a 2,5D nézetben

Beállítások → **2,5D grafika** → Alacsony, Közepes vagy Ultra. Az alapérték a Közepes. A növények és a sziklák mindhárom fokozaton ugyanolyan alakúak, a fokozatok a felbontásban, a látótávban, az árnyékban és az effektekben térnek el. A Közepes a 0.14-test143 vizét és látótávját tartja meg. A színek mindhárom fokozaton valamivel világosabbak és telítettebbek lettek. A választás a `graphicsQuality` készülékbeállításba kerül. A játékmentés, a játékszabályok és a 2D nézet nem változik.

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
| Teljes fa, azon túl ritkább rács ugyanazzal az alakkal | 5 mezőig | 7 | 9 |
| Fák látótávja | 52 mező | 64 | 64 |

Csak az Ultrában:

- **Víz.** Átlátszó sekély rész homokos fenékkel és fényhálóval, mélységgel változó szín, az ég és a part tükröződése, csipkés hab. A lapályokon vékony, tiszta vízréteg látszik.
- **Fény.** HDR kép, a lombon átszűrődő fénysugarak, érintkezési árnyékok, felhőárnyékok, ragyogás, ellenfényben áttetsző levelek.
- **Növényzet.** Rövid gyep, nagy hasadt levelek a fák és sziklák tövében, avar, homoki hajnalka. Mind díszítés: nem jelölhető ki, és nem változtat a járható mezőkön.
- **Élet és időjárás.** Látható eső cseppgyűrűkkel és tócsákkal, éjjel szentjánosbogarak, nappal lepkék és virágpor.

## Tájanként más erdő

![Mély dzsungel, esőfa-liget, tavi szigetek, lángfás sziget, hegyvidék, homokos part](regions.jpg)

| Táj | Jellemző fák |
|---|---|
| Homokos part, lapály | kókuszpálma, mandulafa, pandánusz |
| Mély dzsungel (északnyugati medence) | páfrányfa, magas mandulafa, banán, utazók pálmája, bambusz |
| Öböl a tábornál | mandulafa, esőfa, banán |
| Tavi szigetek | támasztógyökeres pandánusz, utazók pálmája, páfrányfa |
| Középső liget | terebélyes esőfa, virágok, magas fű |
| Nyugati és északi erdő | esőfa, mandulafa, karcsú fa |
| Hegyvidék | karcsú fa, páfrányfa |
| Délkeleti sziget | piros virágú lángfa, esőfa |

A fák helyét továbbra is a közös térkép adja, a táj csak a fajt, az aljnövényzetet és a talaj árnyalatát választja. A járható mezők, a kitermelhető fa és a 2D nézet nem változik. A tájak határa és fajlistája a [`biomes.js`](../../../../art/island/biomes.js) fájlban van.

![Ugyanaz a fa 14, 9 és 4 mezőről](tree-distance.jpg)

Egy fa minden távolságból ugyanolyan alakú. Korábban a kód minden fát külön összenyomott vagy megnyújtott, három lombszélességre szabott át, és messzebb más lombbal cserélt le. Ez megszűnt: a távoli változat ugyanazokat a leveleket rajzolja kevesebb háromszögből.

A homok foltos zaja és a magányos fűcsomók eltűntek, a fű színe a talajéhoz igazodik. A kis szigeteknél a térkép szélén levő part habja nem húzódik ki csíkban a tengerre.

## Kerek növények és sziklák

A levél körvonalát nem háromszögek adják, hanem egy festett, átlátszó szélű kép. A növény ívelt lapokból áll, ezeken vannak a festett levelek. A törzs, az ág és a szár sima cső. A levélkép az oldal indulásakor egyszer készül el, letöltendő fájl nincs hozzá.

A sziklák letört lapú tömbök. A felszínüket egy indításkor festett, varrat nélkül ismétlődő kép adja: letört lapok, gödrök, szemcse (`stone-paint.js`). Vonalat nem rajzolunk rájuk, mert a korábbi repedésminta csíknak látszott. A letörések mérete minden kövön azonos, így a nagy szikla nem felnagyított kavics. Moha a tövükön és a tetejük mélyedéseiben nő, a kövek színe egyenként tér el. Az új szikla az eredeti kő befoglaló méretén belül marad.

## Felépítés

A fokozat a WebGL-oldal címében jut el a megjelenítőhöz (`index.html?quality=ultra`), átváltáskor az oldal újratölt, a kameraállás megmarad. A számértékek egy helyen, a [`quality.js`](../../../../art/island/quality.js) fájlban vannak.

| Fájl | Tartalom |
|---|---|
| `quality.js` | A három fokozat értékei |
| `leaf-paint.js` | A levelek, pálmaágak, fűszálak és virágok festése egy közös képre |
| `biomes.js` | A tájak helye, fái, aljnövényzete és talajszíne |
| `trees.js` | A kilenc lombos fafaj, közeli és távoli változatban |
| `plant-shapes.js` | Pálma, bambusz és az alacsony növények, valamint a közös rajzolóelemek |
| `leaf-cards.js` | A levélkép kivágása és színezése, az árnyékban is |
| `boulder.js` | A sziklák alakja és felülete |
| `stone-paint.js` | A letört kőfelszín festett domborzata |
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
| Kezdőpart | 343 212 · 58 | 419 888 · 72 | 516 124 · 109 |
| Tábor | 483 811 · 66 | 606 151 · 81 | 811 713 · 130 |
| Híd | 388 866 · 60 | 508 994 · 90 | 588 014 · 135 |
| Tutaj | 281 606 · 56 | 377 642 · 70 | 555 322 · 117 |
| Dzsungel | 451 408 · 72 | 607 836 · 97 | 891 028 · 152 |
| Roncs | 285 425 · 67 | 352 101 · 79 | 587 000 · 153 |

Az Alacsony számai azt a képkockát mutatják, amelyikben az árnyék is frissül. Az Ultra hívásaiból 11 a képfeldolgozásé.

A test143 a dzsungelben 745 189 háromszöget rajzolt 94 hívással, a Közepes most 607 836-ot 97 hívással. A Híd az egyetlen hely, ahol a Közepes többet rajzol nála (508 994 a korábbi 423 671 helyett). A mérés Chromium és SwiftShader alatt futott, rögzített órával, a natív HUD nélkül. Telefonos sebesség ebből nem következik.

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
