# Grafikai folytatás · prompt a következő munkamenetnek

Másold be egy új Opus (magas erőfeszítés) munkamenetbe, a `fuloplevente1998/Crusoe_HD-Android` repóban.

---

Folytasd a Robinson Crusoe böngészős/Android-WebView-s Three.js látvány továbbfejlesztését. Nyelv: magyar.

**Ág:** `claude/island-graphics-v2` (a `main` `a9018f2` állapotára épül). Ezen dolgozz tovább, ne nyiss újat. Ne merge-elj a mainre, ne nyiss PR-t, ne tölts fel semmit Play-re, a workflow-khoz és az aláírókulcshoz ne nyúlj. A natív Java-játékhoz (`native/`) ne nyúlj.

**Mi kész (3 commit az ágon):**
- `refine.js`: Robinson és az állatok lekerekítése, `dressCastaway`, `refineWildlife` (+ `refine.test.mjs`).
- `grade.js` és `daylight.js`: színkorrekció, kékebb ég, naposabb fény.
- `foliage.js`: rétifű, az alacsony növények csak a horizontig.
- `viewer.js`, `world.js`, `landscape.js`: a kamera elől a lomb kimarad (alacsony lomb átengedett, fa- és bambuszszár tömör), a gyökérárnyék a közeli alacsony növényekhez kötve. Ez a "Törött tutaj" hibát javította (nagy barna fal a kamera előtt), a Muse-féle piros háromszög sincs meg.
- Mért állapot: mind a 8 helyszín tiszta, a felülnézet változatlan.

**Ismert állapot:**
- `node --test` az `art/island` mappában: 41 teszt, 40 sikeres. A #29 (`each mammal plants a real forefoot... planted paw slid on goat`, `island-light.test.mjs:89`) a `main`-en is elbukik, nem a mi hibánk. Ne javítsd, csak jelezd.
- `layout.sh` elavult a mainen, ezért `tools/build_island.sh` az építő (javac -sourcepath). A `fauna.png` csak `.png.b64` formában van a repóban, a szkript dekódolja.

**Eszközök:** `art/island/tools/build_island.sh` (építés) és `tools/shoot.cjs` (képek). Előtte `cd art/island && npm ci`. Képkészítés: `NODE_PATH=$(npm root -g) node art/island/tools/shoot.cjs <abs út>/art/island/build/Crusoe.html <kimeneti mappa>`. Ez 8 helyszínt (Kezdőpart, Tábor, Nyugati híd, Törött tutaj, Dzsungel, Jaguár, Kalózhajóroncs, Uszadék-öböl) és a felülnézetet menti, 412×915-ben, dupla felbontással. A `main` alapképeit ugyanígy építsd egy külön munkafában (`git worktree add`, commit `a9018f27a20e4fcab64e3af8eb73d904085ec848`).

**Mit csinálj (fontossági sorrendben):**
1. Még látványosabb karakter: arc, haj, ruha, kéz, láb részletei, kisebb anyag- és színkülönbségek, élfény.
2. Fák, pálmák, bambusz, páfrány, fű: formák és lombok gazdagítása, nem csak színezés.
3. Hídra, hajóroncsra, tutajra, táborra új részletek (deszka, kötél, kopás, árnyék).
4. Víz, ég, parti sáv és hangulat.
5. Állatok festett részletei, mozgása.
A Muse korábbi próbája (e5e9ead) csak apró shader-hangolás volt: ne ezt ismételd, hanem látható, formai és anyagbeli javulást adj.

**Elvárások:** minden lépés után építs, fényképezz, nézd meg a képeket (Read eszközzel, több időpontban), a hibát javítsd, mielőtt továbbmész. Mérd a háromszög- és draw call-számot, és ne lépd túl észrevehetően a main értékeit. Futtasd az Android-szerű bundle-t is (`android.mjs`, `ANDROID_GAME`), és nézd meg nappali, alkonyi és éjszakai időben. Kicsi, gyakori commitok, minden commit után `git -c push.negotiate=true push`. Commit-üzenet végére:
`Co-Authored-By: Claude Opus <noreply@anthropic.com>`
`Claude-Session: https://claude.ai/code/session_0172QQjU5wcSbaR8XksP8zfy`

**Keretkímélés:** dolgozz szakaszonként (1–5 fenti pont), minden szakasz végén tedd fel az ágra és írj rövid jelentést. Ne tölts fel nagy bináris fájlokat. Ne ismételj felesleges teljes újraépítést.

**Végén:** tömör magyar jelentés (fájlonként mi változott és miért, előtte–utána képek útvonala, mérések, ismert hibák, ami nem sikerült). Ne állítsd, hogy valami működik, amit nem futtattál vagy nem néztél meg.
