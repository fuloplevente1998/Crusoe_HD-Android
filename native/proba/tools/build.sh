#!/bin/bash
# Builds the trial app without Gradle: tools/build.sh <filament for android> <matc> <island.bin> <out.apk>
# Needs ANDROID_HOME with NDK 30, build-tools 36 and platform 36. Signed with the debug key of this machine.
set -e
root=$(cd "$(dirname "$0")/.." && pwd); fil=$1; matc=$2; data=$3; apk=$4
ndk=$ANDROID_HOME/ndk/30.0.16248370/toolchains/llvm/prebuilt/linux-x86_64/bin; tools=$ANDROID_HOME/build-tools/36.0.0; jar=$ANDROID_HOME/platforms/android-36/android.jar
work=${WORK:-$root/build}; main=$root/app/src/main; mkdir -p "$work"/{obj,assets/materials,classes,dex,lib/arm64-v8a}
"$root/tools/materials.sh" "$matc" "$work/assets/materials" mobile vulkan opengl
cp -u "$data" "$work/assets/island.bin"
jobs=(); for f in "$main"/cpp/*.cpp; do
    "$ndk/aarch64-linux-android29-clang++" -std=c++20 -O2 -fPIC -fno-rtti -fno-exceptions -fvisibility=hidden -ffunction-sections -march=armv8.2-a -Wno-switch \
        -I"$fil/include" -c "$f" -o "$work/obj/$(basename "$f" .cpp).o" & jobs+=($!)
done; for j in "${jobs[@]}"; do wait "$j"; done
"$ndk/aarch64-linux-android29-clang++" -shared -static-libstdc++ -Wl,--gc-sections -Wl,--no-undefined -Wl,-z,max-page-size=16384 -s "$work"/obj/*.o -L"$fil/lib/arm64-v8a" \
    -Wl,--start-group -lfilament -lbackend -lbluevk -lfilabridge -lfilaflat -lutils -lgeometry -lsmol-v -libl-lite -lzstd -lperfetto -labseil -Wl,--end-group \
    -landroid -llog -lEGL -lGLESv3 -ldl -lm -o "$work/lib/arm64-v8a/libproba.so"
javac -nowarn --release 17 -cp "$jar" -d "$work/classes" $(find "$main/java" -name '*.java') 2>&1 | grep -v "^Note\|warning\|^Picked" || true
rm -f "$work"/dex/*; "$tools/d8" --min-api 29 --lib "$jar" --output "$work/dex" $(find "$work/classes" -name '*.class')
"$tools/aapt2" compile --dir "$main/res" -o "$work/res.zip"
"$tools/aapt2" link -I "$jar" --manifest "$main/AndroidManifest.xml" -A "$work/assets" -o "$work/raw.apk" "$work/res.zip"
(cd "$work" && zip -q raw.apk -j dex/classes.dex && zip -q -0 raw.apk lib/arm64-v8a/libproba.so)
"$tools/zipalign" -f -P 16 4 "$work/raw.apk" "$work/even.apk"
"$tools/apksigner" sign --ks ~/.android/debug.keystore --ks-pass pass:android --key-pass pass:android --out "$apk" "$work/even.apk"
"$tools/apksigner" verify "$apk" && ls -la "$apk"
