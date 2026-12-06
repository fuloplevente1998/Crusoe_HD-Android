# Crusoe Native – aktuális kézátadás

Indulás az [AGENTS.md](AGENTS.md) alapján.

- Az ellenőrzött natív 0.7.10 a `main` ágon van, a `c74e926` commitban. Benne van a kezdőpart és a roncs közötti út, az Uszadék-öböl, a tutajozás és a játékállást követő napló. [Egyesített PR #32](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/32)
- A `codex/native-cove-tide` ág a 0.7.11-es öbölbeli árapály. A keleti gázló 06:00–12:00 és 18:00–00:00 között járható. A felső ösvény mindkét fázisban járható. A motor dagálykor új útvonalat keres, vagy a gázlón álló játékost a szomszédos partra lépteti. [Irányítás](native/docs/CONTROLS.md#árapály-az-öbölben) · [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7)
- A fázist a `CSV4` mentésben már tárolt játékóra határozza meg. A korábbi szigeti és öbölbeli állások betölthetők. A gázlón elmentett gyalogos állás olvasásához legalább a 0.7.11 szükséges. [Mentés és migráció](native/planning/ROADMAP.md#n10)
- Helyi ellenőrzésen 34 Android-teszt, 525 motor-, 61 erőforrás- és 22 túlélési ellenőrzés ment át. Az árapály próbája a térkép érintését, az újraútvonalazást, a gázlón mentett állást és az éjféli partlépést ellenőrzi.
- A 0.7.10 hivatalos frissítő buildje a GitHub Actions aláírási adatainál állt meg. A fizikai rátelepítés, az útvonalak és a Drive ellenőrzése hátravan. A `hu.crusoe.standalone.fresh` frissítéshez az **Új kaland** megőrzött kulcstára és jelszava kell. [GitHub Actions](https://github.com/fuloplevente1998/Crusoe_HD-Android/actions/runs/47656124090) · [Kiadási útmutató](native/docs/ANDROID_UPDATES.md)
