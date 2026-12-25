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
| Otthon · `Hut.java` | A saját kunyhónál hat berendezés: ágy, asztal, polc, lámpás, trófea, szőnyeg. Darabonként 3%-kal lassabban fáradsz. |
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
| 13 | a játékos kunyhójának külső díszei (a kunyhó az `objects` 10-es tárgya ugyanott) | berendezés bitjei | 0 |

A 3D állapotban minden képkockában: `sea` (nincs, 1 delfinek, 2 cápauszony) és `mate: 1`, ha Péntek a tutajon ül. Mindkettő csak `afloat` mellett jön.

Berendezés bitjei: 1 ágy, 2 asztal, 4 polc, 8 lámpás, 16 trófea, 32 szőnyeg.

## Részletek

- A teknős, a palack, az evező és a kenu helyét a játék keresi ki: gyalog elérhető, szabad homok a víz mellett. A kenu csak a saját mezőjét zárja el, körülötte mindig szabad az út.
- A kenu javítása 3 deszka, 2 kötél, 1 gyanta. Kievezni napközben, jó időben, naponta egyszer lehet: 2 hal és 12 energia.
- A Naplóban régóta létező két napi feladat változatlan. A kihívás ezektől külön él, reggel 5 után jelentkezik be.
- Négy új érem: A tenger barátja, Üzenetek a tengerről, Két evező, Otthon, édes otthon.

## Mentés

A bővítési blokk **5-ös elrendezése**: a 4-es 56 mezője után 24 új (`ExpansionState.sea`). Csak akkor íródik, ha valamelyik nem nulla; a kihívás miatt ez a 2. naptól szinte mindig így van. Minden régi mentés olvasható. **Az 1.01 és a test159 az 5-ös elrendezést már nem olvassa.**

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
| 76–79 | fenntartva, 0 |

A delfinek, a cápa és a parton járó teknős helye nem mentett állapot.

Ellenőrzés: `SeaChecks` (szabályok, sikertelen mentés, útvonalak, mentés-betöltés, angol szövegek), `SeaViewTest` (ablakok), `SeaArtTest`, `sea-life.test.mjs`.
