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
- **Telefonos próba** a `test198` csomaggal (`52229243538` futás). Utána a felhasználó szavára main és kiadás.

## Ellenőrzés
- Motor: `bash native/scripts/test_engine.sh native`-ból futtatva (minden `*Checks`). Lap: `cd art/island && ls *.test.mjs | xargs -P 3 -n 5 node --test`. Android: `cd native && ./gradlew --offline testDebugUnitTest --tests '*NévTest'`.
- Méretkorlát (SourceSizeGuardTest): GameEngine 2670, GameActivity 1560, GameView 1390 sor, más Java-fájl 800.
- A 3D-s formák színe/mintája után: `node native/proba/tools/paint.mjs`. A fák, sziklák alakja után: `cd art/island && bash layout.sh && node tools/gaps.mjs`.

## Haladás a test198-hoz
- Emulátoros Grafikus próba: 412 × 915-ös és 618 × 1372-es képen a GitHub virtuális telefonja rendre leállt, általában még a natív motor Vulkan-példánya előtt. Hibakeresővel kétszer ugyanazon az utasításon állt meg: SIGSEGV az emulátor `RenderThread` szálának futás közben fordított kódjában, tehát az emulátor szoftveres OpenGL-rajzolójában. Ugyanez a csomag 824 × 1830-as képen a teljes Grafikus próbát végigfutotta (`52235201904` futás), a natív rajz helyben mindkét méretben lefut, és a Vulkan ellenőrző rétege sem talált szabálytalan hívást. A próba ezért teljes méretben fut; más méret a `SIZE` változóval kérhető (`emulator.sh`).
- Séta és futás: a kézi séta 1,5 mező/mp, 3 nyugodt lépéssel másodpercenként (1,9-cel majdnem 4 volt, tipegésnek látszott), és ugyanannyi úthoz ugyanannyi energia kell, mint eddig. A koppintott út 6 mezőnél távolabb könnyű kocogás a régi 2,8-as tempóval és fogyasztással (futómozdulattal), az utolsó 1,5 mezőn és közeli célhoz séta (`GameEngine.lope`, `runs()`). A kar végén 3,4 a futás négyszeres fogyasztással, 93%-nál indul, 82% alatt leáll. A 2D póz és a lépéshang követi a tempót. Az automata végigjátszás sétálva is végigmegy.

- Betöltőkép: már látott 3D-kép elvesztésekor a festmény látszik, az első kézi 2D–3D váltáskor a térkép marad. Háttérből és előtérben nyitott panel mögül is helyreáll. A célzott Android-próbák átmentek.

- Tarisznya: három teltség a hordott tárgyak darabszámából (0–7, 8–23, 24-től), nyolc 2D irány Muse képeiből (`satchel.png`, `build_satchel_atlas.py`) és egy csontozott 3D háló WebGL-ben és Filamentben (`satchel.js`): a hátára simul, kötött szélű fedéllel, foltokkal, teli állapotban alul gyékénnyel. Nincs új mentési mező. A 2D rajz és a natív háló átadása tesztelt.

- Belépéskor a kunyhó, sátor vagy barlang első natív képkockája fekete volt (a szoba anyagai a fényük előtt rajzolódtak ki; az emulátoron másodpercekig látszott), és Crusoe lába az előző helyéről húzódott utána. Mindkettő javítva (`Trial::shine`, `gait.placed`). Ellenőrzés: `host` `ONCE=1 FIRST=1`.

- Verzió 1.1: beállítva az Android-verziónév, elkészült a magyar és angol Play-szöveg, a kiadási jegyzet és a fejlesztői dokumentáció.

- Az Android-próbák a tényleges hídon áthaladást, az átkelés befejezését és az állat sétával elért közelségét ellenőrzik. A három érintett próba sikeres a célzott újrafuttatáson.

## A test198 utáni visszajelzés

- Kő felvétele menet közben: a lépés azonnal leállította a mozdulatot. Most felkapja menés közben (lehajol, a kezébe kerül), a favágás és az építés továbbra is az első lépésnél abbamarad.
- Sütés és főzés a tűznél a tarisznyába (`Kitchen.java`): 16 pár, ugyanazzal a hatással, tűz nélkül ehető. Mentés: CSV11, csak amíg van ilyen étel.
- Kimerült séta lépéshangja a 3D-s lábak üteméből (`SoundScene.cycle`/`duty` = `gait.js`).
- Crusoe 3D-s teste: festett izomzat (`anatomy.js`), haj, arc, ruharedők, felülről jövő peremfény; a natív motorban is.
- Nyitott: telefonos próba (test199), képütem és melegedés az új alakkal.

## A test eredeti méretei
- Mérés az agyagfigurán (`test-2`, 1 px = 0,0029 modellegység; most → cél): váll félszélesség 0,45 → 0,41; mellkas mélység 0,32 → 0,40–0,43; derék mélység 0,28 → 0,35 (derék szélesség jó, 0,22); felkar 0,185 → 0,16; vádli 0,16 → 0,20.
- Kiinduló terv (`robinson.js` `trunk`/`legs`): a külön gömbök helyett hosszú, nagy átmenetű formák (bordakosár, ferde széles hátizom, lapocka, gerinc melletti izom, mellizom a vállba futva), alig kiálló hasizom; a `body` festés mély barázdái halványak; az öv szűkebb.
