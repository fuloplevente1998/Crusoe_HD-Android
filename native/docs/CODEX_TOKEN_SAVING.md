# Codex tokentakarékos beállítás

A repó gyökerében lévő [AGENTS.md](../../AGENTS.md) a Codex minden indításakor betöltődik, ezért rövid. Ez a fájl a részleteket és a felhasználói szintű beállításokat tartalmazza. A kulcsnevek változhatnak, ellenőrizd a Codex aktuális dokumentációját.

## Mi viszi el a tokeneket

1. Nagy fájlok teljes beolvasása (a három legnagyobb forrás együtt kb. 2600 sor).
2. Ugyanazon fájlok újraolvasása, hosszú munkamenet, amelyben minden kör újra elküldi az előzményt.
3. Magas gondolkodási szint egyszerű feladatnál.
4. Hosszú válaszok, tervek és összefoglalók, amelyeket senki nem kért.
5. Teljes teszt- és build-kimenet a terminálból.

## Minta `~/.codex/config.toml`

```toml
# Egyszerű feladatra elég a közepes gondolkodás.
model_reasoning_effort = "medium"
model_reasoning_summary = "none"
model_verbosity = "low"
# Az AGENTS.md betöltési korlátja (bájt).
project_doc_max_bytes = 16384

# Profilok: `codex --profile olcso` vagy `codex --profile melyen`
[profiles.olcso]
model_reasoning_effort = "low"

[profiles.melyen]
model_reasoning_effort = "high"
```

Az `olcso` profil kis javításra, szövegre, doksira való. A `melyen` profil csak mentési migrációhoz, motorhibához, nehéz hibakereséshez.

## Munkamenet-szokások

- Új feladat, új munkamenet (`/new`). Hosszúra nőtt munkamenetnél `/compact`, vagy kezdj újat és hivatkozz a [HANDOFF.md](../../HANDOFF.md) elejére.
- A kérésbe írd bele a fájlt és a függvényt, pl. „GameEngine.java, a horgászás eredményének számítása”.
- Kérd: „csak a diffet mutasd, magyarázat nélkül”.
- Nagyobb munkát bonts külön kérésekre, ahogy a projekt úgyis külön PR-eket kér.

## Célzott olvasás (parancsminták)

```bash
rg -n "fishing|horgász" native/app/src/main/java | head -20
sed -n '420,520p' native/app/src/main/java/hu/crusoe/standalone/GameEngine.java
bash native/scripts/test_engine.sh 2>&1 | tail -n 30
```

## Ellenőrzés

A hatást a Codex használati kimutatásában érdemes összevetni egy hasonló feladat előtte és utána mért tokenszámával, mert a tényleges megtakarítás feladatfüggő.
