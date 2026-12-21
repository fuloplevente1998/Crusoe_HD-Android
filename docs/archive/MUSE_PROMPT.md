# Crusoe — teljes, bejárható 3D világ Muse-ban

Készíts a mellékelt Crusoe Android saját forráscsomagjából önálló, játszható 3D prototípust. A teljes főszigetet, a környező hajózható vizet és a külön Uszadék-öblöt építsd meg. A kezdőpart legyen a bejárás kiindulópontja. A játékos ugyanabban a játékállásban váltson **külső, váll fölötti nézet** és **belső, first-person nézet** között. Készíts saját 3D terepet, karaktert, növényeket, állatokat és építményeket a csomag látványvilágához igazítva.

**Motor:** Godot 4, GDScript, Android és asztali próba. Godotban a Mobile renderelővel indulj, a Compatibility renderelőt a céleszközökön ellenőrizd. Ha ez a munkafelület Unity Muse, ezt a célt Unity 6 + URP + C# projekttel teljesítsd. Egy motort használj az egész projekthez.

## Munkasorrend

1. **Teljes leltár és 3D terv.** A mellékelt `MUSE_CATALOG.json` alapján listázd a 120 tárgybejegyzést és a 45 receptet azonosítóval. Külön térképezd fel a terepfajtákat, növényzetet, díszleteket, állatokat, építményeket, járműveket, lelőhelyeket és régiókat. A tárgyterv táblázatában szerepeljen a méret, az elhelyezés, a 3D modell vagy változat, az ütközés, az interakció és az újrafelhasználható elemek. A koncepció foglalja magában a domborzatot, a partvonalat, a vizet, a gázlót, a távoli hátteret és az égboltot. Adj teljes szigeti térképvázlatot és egységes méretarányt.
2. **Teljes pályaváz és 3D alapok.** Építsd meg a teljes bejárható pályát az öböllel, kikötőkkel és roncsokkal. Legyen külön terepütközés, vízfelület, bejárható ösvény és jelölt interakciós hely. A teljes területet mindkét kamerából ellenőrizd. Az egyedi modellek kidolgozásához előbb készíts működő, arányos helyettesítőket minden szükséges kategóriára, majd cseréld a legfontosabbakat elsőként.
3. **Játékmenet.** A bejárható pályán kösd be sorrendben a gyűjtést és a tarisznyát, a túlélést, a ruházatot, a recepteket és a műhelyeket, az állatokat és minijátékokat, a tutajt és a kalózhajó befejezését. A szakasz végén próbáld végig friss mentésből.

## Forrás és játékvilág

- Olvasd el a `HANDOFF.md`, `WORK_HANDOFF.md`, `native/docs/CODEMAP.md`, `native/docs/CONTROLS.md` és `native/planning/ORIGINAL_AUDIT_0_8.md` fájlt. A játékszabályoknál a mellékelt Java-kód és tesztek az irányadók.
- A fősziget a natív játékban 180 × 180 mező, az Uszadék-öböl 24 × 24. A bejárható 3D világban legyen kezdőpart, belső ösvények, partok, roncsok, fűrész és bozótvágó lelőhelye, északi felszerelések, kikötők és a kalózhajó építési helye. Az öböl oda-vissza megközelíthető, a gázló az ottani apályrend szerint járható. A már igazolt útvonalakat és a szükséges szerszámok sorrendjét tartsd meg a 3D elrendezésben.
- A forrásból hiányzó helyi világcsomagot a `native/scripts/restore_world.py` ellenőrzött módon állítja vissza. Ha a Muse környezete ezt nem tudja futtatni, készíts saját, teljes térképet a dokumentált régiókkal, akadályokkal és összeköttetésekkel. Tüntesd fel, amikor a terepelrendezés közelítés.
- A teljes járható terület és a kötelező útvonal legyen működő. A térkép távoli területeit adatból vagy szakaszonként példányosíthatod, hogy mobilon is tartható maradjon a képkockaszám. A külső és belső nézet ugyanazokat az ütközéseket és interakciós távolságokat használja.

## Mozgás és kamera

- Külső nézetben használj csontvázas karaktert és külön álló, sétáló, forduló és tutajozó animációt. A séta bal és jobb talajfogása váltakozzon. A járásciklus a megtett úthoz igazodjon, talajra illesztett lábakkal és csúszásmentes talajfogással. A csomag nyolcirányú 2D atlasza vizuális referencia.
- Belső nézetben a kamera szemmagasságban legyen, enyhe, kikapcsolható fejmozgással. Szerszámhasználatkor a kéz és a szerszám jelenjen meg a helyes pozícióban. A két nézet közti váltás őrizze meg a játékos helyét, tájolását és az éppen használt felszerelést.
- Mobilon a bal érintőkar fokozatosan szabályozza a sebességet, a jobb oldali húzás forgatja a kamerát. Az érintőkar elengedése középre áll. Billentyűzeten és egérrel legyen használható mozgás és kamera, külön nézetváltóval. A külső kamera akadály esetén közelítsen a karakterhez és maradjon a falon kívül.

## Játékmenet és felület

- Üres tarisznyával indulj. A gyűjtés, étel, víz, élet, energia, pihenés, sátor, műhelylánc, tutaj, kikötés és eszközfeltételek a natív szabályokat kövessék. A recepteket és azonosítókat a forrásból olvasd be. A kalózhajó megépítése után mentsd a befejezést és nyisd meg a kaland összegzését.
- A szigeti állatok mozogjanak a lelőhelyük közelében. Az állattámadás és a viselt ruhadarab védelme a mellékelt szabályok szerint működjön. A vadászatban a lefelé tartó nyíl találata számít. Horgászatnál legyen egyértelmű kapásjelzés, külön megakasztás, majd felhúzás. Tartsd meg a háló és a kókuszdobás külön szabályait is.
- Magyar, játékhoz illő kompakt panelek kellenek a tarisznyához, készítéshez, térképhez és naplóhoz. A helyzetfüggő művelet a képernyő alján jelenjen meg. A hiányzó szerszám térképjelölője a receptből megnyitható legyen. Legyen mentés, folytatás, hang- és rezgésbeállítás. Ha a prototípus külön mentési formátumot használ, dokumentáld és ne írja felül az Android mentést.

A JSON rétegenként tartalmaz kódelőfordulásokat, a tárgyaknál pedig a kiinduló szigeti példányszámot. Ebből készíts teljes 3D eszközlistát. A pontos helyek és az útvonalak forrása a natív világcsomag és a kapcsolt audit.

## Átadási feltételek

- Adj futtatható prototípust és szerkeszthető projektforrást. Írd le az indítást, a vezérlést és a fedett területeket. Adj bejárható térképet vagy teljes területi áttekintést.
- Mutasd meg ugyanazt a mentést mindkét kamerából a kezdőparton, gyalog az erdőben, tutajon és az Uszadék-öbölben. Járd végig a kezdőparttól a mentett kalózhajó-befejezésig vezető útvonalat. Ellenőrizd a vadászatot, a horgászatot, a kamera ütközését, az árapályt és a visszatöltést.
- A kész eredmény mellett külön sorban jelöld a ténylegesen végigpróbált és a nyitva maradt funkciókat. Az ütemtervben továbbra is nyitott tábori raktár, főszigeti időjárás és fajonkénti kiegészítések külön bővítések.
