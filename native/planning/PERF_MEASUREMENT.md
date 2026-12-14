# Telefonos teljesítménymérés (QA)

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
7. Ismételd meg külön 2D és 2,5D nézetben, és ha lehet Ködszigeten is
   („Teszt: Ködsziget” QA belépés). A mérés indításakor rögzül a nézet neve.

## Értelmezés
- Átlag FPS közel 60 és p95 ≤ 16,7 ms: stabil 60 FPS az adott helyen.
- 1% low mutatja a látható akadásokat; a legrosszabb képkocka egyszeri
  töltési tüske is lehet, ezért p95 és 1% low az irányadó.
- Fél másodpercnél hosszabb szünetek (panel, appváltás) nem számítanak bele.
