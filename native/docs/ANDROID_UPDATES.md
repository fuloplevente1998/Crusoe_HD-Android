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

Az Actionsben a **Native Android update APK** (`android-debug.yml`) munkafolyamat **Run workflow** menüjében válaszd ki a fordítandó ágat. A `build_label` mezőbe írj például `test1` vagy `rc1` értéket. Üres mezőnél és push esetén a munkafolyamat száma adja a `testN` jelölést. A `github` címke teljes verziószámú GitHub-kiadást készít mintahirdetésekkel. Az éles Play Console-build címkéje `play`. A `rcN`, `github` és `play` build az eredeti csomagnévvel készül. A `check_only` jelölőnégyzettel a build csak ellenőriz, kiadást nem tesz ki.

Egyszerre fut három rész, külön gépen: a tesztek és az aláírt csomag (`native-update.yml`, `tests` és `native-update`), valamint teszt buildnél az emulátoros próbapéldány (`engine_copy`), amelyet három emulátor próbál ki (`native_engine`: `opening`, `trial`, `rooms`). Kiadás csak akkor készül, ha a tesztek, a csomag és a frissítés próbája (`admob_startup`) is rendben van. Így az APK 9 helyett 4, a kiadás kb. 8, a teljes futás 21 helyett 12,5 perc. **Futó build alatt ne kerüljön új változat a `.github/workflows` mappába:** a kiadás lépése ilyenkor 403-as hibával leáll.

A **`testN` build külön alkalmazás**: „Crusoe TESZT”, csomagneve `hu.crusoe.standalone.fresh.test`. Mindig ugyanazzal az állandó kulccsal készül, ezért minden új teszt frissítésként települ az előzőre. A Playből telepített játék mellett is elfér, a mentéseik külön vannak; mentést fájllal lehet átvinni. A test155 és a korábbiak még az eredeti csomagnevet viselik.

A sikeres futás végén az **Artifacts → crusoe-native-update-…** ZIP tartalmazza a **`Crusoe.apk`** frissítőt, a **`Crusoe-Native-Play.aab`** Play-csomagot, a `SHA256SUMS` és a `verification.json` fájlt. Ehhez GitHub-bejelentkezés kell. A Fresh APK azonos aláíróval és magasabb verziókóddal frissíti a telepített **Új kaland** alkalmazást. A hiányzó titokkal futtatott build a tesztek után leáll.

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
# Egy adott tesztbuild vagy kiadásra jelölt build:
CRUSOE_BUILD_LABEL=test2 bash scripts/build_update.sh
# Playre szánt, utótag nélküli build:
CRUSOE_BUILD_LABEL=play bash scripts/build_update.sh
```

Az aláírt APK és AAB az `artifacts/update/` mappába kerül. A régi `build_android.sh` és `build_signed_update_codex.sh` is ezt a közös parancsot hívja. A kulcs aliasa `androiddebugkey`. A PKCS#12 kulcs és a kulcstár ugyanazt a jelszót használja. Új gépen a privát kulcstárat és a hozzá tartozó jelszót kell visszaállítani.

## Fizikai mentés- és teljesítménypróba

A jegyzőkönyvbe kerüljön a készülék típusa, az Android-verzió, az alkalmazás verziókódja, a build commitja és az APK SHA-256 értéke. A próbához használj mentésmásolatot és tesztelésre szánt Drive-fájlt.

| Próba | Elfogadási feltétel |
| --- | --- |
| Rátelepítés az Új kaland meglévő verziójára | A friss telepítés után a Folytatás a korábbi helyen nyit, ugyanazzal a tarisznyával és építményekkel. A három adatot telepítés előtt és után is jegyezd fel. |
| Folyamatkilövés és hideg indítás | Egy sikeres mentés után állítsd le az alkalmazás folyamatát, majd indítsd újra. Hajóval és szárazföldön is a mentett hely, mozgásmód és állapot térjen vissza. A megszakított mentés érvényes korábbi állásból folytatódjon. |
| Régi, kőhiányos állás | Az eredeti mentés másolatából, új játék indítása nélkül legyen elérhető egy kő. Újabb betöltéskor ugyanaz a lelőhely maradjon a pályán, amíg fel nem veszik. |
| Drive két telefonon | Az egyik készülékről feltöltött tesztmentés a másikon visszatölthető. Eltérő helyi állásnál jelenjen meg a választás. A Mégsem és a visszaállítás külön próbában ellenőrzendő. |
| Teljesítmény | Azonos naplózott útvonalon mérd a képkockaidőt és a memóriát séta, tutajozás és egy minijáték alatt. Rögzítsd a mérési időtartamot, a képkockaidő mediánját és p95 értékét, valamint a memóriahasználatot. |

A tesztkészülék csatlakozását az `adb devices -l` mutatja. A hideg indítás előtt az alkalmazást kézzel zárd be kényszerítetten, vagy használd az `adb shell am force-stop hu.crusoe.standalone.fresh` parancsot. A teljesítményadat lekérhető az `adb shell dumpsys gfxinfo hu.crusoe.standalone.fresh framestats` és az `adb shell dumpsys meminfo hu.crusoe.standalone.fresh` parancsokkal.

## Play Console

A 0.9 Android 16-ot (API 36) céloz. A Play Console-ba az AAB kerül. A közös build az eredeti **Új kaland** kulccsal írja alá az APK-t és az AAB-t. Az AAB csak akkor tölthető fel közvetlenül, ha a Play Console-ban regisztrált feltöltési tanúsítvány egyezik az AAB aláírójával. Ha a két tanúsítvány különbözik, az AAB-hoz a Playben regisztrált feltöltési kulcsot kell használni. [Google Play cél-API](https://support.google.com/googleplay/android-developer/answer/11926878) · [Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756)

A már telepített, közvetlenül terjesztett **Új kaland** APK-val a Play által gyártott csomag akkor kompatibilis, ha a Play alkalmazás-aláíró tanúsítványa is egyezik az eredeti APK aláírójával. Első Play-regisztrációnál ehhez az eredeti kulcsot a Play Console titkosított importjával kell átadni. Meglévő Play-bejegyzésnél a két tanúsítvány a Play Console alkalmazásintegritási oldalán ellenőrizhető. [Play App Signing beállítása](https://support.google.com/googleplay/android-developer/answer/9842756)

## Verziónév és verziókód

A kiadás nevét a [verzióbeállítás](../config/android-identity.json) adja meg. A számozott verzióhoz kötőjelekkel PR-számok is kapcsolódhatnak, például `0.10-162-163`. A tesztjelölés a teljes név után kerül, például `0.10-162-163-test1`. Helyben az alapértelmezett jelölés `test1`. A `CRUSOE_BUILD_LABEL` környezeti változóval vagy a Gradle `-PcrusoeBuildLabel=rc1` paraméterével választhatsz másik jelölést. A `play` érték az alapnevet adja utótag nélkül. A [verzióbeállításban](../config/android-identity.json) a `release_version_name` értéke csak a következő Play-kiadás előkészítésekor változik.

A megjelenített név és a frissítési sorrend külön adat. Új Play-csomaghoz a Crusoe alkalmazáshoz korábban használt legmagasabb kódnál nagyobb `versionCode` szükséges. A workflow létrehozza az artifactot. A feltöltés a Play Console-ban történik.

Minden build verziókódja **pontosan eggyel nagyobb az eddig használt legnagyobbnál**: a [verzióbeállítás](../config/android-identity.json) `last_uploaded_version_code` értéke + 1. Ez a Playre feltöltött és a GitHubon kiadott (APK) kódok közül a legnagyobb, hogy a telepített telefonok frissítsenek. Ez helyben és Actionsben azonos szabály, a futásszámtól és az időtől független. **Minden Play-feltöltés után ezt az értéket kézzel a feltöltött kódra kell állítani**, különben a következő build azonos kódot kap. Az alatta lévő kódot a build elutasítja.

Kivételesen explicit kód is megadható `-PcrusoeVersionCode=...` Gradle-paraméterrel vagy `CRUSOE_VERSION_CODE` változóval. A kód legyen nagyobb a telefonra telepített és a Playen már használt legmagasabb kódnál. A Gradle 8 és 2 100 000 000 közötti értéket fogad el.

Egy későbbi Fresh APK független ellenőrzése a 0.7.1-es Fresh kiadáshoz képest:

```bash
python3 scripts/verify_update_apk.py artifacts/update/Crusoe.apk \
  --previous /private/Crusoe-Native-0.7.1-Fresh.apk
```

Ez a tényleges APK aláírását, csomagnevét, adatcsomagját és verzióját ellenőrzi. A telefonos telepítés és az azonos csomagon belüli mentésmegőrzés külön eszköztesztet igényel.

## GitHub Releases

A Native Android update APK sikeres, aláírt buildje a main ágon (a workflow útvonalszűrője szerinti push vagy kézi indítás) és kézzel indított test/rc ági próbán automatikusan közzéteszi a Crusoe.apk fájlt. A fejlesztői push és az N12 ellenőrzés csak artifactot készít. A Play AAB az Actions artifactban marad. A GitHub-kiadás nem indít Play-feltöltést.

1. Írj játékosoknak szóló magyar felsorolást a pontos verzióhoz, például a `native/docs/releases/0.8-test4.md` fájlba. Kézi indításkor a címke ekkor `test4`. Új verzióhoz mindig új címkét használj. Meglévő kiadást a script nem cserél le.
2. A testN és rcN előzetes. Ha nincs pontos fájl a testN-hez, a GitHub generál változáslistát a PR-okból. Az rcN és a teljes verziószámú kiadásokhoz saját leírás kell. A teljes verziószámú GitHub-kiadás csak mainről jelenik meg, például `github` címkével a `0.14.md` alapján.
3. A közzététel külön jobban ellenőrzi az artifactokat és az APK aláírását, verzióját, csomagnevét, SDK-ját és pályaadatait. Szükséges a fenti két aláíró titok és a kiadási job contents: write engedélye.
4. Helyben a megfelelő forráscommiton állva, beállított Android SDK-val futtasd a `python3 native/scripts/publish_release.py /útvonal/Crusoe.apk test4` előnézetet. A `--publish` kapcsoló a GitHub CLI-vel publikál, az aktuális HEAD-re mutat. Csak feltöltött, tiszta forrásból készült csomagot adj ki. Teszteléshez `python3 native/scripts/test_publish_release.py`.

## Helyi, külön telepíthető 3D-próba

Az Android-fordításhoz Node.js 22 és npm is kell. A Gradle a zárolt `art/island/package-lock.json` alapján telepít, majd az APK-ba csomagolja a helyi megjelenítőt. A játék offline használható.

A `native` mappából a `./gradlew -PcrusoeBuildLabel=test5 assembleQa` parancs a `app/build/outputs/apk/qa/app-qa.apk` fájlt készíti. Ez a **Robinson Crusoe – Teszt** (`.qatest`) helyi Android debug aláírással, saját mentésekkel. Csak `testN` címkével, hirdetési SDK nélkül érhető el. Az Új kaland mellé telepíthető. A két telepítés között egy külön mentésmásolattal próbáld ki az importálást. A Fresh frissítéshez továbbra is az eredeti kulcs szükséges.
