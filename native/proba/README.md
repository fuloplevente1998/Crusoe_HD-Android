# Motorpróba: a sziget Filamenttel

Külön telepíthető próbaalkalmazás (`hu.crusoe.standalone.proba`), amely a grafikai próba útját rajzolja natív motorral (Google Filament 1.82.0, C++). Nincs benne játék és mentés. Kérdése: ugyanaz a kép ugyanazon az úton akadás nélkül megy-e 60 vagy 120 FPS-sel, ha nincs közte WebView.

- A pálya, a növények, Crusoe mozgása és a kamera a játék saját kódjából kerül ki (`tools/export.cjs`), ezért a két motor ugyanazt a pillanatot ugyanonnan mutatja. A 60 MB-os `island.bin` nincs a repóban, kb. 15 mp alatt újra előállítható.
- `materials/`: a játék árnyalói Filament-anyagként. `app/src/main/cpp/Trial.cpp`: a látható növények kiválogatása, árnyéktérkép, színezés. `Life.cpp`: tárgyak, állatok, karikák, lábnyomok, pollen, pillangók, napsugarak. `jni.cpp`: képütem és mérés. `Trial.java`: gombok és jelentés.
- A kép a játék Ultra fokozata: ugyanaz a tükröződés, árnyék, napsugár, mozgó felhő és madár, távolság szerinti tárgy- és állatforma, két mintás élsimítás. A felbontás felső határa is a játéké (CSS-pixelenként 2 pixel, legfeljebb 2,6 millió), a legkisebb lépték ennek 0,64-szerese, a lépcsők is a játékéi.
- A tárgyak és állatok minden változását a `scene` rész rögzíti másodpercenként 60-szor, a játék futó jelenetéből.
- Eltér a játéktól: nincs felület és 2D-réteg a kép fölött, nincs éjszaka; Crusoe, a tárgyak és az állatok apró felületi mintája (varrás, szőr, faerezet) hiányzik; a környezeti árnyék és a derengés a Filament saját lépése, a játékéhoz hangolva.
- A mélységképet a motor csak kontaktárnyékhoz adja oda az anyagoknak. Ezért kér ilyet esőben egy messzi, kiválogatott pontfény (`mAsker`); árnyékot nem rajzol.

Az átvitel terve: [PORT.md](PORT.md).

## Előállítás

```
NODE_PATH=$(npm root -g) node tools/export.cjs <adatmappa>
ANDROID_HOME=… tools/build.sh <filament-android> <matc> <adatmappa>/island.bin proba.apk
```

A Filament 1.82.0 NDK 30-cal készült: a 27-es és a 29-es nem linkel hozzá. `tools/host.cpp` ugyanezt a magot számítógépen rajzolja képbe (Vulkan, SwiftShader is jó), összehasonlításhoz.

A játékba kerülő motor eszközei:

- `tools/export.cjs <mappa> pairs <x,z,irány,óra,időjárás[,lámpa[,tűz[,kijelölt mező]]]> …`: ugyanannak a pillanatnak a képe a játék rajzolójával és az adata a natívnak.
- `tools/game.sh`: a motor könyvtárai, anyagai és a sziget adata egy mappába; a játék buildje a `CRUSOE_NATIVE=<mappa>` változóval teszi be, csak teszt címkénél.
- `tools/ci.sh`: ugyanez a GitHubon, a letöltött Filament ellenőrző összegével.
- `tools/emulator.sh`: új játék az új motorral emulátoron, képekkel; harmadik értéke a rész (`opening`, `trial`, `rooms`), nélküle mind lefut.

## Állapot

- proba2: számítógépen négy álló és négy fekvő képpár (nap és eső) összevetve. Az átlagos fényerő színenként álló módban 5, fekvőben 7 egységen belül egyezik (255-ből); a felhők és a madarak órája a két képen eltér.
- Telefonon mérve (proba2, SM-A576B, álló, 120 Hz, OpenGL, hőállapot 2/6):

  | Kör | FPS | 40 ms feletti kép | Lépték | Grafikus chip (közép / 95%) |
  |---|---|---|---|---|
  | Nap, 60 | 58,8 | 0 | 0,77 | 14,3 / 20,6 ms |
  | Eső, 60 | 59,2 | 1 | 0,69 | 14,8 / 18,9 ms |
  | Nap, 120 | 69,6 | 1 | 0,64 | 12,2 / 16,8 ms |
  | Eső, 120 | 60,6 | 4 | 0,64 | 15,1 / 20,1 ms |

  A játék ugyanezen az úton, 60-as ütemben (test184, hőállapot 0/6, 0,64–0,67-es lépték): 56,0 és 58,8 FPS, 41 és 12 akadás, 73 és 86% ütemre érkező kép. A próbában nincs felület és játéklogika. 120 FPS-hez a chip ideje kevés.
- proba2-ben villogott a növényzet (OpenGL): a kirajzolt növények táblája felülíródott, amíg a chip az előző képhez olvasta. proba3: négy tábla váltja egymást.
- proba3 telefonon (Vulkan, hőállapot 2/6): nap 60: 58,2 FPS, 4 akadás; eső 60: 58,1 FPS, 2 akadás; nap 120: 73,2 FPS, 0; eső 120: 64,8 FPS, 1. A leghosszabb kép 58 ms. A villogás ritkább, de megmaradt: egy-egy fa kimaradt egy képből, esőre váltáskor pedig fekete kép jött.
- Oka: a Filament az anyagok számait a `beginFrame` hívásakor viszi át, a próba viszont utána állította be őket, így egy képpel késtek a darabszámhoz képest. proba4: a `set` és a `mirrors` a `beginFrame` elé került. Számítógépen reprodukálva és javítva (`ONCE=1 LATE=1` a régi sorrend).
- proba4 telefonon (Vulkan, hőállapot 1–2/6): nap 60: 58,8 FPS, 3 akadás (leghosszabb 92 ms); eső 60: 58,6 FPS, 0; nap 120: 63,3 FPS, 0; eső 120: 60,1 FPS, 3. A növények már nem maradnak ki, de Crusoe villogott, és a teljes kép „rezgett”.
- proba5: az árnyék minden képnél frissül, a felhasználó kérésére (minden másodiknál Crusoe saját és földre vetett árnyéka lemaradt mögötte; számítógépen mérve megszűnt). A felbontás nem képenként változik, hanem a játék négy lépcsőjében (1; 0,88; 0,76; 0,64), ritkán; a rezgés feltételezett oka a képenként más méret volt. Telefonon még egyik sincs visszaellenőrizve, az árnyék ára sem ismert.
- A „Mérés” gomb négy kört jár: nap és eső 60, majd 120 FPS-sel, összesen kb. 2 perc.
- Vulkannal indul. Ha az első képekig sem jut el, a következő indítás OpenGL-lel megy.
