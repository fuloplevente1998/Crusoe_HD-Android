# Crusoe HD Android · Codex-átadó · 0.11-test124

## Másolható indító prompt a Sol 6.2 számára

> Folytasd a https://github.com/fuloplevente1998/Crusoe_HD-Android fejlesztését magyarul, tömören. Olvasd el az AGENTS.md-t, a HANDOFF.md első szakaszát és ezt az átadót. Ellenőrizd a friss origin/main ágat, az aktív PR-okat és az adott issue utolsó megjegyzéseit. Az első feladat a #9 még nyitott tárgyhasználati és tárolási eseteinek ellenőrzése. A meglévő próbákat ne írd újra. Válassz egy bizonyítható hiányt, írj regressziós tesztet, javítsd, majd ellenőrizd a végigjátszást. Ha a viselkedés már helyes, dokumentáld a bizonyítékot. Egy változás egy saját ág és egy piszkozat PR. Frissítsd az átadót. Grafikát, kiadási verziót, aláírást és csomagnevet ne módosíts. Ne indíts APK/AAB-kiadást, ne publikálj és ne merge-ölj külön kérés nélkül. A következő munkákra az alábbi sorrendet használd.

## Ellenőrzött kiindulópont

- [main a kézátadáskor](https://github.com/fuloplevente1998/Crusoe_HD-Android/commit/dd2a9d0dd16ba70e4af1b42916c8bd82ab1aa531) és a [native-v0.11-test124 címke](https://github.com/fuloplevente1998/Crusoe_HD-Android/releases/tag/native-v0.11-test124) azonos commiton állt. A #175 beolvadt. A későbbi mainből indulj, a címke összehasonlítási alap. A stabil kiadás 0.11. A 0.12 javasolt fejlesztési cél, verzióemelésre nincs megbízás.
- [Meglévő APK](https://github.com/fuloplevente1998/Crusoe_HD-Android/releases/download/native-v0.11-test124/Crusoe.apk) · [sikeres Actions-futás](https://github.com/fuloplevente1998/Crusoe_HD-Android/actions/runs/51123082792). A test124 a test123-mal azonos csomagot és aláírót használ. Csomagazonosító `hu.crusoe.standalone.fresh`, verziókód `220123952`. APK SHA-256 `8945e7fc3d21440819c242c8bb7054b1e2bc2ea7439e3ebc0b037177c932744f`.
- A #171 a release változatban bekapcsolta az R8-at és az erőforrás-zsugorítást. A #175 után az álló játékoshoz két mezőn belül közelíthet a jaguár és az aligátor. A folyamatos üldözés korábban ellehetetlenítette a végigjátszást. A kígyók helyi veszélyt jelentenek. A vadászat két közeli szárazföldi célpontot kezel, csak az eltalált egyed ad jutalmat. A pálmán 5–7 kókusz van, a cél továbbra is öt. Az Uszadék-öböl gázlóján a dagály előtti utolsó 15 játékpercben magyar és angol riasztás működik.
- A #175 végső forrásán korábban sikeres volt 111 635 motor-ellenőrzés, 36 túlélési, 288 nyelvi, 206 küldetés- és 1144 bővítési ellenőrzés, 144 Android-egységteszt és 53 Node-teszt. A motor üres tarisznyával, teleport nélkül eljutott a kalózhajó építéséig. A visszatöltés, az opcionális zátonyfejezet és mindkét befejezés működött. Telefonos teljesítményt ebből nem lehet megállapítani.
- Lezárt ügyek a legutóbbi körben: #5, #11, #87. A #4 összesítőben a #175-re vonatkozó korábbi „külön ág” megjegyzés elavult. A dokumentációs átadás előtt kilenc nyitott issue és nulla nyitott PR volt.

## Javasolt munkasorrend grafikai fejlesztés nélkül

A [nyitott issue-k](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues) régi 0.6-os leírásai több helyen elavultak. Az elfogadási feltételeket a mai kóddal, a tesztekkel és a [0.11 ellenőrzési jegyzettel](native/planning/AUDIT_0_11.md) vesd össze. Az alábbi sorrend javaslat. Kezdd egy jól körülhatárolt feladattal.

1. **#9 – tábor, eszközök és tárolás.** A fazék, nyárs, szövet és szőnyeg mentés utáni előállítását a `workshopChains` már lefedi. A `campStorageChecks` hibás mentést és viselt ruhát is vizsgál. Először nézd meg a tárolást a 300/1000-es kapacitáshatáron, a megerősített láda hatókörének elhagyása és visszatöltés után. A már tárolt többlet kivehető maradjon, túlcsordulás, duplázás, elvesző tárgy nélkül. Ellenőrizd a sikertelen írás utáni újrapróbálást. Ha ez már fedett, keresd meg a még csak elkészítésig tesztelt recepteket. Az eredeti súlyhatár nincs igazolva.
2. **#7 – főszigeti árapály.** Különítsd el az öböl ismert ciklusát a főszigettől. Az öbölben 06–12 és 18–24 között járható a gázló. A fősziget pontos átkelői és időzítése ismeretlenek. Először készíts koordinátás bejárhatósági próbát, a kritikus útvonalakat térképezd fel. Ne zárd le találomra az összes 4-es terepcellát. Igazolt szabály vagy jóváhagyott saját változat esetén egyezzen a gyaloglás, útkeresés, tutaj, kikötés, építés, térkép és mentés. Vízállásváltáskor legyen biztonságos visszaút és újratervezés. Külön vizsgáld a híd alatti tutajt és a régi mentést.
3. **#8 – túlélés.** Az élet, élelem, víz, energia, mérgezés, halál és pihenés már működik. Kimerülve a gyaloglás 1,4, egyébként legfeljebb 2,8 mező/s. A morál, súly és teljes alvásképlet tisztázatlan. Először a bizonyított eseteket és határértékeket rögzítsd. Új állapothoz dokumentált alapérték, régi mentés migrációja és visszatöltési próba kell. Ne állíts be találomra új büntetést.
4. **#12 – élővilág.** A cápa vízi mozgása és a fajonkénti összevetés nyitott. Az 55-ös egyed jelenleg kimarad a szárazföldi mozgásból. Külön vízi szabályt tervezz. Ellenőrizd a partot, a hajóutat, a hidat, a tutajozást és a mentést. Azonosnak kell maradnia a látható, kijelölt, eltalált és mentett egyednek. Megszakított vadászatkor nincs ingyen jutalom. Külön teszteld a második célpont mentési hibáját. A modellezés külön grafikai feladat.
5. **#10 – minijátékok.** A `native/planning/MINIGAMES.md` összegzi a tudatos eltéréseket. A bot 45 másodperces, a háló hét halas hullámokkal működik, egy kő egy kókuszos kört fedez. A 60-as jutalom szőnyeg, ezt ellenőrzés nélkül ne írd át. Vizsgáld az ütközést eltérő időlépéssel, az érintés megszakítását, az utolsó lövést és az egyszeri jutalmat. Jelöld, mely eltérés szándékos, és melyik igazolt hiba.
6. **#14 – magyar és angol szövegek.** Vizsgáld az összetett üzeneteket, a napló állapotát visszatöltés után, a hiányzó helyet, szerszámot és csalit, a dagályt, a halált és a finálét. Az új üzenetekhez mindkét nyelv és automatizált próba szükséges. A hosszú mondatok kiférését álló és fekvő képarányon ellenőrizd.
7. **#13 – külön grafikai munkára hagyva.** A tárgykulcsok és modellek automatikus ellenőrzése már megvan. A dekorációk mérete, horgonyzása, takarása és az animációk tételes képi ellenőrzése nyitott. Referencia a `native/docs/interface/0.10/TROPICS.md` és a [takarítás előtti képtár](https://github.com/fuloplevente1998/Crusoe_HD-Android/tree/7520928/native/docs/interface/0.9.2). A Sol-feladatban ne alakítsd át a grafikát.
8. **#15 – eszközös ellenőrzés.** Valódi telefonon régi mentés frissítése és újramentése, Drive-visszaállítás, WebGL, mindkét tájolás, teljes végigjátszás, memória és hosszú játék. Rögzítendő a készülék, Android, WebView, képkockaidő medián/p95/p99 és a nagy tüskék. A stabil 60 FPS még nincs igazolva. A #4 összesítőt csak az alfeladatok rendezése után zárd.

## Technikai támpontok

- Először `git status -sb`, `git fetch origin main`, `gh pr list`, `gh issue view 9 --comments`. Tiszta munkafán új ág az aktuális `origin/main` alapján, például `git switch -c codex/camp-capacity-check origin/main`. Más munkáját ne írd felül.
- Olvasási sorrend: `AGENTS.md`, `HANDOFF.md` eleje, `native/docs/AGENT_WORKFLOW.md`, `native/docs/CODEMAP.md`, majd csak a releváns tervezési szakasz. Nagy fájloknál `rg -n`, majd szűk `sed -n`. Az asseteket és generált könyvtárakat ne listázd. Tesztkimenet legfeljebb 30 sor, a kilépési kódot őrizd meg.
- Java gyökér: `native/app/src/main/java/hu/crusoe/standalone/`. A GameEngine kezeli a világot, a BuildingGround az építési szabályokat, a DriftwoodCove a gázlót, a WeatherSystem az időjárást, a HarvestGame a minijátékokat. JourneyJournal, Texts és TextsPart1–3 a szövegekhez. GameView, MapImages és IslandFrame a megjelenítéshez. Kövesd a SourceSizeGuardTest korlátait. Önálló logikát külön osztályba emelj, és szükség esetén vedd fel a kézi javac-listába is.
- Azonos játékvilág legyen a 2D és 2,5D mögött. Őrizd meg a mentéseket, recepteket, tárgykódokat, irányítást, magyar és angol nyelvet. Új mentési mező vagy útkeresési változás előtt külön kockázati ellenőrzést javaslok.
- A referenciafuttatás JDK 21, Android SDK 36, Build Tools 36.0.0 és Node 22 környezetet használ. A következő parancsok a későbbi kódmunkára szolgálnak. A dokumentációs átadáshoz nem kell build.

```bash
# A repó gyökeréből, Bash alatt, csak az érintett ellenőrzéseket futtasd.
set -eo pipefail
cd native
# Friss klónban, ha a világadat hiányzik
python3 scripts/restore_world.py
bash scripts/test_engine.sh 2>&1 | tail -n 30
./gradlew --no-daemon --console=plain testDebugUnitTest 2>&1 | tail -n 30
# Csak ha a 2,5D megjelenítés érintett, a projektfüggőségek telepítése után
cd ../art/island
node --test *.test.mjs 2>&1 | tail -n 30
```

A motoros végigjátszás a `native/tests/PlaythroughChecks.java` és `VoyageChecks.java` útvonalát használja. Az eredményben külön szerepeljen a klasszikus győzelem, visszatöltés és a zátony folytatása. Ellenőrizd a hibás mentés visszagörgetését is. A korábbi számokat ne jelentsd saját új mérésként.

## Kiadási határok és átadás

A mainre kerülő `native/**` és `art/island/**` módosítás automatikus aláírt tesztkiadást indíthat. A gyökérben lévő Markdown-átadó nem érinti ezeket. Ne változtasd a kulcsot, a Secretseket, a csomagnevet és a verziót. A Play aláíró- és feltöltőtanúsítványa különbözhet. A Drive éles OAuth-beállítását a tényleges telepítési csatorna tanúsítványával kell ellenőrizni. Irányadó a `native/docs/DRIVE.md`, `native/docs/ANDROID_UPDATES.md` és `native/docs/ADMOB.md`. A Play Console állapota a repóból nem állapítható meg.

Befejezéskor röviden add meg az ágat, a commitot, a piszkozat PR linkjét, az érintett issue-t, az elvégzett próbákat és a még hiányzó bizonyítékot. A telefonos teszteket külön jelöld. Ha egy szabály nem igazolható, dokumentáld a hiányt, és haladj a biztonságosan elvégezhető próbákkal.
