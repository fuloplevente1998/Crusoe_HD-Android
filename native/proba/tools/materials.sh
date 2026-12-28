#!/bin/bash
# Compiles the materials: tools/materials.sh <matc> <out dir> <mobile|desktop> [api ...]
here=$(cd "$(dirname "$0")/../materials" && pwd); matc=$1; out=$2; platform=$3; shift 3
mkdir -p "$out"; work=$(mktemp -d); cp "$here"/*.glsl "$work"
# What opens up around Crusoe is a thing with holes in it.
sed -e 's/name : thing,/name : cut,/' -e 's/blending : opaque/blending : masked, maskThreshold : 0.06, alphaToCoverage : true/' "$here/thing.mat" > "$work/cut.source"
# Plants in two passes: first only where they are, then the look of what is left to be seen.
sed -e 's/name : plant,/name : plantform,/' -e 's/^@PASS/#define FORM/' "$here/plant.mat" > "$work/plantform.source"
sed -e 's/name : plant,/name : plantlook,/' -e 's/^@PASS/#define LOOK/' -e 's/blending : masked, maskThreshold : 0.06, alphaToCoverage : true/blending : opaque/' "$here/plant.mat" > "$work/plantlook.source"
# Stones with no hole in them: no second look at what they hide.
sed -e 's/name : stone,/name : stonesolid,/' -e 's/^@PASS/#define SOLID/' -e 's/blending : masked, maskThreshold : 0.06, alphaToCoverage : true/blending : opaque/' "$here/stone.mat" > "$work/stonesolid.source"
apis=(); for a in "$@"; do apis+=(-a "$a"); done
one() {
    name=$1; source=$here/$name.mat; [ -f "$work/$name.source" ] && source=$work/$name.source
    sed -e "/^@PASS/d" -e "/@PARAMS/{r $here/params.txt
d}" -e "/@SPOTS/{r $here/spots.txt
d}" "$source" > "$work/$name.mat"
    "$matc" -p "$platform" "${apis[@]}" -o "$out/$name.filamat" "$work/$name.mat" 2>&1 | grep -v "^$" | head -${LINES_OF:-25} | sed "s/^/$name: /"
    [ "${PIPESTATUS[0]}" = 0 ]
}
export -f one; export here matc out platform work; apis_text="${apis[*]}"
fail=0; for m in "$here"/*.mat; do one "$(basename "$m" .mat)" & done; for m in cut plantform plantlook stonesolid; do one $m & done; for j in $(jobs -p); do wait "$j" || fail=1; done
rm -r "$work"; exit $fail
