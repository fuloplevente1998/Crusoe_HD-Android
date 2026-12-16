#!/usr/bin/env bash
# Local build of the island viewer. layout.sh lists too few classes for today's main, so MapLayout is compiled with -sourcepath.
# usage: bash art/island/tools/build_island.sh   (from the repo root; run `npm ci` in art/island first)
set -euo pipefail
root="$(cd "$(dirname "$0")/../../.." && pwd)"; cd "$root/art/island"; native=../../native
python3 "$native/scripts/restore_world.py" >/dev/null
# fauna.png and a few other atlases are stored only as .png.b64 in the repo; decode them locally (git-ignored output is not required, do not commit).
for f in "$native"/app/src/main/assets/art/*.png.b64; do o="${f%.b64}"; [ -f "$o" ] || base64 -d "$f" > "$o"; done
mkdir -p build
# The layout only depends on world.pack; reuse it on machines without a JDK.
if command -v javac >/dev/null || [ ! -s build/layout.csv ]; then
    javac -encoding UTF-8 -sourcepath "$native/app/src/main/java" -d build MapLayout.java
    java -cp build hu.crusoe.standalone.MapLayout "$native/app/src/main/assets/world.pack" build/layout.csv
fi
node bundle.mjs
