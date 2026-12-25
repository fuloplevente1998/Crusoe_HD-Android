# Play Console · 1.01

Az áruházi adatlap és a weboldal teljes anyaga. A feltöltés lépései és a kérdőívek válaszai: **[UTMUTATO.md](UTMUTATO.md)**.

| Mappa vagy fájl | Tartalom |
|---|---|
| [hu-HU](hu-HU), [en-US](en-US) | Név, rövid és teljes leírás, kiadási megjegyzések, 8 álló és 8 fekvő kép |
| [kiemelt-grafika.png](kiemelt-grafika.png), [ikon.png](ikon.png) | Mindkét nyelvhez közös |
| [web](web) | A `gh-pages` ág `docs/` mappájába kerülő oldalak |

A csomagazonosító `hu.crusoe.standalone.fresh`, a célverzió Android 16 (API 36). [Aláírás és build](../ANDROID_UPDATES.md) · [Play cél-API](https://support.google.com/googleplay/android-developer/answer/11926878) · [Grafikai követelmények](https://support.google.com/googleplay/android-developer/answer/9866151) · [Adatbiztonság](https://support.google.com/googleplay/android-developer/answer/10787469)

## A képek

| 1–5. · 3D | 6–8. · 2D |
|---|---|
| Sziget, éjszaka, tutaj, horgászat, harc | Tábor, készítés, kókusz |

A képek a játék saját motorjával készültek, a 3D-sek Ultra fokozaton, a valódi kezelőfelülettel, számítógépen. 1920 × 1080 és 1080 × 1920 képpont, átlátszóság nélkül. A jelenetek a `StoreShotsTest.java`, a feliratok a [store_pictures.py](../../scripts/store_pictures.py) fájlban vannak, az újrakészítés parancsai ennek a fejlécében.
