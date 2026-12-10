# AI Studio-prompt a Crusoe Native fejlesztésének folytatásához

Dolgozz a `fuloplevente1998/Crusoe_HD-Android` tároló legfrissebb `main` ágából. A cél a meglévő natív Android-játék továbbfejlesztése a teljes, jelenleg nyitott #4–#16 feladatlista alapján. Az első körben mérd fel a listát, majd kezdd el megvalósítani az első bizonyítható és ellenőrizhető részfeladatot. Haladj tovább a következő önálló elemmel, ha a körülmények megengedik. Magyarul add át az eredményeket.

Az előző átadás óta megvalósított változásokat a [rövid kézátadás](HANDOFF.md#ai-studio-rövid-átadó) foglalja össze.

## Indulás és források

1. Rögzítsd a `main` kiinduló commitját. Olvasd el az `AGENTS.md`, `HANDOFF.md`, `native/docs/AGENT_WORKFLOW.md`, `native/docs/CODEMAP.md`, `native/planning/ROADMAP.md` és `native/planning/ORIGINAL_AUDIT_0_8.md` fájlokat. A munkacsomagtól függően olvasd el az `INTERFACE_AND_SYNC.md`, `RESPAWN_N12.md`, `SURVIVAL.md`, `MINIGAMES.md`, `gameplay-requirements.json`, `native/docs/CONTROLS.md` és `native/docs/ANDROID_UPDATES.md` fájlokat.
2. Ha eléred a GitHub issues felületét, olvasd el a [#4 összesítőt és a kapcsolt hibajegyeket](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues). Ha csak a `main` fájljaihoz férsz hozzá, dolgozz a lent megadott teljes listából és a ROADMAP elfogadási feltételeiből. A roadmap régi kiinduló állapotot is tartalmaz. Minden tételnél ellenőrizd a mai kódot, a kézátadást és a teszteket, mielőtt újra megvalósítanál valamit.
3. Ellenőrizd, mi áll ténylegesen rendelkezésedre. Repófájlok olvasása és írása, parancsfuttatás, GitHub-írás, Android SDK és telefonos próba külön lehetőségek. Jelezd a hiányzó képességet a hozzá tartozó feladatnál, és folytasd az ettől független munkát.
4. Az eredeti szabályokra vonatkozó állításokhoz rögzítsd a forrásfájlt vagy az ellenőrizhető megfigyelést. Az örökölt JAR elérhetőségét ellenőrizd a tényleges repóban és a jóváhagyott helyi forrásokban. Csak engedélyezett projektadatot használj. A meglévő Java/Canvas-motor saját kódjába illeszd a javításokat. Ismeretlen feltételekből ne vezess le kötelező küldetést, mesterséges akadályt vagy győzelmet. Ha egy tétel igazolása blokkolt, rögzítsd a kérdést és válassz független részfeladatot.

## Kiinduló állapot és megőrzendő működés

- A 0.8-ban működik a kezdőpart és a törött tutaj közti gyalogút, a javítás, a tutajozás, a kikötés, az Uszadék-öböl és az ottani gázló árapálya. A visszatérés és az állapotfüggő Napló működik. A fő sziget eredeti árapályának szabályai külön vizsgálandók.
- A fűrész felszedhető. A **Készítés → Tutaj → Fűrész → Térképen** útvonal csak kiemeli a lelőhelyet. A kiemelt jelölő érintése indítja a gyaloglást. A horgony, az iránytű, a bozótvágó és a kalózhajóroncs jelölője megjelenik. Sikertelen útkereséskor a térkép nyitva marad, és visszajelzést ad.
- A bozótvágó felvétele tutajjal és kikötéssel igazolt natív motorpróbában, előkészített tutajanyagokkal. A későbbi vízi és gyalogos próbák igazolták a puskapor, a szextáns, a térkép, a horgony, az iránytű és a kalózhajóroncs útját a natív világban. A Nagy vitorla vászonellátása és a végső kihajózás még nyitott. A kikötőhelyeket és akadályokat a 0.8-as audit rögzíti.
- Őrizd meg a 45 meglévő recept összetevőit, eszközeit és helyfeltételeit, a tárgyazonosítókat és a bevált beszerzési sorrendet. A játékos ugyanazokat az eszközöket a játékból szerezze meg. A végigjátszási próba üres tarisznyával induljon.
- Őrizd meg a `CSV1`–`CSV4` régi natív mentések támogatását, a `CSV5` felszerelési helyeit, a sérült mentés helyreállítását és az élő mentést. Új tartós állapotnál írd le a verziót, alapértékeket és migrációt. A mentés és a jutalmak kezelése legyen megismételhető készlet- vagy jutalomduplázás nélkül.
- Őrizd meg a natív főmenüt, a külön kapcsolható hangot és rezgést, a helyi mentést, az Android fájlválasztóján át működő Drive-szinkront és az eltérésnél felkínált választást. A Tarisznya, a Készítés és a Napló kompakt és görgethető. A helyzetfüggő akciógombok alul jelenjenek meg, kis méretben, rövid magyar szöveggel, háttérsáv nélkül.
- A játék saját ablakai, megerősítései és szövegdobozai a [jóváhagyott Crusoe-felületet](native/docs/interface/GAME_PANELS.md) használják. A tárhely és a Google Drive fájljai az Android dokumentumválasztójában érhetők el.
- Az aktuális telepítési csomag `hu.crusoe.standalone.fresh`. A 0.8 közvetlenül telepíthető, aláírt fájlneve `Crusoe.apk`. Frissítéshez a meglévő **Új kaland** kulcs és megfelelő verziókód kell. A régi `hu.crusoe.standalone` egy külön csomag, a régi app mentésének ellenőrzéséhez külön teszteset kell. Az aláírókulcs, a jelszó és a felhasználói mentés maradjon a jóváhagyott privát környezetben.

## Teljes nyitott lista és javasolt sorrend

| Sorrend | Hibajegy | Következő munka és elfogadás |
| --- | --- | --- |
| 1 | #4 · Összesítő | Tételenként jegyezd fel, mi igazolt a `main`-en, mi részleges, mi blokkolt és milyen próba hiányzik. Az összesítő a részfeladatok eredményeiből álljon össze. |
| 1 | #5 · N01 · Előrehaladás | Tárd fel a horgony, az iránytű, a szikla, az óriásrönk és a kalózhajóroncs hozzáférési feltételeit. Rögzíts helyet, előfeltételt, műveletet, hatást, sorrendet és bizonyítékot. Az egyszeri események és a Napló visszatöltés után is legyenek helyesek. |
| 1 | #6 · N10 · Mentés | Sémabővítés előtt próbáld ki az elérhető régebbi mentéseket. Ellenőrizd a sérült fájlt, a megszakított mentést, a folyamat kilövését és a függő jutalmakat. Az új történeti, tárolási, felszerelési és világállapotok csak a hozzájuk tartozó funkcióval együtt kerüljenek a mentésbe. |
| 1 | #16 · N12 · Erőforrások | A napi 04:00-s újratermelődés és a kőhiányos mentések célzott helyreállítása már működik. Ellenőrizd az ismételt mentés és időugrás hatását, az egyedi tárgyak védelmét és a tényleges régi, nullaköves mentés folytatását telefonon. |
| 2 | #7 · N02 · Árapály és időjárás | Vizsgáld a fő sziget igazolható átkelőit és az időjárás játékmeneti hatásait. Fázisváltáskor legyen érvényes az ütközés, a kijelölt útvonal és az állás visszatöltése. Teszteld az öböl gázlóját is. |
| 2 | #8 · N04 · Túlélés | A meglévő halálállapot, fogyasztás, mérgezés, pihenés és élő mentés mellé ellenőrizd a morál, betegség, kimerülés és alvás nyitott szabályait. Csak igazolt szabályt köss a meglévő értékekhez. Teszteld a határértékeket, a tárgyak elszámolását és a halál utáni folytatást. |
| 3 | #9 · N05 · Tábor és felszerelés | Építmények és műhelyek tényleges használata, ruházat, felszerelési helyek, igazolt védelem és tábori tárolás. Be- és kipakolás, fel- és levétel, elkészítés és visszatöltés után egyezzen a teljes készlet. |
| 3 | #11 · N03 · Különleges műveletek és menekülés | Valós feltételekkel megnyitható akadályok, vízi út, felszerelés begyűjtése, kalózhajó helyreállítása és az igazolt befejezési feltételek. Hiányos feltételeknél maradjon meg a készlet. A teljes út és a menthető befejezés a rendes játékmenetből működjön. |
| 4 | #10 · N07 · Minijátékok | Horgászbot, hálózás, kókuszdobálás és vadászat ismert eltérései a `MINIGAMES.md` alapján. Próbáld a fogyóeszközöket és jutalmakat siker, hiba, kilépés és újratöltés esetén. Maradjon használható a kétujjas kezelőfelület. |
| 4 | #12 · N06 · Állatok | Élőhely, mozgás, veszély, üldözés, sérülés, ruházati védelem és többállatos vadászat. Az állat maradjon érvényes terepen, és az egyedek, zsákmányok állapota legyen konzisztens visszatöltés után. |
| 5 | #13 · N08 · Grafika és animáció | Ellenőrizd a tárgy-, dekoráció- és állatképeket, horgonyzást, méretet, rétegsorrendet és animációt. A pályán, a tarisznyában és a receptekben egyezzen a felismerhető tárgy. Készíts képi próbát több álló képarányon. |
| 5 | #14 · N09 · Magyarítás és Napló | Ellenőrizd a tárgyneveket, leírásokat, helyzetfüggő hiányjelzéseket, az árapályt és a Napló állapotfüggő lépéseit. Próbáld a hosszú szövegeket, mennyiségeket, ékezeteket és a mentésből újranyitott felületet. |
| 6 | #15 · N11 · Fizikai QA és kiadás | Már a részfeladatoknál gyűjts eszközpróbát. A végén ellenőrizd a kezdőparttól a befejezésig tartó játékot, a rátelepítést, a Drive-átvitelt két telefon között, a folyamat megszakítását, különböző képarányokat, az FPS-t vagy képkockaidőt és a memóriát. Jegyezd fel az eszközöket, az Android-verziót, a buildet és az ellenőrzőösszeget. |

Ha elkészült az igazolt fő játékmenet és a mentési alap, külön munkacsomagban tervezd meg a saját pályabővítést. Az új felfedezőhely, jutalom és akadály illeszkedjen a meglévő gyűjtés–készítés–építés sorrendjéhez. Az új útvonal és a saját tartalom külön elfogadási próbát kapjon.

## Munkamenet és átadás

- Kis, végig ellenőrizhető változtatásokban dolgozz. Az első jelentésben adj egy rövid állapottáblát mind a 13 hibajegyről, jelöld az első megvalósítható tételt, majd végezd el a munkát. A 0.8-as ismert helyi alaphoz 42 Android-teszt, 726 motor-, 61 erőforrás- és 22 túlélési ellenőrzés tartozik.
- A `native` mappából szükség szerint futtasd a `python3 scripts/restore_world.py`, `bash scripts/test_engine.sh`, `./gradlew --no-daemon --console=plain testDebugUnitTest` parancsokat. Az aláírt APK és AAB ellenőrzéséhez kövesd a `bash scripts/build_update.sh` munkamenetet JDK 21, Android SDK és a meglévő aláírási beállítások mellett. Futtasd a `git diff --check` ellenőrzést. Tesztnek csak a valóban lefuttatott próbát jelöld, annak darabszámával vagy eredményével.
- Frissítsd a `HANDOFF.md`-t a módosított fájlokkal, eredményekkel, nyitott tételekkel és a konkrét következő lépéssel. Ha jogosult vagy GitHubon írni, kövesd a repo munkarendjét. Adj meg commitot, PR-t és futásazonosítót, amikor rendelkezésre állnak. A későbbi `main` összevonás a tulajdonos döntése.
- Ha az AI Studio ebben a körben csak forrást olvas, a módosítást add alkalmazható unified diffként, a kiinduló SHA-val és az érintett fájlokkal. Írd mellé a pontos tesztparancsokat és a még ellenőrizendő pontokat. A fizikai készüléket vagy hiányzó archívumot igénylő feladatokat tartsd nyitva.
