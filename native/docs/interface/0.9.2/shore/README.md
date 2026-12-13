# 2,5D · Lomb és hullámzás

Az álló képeken balra, a fekvőkön felül a [0.9.2 APK](https://github.com/fuloplevente1998/Crusoe_HD-Android/actions/runs/49093364171) látványa látható. Mellette, illetve alatta az új változat.

| Idő | Álló | Fekvő |
|---|---|---|
| 10 óra | [Nappal](day-portrait.jpg) | [Nappal](day-landscape.jpg) |
| 21 óra | [Este](night-portrait.jpg) | [Este](night-landscape.jpg) |

Mindkét kép ugyanazt a játékmenetet használja az `islandArtComparisonOnTheSameBeach` próbából, a déli parton. A 2,5D képet Chromium rajzolta az APK-ból kibontott, illetve az új Android WebGL-kóddal, erre került a Robolectricben készült natív felület és az esti színezés. A kis rönk, nagy rönk és ág kijelölése mindkét változatban a 26467, 26289 és 26649 mezőre esett.

A pálmák és a lombos fák új Blender-geometriája a meglévő szélmozgást használja. Az átmeneti parti sáv ívesebb, a hullámok a vízmélységhez igazodnak. A mezőközéppontok magassága, a járhatóság és a mentés nem változott. Telefonon még ellenőrizendő a sebesség sűrű erdőben, a hullámzás és a tutajjal kikötés.
