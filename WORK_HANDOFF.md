# Crusoe Android átadó a Workhöz

## Indítás

A repó `fuloplevente1998/Crusoe_HD-Android`. A teljes aktuális játékállapot fejlesztői ága `codex/native-wildlife-roaming`. Az utolsó ellenőrzött játékcommit `bd877f0`. Ezt az ágat válaszd ki a Workben. A `main` ellenőrzött állása `36e486b`, a lent felsorolt fejlesztéseket az egymásra épülő nyitott PR-ok tartalmazzák. [Aktuális PR #45](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/45)

Olvasd el sorrendben az [AGENTS.md](AGENTS.md), a [HANDOFF.md](HANDOFF.md), az [ütemterv](native/planning/ROADMAP.md#aktuális-sorrend-a-08-után) és a [0.8-as audit](native/planning/ORIGINAL_AUDIT_0_8.md) vonatkozó részeit. A belépési pontokat a [kódtérkép](native/docs/CODEMAP.md) mutatja.

## Az ágban lévő összes változás a main óta

| PR | Commit | Eredmény |
| --- | --- | --- |
| [#41](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/41) | `79061cc` | Kezdőparti vitorlavászon 04:00-s utánpótlással és útmutatás a nagy vitorlához. |
| [#42](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/42) | `5a8a4d7` | A Napló végigvezeti a játékost a műhelyeken, a nagy vitorlán és a hajótest anyagain. |
| [#43](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/43) | `912fd45` | Üres tarisznyától hajóépítésig futó motorpróba és megszakított mentés közzétételének ellenőrzése hideg indításkor. |
| [#44](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/44) | `8a1c711` | A hajóépítés sikeres mentés után megnyitja a kaland összegzését. Az eredeti JAR-ban ugyanaz a feltétel indította a késleltetett zárójelenetet. A kész hajó régi mentésből is felismerhető. |
| [#45](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/45) | `bd877f0` | A szárazföldi és parti állatok a kezdőhelyüktől két lépésre mozognak. Érintéssel kijelölhetők, új helyükön vadászhatók. A meglévő mentés a helyüket és az elejtésüket tárolja. |

Az ellenőrzött összesített ágon 45 Android-teszt, 890 motorellenőrzés, 61 erőforráspróba és 22 túlélési próba futott sikeresen. Ezzel az 1. pont automatizált része kész. A 2. pontban fizikai telefonon kell ellenőrizni a régi mentés migrációját, kényszerleállítást, a Drive-visszatöltést és a teljesítményt. A telefonos végigjátszás is hátravan. [Fizikai ellenőrzés](native/docs/ANDROID_UPDATES.md#fizikai-mentés--és-teljesítménypróba)

## A 3. és 4. pont folytatási sorrendje

1. **Ruházati védelem és szigetbeli állatveszély.** Először a közös sebzéskezelés, a viselt ruhadarab hatása, a játékos jelzése és a halálból visszatöltés. A jelenlegi motor a négy viseleti helyet már tárolja. Az eredeti JAR ágai az alligátorhoz lábbelit, a jaguárhoz felsőt, a zöld kígyóhoz nadrágot, a boához fejfedőt ellenőriznek. A védelem az ellenőrzött ágban felezi az adott faj alapsebzését. A további állapotszorzó és a támadások ismétlődése a megvalósítás előtt ellenőrizendő. A pontokhoz kódmódosítás még nem készült. [Audit](native/planning/ORIGINAL_AUDIT_0_8.md#állatok-a-szigeten) · [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12)
2. **Tábor, világ és túlélés.** Vizsgáld végig az eredeti tárolást és műhelyhasználatot, a főszigeti árapályt és időjárást, valamint a túlélési hatásokat. Az Uszadék-öböl árapálya már működik. A főszigeten végzett változások után ismét végig kell futtatni a kezdőparttól a mentett hajóig tartó próbát. [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7) · [#8](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8) · [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9)
3. **Minijátékok és felület.** A célzott állatreakciók, a cápa vízi viselkedése és a többállatos vadászat után következhet a horgászat és kókuszdobálás részletszabálya, a viselet megjelenítése, az animáció és a maradék angol szöveg magyarítása. [#10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) · [#13](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13) · [#14](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/14)

A változtatásoknál őrizd meg a 45 receptet, a meglévő native mentések (`CSV1`–`CSV5`) olvasását és a Crusoe saját kompakt paneljeit. Új elkészült fejlesztést saját ágon, teszteredményekkel és rövid folytatással tölts fel GitHubra. Ezen a körön külön APK nincs kérve. Az eredeti JAR-t csak helyben használd. Ha a következő környezet nem kapja meg a csatolmányt, az audit alapján kezdd a verifikálható feladatokat, és az eredeti forráshoz kérd újra a `robinsoncr_ok5vhpp3.jar` fájlt.

Motorpróba a `native` mappából: `bash scripts/test_engine.sh`. Android-próba ugyanonnan: `./gradlew testDebugUnitTest`. A teszteredmény mellé írd oda, hogy a fizikai telefonpróba megtörtént-e.

A fenti két teszt aláírókulcs nélkül fut. Az `assembleDebug` és a kiadási build a stabil **Új kaland** kulcsot ellenőrzi. Amíg a feladat fejlesztés és tesztelés, ezeket a csomagolási parancsokat hagyd ki. Ha később telepített példányra ráfrissítő APK kell, az eredeti `native-fresh.p12` kell a jelszavával, vagy a már dokumentált GitHub Actions-titkokból kell összeállítani a csomagot. [Aláírás és kiadás](native/docs/ANDROID_UPDATES.md)

## Bemásolható Work indítóüzenet

Folytasd a `fuloplevente1998/Crusoe_HD-Android` repóban a `codex/native-wildlife-roaming` ágról, a #45 PR tetejéről. Olvasd el a WORK_HANDOFF.md-t, és folytasd az ütemterv 3. és 4. pontját a ruházati védelemmel és a szigetbeli állatveszéllyel. A kész kód, teszteredmények és a hátralévő feladatok kerüljenek GitHubra. Külön APK most nem szükséges.
