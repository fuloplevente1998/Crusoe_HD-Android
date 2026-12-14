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
