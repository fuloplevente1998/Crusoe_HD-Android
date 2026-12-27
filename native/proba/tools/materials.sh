#!/bin/bash
# Compiles the materials: tools/materials.sh <matc> <out dir> <mobile|desktop> [api ...]
here=$(cd "$(dirname "$0")/../materials" && pwd); matc=$1; out=$2; platform=$3; shift 3
mkdir -p "$out"; work=$(mktemp -d); cp "$here"/*.glsl "$work"
# What opens up around Crusoe is a thing with holes in it.
sed -e 's/name : thing,/name : cut,/' -e 's/blending : opaque/blending : masked, maskThreshold : 0.06, alphaToCoverage : true/' "$here/thing.mat" > "$work/cut.source"
apis=(); for a in "$@"; do apis+=(-a "$a"); done
one() {
    name=$1; source=$here/$name.mat; [ "$name" = cut ] && source=$work/cut.source
    sed -e "/@PARAMS/{r $here/params.txt
d}" -e "/@SPOTS/{r $here/spots.txt
d}" "$source" > "$work/$name.mat"
    "$matc" -p "$platform" "${apis[@]}" -o "$out/$name.filamat" "$work/$name.mat" 2>&1 | grep -v "^$" | head -${LINES_OF:-25} | sed "s/^/$name: /"
    [ "${PIPESTATUS[0]}" = 0 ]
}
export -f one; export here matc out platform work; apis_text="${apis[*]}"
fail=0; for m in "$here"/*.mat; do one "$(basename "$m" .mat)" & done; one cut & for j in $(jobs -p); do wait "$j" || fail=1; done
rm -r "$work"; exit $fail
