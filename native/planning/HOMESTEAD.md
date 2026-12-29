# Társak, veteményes, eredmények

A PR #189 játékmeneti része. A felhasználó kérte: megszelídíthető papagáj, kecskekarám tejjel, veteményes és a Naplóban gyűjtött eredmények. Péntek: [FRIDAY.md](FRIDAY.md).

Régi recept, cél, tárgyszám vagy járható út nem változott. Új tárgy sincs: a tejet helyben issza meg, a vetőmag maga a termés.

## Szabályok · `Homestead.java`

| Mi | Hogyan |
| --- | --- |
| Papagáj | A (34,118) mezőn, a dzsungelben ül. Naponta egy gyümölcsöt fogad el, a harmadikra megszelídül. Utána minden szigeten elkísér. |
| Figyelmeztetés | Nyolc mezőn belül jelzi az aligátort, a jaguárt és a kígyókat: hang, felirat iránnyal, és a madár arra fordul. Húsz másodpercenként legfeljebb egyszer szól. A következő napszak viharát is jelzi. |
| Karám | 3×2 mező, 8 ág, 4 bot, 2 kötél. Csak ott áll meg, ahol körben egy szabad sor marad, ezért utat nem zárhat el. Nem járható át. |
| Kecske | Vadkecske két mezőn belül és egy kötél: „Kecske befogása”. Három fér el. |
| Név | A szelíd papagáj és a karámbeli kecskék neve (16 betű, `CampLife`, mentés: CSV13, [ISLAND_LIFE.md](ISLAND_LIFE.md)). A karám bontásakor a kecskék neve elvész. |
| Tej | Naponta egyszer, kecskénként +8 étel és +14 víz. |
| Veteményes | Három ágyás egy sorban, 4 bot, 4 ág, 2 száraz fű. Járható, de más nem építhető rá. |
| Termés | Burgonya, ananász, gyapot, gyógynövény. Egy darab kell a vetéshez, négy terem. Hajnali négykor nő egy fokozatot, ha vizes. Három fokozat után érett. Víz nélkül vár, nem pusztul el. |
| Öntözés | Egy esővíz az egész veteménynek, a tarisznyából vagy a szigeten álló hordóból (`WaterStore`), az eső ingyen öntöz. |
| Bontás | Minden alapanyag visszajár, a kecskék szabadon futnak, az elvetett növény elvész. |

Építés: Készítés → „Karám és veteményes”, vagy a Naplóból. Ablakok: `HomesteadPanel.java`. Rajz: `HomesteadArt.java` (2D, ikonok, érmek) és `homestead*.js` (3D).

## Eredmények · `Achievements.java`

Húsz érem (az utolsó négy a tengerhez, a kenuhoz és az otthonhoz tartozik), a Napló tetején az „Eredmények és társak” gomb mögött. Régi mentés betöltésekor a már teljesített érmek egyszerre, egyetlen üzenettel érkeznek. A megszerzett érem megmarad.

## Mentés

A CSV10 bővítési blokk **4-es elrendezése**: a 3-as 40 mezője után 16 új. Csak akkor íródik, ha ezek közül valamelyik nem nulla, addig a mentés bájtra a régi. Az 1–3-as elrendezés továbbra is olvasható. Az 1.0 a 4-es elrendezést már nem olvassa. Az 5-ös: [LIVING_SEA.md](LIVING_SEA.md).

| Hely | Mező |
| --- | --- |
| 40 | a papagáj bizalma, 0–3 (3: szelíd) |
| 41 | az utolsó etetés napja |
| 42 | a karám északnyugati mezője + 1, 0: nincs |
| 43 | kecskék a karámban, 0–3 |
| 44 | az utolsó fejés napja |
| 45 | a veteményes bal szélső mezője + 1, 0: nincs |
| 46–48 | ágyások: növény (3 bit, 0–4), fokozat (2 bit), vizes (32) |
| 49 | az érmek bitjei |
| 50 | 1: látta a papagájt, 2: aratott már |
| 51–55 | Péntek, lásd [FRIDAY.md](FRIDAY.md) |

Ellenőrzés: `HomesteadChecks` (szabályok, sikertelen mentés, mentés-betöltés, útvonalak, angol szövegek), `HomesteadViewTest`, `homestead.test.mjs`.
