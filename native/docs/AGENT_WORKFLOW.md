# Közös fejlesztési munkarend

| Feladat | Induló forrás |
| --- | --- |
| Játékszabály, pálya vagy mentés | [Roadmap](../planning/ROADMAP.md) és [Kódtérkép](CODEMAP.md) |
| Felület, kezelés és Drive | [Követelmények](../planning/INTERFACE_AND_SYNC.md) és [Irányítás](CONTROLS.md) |
| APK, aláírás és CI | [Android-frissítések](ANDROID_UPDATES.md) |

## Végrehajtás

- Dolgozz a meglévő checkoutban elkülönített fejlesztői ágon. Őrizd meg a felhasználó módosításait, és egyeztess, ha a változtatás eltér a kért játékszabálytól vagy új tartalmi kört nyit.
- A projekt saját Android Java/Canvas-motorjára építs. A meglévő adatcsomagot és recepteket a jelenlegi játék szerződése szerint kezeld. Az eredeti archívumot, privát játékadatokat, mentéseket és aláírókulcsokat helyben kezeld.
- Új mentési mezőnél rögzítsd a verziót, a régi formátum alapértékeit és a migráció tisztességes ellenőrzését. Felületi változtatást a rendes érintési útvonalon is próbálj ki.
- A futásokat a repó meglévő parancsaival ellenőrizd. Adj pontos eredményt a végrehajtott tesztekről. A fizikai készüléken végzett próbát külön rögzítsd.

## Átadás GitHubon

- A kész fejlesztés saját ágra és piszkozat PR-ba kerül. Írd le a változást, a ténylegesen végrehajtott ellenőrzéseket, a kapcsolódó issue-t és a további teendőt a [kézátadásban](../../HANDOFF.md).
- Kódváltozásnál a motor ellenőrzése `bash scripts/test_engine.sh`, az Android ellenőrzése `./gradlew testDebugUnitTest` a `native` mappából. Az APK elkészítése és ellenőrzése a kiadási útmutató szerint történik. A GitHub Actions futásának azonosítója, a build SHA-ja és a fizikai próba eredménye külön adatok.
- A kész ág feltöltése a munkához tartozik. Beolvasztás, nyilvános kiadás és aláírási beállítás a felhasználó erre szóló kérését követi.
