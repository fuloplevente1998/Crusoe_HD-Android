#!/usr/bin/env bash
# Rebuild camp, expansion1-2 and worn1-2.webp. Needs python3 with Pillow, numpy and opencv.
# The unretouched sheets are read from the history, so the retouching never runs on its own result.
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build/cells build/clean build/new
python3 split.py 52d0705
python3 clean.py "CAMP+EXP+WORN" overview.jpg
python3 raft.py
python3 fresh.py
python3 pack.py "$@"
