# Crusoe Native – indulás

Ez a fájl a `fuloplevente1998/Crusoe_HD-Android` repóban végzett munkára vonatkozik. A felhasználó aktuális kérése és a futtatási környezet szabályai elsőbbséget élveznek.

1. Ellenőrizd az ágat, a munkafát, a kapcsolódó issue-t és PR-t. A [kézátadásból](HANDOFF.md) csak a „Beolvasztás és következő feladatok” szakaszt olvasd (az első ~15 sor), a többit csak célzottan.
2. Kövesd a [közös munkarendet](native/docs/AGENT_WORKFLOW.md). Kódmódosításhoz a [kódtérképből](native/docs/CODEMAP.md) indulj.
3. Az egyeztetett feladathoz őrizd meg a már használható mentéseket, a játékszabályokat és a meglévő receptek feltételeit. Az új bővítéseket fogalmazd meg külön és dokumentáld a mentésben tárolt állapotukat.
4. A játék ablakai, megerősítései és visszajelzései a [Crusoe saját paneljeire](native/docs/interface/GAME_PANELS.md) épülnek. A tárhely és a Google Drive fájljaihoz az Android dokumentumválasztója tartozik.
5. A kész és ellenőrzött fejlesztést küldd fel a GitHubra saját fejlesztői ágra. A piszkozat PR tartalmazza a változást, az ellenőrzés eredményét és a nyitott próbákat. Frissítsd a kézátadást, hogy másik gépről folytatható legyen.

## Tokentakarékos munka (Codex)

Részletek és minta `config.toml`: [CODEX_TOKEN_SAVING.md](native/docs/CODEX_TOKEN_SAVING.md).

- Válaszolj magyarul, tömören: eredmény, érintett fájlok, ellenőrzés. Ne ismételd vissza a kérést, ne írj hosszú bevezetőt vagy összefoglalót.
- Ne olvass be egész nagy fájlt (`GameEngine.java`, `GameActivity.java`, `GameView.java`, `HANDOFF.md`). Előbb `rg -n`, majd csak a releváns sorok (`sed -n 'a,bp'`). Ugyanazt a fájlt ne olvasd újra, ha nem változott.
- A [kódtérkép](native/docs/CODEMAP.md) megmondja, melyik fájlhoz nyúlj. Ne térképezd fel a teljes repót, ne listázd a `native/app/src/main/assets` mappát.
- Bináris és generált fájlokat (png, jpg, jar, APK, `build/`) ne olvass, ne listázz.
- Tesztet csak a változással érintett részre futtass, és csak a hibás részt futtasd újra. Hosszú kimenetből `tail -n 30`.
- Egy kérés, egy változás, egy PR.

A megközelítés alapja a [Native-AI-Studio agent munkarendje](https://github.com/fuloplevente1998/Native-AI-Studio/blob/main/AGENTS.md), a Crusoe Java/Canvas-motorjához és kiadási folyamatához igazítva.
