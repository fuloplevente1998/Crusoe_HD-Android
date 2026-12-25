# Telefonos teljesítménymérés

A mérő a **Crusoe TESZT** (`.test`) és a `.qatest` csomagban érhető el, a rendes játékban nem jelenik meg.

1. Szünet → **Teszt** fül → „Teszt: FPS-mérés indítása”.
2. Játssz 90 másodpercig ott, ahol akadni szokott. Az eredmény magától megjelenik.
3. „Eredmény másolása”, és elküldeni.

A jelentés a felső réteg (`PerfMeter`) és a 3D nézet (`art/island/perf.js`) képkockáit külön adja meg. A 3D résznél látszik, hogy a program melyik része mennyi időt vitt, hány akadás volt 40 ms felett, mi okozta, és melyik mezőn történt. A „grafikus chip / rendszer” azt jelenti, hogy a várakozás nagy része nem a saját kódunkban telt.

**Telefon nélkül:** `art/island/tools/walk.cjs` végigsétál a térképen, és ugyanezt a jelentést adja. A kirajzolást kihagyja, ezért csak a saját kód okozta akadásokat mutatja, FPS-ígéretnek nem használható. `SLOWDOWN=4` lassabb processzort utánoz.

## Eddigi javítások (1.02)

- A tárgyfajták első elkészítése séta közben 100–200 ms-os megállást okozott lassított processzoron. Most a kezdőlap, a 2D nézet és a nyitott panelek alatt készülnek el (`viewer.js` `whileIdle`).
- A növények kiválogatása tömbönként halad, összehasonlító rendezés és ideiglenes tömbök nélkül (`world.js` `center`).
- Indulás: a modellek és a festett minták segédszálakon készülnek (`ahead.js`, `helper.js`), a shaderek egymás mellett fordulnak, a lap addig `wait` választ ad (`IslandRenderer.waits`). Harmadolt sebességű processzoron 13,1 mp helyett 7,4 mp. Ha a segédszál nem indul, minden a régi úton készül.
- A levélerek élsimítása a segédszálon árnyalatnyit más (a képpontok legfeljebb 0,2%-án látható mértékű), minden más modell és minta bitre azonos.
- A növényválogatás után a látvány nem változott: `tools/shoot_android.cjs` képei a három fokozaton képpontra egyeznek a korábbi változattal.

## Mérés telefonon: test158, Samsung SM-A576B, Ultra, 120 Hz

3D 35 FPS (közép 27,9 ms, p95 48,2), saját munka 9,8 ms, a 40 ms feletti képkockák 99,8%-a grafikus chip vagy rendszer. A felbontás már a legkisebb léptéken állt. A felső réteg 92-szer rajzolódott másodpercenként.

- test159: a felső réteg a 3D képkockához igazodik (`IslandRenderer.pacing`), a jelentés bontja a várakozást (`PerfReport.waits`), és a **Grafikus próba** (`trials.js`) részenként megméri a látvány árát. A következő gyorsítást ennek eredménye dönti el.
- Az eredmény ablaka csak a saját **Bezárás** gombjával zárható, és a **Teszt: Utolsó mérés eredménye** gombbal újra megnyitható (`crusoe-perf` beállítás, nem a játékmentés része).

## Korábbi eljárás (.qatest)

A mérő csak a `.qatest` QA csomagban érhető el, release-ben nem jelenik meg.
60 FPS csak ezzel a készülékes méréssel állítható; mérés nélkül nincs állítás.

## Eljárás (Levi telefonján)
1. Telepítsd a QA APK-t (külön csomag, a rendes mentést nem írja felül).
2. Indíts játékot, menj sűrű erdős részre a főszigeten.
3. Beállítások → „Teszt: FPS-mérés indítása”. A képernyőn overlay mutatja az
   átlag FPS-t, p95 képkockaidőt és az eltelt időt.
4. Mozogj folyamatosan legalább 60 másodpercig (fordulás, kameraforgatás is).
5. Beállítások → „Teszt: FPS-mérés leállítása”. Az eredmény panelen:
   átlag FPS, átlag/p95/legrosszabb képkockaidő, 1% low FPS.
6. „Eredmény másolása” egy koppintással vágólapra teszi; küldd el, vagy
   képernyőképezd le.
7. Ismételd meg külön 2D és 3D nézetben, és ha lehet Ködszigeten is
   („Teszt: Ködsziget” QA belépés). A mérés indításakor rögzül a nézet neve.

## Értelmezés
- Átlag FPS közel 60 és p95 ≤ 16,7 ms: stabil 60 FPS az adott helyen.
- 1% low mutatja a látható akadásokat; a legrosszabb képkocka egyszeri
  töltési tüske is lehet, ezért p95 és 1% low az irányadó.
- Fél másodpercnél hosszabb szünetek (panel, appváltás) nem számítanak bele.
