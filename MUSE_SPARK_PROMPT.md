# Muse Spark · A meglévő Crusoe Native Android-játék befejezése

**Feladat.** Folytasd a mellékelt `fuloplevente1998/Crusoe_HD-Android` projekt meglévő Java/Canvas Android-játékát. A játék jelenlegi nézete és irányítása a kiindulópont. A munkakör kizárólag ennek a natív alkalmazásnak a kódjára, eszközeire, mentésére, játékszabályaira és tesztjeire terjed ki. A nyitott #4–#16 tételeket önálló, ellenőrizhető lépésekben vidd végig. Dolgozz a tényleges projektfájlokon, és adj vissza teljes, szerkeszthető, buildelhető forrásprojektet. Jelöld pontosan a még külső bizonyítékot vagy készüléket igénylő tételeket. Az átadás és az alkalmazás felülete legyen magyar.

## 1. Kiindulás és megőrzendő működés

1. A mellékelt ZIP egy main-pillanatkép. A pontos commit a csomag `SOURCE_COMMIT.txt` fájljában szerepel. Olvasd el sorrendben az `AGENTS.md`, `HANDOFF.md`, `native/docs/CODEMAP.md`, `native/docs/CONTROLS.md`, `native/planning/ROADMAP.md` és `native/planning/ORIGINAL_AUDIT_0_8.md` fájlokat. A roadmap régi állapotleírásait a jelenlegi kód és tesztek alapján értelmezd. A #54-ben beolvasztott fejlesztések már a kiinduló kódban vannak.
2. A játékmentés és a világ szabályaiért a `GameEngine.java`, `GameData.java`, `ResourceRespawn.java`, `IslandTrail.java`, `DriftwoodCove.java` és `JourneyJournal.java` felel. A kezelőfelületet a `GameActivity.java`, `GameView.java`, `GamePanels.java`, a rajzolást a `PlayerArt.java` és `ItemArt.java` kezeli. Minijáték: `HarvestGame.java`. Mentés és szinkron: `SaveBackup.java`, `SaveSync.java`. A Java-fájlok a `native/app/src/main/java/hu/crusoe/standalone/` könyvtárban vannak.
3. Őrizd meg a 120 tárgyazonosítót és a 45 meglévő recept hozzávalóit, eszközeit és helyfeltételeit. Az elvárt beszerzési sorrend forrása a `native/tests/VoyageChecks.java`, a receptek és a Napló. A mellékelt `MUSE_CATALOG.json` gyors áttekintés. A tényleges játékadat a `native/app/src/main/assets/world.pack`. Tiszta GitHub-letöltésből a `native/` alatt a `python3 scripts/restore_world.py` ellenőrzött módon visszaállítja.
4. A kiinduló játékban már működik a kezdőparttól a mentett kalózhajóig tartó expedíció, a vászon utánpótlása, a tutajozás, a kikötés, az árapályos Uszadék-öböl és a szerszámjelölők. Működik a mozgó és támadó állat, a megfelelő viselet sebzésvédelme, a látható ruha, a nyolcirányú járás, a tábori tároló, a műhelyrecept-szűrés, a főzés és a rövid pihenés. Ezeket a meglévő útvonalakon továbbra is lehessen használni. Üres tarisznyával induljon az új kaland.
5. Maradjon az alkalmazásazonosító `hu.crusoe.standalone.fresh`. Őrizd meg a régi `CSV1`–`CSV6` mentések és a külső `CSB1` Drive-csomag olvasását. Új tartós mezőhöz adj sémaverziót, alapértéket és migrációs próbát. A kiadási név `Crusoe.apk`. Helyi próbához használható a debug build. A meglévő kiadási aláírókulcs és aláírási folyamat a tulajdonos környezetében marad.
6. Az eredeti szabályhoz rögzíts ellenőrizhető bizonyítékot a mellékelt auditokból, adatokból vagy engedélyezett helyi forrásból. Írd mellé az eltérés és a hozzá tartozó teszt helyét. Ha egy konkrét hatás forrása hiányzik, tartsd nyitva azt a tételt, és folytasd az önállóan elvégezhető javításokkal.

## 2. Megvalósítási sorrend és konkrét elfogadás

| Lépés | Feladat | Akkor fogadható el |
| --- | --- | --- |
| 1 · #4, #6, #16 | Rögzítsd a kiinduló teszteredményeket. Ellenőrizd a korábbi állásokat, a nullaköves állás helyreállítását, a 04:00-s megújulást, a függő minijáték-eredményt, a sérült fájlt és a félbeszakított mentést. Nézd át a helyi és a Drive-változat ütközését. | Az ismételt betöltés, utólagos mentés és hajnali frissítés nem dupláz erőforrást vagy jutalmat. Egyedi szerszám, történeti tárgy és építmény megmarad. Mentési hibánál az érvényes régi állás folytatható. |
| 2 · #8, #9 | A hosszú alvás, kimerülés, morál, betegség, tarisznyasúly, ágyak, nyárs és fazék tényleges használatát vesd össze az eredeti auditált szabályokkal. A mostani rövid pihenés 10 másodperc alatt legfeljebb 30 életpontot ad. A hosszú pihenés jelenlegi natív szabálya 8 játékóra. Az új hatásokat a meglévő panelen jelenítsd meg. | A pihenés, étel, mérgezés, felszerelés és építmény hatása ellenőrizhető, a szabályonkénti küszöbökre van próba. Tűzhöz kötött étel egy adagot fogyaszt. A rövid pihenés megszakítása vagy mentési hibája megőrzi a korábbi életértéket. |
| 3 · #5, #7, #11 | Ellenőrizd a szikla, az óriásrönk és a többi különleges akadály, szerszám és egyszeri esemény feltételeit. Vizsgáld a főszigeti árapályt és időjárást. Az igazolt változásokat kösd össze a járhatósággal, a térképpel és a Naplóval. | Hiányzó eszköznél pontos visszajelzés és megmaradó készlet. A már feltárt útvonal és az esemény mentés után helyes. Az öböl gázlója, fázisváltás, kikötés és visszaút próbálható. Üres tarisznyával is elérhető a mentett befejezés. |
| 4 · #10, #12 | Finomítsd a vadászatot, horgászatot, hálózást és kókuszdobást a `MINIGAMES.md` alapján. Ellenőrizd a fajonkénti élőhelyet, mozgást, fenyegetést és vadászati találatot. Az íj, nyíl, horog és horgászbot vizuálisan kövesse a számolt irányt. | Érvényes találat vagy kapás egyértelmű eredményt ad. A megszakítás nem indít véletlen műveletet. Csali, kő, nyíl és jutalom próbálva siker, kudarc, mentési hiba, háttérbe küldés és visszatöltés esetén. |
| 5 · #13, #14 | Ellenőrizd a gyümölcs és gomba méretét a karakterhez képest, a tárgyak grafikai hozzárendelését, a ruházatot járáskor és minijátékban, valamint a magyar tárgyleírásokat, hiányjelzéseket és Naplót. | A tárgy azonosítható a térképen, tarisznyában és receptnél. Két különböző álló képarányon olvasható a HUD, a kártyarács és a gombok. A hosszú magyar szövegek görgethetők vagy elférnek. |
| 6 · #15 | Futtasd a teljes ellenőrzést és készíts debug buildet. Elérhető telefonon próbáld a rátelepítést, a folyamat kilövését, a Drive-átvitelt két készülék között, a sűrű pályarészeket és a teljes expedíciót. | Az átadás tartalmazza a futtatott parancsokat, eredményeket, buildazonosítót, eszközt és Android-verziót. A fizikai és az automatizált teszt külön sorban szerepel. |

A befejezetlen tételnél jelöld a pontos következő munkát, az érintett fájlt és a szükséges bizonyítékot. Ha az alapkaland minden elfogadási próbája megvan és a munkakör engedi, a hosszabb játékmenethez külön, saját felfedezőhelyet tervezz. Maradjon választható, saját mentési és végigjátszási próbával.

## 3. Felület, csomópontok és hibakezelés

- Kövesd a `native/docs/interface/GAME_PANELS.md` látványreferenciáját. A játékon belüli ablak és szövegdoboz a közös Crusoe-panel. A tárhely és a Google Drive fájljait az Android dokumentumválasztója kezeli. A Tarisznya, a Készítés és a Napló kompakt, görgethető felület; a kártya mérete a rendelkezésre álló helyhez igazodik. Alul rövid, kis méretű helyzetfüggő gombok legyenek, háttérsáv nélkül. A főmenüben maradjon a külön hang- és rezgéskapcsoló.
- A Készítésben a hiányzó fűrész vagy más szerszám gombja a Térképen kiemeli a lelőhelyet. A térképjelölő érintése indítja a gyaloglást. Az útkeresés sikertelenségekor a játékos lássa, mi hiányzik.
- A felépített táborhelyek tárolója egy tárgyat vagy az összes példányt mozgathatja. Ellenőrizd az adagolást, a teljes készletet, a több helyszínről látszó közös mennyiséget és a hibás mentés visszagörgetését. A használható felszerelés, kihelyezett eszköz és elfogyó alapanyag elkülönüljön. A sátor felvehető és költöztethető.
- Vadászatnál a lefelé haladó nyíl szabályos találata számít. Horgászatnál az elhúzás pozicionál, a kapásjelzéskor külön művelet akaszt, majd felhúzás következik. A jelenlegi 45 másodperces botidőkerethez és a készletek elszámolásához adj regressziós próbát. A kétujjas kezelést az érintés megszakításával és háttérbe küldéssel is próbáld.
- A túlélési értékek előrejelzése ugyanazt a szabályt használja, mint a végrehajtás. A halálállapot, a korábbi élő mentés, a sikertelen mentés és a befejezett expedíció külön visszatöltési eset. A sikeres mentés rögzíti a művelet összes készlet- és világállapot-változását.

## 4. Futtatás és leadás

Futtasd a `native/` könyvtárból, az Android-projekt JDK 21 és Android SDK 36 környezetében:

```bash
python3 scripts/restore_world.py
bash scripts/test_engine.sh
./gradlew --no-daemon --console=plain testDebugUnitTest
./gradlew --no-daemon --console=plain assembleDebug
```

A kiinduló referencia 53 Android-teszt, 1125 motorellenőrzés, 61 erőforráspróba és 22 túlélési próba. A nagy végigjátszás üres tarisznyával a kezdőparton indul. Gyűjtés, felszerelés, tábor, tutaj, útvonalak és műhelyek után a hajó elkészül, mentődik, majd a Folytatásból visszatölthető. Rendes játékműveleteket használj. A résztesztek készletet és mentési hibát előállító segédletei külön szerepeljenek.

Adj vissza egyetlen teljes forrás-ZIP-et a Java/Gradle projekttel, a meglévő és szükséges új eszközökkel, a tesztekkel, valamint frissített `HANDOFF.md` fájllal. A kézátadás sorolja a kiinduló commitot, a módosított fájlokat, a tesztparancsokat és eredményeket, a képernyőképeket és a nyitva maradt tételeket. Ha csak diffet tudsz exportálni, adj alkalmazható unified diffet a kiinduló SHA-val. Ha az Android SDK vagy a fizikai próba hiányzik, folytasd az ettől független fejlesztéseket és az elérhető ellenőrzéseket. A készülékpróbát csak tényleges futás után jelöld késznek. Kezdd az első futtatható ellenőrzéssel, majd a meglévő kód javításával.
