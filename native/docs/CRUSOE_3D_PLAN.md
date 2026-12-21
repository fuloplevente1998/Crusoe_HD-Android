# Crusoe 3D terv

Későbbi bővítés a Crusoe apphoz. A cél a teljes fősziget, a környező hajózható víz és az Uszadék-öböl bejárása, váltható külső és belső kamerával, ugyanabban a játékállásban. A két kamera közös játékszabályokat, útvonalakat, ütközéseket és interakciós távolságot használ.

## Kiindulás

A Muse második exportja React, TypeScript és Three.js alapú böngészős prototípus. A forrásban már megvannak a sziget és az öböl világadatai, az ívelt pálmalevelek, a talaj részletei, az animált víz és a tagoltabb karakter. A látható modellek jelenleg a kód által összeállított geometriák. A következő látványlépéshez külön, animálható karaktermodell és újrafelhasználható környezeti elemek kellenek. A Muse ZIP a webes környezet néhány indítófájlját külön kezeli, ezért az önálló futást a build előtt ellenőrizni kell.

Az új látvány első próbája a meglévő Three.js prototípusban készüljön. A végleges Android-integráció előtt a mobil teljesítmény és az appal megosztható játékszabályok alapján válasszunk motort. A Godot 4 + GDScript az önálló Android-változat terve, a Unity 6 + URP a Unity Muse környezet opciója. [Muse indítóprompt](../../docs/archive/MUSE_PROMPT.md)

## A két kameranézet

| Külső, váll fölötti | Belső, first-person |
| --- | --- |
| [Külső nézet teljes méretben](previews/crusoe-3d-third-person.jpg) | [Belső nézet teljes méretben](previews/crusoe-3d-first-person.jpg) |

A mockupok a Déli part ugyanazon szakaszát mutatják. A part menti ösvény jobbra vezet. A víz balra van, a távolban ronccsal. A láda, a görbe kókuszpálma és a nedves homok mindkét kamerából felismerhető támpont.

- **Külső nézet.** A kamera kissé oldalra és Robinson válla fölé kerül. Járáskor látható a láb talajfogása, álláskor a teljes alak. A ténylegesen viselt felső, nadrág, fejfedő és cipő a modellen jelenik meg. Ha a kamera útjába fal vagy növény kerül, közelít a karakterhez.
- **Belső nézet.** Szemmagasságú kamera, finom kikapcsolható fejmozgással. Interakciónál a kéz és a ruhaujj az alsó sarokban jelenik meg. Ugyanez a nézet használható az íjhoz és a horgászbothoz, a látvány követi a tényleges célzást. A nézetváltás megtartja a pozíciót és az aktuális felszerelést.
- **Mobilfelület.** Keskeny felső állapotjelző, alul négy menüpont és az érintőkar. Tárgyközelben kis céljel és rövid műveletgomb jelenik meg. A végleges kameraváltón legyen egyértelmű a funkció, és álló képernyőn is olvasható maradjon a felület.

## Megvalósítási sorrend

1. **Teljes leltár és pályaleltár.** A 120 tárgy, 45 recept, a tereprétegek és a térképen használt modellek listájából álljon össze az eszközterv. Minden tárgyhoz rögzíteni kell a méretet, a megjelenését, az ütközést és az interakciót.
2. **Egy kész déli partszakasz.** Kell egy csontvázas Robinson `GLB` modell, külön ruharétegekkel, eltérő álló és járó animációval. Ehhez illő láda, pálma, szikla, bokor és homokanyag készüljön. Az ösvény mindkét kamerából jól látható maradjon.
3. **Part, kamera és mozgás.** Száraz és nedves homok átmenete, parti hab, vízmélységhez kötött szín, természetes árnyék, talajra illesztett láb, stabil kézpozíció. Ellenőrizni kell a kamera ütközését, a nézetváltást és az interakciót álló mobilképernyőn. Az első elfogadás előtt mérni kell a képkockaszámot tényleges készüléken.
4. **Kiterjesztés a teljes játékterületre.** A fősziget 180 × 180, az öböl 24 × 24 mezőnyi alapra épül. A közeli tárgyak részletesebb, a távoliak egyszerűbb modelleket kapnak. A terep, útvesztők, kikötők és a gázló ugyanazokat a játékmeneti összeköttetéseket adják.
5. **Játékmenet és elfogadási próba.** Üres tarisznyával ellenőrizni kell az anyaggyűjtést, a viseletet, a minijátékokat, a tutajt, az árapályt és a mentett kalózhajó-befejezést. Mentés és kamera váltása után a felszerelés és az állapot ugyanonnan folytatható legyen.

A 3D látványtervek a későbbi bővítés célját rögzítik. A jelenlegi natív játék fejlesztési sora a [0.8 utáni ütemtervben](../planning/ROADMAP.md#aktuális-sorrend-a-08-után) követhető.
