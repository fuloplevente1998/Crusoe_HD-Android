# Irányítás és mentésszinkron

A főmenü **Beállítások** menüjében egymástól függetlenül kapcsolható az érintések hangja és rezgése. A **Tarisznya**, a **Készítés** és a **Napló** tömör, görgethető panelen nyílik meg. A játéktér alján a közeli célponthoz és a helyszínhez illő kis gombok jelennek meg, például **Felvétel**, **Horgászat** vagy **Pihenés**.

## Mentés Google Drive-ra

1. A **Beállítások** menüben válaszd az **Új mentésfájl** lehetőséget. Az Android fájlválasztójában válaszd ki a Google Drive-ot, és mentsd el a fájlt. A Drive-fiókot az Android fájlválasztója kezeli.
2. Másik készüléken a **Mentésfájl kiválasztása** gombbal nyisd meg ugyanezt a fájlt, majd hagyd jóvá a visszaállítást. Ha van eltérő helyi mentésed, a játék mindkét változat idejét megmutatja.
3. Később a **Szinkronizálás** gombbal hasonlíthatod össze a helyi és a Drive-mentést. Eltérés esetén kiválaszthatod, melyik változatot tartod meg.

A helyi játék és mentés internet nélkül is használható. A Drive eléréséhez a Google Drive-nak meg kell jelennie az Android fájlválasztójában.

## Tutajozás

1. A **Törött tutaj** mellett válaszd az **Építés** gombot, majd a **Tutaj** receptet. A meglévő recept kéri az anyagokat, a fűrészt és a kalapácsot. A szerszámok megmaradnak.
2. A víz szélén válaszd a **Felszállás** gombot. Az érintőkar a vízen kormányozza a tutajt.
3. Szabad partszakasz mellett a **Kikötés** gombbal lépj a partra. A tutaj a víz szélén marad, és újra használható. A játék menti a tutajon levést és az aktuális pozíciót.

A 0.7.7-es teszt a roncs környezetében igazolja a teljes műveletsort. A kezdőpartról odavezető útvonal még fejlesztés alatt van.

## Minijátékok

| Játék | Bal oldali érintőkar | Jobb oldali gomb |
| --- | --- | --- |
| Vadászat | Bal/jobbra: szög. Fel/le: erő, így a röppálya és távolság. | Lövés |
| Kókuszdobálás | Bal/jobbra: szög. Fel/le: erő. | Dobás |
| Horgászat | A horog mozgatása két irányban. | Megakasztás, amikor a horog a halon van |
| Hálózás | Nincs szükség célzásra. | Merítés |

A kar tartásával folyamatosan állítasz, elengedéskor megmarad a célzás. A kart egy ujjal tarthatod, a gombot közben másik ujjal nyomhatod meg. A kar felengedése nem lő. A játék háttérbe küldése megszakítja az aktív érintést.

Horgászatnál kapás után felfelé mozgasd a kart, amíg a hal a felszínhez ér. A horog közvetlen húzása is működik.

Kókusz leveréséhez állj egy kókuszpálma mellé, és koppints a **Kókusz** gombra. Egy körhöz egy kő kell. Tíz dobásból legalább öt kókuszt kell leverni, kókuszonként két találattal. Az első találat után 11 másodpercig remeg a kókusz. Ezen belül kell a második találat. A sikeres kör jutalma egy kókusz a tarisznyában.

![Kókuszdobálás](previews/coconut-joystick.png)

[Horgászat](previews/fishing-joystick.png) · [Vadászat](previews/hunting-joystick.png)

A képek Android/Skia felületi tesztből készültek, irányítás-ellenőrzéshez előkészített helyzetekben. A minijátékok még fejlesztés alatt állnak; a pontos eredeti viselkedéshez viszonyított eltérések: [MINIGAMES.md](../planning/MINIGAMES.md).
