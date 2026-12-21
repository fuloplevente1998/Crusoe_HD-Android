# Crusoe Native · teljes átadó és fejlesztési feladat Claude-nak

A már működő, magyar nyelvű Android-játékot folytasd a `fuloplevente1998/Crusoe_HD-Android` repóban. A közvetlen feladat a fahidak grafikai javítása. Utána külön munkában jöhet a telefonos próba és a kaland bővítése. A Java/Canvas-motor és a fejlesztői munkarend kiindulópontja az [AGENTS.md](AGENTS.md), a [kódtérkép](native/docs/CODEMAP.md), az [irányítás](native/docs/CONTROLS.md) és az [eredeti mechanikák auditja](native/planning/ORIGINAL_AUDIT_0_8.md).

## 1. Melyik kódot vedd alapnak?

| Állapot | Forrás |
| --- | --- |
| A `main` ellenőrzött állapota 2026. december 11-én | `5761ffb`. Az expedíció, az állatok, a ruházat, a műhelyek, a főzés és a rövid pihenés integrációja itt van. [#54](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/54) |
| Kiadott, telefonra telepíthető build | `0.8-test2`, tag `native-v0.8-test2`, commit `5685719`, Android-verziókód `219169707`. Ez a Muse natív patch javított, aláírt változata. [GitHub Release](https://github.com/fuloplevente1998/Crusoe_HD-Android/releases/tag/native-v0.8-test2) |
| Teszt- és Play-verziózás | `codex/native-build-version-labels`, `badc72b`. Alapnév `0.8`, tesztutótag `-testN` vagy `-rcN`, explicit `play` módban utótag nélküli név. A megjelenített név és a növekvő `versionCode` külön mező. [#57](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/57) |
| Muse natív integráció | `codex/muse-native-verified`, `f45124d`. A #57-re épül. [#58](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/58) |
| Legfrissebb fejlesztési alap | `codex/native-panel-actions-visible`, a tesztelt kód `a03a8b7`. A #58-ra épül. Ebből készíts külön ágat a hídhoz. [#59](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/59) |

A #57, #58 és #59 egymásra épülő, nyitott piszkozat PR. Jegyezd fel, hogy az aktuális `main` melyik commitot tartalmazza. Ha csak a `main` olvasható, a #59 állapotára szükség van a folytatáshoz. A #59-es paneljavítás a következő Android-buildhez tartozik.

A törött tutaj (84) már külön, festett tárgyképet kapott a [`codex/native-broken-raft-art` ágon](https://github.com/fuloplevente1998/Crusoe_HD-Android/tree/codex/native-broken-raft-art), amely a #59-re épül. A [rajz](native/app/src/main/assets/art/broken-raft.png) a két híd faanyagához is használható vizuális referenciaként. A kész, használható tutaj (94) grafikája későbbi egységesítési feladat.

## 2. Mi működik és mi maradt ellenőrizendő?

- **Játék.** Üres tarisznyás kezdőpart, 120 tárgyazonosító, 45 recept, helyzetfüggő alsó műveletgombok, szerszámjelölők, Napló, mozgó és támadó állatok, látható ruházat. Működik a sátor, tábori tároló, műhely, főzés és rövid pihenés. A mentett kalózhajóig tartó expedíciót automatizált próba végigjárja. A fősziget 180 × 180 mezős, az Uszadék-öböl 24 × 24. A tutaj, a kikötés és az öböl oda-vissza járható.
- **Mentések.** A Muse-integráció a `CSV1`–`CSV7` belső formátumokat és a külső `CSB1` Drive-csomagot kezeli. `CSV7` a nullaköves helyreállítás napját tárolja, és csak ennek használata után szükséges. A Drive-hibajelzés, a sérült mentés helyreállítása, a készletelszámolás és a megszakított mentés regressziós próbákat kaptak. A valós régi mentés és két telefon közti Drive-próba hátravan. A `world.pack` a `native/scripts/restore_world.py` szkripttel ellenőrzött formában állítható vissza.
- **Felület.** A #59-ben a Nyárs és az étel rövid adatlapja egy képernyőn elfér. A hosszú recept feltételei görgethetők, az Elkészítés és a többi fő művelet az adatlap alján látszik. A játékablakok a közös `GamePanels` felületet használják. A Drive és a tárhely kiválasztása az Android dokumentumválasztóján keresztül történik.
- **Ellenőrzés.** A kiadott `0.8-test2` builden 67 Android-teszt sikerült. A #59 kódján 68 Android-teszt, 1257 motorellenőrzés, 61 erőforráspróba és 30 túlélési próba futott sikeresen. Nyitott a fizikai végigjátszás, a valódi Drive-szinkron, az eltérő képarányok és a szigeti teljesítmény mérése. A felhasználó által jelentett híd stílushiba valós telefonképen látható.

## 3. Első feladat · a két fahíd illeszkedjen a pályához

**Hiba a telefonképen.** A türkiz vízen egy egyenes, lapos barna deszkasor látszik. A szabályos szélek és az egyforma deszkák elütnek a festett szikláktól, pálmáktól és parttól. A fedélzet vizuálisan elszakad a part széleitől.

**Kiindulás a kódban.** A [GameView.java](native/app/src/main/java/hu/crusoe/standalone/GameView.java) `drawFootbridgeTile` készíti a jelenlegi téglalapokat a tereprétegen. Az [IslandTrail.java](native/app/src/main/java/hu/crusoe/standalone/IslandTrail.java) két átkelő partpontjait tárolja: nyugati `(11…15, 90)` és középső `(79…85, 84)`. Csak a két partpont közti mezők hídmezők. A híd fedélzete és a víz alatt mozgó vagy kikötött tutaj külön játékszabály a `GameEngine`-ben.

**Javasolt látvány.** Saját, a játék felülnézetéhez illeszkedő festett faanyag. Külön nyugati és keleti vég, természetes csatlakozás a homokhoz, több középső deszkaváltozat, rostozat, kopás és visszafogott árnyék a vízen. Használd a tutaj, farönk és láda faanyagát vizuális referenciának. A híd szélessége olvasható maradjon, a figura fedélzeten járása legyen egyértelmű. Jelölő vagy felirat hozzáadása helyett a partcsatlakozás mutassa az átkelőt.

**Elfogadás.**

1. Mindkét híd a játékban, a part felől és a fedélzetről is látszik. Készíts előtte–utána képet a tényleges Android-renderelésből, legalább két álló képarányon. Az ellenőrzési alap a `repairedRaftCanLaunchSailReloadDockAndBoardAgain` tesztben jelentkező `native-footbridge` felvétel, valamint a felhasználó telefonképe.
2. A fedélzet és a csatlakozás rajzolata fedje a tényleges járható sávot. A figura maradjon látható. A két híd partpontja, az útkeresés, a térképjelölő, a gyalogos mód és a tutaj viselkedése a meglévő szabályt kövesse.
3. Ellenőrizd az átsétálást és a hídon mentett állás folytatását. A tutajjal való megközelítés, a kikötés és az újrafelszállás az eddigi próbákon is menjen át. A vizuális változáshoz elegendő a már mentett játékállapot.
4. Adj külön PR-t a hídhoz, a két átkelő képeivel és a futtatott próbákkal. A képeket a saját Crusoe-grafikához készítsd, és az új PNG-t vagy atlaszelemet dokumentáld az [ARTWORK.md](native/docs/ARTWORK.md) fájlban.

## 4. Javasolt fejlesztési sorrend

| Sorrend | Tétel | Az első befejezhető eredmény |
| --- | --- | --- |
| 1 | Híd és kiadási próba | A két híd egységes látványa, a #59 paneljeinek fizikai próbája, frissítés régi mentésből, Drive két készüléken, végigjátszás a kalózhajóig. [#13](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/13) · [#15](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/15) |
| 2 | Hosszabb kaland a meglévő öbölben | Opcionális parti jelzőhely-küldetés. A Napló vezessen egy roncsnyom felkutatásához, majd a jelzőhely rendbehozatalához. Az apályos rövid út és a hosszabb, mindig járható ösvény adjon választást. Egyszeri jutalom lehet egy naplóbejegyzés, térképes támpont vagy tábori dísz. A kalózhajóhoz vezető út a küldetés nélkül is végigjárható. |
| 3 | Változatosabb túlélés | Fajonként eltérő állatreakciók, eltérő horgászhelyek és tábori használat. A hosszú alvás, kimerülés, ágyak, nyárs, fazék és készletsúly hatásait az audit alapján igazold, mielőtt kötelező szabállyá válnak. [#8](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/8) · [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) · [#10](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/10) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) |
| 4 | Új terület | Az öböl-próba után építs kis, tutajjal elérhető új partvidéket vagy szigetet, saját tájjal, nyersanyaggal és eltérő útválasztással. Legyen igazolt oda- és visszaút, valamint mentési és végigjátszási próba. |
| 5 | Ingyenes Play-játék, választható reklám | Külön fejlesztői ágon önként indított jutalmazott AdMob kozmetikai jutalomért. A fő kaland reklám nélkül használható. Tesztazonosítók, hozzájárulás-kezelés, offline működés és egyszeri jutalom külön próbával. Az első reklámos build előtt frissítendő a Play reklámnyilatkozata, adatbiztonsága és az adatkezelési tájékoztató. |

## 5. Play Console és 3D

- **Play.** Az alkalmazás neve **Robinson Crusoe – Új kaland**, csomagneve `hu.crusoe.standalone.fresh`. A játék ingyenes, a `0.8-test2` reklámmentes. Az aláírt AAB elkészült azonos verziókóddal, cél-API 36-tal. Elkészült az 512 × 512-es ikon, az 1024 × 500-as kiemelt grafika, hat natív játékkép, a magyar adatlap szövege és az adatkezelési oldal forrása. Ezek a tulajdonosnak átadott Play-csomagban vannak. A Play Console-ban a belső teszt, a megfelelő aláírás és a nyilvános adatkezelési URL ellenőrzése a következő. A Playen elfogadott feltöltés vagy jóváhagyás még nincs igazolva.
- **3D.** Külön prototípus és későbbi terv. A Muse webes 3D-változatában a két kamera, a mentés és a 23 modell alaptesztje sikerült. A terep közelítés, a telefonos teljesítmény és a teljes 3D expedíció még próbálandó. A jelen feladat a natív 2D játéké. [3D terv és látványtervek](native/docs/CRUSOE_3D_PLAN.md)

## 6. Munka és átadás

A fő útvonal, a 45 meglévő recept, a tárgyazonosítók és a mentéskompatibilitás maradjanak használhatók. Bővítésnél előbb nézd meg, levezethető-e az állapot a meglévő világállapotból. Új tartós mezőhöz adj sémaverziót, alapértéket és migrációs próbát. A játékablakhoz a saját panelrendszert használd. A meglévő aláírókulcs és a felhasználói mentés maradjon a tulajdonos jóváhagyott környezetében.

A `native/` könyvtárból futtasd a `bash scripts/test_engine.sh` és a `./gradlew --no-daemon --console=plain testDebugUnitTest` parancsot. Ezek kulcs nélkül futnak. A letölthető APK és Play AAB az ellenőrzött aláírással készül a [kiadási munkarend](native/docs/ANDROID_UPDATES.md) szerint. A PR-ban add meg a tesztelt SHA-t, a változott fájlokat, a próbák tényleges eredményét és a hátralévő fizikai ellenőrzést.
