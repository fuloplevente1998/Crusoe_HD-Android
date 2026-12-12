# Crusoe · Bejárható látványterv

A [3D terv](../../native/docs/CRUSOE_3D_PLAN.md) böngészős próbája. A mezítlábas, piros kendős Robinson ugyanazon a pályán válthat felülnézet, külső és belső 3D kamera között. A két terület a fősziget (180 × 180) és az Uszadék-öböl apálykor (24 × 24).

![Kezdőpart, külső kamera](shore.jpg)

| Dzsungel | Kalózhajóroncs |
| --- | --- |
| ![Robinson és a tukán](jungle.jpg) | ![A hajóroncs a parton](wreck.jpg) |

## Indítás

JDK 21, Python 3, Node.js 22 és Bash szükséges. A repó gyökeréből futtasd az alábbiakat.

```sh
cd art/island
npm ci
npm run build
```

Nyisd meg a `build/Crusoe.html` fájlt WebGL 2-t támogató böngészővel. A kész fájl offline is működik. Az első fordítás a hiányzó helyi pályacsomagot a natív projekt ellenőrzött forrásából állítja vissza. A pályaadatokat tartalmazó CSV és HTML a helyi `build/` könyvtárban marad.

- **Mozgás** az érintőkarral, a WASD-vel vagy a nyilakkal. Körbenézéshez húzd a képet.
- **Felülnézet / 3D nézet** a jobb felső gombbal vagy a V billentyűvel. A szem ikon a külső és belső kamerát váltja.
- **Helyszínek** a bal felső iránytű alatt. A nyolc bemutatópont a kiválasztott helyszín egy járható mezőjére visz.

## Modellkönyvtár

A `Crusoe.glb` tartalmazza a karaktert, 16 állatmodellt, a növényeket, felszereléseket, hidat és roncsokat. Az `npm run models` Blender 4.3.2-vel újraépíti a GLB-t és a szerkeszthető `build/Crusoe.blend` modellkönyvtárat. Utána az `npm run build` átveszi az új modelleket.

Robinson 13 csontos váza külön `Idle` és `Walk` animációt kapott. A `Beach` az alapviselet. Az ing, csizma és hátizsák külön szerkeszthető. A Three.js a terepet és az ismétlődő modelleket a pálya betöltésekor állítja össze. A víz, a növényzet és az állatok finom mozgását a megjelenítő számolja.

## Kapcsolat a natív játékkal

A [MapLayout](MapLayout.java) a natív Java-osztályokból exportálja a kezdőállást, a hidakat és a járható mezőket. A felülnézet a natív rajzokat használja. A két megjelenítő közösen olvassa a játékos helyét, irányát és a térképet. A 3D terepmagasság, a part menti részletek és a távoli hegyek látványelemek.

A bemutató gyalogos bejárásra készült. A tárgyfelvétel, az állatok viselkedése, a ruhacsere, az árapály és a mentés a natív motorhoz tartozik. Az Android-bekötéskor a statikus kezdőállás helyére az aktív `GameEngine` állapotát kell adni. A natív mezőközép (7,5 és 147,5) itt (7 és 147), a Three.js-ben 2,56 egység egy mező. Nézetváltáskor a natív játékospozíció, az idő, a tárgyak és a viselt felszerelés maradjanak a motorban. Fizikai eszközön ellenőrizendő a sebesség és a memóriaigény.
