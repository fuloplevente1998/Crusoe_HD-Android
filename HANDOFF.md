# Crusoe Native – aktuális kézátadás

Indulás az [AGENTS.md](AGENTS.md) alapján.

- A natív játékvonal alapja a `codex/native-interface-sync` ág, benne a 0.7.6-as mentés és felület. [Közös nyitott PR #23](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/23)
- A `codex/native-raft-travel` ág a 0.7.7-es tutajozás. A meglévő törött tutaj receptje a helyén épít tutajt. Felszállás után az érintőkar kormányoz, kikötéskor a tutaj a víz szélén marad. A v3 mentés megőrzi a tutajon levést. [Irányítás](native/docs/CONTROLS.md)
- A 0.7.7 helyben aláírt APK-ja és a 0.7.6 csomagja azonos csomagnévvel és aláíróval ellenőrzött. A 31 Android-teszt és a 413 motor-ellenőrzés átment, beleértve a sikertelen felszállásmentést és az újranyitás utáni kikötést.
- A roncs a jelenlegi gyalogos útkereséssel a kezdőpartról még nem közelíthető meg. A javítási és tutajozási teszt a roncs mellett kezdődik. A következő játékmeneti lépés a roncs felé vezető játszható útvonal, majd az első új, saját terület. [Roadmap](native/planning/ROADMAP.md)
- Valódi telefonos frissítési és Drive-próba hátravan. A `hu.crusoe.standalone.fresh` telepítés frissítéséhez a megőrzött **Új kaland** kulcs szükséges. A GitHubos aláíró titkok beállítása külön követett feladat. [Kiadási útmutató](native/docs/ANDROID_UPDATES.md)
