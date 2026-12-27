#!/usr/bin/env bash
# Keep map-derived intermediate files in the ignored build directory.
set -euo pipefail
cd "$(dirname "$0")"
native=../../native
python3 "$native/scripts/restore_world.py"
mkdir -p build
# The compiler finds what the engine needs by itself.
src="$native/app/src/main/java/hu/crusoe/standalone"
"${JAVA_HOME:+$JAVA_HOME/bin/}javac" -encoding UTF-8 -d build -sourcepath "$native/app/src/main/java" MapLayout.java "$src/GameEngine.java"
"${JAVA_HOME:+$JAVA_HOME/bin/}java" -cp build hu.crusoe.standalone.MapLayout \
    "$native/app/src/main/assets/world.pack" build/layout.csv
