# Crusoe Native – aktuális kézátadás

Indulás az [AGENTS.md](AGENTS.md) alapján.

- A natív játékvonal alapja a `codex/native-interface-sync` ág, benne a 0.7.6-as mentés és felület. [Közös nyitott PR #23](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/23)
- A `codex/native-wreck-route` ág a 0.7.8-as útvonal. A kezdőpartról gyalog elérhető a törött tutaj, valamint a fűrész, a gyalú és a kalapács eredeti lelőhelye. A két gyaloghíd és a megnyitott ösvények a pálya állandó részei. A mentés a meglévő `CSV3` formátumban tárolja a pozíciót és a tutajon levést. [Irányítás](native/docs/CONTROLS.md) · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11)
- A motor az üres tarisznyás kezdéstől a helyben javított tutajig ellenőrzött, a sátorban pihenéssel kivárt hajnali lián-utánpótlással és hídon mentett állás folytatásával együtt. Az Androidos tutajpróba a kezdőpartról, a térképen kijelölt roncs felé indul.
- Helyi ellenőrzésen 31 Android-teszt, 518 motor-, 61 erőforrás- és 22 túlélési ellenőrzés ment át.
- Az ág alapja a 0.7.7-es `9947f07`, amelyben a tutaj felszállása, kormányzása, kikötése és visszatöltése készült el. A 0.7.7 és a 0.7.6 korábban aláírt APK-jának csomagneve és aláírója egyezett. [PR #28](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/28)
- Következő játékmeneti lépés az első saját öböl, tutajjal elérhető kikötőhellyel, oda-vissza úttal és mentett világállapottal. [Roadmap](native/planning/ROADMAP.md)
- A 0.7.8-as aláírt frissítő APK, a fizikai telefonos útvonal- és rátelepítési próba, valamint a Drive-próba hátravan. A `hu.crusoe.standalone.fresh` telepítéshez a megőrzött **Új kaland** kulcstárat és jelszavát privátban kell átvinni. [Kiadási útmutató](native/docs/ANDROID_UPDATES.md)
