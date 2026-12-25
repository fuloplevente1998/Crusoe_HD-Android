# Play Console · 0.8

A kiadás csomagazonosítója `hu.crusoe.standalone.fresh`. A verziónév 0.8, a célverzió Android 16 (API 36). A helyi parancs és a GitHub Actions ugyanazt a kiadási változatot építi. [Aláírás és build](../ANDROID_UPDATES.md) · [Play cél-API](https://support.google.com/googleplay/android-developer/answer/11926878)

- A közvetlen telepítéshez a `Crusoe.apk` tartozik. A Play Console-ba a `Crusoe-Native-Play.aab` tölthető fel az ott regisztrált feltöltési kulccsal. A Play app-aláíró tanúsítványának a meglévő közvetlen APK tanúsítványával kell egyeznie a rátelepítéshez. [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756)
- Áruházi anyagok a [magyar adatlap és kiadási megjegyzések](STORE_HU.md), az [ikon](icon.png), a [kiemelt grafika](feature-graphic.png) és a [játék](screen-game.png), illetve az [öböl](screen-cove.png) képernyőképe és a 3D nézet hat képe (lent). [Grafikai követelmények](https://support.google.com/googleplay/android-developer/answer/9866151)
- Az [adatvédelmi piszkozatot](PRIVACY_HU.md) egészítsd ki a nyilvános kapcsolati e-maillel és dátummal, majd add meg elérhető URL-jét a Play Console-ban. Az adatokkal kapcsolatos űrlapon a felhasználó által kiválasztott dokumentumszolgáltatóval működő mentésexportot is ellenőrizd. A [Drive-mentés](../DRIVE.md) internetengedélyt és Google Play services hitelesítést használ. Ellenőrizd a fiókazonosító, az e-mail és a játékmentés adatkezelését és az SDK-k adatbiztonsági nyilatkozatait. [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469)
- Feltöltés előtt ellenőrizendő a fejlesztői fiók, a csomag Play-bejegyzése, a kapcsolati adatok, a tartalmi besorolás, a célközönség, valamint a korábbi játékadatok terjesztési joga. A zárt teszt feltételei a fejlesztői fiók típusától és korától függnek. [Kiadási folyamat](https://support.google.com/googleplay/android-developer/answer/9859348) · [Személyes fiókok tesztelése](https://support.google.com/googleplay/android-developer/answer/14151465)

## A 3D nézet képei

| Fekvő, 1920 × 1080 | Álló, 1080 × 1920 |
|---|---|
| [Éjszakai tábor](screens/3d-ejszaka-fekvo.jpg) | [Éjszakai tábor](screens/3d-ejszaka-allo.jpg) |
| [Homokos part](screens/3d-homok-fekvo.jpg) | [Vitorlás tutaj a vízen](screens/3d-viz-allo.jpg) |
| [Hegyoldal a folyó fölött](screens/3d-hegyoldal-fekvo.jpg) | [Hegyoldal a tenger fölött](screens/3d-hegyoldal-allo.jpg) |

A képek a játék saját 3D-motorjával, Ultra fokozaton, a valódi kezelőfelülettel készültek, számítógépen. Újrakészítés a `native` mappában: `CRUSOE_STORE_SHOTS=1 ./gradlew testDebugUnitTest --tests '*StoreShotsTest'`, majd az `art/island/tools/shoot_store.cjs` fejlécében lévő parancsok.
