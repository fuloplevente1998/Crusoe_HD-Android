# Játékmenet-bővítés

Ág: `muse/gameplay-expansion`, alap `codex/gentle-canopy` (d6bd755, PR #136).
Verzió, release és signing változatlan. A grafika/kamera Codexé (#87);
ez a kör csak játékmenetet, Napló-listát és dokumentációt érint.

## Audit (kiindulás)

- Napló: `JourneyJournal.java` – állapotfüggő útmutatás, útpont, recept.
- Történet I–VI: hajótörés, öböl, hajónapló-lap, klasszikus befejezés,
  Csendes-zátony finálé, „Hazatérek”/„Maradok még”, Világító ösvény (#111).
- Napi feladatok: 2/nap, eseményalapú, egyszeri jutalom, CSV8 állapot.
- Területek: fősziget 180×180, Uszadék-öböl (árapály), Csendes-zátony 32×32.
- Mentés CSV1–CSV8, folytatás-helyreállítás, Drive-szinkron.
- 120 tárgy, meglévő receptek; új tárgyazonosító ebben a szakaszban nincs.

Következtetés: nem párhuzamos rendszer épült, hanem a meglévő
történet-/napi minták általánosítása (`QuestCatalog` + `QuestManager`).

## 1. szakasz – Küldetésrendszer (kész)

- 32 küldetés stabil azonosítóval: 3 történeti lánc × 4
  (elveszett expedíció, világítótorony titka, vihar után),
  15 mellékküldetés, 5 titkos felfedezés.
- Aktiválás előfeltétel-küldetéssel; több lépéses célok (pl. 10 kő);
  előrehaladás a Naplóban; opcionális térképjelölő meglévő tárgyra;
  egyszer átvehető jutalom meglévő tárgyból; HU+EN cím/leírás.
- Események a meglévő horgokból: felszedés, készítés, evés, pihenés,
  tutajozás, öböl/zátony érkezés, történetbitek, minijáték-győzelem,
  napi jutalom. Régi mentésben a történetbitek szinkronizálódnak,
  visszamenőleges jutalomvesztés nélkül.
- Titkos küldetés teljesítésig rejtett a Naplóban.
- QA belépés: Beállítások → „Teszt: Küldetések” csak `.qatest`
  csomagban; a három lánc első küldetését átvehetőre készíti elő,
  a klasszikus mentést nem írja felül (külön QA mentés).
- Napi feladattípusok 3-ról 10-re: kő, horgászat, kókusz, készítés,
  evés, pihenés, tutajozás, gyűjtés, minijáték, területlátogatás.
  Eszközhöz kötött típus (horgászbot/kő) továbbra sem jelenik meg
  eszköz nélkül; tutajozás/látogatás csak öböl/zátony után.

### Mentési változás

- CSV9 = CSV8 + küldetésblokk, csak eltérő (nem alap) küldetésállapotnál.
  Érintetlen mentés a korábbi formátumban marad, régi buildek olvassák.
- CSV1–CSV8 betöltés változatlan, küldetés-alapértékekkel (migráció).
- A blokk szigorúan validált (index, haladás, jelzők, sorrend);
  sérült blokk elutasítva, az állapot csak teljes validálás után lép életbe.
- Jutalomátvétel tranzakciós: mentési hibánál állapot és tárgy visszaáll.
- Drive/fájlmentés ugyanazt a bájtformátumot viszi, külön rendszer nincs.

### Balansz

- Minden küldetés opcionális, a klasszikus útvonalat nem zárja el (softlock nincs).
- Jutalom kevés, meglévő fogyóanyag (főleg mangó, vitorlavászon, bambusz, kő),
  ritka kötelező alapanyagot nem ad és nem vesz el.
- A láncok a meglévő mérföldkövekre épülnek, mesterséges várakozás nincs.

### Tesztek

- `bash native/scripts/test_engine.sh` (JDK 21): motor-, túlélési (36),
  szöveg- (263) és új `QuestChecks` (166) ellenőrzés zöld.
- QuestChecks fedi: katalógus-számok/azonosítók/HU-EN, lánckapu,
  titkos láthatóság, kódolás-dekódolás és elutasítás, QA belépés,
  egyszeri jutalom, mentési hiba visszagörgetése, CSV9 körbejárás,
  régi (nem CSV9) mentés migrációja, eseményhorgok, 10 napi típus.
- Android felületi teszt és telefonpróba hátravan (CI/telefon).

## Sorrend és hátralévő szakaszok

2. Ködsziget: új bejárható terület tutaj-/hajózási előkészítéssel,
   garantált visszaúttal, térkép/mentés/lerakott tárgyak/újratermelődés.
3. Készítés és táborfejlesztés: 15–25 recept, 8–12 alapanyag;
   tárgyazonosító-tér csak egységes, visszafelé kompatibilis bővítéssel.
4. Időjárás és dinamikus világ: menthető állapot, figyelmeztetés,
   események; grafikai adatkapcsolat Codexnek dokumentálva.
5. Hosszabb végjáték és statisztika: választható célok, mentett
   statisztikák, végtelen túlélés, mentés megőrzésével.

Minden szakasz külön ágat és piszkozat PR-t kap, egymásra épülő alapággal.

## 2–5. szakasz (kész, egy csomagban)

### 2. Ködsziget
- Új 40×40 bejárható terület (`FogIsland.java`), determinisztikus terep,
  ugyanazok a csempe-/tárgyazonosítók. Zónák: déli homokos kikötő, nyugati
  pálmaerdő, északkeleti sziklás magaslat világítótoronnyal, középső
  édesvízi forrás, északi rejtett barlang kinccsel, nyugati elhagyott
  expedíciós tábor, keleti roncs lencsével, ritka nyersanyagok
  (gyógynövény, gyanta, kókuszrost).
- Megközelítés a Csendes-zátony kikötőjéből előkészítéssel
  (Expedíciós csomag, vagy tartós élelem + víz + lámpás); viharban nem
  indul, ködben fény kell. A visszaút a kikötőből mindig nyitva áll,
  viharban is; helyi élelem/víz/tutajanyag miatt nincs beragadás.
- Útkeresés/ütközés/térkép/minimap/lerakott tárgyak/állatok (kecske,
  papagáj, kígyó) a közös motorral, 2D és 2,5D nézetben is.
  Napló-útmutatás a Ködszigeten (`JourneyJournal.inFog`).
- QA: Beállítások → „Teszt: Ködsziget” csak `.qatest`.

### 3. Készítés és tábor
- 24 új tárgy (ID 120–143, eredeti 120 ID/recept változatlan, a
  `world.pack` érintetlen, kódbeli overlay `ExpansionCatalog.java`),
  19 új recept: faszén, kókuszrost, szárított/füstölt hal,
  tartósított gyümölcs, gyógytea, esővízgyűjtő, szárítóállvány,
  fejlesztett láda, függőágy, halcsapda, lámpás, javítókészlet,
  víztömlő, fejlesztett menedék, vitorlás tutaj, hajózási készlet,
  jelzőfény-alkatrész, expedíciós csomag.
- Táborelőnyök: láda mellett tároló 300→1000, függőágy/menedék gyors
  pihenés, menedék viharban teljes pihenési regeneráció, esővízgyűjtő
  esőben/vihar után vizet ad, halcsapda napi egy hal, szárítóállvány
  tartós élelmet nyit. Nem minden recept kötődik egy munkahelyhez.

### 4. Időjárás és dinamikus világ
- Determinisztikus 6 órás blokkok (`WeatherSystem.java`): napsütés,
  felhős, eső, trópusi vihar, köd, hőség; 1. nap nyugodt. Az előrejelzés
  a következő blokk, mentés nélkül is konzisztens; QA-felülírás CSV10-ben.
- Hatások enyhék: hőségben gyorsabb vízfogyás, esőben lassabb, viharban
  expedíció nem indul és a pihenés menedék nélkül gyengébb, ködben fény
  kell az expedícióhoz, esővízgyűjtő töltődik. Előzetes figyelmeztetés
  a Naplóban és időjárás-váltáskor.
- Hajnali világ-esemény naponta egyszer, determinisztikusan: partra
  mosott hordó/mangó/deszka/kagyló, madárraj, jó halfogás, palackposta,
  távoli hajó (világítótorony után más szöveg). Tárgy csak homokra,
  útvonalon kívül kerül.
- Grafikai adatkapcsolat: `IslandFrame` JSON `weather` + `forecast`
  mező; a 2,5D fény/köd erre reagál (`daylight.js`, `viewer.js`).

### 5. Hosszabb végjáték és statisztika
- Eredeti befejezés marad. Új célok: világítótorony helyreállítása
  (alkatrész + lencse + faszén + gyanta), mentőhajó jelzése, tengeri
  expedíciók a Ködszigetre, önellátó tábor (menedék + gyűjtő + láda +
  szárítóállvány), kincs, végtelen túlélés a Naplóból. Mentést egyik
  sem töröl; 6 új végjáték-küldetés (összesen 38).
- Menthető statisztika (`ExpansionState.java`): gyűjtés, készítés,
  evés, pihenés, hajózás, minijáték, expedíció, megtett távolság,
  meglátogatott helyszínek, egyedi készített tárgyak, felfedezési %.
  A számlálók ettől a buildtől számolnak.
- QA: Beállítások → „Teszt: Időjárás és végjáték” csak `.qatest`.

### Mentés
- CSV10 = CSV9 + Ködsziget-tárgyak + bővítési blokk, csak akkor íródik,
  ha bővítési állapot eltér (új tárgy, Ködsziget, időjárás/statisztika/
  végjáték, 32+ küldetésindex). Érintetlen mentés CSV5–CSV9 marad,
  régi build olvassa. CSV1–CSV9 alapértékkel töltődik; sérült blokk
  elutasítva; tranzakciós visszaállítás mentési hibánál.

### Tesztek
- `bash native/scripts/test_engine.sh`: motor + túlélés 36 +
  TextsChecks 287 + QuestChecks 194 + ExpansionChecks 1063 zöld.
- Node art-tesztek helyben nem futottak (`three` csomag hiányzik a
  munkakörnyezetben); Android UI-teszt és telefonpróba CI/telefon.
- 60 FPS nem állítható mérés nélkül; új 2,5D geometria nem került be,
  a meglévő kit-modellkészlet újrahasznosított, így a rajzolási hívások
  és a memória nem nőnek az új tárgyaktól.

### Hátralévő
- Telefonpróba: expedíció/visszaút, világítótorony, időjárás-hatások,
  táborépítmények, Napló-szakaszok mindkét tájolásban és nyelven,
  Ködsziget 2D/2,5D, teljesítmény.
- Dedikált 2,5D modellek az új tárgyakhoz (most meglévő kit-geometria
  eltérő méretben), lásd `GRAPHICS_REQUESTS.md`.
