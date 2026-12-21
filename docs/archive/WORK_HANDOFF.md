# Crusoe Android átadó a Workhöz

## Indítás

A repó `fuloplevente1998/Crusoe_HD-Android`. A főszigeti támadások és a ruházati védelem fejlesztői ága `codex/native-wildlife-protection`, a `7476c12` állásról, az állatmozgást behozó #45 PR tetejéről. A `main` ellenőrzött állása az átadás kezdetén `36e486b` volt. [Fejlesztői ág](https://github.com/fuloplevente1998/Crusoe_HD-Android/tree/codex/native-wildlife-protection) · [Alap PR #45](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/45)

Olvasd el sorrendben az [AGENTS.md](AGENTS.md), a [HANDOFF.md](HANDOFF.md), az [ütemterv](native/planning/ROADMAP.md#aktuális-sorrend-a-08-után) és a [0.8-as audit](native/planning/ORIGINAL_AUDIT_0_8.md) vonatkozó részeit. A belépési pontokat a [kódtérkép](native/docs/CODEMAP.md) mutatja.

## Az ágban lévő összes változás a main óta

| PR | Commit | Eredmény |
| --- | --- | --- |
| [#41](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/41) | `79061cc` | Kezdőparti vitorlavászon 04:00-s utánpótlással és útmutatás a nagy vitorlához. |
| [#42](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/42) | `5a8a4d7` | A Napló végigvezeti a játékost a műhelyeken, a nagy vitorlán és a hajótest anyagain. |
| [#43](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/43) | `912fd45` | Üres tarisznyától hajóépítésig futó motorpróba és megszakított mentés közzétételének ellenőrzése hideg indításkor. |
| [#44](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/44) | `8a1c711` | A hajóépítés sikeres mentés után megnyitja a kaland összegzését. Az eredeti JAR-ban ugyanaz a feltétel indította a késleltetett zárójelenetet. A kész hajó régi mentésből is felismerhető. |
| [#45](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/45) | `bd877f0` | A szárazföldi és parti állatok a kezdőhelyüktől két lépésre mozognak. Érintéssel kijelölhetők, új helyükön vadászhatók. A meglévő mentés a helyüket és az elejtésüket tárolja. |

A #45 PR ága 45 Android-teszten, 890 motorellenőrzésen, 61 erőforráspróbán és 22 túlélési próbán ment át. Ezzel az 1. pont automatizált része kész. A 2. pontban fizikai telefonon kell ellenőrizni a régi mentés migrációját, a kényszerleállítást, a Drive-visszatöltést és a teljesítményt. A telefonos végigjátszás is hátravan. [Fizikai ellenőrzés](native/docs/ANDROID_UPDATES.md#fizikai-mentés--és-teljesítménypróba)

A ruházati ág helyi eredménye 46 Android-teszt, 1106 motorellenőrzés, 61 erőforráspróba és 22 túlélési próba. A főszigeti próba a négy állatfaj hatását, az ismétlődést, az eltávolodást, a vadászati kudarcot és a mentést ellenőrzi. Az Android-próba érintéssel veszi fel a lábbelit, és halál után visszatölti az élő mentést. Az üres tarisznyás hajóépítési próba a veszélyekkel együtt is eljut a mentett hajóig. Fizikai telefonpróba hátravan.

## A 3. és 4. pont folytatási sorrendje

1. **Ruházati védelem és szigetbeli állatveszély.** A közös sebzéskezelés, a viselt ruha védelme, a játékosnak szóló jelzés és az élő mentés visszatöltése elkészült. A csatolt 360×640-es JAR igazolja a közelségi számláló ismétlődését, a négy ruházati helyet és az életsávhoz viszonyított százalékokat. A fizikai próbán védett és védtelen támadást, eltávolodást és halál utáni visszatöltést érdemes kipróbálni. [Audit](native/planning/ORIGINAL_AUDIT_0_8.md#állatok-a-szigeten) · [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12)
2. **Tábor, világ és túlélés.** Vizsgáld végig az eredeti tárolást és műhelyhasználatot, a főszigeti árapályt és időjárást, valamint a túlélési hatásokat. Az Uszadék-öböl árapálya már működik. A főszigeten végzett változások után ismét végig kell futtatni a kezdőparttól a mentett hajóig tartó próbát. [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7) · [#8](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8) · [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9)
3. **Minijátékok és felület.** A célzott állatreakciók, a cápa vízi viselkedése és a többállatos vadászat után következhet a horgászat és kókuszdobálás részletszabálya, a viselet megjelenítése, az animáció és a maradék angol szöveg magyarítása. [#10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) · [#13](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13) · [#14](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14)

A változtatásoknál őrizd meg a 45 receptet, a meglévő natív mentések (`CSV1`–`CSV5`) olvasását és a Crusoe saját kompakt paneljeit. Új elkészült fejlesztést saját ágon, teszteredményekkel és rövid folytatással tölts fel GitHubra. További forrásellenőrzéshez a 360×640-es Java ME JAR-t használd helyben.

Motorpróba a `native` mappából: `bash scripts/test_engine.sh`. Android-próba ugyanonnan: `./gradlew testDebugUnitTest`. A teszteredmény mellé írd oda, hogy a fizikai telefonpróba megtörtént-e.

A fenti két teszt aláírókulcs nélkül fut. Az `assembleDebug` és a kiadási build a stabil **Új kaland** kulcsot ellenőrzi. Amíg a feladat fejlesztés és tesztelés, ezeket a csomagolási parancsokat hagyd ki. Ha később telepített példányra ráfrissítő APK kell, az eredeti `native-fresh.p12` kell a jelszavával, vagy a már dokumentált GitHub Actions-titkokból kell összeállítani a csomagot. [Aláírás és kiadás](native/docs/ANDROID_UPDATES.md)

## Bemásolható Work indítóüzenet

Folytasd a `fuloplevente1998/Crusoe_HD-Android` repóban a `codex/native-wildlife-protection` ágról. Olvasd el a WORK_HANDOFF.md-t, majd folytasd a tábor, a főszigeti világ és a túlélés ellenőrzésével. A kész kód, teszteredmények és a hátralévő feladatok kerüljenek GitHubra.
