# Grafikai fokozatok a 3D nézetben

Beállítások → **Látvány** → Alacsony, Közepes, Magas, Ultra vagy [Egyedi](#egyedi). A Magas a test180-ban került be, [külön szakasz](#magas) írja le, az alábbi táblázat és a képek még a másik hármat mutatják. Az alapérték a Közepes. A növények, a sziklák, a tárgyak, az állatok és Crusoe mindhárom fokozaton ugyanolyan alakúak, a fokozatok a felbontásban, a látótávban, az árnyékban és az effektekben térnek el. A Közepes a 0.14-test143 vizét és látótávját tartja meg. A színek mindhárom fokozaton valamivel világosabbak és telítettebbek lettek. A választás a `graphicsQuality` készülékbeállításba kerül. A játékmentés, a játékszabályok és a 2D nézet nem változik.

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
| Teljes fa, ha egy világegység legalább ennyi képpont ([áttűnés](../0.16/LANDSCAPE.md#távoli-növények-és-sziklák)) | 30 | 27 | 23 |
| Fák látótávja | 82 mező | 112 | 126 |
| Fű látótávja | 20 mező | 38 | 50 |

Csak az Ultrában:

- **Víz.** Átlátszó sekély rész homokos fenékkel és fényhálóval, mélységgel változó szín, az ég és a part tükröződése, csipkés hab. A lapályokon vékony, tiszta vízréteg látszik.
- **Fény.** HDR kép, a lombon átszűrődő fénysugarak, érintkezési árnyékok, felhőárnyékok, ragyogás, ellenfényben áttetsző levelek.
- **Növényzet.** Rövid gyep, nagy hasadt levelek a fák és sziklák tövében, avar, homoki hajnalka. Mind díszítés: nem jelölhető ki, és nem változtat a járható mezőkön.
- **Élet és időjárás.** Látható eső cseppgyűrűkkel és tócsákkal, éjjel szentjánosbogarak, nappal lepkék és virágpor.

## Magas

Az Ultra vize, fényei, anyagai és időjárása (`quality.js`, `ultra: true`), a legdrágább részek nélkül:

- nincs sarokárnyék és fénysugár (`shades`), és nincs az Ultra plusz aljnövényzete (`lush`);
- a növények látótávja, részletessége, a rajzpuffer és az árnyéktérkép a Közepesé;
- az árnyéktérkép minden második képnél frissül. Crusoe a kimaradó képen is a helyén találja a saját árnyékát (`shadow-trail.js`, test181), a földre vetett árnyéka egy képpel később követi.
- az Ultra árnyéka a test182 óta szintén minden második képnél frissül.

A híd képén, gépen, árnyékkal együtt 745 ezer háromszög az Ultra 934 ezre helyett. Telefonon (test180, állóban) napsütésben 0 és 3 akadás 42 mp alatt, az Ultrán ugyanott 15 és 13, esőben nincs lényeges különbség ([mérés](../../../planning/PERF_MEASUREMENT.md#test180--magas-grafika-állóban)). Ha az első kép előtt leáll, a játék ugyanúgy Közepesre vált, mint az Ultránál. A választó négy képe ugyanabból a jelenetből készült (`STOPS=Hid`, 915×412, 12 óra).

## Egyedi

A test183-ban került be a felhasználó kérésére. Hat kapcsoló, mindegyik három állással. Először az addig használt fokozat értékeivel indul.

| Kapcsoló | Állások | Mit állít |
|---|---|---|
| Felbontás | Alacsony, Közepes, Magas | A 3D-kép képpontjai |
| Fények és víz | Egyszerű, Szép, Teljes | Szép: az Ultra vize, fényei, esője. Teljes: sarokárnyék és napsugár is |
| Árnyékok | Alacsony, Közepes, Magas | Az árnyék finomsága és hatótávja |
| Növényzet | Ritka, Közepes, Dús | Az alacsony növények sűrűsége és távolsága |
| Látótávolság | Közeli, Közepes, Távoli | Fák, sziklák, részletes talaj, köd |
| Kidolgozás | Alacsony, Közepes, Magas | Modellek és levélrajz részletessége |

- Minden állás a négy kész fokozat valamelyikének értékeit veszi (`customTier` a `quality.js`-ben). `000000` az Alacsony, `101111` a Közepes, `111111` a Magas, `222222` az Ultra. Teszt őrzi.
- A telefon beállításai közt tárolva: `graphicsQuality=custom`, `graphicsParts` (hat számjegy), `frameRate` (60, 45 vagy 30). A játékmentés nem változik.
- Az FPS külön kapcsoló, minden fokozatnál működik.
- Ha az Egyedi nem indul el a telefonon, arra az indításra a Közepes lép be, ahogy a Magasnál és az Ultránál.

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

## Crusoe

![Felül a korábbi Crusoe négy ruhában, alul az új: rongyokban, majd saját készítésű ruhákban](crusoe.jpg)

A korábbi figura nagyjából ötven összetolt gömbből állt. Az új test egyetlen folytonos bőrfelület: váll, mellkas, has, kar, láb, ujjak és lábujjak. Az arc szemhéjat, orrnyerget, bajuszt és rétegelt szakállt kapott, a haj tincsekből áll. A csontváz, a járás és a méretek változatlanok, ezért a ruhák és a tutaj fedélzete ugyanúgy illeszkedik. A nadrág lazán áll a lábon, a rövidnadrág alatt szabad a térd.

A ruhákon látszik, hogy Crusoe maga készítette őket: egyenetlen öltések csontárral és ínnal, foltok más anyagból, rojtos szélek, fűzött bőrcipő, szalmából font szandál, levélkalap. Egyetlen darab nem saját munka: a hajóroncsból származó kabát, az is kopott és foltozott. A földön heverő és a viselt ruha ugyanazokat az öltéseket használja (`needlework.js`).

## Tárgyak, tábor, hajók és állatok

![Berendezett próbatábor az Ultrán](camp.jpg)

![Felül a korábbi tárgyak, alul az újak egy része](objects.jpg)

![Balra a korábbi állatok, jobbra az újak](animals.jpg)

A térkép minden felvehető tárgya, a tábor építményei, a hajók és az állatok új, lekerekített alakot kaptak. A fa, a vászon, a bőr, a szalma, a kő, a fém és a szőr mintáját a felület a tárgy saját irányához igazítva rajzolja (`craft.js`), letöltendő kép nincs hozzá. Az azonosítók, a kijelölhető terület, a fedélzetek magassága és a ládák, tűzhelyek működése nem változott.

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
| `sculpt.js`, `organic.js` | Modellezőkészlet: lapok, csövek, forgástestek, illetve varrat nélküli testek |
| `craft.js`, `coat.js` | A tárgyak anyagai, illetve az állatok szőre, tolla és pikkelye |
| `items.js`, `items-*.js` | A felvehető tárgyak |
| `camp-*.js`, `carpentry.js` | A tábor építményei, a hajók és az ácsmunka közös elemei |
| `structures.js` | A partra sodort hínár és uszadék |
| `beasts.js` | Az állatok |
| `robinson.js`, `anatomy.js`, `mane.js` | Crusoe teste és arca, izmai és bőrének festése, illetve haja és szakálla |
| `needlework.js`, `outfit.js` | Öltések, foltok, csomók, illetve a viselt ruhák varrása |
| `post.js` | Az Ultra képfeldolgozása: tükörkép, árnyalás, fénysugarak, ragyogás, színezés |
| `water.js`, `glint.js` | Az Ultra vize és a közös tükröződés |
| `surface.js` | Levél, kő, fa és talaj Ultra-felülete |
| `draw-order.js`, `detail.js` | Rajzolási sorrend és árnyékvetők, illetve a távoli tárgyak részletessége |
| `mist.js`, `pickups.js` | A köd és a pára, illetve a tárgyak mérete és fényköre |
| `placing.js` | A lerakás világító mezői és lebegő előnézete |
| `lush.js`, `air.js` | Az Ultra növényeinek helye, illetve eső, rovarok, virágpor |
| `GraphicsSettings.java` | A választó és a mentett beállítás |

Ha az Ultra oldal az első képkocka előtt leáll, a játék Közepesre vált, újratölt, és üzenetet ír ki.

## Gyorsítás azonos képpel

- **Rajzolási sorrend** (`draw-order.js`): elöl a közeli növények és tárgyak, utánuk a távoliak, a talaj, a tenger és az ég. A takart képpontok talaj-, víz- és égszámítása elmarad.
- **Árnyék**: az árnyéktérképbe csak az a növény és szikla kerül, amelynek az árnyéka oda vethet. A sziklák árnyéka egy egyszerűbb kőből készül. A növények és a híd a teljes alakjuk árnyékát vetik, mert ott a rövidítés látszott.
- **Távoli tárgyak és állatok** (`detail.js`): ahol egy világegység 32 képpontnál kisebb, a modell körülbelül 40, 14 képpont alatt 30 százaléknyi háromszögből áll. Az alak ugyanabból a leírásból készül, helye, színe és kijelölhető területe változatlan. A határon 12% ráhagyás védi a villogástól. Az egyszerűbb alakok akkor épülnek fel, amikor a kamera áll, ezért séta közben nem okoznak akadást.
- **Talaj a párában** (`terrain-window.js`): ott, ahol a pára a kép 85%-át már elnyeli, negyedannyi háromszög rajzolja a talajt. A két rács varrat nélkül illeszkedik.
- **Felületszámítás**: a zajminták csak ott futnak, ahol a súlyuk nagyobb nullánál (száraz talajon nincs hullámfény, a parttól távol nincs habszámítás).

## Jól látható tárgyak és köd

![Balról: ködös éjszaka korábban és most, a rét délben korábban és most](visible.jpg)

- **Láthatóság** (`pickups.js`): a tárgyak megtartották a méretüket, csak a bogyó, a gomba, a szög, néhány kis kagyló, a puskapor és a kígyók nőttek 15–30%-ot. Az apróságok Crusoe magasságának nagyjából a harmadáig érnek. A fűszálak előtt látszanak, Crusoe, a fák és a sziklák mögött.
- **Fénykör:** 21 mezőn belül telt sárga, sötét szélű kör jelzi a felvehető tárgyat, piros a támadó állatot (alligátor, jaguár, zöld kígyó, boa). A kör a tárgy méretéhez igazodik. Egyetlen rajzolási hívás. A tábor építményei nem kapnak kört.
- **Köd és eső** (`mist.js`, `daylight.js`): a pára a tengerre és az égre is hat, éjjel sötétkék. A sűrű köd Crusoe mögött kezdődik, a közvetlen környezete tiszta marad. Derült időben a pára nem változott.
- **Előre épített modellek** (`live.js`): egy tárgyfajta első megjelenése 40–60 ms-os megakadást okozott séta közben. A modellek álló kameránál, a legközelebbivel kezdve készülnek el. Tíz másodperc állás után a szigetet átszelő séta leghosszabb tárgyfrissítése 57 ms helyett 3 ms volt.

## Mérés

Háromszögek és rajzolási hívások egy képkockában, délben, 915 × 412 képponton:

| Hely | Alacsony | Közepes | Ultra |
|---|---:|---:|---:|
| Kezdőpart | 266 254 · 60 | 401 735 · 74 | 527 728 · 113 |
| Tábor | 410 291 · 69 | 578 891 · 84 | 803 589 · 135 |
| Híd | 298 575 · 61 | 459 673 · 93 | 589 532 · 139 |
| Tutaj | 243 624 · 58 | 370 300 · 72 | 578 191 · 120 |
| Dzsungel | 366 005 · 75 | 564 913 · 100 | 856 816 · 155 |
| Roncs | 283 393 · 69 | 376 226 · 81 | 671 676 · 156 |

Az Alacsony számai azt a képkockát mutatják, amelyikben az árnyék is frissül. Az Ultra hívásaiból 11 a képfeldolgozásé.

A gyorsítás hatása teljes felbontáson: a test148 egy képkockájának számítási ideje a test147-hez képest:

| Hely | Alacsony | Közepes | Ultra |
|---|---:|---:|---:|
| Kezdőpart | −26% | −26% | −19% |
| Tábor | −20% | −8% | −21% |
| Híd | −12% | −29% | −19% |
| Tutaj | −25% | −23% | −19% |
| Dzsungel | −23% | −24% | −21% |
| Roncs | −30% | −26% | −19% |

A mérés Chromium és SwiftShader alatt futott, rögzített órával, a natív HUD nélkül. A képpontok kevesebb mint 1%-a változott. Telefonos sebesség ebből nem következik.

Telefonon a test148 Ultra fokozata álló tájolásban, 90 másodperc alatt átlag 47,5 WebGL-képet rajzolt másodpercenként (átlag 432 ezer háromszög, 0,76-os felbontási skála, hibás átadás nélkül). A mérésbe beleszámított egy 10 másodperces szünet, amikor a játék a háttérben volt. Nélküle körülbelül 53 kép/mp jön ki. A test149 mérőkódja a háttérben töltött időt már kihagyja.

```bash
cd art/island && npm ci && bash tools/build_island.sh && node android.mjs build/android
QUALITY=ultra VIEW=915x412 SCALE=2 NODE_PATH=$(npm root -g) node tools/shoot_android.cjs build/android/island build/layout.csv <mappa> 12
```

## Telefonos próba

- Mindhárom fokozat ugyanazon az útvonalon, álló és fekvő tájolásban: képkockaütem, melegedés, felbontási skála.
- Az Ultra első indulása (árnyalók fordítása) és memóriaigénye, háttérbe küldés után is.
- Átváltás játék közben, nyitott 3D nézetnél.
- Az Ultra vihara a sűrű erdőben.
- Sűrű lomb közvetlenül a kamera előtt: az egymást fedő, átlátszó szélű levelek itt terhelik legjobban a telefont.
- A közeli és a távoli fa váltása séta közben.
- Crusoe járása és arca közelről, mind a négy öltözetben, tutajon és hídon is.
- Sok lerakott tárgy és állat egy helyen: képkockaütem a berendezett táborban.
- Köd, eső és vihar éjjel és nappal, vízparton is.
- A fénykörök láthatósága napsütésben, homokon és fűben.
