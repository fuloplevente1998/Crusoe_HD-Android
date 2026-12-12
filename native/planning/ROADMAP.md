# Hátralévő fejlesztések – 0.6.0 → teljes eredeti játékmenet

Állapotfelvétel: **2026-10-18**, kiinduló változat: **0.6.0-native-alpha**. [Kiinduló forráscommit](https://github.com/fuloplevente1998/Crusoe_HD-Android/commit/4d88a00d69547fe2e63db86ba180cbd8d7e7bf70).

**Élő összesítő:** [#4](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/4). A kapcsolt GitHub issue-k mutatják az aktuális munkastátuszt; ez a fájl a kiinduló hiányokat, sorrendet és befejezési feltételeket rögzíti.

A cél az eredeti játékmenet minél hűbb átültetése saját Android-motorba, modern grafikával és natív érintéses felületekkel. A még nem igazolt eredeti viselkedés feltárandó, nem késznek állított szabály.

## Aktuális sorrend a 0.8 után

A #4 összesítő alatt 12 feladat nyitott. A lentebb szereplő 0.6.0-s kiinduló állapothoz képest elkészült az élő mentés, a kompakt felület, a ruhák felvétele és mentése, a költöztethető sátor, a tutajút, az öböl gázlója, az északi felszerelések útmutatója és a minijátékok első javítása.

| Következő munka | Hátralévő eredmény | Hibajegyek |
| --- | --- | --- |
| 1. Kalózhajó és befejezés | A friss állásból induló motorpróba eljutott a hajó megépítéséig és a mentett befejezésig. A JAR igazolja, hogy a hajóépítés önmagában elindítja a zárójelenetet. A telefonos végigjátszás hátravan. | [#5](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5) · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) |
| 2. Mentés és telefonos próba | A hideg indítás megszakított mentésből automatizáltan ellenőrzött. A rátelepítés, az alkalmazáskilövés, a régi kőhiányos állás, a Drive-visszatöltés és a teljesítmény fizikai próbája hátravan. | [#6](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6) · [#15](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/15) · [#16](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/16) |
| 3. Világ, túlélés és tábor | A fősziget árapálya és időjárása, a részletes túlélési szabályok, a tárolás, a műhelyhasználat és a ruhák hatása. | [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7) · [#8](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8) · [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) |
| 4. Állatok, minijátékok és felület | Állatmozgás és veszélyek, további minijátékpontosítás, a viselt ruhák megjelenítése, animációk és a maradék angol szövegek magyarítása. | [#10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) · [#13](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13) · [#14](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14) |

## Mi működik már?

- Saját Android/Canvas-motor, natív menük, érintőkaros mozgás és útkeresés.
- Öt bájtpontos 180×180-as térképréteg, 120 tárgybejegyzés, 45 recept költség/eszköz/helyfeltétele.
- Képes tarisznya és készítés, térkép, alapnapló, a kés és láda javított megjelenítése.
- Játszható vadászat/horgászat/hálózás/kókuszdobálás; kétujjas érintőkar és külön akciógomb. A teljes eredeti viselkedés még nincs igazolva.
- CRC-védett atomikus mentés, korábbi natív mentések helyi ellenőrzése; GitHubon elérhető forrás, generált grafika és teszt-APK.

Helyi ellenőrzési alap: **13 Android/Skia felületi teszt és 307 motorfeltétel**, a 0.3.1/0.5.0 motorral készített két külön helyi mentési bemenettel. Ez nem teljes végigjátszás és nem fizikai telefonon mért teljesítmény.

## Prioritásos feladatlista

A natív 0.7.1 utáni felületi fejlesztés követelményei és elfogadási próbái: [Főmenü, mentésszinkron és játék közbeni panelek](INTERFACE_AND_SYNC.md).

**P0:** az előrehaladást vagy adatbiztonságot megalapozó/blokkoló munka. **P1:** az eredeti részletes viselkedéséhez és a kész kiadáshoz szükséges további fejlesztés. A prioritás nem határidő és nem becsült elkészültségi százalék.

**0.7.0 fejlesztés:** N04 halál/fogyasztás/pihenési előnézet és N10 élő mentési másolat részben elkészült; [túlélési állapot](SURVIVAL.md). Az N04 teljes eredeti időzítése, betegségei, morálja és alvásképlete még nyitott.

| Azonosító | Prioritás | Feladat | Kiinduló állapot | Előfeltételek |
| --- | --- | --- | --- | --- |
| [N01](#n01) | P0 | [#5 Eredeti előrehaladás feltárása és történeti/naplóállapotok](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5) | hiányos / részben feltárandó | — |
| [N02](#n02) | P0 | [#7 Árapály, időjárás és a bejárható területek dinamikája](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7) | hiányzik; az idő csak egyszerűsített | N01, N10 |
| [N03](#n03) | P0 | [#11 Speciális tárgyhasználat, tutaj/hajózás és az eredeti befejezés](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) | részben hiányzik | N01, N02, N05, N10 |
| [N04](#n04) | P0 | [#8 Túlélési értékek, táplálkozás, pihenés és halálállapot](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8) | egyszerűsített; halálállapot hiányzik | N01, N10 |
| [N05](#n05) | P1 | [#9 Építés, műhelyek, ruházat és tábori tárolás teljes működése](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) | részben kész | N01, N04, N10 |
| [N06](#n06) | P1 | [#12 Állatok szigetbeli mozgása, veszélyei és harca](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) | hiányzik / részben alapozott | N02, N04, N05, N07, N10 |
| [N07](#n07) | P1 | [#10 Minijátékok pontosítása az eredeti fizikához és részletszabályokhoz](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10) | játszható alap kész; egyezés részleges | N01, N04, N10 |
| [N08](#n08) | P1 | [#13 Grafikai hozzárendelések, méretek és animációk véglegesítése](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13) | részben kész | N03, N05, N06, N07 |
| [N09](#n09) | P1 | [#14 Teljes magyarítás, napló és helyzetfüggő játékosi visszajelzés](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14) | részben kész | N01, N02, N03, N04, N05, N06, N07 |
| [N10](#n10) | P0 | [#6 Mentések bővítése és migráció az új világállapotokhoz](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6) | alap kész; az új rendszerekhez bővítendő | — |
| [N12](#n12) | **P0** | [#16 Gyűjthető erőforrások újratermelődése – kőhiány miatti softlock](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/16) | **P0 javítás PR #17 alatt; tesztelés és eredeti időzítés még hátra** | N10 (mentés), N02 (eredeti időszabály feltárása) |
| [N11](#n11) | P1 | [#15 Telefonos végigjátszás, teljesítménymérés és kiadási ellenőrzés](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/15) | hiányzik; helyi motor/UI tesztek vannak | N01, N02, N03, N04, N05, N06, N07, N08, N09, N10 |

## Munkacsomagok és sorrend

| Munkacsomag | Issue-k | Kapcsolódó natív PR-ok | Következő munka |
| --- | --- | --- | --- |
| Mentések, helyreállítás és erőforrások | [#6](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6), [#16](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/16) | #17, #20, #23, #24, #25, #26 | A v2 mentés megtartja az irányt és a kijelölt célpontot, a v1 mentések betölthetők. Hátra van a további világállapotok mentése és a telefonos ellenőrzés, beleértve a folyamat leállítását és a kőhiányos régi mentést. |
| Előrehaladás és világ | [#5](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7), [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) | #3 | Először az ellenőrizhető előrehaladási pontok és függőségek, utána a bejárhatóság és a speciális műveletek. |
| Túlélés, tábor, állatok és minijátékok | [#8](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8), [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9), [#10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10), [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) | #3, #19, #23 | Túlélési és tábori állapotok, majd a minijátékok és az állatok kapcsolódó viselkedése a világ- és mentési függőségekkel együtt. |
| Grafika, magyar felület és visszajelzés | [#13](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13), [#14](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14) | #22, #23 | A natív paneleken olvasható magyar szövegek és helyzetfüggő visszajelzések, majd a grafikai hozzárendelések és animációk. |
| Kiadás és eszközteszt | [#15](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/15) | #18, #21, #23 | Telepítés, mentésmegőrzés és Drive-próba telefonon. Végigjátszás és teljesítménymérés a szükséges játékelemek elkészülte után. |

A #4 követi az összes munkacsomagot. Az első kódolási lépés az N10 a 0.7.2-es natív ágon. A kiadási és telefonos ellenőrzés minden kipróbálható részhez kapcsolódik. A #2-es GameCanvas-renderelő külön fejlesztési ág.

### Javasolt sorrend a játékmenet bővítéséhez

1. **Használható tábor és tutaj.** A meglévő szigeten legyen egy használható tárolóhely és egy rövid, végigjátszható tutajépítés, vízre szállással, kikötéssel és biztonságos visszatéréssel.
2. **Egy új, saját öböl.** A 0.7.9-ben az Uszadék-öböl külön pálya, ahová tutajjal lehet átkelni és ahonnan ugyanazzal a tutajjal lehet visszatérni. A partra vetett vitorlavászon és két szög egyszer szedhető fel. A mentés mindkét terület változásait megőrzi. [Irányítás](../docs/CONTROLS.md#uszadék-öböl)
3. **Hosszabb kaland.** A 0.7.10-es napló az aktuális játékállásból vezeti végig a kezdőpart, a tábor, a tutaj és az öböl útvonalát. Visszatérés után a térkép vagy a sátorhoz vezető út megnyitható. A későbbi helyszínekhez saját felfedeznivaló, jutalom vagy akadály tartozik majd.
4. **Változó körülmények.** A 0.7.11-es saját öbölben az apály járhatóvá teszi a keleti gázlót. Az eredeti sziget árapálya, az időjárás, az állatmozgás és a részletesebb túlélés külön fejlesztés. [Árapály az öbölben](../docs/CONTROLS.md#árapály-az-öbölben)

A 0.7.6 rátelepítési és mentéspróbája, a kéttelefonos Drive-ellenőrzés és az aláírókulcs GitHub Actions-beállítása párhuzamosan követhető. [Telefonos próba és kiadás](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/15)

## Mikor tekinthető teljesnek?

- A kötelező eredeti útvonal a kezdőparttól az igazolt befejezésig telepített APK-ban, csalás vagy előre feltöltött készlet nélkül végigjátszható.
- A természetes gyűjthető erőforrások (elsőként a kövek) az eredetinek megfelelő feltételekkel újratermelődnek; a korábban minden követ felhasználó játékos mentése újrakezdés nélkül folytatható.
- Az eredetihez kötött kötelező átmenetek, túlélési/vesztési állapotok, felszerelés és táborhasználat működnek; a tudatos eltérések tételesen dokumentáltak.
- A mentés/frissítés és az alapvető kezelhetőség ellenőrzött. A fizikai telefonos mérés nem helyettesíthető a helyi renderpróbákkal.

A 13 bevezető esemény nem bizonyít önmagában külön küldetésláncot. Az N01 feladata feltárni, milyen történeti/előrehaladási feltételek vannak ténylegesen az eredetiben; nem kitalált küldetésrendszert építünk.

## Részfeladatok és elfogadási feltételek

<a id="n01"></a>

### N01 · Eredeti előrehaladás feltárása és történeti/naplóállapotok

**P0 · [#5](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5) · Kiinduló állapot: hiányos / részben feltárandó.**

A 13 bevezető esemény és az „Út a késhez” segítség működik. Nincs az eredeti teljes végigjátszásával igazolt előrehaladási állapotmodell. A 13 esemény nem igazol önmagában egy külön küldetésrendszert.

Hátralévő munka:

- Feltárni az eredeti kötelező előrehaladási, tárgy-, hely-, idő- és befejezési feltételeket; a bizonyított szabályokat elkülöníteni a feltételezésektől.
- Elkészíteni a kötelező útvonal és az opcionális felfedezés függőségi leírását. Csak az eredetiben létező történeti/küldetésállapotok kerüljenek át.
- A releváns állapotokat, naplóbejegyzéseket és egyszeri eseményeket a natív motorhoz kötni.

Akkor kész, ha:

- [ ] Minden kötelező átmenethez dokumentált eredeti megfigyelés vagy szabály tartozik, az ismeretlen részek külön látszanak.
- [ ] Az események megfelelő feltételnél és egyszer történnek meg; visszatöltés után is helyesek.
- [ ] A teljes kötelező útvonalhoz van végigjátszási ellenőrzőlista, kezdet és igazolt befejezési feltételek.

Előfeltételek: nincs másik részfeladat előfeltételként rögzítve.

<a id="n02"></a>

### N02 · Árapály, időjárás és a bejárható területek dinamikája

**P0 · [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7) · Kiinduló állapot: hiányzik; az idő csak egyszerűsített.**

Az öt eredeti térképréteg pontos, de a passability statikus. Van egyszerű óra/napszak és éjszakai színezés, az eredeti árapály/időjárás szabályai nélkül.

**0.7.11:** az Uszadék-öböl saját, hatóránként váltakozó árapálya a keleti gázló gyalogos bejárhatóságát változtatja. Dagálykor a felső ösvény elérhető, a vízi közlekedés és a száraz parti kikötés mindkét fázisban működik. Az eredeti sziget időzítésének és terepváltozásainak feltárása hátravan.

Hátralévő munka:

- Feltárni és átültetni az eredeti apály/dagály időzítését, víz-/terepváltozásait és kapcsolódó veszélyeit.
- Az útkeresést, ütközést és a már kijelölt útvonalat a változó bejárhatósághoz kötni.
- Időjárás/napszak jelzés és az eredeti játékmeneti hatások megvalósítása, ahol az eredetiben bizonyítottak.

Akkor kész, ha:

- [ ] Konkrét eredeti átkelőknél az apály valóban megnyitja, a dagály lezárja az utat.
- [ ] Árapályváltás közben sem lehet érvénytelen útvonalon átmenni vagy helyreállíthatatlan helyzetbe kerülni a natív motor hibája miatt.
- [ ] Mentés/visszatöltés után az idő, árapály, időjárás és bejárhatóság konzisztens.

Előfeltételek: [N01](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [N10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)

<a id="n03"></a>

### N03 · Speciális tárgyhasználat, tutaj/hajózás és az eredeti befejezés

**P0 · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) · Kiinduló állapot: részben hiányzik.**

**0.7.7:** a törött tutaj a meglévő recepttel javítható. A megjavított tutajra a víz szélén fel lehet szállni, az érintőkarral irányítható, és szabad parti mezőnél ki lehet kötni. A `CSV3` mentés megőrzi a tutajon levést. A v1 és v2 mentés szárazföldi módban töltődik be.

**0.7.8:** két állandó gyaloghíd és nyolc megnyitott ösvénymező köti össze a kezdőpartot, a roncsot és a szerszámok lelőhelyeit. Ezek a natív pálya kiegészítései. A térképen a roncs és a szükséges szerszámok megérinthető jelölőt kapnak. A motor ellenőrzi a gyűjtést és a javítást üres tarisznyától, az Android-próba pedig a kezdőpartról indulva a vízre szállást, visszatöltést és kikötést. A hídon mentett játékhoz elegendő a már tárolt pozíció és mozgásmód a `CSV3` mentésben.

A kész hajó mentése megnyitja a natív összegzést, és a régi formátumból visszatöltve is megőrzi a befejezést. [Az eredeti befejezés auditja](ORIGINAL_AUDIT_0_8.md#a-java-me-befejezés)

Hátralévő munka:

- Ellenőrizni és átültetni a szikla/óriásrönk és más akadályok, különleges eszközök és területnyitó műveletek tényleges szabályait, beleértve a fogyó eszközöket.
- Telefonon ellenőrizni a kezdőparti útvonalat, a vízi bejárhatóságot, a kikötést és a mentést.
Akkor kész, ha:

- [ ] Minden kötelező területnyitás és vízi útvonal játékból elérhető, tesztkészlet vagy teleport nélkül.
- [ ] Hiányzó követelmény esetén érthető visszajelzés van és nem fogy részlegesen a készlet.
- [ ] Az eredeti kötelező útvonal a kezdőparttól a győzelemig végigjátszható; a győzelem állapota menthető.

Előfeltételek: [N01](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [N02](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7), [N05](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9), [N10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)

<a id="n04"></a>

### N04 · Túlélési értékek, táplálkozás, pihenés és halálállapot

**P0 · [#8](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8) · Kiinduló állapot: egyszerűsített; halálállapot hiányzik.**

Négy közelítő érték (élet/élelem/víz/erő) és fix nyolcórás pihenés működik. A tárgyoszlopok teljes jelentése és az eredeti túlélési viselkedés nincs igazolva. A 0.7.0-ban már működik a nulla élethez tartozó halálképernyő, az aktív műveletek tiltása és az utolsó élő mentés visszatöltése. Fogyasztási előnézet, eszköz-/méregjelzés és pihenési megerősítés is készült. 18 Android/Skia teszt és 22 új túlélési feltétel igazolja az első bővítést. [Részletek és fennmaradó eredeti eltérések](SURVIVAL.md).

Hátralévő munka:

- Az eredeti éhség, szomjúság, energia/erő, morál, súly és kapcsolódó értékek pontos jelentését és változását feltárni; nem azonosítani őket automatikusan a mostani négy mezővel.
- A főzés/fogyasztás, mérgezés, tábori pihenés/alvás és az eszköz-/építményfeltételek eredeti szabályait átültetni.
- Megvalósítani a bizonyított halál/vesztés feltételeket és a játék vége/újrakezdés/folytatás következetes kezelését.

Akkor kész, ha:

- [ ] Konkrét eredeti étel-, mérgezési-, pihenési- és kimerülési esetek összehasonlítható eredményt adnak.
- [x] Az élet elfogyása után nem folytatható korlátlanul az aktív játék (0.7.0 natív halálállapot).
- [x] Sikertelen fogyasztás nem veszít tárgyat; halál, fő mentés és élő másolat együtt helyi motor-/Android-teszttel ellenőrzött. Fizikai telefonos próba még hátra van.

Előfeltételek: [N01](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [N10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)

<a id="n05"></a>

### N05 · Építés, műhelyek, ruházat és tábori tárolás teljes működése

**P1 · [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) · Kiinduló állapot: részben kész.**

A 45 recept költség/eszköz/helyfeltétele külön ellenőrzött. Az építményelhelyezés szabad szomszédos cellát választ. A felvehető ruha és a sebzésvédelme működik. A tábori tároló a zászlónál, sátornál és kunyhónál elérhető. [Tábori tároló](../docs/CONTROLS.md#tábori-tároló)

Hátralévő munka:

- Az eredeti építési helyek, táborfejlesztések, műhelyek és kész építmények tényleges használatát átültetni.
- Ruházat felvétele/levétele, felszerelési helyek és a bizonyított védelmi/túlélési hatások.
- Az eredeti készletsúly és tárolókapacitás szabályainak teljes ellenőrzése.

Akkor kész, ha:

- [ ] Minden recept eredménye a megfelelő helyen használható; a puszta létrehozás nem számít teljes működésnek.
- [ ] A viselt ruha külön látszik a tarisznyában lévő ruhától, hatásai és mentése ellenőrzöttek.
- [ ] Tárolás, készítés, felvétel/levétel nem dupláz és nem tüntet el készletet.

Előfeltételek: [N01](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [N04](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8), [N10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)

<a id="n06"></a>

### N06 · Állatok szigetbeli mozgása, veszélyei és harca

**P1 · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) · Kiinduló állapot: hiányzik / részben alapozott.**

A közeli szárazföldi és parti állatok a kezdőhelyük körül legfeljebb két lépésre mozognak. Új helyükön kijelölhetők és vadászhatók. A mozgás és az elejtés a meglévő mentésben megmarad. A Java ME-változat helyi mozgását és egyes állatok szigetbeli sebzését a feltöltött JAR igazolja. [Audit](ORIGINAL_AUDIT_0_8.md#állatok-a-szigeten)

Hátralévő munka:

- Pontosítani az élőhelyeket, a vízi mozgást, valamint a fajonkénti észlelés és menekülés vagy üldözés viselkedését.
- A veszélyes állatok sérülését, a ruházati védelmet és a túlélési/halálállapotot összekötni.
- Az eredeti több közeli állatot kezelő vadászatot összehangolni a világban lévő egyedekkel.

Akkor kész, ha:

- [ ] Konkrét állatfajok eredetihez viszonyított viselkedése dokumentált és ellenőrizhető.
- [x] A natív helyi mozgás érvényes terepen marad. Ugyanaz az állat egyszer ad zsákmányt.
- [ ] Félbeszakítás, vadászat és mentés után is konzisztens a világban élő/eltávolított egyedek állapota.

Előfeltételek: [N02](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7), [N04](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8), [N05](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9), [N07](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10), [N10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)

<a id="n07"></a>

### N07 · Minijátékok pontosítása az eredeti fizikához és részletszabályokhoz

**P1 · [#10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10) · Kiinduló állapot: játszható alap kész; egyezés részleges.**

A 0.6.0 érintőkaros vadászatot/horgászatot, hálózást és két találatos kókuszdobálást tartalmaz. Az eredetivel nem egyező részletek a planning/MINIGAMES.md fájlban szerepelnek.

Hátralévő munka:

- Az eredeti lövedék-/horogmozgás, célméretek, időzítés és erőnléti/morálhatások összehasonlítása és szükséges átültetése.
- A bot 45 másodperces pótszabályának, a háló halhullámainak, a kókuszcélpontok elrendezésének és a belső pálmaváltozat-feltételnek a rendezése.
- Kő újrahasználati/kopási számláló, költségelszámolás, eredmény utáni folyamat és többállatos vadászat; az eredeti furcsa jutalomazonosítók bizonyított ellenőrzése.
- A kért folyamatos, kétujjas érintőkaros vezérlés megőrzése, az esetleges tudatos modernizálási eltérések dokumentálásával.

Akkor kész, ha:

- [ ] Minden felsorolt eltérés igazoltan javítva vagy konkrétan dokumentált, tudatos eltérésként kezelve.
- [ ] Az eszköz/csali/kő/nyíl és jutalom sikernél, hibánál, megszakításnál és visszatöltésnél következetes.
- [ ] Érintőkar + akciógomb együtt használható, elengedésből/megszakításból nem lesz véletlen lövés vagy jutalom.

Előfeltételek: [N01](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [N04](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8), [N10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)

<a id="n08"></a>

### N08 · Grafikai hozzárendelések, méretek és animációk véglegesítése

**P1 · [#13](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13) · Kiinduló állapot: részben kész.**

Nyolc generált grafikai bemenet, közös ItemArt, külön kagyló/gyümölcs/szerszámikonok és négyirányú járás működik. Néhány állat/dekoráció/építmény még közös vagy eltérő stílusú képet használ.

Hátralévő munka:

- A teljes 120 tárgybejegyzés és az összes használt dekoráció/terepelem képét, méretét és horgonyzását végigellenőrizni az eredeti alapján; a helykitöltőket és téves társításokat cserélni.
- A karakter-, eszközhasználati-, állat-, építési- és harci animációkat a játékmenettel összekötni; atlaszáthallás, átlátszósági szélek és takarás javítása.
- A natív tarisznya/készítés/napló és a HUD egységes megjelenése, olvashatósága különböző telefonarányokon.

Akkor kész, ha:

- [ ] A használható tárgyak és fontos állatfajok felismerhetők; nincs félrevezető általános kókusz/láda/papagáj-helyettesítés.
- [ ] A kezdőpart, sűrű növényzet, vízpart és minijátékok képi ellenőrzése dokumentált több képarányon.
- [ ] Az ikonok a pályán, tarisznyában és recepteknél ugyanazt a tárgyat jelölik; az animáció nem takarja el a szükséges interakciót.

Előfeltételek: [N03](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11), [N05](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9), [N06](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12), [N07](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10)

<a id="n09"></a>

### N09 · Teljes magyarítás, napló és helyzetfüggő játékosi visszajelzés

**P1 · [#14](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14) · Kiinduló állapot: részben kész.**

A fő felületek és tárgynevek magyarok. Több eredeti tárgyleírás és bevezető szöveg angol; a napló elsősorban a bevezető eseményeket mutatja.

**0.7.10:** a napló a működő kezdőparti és öbölbeli útvonal aktuális lépését mutatja. A receptfeltételek a készítés szabályaiból jönnek. A gyűjtés és az átkelés útmutatása a meglévő mentés tárgy- és területállapotából áll helyre. [Irányítás](../docs/CONTROLS.md#napló)

Hátralévő munka:

- A felhasznált eredeti leírások, bevezetők, történeti szövegek, állapotok és hibajelzések teljes magyarítása, egységes tárgy-/eszköznevekkel.
- A naplóban az igazolt előrehaladást és a jelenleg szükséges feltételeket következetesen megjeleníteni, kitalált küldetések hozzáadása nélkül.
- Hiányzó eszköz/hely/csali, árapály, veszély, pihenés és befejezés érthető visszajelzéseinek ellenőrzése.

Akkor kész, ha:

- [ ] A szokásos játékútvonalon nincs véletlen angol szöveg vagy félrevezető hiányjelzés.
- [ ] A hosszú magyar szövegek, mennyiségek és ékezetek a támogatott képarányokon olvashatók, nem lógnak ki.
- [ ] A napló és visszajelzés a mentett állapotból helyesen áll helyre.

Előfeltételek: [N01](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [N02](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7), [N03](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11), [N04](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8), [N05](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9), [N06](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12), [N07](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10)

<a id="n10"></a>

### N10 · Mentések bővítése és migráció az új világállapotokhoz

**P0 · [#6](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6) · Kiinduló állapot: alap kész; az új rendszerekhez bővítendő.**

CRC-vel védett atomikus mentés működik. A 0.3.1/0.5.0 motorral készült helyi mentések betöltése tesztelt. A formátum még nem tárol teljes történeti, árapály-, ruházat-, tároló- és állatállapotot.

**0.7.3 első lépés:** a fő mentés és az utolsó élő mentés ugyanabban a műveletben válik aktívvá. Az alkalmazás először a másik mentési helyre írja ki a két fájlt, és csak sikeres kiírás után vált át. Ha az írás megszakad, a korábbi mentéspár marad aktív. Egy minijáték csak akkor indul el, ha a csali vagy lőszer levonását sikerült menteni.

**0.7.4:** a jutalom, az állat eltávolítása és a sérülés az eredmény első sikeres mentésével együtt válik véglegessé. Írási hiba után a **Mentés újra** gombbal ugyanaz az eredmény újrapróbálható. Háttérbe küldéskor az alkalmazás egyszer újra próbálja menteni a függő eredményt. Újraindításkor az utolsó sikeres mentés töltődik be. Ha a folyamat a befejezés sikeres kiírása előtt áll le, a függő eredmény elveszik, és az indításkor elhasznált csali, kő vagy lőszer a mentésben levonva marad.

**0.7.5:** a befejezett eredmény először külön, ellenőrizhető helyi fájlba kerül. Ha a mentéspár cseréje megszakad, a **Folytatás** vagy a Drive-szinkron elindítása befejezi a kiírást. Ha a mentéspár már tartalmazza ugyanazt az eredményt, csak a függő fájlt kell eltávolítani. A sérült függő fájl külön megmarad, és egy újabb **Folytatás** után a korábbi érvényes mentés tölthető be. Az eredmény első lemezre írása előtti leállás esetén az utolsó érvényes mentés marad használható.

**0.7.6 – v2 mentés:** a `CSV2` fejlécű mentés a korábbi adatok után rögzíti a karakter irányát (0–3) és a kijelölt térképcellát (−1, ha nincs tárgy vagy pálma kijelölve). A CRC32 mindkét új mezőt védi. A folyamatban lévő mozgás útvonala törlődik betöltéskor, ezért a karakter állva folytatja.

A `CSV1` mentésből az irány alapértéke 0, kijelölt célpont nincs. Az első sikeres helyi mentés az aktuális állást v2-be írja. A Drive-csomag külső formátuma marad `CSB1`, és a fő mentés, illetve az utolsó élő mentés önálló verzióval rendelkezhet. A függő v1 minijáték-eredményt a játék a migráció előtt dolgozza fel. A v2 mentés olvasásához legalább 0.7.6 szükséges.

**0.7.9 – v4 mentés.** A `CSV4` a v3 mezői után és a CRC32 előtt egy bájton tárolja az aktív területet (0 a sziget, 1 az Uszadék-öböl), egy bájton az öböl meglátogatását, majd soronként az öböl 24 × 24 tárgymezőjét. A pozíció, a kijelölt tárgy és a tutaj állapota az aktív területhez tartozik. A sziget tárgyai a korábbi mezőben maradnak. A bójánál végzett átkelés mentési hiba esetén visszaáll a kiinduló területre.

**0.8 – v5 mentés.** A `CSV5` a v4 területadatai után négy bájton tárolja a viselt ruhadarabokat. A sorrend fej, törzs, lábbeli és nadrág. A nulla üres helyet, az egytől kezdődő érték a tárgyazonosító plusz egyet jelenti. A `CSV1`–`CSV4` állások üres felszerelési helyekkel és a teljes eddigi tarisznyával tölthetők be. A felvétel, csere és levétel mentési hibánál visszaáll. A vizuális viselet, az eredeti egyedi védelmi és időjárási hatások külön feladatok.


A `CSV1` és `CSV2` a szigeten, szárazföldi módban folytatódik, a `CSV3` a tutajon levést is megtartja. Mindhárom formátumból új, még fel nem fedezett öböl nyílik a teljes készlettel. Az új mentések v4-be íródnak. A Drive fájl külső `CSB1` formátuma továbbra is ugyanaz. A v4 játékálláshoz legalább a 0.7.9 szükséges.

**Tábori tároló – v6 mentés.** A `CSV6` a négy viseleti bájt után tárgyazonosító szerint 120 darab 32 bites tárolt mennyiséget ad hozzá, majd a CRC32 következik. Érvényes mennyiség 0–1 000 000. A korábbi `CSV1`–`CSV5` üres tárolóval tölthető be. Az üres tárolót a játék továbbra is `CSV5` formában menti. A v6-os mentésekhez frissített app kell.

**Kő-helyreállítás – v7 mentés.** A `CSV7` a v6 mezői (a tároló üresen is kiírva) után egy 32 bites egész számban tárolja az utolsó nullaköves helyreállítás játék-napját, majd a CRC32 következik. Csak akkor íródik, ha már történt helyreállítás; addig a mentés `CSV5`/`CSV6` marad. A `CSV1`–`CSV6` alapértéke 0 (még nem volt helyreállítás), így a régi kimerült állás első betöltéskor továbbra is kap követ, ugyanazon a játék-napon viszont felszedés, elhasználás és újratöltés után sem jár második. Öbölben vagy tutajon a helyreállítás a szigeti kikötésig halasztódik. A külső Drive-csomag formátuma továbbra is `CSB1`. A v7-es mentésekhez frissített app kell.

**0.7.11 – öbölbeli árapály.** A fázist a már tárolt játékóra adja. Az apály idején gázlón elmentett gyalogos pozíció visszatöltéskor ugyanazzal a fázissal együtt áll helyre. Az ilyen álláshoz legalább a 0.7.11 szükséges.

Hátralévő munka:

- Az új játékrendszerek állapotához meghatározni a tárolandó mezőket, az alapértékeket és a migrációt.
- Megőrizni a natív alpha mentéseinek betölthetőségét és a csomagnév/aláíró folytonosságát; az új mezők alapértékeit tudatosan megadni.
- Sérült/megszakított mentés, folyamatkilövés, háttérbe helyezés, befejezett/függő jutalom és frissítés közbeni állapotkezelés rendezése.

Akkor kész, ha:

- [ ] Rögzített korábbi mentésekkel automatikus visszafelé kompatibilitási vizsgálat fut, ha a helyi tesztbemenetek rendelkezésre állnak.
- [ ] Mentés/visszatöltés minden új rendszer releváns állapotát megőrzi; nincs részleges alkalmazás vagy készlet/jutalomduplázás.
- [ ] Állapot- és sémafrissítéshez leírt migráció tartozik, a privát aláírókulcs nem kerül a repóba.

Előfeltételek: nincs másik részfeladat előfeltételként rögzítve.

<a id="n12"></a>

### N12 · A gyűjthető tárgyak eredeti újratermelődése; kőhiány miatti softlock

**P0 · [#16](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/16) · Kiinduló állapot: hiányzik, a felhasználó jelenlegi mentésében már elfogyott az összes kő.**

**Aktuális fejlesztés:** [Draft PR #17](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/17): eredeti JAR alapján igazolt **04:00-s** objektumtérkép-frissítés **36 rendszeresen gyűjthető erőforráskódra és 1 024 lelőhelyre**. A korábbi csak kőre vonatkozó megoldást minden természetes anyagra kiterjesztettük; az állatokat/egyszeri felszerelést/építményeket védjük. A kifogyott köves mentés mentése megmarad. **61/61 erőforrás-feltétel**, **321 motorfeltétel**, Android CI sikeres. A **0.6.2 frissítő alpha** helyben a megőrzött aláírókulccsal elkészült; a két régi helyi mentéssel 323 motorfeltétel és 13 Android/Skia teszt sikeres. A GitHubon is frissíthető APK-hoz közös build és automatikus UTC-verziókód készült. A meglévő kulcs egyszeri Actions-titokként beállítása 403 integrációs jogosultsághiba miatt a tulajdonosra vár. [GitHub-build](../docs/ANDROID_UPDATES.md). [Forrás és tesztek](RESPAWN_N12.md) · [Codex átadás](CODEX_UPDATE_HANDOFF.md).

**Felhasználói megfigyelés:** az eredeti Java ME-játékban a pályán lévő erőforrások idővel újra megjelentek. A 0.6.0 natív motorban az `interact()` egyszerűen `objects[index]=0` állapotra állítja a felszedett tárgyat, az `update()` csak a napot/órát lépteti, nem regenerál, a mentés pedig a kimerített `objects[]` tömböt tartósítja. A kő (ID **3**) fogyóeszköz a kókuszminijátékhoz is, ezért az elfogyása blokkolhatja a játékmenetet.

Hátralévő munka:

- Visszafejteni vagy eredeti játéktesztben megfigyelni a **valós respawn-szabályokat**: mely tárgyak, milyen időközzel, mely eredeti pozíciókon és milyen feltételekkel kerülnek vissza. A 04:00-s térkép-visszatöltés és az eredeti objektumszűrő igazolt; az állatok külön mozgási/újramegjelenési viselkedése az N06 feladat része.
- A természetes gyűjthető objektumokat és a történeti/egyedi/épített tárgyakat külön kezelni. Utóbbiak ne duplikálódjanak; az eredeti 36 többször előforduló természetes erőforrástípus 1 024 lelőhelyének visszaállítása legyen ellenőrzött.
- **Már beragadt 0 köves mentésnél** biztosítani, hogy a játék folytatható legyen a meglévő készlet, pozíció és előrehaladás elvesztése nélkül. A mentési séma és az esetleges migráció az [N10](#n10) feladattal közösen készül.
- Az események időzítését és szükséges számlálóit menteni, visszatöltéskor idempotensen alkalmazni; ne legyen dupla spawn és mentés–visszatöltés alapú farmolás.
- Motor- és telefonos regressziós tesztek: minden természetes erőforrás elfogyasztása → 04:00 → az eredeti helyeken újra gyűjthető; mentés–visszatöltés, régi mentés, épített/történeti objektumok sértetlensége, crafting/minijátékok.

Akkor kész, ha:

- [ ] A respawn feltételei eredeti forrás alapján dokumentáltak; a meg nem erősített részletek külön szerepelnek.
- [x] A 36 visszatérő tárgykód (1 024 eredeti hely) 04:00-s utánpótlása forrásban megvalósítva, 61/61+321 teszttel igazolva; fizikai telefonos próba még hátra.
- [ ] A jelenlegi kőhiányos 0.6.0 mentés új játék indítása nélkül, adatvesztésmentesen folytatható.
- [ ] Nincs történeti tárgy-/építmény-duplázás, végtelen erőforrás és save/load után duplán alkalmazott utánpótlás.
- [ ] Automatizált motorteszt és valódi telefonos regressziós próba zöld.

Előfeltételek: [N10](#n10) mentés/migráció, az [N02](#n02) eredeti idő- és világműködésének feltárandó szabályai. A hibát az [N11](#n11) teljes végigjátszási ellenőrzése is blokkolóként kezeli.

<a id="n11"></a>

### N11 · Telefonos végigjátszás, teljesítménymérés és kiadási ellenőrzés

**P1 · [#15](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/15) · Kiinduló állapot: hiányzik; helyi motor/UI tesztek vannak.**

A 0.6.0 helyben 13 Android/Skia teszten és 307 motorfeltételen ment át, két helyi régi mentési bemenettel. Ez nem teljes végigjátszás és nem fizikai telefonos FPS-/RAM-mérés.

Hátralévő munka:

- A kötelező eredeti útvonalat telepített APK-n, csalás és előkészített készlet nélkül végigjátszani; a blokkolókat visszakötni a megfelelő feladathoz.
- Valós Android 8+ eszközökön, eltérő képaránnyal és érintési/navigációs beállításokkal ellenőrizni az irányítást, olvashatóságot és életciklust.
- Mért FPS/képkockaidő, memória, hosszabb játék, szünet/visszatérés, frissítés és mentésvesztés ellenőrzése; az Android 8 szoftveres rajzolási visszaesés külön vizsgálata.
- GitHub-tesztkiadások, ellenőrzőösszeg, telepíthetőség és reprodukálható helyi build dokumentálása; stabil kiadás csak a bizonyított állapotot állítsa.

Akkor kész, ha:

- [ ] Legalább egy dokumentált teljes végigjátszás eljut a kezdőparttól az eredeti befejezésig, nyitott blokkoló nélkül.
- [ ] A tesztelt telefonok/Android-verziók és tényleges mérési eredmények szerepelnek a jegyzőkönyvben.
- [ ] A frissítés megőrzi a mentést, a kiadott APK visszatöltése/aláírása/ellenőrzőösszege ellenőrzött.

Előfeltételek: [N01](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5), [N02](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7), [N03](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11), [N04](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8), [N05](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9), [N06](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12), [N07](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10), [N08](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13), [N09](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14), [N10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)

## Kapcsolódó dokumentumok

- [P0 erőforrás-újratermelődés és kőhiány #16](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/16)
- [Minijátékok részletes eltérései](MINIGAMES.md)
- [Tárgygrafikák és ismert korlátok](ITEM_GRAPHICS.md)
- [Irányítás képekkel](../docs/CONTROLS.md)
- [Forrás, ellenőrzések és helyi fordítás](../README.md)

Új igazolt eltérésnél a megfelelő issue és dokumentáció is frissítendő. Egy sikeres build, adatkinyerés vagy egyedi receptteszt önmagában nem zár le teljes játékrendszert.
