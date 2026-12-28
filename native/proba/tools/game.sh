#!/bin/bash
# Packs the native engine for the game: tools/game.sh <filament for android> <matc> <island.bin> <out dir>
# The game takes it in with CRUSOE_NATIVE=<out dir> (native/app/build.gradle). Needs ANDROID_HOME with NDK 30.
set -e
root=$(cd "$(dirname "$0")/.." && pwd); fil=$1; matc=$2; data=$3; out=$4
ndk=$ANDROID_HOME/ndk/30.0.16248370/toolchains/llvm/prebuilt/linux-x86_64/bin
work=$(mktemp -d); mkdir -p "$out/assets/native/materials"
"$root/tools/materials.sh" "$matc" "$out/assets/native/materials" mobile vulkan opengl
cp "$data" "$out/assets/native/island.bin"
cp "$(dirname "$data")/sign" "$out/assets/native/sign"
# Every processor the game installs on without the engine: a phone left out could not take the update.
# The two Intel ones are what the emulators that try the build out run on.
for abi in arm64-v8a:aarch64-linux-android29 armeabi-v7a:armv7a-linux-androideabi29 x86_64:x86_64-linux-android29 x86:i686-linux-android29; do
    cpu=${abi#*:}; abi=${abi%:*}; mkdir -p "$work/$abi" "$out/jniLibs/$abi"
    jobs=(); for f in "$root"/app/src/main/cpp/{Island,Trial,Land,Life}.cpp "$root/game/NativeIsland.cpp"; do
        "$ndk/$cpu-clang++" -std=c++20 -O2 -fPIC -fno-rtti -fno-exceptions -fvisibility=hidden -ffunction-sections -Wno-switch \
            -I"$fil/include" -c "$f" -o "$work/$abi/$(basename "$f" .cpp).o" & jobs+=($!)
    done; for j in "${jobs[@]}"; do wait "$j"; done
    "$ndk/$cpu-clang++" -shared -static-libstdc++ -Wl,--gc-sections -Wl,--no-undefined -Wl,-z,max-page-size=16384 -s "$work/$abi"/*.o -L"$fil/lib/$abi" \
        -Wl,--start-group -lfilament -lbackend -lbluevk -lfilabridge -lfilaflat -lutils -lgeometry -lsmol-v -libl-lite -lzstd -lperfetto -labseil -Wl,--end-group \
        -landroid -llog -lEGL -lGLESv3 -ldl -lm -o "$out/jniLibs/$abi/libisland.so"
done
# Apache 2.0: the engine goes out with its licence.
cp "$fil/LICENSE" "$out/assets/native/filament-license.txt"
rm -r "$work"; du -sh "$out"/*/*
