#!/bin/bash
# On the build machine: fetches Filament, writes the island from the game and packs both: tools/ci.sh <work dir> <out dir>
# Needs ANDROID_HOME, Node, Java, Docker, art/island/node_modules and world.pack.
set -e
root=$(cd "$(dirname "$0")/.." && pwd); repo=$(cd "$root/../.." && pwd); mkdir -p "$1"; work=$(cd "$1" && pwd); mkdir -p "$2"; out=$(cd "$2" && pwd)
fetch() {
    curl --retry 4 -fsSL "https://github.com/google/filament/releases/download/v1.82.0/filament-v1.82.0-$1.tgz" -o "$work/$1.tgz"
    echo "$2  $work/$1.tgz" | sha256sum -c -
    mkdir -p "$work/$1"; tar xzf "$work/$1.tgz" -C "$work/$1"; rm "$work/$1.tgz"
}
island() {
    mkdir -p "$work/browser"; (cd "$work/browser" && npm init -y >/dev/null && npm i --no-fund --no-audit playwright@1.63.0 && npx playwright install --with-deps chromium)
    bash "$repo/art/island/layout.sh"
    NODE_PATH="$work/browser/node_modules" node "$root/tools/export.cjs" "$work/data"
}
fetch android-native 21104c2071ac7f1261d247d162ad1f350cb7e298a24c725c0ecbac640093315e & a=$!
fetch linux 3812b82ed832a151c4011e3d18c5368e1572633a745fee1e06caea3ff08e1230 & b=$!
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --install 'ndk;30.0.16248370' >/dev/null & c=$!
docker pull -q ubuntu:26.04 & d=$!
island & e=$!
for job in $a $b $c $d $e; do wait $job; done
# Their material compiler wants a newer C library than this machine has.
cat > "$work/matc" <<EOF
#!/bin/bash
exec docker run --rm -u $(id -u):$(id -g) -v /tmp:/tmp -v "$work:$work" -v "$out:$out" -v "$repo:$repo" ubuntu:26.04 "$work/linux/filament/bin/matc" "\$@"
EOF
chmod +x "$work/matc"
"$root/tools/game.sh" "$work/android-native/filament" "$work/matc" "$work/data/island.bin" "$out"
