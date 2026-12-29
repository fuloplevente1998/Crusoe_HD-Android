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

**CSV13** (`0x43535643`) a CSV12 formája két különbséggel: mindkét tárgylista 179 elemű (160 a fáklya, 161–177 a második hullám tárgyai, 178 a sült vakhal), és a CSV12 11 száma után négy név (UTF, legfeljebb 16 betű: papagáj, 1–3. kecske) és az utolsó esti mese napja áll (`CampLife.java`). Csak akkor íródik, ha van név, aznap már elhangzott a mese, 160-as vagy nagyobb számú tárgy van a tarisznyában, a tárolóban vagy a földön, vagy a 6-os elrendezés valamelyik mezője nem nulla (`GameEngine.needsV13`); különben a mentés bájtra a korábbi formában készül. A CSV11 és a CSV12 tárgylistája 160 elemű maradt. Az égő fáklya továbbra is a 25. hely.

A bővítési blokk **6-os elrendezése**: az 5-ös 88 mezője után 22 új (`Nova.java`, `ExpansionState.nova`). Csak CSV13-ban fordul elő.

| Hely (88 +) | Mező |
| --- | --- |
| 0, 1 | az apálytócsák napja; aznap átkutatott tócsák, bitenként |
| 2, 3, 4 | második kincsestérkép: darabok (1 rejtekhely, 2 barlang; a harmadik a 11. levél), kiürített rejtekhelyek, 1: kiásva |
| 5 | guanóval trágyázott ágyások, bitenként |
| 6, 7 | a világítótorony utolsó gondozásának napja, a lámpa töltése napokban (0–3) |
| 8 | betegség, 0–100 |
| 9 | az utolsó csillagkép éjszakája + 1 |
| 10–12 | a három vadkaptár utolsó szüretének napja |
| 13 | kikísérletezett ételek, bitenként |
| 14, 15 | az érlelődő sajt napja és darabszáma |
| 16 | megtalált csillagképek, 12 bit |
| 17, 18 | az utolsó horgászat a barlangi tavon; az utolsó guanógyűjtés napja |
| 19 | az utolsó só napja |
| 20 | felépített kötélhidak, 2 bit |
| 21 | az utolsó faragványcsere napja |

## Második hullám · `NovaDeeds.java`, `NovaPanel.java`, `NovaView.java`

A gombok sorrendjében minden korábbi történeti gomb előbbre való. Minden művelet egyben mentődik vagy egyben vész el.

| Mi | Szabály |
| --- | --- |
| Vadkaptár · `WildHive.java` | (77,24), (24,75), (89,114), mindhárom egy pálma tövében, gyalog elérhető. Égő fáklyával 2 méz, 1 viasz, 3 nap múlva telik újra. Füst nélkül −6 élet (20 alá nem visz) és +20 betegség. A fáklya itt nappal és lámpás mellett is meggyújtható. |
| Kötélhíd · `RopeBridges.java` | (61–63,145) és (96–98,62), a középső mező a híd. 4 kötél, 3 deszka, 2 lián. A gomb anyag nélkül is megjelenik, az ablak mutatja, mi hiányzik. Kaptár és hídfő helyére nem épülhet semmi. |
| Csillagles · `StarWatch.java` | 21 és 4 óra között derült éjjel, szextánssal, éjszakánként egy kép. A tizenkettedik után csillagtérkép: tiszta éjjel iránytűként a táborhoz vezet, és a sötét sem lassít. |
| Apálytócsák · `IslandStory.gatherPool` | A zátony déli partján, apálykor, hat tócsa, mindegyik naponta egyszer: rák, kagyló, csillag vagy csiga. |
| Sólepárló | Felvehető, áttehető tárgy. Közvetlenül a víz mellett, napsütésben vagy hőségben napi 1 só. |
| Világítótorony | A javítás 3 éjszakára tölti fel, utána faszén vagy viasz kell bele. Amíg ég, a Ködszigeten éjjel is látni. A mentőhajó jelzése sosem vár a lámpára; a régi mentésben megjavított torony ég, amíg először nem gondozzák. |
| Betegség · `Exposure.java` | Ázva és fázva nő, szárazon és tűznél csökken; 30-tól hamarabb fárad. Alvás szárazon −30, bőrig ázva +10; gyógytea −35, mézes tea −70. Megölni nem tud. |
| Földalatti tó · `CaveRoom.java` | A 2-es barlang (120,53) negyedik terme, a harmadik terem átkutatása után. Naponta 1 vakhal bottal (a kopás és a javítókészlet szabálya a parti), 3 naponta 2 guanó. 2D-ben ablak nyílik hozzá a barlang szájánál. |
| Guanó | Egy adag trágya minden épp növő ágyásra: betakarításkor 6 darab 4 helyett. |
| Kecskesajt | Fejés után eltehető, két nap alatt érik, kecskénként egy. |
| Kísérletezés · `DiscoveryCooking.java` | Főzés ablakban, ha összeillő alapanyag van nála; a felfedezett ételek a Napló „Mit hol találok?” lapján. |
| Faragványok | Péntek hetente egyet elcserél. |
| Második kincsestérkép · `Discoveries.java` | Rejtekhely (38,98) és (100,57), egyszer nyitható; barlangi darab az első láda után; kereszt (56,87). |

A 3D-oldal a képkocka `wave` mezőjéből tud róluk: `[[fajta,mező,a,b],…]`, 1 kaptár (a: tele), 2 szoros (a híd mezője, a: áll a híd), 3 apálytócsa (a: átkutatva, csak apálykor), 4 sólepárló (a: van benne só). A kész híd a terepben is hídmező (2). `beaconOut`: a megjavított torony lámpája kialudt. Saját modell nélküli tárgy helyett a `cooked.js` `STAND_IN` listája szerinti legközelebbi látszik.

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

`NovaChecks`, `NovaViewTest`, `ExposureChecks`, `FirstDayChecks` (egy bot csak a kártyát követve éri meg az első reggelt), `DiscoveryChecks`, `NightViewTest`, `FirstDayCardTest`, `DiscoveryViewTest`, `discoveries.test.mjs`.

Telefonon próbálandó: az ázás és a sötét mértéke, az első nap tempója, a barlangok bejáratának láthatósága 3D-ben.
