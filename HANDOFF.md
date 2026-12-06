# Crusoe Native – aktuális kézátadás

Indulás az [AGENTS.md](AGENTS.md) alapján.

- A natív játékvonal alapja a `codex/native-interface-sync` ág, benne a 0.7.6-as mentés és felület. [Közös nyitott PR #23](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/23)
- A `codex/native-driftwood-cove` ág a 0.7.9-es Uszadék-öböl. A törött tutaj helyétől délkeletre lévő bójánál az **Átkelés** gomb átvisz az öbölbe. Északra van a kikötőpart és a partra vetett vitorlavászon két szöggel. A déli bója visszavezet a szigetre. [Irányítás](native/docs/CONTROLS.md#uszadék-öböl) · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11)
- A `CSV4` elmenti a két terület tárgyait, az aktív pályát, az öböl felfedezését és a tutaj állapotát. A `CSV1`–`CSV3` állások a szigeten folytatódnak, friss öböllel. [Mentés és migráció](native/planning/ROADMAP.md#n10) · [#6](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/6)
- Helyi ellenőrzésen 32 Android-teszt, 522 motor-, 61 erőforrás- és 22 túlélési ellenőrzés ment át. Az öböl próbája valós érintési útvonalon ellenőrzi a kormányzást, a sikertelen átkelési mentést, a kikötést, a készlet felvételét és a visszatérést két újraindítással.
- Az ág alapja a 0.7.8-as `d05b743`, amelyben a kezdőpartról a roncs és a szükséges szerszámok gyalog elérhetők. A tutaj a meglévő recept szerint javítható. [PR #29](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/29) · [PR #28](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/28)
- A 0.7.9-es aláírt APK, a fizikai telefonos átkelési és rátelepítési próba, valamint a Drive-próba hátravan. A `hu.crusoe.standalone.fresh` frissítéshez a megőrzött **Új kaland** kulcstárat és jelszavát privátban kell átvinni. [Kiadási útmutató](native/docs/ANDROID_UPDATES.md)
