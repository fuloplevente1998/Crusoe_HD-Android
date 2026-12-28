# Crusoe – saját motoros Android-játék

**1.1 a fejlesztői ágon.** Gyalogos belépés, séta és futás, új 3D-s testalkat, telődő tarisznya és kézben maradó fáklya. [Kiadási jegyzetek](docs/releases/1.1.md)

**0.8.** Az Uszadék-öböl keleti gázlója apálykor járható. Dagálykor a felső ösvényen lehet kerülni. Az óra és a térkép mutatja a következő váltást. [Árapály az öbölben](docs/CONTROLS.md#árapály-az-öbölben)

**0.7.10-native-alpha.** A napló az aktuális játékállásból mutatja a következő lépést a kezdőparttól az Uszadék-öbölből való visszatérésig. A kapcsolódó útvonal, recept vagy térkép közvetlenül megnyitható. [Napló](docs/CONTROLS.md#napló)

**0.7.9-native-alpha.** A tutajjal meglátogatható az Uszadék-öböl. Külön térképe és egyszer felszedhető készlete van. A v4 mentés mindkét terület állapotát megőrzi. [Út az Uszadék-öbölbe](docs/CONTROLS.md#uszadék-öböl)

**0.7.8-native-alpha:** a kezdőpartról gyalog elérhető a törött tutaj és a javításhoz szükséges szerszámok. A térképen az arany jelölők a roncs és az eszközök felé vezetnek. [Út a tutajhoz](docs/CONTROLS.md#tutajozás)

**0.7.7-native-alpha:** a meglévő törött tutaj receptjével javított tutaj vízre szállhat, kormányozható és kiköthet. A pozíció és a tutajon levés mentés után visszaáll. [Tutajozás](docs/CONTROLS.md#tutajozás)

**0.7.6-native-alpha:** a v2 mentés tárolja a karakter irányát és a kijelölt tárgyat vagy pálmát. A korábbi v1 játékállások, Drive-mentések és függő minijáték-eredmények továbbra is betölthetők. [Mentések és migráció](planning/ROADMAP.md#n10)

**0.7.5-native-alpha:** a **Folytatás** újraindítás után befejezi a lemezre már kiírt minijáték-eredmény mentését. A sikeresen jóváírt jutalom egyszer kerül a tarisznyába.

**0.7.4-native-alpha:** a befejezett minijáték eredménye mentés után jelenik meg. Ha a kiírás sikertelen, az eredmény ugyanazon a képernyőn újramenthető, dupla jutalom nélkül.

**0.7.3-native-alpha:** a fő mentés és az utolsó élő mentés együtt frissül. Ha a mentés megszakad, a korábbi mentéspár használható marad. [Munkacsomagok és mentési terv](planning/ROADMAP.md#n10).

**0.7.2-native-alpha:** Beállítások külön hang- és rezgéskapcsolóval, fájlalapú Google Drive-mentésszinkron, tömör játékon belüli panelek és helyzetfüggő alsó műveletgombok. [Kezelés és szinkron](docs/CONTROLS.md).

**0.7.1-native-alpha:** a mentés-helyreállítást tartalmazó kiadás külön Android-csomagként indul. Az új alkalmazás neve **Robinson Crusoe – Új kaland**. A korábbi telepítés és mentése továbbra is használható. [Aláírás és fordítás](docs/ANDROID_UPDATES.md).

**0.7.0-native-alpha:** önálló Android-alkalmazás saját játéklogikával és Canvas-alapú rajzolással. Közvetlenül a játék főmenüje indul, nincs Java ME-kompatibilitás, emulátor, JAR-import, WebView vagy távoli tartalom. Android 8.0+ szükséges.

Ez egy bővülő játszható alap, **nem a teljes eredeti játék elkészült portja**. A korábbi emulátoros APK külön fejlesztési kísérlet volt.

## Új a 0.7.0-ban

- Fogyasztás előtt látható élelem/víz/életváltozás, eszközfeltétel és mérgezési figyelmeztetés.
- Működő halálállapot: nulla élettel megáll a játék. Natív halálképernyő, külön utolsó élő mentés, megerősített újrakezdés és főmenü.
- Pihenés előtt megerősítés, idő- és készletelőnézet; kritikus túlélési értékeknél magyar HUD-jelzés.
- 18 Android/Skia teszt, 22 új túlélési feltétel, valamint a változatlan 61 erőforrás- és 323 helyi motorfeltétel sikeres. A telefonos próba még hátra van.

[Szabályok, eredeti forrásmegfigyelések és még egyszerűsített részek](planning/SURVIVAL.md).

![Halálképernyő](docs/previews/death.png)

[Fogyasztási figyelmeztetés](docs/previews/food-warning.png) · [Pihenés előnézete](docs/previews/rest-preview.png).

## Elkészült

- Az eredeti öt, 180×180 cellás térképréteg helyi betöltése és a képernyőn látható világ rajzolása. A natív csomag rétegei bájtpontosan egyeznek az eredeti kivonattal.
- Mozgás érintőkar segítségével; érintésre rácsalapú útkeresés, látható célpont és simított kameramozgás.
- Az eredeti 120 tárgybejegyzés és 45 recept. Alapanyag-fogyasztás, megmaradó szerszámok, helyhez kötött készítés, közeli építmények és tárgyak kezelése.
- Tarisznya, készítéslista, szigettérkép és napló; ideiglenes túlélési/időmodell és tábori pihenés.
- Saját, ellenőrzőösszeggel védett mentés, automatikus és kézi mentéssel. Ez nem kompatibilis az eredeti RMS-mentéssel.
- Nagy felbontású, korábban készült grafikai alapok. A terep határai interpoláltak, a textúrák világkoordinátákhoz igazodnak. Nincs teljes szigetméretű, nagy felbontású bitmap lefoglalva.

- Saját, érintéses horgászat, hálózás és ballisztikus vadászat, eszköz- és csalifeltételekkel; új hal- és állatgrafikai atlasz. A részletes egyezések és eltérések: [MINIGAMES.md](planning/MINIGAMES.md).
- A 0.3.1-es saját motor mentése betölthető. Az Android csomagnév és az aláírás megmaradt.

- Egységes tárgyikonok a pályán és a natív menükben; külön kagyló-, gyümölcs-, gomba- és szerszámrajzok. Képes tarisznya, receptkártyák és ikonos hozzávalólista meglévő/szükséges mennyiségekkel.
- Az eredeti kezdőhely pontosítása és a kés/láda megjelenítése; a naplóban opcionális útkeresés a késhez. Részletek: [ITEM_GRAPHICS.md](planning/ITEM_GRAPHICS.md).

- Érintőkaros vadászat/horgászat és új kókuszdobáló minijáték, szög-/erőállítással, külön akciógombbal és kétujjas irányítással. Két találat/kókusz, öt kókusz/tíz dobás; első találat visszaállása 11 másodperc után. [Irányítás képekkel](docs/CONTROLS.md).
- A 0.3.1-es és a 0.5.0-s motorral készült helyi mentések betöltését is ellenőriztük.

## Ellenőrizve

A teljes Android APK lefordult JDK 21 / Gradle 9.6.0 / AGP 9.4.1 / SDK 36 környezetben. Tizenhárom Android/Skia felületi teszt átment: saját indítóképernyő és érintéses játékindítás, két portréfelbontás és térképrajzolás, érintőkaros mozgás, folytatás mentésből, a tarisznya/készítés/napló megnyitása és a szünet feloldása, valamint térképes út kijelölése és a mozgás elindulása a visszatérés után.

A külön motorvizsgálat 307 feltételt ellenőriz. Ebben szerepel az eredeti kezdőparti késhez vezető út, valódi tárgyfelvétel és fejszekészítés az eredeti pályáról gyűjtött anyagokkal, mind a 45 recept külön vizsgálata, eszközmegőrzés, hibás készítés atomikussága és sérült mentés elutasítása. Ez 307 ellenőrzési feltétel, nem 307 külön végigjátszás.

A minijátékok két felületi tesztje a műveletmenüből induló teljes horgászati érintéssort és a jutalom mentését, továbbá a háló/vadászat rajzolását, vezérlését és megszakítását ellenőrzi. A motorfeltételek a minijátékok követelményeit, fogásait és egyszeri készletmódosításait, illetve egy tényleges régi mentést is ellenőriznek.

Három további felületi teszt az eredeti kezdőhelyet, az eredeti láda melletti késhez vezető naplóbeli útkeresést és késfelvételt, 24 korábban összekeverhető tárgy tényleges képkülönbségét, valamint a natív ikonos tarisznyát és a recept részleteiből végzett készítést vizsgálja.

A 0.6.0 két további felületi vizsgálata kétujjas célzás/lövés, megszakított érintés, háttérből visszatérés, valamint érintőkaros horogmozgatás/megakasztás/felhúzás és mentés ellenőrzését adja. A 307 motorfeltétel a két helyi régi mentési bemenettel együtt értendő; új környezetben ezek a külön helyi bemenetek nélkül kimaradnak.

A DEX-vizsgálat igazolja a saját `GameActivity` jelenlétét, a Java ME- és J2ME Loader-osztályok hiányát. Az APK nem tartalmaz JAR/JAD fájlt, hálózati vagy tárhelyengedélyt nem kér. Az aláírás ellenőrzése sikeres.

## Erőforrások naponta 04:00-kor – N12 fejlesztés

A korábbi **0.6.0-s alpha** változatban a felszedett erőforrások eltűntek a pályáról, és nem tértek vissza: a kövek elfogyása már játékfolyamatot blokkoló hibát okozott.

A [Draft PR #17](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/17) az **eredeti Java ME-kódban igazolt hajnali 04:00-s** tárgytérkép-frissítést valósítja meg az összes **36 eredeti, természetes és rendszeresen gyűjthető tárgykódra**, összesen **1 024 eredeti lelőhelyen**. Nem csak a kő: ágak, liánok, füvek, farönkök, gyümölcsök, gombák, kagylók, giliszták, gyapot és más természeti anyagok is visszatérnek. Az egyedi tárgyak, az eredeti állatszűrő szerinti dinamikus entitások, a helykitöltők és a megépített tárgyak nem duplikálódnak.

A régi, **kő nélküli mentések megmentése** is része a PR-nek; a mentési formátum változatlan. A [P0 N12 / #16](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/16) feladat addig nyitva marad, amíg a meglévő telefonos mentés folytatását nem igazoltuk.

**Ellenőrzés:** 61/61 erőforrás-egységteszt, **321 teljes natív motorfeltétel**, sikeres Android CI fordítás a [#39147036018 futásban](https://github.com/fuloplevente1998/Crusoe_HD-Android/actions/runs/39147036018). A 36 természetes térképkód explicit listája kizárja azt is, hogy egy több példányban szereplő egyedi felszerelés tévesen újratermelődjön. A 0.6.2-ben a korábbi privát keystore-ral készült frissítő APK aláírása és csomagneve ellenőrzött. A helyi és GitHub build közös aláírás-/verziószabályt használ; a GitHubon a meglévő kulcsot egyszer Actions-titokként kell beállítani. [Frissítő APK és GitHub-beállítás](docs/ANDROID_UPDATES.md). [Codex átadás](planning/CODEX_UPDATE_HANDOFF.md) · [Részletes forrásvizsgálat](planning/RESPAWN_N12.md).

A 0.6.2 helyi ellenőrzése: **61 erőforrás-feltétel, 323 motorfeltétel és 13/13 Android/Skia teszt** sikeres. A 323 a két régi helyi mentésfájllal együtt értendő; ezek nélkül 321. Az új APK csomagneve és tanúsítványa megegyezik a 0.6.0-val, a verziókód nagyobb. Hiányzó és más tanúsítványú keystore, valamint túl alacsony verziókód esetén a build megtagadása is ellenőrzött. Telefonos rátelepítés és az eredeti kőhiányos mentés próbája még hátra van.

## Még hiányzik

A prioritásos, elfogadási feltételekkel rögzített teljes lista: [ROADMAP.md](planning/ROADMAP.md). Élő követés: [összesítő issue #4](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/4).

A teljes eredeti küldetéslánc és történeti állapotgép; a minijátékok pontos mozgása, időzítése és összes mellékhatása; az állatok szigetbeli mozgása és teljes harca; az időjárás és árapály szabályai; a sziget további területeit megnyitó speciális interakciók és a befejezés. A 13 kinyert bevezető esemény nem az összes küldetés.

A tereprétegek adatai pontosak, de a dekorációk és tárgyak grafikai hozzárendelése még közelítő; több tárgy közös illusztrációt használ. A túlélési/időmodell és az építés helyezése jelenleg egyszerűsített; a 0.7.0 halálállapota és mentés-visszatöltése már működik, de az eredetihez való viselkedési egyezésük nincs igazolva. Egyes eredeti leírások és bevezető szövegek még angolul jelennek meg. A grafika és az animáció sem végleges.

Fizikai telefonos teszt még nincs. A Skia-tesztek nem bizonyítanak telefonon mért 60 FPS-t vagy alacsony RAM-használatot. Android 8-on a textúra-kompozit kompatibilitása miatt szoftveres rajzolási visszaesés lép életbe; Android 9+-on GPU-s Canvas az alapértelmezés.

## Grafikák és előnézetek

![Tarisznya](docs/previews/backpack.png)

[Tárgyikonok](docs/previews/item-icons.png) · [Recept részletei](docs/previews/recipe.png) · [Kés és láda](docs/previews/knife-crate.png). A grafikai bemenetek jegyzéke: [docs/ARTWORK.md](docs/ARTWORK.md).

## Helyi fordítás

A generált grafikák a repóban, az `app/src/main/assets/art/` mappában találhatók. Az előnézeti képek a [docs/previews](docs/previews) mappában érhetők el. Az APK a [0.7.0-s tesztkiadásból](https://github.com/fuloplevente1998/Crusoe_HD-Android/releases/tag/native-v0.7.0-alpha) tölthető le. A forráság továbbra sem tartalmazza az eredeti JAR/JAD-ot, a közvetlenül kinyert nyers adatokat vagy a helyi világcsomagot. Az eredeti JAR-ból csak adatokat olvasunk ki; a játék eredeti végrehajtható osztályai nem kerülnek a natív programba.

Az **Új kaland** APK-jának fordításához a privát aláírókulcsa és jelszava szükséges. Az ellenőrzött régi APK adataiból is lehet fordítani az eredeti JAR újbóli feldolgozása nélkül. [Helyi és GitHubos fordítás](docs/ANDROID_UPDATES.md)

```sh
python3 scripts/extract_original.py /private/original.jar --out private/extracted
python3 scripts/prepare_data.py private/extracted
# A generált grafikák már a repó részei: app/src/main/assets/art/
export JAVA_HOME=/path/to/jdk21
export ANDROID_HOME=/path/to/android-sdk
read -rs CRUSOE_SIGNING_STORE_PASSWORD
export CRUSOE_SIGNING_STORE_PASSWORD
bash scripts/build_android.sh
```

A magyar tárgynevek opcionális helyi fordítása: `private/hu-items.json`. Hiányában a csomag az eredeti angol nevekkel épül. A reprodukcióhoz SDK 36, build-tools 36.0.0 és az első Gradle-függőségletöltéshez hálózat szükséges. Az aktív környezet proxy- és CA-beállításait meg kell őrizni.

A motorfüggőség nélküli ellenőrzés: `bash scripts/test_engine.sh`. Az Android felületi tesztek: `./gradlew testDebugUnitTest`. A projekt saját mentési formátumát a `GameEngine` kezeli; a rajzolás a `GameView`, az Android életciklusa és menük a `GameActivity`, a tiszta adatbetöltés a `GameData` feladata.
