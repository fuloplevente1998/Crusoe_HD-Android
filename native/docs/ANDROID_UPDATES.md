# Frissíthető Android APK helyben és GitHubon

A **0.7.1-native-alpha** új telepítési sorozatot indít a **`hu.crusoe.standalone.fresh`** csomagnévvel. A telefonon **Robinson Crusoe – Új kaland** néven jelenik meg. A 0.7.0 külön alkalmazásként a helyén marad a mentéseivel, az új app pedig üres mentéssel indul.

A 0.7.1-től kezdődő frissítésekhez meg kell őrizni az új privát PKCS#12 kulcstárat és jelszavát. A fordítás ellenőrzi a nyilvános tanúsítvány SHA-256 ujjlenyomatát:

```text
96fc530388c9eb6601894940c2aad1d40565497ad9d2755255d8fa258b411321
```

## Egyszeri GitHub-beállítás

A repó **Settings → Secrets and variables → Actions** oldalán két külön, a 0.7.0 titkaitól független titok szükséges.

- `CRUSOE_FRESH_SIGNING_KEYSTORE_B64` a `native-fresh.p12` kulcstár Base64-kódolt tartalma.
- `CRUSOE_FRESH_SIGNING_STORE_PASSWORD` az új kulcstár jelszava.

A repó tulajdonosa a `native/scripts/configure_github_signing.sh` szkripttel is beállíthatja őket, ha a helyi `gh` bejelentkezése rendelkezik titokírási joggal. A szkript az alább leírt helyi aláírási beállításokat használja. A kulcstárat, a kódolt változatát és a jelszavát privát helyen kell tárolni.

## GitHub-build

A változtatások jelenleg a **`codex/native-fresh-start`** ágon vannak; a `main` még a korábbi emulátoros alap. Az Actionsben az **android-debug.yml** munkafolyamatot válaszd, majd **Run workflow → Branch: codex/native-fresh-start → Run workflow**. A listában a workflow régi neve még „Android debug baseline” lehet, amíg az alapértelmezett ág nem frissül. Az itt megadott ág kódja már a natív frissítőt építi.

A sikeres futás végén az **Artifacts → crusoe-native-update-…** ZIP-ben van a **`Crusoe-Native-Update.apk`**, a `SHA256SUMS` és a `verification.json`. Ehhez GitHub-bejelentkezés kell. Csomagold ki az APK-t, és telepítsd. A 0.7.0 mellé új alkalmazásként kerül fel. Egy későbbi, azonos kulccsal és magasabb verziókóddal készített Fresh APK már frissítésként telepíthető. A hiányzó titokkal futtatott build a tesztek után világos hibával áll meg, telepíthetetlen vagy külön csomagú APK-t nem publikál.

Az N12 workflow is ugyanezt a közös natív buildet használja. A kulcs csak megbízható ágról indított push vagy kézi futásban használható; nincs `pull_request_target` trigger, forkból érkező PR nem kapja meg. A repóba írási joggal rendelkező személyek és módosított workflow-k hozzáférhetnek az Actions-titokhoz, ezért a branch-védelmeket ehhez igazítsd.

## Helyi build

JDK 21, Android SDK 36 / build-tools 36.0.0 szükséges. A generált grafikák a repóban vannak. A `restore_world.py` a korábbi nyilvános natív APK rögzített commitjáról tölti vissza az adatcsomagot, az APK és a világ SHA-256 ellenőrzésével. Az eredeti végrehajtható Java ME osztályokat nem használja.

```bash
cd native
export JAVA_HOME=/path/to/jdk21
export ANDROID_HOME=/path/to/android-sdk
# A privát kulcstár alapértelmezett helye: private/signing/native-fresh.p12
# Másik helyhez állítsd be a CRUSOE_SIGNING_STORE_FILE változót.
read -rs CRUSOE_SIGNING_STORE_PASSWORD
export CRUSOE_SIGNING_STORE_PASSWORD
bash scripts/build_update.sh
```

Eredmény: `artifacts/update/Crusoe-Native-Update.apk`. A régi `build_android.sh` és `build_signed_update_codex.sh` is ezt a közös parancsot hívja. A kulcs aliasa `androiddebugkey`. A PKCS#12 kulcs és a kulcstár ugyanazt a jelszót használja. Új gépen a privát kulcstárat és a hozzá tartozó jelszót kell visszaállítani.

## Verziókód

Minden build a **2020-01-01 00:00:00 UTC óta eltelt másodpercek** számát kapja verziókódként. Ez helyben és Actionsben azonos szabály, a munkafolyamat futásszámától független. A később elkészült build nagyobb kódú, ha a gépek órája pontos; a másodpercen belüli buildek kódja azonos lehet. Egy korábban készült artifact újraletöltése nem lesz újabb verzió.

A verziónév most `0.7.1-native-alpha`. Kivételesen explicit kód is megadható `-PcrusoeVersionCode=...` Gradle-paraméterrel vagy `CRUSOE_VERSION_CODE` változóval, de ilyenkor neked kell biztosítani, hogy nagyobb legyen a telefonra telepítettnél és kisebb 2 100 000 001-nél. Ne adj önkényesen nagy kódot, mert az későbbi frissítést akadályozhat. A Gradle minimum 8-at fogad el.

Egy későbbi Fresh APK független ellenőrzése a 0.7.1-es Fresh kiadáshoz képest:

```bash
python3 scripts/verify_update_apk.py artifacts/update/Crusoe-Native-Update.apk \
  --previous /private/Crusoe-Native-0.7.1-Fresh.apk
```

Ez a tényleges APK aláírását, csomagnevét, adatcsomagját és verzióját ellenőrzi. A telefonos telepítés és az azonos csomagon belüli mentésmegőrzés külön eszköztesztet igényel.
