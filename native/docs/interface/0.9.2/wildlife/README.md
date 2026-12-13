# Mozgó állatok kijelölése

A [#87](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/87) hibáját a vadkecske lépésénél sikerült előidézni. A mentés és az útkeresés már a célmezőt használta, miközben az állat még az előző mezőn látszott. A művelet így egy lépéssel túl korán vagy túl későn válhatott elérhetővé. Távoli kijelölés mellett a közeli tárgy és az állat művelete is eltűnhetett. A felszerelés hiányát a gombok szűrése elfedte.

A közelségvizsgálat most a látható helyzetet követi. Az állat azonosítója és a mentésben tárolt mezője változatlan. Az útvonal az állat célmezője mellé visz. A közeli kijelölt tárgy elsőbbséget kap. Távoli kijelölésnél a helyi művelet megjelenhet az úticél törlése nélkül.

- [Távoli kijelölés és közeli ág a vadkecske mellett](choice.jpg). Balra a korábbi állapot, jobbra a javítás. A próba azonos játékhelyzetben készült a `ccfc166` alapján.
- [Két művelet és hiányzó felszerelés az új ikonokkal](combined.jpg). A #91 és #92 változásaival közös helyi próbából. A grafikai ágak külön PR-ban maradnak.

## Ellenőrzés

A `GameActivityTest.visibleAnimal*` tesztek az érintési útvonalon ellenőrzik a gombokat. Mind a 15 mozgó faj ugyanazt a szabad szakaszt járja be a próbában. A teszt a lépés elején, közepén és végén is az állat képére koppint, majd ellenőrzi a kézi és az automatikus megközelítést. Az `art/island/island-light.test.mjs` a 15 tényleges 3D modellen is ellenőrzi a kijelölést és a jelölőgyűrűt.

Telefonon mindkét nézetben ellenőrizd a lépés közbeni célváltást. Koppints felváltva egy ágra és a közeli állatra. Felszerelés hiányában az üzenetnek meg kell neveznie a hiányzó tárgyat, a készletnek változatlanul kell maradnia.
