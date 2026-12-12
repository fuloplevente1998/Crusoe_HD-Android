# Történet-bővítés · Csendes-zátony

Natív bővítés, nem eredeti Java ME tartalom. A grafika külön feladat
(#87): az új helyszínek meglévő csempe- és tárgyazonosítókból állnak,
új sprite, textúra vagy paletta ebben a munkában nem készül.

## A ág · `muse/crusoe-2d-map-expansion`

- `QuietReef.java`: külön régió (területazonosító 2), külön 32×32-es
  pályaadat. Az eredeti 180×180-as pálya, járhatóság és `world.pack`
  változatlan. A járhatóság csak ebből az adatból következik; a 2D és a
  2,5D nézet ugyanazt olvassa a motoron keresztül, második játékszabály
  nincs.
- Helyszínek (csempe = y*180+x): Kikötőpart érkezés (6,27) száraz
  homokon, pálma-félkörrel; Elhagyott tábor sátorral (9,18), kihűlt
  tűzrakóhellyel (10,19), hordóval (11,18) és késsel (10,18); Északi
  szirt jelzőhelye (24,5) sziklagyűrűben, először a nyugati hosszú
  ösvényen érhető el a (20,6) résen át. A jelzőtűz anyaga (kő, ág,
  száraz fű) a szigeten beszerezhető.
- Rönkös rövidítés: farönk (11-es tárgy) a csatornán (24,12), a szirt
  lejtője (24,11) és a déli part (24,13) között. Csak a mentett
  `reefShortcutOpen` állapot megnyitása után járható; a hosszú út
  mindkét állapotban működik. A keleti és nyugati fél sziklafallal
  (x=17) válik el, talajkapcsolat csak a déli parton van, ezért a
  megnyitott rövidítés valódi megtakarítás.
- Uszadék-öböl: új történeti interakciós pont a keleti füves sávon
  (16,11), külön történeti adatként (`DriftwoodCove.LOG_PAGE_*`). A régi
  csemperétegek, útvonalak és árapály-szabály nem változnak; a pont nem
  fizikai akadály. A történeti réteg helyezi oda a meglévő hordójelölőt
  és kezeli az interakciót.
- Mentés: CSV8 csak akkor íródik, ha a zátony állapota eltér a
  kezdetitől (terület, tárgyak vagy rövidítés). Tartalma a CSV7 mezői
  plusz a zátony tárgyai és a rövidítés állapota. CSV1–CSV7 betöltése
  változatlan, zátony-alapértékekkel.
- Az új régió játékból még nem elérhető: a motor `enterReef()` belépési
  pontját ebben az ágban egyetlen képernyő sem hívja. A térképnézet és a
  2,5D adatút már a zátonyt is megjeleníti a meglévő jelölőkkel
  (sátor, tűzrakóhely, hordó, farönk), ha a motor ott áll.
- Próba: `EngineChecks.reefMapChecks` — oda-vissza út a három fő pont
  között, rövidítés előtte/utána és betöltés után, koordináták nem
  keverednek a mentésben, eredeti térképadat változatlan.

## Grafikai agentnek átadandó (későbbi, külön feladat)

- Meglévő assetekkel kirakott új helyszínek: kikötőpart pálma-félkörrel,
  elhagyott tábor (sátor, kihűlt tűz, hordó), északi szirt jelzőhelye,
  csatornán fekvő rönk.
- Opcionális ötlet, csak az új szigetre: világos homokos/türkizvizes
  paletta a régi sziget és a közös assetek módosítása nélkül.
