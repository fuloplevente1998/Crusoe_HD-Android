# A talaj rajzolásának szűkítése

Az összehasonlítás alapja a 0.10 forrása (`2c2367f`). A terep eredeti háromszögeit ugyanabban a sorrendben rajzoljuk, a teljes rácson számolt normálvektorokkal. A kamera határolósíkjai soronként szűkítik a beküldött indexeket. A biztonsági ráhagyás a két frissítés között lehetséges kameraelmozdulást és elfordulást is lefedi. A terep megmarad a memóriában.

## Ellenőrzés

Az Androidhoz csomagolt megjelenítő futott Chromium és SwiftShader alatt az island térkép exportált adataival, 13 órakor, derült időben, rögzített 16 ms időlépéssel. Jelenetenként két frissítés után a második képkocka teljes háromszögszámát adja a táblázat. A felbontás 704×396, álló módban 396×704 volt.

| Nézet | x, z | Irány radiánban | Döntés | 0.10 | Szűkítve | Hívások mindkét esetben |
|---|---|---:|---:|---:|---:|---:|
| Part | 7, 149 | 0,78 | 1 | 559132 | 301196 | 30 |
| Sziget belseje | 90, 90 | 1,30 | 1 | 854682 | 654632 | 70 |
| Nézetváltás | 90, 90 | 2,88 | 0,5 | 574131 | 297613 | 38 |
| Felülnézeti végpont | 90, 90 | 0 | 0 | 615959 | 343115 | 41 |
| Álló | 90, 90 | 3,80 | 1 | 646484 | 389322 | 64 |
| Álló, nyugat | 90, 90 | −1,57 | 1 | 592891 | 350405 | 47 |

Mind a hat képpárban nulla eltérő képpont volt az ImageMagick AE mérésén. Az eredmény a WebGL-megjelenítőre vonatkozik. A natív 2D rajzolása nem változott.

Az `art/island` könyvtárban a `node --test terrain-window.test.mjs` ellenőrzi a lefedettséget, a 32 bites indexelést, a találati pontokat és a változatlan tartomány újrafelhasználását.

## Nyitott telefonpróba

Forgatáskor az indexek változása új adatfeltöltéssel jár. A helyi Node-mérésben 1000 fordulási lépésből a medián feltöltendő indexméret 784 kB, a p95 989 kB volt. A kisebb háromszögszám önmagában nem igazolja a jobb képkockaidőt. Azonos mentésből mindkét tájolásban mérendő a folyamatos forgás, haladás és nézetváltás. Ellenőrizni kell a szélső érintéseket, az esetleges terephiányt, a p95/p99 képkockaközt, a 33 ms feletti tüskéket és a WebView-kihagyásokat.
