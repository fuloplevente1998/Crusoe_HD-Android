# 1.1 – ami még hátravan (test198)

Ág: `claude/filament-proba`. Minden lépés után commit és feltöltés, hogy bárki (Claude, Codex) innen folytathassa. Mainre és nyilvános kiadásba csak a felhasználó szavára.
A felhasználó képei (Muse): `art/reference/crusoe-1.1/`.

## Kész, ellenőrizve
- Belépés, átkelés gombnyomás nélkül: `Doorway.java`, `Crossing.java`, `RoomView.walkIn` (kunyhó, sátor, barlang, tutaj, átjáró; a Ködsziget expedíciója gombos marad, mert döntés). Ajtó/barlang ikon: `art/doors.webp`.
- 3D előtöltése a menüben a mentett állással, betöltőkép (`IslandCurtain.java`, `IslandStandby`, `IslandRenderer.stands/readiness/picture`).
- Fáklya: kézben marad, saját gomb (eloltás/meggyújtás), fénye vele megy (`lamp.js`, `deeds.js`, `Exposure`). Új mentett bit: `Discoveries.TORCH_OUT=4` a `findFlags`-ben.
- Barlangi kamera: legalább 2,9 egységre van tőle, ha kell, a sziklában áll; `glow.gap` körül a barlangot nem rajzoljuk (`cave-camera.js`, `cave-material.js`, natív `cave.mat`). A fáklya lángja a natív képen is látszik bent (`flame.mat` `near`).
- Járás: `Bulk.java` + `BulkTable.java` (gyártja: `art/island/tools/gaps.mjs`, `bulk.js`): a fát, sziklát, földön lévő tárgyat megkerüli, nem a teljes mezőn akad el; a koppintott út egyenes (`Gaps.straighten`). A zászló két oldalán az eredeti pálya két láthatatlan 95-ös helykitöltője járható.
- **3. Crusoe teste 3D-ben** – a Muse-figurák szerint formált mellkas, váll, hát és has, teltebb vádli, külön ujjak, takart derék (`robinson.js`, `outfit.test.mjs`). A csontváz, mozdulatok, ruhák és eszközök megmaradtak. A modell háromszögszáma Alacsonyon 18 078 → 18 255, Közepesen 26 675 → 26 744, Magason és Ultrán 30 336 → 30 260. Nézetek, mozdulatok, négy öltözet és 237 lapteszt ellenőrizve. A szűken fej mellé emelt két kéz a próbapózban a széles kalap karimájába érhet. A telefonos próba még hátravan.

## Hátravan
1. **Betöltőkép apróságai** – `reloadIsland()`: ha már látta a 3D-t és az eltűnik (natív hiba, elveszett lap), a festett betöltőkép jöjjön (`curtain.raise(null)`); ha csak 2D-ből vált, függöny nélkül. `onRenderProcessGone` + `lost`: azonnal a festett kép, és `lost && owner.drawing()` a `!paused` helyett. `drawHUD`: `loading=island!=null&&!island.shows()&&!curtain.up()`. Tesztek a függönyre, újratöltésre, indulásra.
2. **Séta és futás** – a kar végén (kb. a teljes kitérés közelében) Crusoe fut: gyorsabb a mostani legnagyobb tempónál, gyorsabban fogy az energia; az irányjelző nyíl/kar ekkor futásjelre vált. A mostani legnagyobb séta még szaladásnak látszik: legyen valódi, nyugodt séta (3D: `gait.js`, 2D: képkockák üteme). Koppintott út: séta. Energia nélkül nincs futás.
4. **Tarisznya a hátán** – a `tarisznya-*.webp` képek szerint 3D-ben és 2D-ben; három teltségi állapot a tarisznya tartalma szerint. A játékban a tarisznya maga a készlet, ezért mindig nála van.
5. **1.1** – `native/config/android-identity.json` verziónév, `native/docs/releases/1.1.md`, Play-újdonságok HU+EN, README, HANDOFF, CODEMAP, GAME_PANELS.
6. **test198** – minden motor-, lap- és Android-teszt, natív képek, GitHub build `build_label=test198`, emulátoros képek megnézése, APK küldése.

## Ellenőrzés
- Motor: `bash native/scripts/test_engine.sh native`-ból futtatva (minden `*Checks`). Lap: `cd art/island && ls *.test.mjs | xargs -P 3 -n 5 node --test`. Android: `cd native && ./gradlew --offline testDebugUnitTest --tests '*NévTest'`.
- Méretkorlát (SourceSizeGuardTest): GameEngine 2670, GameActivity 1560, GameView 1390 sor, más Java-fájl 800.
- A 3D-s formák színe/mintája után: `node native/proba/tools/paint.mjs`. A fák, sziklák alakja után: `cd art/island && bash layout.sh && node tools/gaps.mjs`.

## Haladás a test198-hoz
- Séta és futás: 1,9 mező/mp a kézi séta, 2,8 maradt a koppintott út, 3,4 a futás négyszeres energiafogyasztással. A kar 93%-ánál indul, 82% alatt leáll. A 3D-s talpfogást 1,8–2,0 között és futva, síkon és lejtőn is teszteltük; a 2D póz és a lépéshang követi a tempót.

- Betöltőkép: már látott 3D-kép elvesztésekor a festmény látszik, az első kézi 2D–3D váltáskor a térkép marad. Háttérből és előtérben nyitott panel mögül is helyreáll. A célzott Android-próbák átmentek.

- Tarisznya: három teltség a hordott tárgyak darabszámából (0–7, 8–23, 24-től), nyolc 2D irány és egy csontozott 3D háló WebGL-ben és Filamentben. Nincs új mentési mező. A 2D rajz és a natív háló átadása tesztelt.

## A 3. pont eredeti méretei és a 4. pont
- Mérés az agyagfigurán (`test-2`, 1 px = 0,0029 modellegység; most → cél): váll félszélesség 0,45 → 0,41; mellkas mélység 0,32 → 0,40–0,43; derék mélység 0,28 → 0,35 (derék szélesség jó, 0,22); felkar 0,185 → 0,16; vádli 0,16 → 0,20.
- Kiinduló terv (`robinson.js` `trunk`/`legs`): a külön gömbök helyett hosszú, nagy átmenetű formák (bordakosár, ferde széles hátizom, lapocka, gerinc melletti izom, mellizom a vállba futva), alig kiálló hasizom; a `body` festés mély barázdái halványak; az öv szűkebb.
