# Crusoe Native – aktuális kézátadás

Indulás az [AGENTS.md](AGENTS.md) alapján.

- A natív játékvonal alapja a `codex/native-interface-sync` ág, benne a 0.7.6-as mentés és felület. [Közös nyitott PR #23](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/23)
- A `codex/native-journey-journal` ág a 0.7.10-es napló. Az aktuális lépés a kés felvételétől a sátoron és a tutajon át az öböl bejárásáig és a visszatérésig vezet. A napló mutatja a hiányzó receptfeltételeket, és megnyitja a célhoz vezető utat, a megfelelő receptet vagy a térképet. [Irányítás](native/docs/CONTROLS.md#napló) · [#14](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14)
- A napló a meglévő `CSV4` mezőkből, az eredeti receptekből és a pályán maradt tárgyakból áll össze. Az öbölből félbehagyott gyűjtéssel visszatérve továbbra is látható, mennyi maradt. [Mentés és migráció](native/planning/ROADMAP.md#n10)
- Helyi ellenőrzésen 33 Android-teszt, 525 motor-, 61 erőforrás- és 22 túlélési ellenőrzés ment át. Az új érintéses próba a sátor receptjét, a roncs megközelítését és a változó helyfeltételt is ellenőrzi. Az öböl próbája félbehagyott gyűjtésből folytatódik, majd mentés és újraindítás után is a befejezett útmutatást mutatja.
- Az ág alapja a 0.7.9-es `45cf111`, amelyben a roncstól délkeletre lévő bója az Uszadék-öbölbe visz. A 0.7.8 óta a roncs és a kellékek gyalog elérhetők a kezdőpartról. [PR #30](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/30) · [PR #29](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/29)
- Az aláírt frissítő APK, a fizikai telefonos rátelepítés és végigjátszás, valamint a Drive-próba hátravan. A `hu.crusoe.standalone.fresh` frissítéshez a megőrzött **Új kaland** kulcstárat és jelszavát privátban kell átvinni. [Kiadási útmutató](native/docs/ANDROID_UPDATES.md)
