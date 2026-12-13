# A 2,5D szigetvilág modelljeinek forrásai

A Déli parton bevezetett modellek mindhárom területen használhatók. A `south` előtag a Blender-export eredeti modellneveit őrzi. A dzsungel liánjait a `world.js` saját geometriából építi. A területek talaj-, kő- és vízszíneihez nem került be új külső fájl.

## Külső geometria

[Quaternius · LowPoly Survival Pack](https://opengameart.org/content/lowpoly-survival-pack), **September 2020**, [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/). A szerző OpenGameArt-oldalán és a letöltött csomag `License.txt` fájljában is CC0 1.0 szerepel. A [forráscsomag](https://opengameart.org/sites/default/files/survival_pack_-_sept_2020.zip) ingyenesen letölthető volt. A ZIP és a fel nem használt modellek nem kerültek a repóba.

| Tárgy a játékban | Átvett geometria a csomag OBJ könyvtárából | Saját kidolgozás és kimenet a Crusoe.glb-ben |
|---|---|---|
| Fejsze | Quaternius · Axe.obj | Új arányok, ívelt fa, kőszínek és külön liánkötések. Az eredeti tárgy helyén a `southHatchet` jelenik meg. |
| Sátor | Quaternius · Tent.obj négy sarokcöveke | A saját sátor váza, átkötései, nyitott bejárata és fekhelye maradt. Új, aszimmetrikus vászon, szegély és javítófolt került a `southTent` modellre. |
| Láda | Saját geometria, nincs külső forrás | A saját korábbi kincsesláda mellé készült a `southChest`. Egyenként illesztett deszkák, kopott világos fedél, vasalat és szegecsek. A Kenney Pirate Kitből nem vettünk át fájlt. |
| Tutaj | Quaternius · Raft_Paddle.obj | A `southRaft` a saját rönktutaj változata, a vízvonal azonos. Változatos átmérők, bütük, keresztezett kötések, kötélzet és a fedélzetre erősített, átméretezett faevező. |

## Újraépítés

Az `art/island/cc0` három OBJ-részlete csak a szükséges pontokat, felületeket és anyagcsoportokat tartalmazza. A `python3 cc0/extract.py /út/a/csomaghoz.zip` az eredeti archívumból megismétli a kivonatolást, előtte ellenőrzi a csomag SHA-256 értékét. A normál buildhez ez a lépés és a ZIP nem kell.

Az `art/island` könyvtárban az `npm run models` futtatja a `south.py`, `camp.py`, `props.py` és `flora.py` eljárásait a Blender-export részeként. Kimenet az `art/island/Crusoe.glb`, a szerkeszthető helyi változat a `build/Crusoe.blend`. Az új fűcsomó, pálmaváltozat és felületárnyalás saját munka. A korábbi karakter, animációk, tárgyak és a 2D rajzok továbbra is a repó meglévő anyagai. A fenti licencellenőrzés kizárólag a jelölt külső részekre vonatkozik. A régi Java-anyagok terjesztési jogát nem igazolja.
