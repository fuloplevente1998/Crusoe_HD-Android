# Éjszaka, első nap, felfedezések

A PR #187 játékmeneti része. A felhasználó a javasolt pontok közül a 2-est (az éjszaka és az időjárás tétje), a 3-ast (vezetett első nap) és a 4-est (több felfedeznivaló) hagyta jóvá. A kis harcot és a minijátékok új külsejét utána hagyta jóvá, leírásuk: [MINIGAMES.md](MINIGAMES.md).

Régi recept, cél, járható út vagy minijátékszabály nem változott.

## Éjszaka és időjárás · `Exposure.java`

| Helyzet | Hatás |
| --- | --- |
| Eső, vihar | Crusoe ázik (másodpercenként 1,4, illetve 2,5 pont a 100-ból). Minden viselt ruhadarab 12%-kal, a bőr és a kalózkabát 20%-kal lassítja (`Clothes.java`). |
| Sátor, kunyhó, menedék mellett | Nem ázik, lassan szárad. |
| Tűz mellett (2,6 mező) | Gyorsan szárad, nem fázik. |
| 50 pont felett: átázott | 1,6-szeres energiafogyás. |
| Átázva éjjel vagy viharban, tűz és tető nélkül | Fázik, lassan veszít az életéből. **20 alá ettől soha nem kerül.** Gyapjú- és szőrmeruha csökkenti, a teljes készlet megszünteti. |
| Sötétben fény nélkül | 0,8-szeres járás. Tűz, lámpás, navigációs készlet, expedíciós csomag vagy fáklya segít. |
| Fáklya | 1 ág és 1 száraz fű, bárhol elkészíthető, a tarisznyában több is elfér (160-as tárgy). Bárhol meggyújtható a tarisznyából vagy a Fáklya gombbal, ha az előzőben 1 óránál kevesebb van. 6 játékóráig ég, esőben háromszor gyorsabban fogy. Tábortűznél a gomb az ágat és a füvet közvetlenül is fáklyává teszi. |
| Tábortűz 3 mezős köre | A jaguár és az aligátor elkerüli. |

Az állapotpanel az időjárás mellett egy szót ír ki: átáztál, fázol, sötét van, tűz melegít. Az éjszakai fátyol: `NightVeil.java` (2D) és `lamp.js` (3D).

## Vezetett első nap · `FirstDay.java`, `GuideCard.java`

Nyolc lépés a parttól az első éjszakáig: indulás, kés, sátorhoz való, sátor, tűzrakóhoz való, tűzrakóhely, étel, pihenés. A lépések a játék állásából következnek, ezért más sorrendben is teljesülnek. A kártya nyila a legközelebbi, gyalog elérhető tárgyra mutat, koppintásra a térkép nyílik. A × végleg bezárja. Készülékenként egyszer jelenik meg (`firstDayDone` a `game-settings` beállításban).

## Felfedeznivalók · `Discoveries.java`, `DiscoveryArt.java`, `FindPanel.java`, `discoveries.js`

- **Négy barlang** sziklafal tövében. Három kamra mély, fény kell hozzá. Négy nap múlva újra akad benne valami. Az utolsó kamra egy térképdarabot rejt.
- **Hat rejtekhely** kőrakás alatt, kettőben térképdarab.
- **Kincsestérkép** hat darabból a Naplóban. A teljes térkép megmutatja az X-et, ott ásható ki a kapitány ládája.
- A közelben járva Crusoe észreveszi a helyet, és bejelöli a térképen. A partra sodort palack is elárulhat egyet.
- A hajnali események zsákmánya változatosabb (`DawnEvents.java`).

## Mentés

A CSV10 bővítési blokkja új, 3-as elrendezést kapott: 40 egész szám. Csak akkor íródik, ha az alábbi mezők valamelyike nem nulla. Egyébként a mentés a korábbi formában készül.

| Hely | Tartalom |
| --- | --- |
| 24 | ázottság × 100 |
| 25 | a fáklya hátralévő órái × 100 |
| 26 | az első nap lépése (0–8) |
| 27 | barlangok mélysége, barlangonként 2 bit |
| 28 | kiürített rejtekhelyek, 6 bit |
| 29 | ismert helyek, 10 bit |
| 30 | 1: állt már sötét barlang előtt, 2: kiásta a kincset |
| 31–34 | a barlangok utolsó kiürítésének napja |
| 35 | a megkezdett nyílköteg maradék nyilai, 0–9 |
| 36 | víz az esővízgyűjtőkben, 0–5 adag |
| 37 | víz a hordókban, 0–20 adag |
| 38 | üres tömlők, 0–1 000 000 |
| 39 | 1: a kunyhóban lévő ágy nagy ágyként készült |

Az 1.11-ig a 36–39. hely mindig nulla volt, ezért a régi mentés üres gyűjtővel, hordóval és üres tömlő nélkül töltődik be.

A korábbi mentések betölthetők, a hiányzó mezők nullák. A 3-as elrendezésű mentést a 0.16 és a régebbi kiadás sérültnek látja, ezért ilyen mentéssel nem lehet visszalépni régebbi verzióra.

**CSV13** (`0x43535643`) a CSV12 formája két különbséggel: mindkét tárgylista 161 elemű (a 160-as a fáklya), és a CSV12 11 száma után négy név (UTF, legfeljebb 16 betű: papagáj, 1–3. kecske) és az utolsó esti mese napja áll (`CampLife.java`). Csak akkor íródik, ha van fáklya a tarisznyában vagy a tárolóban, van név, vagy aznap már elhangzott a mese; különben a mentés a korábbi formában készül. A CSV11 és a CSV12 tárgylistája 160 elemű maradt. Az égő fáklya továbbra is a 25. hely.

## Tárgyak haszna

| Tárgy | Hatás |
| --- | --- |
| Esővízgyűjtő, hordó · `WaterStore.java` | Esős játékóránként 1 adag, a gyűjtők közösen 5-öt tartanak, a többi az ugyanazon a szigeten álló hordóba folyik (20). Az öntözés a tarisznya, majd a fő sziget hordójának vizét használja. |
| Víztömlő | Ivás után üres tömlő marad, 1 adagból újratölthető gyűjtőnél, hordónál, vagy ingyen a Ködsziget forrásánál. |
| Nyárs, fazék · `Meals.java` | 2,1 mezőn belül, tűznél elfogyasztva: a sült étel 1,25-szörös, a főtt +5 vizet ad. |
| Halcsapda | Víz mellett napi 2 hal, máshol 1. |
| Vitorlás tutaj | 1,3-szeres sebesség (`SurvivalRules.SAIL_FACTOR`). |
| Javítókészlet | A harmadik fogásnál a bot helyett ez fogy el. |
| Könnyű ruha, bőr, gyapjú és szőrme · `Clothes.java` | Hőségben darabonként a többletszomjúság negyedét veszi el; esőben 20% a 12% helyett; hidegben melegít. |
| Iránytű, térkép, szextáns, horgony · `Instruments.java` | A kis térkép szélén a legközelebbi tábor iránya; saját építmények a nagy térképen; a holnapi időjárás a Naplóban; a 3 mezőn belül kikötött tutaj mellett ★ horgászhely. A hajózási készlet iránytű és térkép is. |
| Papagáj, kecskék neve; esti mese · `CampLife.java`, `CampPanel.java` | 18 órától éjfélig a tűznél naponta egy rövid mese, Péntekkel másik. Játékhatása nincs. |

## Javított régi hiba

A 0.13 óta a történet lépéseinek gombjai (Jelzőtűz, Hajónapló-lap, Megfigyelés, a világítótorony javítása és társaik) nem jelentek meg, mert a „most nem végezhető” műveletek szűrője ezeket is kidobta. A gombok visszakerültek, a `GameActivityTest` és a `DiscoveryViewTest` őrzi őket.

## Ellenőrzés

`ExposureChecks`, `FirstDayChecks` (egy bot csak a kártyát követve éri meg az első reggelt), `DiscoveryChecks`, `NightViewTest`, `FirstDayCardTest`, `DiscoveryViewTest`, `discoveries.test.mjs`.

Telefonon próbálandó: az ázás és a sötét mértéke, az első nap tempója, a barlangok bejáratának láthatósága 3D-ben.
