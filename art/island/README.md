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

A böngészős bemutató gyalogos bejárásra készült. Androidon a Gradle a Node.js és az npm segítségével az `android.mjs` belépési ponton keresztül csomagolja a helyi megjelenítőt és a `Crusoe.glb` modellkészletet. Internet és új Blender-export nélkül játszható. A böngészős próba mentés és valódi tárgyfelvétel nélkül működik.

Az Androidon futó `IslandRenderer` a natív `GameView` alatt jeleníti meg a helyi WebView-t. Az `IslandFrame` az aktív `GameEngine` állapotát adja át. Terepet induláskor, területváltáskor és árapályváltáskor küld, a tárgyakat változáskor frissíti. A natív (7,5 és 147,5) mezőközép a látványban (7 és 147), a Three.js-ben 2,56 egység egy mező. Az érintésből kapott mezőre a natív motor tervezi meg az utat. A kamera és a nézet nem kerül a mentésbe. Telefonon mérendő a sebesség és a memóriaigény.
