# Déli part · 2,5D mintaszakasz

Kiindulás a #97 állapota (`c316f30`). A [háromtelefonos látványterv](../../crusoe-panels-mockup.png) középső és jobb oldali képe az irányadó. A mintában a már elfogadott gombok, az eredeti pálya, a karakter, a kamera és a térkép maradtak. A kép részletessége még elmarad a festett tervétől.

## Összehasonlítás

A korábbi kép balra, az új jobbra látható. A fekvő képen felül van a korábbi változat.

| Helyszín | Kép |
|---|---|
| Tábor, 10 óra | [Álló](day.jpg) · [Fekvő](landscape.jpg) |
| Tábor, 21 óra | [Álló](night.jpg) |
| Nézetfordítás a parti növényzet felé, felület nélkül | [Álló](grove.jpg) |
| Tutaj a part mellett | [Álló](raft.jpg) |

Azonos natív próbaállásokból készült képek. A `southBeachPilotCampAndLaunch` az Android-felületet Robolectricben és a világ állapotát az IslandFrame kimenetén rögzíti. A két APK-val azonos WebGL-kódot és GLB-t Chromiumban futtattuk. A natív felület és az éjjeli színezés a kész képkockára került. Az elfordított nézetben a kamera szöge 1,31 radián. A teszt rendezte el a felszerelést a képekhez. Új játékban a meglévő szabályok szerint kell megszerezni a tárgyakat.

## Kipróbálás

Az `island` főtérképen a (10,147) körüli 11 mezős sugarú körben jelennek meg a tárgyváltozatok. A talaj és a víz színei 16 mezőig fokozatosan simulnak vissza. A Déli part kezdőhelye belül van. A nézetváltóval válts 2,5D-re. A láda a (10,147) mezőn látható. A próbatáborban Robinson a (8,148) mezőn áll. A hajópróba a (12,144) partmezőről indul a (11,144) vízmezőn lévő tutajjal.

[A négy tárgy forrásai és újraépítése](../../../../../art/island/ASSET_CREDITS.md). A WebGL az eredeti kijelölési geometriát tartja meg. A tűz az esti homokot világítja meg külön fényforrás nélkül. A tábortűz eltávolításakor a derítés is megszűnik.

## Mérés

| Azonos környezet | #97 | Mintaszakasz | Változás |
|---|---:|---:|---:|
| Helyi QA APK, bájt | 24 158 902 | 24 379 018 | +220 116 |
| GLB, bájt | 8 613 160 | 9 498 964 | +885 804 |
| Első kirajzolt világkép, medián | 2553 ms | 2643 ms | +90 ms |
| Képkockaidő, medián | 421,95 ms | 426,10 ms | +4,15 ms |

Chromium 156, SwiftShader szoftveres WebGL 2, 360×750. Három külön indítás változatonként, azonos 10 órás próbaállás, kizárólag helyi fájlok. Az első mérés az oldal megnyitásától az első teljes képkocka egy képpontjának visszaolvasásáig tartott. Két bemelegítő kép után tíz kis kamerafordítással és lépéssel mért képkocka mediánja, majd a három futás mediánja szerepel a táblázatban. A futásonkénti idők korábban 445,8 / 397,1 / 421,95 ms, utána 413,1 / 449,95 / 426,1 ms. A különbség a szóráson belül van. Ebből nem lehet telefonos FPS-t vagy gyorsulást megállapítani.

Az APK-k a meglévő, külön települő `qa` változatból készültek. Aláírásuk érvényes, az engedélylisták azonosak, a beépített GLB és megjelenítő egyezik az összehasonlításhoz használt fájlokkal. A pilot SHA-256 értéke `1293590fbadbf409dd47cf49c178e633d96ee5b0fa898d6eca48441681dd0d0e`.

## Ellenőrzés és határ

12 célzott Android-próba, 14 Node-teszt, 12 WebGL-kijelölés és a motorellenőrzés sikerült. A célzott próbák lefedték a felszállást, mozgást, kikötést, mentésbetöltést, tárgyfelvételt, sátorbontást, nézetváltást, forgatást és az öböl ár-apály állapotát. A forrásváltozás nem érinti az Android éles Java-kódját, az eredeti 2D grafikát, a mentést, a recepteket vagy a hirdetéseket.

Fizikai telefonon még ellenőrizendő a sebesség, a sűrű erdőben a takarás, a vízparti út és a hosszan tartó játék. A terv jóváhagyása után következhetnek a dzsungel és utak, a távolabbi tábor és roncs, az Uszadék-öböl és a további területek. A Csendes-zátonyt ebben a körben nem jártuk be.
