# QA képkocka-mérés (2D és 2,5D akadás)

Csak a külön telepíthető QA csomagban érhető el
(`hu.crusoe.standalone.fresh.qatest`). A kiadási (Fresh) csomagban nincs
beállítási belépő, a mérés alapból ki van kapcsolva, és a JS-oldal csak
akkor mér, ha az állapot `qa` sorszámot hordoz — azt kizárólag a QA
csomagban futó, kézzel indított mérés küldi. Nincs új jogosultság,
hálózati port vagy JS–Java híd; az export a mérés lezárása után fut.

## A #184 külön teljesítménypróbája

A `codex/184-perf-qa` ág a #119 műszerezését illeszti az új 2,5D grafikához és a kis tárgyváltozások küldéséhez. Ez az ág tesztelésre szolgál, a #184-be és a mainbe nem kell beolvasztani.

A 90 másodperces mérés alatt a natív rajzolás üteme és a sikeres WebGL-visszahívások másodpercenkénti száma látható, fél másodperces ablakokban. Az összesítőben az 1% low a leglassabb egy százalék átlagos képkockaközéből adódik. A JS-oldali ütem a WebGL-hívások kezdetei között mért időből származik. A ténylegesen kijelzett képkockák számát ezek nem igazolják.

## Indítás

1. Indítsd el a játékot a tesztmentés másolatával (a QA csomag külön
   tárhelyet használ, a rendes mentést nem érinti).
2. Főmenü → Beállítások → **Teszt: Mérés indítása (90 mp)**. Angolul **Test: Start measurement (90 s)**. A külön FPS-gomb a rövid, kézi próbához való.
3. A képernyőn visszaszámlálás fut; 90 mp után a mérés magától lezárul,
   és megjelenik az összesítő. Korábban is leállítható ugyanott.
4. Az összesítő megosztható szövegként; a mintafájl (CSV) és az
   összesítő szövegfájlként is mentődik az app külső mappájának `perf/`
   almappájába (az útvonal az összesítőben látszik).

## Telefonos próba (összehasonlítható körök)

Ugyanazzal a mentésmásolattal, napszakkal és útvonallal, ugyanazon a
telefonon:

- 10 mp bemelegítés (mérés nélkül), majd mérés indítása.
- **90 mp nyugalom a táborban** (külön kör 2D-ben és 2,5D-ben).
- **90 mp séta és fordulás sűrű erdőben** (külön kör 2D-ben és 2,5D-ben).
- Minden kör külön álló és fekvő helyzetben is.
- Ellenőrizd, hogy az összesítőben legalább **3 automatikus mentés**
  látszik; ha nem, a kör túl rövid volt a mentési kérdéshez.
- A gyanús szakaszt háromszor ismételd. Egy kört futtass mérés nélkül
  is ugyanott, hogy a mérés saját többletterhe becsülhető legyen.

## Mit küldj vissza

Körönként az összesítő szövegét (megosztás gomb) és lehetőleg a CSV
mintafájlt, megjelölve: nézet (2D/2,5D), tájolás, helyszín
(tábor/erdő), napszak. A készülék, Android, WebView, felbontás és
tájolás az összesítő fejlécében szerepel.

## Mit mér, mit nem

- Natív képkockaköz nyers, monoton órával (a játék 100 ms-os dt-korlátja
  és a felbontás-szabályozó 150 ms-os szűrője nem dob el mintát).
  Szünet/menü/háttér külön jelölve, nem számít a közök közé.
- Játékfrissítés, automatikus mentés és a keret CPU-ideje külön; a
  mentéses képkockák `MENTÉS` jelölést kapnak mindkét nézetben.
- 2,5D: natív hívások, készültség/sending miatti kihagyások, elküldött
  frissítések, sikeres/hibás visszahívások, `IslandFrame.update` és az
  `evaluateJavascript` oda-vissza ideje külön. A `pick` és az
  induláskori státuszlekérdezés nem számít bele.
- Világátadás: reset, tárgyellenőrzés, változás, teljes
  tárgyréteg-küldés (karakterhossz, nem mért IPC-bájt), glide.
- JS: `items.update`, `world.center`, `renderer.render` CPU-ideje,
  rajzolási hívások, háromszögek, rajzpuffer, `resolution.scale`
  váltásai, tárgyréteg-dekódolás és glide-interpoláció ideje.
- A Java és JS időbélyegek nem vonódnak ki egymásból; a minták QA
  sorszámmal párosulnak. A `renderer.render` visszatérése nem igazolja
  a GPU befejezését; a kijelzett képkocka és a GPU-idő ebből a mérésből
  **ismeretlen** (Android 12+ készüléken Perfetto FrameTimeline adna
  róla adatot). A QA debug sebességéből nem következik éles 60 FPS.
