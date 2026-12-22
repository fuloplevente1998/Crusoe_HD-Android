# A 0.11 nyitott feladatainak ellenőrzése

Kiindulás a #171 utáni `712c9ed`. A test123 ezt az állapotot tartalmazza. A lent leírt új viselkedések a `codex/island-issue-audit` ágon próbálhatók ki. A mentés mezői, a tárgyazonosítók, a receptek és a verzió változatlanok.

## Kezdőparttól a mentett győzelemig (#5, #11, #15)

A [térképi és receptadatok vizsgálata](ORIGINAL_AUDIT_0_8.md) és a [történeti bővítés](STORY_EXPANSION.md) külön kezeli a klasszikus befejezést és a saját folytatást. A korábbi bytekódvizsgálat szerint a 19-es recept indítja a befejezést. Az alábbi sorrend egy működő útvonal. A gyűjtési sorrend, a sátor költöztethetősége, a puskapor megmaradása és az összes napszaki feltétel azonossága nincs igazolva.

A [PlaythroughChecks](../tests/PlaythroughChecks.java) fő ága friss állásból, segédkészlet és teleport nélkül járja végig. Az alábbi lista telefonos megismétlésre is használható. A koordináták a motor nullától induló mezőszámai.

1. Indíts új kalandot. A kés, kő, ágak és kötözőanyag összegyűjtése után készíts fejszét, majd sátort a parti vitorlavászonból. Gyűjts ellátmányt, készíts ruhát.
2. Szerezd meg a fűrészt, gyalut és kalapácsot. A sátornál dolgozd fel az anyagokat. A szükséges indákért várd meg a hajnali újratermelődést. A törött tutaj mellett készítsd el a 94-es receptet. A hely és az eszközök hiányát külön ellenőrzi a `wreckRouteChecks`.
3. Szállj vízre, ments, tölts vissza, majd köss ki. A [VoyageChecks](../tests/VoyageChecks.java) útvonalán szerezz puskaport és szextánst. A horgonyhoz a (105,23), az iránytűhöz a (156,19) és (156,18) sziklákat kell szabaddá tenni. A térképhez a (34,68) rönköt fűrészeld át.
4. Gyűjts pamutot és a vitorlához alapanyagot. A sátor mellett építs kunyhót, ott szövőszéket. Készíts szövetet és nagy vitorlát. A műhely és a hozzávalók külön feltételek.
5. Köss ki (159,26) mellett. Vedd fel a (156,30) osztrigát. A (152,30) roncsnál a 19-es receptre a roncs helyén hajó jelenik meg. Ellenőrizd a befejezési panelt és az újraindítás után a megépült hajót. A `buildingThePirateShipShowsTheEndingOnlyAfterSaving` a sikertelen írást is vizsgálja.
6. Az öböl hajónaplója kihagyható. A Csendes-zátony, a jelzőtűz és a maradás vagy hazatérés választása saját folytatás. Az egyszeri történetjelzőket és a régi kész hajó migrációját az EngineChecks vizsgálja.

## Motorpróbák és határaik

| Feladat | Ellenőrzés | Nyitott kérdés |
| --- | --- | --- |
| #7, #14 | A gázlón az utolsó 15 játékpercben egyszeri magyar és angol figyelmeztetés jár. Délben és éjfélkor a kerülőút, part, tutaj és mentett vízállás külön vizsgált eset. | A főszigeti átkelők pontos listája és időzítése hiányzik. A fősziget 2102 lapálymezőjét és a hidakat 00:00, 06:00, 12:00 és 18:00 időpontban vizsgáltuk. A bejárhatóság megegyezik. Az öböl ciklusát csak az öbölre alkalmazzuk. |
| #8 | Mangó +3/+15/+8, kókusz +3/+25/+8 megtartott kővel, vörös gomba tűz mellett −50 élet. A tűz hiánya megőrzi a gombát. A tempó nulla energiával 1,4, egyébként legfeljebb 2,8 mező/s. A halál leállítja a mozgást és a jutalmat. A #178-ban a viharos pihenés előnézete a ténylegesen visszanyert életet mutatja. | A [túlélési összevetésben](SURVIVAL.md) az önálló morál, súly és a teljes alvásképlet tisztázatlan. |
| #9 | A `workshopChains` műhellyel és műhely nélkül is próbálja a fazekat, szövetet, szőnyeget és nyársat a visszatöltés után. A #178 próbái lefedik a szárítóállványt, a 300/1000-es tárolási határt, a láda hatókörén kívüli kivételt, a hibás írás utáni újrapróbálást, a láda első gombját és a halcsapda egyszeri jutalmát. A viselt cipő elrakását a motor tiltja. | Az eredeti súlyhatár továbbra sem igazolt. A további eszközök és felszerelések hatásait tételesen kell ellenőrizni. |
| #10 | A [kókuszpróbát](MINIGAMES.md) 36 sorsolással, valódi dobásokkal teljesítette a teszt. A második vadászati célpontnál az előrejelzés, a találat és a hibás mentés újrapróbálása ugyanazt az egyedet érinti. | A tizedik nyíl találatát és a lezárt kör újraindításának tiltását négy időlépéssel ellenőriztük. Készüléken a kétujjas irányítás és a két állat láthatósága ellenőrzendő. |
| #12 | A megálló játékost két mezőn belül követi a jaguár és az aligátor. A többi ártalmatlan szárazföldi faj távolodik. A zöld kígyó és boa járőrözik. A sebzést felezi az aligátornál a lábbeli, a jaguárnál a felső, a zöld kígyónál a nadrág, a boánál a fejfedő. | A megállás feltétele saját egyensúlyi döntés. A folyamatos üldözés ellehetetlenítette a hajóépítési próbát. A főszigeti cápa a meglévő vízi élőhelyén belül úszik, legfeljebb két mezőre az eredeti helyétől. A parti beszállómezők, hídmezők és a tengeri átjáró környéke kimarad. Mozgása a többi állathoz hasonlóan a partról figyelhető meg és ugyanabban a világállapotban mentődik. A fajonkénti teljes összevetés nyitott. |
| #14 | A 2,5D állapotsáv a megjelenített magyar vagy angol terület- és időfelirat szélességét használja. | A magyar és angol szövegek teljes kézi ellenőrzése mindkét tájolásban nyitott. |
| #13, #87 | Az egyedi képkulcsokat az EngineChecks, a 95-ös helykitöltőn kívüli modelleket és a két rönköt a follow.test.mjs ellenőrzi. [Tárgyak](https://github.com/fuloplevente1998/Crusoe_HD-Android/tree/7520928/native/docs/interface/0.9.2/items) · [Minijátékok](https://github.com/fuloplevente1998/Crusoe_HD-Android/tree/7520928/native/docs/interface/0.9.2/minigames) · [Tájak](../docs/interface/0.10/TROPICS.md) | Az összes dekoráció képi horgonyának egyezése és a valós készülékes takarás még vizsgálandó. |

## Telefonos jegyzőkönyv (#14, #15)

Minden próbánál rögzítsd a készüléket, Android- és WebView-verziót, buildet, tájolást és nézetet. Frissítés előtt készíts mentésmásolatot. Ellenőrizd a régi mentés beolvasását, az újramentést, a WebGL-nézetet, a Drive-visszaállítást és a hosszú naplóüzeneteket. A fenti útvonalnál írd fel az első elakadást vagy a mentett befejezést. Külön mérd a képkockaidő mediánját, p95/p99 értékét, a 100 ms fölötti tüskéket és a memóriahasználatot. Az automatizált próbákból nem állapítható meg a telefonon kijelzett FPS.
