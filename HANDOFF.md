# Crusoe Native – aktuális kézátadás

Indulás az [AGENTS.md](AGENTS.md) alapján.

- Az ellenőrzött natív 0.7.10 a `main` ágon van, a `c74e926` commitban. Benne van a kezdőpart és a roncs közötti út, az Uszadék-öböl, a tutajozás és a játékállást követő napló. [Egyesített PR #32](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/32)
- A `codex/native-cove-tide` ág készíti elő a 0.8-as kiadást az öbölbeli árapállyal. A keleti gázló 06:00–12:00 és 18:00–00:00 között járható. A felső ösvény mindkét fázisban járható. A motor dagálykor új útvonalat keres, vagy a gázlón álló játékost a szomszédos partra lépteti. [Irányítás](native/docs/CONTROLS.md#árapály-az-öbölben) · [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7)
- A fázist a `CSV4` mentésben már tárolt játékóra határozza meg. A korábbi szigeti és öbölbeli állások betölthetők. A gázlón elmentett gyalogos állás a 0.8-ban visszatölthető. [Mentés és migráció](native/planning/ROADMAP.md#n10)
- Helyi ellenőrzésen 34 Android-teszt, 525 motor-, 61 erőforrás- és 22 túlélési ellenőrzés ment át. Az árapály próbája a térkép érintését, az újraútvonalazást, a gázlón mentett állást és az éjféli partlépést ellenőrzi.
- A közvetlenül telepíthető 0.8-as kiadási fájl neve `Crusoe.apk`. A build a `hu.crusoe.standalone.fresh` csomaghoz az **Új kaland** megőrzött kulcstárát és jelszavát kéri. A fizikai rátelepítés, az útvonalak és a Drive ellenőrzése hátravan. [Kiadási útmutató](native/docs/ANDROID_UPDATES.md)
- A Play-csomag célverziója Android 16 (API 36). A Beállításokban elérhető az adatvédelmi szöveg. A Play Console-ban a feltöltési tanúsítványt és a nyilvános adatvédelmi URL-t kell ellenőrizni. [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756)
- A [Java ME és a 0.8 összevetése](native/planning/ORIGINAL_AUDIT_0_8.md) igazolja, hogy a fűrész a szigeten felszedhető. A tárgy- és receptadatokat, a kezdőparti motorpróbát és a nyitott játékmeneti eltéréseket a dokumentum rögzíti. A következő feladat a szerszámok lelőhelyének megmutatása a recept felől, majd az eredeti kalózhajó-útvonal ellenőrzése egy privát eredeti példányon.
