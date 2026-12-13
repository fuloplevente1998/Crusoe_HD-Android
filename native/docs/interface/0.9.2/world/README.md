# A három szigetvidék 2,5D-ben

A [Déli part mintája](../south-pilot/README.md) után a fősziget belseje, az Uszadék-öböl és a Csendes-zátony is saját látványt kapott. A motor küldi a terület nevét, a gázló felszínét és az átfordított rönk állapotát. A terep magassága, a járhatóság és a tárgyak kijelölési felülete megmaradt.

## Előtte és utána, azonos kameraállásban

Az álló képeken balra, a fekvőkön felül látható a #98-as változat. A másik kép az új megjelenítő eredménye. A helyszín, a napszak és a kamera képpáronként azonos.

| Helyszín | Álló | Fekvő | Mit érdemes megnézni |
|---|---|---|---|
| Dzsungel | [Kép](world-bamboo.jpg) | [Kép](world-bamboo-wide.jpg) | A felszedhető tojás és az állat is látszik a liános lomb, a bambusz és a páfrányok között. |
| Belső út | [Kép](world-jungle.jpg) | [Kép](world-jungle-wide.jpg) | Világosabb ösvény, sűrűbb növényzet a sziklák körül. |
| Keleti roncs | [Kép](world-wreck.jpg) | [Kép](world-wreck-wide.jpg) | Kopott deszkák, vászon és a 2D terepmintának megfelelő vékony vízréteg a járható homokon. |
| Déli part | [Kép](pilot-10.jpg) | [Kép](pilot-10-wide.jpg) | Délelőtti tábor, tűzhely, sátor és fejsze. |
| Esti tábor | [Kép](pilot-21.jpg) | [Kép](pilot-21-wide.jpg) | A tűz meleg fénye és a sötét part találkozása. |
| Uszadék-öböl, apály | [Kép](world-low.jpg) | [Kép](world-low-wide.jpg) | Nedves homok vezet át a sziklák között. |
| Uszadék-öböl, dagály | [Kép](world-high.jpg) | [Kép](world-high-wide.jpg) | A gázlót elönti a víz, a felső ösvény felől elérhető a túlpart. |
| Csendes-zátony, kikötő | [Kép](world-harbor.jpg) | [Kép](world-harbor-wide.jpg) | Türkiz víz és világos part a pálmák előtt. |
| Elhagyott tábor | [Kép](world-reef.jpg) | [Kép](world-reef-wide.jpg) | Szürke sziklák, foltozott sátor és hordó. |
| Rönkátjáró | [Kép](world-log.jpg) | [Kép](world-log-wide.jpg) | A megnyitott rönk a két partot köti össze. |

A játék Android-nézetét és a világ állapotát a `worldArtPathsWreckAndReefCrossing`, a `worldArtFordAtBothTides` és a `southBeachPilotCampAndLaunch` teszt rögzítette. Az APK-kból ellenőrzött WebGL-kódot és GLB-t helyi fájlokból Chromium futtatta. A képeken erre került a Robolectricben rajzolt kezelőfelület és az esti színezés. A #98-as nézet a korábbi állapotátadás szerint még nem kapott hídjelölést a rönkre. A déli próbatábort a teszt rendezi be.

## Telefonos próba

Az előző Pilot csomagra telepíthető a QA változat. Az éles alkalmazás mentéseitől elkülönül. Válts 2D és 2,5D között, fordítsd el a telefont, majd ellenőrizd a sétát és a tárgyfelvételt a növényzet szélén is. A sűrű erdőben a forgatás folyamatossága, a gázlónál a vízszintváltás, a zátonyon az átjáró megnyitása és visszatöltése a legfontosabb. A területeket a játék meglévő szabályai szerint lehet elérni.

A tesztek a főszigeti jelenetek közeléből indultak, és a motorral gyalogoltak a kijelölt helyekre. Az öbölbe a teszt elkészített tutajjal jutott, majd kikötött. A zátonyon a motor belépési pontjától a táborig, a szirt felőli nyitópontig és az átjárón át vezetett az út. A teljes történetet nem játszottuk végig. [Modellforrások és licenc](../../../../../art/island/ASSET_CREDITS.md).

## Mérés és ellenőrzés

| Sűrű dzsungel, azonos állás | #98 | Teljes változat |
|---|---:|---:|
| QA APK, bájt | 24 379 018 | 24 380 614 |
| Első kirajzolt kép | 2840 ms | 3213 ms |
| Medián képkockaidő | 694,20 ms | 749,55 ms |

Chromium 156, SwiftShader szoftveres WebGL 2, 360×750. A `world-bamboo` állásban a betöltést az oldal megnyitásától az első teljes kép egy képpontjának visszaolvasásáig mértük. Két bemelegítő képkocka után tíz kis lépést és kamerafordítást mértünk. A táblázat három indítás és a három képkockaidő-medián középső értékét mutatja. A sűrűbb növényzet első változatánál 877,60 ms volt a képkockaidő. A távoli, látómezőn kívüli díszletek kihagyása és a közeli részletek ritkítása után is körülbelül 8%-kal hosszabb a képkockaidő a #98-hoz képest. Ez szoftveres mérés, a telefonos teljesítmény még nyitott.

14 célzott Android-teszt, 17 Node-teszt, 12 WebGL-kijelölési próba és 1335 motor-, túlélési és kővisszanyerési ellenőrzés ment át. A helyi 0.9.2-test1 QA csomag buildszáma `219330274`, a Pilot aláírója és engedélylistája változatlan. SHA-256 `62f57c37970825471ccb0bb6e929c80799bd9b878021878259b22e9aaae9e31e`.
