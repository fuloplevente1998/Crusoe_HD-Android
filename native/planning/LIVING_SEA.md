# Élő tenger, Péntek kenuja, otthon, napi kihívás

A felhasználó kérte mind a négyet (1.02). Régi recept, cél, tárgyszám és járható út nem változik, új tárgy nincs.

## Szabályok

| Mi | Hogyan |
| --- | --- |
| Delfinek · `SeaLife.java` | Mély vízen, nappal, jó időben időnként a tutaj mellett úsznak. Naponta egyszer +10 energia. |
| Cápauszony | Mély vízen este, éjjel vagy rossz időben köröz. Nem bánt. |
| Teknős | A 3. naptól minden második éjjel kijön egy homokos partra. „Teknős” gomb: csendben megnézed, fészket rak. |
| Fészek | Hat nap múlva hajnalban kikelnek a kicsik, és a tengerhez másznak. |
| Palackposta | A 4. naptól háromnaponta egy a parton, összesen tíz levél. A Naplóban újraolvashatók. Némelyik a kincses helyek egyikét is elárulja. |
| Péntek kenuja · `Canoe.java` | A közös máglya utáni naptól: törött evező, a sodródott kenu, közös javítás, első út. Utána naponta egy közös halászat, és Péntek a tutajodra is felül. |
| Döntés | Az első út után megbeszélitek: Péntek veled tart haza, vagy a szigeten marad. Bármikor megváltoztatható, a befejezés szövege ezt követi. |
| Otthon · `Hut.java` | A saját kunyhónál hat berendezés: ágy, asztal, polc, lámpás, trófea, szőnyeg. Darabonként 3%-kal lassabban fáradsz. Kész ággyal a hosszú pihenés 3 helyett 2 perc, nagy ággyal 1 perc, kintről is. A megszőtt szőnyeg gyékényszőnyegként bevihető. |
| Napi kihívás · `Challenge.java` | Reggelente egy feladat este nyolcig, azonnali jutalommal. Minden ötödik nagyobb ajándékot ad. |

## A rajzok szerződése

Helyek (`Homestead.places`, 3D: `home`): `[kind, tile, a, b]`, tile = y*180+x.

| kind | Mi | a | b |
| --- | --- | --- | --- |
| 8 | tengeri teknős a homokon | irány, 0–7, 0 kelet, 2 dél | 0 |
| 9 | fészek | 0 homokhalom, 1 kikelő, a víz felé mászó kicsik | irány a víz felé, 0–7 |
| 10 | üvegpalack levéllel, félig a homokban | 0 | 0 |
| 11 | törött evező a homokban, kötéldarabbal | 0 | 0 |
| 12 | Péntek kenuja a parton, kb. 2,4 mező hosszú, a mező közepén | 0 törött, 1 kijavított | irány, 0–7 |
| 13 | a játékos kunyhójának külső díszei (a kunyhó az `objects` 10-es tárgya ugyanott) | berendezés bitjei | 1: a táblák csukva, 2: a lámpás el van oltva |

A 3D állapotban minden képkockában: `sea` (nincs, 1 delfinek, 2 cápauszony) és `mate: 1`, ha Péntek a tutajon ül. Mindkettő csak `afloat` mellett jön.

Berendezés bitjei: 1 ágy, 2 asztal, 4 polc, 8 lámpás, 16 trófea, 32 szőnyeg.

## Részletek

- A teknős, a palack, az evező és a kenu helyét a játék keresi ki: gyalog elérhető, szabad homok a víz mellett. A kenu csak a saját mezőjét zárja el, körülötte mindig szabad az út.
- A kenu javítása 3 deszka, 2 kötél, 1 gyanta. Kievezni napközben, jó időben, naponta egyszer lehet: 2 hal és 12 energia.
- A Naplóban régóta létező két napi feladat változatlan. A kihívás ezektől külön él, reggel 5 után jelentkezik be.
- Négy új érem: A tenger barátja, Üzenetek a tengerről, Két evező, Otthon, édes otthon.

## A kunyhó belül

A felhasználó kérte: belépéskor képváltás, bent nagyobb tér, szabadon elhelyezhető tárgyak, 3D-ben az ablakon át a valódi sziget látszik.

`HutRoom.java`: 7×5 cella (x nyugat→kelet, y észak→dél), a (0,0) sarok északnyugaton. Ajtó a déli falon, a (3,4) cellánál. Beépített tárolóláda a (6,0) cellában, háttal északnak. Ablakok: `HutRoom.WINDOWS`: északon a 2. oszlop, keleten és nyugaton a 2. sor, délen az 1. és 5. oszlop. Crusoe a játék többi része számára az ajtó előtt áll, ezért a mentés mindig kint folytatódik.

Forgás (a tárgy háta merre néz): 0 észak, 1 kelet, 2 dél, 3 nyugat.

| # | Tárgy | Hely |
| --- | --- | --- |
| 0 | ágy | 2 cella: a megadott a fejrész, a másik előtte (0 forgásnál a déli szomszéd) |
| 1 | asztal | 1 cella |
| 2 | polc | 1 cella |
| 3 | lámpás | a gerendáról lóg, alatta járni lehet |
| 4 | trófeák | falon, a cella szélén, a forgás adja a falat |
| 5 | szőnyeg | 2×2 cella, a megadott az északnyugati, rá lehet lépni |

**A függő lámpás eloltható.** Mentés: a berendezés bitjei mellett, ugyanabban a mezőben (`sea[13]`, a sátornál `sea[20]`) a 64-es bit (`Hut.LAMP_OUT`); a régi mentésben 0, ott ég, mint eddig. Gomb a lámpás alatt, ha sötét van: „Lámpás eloltása” / „Lámpás meggyújtása”.

**Zárás éjszakára.** Az öt ablak zsalutáblái a mentésben ugyanott a 128-as bit (`Hut.SHUTTERS`), kintről is látszik. Gomb ablaknál, 17 óra után az ajtónál is: „Zárás éjszakára” a táblákat és az ajtót csukja, „Ablakok kinyitása” mindent nyit. Az ajtó magában továbbra sem mentett. A 3D `room` ilyenkor `shutters: 1`-et is tartalmaz. Csukott táblák mögött nappal is ég a lámpás.

**A sátor belül:** 3×4 cella, ajtó a déli oldal közepén, a (1,3) cellánál; ablaka, beépített ládája, vendége nincs. Tárgyai a kunyhóéval azonos számon: 0 hálózsák (2 cella), 2 fonott láda (1 cella), 3 függő lámpás. A 3D `room` ilyenkor `tent: 1`-et is tartalmaz, a szoba közepe a sátor mezőjének közepe. 2D: `TentArt.draw(…)`, a `RoomArt`-tal azonos paraméterekkel; a festett kép a `SeaArt.TENT`. A berendezés a játékosé, lebontáskor vele megy. Hálózsákkal a hosszú pihenés 2 perc.

2D: `RoomArt.draw(Canvas c, HutRoom room, GameEngine game, float width, float height, float clock, Runnable hero)`. A `hero` akkor hívandó, amikor Crusoe a mélységi sorrendben következik, úgy eltolt és nagyított vászonnal, hogy a talpa a (0,0), és az egység a 2D-világ szokásos egysége (Crusoe 106 magas). A kezében tartott tárgy a `room.held()`, helye a `room.place(i)`, zöldes, ha `room.fits()`, különben pirosas. A szoba körül a kunyhó vagy a sátor valódi környéke látszik a térképről (`RoomWorld.around`), a tárolóláda és a lámpás a játék saját tárgyképe.

3D, minden képkockában, amíg bent van: `room: {tile, things: [[#, x, y, forgás], …], held: # vagy -1, fits, lit, guest: cella vagy -1, letters: 0–10, medals: 0–20}`. A cella 0,5 mező (1,28 egység), a szoba közepe a kunyhó mezőjének közepe. A képkocka `x`, `z` értéke ilyenkor Crusoe helye a szobában.

## Mentés

A bővítési blokk **5-ös elrendezése**: a 4-es 56 mezője után 32 új (`ExpansionState.sea`). Csak akkor íródik, ha valamelyik nem nulla; a kihívás miatt ez a 2. naptól szinte mindig így van. Minden régi mentés olvasható. **Az 1.01 és a test159 az 5-ös elrendezést már nem olvassa.**

| Hely | Mező |
| --- | --- |
| 56 | látott már: 1 delfint, 2 cápauszonyt, 4 teknőst, 8 kikelést |
| 57–58 | a fészek mezője + 1, a rakás napja |
| 59 | az utolsó teknős napja |
| 60–61 | a palack mezője + 1, az utolsó érkezés napja |
| 62 | az elolvasott levelek bitjei |
| 63 | az utolsó delfines nap |
| 64–65 | a kenu lépése (0–5), a javítás vagy az utolsó út napja |
| 66–67 | az evező és a kenu mezője + 1 |
| 68 | 1: Péntek felül a tutajra, 2: marad, 4: hazatér |
| 69 | a berendezés bitjei |
| 70–75 | kihívás: fajta, nap, állás, teljesítve, megtett út az induláskor, az utolsó teljesítés napja |
| 76 | a sátor berendezésének bitjei (1, 4, 8) |
| 77–79 | a hálózsák, a fonott láda és a lámpás helye a sátorban, a kunyhóéval azonos írásmóddal, 3 cella széles sorokkal |
| 80–85 | a hat bútor helye: 1 + cella × 4 + forgás, 0: az eredeti helyén |
| 86–87 | fenntartva, 0 |

A delfinek, a cápa és a parton járó teknős helye nem mentett állapot.

Ellenőrzés: `SeaChecks` (szabályok, sikertelen mentés, útvonalak, mentés-betöltés, angol szövegek), `SeaViewTest` (ablakok), `SeaArtTest`, `sea-life.test.mjs`.
