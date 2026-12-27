# Telefonos teljesítménymérés

A mérő a **Crusoe TESZT** (`.test`) és a `.qatest` csomagban érhető el, a rendes játékban nem jelenik meg.

1. Szünet → **Teszt** fül → „Teszt: FPS-mérés indítása”.
2. Játssz 90 másodpercig ott, ahol akadni szokott. Az eredmény magától megjelenik.
3. „Eredmény másolása”, és elküldeni.

A jelentés a felső réteg (`PerfMeter`) és a 3D nézet (`art/island/perf.js`) képkockáit külön adja meg. A 3D résznél látszik, hogy a program melyik része mennyi időt vitt, hány akadás volt 40 ms felett, mi okozta, és melyik mezőn történt. A „grafikus chip / rendszer” azt jelenti, hogy a várakozás nagy része nem a saját kódunkban telt.

**Telefon nélkül:** `art/island/tools/walk.cjs` végigsétál a térképen, és ugyanezt a jelentést adja. A kirajzolást kihagyja, ezért csak a saját kód okozta akadásokat mutatja, FPS-ígéretnek nem használható. `SLOWDOWN=4` lassabb processzort utánoz.

## Eddigi javítások (1.02)

- A tárgyfajták első elkészítése séta közben 100–200 ms-os megállást okozott lassított processzoron. Most a kezdőlap, a 2D nézet és a nyitott panelek alatt készülnek el (`viewer.js` `whileIdle`).
- A növények kiválogatása tömbönként halad, összehasonlító rendezés és ideiglenes tömbök nélkül (`world.js` `center`).
- Indulás: a modellek és a festett minták segédszálakon készülnek (`ahead.js`, `helper.js`), a shaderek egymás mellett fordulnak, a lap addig `wait` választ ad (`IslandRenderer.waits`). Harmadolt sebességű processzoron 13,1 mp helyett 7,4 mp. Ha a segédszál nem indul, minden a régi úton készül.
- A levélerek élsimítása a segédszálon árnyalatnyit más (a képpontok legfeljebb 0,2%-án látható mértékű), minden más modell és minta bitre azonos.
- A növényválogatás után a látvány nem változott: `tools/shoot_android.cjs` képei a három fokozaton képpontra egyeznek a korábbi változattal.

## Mérés telefonon: test158, Samsung SM-A576B, Ultra, 120 Hz

3D 35 FPS (közép 27,9 ms, p95 48,2), saját munka 9,8 ms, a 40 ms feletti képkockák 99,8%-a grafikus chip vagy rendszer. A felbontás már a legkisebb léptéken állt. A felső réteg 92-szer rajzolódott másodpercenként.

- test159: a felső réteg a 3D képkockához igazodik (`IslandRenderer.pacing`), a jelentés bontja a várakozást (`PerfReport.waits`), és a **Grafikus próba** (`trials.js`) részenként megméri a látvány árát. A következő gyorsítást ennek eredménye dönti el.
- Az eredmény ablaka csak a saját **Bezárás** gombjával zárható, és a **Teszt: Utolsó mérés eredménye** gombbal újra megnyitható (`crusoe-perf` beállítás, nem a játékmentés része).

## Mérés telefonon: Ultra, a test165 előtt

3D 37,7 FPS, átlag 894 ezer, legfeljebb 1,429 millió háromszög, felbontás 64%, 343 akadás 40 ms felett (98,5% grafikus chip vagy rendszer).
Cél: 60 FPS, 450–600 ezer háromszög, 80–100% felbontás, 50 alatti akadás.

**test165, mindhárom fokozat:**

- A növények és sziklák hamarabb váltanak a távolabbi alakjukra (`quality.js` `detail`). A látótáv nem változott.
- A növények árnyékát az egyszerűbb alakjuk veti, és az árnyék miatt nem rajzolódik ki a teljes alak (`draw-order.js` `withShade`, `world.js`). A közeli tárgyaknál ugyanígy (`castSimple`, `live.js`).
- A képen kívüli, csak árnyékot vető tárgyak az egyszerűbb alakjukat használják.
- Ha a felbontás lejjebb lép, a formák is hamarabb egyszerűsödnek (`resolution.js` `detail`).
- Ultra: 2× élsimítás 4× helyett (`post.js` `SAMPLES`); a Grafikus próba a 4× változatot is megméri.

Háromszög a tíz mérőhely átlagában, 360×780-as képen, árnyékkal együtt (számítógépen számolva, nem FPS):

| Fokozat | Előtte | Utána |
| --- | --- | --- |
| Ultra | 624 ezer | 400 ezer |
| Közepes | 386 ezer | 273 ezer |
| Alacsony | 194 ezer | 150 ezer |

A telefonon nagyobb a kép, ezért ott több a háromszög. A dombok mögötti növények kihagyása nem készült el. Az FPS-hez új telefonos mérés kell, ugyanott, ahol az előző készült.

## Mérés telefonon: test165, Samsung SM-A576B, Ultra, 120 Hz

| | Előtte | test165 | Cél |
| --- | --- | --- | --- |
| 3D FPS | 37,7 | 41,9 | 60 |
| Háromszög, átlag | 894 ezer | 504 ezer | 450–600 ezer |
| Háromszög, legtöbb | 1,429 millió | 789 ezer | |
| Felbontás | 64% | 64% | 80–100% |
| Akadás 40 ms felett | 343 | 385 | 50 alatt |

Képkocka: közép 20,2 ms, p95 45,6 ms. Saját munka: közép 7,8 ms. 385 akadásból 376 a grafikus chip vagy rendszer.
Mindkét mérés esőben készült, a korábbiak szárazban. Az eső (cseppek, vízgyűrűk, tükröződés) Ultrán külön terhelés, ezért csak azonos időjárású mérések vethetők össze.
A háromszögek 44%-os csökkenése csak 11% FPS-t hozott, tehát nem ezek a fő korlát. A következő lépést a **Grafikus próba** eredménye döntse el.

**Grafikus próba, test165, állva:** teljes kép 18,5 és 16,5 ms, teljes felbontáson 27,7 ms, árnyékfrissítés nélkül 15,9 ms. Minden más 16,3–17,1 ms. A 64%-os kép így már 60 FPS körül jár, a különbségek a mérési hibán belül vannak.

## test166

- **Hiba:** a fej magasságát követő kamera (`follow.js`) képkockánként kerekítési hibányit mozgatta a vetítést. A `world.js` `center` ezt új nézetnek vette, és minden képkockában újraválogatta és újraküldte az összes növényt.
- **Javítás:** `rounds.js` a vetítés eltolását fordulásnak számolja, a növényeket öt csoportra osztja, és egy képkockában lehetőleg csak egyet válogat. Egyik csoport sem használható a saját tartalékán túl (`rounds.test.mjs`), az alakváltás tartaléka a távolsághoz igazodik (`levels.js` `slackAt`).
- Számítógépen, sétával (`walk.cjs`, Ultra): növények és talaj 1,5 → 0,4 ms, saját munka 3,4 → 2,1 ms. A kép a teljes válogatáséval megegyezik.
- A Grafikus próba teljes felbontáson mér, a kamera közben körbefordul, a teljes kép háromszor szerepel. A jelentés első sora a telefon melegedését is mutatja (`melegedés 0/6`).

## Grafikus próba, test167: Ultra, teljes felbontás, melegedés 0/6

Teljes kép 29,6 / 26,0 / 26,0 ms, álló kamerával 24,9. Nélküle: árnyékfrissítés 24,3; élsimítás 23,0; sarkok árnyéka és napsugarak 20,2; minden fényhatás és élsimítás 14,9; növények és sziklák 22,5; talaj és víz 20,6; tárgyak 25,9. 80%-os felbontáson 19,2, 50%-on 11,8 ms.
A fényhatások és az élsimítás együtt kb. 11 ms, ebből a sarkok árnyéka és a napsugarak kb. 6 ms.

**test168:** a sarkok árnyéka a fele méretű távolságképet olvassa a teljes mélység helyett, a napsugarak negyed méretben számolódnak, a simítás soronként, majd oszloponként fut: 50 olvasás helyett 23 (`post.js`). Eltérés a régi képtől nappal, este, éjjel, viharban és a kunyhóban átlagosan 1/255 alatt, eltolódás nélkül. Következő jelölt: a talaj és a víz (5–6 ms).

## test168 telefonon: Ultra, éjjel, melegedés 0/6

| Mérés | Száraz idő | Eső |
| --- | --- | --- |
| Hossz | 16,0 mp | 24,3 mp |
| 3D FPS | 50,4 | 42,6 |
| Képkocka közép / p95 | 17,1 / 35,3 ms | 17,5 / 43,4 ms |
| Akadás (40 ms felett) | 16 | 120 |
| Saját munka közép | 7,1 ms | 7,8 ms |
| Háromszög átlag | 471e | 471e |
| Lépték átlag | 0,65 | 0,64 |

A két mérés rövid és nem ugyanazon az útvonalon készült. Az akadások mind a grafikus chip / rendszer oldalán voltak.

Grafikus próba, teljes felbontás, más helyszínen, mint a test167 próbája: teljes kép 31,6 / 28,2 / 27,3 ms, álló kamerával 27,7. Nélküle: árnyékfrissítés 24,9; élsimítás 23,2; sarkok árnyéka és napsugarak 24,1; minden fényhatás és élsimítás 21,4; növények és sziklák 17,1; talaj és víz 26,0; tárgyak 26,5. 80%-on 20,7, 50%-on 14,0 ms.
A sarkok árnyéka és a napsugarak ára így kb. 3,5 ms a korábbi 6 helyett. Itt a növények a legdrágábbak (kb. 10 ms): ez a következő jelölt.

**test169:** a dombokon emelkedő kamera látószöge hajszálnyit változik, és ettől minden képkockában újraválogatódtak a növények (`rounds.js`, `world.js`): gépen, mozgó magasságú kamerával 1,9 → 0,5 ms. Esőben a tócsák nem számolják a tengerfenék fényhálóját, a nyílt víz a parti habot, és a nem látszó cseppek nem rajzolódnak (`surface.js`, `water.js`, `air.js`). Eltérés négy helyszínen átlagosan legfeljebb 0,006/255.

## Bejárás magától (test170-től)

Szünet → Teszt → „Teszt: Bejárás magától (5 perc)”, a szigeten, 3D nézetben, a szabadban. A test181 a sűrű növényzet elől, 43,90-ből indul (a test179–180 a test172 helyéről, 36,142-ből), addig Crusoe helye nem számít (előtte a saját helyéről indult). Onnan legfeljebb 50 lépésre elsétál szabad talajon, majd ugyanazon az úton vissza. A test170–171 három köre napsütés, eső és éjszaka volt, a test172-é napon és esőben 120 és 60 Hz, a test173-tól újra az első három. Ugyanonnan indítva mindig ugyanaz az út (`TestWalk.java`), ezért a változatok összevethetők. A kamera magassága és távolsága kötött.
Csak a kép sétál (`walk-trial.js`): a játék addig áll, a mentett állapot, az idő és az időjárás nem változik. Megnyitott ablak alatt a mérés vár, a gomb közben leállítja. Az eredmény elején körönként egy sor áll (FPS, p95, akadás, lépték), alatta a részletek.

### Első bejárás: test170, SM-A576B, Ultra, melegedés 2/6, innen: 65,104 (63 mező)

| Kör | FPS | közép / p95 / p99 ms | Akadás (kb. 45 mp) | Saját munka közép | Háromszög átlag | Lépték átlag |
| --- | --- | --- | --- | --- | --- | --- |
| Napsütés | 60,9 | 15,8 / 33,8 / 43,2 | 72 | 3,8 ms | 437e | 0,73 |
| Eső | 59,1 | 15,9 / 35,0 / 50,0 | 88 | 3,9 ms | 430e | 0,71 |
| Éjszaka | 59,5 | 16,1 / 33,6 / 43,0 | 51 | 4,0 ms | 426e | 0,73 |

A 211 akadásból 204 a grafikus chip / rendszer oldalán volt. A bejárás alatt a játék számításai állnak, ezért a valódi játék ennél valamivel lassabb lehet. A cél (80–100% felbontás, 90 mp alatt 50-nél kevesebb akadás) még nincs meg.

### Közepes, test170, melegedés 2/6, innen: 64,103 (63 mező)

| Kör | FPS | közép / p95 / p99 ms | Akadás (kb. 45 mp) | Háromszög átlag | Lépték átlag |
| --- | --- | --- | --- | --- | --- |
| Napsütés | 65,8 | 13,0 / 33,8 / 46,3 | 69 | 243e | 0,81 |
| Eső | 61,9 | 14,4 / 35,0 / 44,6 | 87 | 256e | 0,89 |
| Éjszaka | 63,2 | 15,4 / 31,9 / 40,7 | 35 | 250e | 0,87 |

Majdnem fele annyi háromszöggel is közel annyi az akadás, mint Ultrán: valószínűleg az ütem a baj, nem a részletesség. A „Crusoe és minijáték” 15 akadása (30–47 ms) abban a szakaszban volt, ahol a felbontás vált.

**test171:** `FramePace.java`: 120 Hz-en minden második képernyőfrissítésre készül kép (60 és 90 Hz-en mindegyikre), a Grafikus próba alatt nincs korlát. `resolution.js`: ha a finomabb felbontás 20 mp-en belül nem bírta, a következő próba egyre később jön (6 → 12 → 24 mp). A mérő külön sorban írja a „felbontás váltása” idejét: ez igazolja vagy cáfolja a megakadások okát.

### Ultra, test171, melegedés 2/6, innen: 73,115 (64 mező)

| Kör | FPS | közép / p95 / p99 ms | Akadás (kb. 45 mp) | Kész kép átlag | Lépték átlag |
| --- | --- | --- | --- | --- | --- |
| Napsütés | 54,8 | 16,8 / 27,4 / 43,0 | 41 | 23,5 ms | 0,66 |
| Eső | 54,5 | 16,8 / 26,9 / 46,5 | 47 | 24,4 ms | 0,64 |
| Éjszaka | 55,0 | 16,8 / 27,4 / 43,2 | 38 | 23,4 ms | 0,64 |

A test170-hez képest 211 helyett 126 akadás, a kész kép 37 helyett 24 ms alatt ér ki, de 60 helyett 55 FPS és 0,72 helyett 0,65-ös lépték. A kezdőhely nem ugyanaz. A „Crusoe és minijáték” megakadásai eltűntek (legfeljebb 1 ms), a felbontás váltása 10-11 ms.
Az ok: ami egy frissítést késett, azt a szigorú ütem nem engedte behozni, az átlag 18 ms fölé nőtt, és a felbontás alul maradt. **test172:** egy frissítésnyi késést a következő kép behoz, többet nem (`FramePace.java`).

### Mélyebb vizsgálat a test171 után

- **A 3D-kép nincs túlterhelve.** A bejárt út 12 pontján egy képpontot 1,2–1,8-szer színez a chip (gépen számolva, eldobott képpontok nélkül), kiugró tárgy nincs. Az akadós helyeken (67,105 – 50,90) kb. kétszer annyi a növény, mint máshol.
- **A kijelző többször rajzolódik újra, mint ahány 3D-kép készül:** a test168 mérésében 105, illetve 50 másodpercenként. Az ujj minden mozdulata (`ThumbControls`, `GameView`) újrarajzoltatta a teljes ablakot; a magától sétáló mérésben ez nem látszik.
- 120 Hz-en a kezelőfelület és a 3D-kép külön frissítésre is eshet, ekkor egy 3D-képhez kétszer áll össze az ablak.

**test172:** érintésre nem rajzol külön, ha a 3D úgyis új képet ad (`GameView.touched`). A bejárás négy köre: nap 120 Hz, nap 60 Hz, eső 60 Hz, eső 120 Hz (a sorrend kiegyenlíti a melegedést). Az eredmény végén körönként ott van, hányszor állt össze a kijelző, mennyi ideig dolgozott rajta a chip, és mennyit várt a játék a 3D-re. Ez alapján dől el, hogy 3D-ben 60 Hz legyen-e az alap.

### test172 a telefonon (Ultra, 36,142-ből, 59 mező oda és vissza)

| Kör | FPS | p95 | p99 | Akadás | Lépték | Összerakva |
| --- | --- | --- | --- | --- | --- | --- |
| Nap, 120 Hz | 58,4 | 23,4 ms | 34,8 ms | 12 | 0,75 | 85/mp |
| Nap, 60 Hz | 59,3 | 18,1 ms | 20,8 ms | 5 | 0,78 | 59/mp |
| Eső, 60 Hz | 59,1 | 18,3 ms | 25,6 ms | 10 | 0,77 | 59/mp |
| Eső, 120 Hz | 57,9 | 24,7 ms | 36,5 ms | 10 | 0,77 | 85/mp |

Más hely, mint a test170–171 (65,104 és 73,115), ezért azokkal nem vethető össze. A 60 Hz mindkét időben egyenletesebb, ezért a 3D-ben az lett az alap (`ScreenRate`).

Mind a négy kör a 15,127 körül akadt. Gépen követve: ott fordul a kamera, és közben szinte minden második képnél új talajlista készül (0,34 MB egy 7 MB-os tárolóba), a növények helyei pedig 1–2 MB-os tárolókba íródnak, miközben a chip az előző képhez még olvassa őket.

**test173:**
- `refill.js`: a talaj és a növények listája három, szükséges méretű tárolót vált, tehát sosem abba ír, amelyet a chip még olvas. A kép változatlan.
- **Szemcsés talaj és fű** (a felhasználó képei): a domborítás (`embossed`, `dFdx`) 2×2 képpontonként számol, a képpontnyi szemcséből sötét kockák lettek. A 1.01-ben is megvolt, alacsony léptéknél tűnt fel. A talaj domborulata a rajz lágyabb szintjéből készül, a levélerezet csak nagyban festett levélen látszik, a ruha szövése csak közelről (`surface.js`, `craft.js`).
- A felbontás fele akkora fokokban vált (Ultra: 1 / 0,94 / 0,88 / 0,82 / 0,76 / 0,7 / 0,64), és egy-egy megakadás miatt már nem megy lejjebb (`resolution.js`).
- A bejárás újra három kör: napsütés, eső, éjszaka.

### test173 a telefonon (Ultra, 28,134-ből, 54 mező, melegedés 2/6)

| Kör | FPS | p95 / p99 / leghosszabb | Akadás | Saját munka közép | Lépték |
| --- | --- | --- | --- | --- | --- |
| Napsütés (álló) | 58,7 | 20,0 / 30,4 / 107 ms | 4 | 5,2 ms | 0,64 |
| Eső (fekvő) | 58,3 | 19,9 / 32,9 / 138 ms | 5 | 5,3 ms | 0,64 |
| Éjszaka (fekvő) | 58,8 | 19,7 / 31,9 / 59 ms | 1 | 5,4 ms | 0,64 |

**A felhasználó szerint az utolsó 4–5 build rosszabb lett.** Szemcse még van, kevesebb; enyhe fordulásnál és kameraforgatásnál jobban észrevehető az akadás.

## Átadás: hol tart az Ultra gyorsítása

Mi változott és mit mért a telefon, buildenként: [PERF_VERSIONS.md](PERF_VERSIONS.md). Nyers jelentések: [perf](perf).

A kezdőhelyek különböztek, ezért a buildek számai csak nagyságrendre hasonlíthatók.

**Telefonon igazolt**
- A háromszögek 894 ezerről 504 ezerre csökkentek (test165), de ez csak 11% FPS-t hozott: nem ez a fő korlát.
- 40 ms feletti akadás a bejárás köreiben: test170 51–88, test171 38–47, test172 5–12, test173 1–5.

**Nem vált be, vagy romlott**
- Lépték: test170 0,71–0,73, test172 0,75–0,78, test173 végig 0,64, egyetlen váltás nélkül. Gyanú: a `resolution.js` 24 hibátlan másodpercet vár néhány sikertelen próba után, és egyetlen gyengébb másodperc is újrakezdi. A test174 a régi szabályozással is 0,64–0,67-en maradt, tehát ez egyedül nem magyarázat.
- `refill.js` (váltott tárolók): telefonos haszna nincs igazolva. Gépen, lassított processzorral képenként kb. 0,4–0,5 ms-mal több saját munka; két futásból, a szórás is ekkora.
- 60 Hz (`ScreenRate`): a p95 jobb, de egy lekésett kép 33 ms-ig áll, 120 Hz-en 25-ig. Ez magyarázhatja, hogy fordulásnál feltűnőbb az akadás.
- Szemcse: a napos, vörösbarna földön maradt, az árnyékban nincs. A maradék is 2×2 képpontos, tehát a `surface.js` `embossed` domborítása.

**Nyitott ok:** fordulásnál a talaj listája szinte minden második képnél újraépül (`terrain-window.js`, 0,3 MB), és vele a növényeké. A „növények és talaj” átlaga 0,8–1,2 ms, a p99 4–6 ms. Ritkítani vagy több képre osztani kellene, nem csak máshová írni.

**Javaslat a folytatáshoz**
1. **Kész, ez a test174.** Tiszta alap: a 3D rajzolása és ütemezése a test167 (`1371de7`) szerint. Megmarad: az állatok mérete (`761c0eb`), a haj Alacsonyon (`2bcf51c`, `viewer.js`), a szemcse javítása (`surface.js`, `craft.js`) és a mérőeszközök.
2. Onnan egy buildben egy változás, mindig ugyanarról a helyről (68,102), ugyanabban a tájolásban mérve:
   - **test175:** a test168–169 gyorsítása vissza, a kép azonos: `git cherry-pick -n 6291792 90e850f`, egyenként. A kód ütközés nélkül visszatehető, csak a `HANDOFF.md` és ez a fájl ütközik, azokból a mostani marad. Együtt a mostani kóddal még nincs tesztelve.
   - **test176:** fordulás. A jelentés előbb írja ki, fordult-e a kamera az akadáskor, mert ezt most semmi sem mutatja. Ha igazolódik, ritkábban vagy több képre osztva épüljön a talaj és a növények listája.
   - **test178, kész:** egyenletes ütem (`FramePace` a test172-ből, `a63dcef`), 60 Hz nélkül. Számban sokat segített, de a felhasználó érzete dönt.
3. Gépen az FPS és a chip ideje nem mérhető, csak a saját kód és a kép azonossága. A felhasználó érzete is mérés: fordulás, kameraforgatás.

### test174: tiszta alap

- Visszaállt a test167 szerint: `air.js`, `post.js`, `quality.js`, `resolution.js`, `rounds.js`, `terrain-window.js`, `water.js`, `world.js`, `IslandRenderer`, `FieldView`, `ThumbControls`. Kikerült: `FramePace`, `ScreenRate`, `refill.js`. A test168–173 kódja a `8aab7e9` commitban megvan, onnan egyenként visszavehető.
- Szemcse: a domborítás nagyobb léptékű talajrajza is simítva jön (`surface.js`, `formed`), sem négy képelemnél, sem három képpontnál finomabb rész nem marad benne. Esti fényben, vörösbarna földön, 64%-os képpel, gépen: a környezeténél jóval sötétebb képpontok aránya 57-ről 5 ezrelékre csökkent, az átlagos fényerő eltérése 1% alatt.
- Várható: a test168-ban megszüntetett eső- és sarokárnyék-költség is visszajött, és 120 Hz-en nincs ütemkorlát. A test167-ről nincs telefonos bejárás. A legközelebbi mérések: test168 éjjel 50 FPS szárazon, 43 esőben, 0,64–0,65 lépték; test170 59–61 FPS, 51–88 akadás, 0,71–0,73 lépték. Esőben tehát lassabb lehet, mint a test173.

| Kör (68,102-ből, 62 mező, melegedés 2/6) | FPS | p95 / p99 / leghosszabb | Akadás | Saját munka közép | Lépték |
| --- | --- | --- | --- | --- | --- |
| Napsütés | 54,6 | 41,3 / 51,7 / 70 ms | 135 | 5,1 ms | 0,67 |
| Eső | 50,9 | 43,1 / 57,5 / 73 ms | 190 | 4,7 ms | 0,64 |
| Éjszaka | 50,8 | 42,0 / 58,1 / 102 ms | 162 | 4,8 ms | 0,65 |

A felhasználó szerint minimális akadások voltak, főleg az élesebb kanyaroknál. A szemcséről nem írt. A számok rosszabbak a test170-nél (majdnem ugyanaz az út) és a test173-nál (más út).

### test175 és test176 · Akadások fordulás közben

A [test175 telefonos eredményei](PERF_VERSIONS.md#test175-a-test174-hez-képest) javultak, de a játékos a kanyarokban ugyanúgy érzi az akadást. A test176 csak a bejárás és a kézi FPS-mérés jelentését bővíti. Azonos körülmények között próbáld, lehetőleg 68,102-ből. Kézi mérésnél legyen egyenes haladás és több éles forduló is.

- A kirajzolt kamera vízszintes irányát az előző képpel hasonlítjuk össze, a két kezdőidő közti időre vetítve. Az így kapott sebességhez a most kirajzolt képtől a következőig tartó időközt rendeljük. A hosszú várakozás így nem lassítja le számítás közben az azt megelőző fordulatot.
- A határok diagnosztikai célúak. 5°/s alatt alig fordul, 5-től 45°/s alatt enyhén, 45°/s-tól gyorsan. Az első kép és az 500 ms-nál hosszabb szünet utáni első irányváltozás ismeretlen. Az eddigi mérő legalább 40 ms-nál számol akadást.
- Az első tört az akadások száma az adott sebességtartomány összes mért képéhez képest. Utána négy külön tört szerepel aszerint, hogy egyik lista sem frissült, csak a talaj, csak a növényzet vagy mindkettő. A gondolatjel üres csoport. A talajnál a tényleges indexpuffer-újraírás számít, a növényeknél az újraválogatott csoportok száma (0–4, sziklákkal együtt).
- A „most” az adott képre vonatkozik. Az „utolsó 3 kép” ugyanazt a négy kategóriát mutatja az adott és a két előző kép együttese alapján. Ha a talaj és a növényzet külön képen frissült ezen belül, az eredmény „mindkettő”. Az első két kép, illetve a szünet utáni két kép „hiányos”. Ezek a képek egyik teljes háromképes kategóriába sem számítanak bele. A két sor ugyanazokat az időközöket csoportosítja, ezért ne add össze őket.
- A test175-ben 32,6–36,8 ms telt el átlagosan a kirajzolás és az elkészült kép észlelése között. A háromképes összesítés a késleltetett együttjárás vizsgálatára szolgál. Az aktuális kép „nincs” oszlopa önmagában nem zárja ki, hogy korábbi feltöltés is közrejátszott.
- A hat leghosszabb akadás mellett is szerepelnek ezek az adatok. A csoportok arányait és mintaszámait együtt értékeld. Az együttjárás önmagában nem bizonyít okot. A listák ütemezését csak a telefonos eredmény és a játékos visszajelzése alapján módosítsd.

### test177 · Talajdomborítás egy simított mintával

A [test176](PERF_VERSIONS.md#test176--fordulás-és-listafrissítés) alapján a listafrissítés szerepe bizonytalan. A felhasználó kérésére külön vizsgáljuk a talaj árnyalását. A test170 és a test175 körei között 3–5 FPS a különbség. Az útvonal, a mérőkód, a talaj- és fűsimítás, a szövet és az állatméret javítása is eltér, így a két olvasás hatása még nincs igazolva.

- A `surface.js` Ultra domborítása csak a közeli, továbbra is szűrt mintát olvassa. A nagy léptékű minta helyén semleges magasság áll, a közeli csatornák súlya változatlan. Ahol a domborítás már teljesen elhalványul, ez az olvasás is elmarad. A színt mindkét réteg adja. A látótáv, a listák, a felbontásszabályozás és a képütem változatlan.
- Helyi összehasonlítás Chromium / SwiftShader alatt, rögzített 0,64-es léptékkel (491×1064). A hat jelenetben a teljes képek átlagos abszolút eltérése színcsatornánként 0,049–0,167 volt 255-ből. A 61,99 helyen a vörösbarna talaj 105×38 képpontján (bal felső sarok 200,430) az 5×5 környezet átlagánál több mint 8 fényességi egységgel sötétebb képpontok száma délben 1-ről 0-ra változott, 16 órakor 0 maradt, 17,6 órakor 4 maradt. Ez külön kontroll, a test174 egykori mutatójával nem vethető össze.
- Telefonon a test176 útja (71,138, Ultra, álló mód, 120 Hz), majd kézi próba következik. Ellenőrizd a szemcsét napsütésben és alkonyatkor, az éles kanyarokat és a kép folyamatosságát. A FramePace külön későbbi kísérlet.

### test179 · Ugyanaz a hely, a talaj kétféleképpen

A felhasználó szerint a talajba került plusz munka óta rosszabb, a cél az akadások megszüntetése, és az akadás álló módban jóval több, mint fekvőben.

- A bejárás a test172 helyéről (36,142) indul, így a test172 körei (napsütés 12, eső 10 akadás, 120 Hz) közvetlenül összevethetők.
- Négy kör: napsütés mostani talajjal, napsütés és eső a test172 talajával, eső mostani talajjal. A sorrend miatt a melegedés mindkét változatot egyformán éri. A test172-es körökben a szemcse szándékosan visszajön (`surface.js`, `oldLook`, csak a bejárás állítja). Mérés után a kapcsoló kikerül.
- Visszakerült a test172 felbontás-türelme (`resolution.js`): ha a finomabb lépték nem tartott ki, ritkábban próbálja újra. A test173–178 jelentéseiben körönként 0–2 akadás esett felbontásváltásra, tehát nagy változás ettől nem várható.
- Álló és fekvő: a kameraadatokból számolva (bejárás, `lift` 0,3) állóban a vízszintes látómező kb. 23°, fekvőben 81°, és ugyanaz a fordulat állóban kb. 1,9-szer annyi képpontot mozdít. Ez magyarázhatja, hogy egy kimaradt kép állóban feltűnőbb. Számítás, nem mérés.

**Mit mond majd a mérés:** ha a két talaj körei egyformák, nem a talaj az ok. Ha a 36,142-es körök akadásszáma a test172-höz közel van, akkor a test173 óta mért romlás a helyből és a melegedésből jött; ha sokkal több, a kódban vagy a telefon állapotában kell tovább keresni. A telefon hűvös legyen, töltő nélkül, álló módban.

**Eredmény állóban** ([jelentés](perf/test179-ultra-bejaras-allo.txt), 2/6 melegedés):

- Nem a talaj az ok: a mostani talajjal 15 és 9, a test172-essel 13 és 24 akadás, a chip ideje is egyforma (10,4–12,8 ms). A kapcsoló kivehető, a szemcse elleni javítás marad.
- Ugyanazon a helyen a test179 nagyjából annyi, mint a test172 (12 és 10 akadás, 58 FPS). A test174–178 rosszabb számai nagyrészt a sűrűbb helyekből (68,102, 71,138, 43,90) jöttek, a test178-nál a 3/6 melegedés is közrejátszhatott. A képütem a test174–176-ból hiányzott.
- Az első kör végén a kép fekvő volt (1064×491), és ott volt a 150 ms-os akadás. Valószínűleg a telefon elfordítása, ezt a kört óvatosan kell olvasni.
- A képek 0,4–1,0%-a akad, a test178 sűrű útján 3,2%. A következő mérést ezért sűrű helyről érdemes indítani.

**Eredmény fekvőben** ([jelentés](perf/test179-ultra-bejaras-fekvo.txt), az álló után, 2/6 melegedés):

- Az akadás időrendben 23, 30, 66, 78. Közben a játék saját munkája 4,1, 4,5, 4,9, 5,2 ms, pedig ugyanazt az utat járja. Állóban végig 3,5–3,7 volt. Ez arra utal, hogy a telefon menet közben lassította magát, valószínűleg a melegedés miatt. A test178 (3/6) 4,7–5,5 ms-a is ebbe a sorba illik. A fejléc melegedése csak a végállapot, a saját munka időben mutatja a lassulást.
- A talaj itt sem számít: mostani 23 + 78, test172-es 30 + 66. A körök sorrendje miatt az összeg vethető össze.
- Fekvőben a kép nehezebb is: 424–441 ezer háromszög és 154–157 hívás, állóban 337–382 ezer és 127–132. Emiatt és a sorrend miatt az álló és a fekvő akadásszáma nem vethető össze közvetlenül.
- A felhasználó az állót érzi akadósabbnak, pedig ott kevesebb akadást mértünk. Ez a szűk látómező fenti magyarázatát erősíti, de nem bizonyítja.
- 120 Hz-en 58 képhez 85–87 összerakás tartozik másodpercenként, a test172 60 Hz-es köreiben 59-hez 59. A többlet lehet fölösleges terhelés, az okát még meg kell keresni.

### test180 · Magas grafika, állóban

[Jelentés](perf/test180-magas-bejaras-allo.txt), ugyanaz az út, mint a test179-ben (36,142), melegedés 2/6.

- **Napsütésben** 0 és 3 akadás, az Ultra ugyanitt 15 és 13. A kép 217–242 ezer háromszög (Ultra 337–382 ezer).
- **Esőben** 11 és 20 akadás, az Ultrán 9 és 24, tehát itt a Magas nem segít. A teljes képernyő a chipen 11–12 ms, napsütésben 5–8. Az esős körök a sorban később jönnek, és a saját munka is 3,5-ről 4,1 ms-ra nő, ezért az eső és a melegedés hatása itt nem választható szét. Az eső rajza a következő jelölt.
- A plusz összerakás itt is megvan: 84–89/mp 58–60 képhez, tehát nem az Ultra sajátja.

### test181 · egyenletes 3D-ütem és ritkább árnyék

**A plusz összerakás feltételezett oka** (kódolvasás és számolás, telefonon még nem igazolt): 120 Hz-en a kijelzők rajzolásakor kérjük a következő 3D-képet, és az egy vagy két képfrissítés múlva készül el. Ha egy múlva, a rendszer külön összerakja a képernyőt a 3D-képnek, majd a következőben a kijelzőknek. Így lehet 58 képhez 85–87 összerakás, és a képek 17 ms helyett felváltva 8 és 25 ms-ra követik egymást. Ezt a lap saját FPS-mérése nem látja. 60 Hz-en nincs köztes frissítés, ott ezért 59-hez 59 tartozik.

**Próba:** `IslandPage.java`, `Beat`: a korán kész kép megvárja a következő ütemet, és a kijelzőkkel együtt kerül ki. Késő képet nem tart vissza. Csak a bejárás „Egyszerre” köreiben és a „Teszt: Egyenletes 3D-ütem” gombbal él, máskor a rajzolás útja a régi. Számított próbában (`FramePaceTest`) felváltva 0,9 és 1,9 frissítésnyi munkánál a 400 frissítésre jutó legalább 290 rajzolásból legfeljebb 202 lesz.

**Bejárás:** hat kör, mind napsütésben: Mostani, Ritkább árnyék, Egyszerre, Egyszerre, Ritkább árnyék, Mostani. A tükrözött sorrend a melegedést egyenlően osztja el, ezért a párok összegét hasonlítsuk. Magason és Alacsonyon a Ritkább árnyék kör kimarad, mert ott az az alap. Új sorok: „3D-kép a kijelzőn” (a képek valódi távolsága a képernyőn) és körönként a hőterhelés (1,00-nál a telefon erősen lassít).

- Ha az Egyszerre körökben az összerakás 60 közelébe megy, a 12–21 ms arány nő, és az akadás nem több: ez legyen az alap.
- Ha az összerakás nem csökken, a feltételezett ok téves.
- Ha a Ritkább árnyék körök akadnak kevesebbet, az Ultra is megkaphatja, ha a játékost nem zavarja.

**Eredmény Magason** ([jelentés](perf/test181-magas-bejaras.txt), hőterhelés 0,89-ről 0,97-re):

| Kör | Összerakás/mp | Képköz 12 ms alatt | 12–21 ms | 21–29 ms | 29 ms felett | Akadás | Lépték |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Mostani 1 | 86 | 48% | 6% | 41% | 5,5% | 15 | 0,75 |
| Egyszerre 1 | 61 | 4% | 90% | 5% | 1,3% | 6 | 0,92 |
| Egyszerre 2 | 61 | 4% | 90% | 5% | 1,8% | 23 | 0,87 |
| Mostani 2 | 87 | 49% | 3% | 45% | 3,0% | 13 | 0,80 |

- **A feltételezett ok igazolódott.** A mostani ütemnél a képek közel fele 8, közel fele 25 ms-ra követi az előzőt, az 58–59 FPS ezt elfedte. Egyszerre a képek 90%-a egyenletes. Ez magyarázhatja, miért érezni akadást jó FPS mellett.
- A 40 ms feletti akadás nem lett kevesebb: 28 a két mostani, 29 a két egyszerre körben. A kijelzőn mért, 29 ms feletti képközökből viszont kevesebb van.
- A chip terhelése nem csökkent érdemben: másodpercenként 636 és 705 ms-nyi teljes képernyő a mostani, 665 és 586 az egyszerre körökben. A Kész kép ideje 19-ről 23–25 ms-ra nőtt, az irányítás késését ezért kézzel is meg kell nézni.
- Az akadás továbbra is a sűrű részen, a 44,91 és az 51,109 között jön, 5–45°/s fordulásnál. 57-ből 6 a felbontás váltásából ered.
- A játékos bekapcsolva simábbnak érzi. A feltétel szerint az egyenletes ütem lehet az alap, ha az Ultra mérése nem mond ellent.

**Eredmény Ultrán** ([jelentés](perf/test181-ultra-bejaras.txt), a hőterhelés végig 0,98–0,99, tehát a körök összevethetők):

| Két kör együtt | Akadás | Összerakás/mp | Képköz 12–21 ms | 29 ms felett |
| --- | ---: | ---: | ---: | ---: |
| Mostani | 99 | 80 | 8–16% | 11,6–12,6% |
| Ritkább árnyék | 62 | 80–81 | 14–15% | 11,1–11,5% |
| Egyszerre | 76 | 69–72 | 40–52% | 3,9–4,6% |

- Mindkettő segít, ezért a test182-ben mindkettő alap. A játékos is javulást érzett, de apró akadások maradtak.
- A lépték végig a legalsó fok. A kiírt leghosszabb akadások 36-ból 35 esetben a 43,90 és az 51,107 között vannak, mind a grafikus chipnél.

**Villogás Crusoén (test180, Magas):** a kimaradó árnyékos képeken Crusoe már elmozdult onnan, ahol az árnyéktérképen állt, ezért a saját árnyéka minden második képen rácsúszott. Gépen előállítva és javítva: `shadow-trail.js` a kimaradó képen az árnyék készültekor érvényes csonthelyzetből keresi ki az árnyékát. Az Alacsonyon is ugyanígy működik, mert ott is minden második képnél frissül (a Közepes minden képnél frissít, ott nem fordult elő). Ami marad: a földre vetett árnyéka továbbra is egy képpel később követi. Az Ultrán az árnyék minden képnél frissül, ott ez nem fordul elő.

A test179 kettős talajárnyalása (`oldLook`) kikerült, a talaj a mostani.

### test182 · a fák alakváltása és a sűrű rész terhelése

**A játékos jelzése:** ahogy egy fához közeledik, az átrajzolódik, megváltozik az alakja. **Ok:** a test165 gyorsítása (`b3fd62e`) a fák harmadik, ritkított alakját (két-három levélből egy, egyenes törzs) az Ultrán 10 helyett 22 képpont/egységnél vette elő, és a lassuló telefonon a `resolution.js` `detail` ezt még közelebb hozta. A legalsó léptéken így 38 mező helyett kb. 12 mezőre látszott. Ez romlás volt az 1.01-hez képest.

**Javítás:** a harmadik alak határa újra 12–15 (`quality.js`), a `detail` szorzó kikerült, így a lépték váltása kevésbé mozgatja a határokat. A második alak (ugyanazok a levelek, kevesebb törés) a mérésbeli helye közelében maradt. Gépen, az út nyolc helyén, a legalsó Ultra-léptéken az átlag 467 ezerről 515 ezer háromszögre nő (az 1.01 határaival 620 ezer lenne), a három próbakép eltérése az 1.01-es alakoktól 1,2–4,1%-ról 0,4–1,6%-ra csökken. A végleges határok ennél egy árnyalattal finomabbak. `quality.test.mjs` őrzi, hogy a határ ne kússzon vissza.

**Bejárás:** Ultrán Teljes kép, Sarokárnyék nélkül, Plusz aljnövényzet nélkül, majd tükrözve. A többi fokozaton Nap, Eső, Eső, Nap. Ebből derül ki, mi viszi a chip idejét a sűrű részen, és drágább-e az eső. A körök csak mérnek, a játék képe teljes marad.

**Eredmény Ultrán** ([jelentés](perf/test182-ultra-bejaras.txt), hőterhelés 0,76-ról 0,95-re):

- **Teljes kép: 33 és 7 akadás**, a test181 mostani köreiben 53 és 46. A képek 80–90%-a egyenletes (test181: 8–16%). A test181 forróbb telefonnal futott (0,98–0,99), ezért a javulás egy része ebből is jöhet. A 7-es kör viszont 0,95-nél készült.
- **A sarokárnyék és a napsugár a legdrágább:** nélküle a teljes képernyő a chipen 8,8 és 7,3 ms, vele 13,6 és 9,9. Akadásban 25 a 40 ellen, de a két teljes kör egymástól is ennyivel tér el, ezért ez nem döntő.
- A plusz aljnövényzet nélkül 30 akadás, 8,8 és 9,6 ms.
- **Melegedés:** öt perc alatt 0,76-ról 0,95-re. A játékos szerint öt perc játék után is meleg a telefon. 1,00-nál a telefon erősen lassít, tehát hosszabb játékban ez a következő korlát.
- **Jelöltek:** olcsóbb sarokárnyék azonos látvánnyal, és választható 40 FPS (120 Hz-en minden harmadik frissítés, egyenletesen).

### test183 · olcsóbb sarokárnyék és választható képszám

A test182 mérésében a sarokárnyék és a napsugár volt a legdrágább mért rész, és a telefon öt perc alatt megmelegedett.

- **Sarokárnyék:** képpontonként 10 helyett 7 minta, a körbeforgatás előre kiszámolt irányokkal. A távolság a képpel együtt utazik, így a simítás két textúra helyett egyet olvas.
- **Napsugár:** 14 helyett 9 lépés.
- **Kép:** három helyről és napszakból (dél, reggel, este) összevetve az átlagos eltérés 255-ből 0,3–0,8. Nyolcnál nagyobb eltérés legfeljebb a képpontok 0,04%-án van. Szemre nem látszik.
- **FPS-választó:** alapból 60. 120 Hz-en 60, 40 vagy 30, mert csak egész számú frissítés lehet egyenletes. 90 Hz-en 90, 45 vagy 30, 60 Hz-en 60 vagy 30.
- **Felbontás kevesebb képnél:** a lassabb ütemet a felbontás-szabályozó nem veszi lassulásnak, és a kész fokozatoknál nem emeli a legfinomabbra, hogy a nyert idő hűlésre menjen. Az Egyedi fokozatban a beállított felbontás marad.
- **Bejárás:** kb. 2,5 perc, négy kör: Teljes ütem, Kímélő ütem, Kímélő ütem, Teljes ütem. Az út a korábbi első 32 lépése, a sűrű rész. A Kímélő kör 120 Hz-en 40 FPS.
- **Jelentés:** a „3D-kép a kijelzőn” sor most az aktuális ütemhez mér (16,7 vagy 25 ms), ezért a test181–182 százalékaival nem egy az egyben vethető össze.

**Mérés** (SM-A576B, Ultra, álló, napsütés, 43,90-ből, 41 mező oda-vissza, melegedés 0/6):

| Kör | FPS | p95 / p99 / leghosszabb | Akadás | Lépték | Kép az ütemre |
| --- | --- | --- | --- | --- | --- |
| Teljes ütem 1 | 57,9 | 25,9 / 42,1 / 59 ms | 21 | 0,66 | 74% |
| Kímélő ütem 1 | 39,9 | 27,1 / 28,0 / 35 ms | 0 | 0,64 | 99% |
| Kímélő ütem 2 | 39,5 | 27,5 / 50,0 / 74 ms | 15 | 0,76 | 96% |
| Teljes ütem 2 | 57,9 | 24,8 / 42,4 / 68 ms | 24 | 0,66 | 80% |

- 60-nál a grafikus chip a szűk hely (45 akadásból 42), a saját kód közepe 4 ms.
- 40-nél a különbség a két kör között a felbontás: 0,64-nél hibátlan, 0,76-nál két másodpercenként kimarad egy kép, pedig az átlag jó.
- A beállításokban a felhasználó nem találta a 40-et: álló panel fölött a kijelző 60 Hz-re lassul, és a gombsor ehhez igazodott.

### test184 · Kímélő ütem javítása

- **Gomb:** a kijelző leggyorsabb módja számít, nem a pillanatnyi. A 45-ös kívánság 60 Hz-en 30 képet ad, sosem többet a kértnél.
- **Felbontás:** kímélő ütemben két, egymáshoz közeli kimaradt kép után eggyel kisebb méret jön, és onnan nem nő vissza. Az Egyedi fokozat saját felbontására ez nem vonatkozik. 60-nál semmi nem változott.

### Külső elemzés (2026-12-26) összevetése a mostani kóddal

A felhasználó küldte, az 1.01-es mainről (`dc51a27`) készült, kódolvasással és a #190 méréseiből.

- **Egyezik:** a 40 ms feletti képek zöme a grafikus chipnél vagy a rendszernél keletkezik, nem a saját kódban. A `FramePace` maradjon, a `ScreenRate` és a `refill.js` ne jöjjön vissza.
- **Az ágon már kész:** képütem, olcsóbb sarokárnyék és napsugár, növényválogatás csoportokban, 2× élsimítás (`post.js`, `SAMPLES`), háttérben készülő modellek.
- **Nem áll:** a sziklafestés három mintája nem fut a sík talajon, a `cliffs.js` már a mainen is csak `steep > 0.` esetén olvassa. A tárgyak ablaka (átlag 0,3–0,4, legfeljebb 3 ms) és a tanya (0,1 ms) a test178 mérése szerint nem okoz 40 ms-os akadást.
- **Új jelölt, a test179 mérése után:** az árnyéktérkép Ultrán minden képnél újrarajzolódik (`shadowEvery: 1`). A Grafikus próbákban nélküle a kép 1,6 (test165), 1,7–5,3 (test167) és 3,3–6,7 ms-mal (test168) rövidebb, a teljes kép két mérésétől függően. Álló jelenetben kihagyni nem elég, mert az akadás mozgás közben jön. Minden második képnél frissíteni az Alacsony fokozat már tud (`viewer.js`). Kockázat: a mozgó árnyékok egy képpel késnek, ezt gépen és telefonon is meg kell nézni.

## Korábbi eljárás (.qatest)

A mérő csak a `.qatest` QA csomagban érhető el, release-ben nem jelenik meg.
60 FPS csak ezzel a készülékes méréssel állítható; mérés nélkül nincs állítás.

## Eljárás (Levi telefonján)
1. Telepítsd a QA APK-t (külön csomag, a rendes mentést nem írja felül).
2. Indíts játékot, menj sűrű erdős részre a főszigeten.
3. Beállítások → „Teszt: FPS-mérés indítása”. A képernyőn overlay mutatja az
   átlag FPS-t, p95 képkockaidőt és az eltelt időt.
4. Mozogj folyamatosan legalább 60 másodpercig (fordulás, kameraforgatás is).
5. Beállítások → „Teszt: FPS-mérés leállítása”. Az eredmény panelen:
   átlag FPS, átlag/p95/legrosszabb képkockaidő, 1% low FPS.
6. „Eredmény másolása” egy koppintással vágólapra teszi; küldd el, vagy
   képernyőképezd le.
7. Ismételd meg külön 2D és 3D nézetben, és ha lehet Ködszigeten is
   („Teszt: Ködsziget” QA belépés). A mérés indításakor rögzül a nézet neve.

## Értelmezés
- Átlag FPS közel 60 és p95 ≤ 16,7 ms: stabil 60 FPS az adott helyen.
- 1% low mutatja a látható akadásokat; a legrosszabb képkocka egyszeri
  töltési tüske is lehet, ezért p95 és 1% low az irányadó.
- Fél másodpercnél hosszabb szünetek (panel, appváltás) nem számítanak bele.
