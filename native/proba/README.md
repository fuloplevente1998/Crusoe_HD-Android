# Motorpróba: a sziget Filamenttel

Külön telepíthető próbaalkalmazás (`hu.crusoe.standalone.proba`), amely a grafikai próba útját rajzolja natív motorral (Google Filament 1.82.0, C++). Nincs benne játék és mentés. Kérdése: ugyanaz a kép ugyanazon az úton akadás nélkül megy-e 60 vagy 120 FPS-sel, ha nincs közte WebView.

- A pálya, a növények, Crusoe mozgása és a kamera a játék saját kódjából kerül ki (`tools/export.cjs`), ezért a két motor ugyanazt a pillanatot ugyanonnan mutatja. A 83 MB-os `island.bin` nincs a repóban, kb. 15 mp alatt újra előállítható.
- `materials/`: a játék árnyalói Filament-anyagként. `app/src/main/cpp/Trial.cpp`: a látható növények kiválogatása, árnyéktérkép, színezés. `jni.cpp`: képütem és mérés. `Trial.java`: gombok és jelentés.
- Hiányzik, mert nem a próba kérdése: állatok mozgása, tárgyak jelölőkarikái, lábnyomok, tükröződés a pocsolyában, éjszaka, felület.

## Előállítás

```
NODE_PATH=$(npm root -g) node tools/export.cjs <adatmappa>
ANDROID_HOME=… tools/build.sh <filament-android> <matc> <adatmappa>/island.bin proba.apk
```

A Filament 1.82.0 NDK 30-cal készült: a 27-es és a 29-es nem linkel hozzá. `tools/host.cpp` ugyanezt a magot számítógépen rajzolja képbe (Vulkan, SwiftShader is jó), összehasonlításhoz.

## Állapot

- Számítógépen négy álló képen (három napos, egy esős) az átlagos fényerő színenként 3 egységen belül egyezik a játékéval (255-ből). Fekvő képek is összevetve, a végső fényerő-igazítás előtt. A játékos a látványt jóváhagyta.
- Telefonon még nincs mérés. A „Mérés” gomb négy kört jár: nap és eső 60, majd 120 FPS-sel, összesen kb. 2 perc.
- Vulkannal indul. Ha az első képekig sem jut el, a következő indítás OpenGL-lel megy.
