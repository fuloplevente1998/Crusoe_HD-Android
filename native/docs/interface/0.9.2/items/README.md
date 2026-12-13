# A 2D tárgyak térbeli megfelelői

[A játék 2D rajzai](items.jpg) · [A Blender-modellek azonos sorrendben](models.jpg)

A 2D táblát az `itemArtReferenceForIslandModels` Android-próba rajzolja ki. A második táblán az Android nézet `makeObject` függvényével betöltött modellek szerepelnek egységes megvilágítással, egyenként a cellába igazított mérettel. A játékban a méret és a megvilágítás eltér. A 95-ös hely szándékosan üres.

A `camp.py` tartalmazza a tábort és a műhelyeket, a `supplies.py` a kisebb tárgyakat, ruhákat, halakat és kagylókat, a `props.py` a tengeri járműveket, szerszámokat és gyűjthető növényeket. Az `art/island` könyvtárban az `npm run models` újraépíti a Blender-könyvtárat és a játékba csomagolt GLB-t. A `node --test *.test.mjs` többek között ellenőrzi a 119 hozzárendelést, a tábor méreteit és a tűz animált részét.

A mentésben továbbra is az eredeti azonosítók szerepelnek. Új tárgy, recept vagy játékszabály nem került be.
