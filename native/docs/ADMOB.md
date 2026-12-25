# Opcionális jutalmazott hirdetések

A normál build offline, az AdMob és az UMP SDK-t sem tartalmazza. A 0.13-test127 mintahirdetéses próbához a native könyvtárból futtasd a következőt.

```sh
./gradlew -PcrusoeBuildLabel=test127 -PcrusoeDemoAds=true assembleQa
```

Ez a változat a Google Android-mintaazonosítóit és külön QA csomagazonosítót használ. A Beállítások QA pontjaiban kipróbálható a halál, az utolsó fogás előtt álló horgászbot és a kiadási mentési rend. A mintahirdetéses QA az alvás átugrását, a tarisznya megtartását, a gyűjtés és halcsapda hozamának duplázását, illetve a minijáték jutalmának növelését támogatja.

A hirdetés a játékos gombnyomására indul. A Google UMP ellenőrzi a hozzájárulást. Hálózati hiba vagy jutalom nélküli bezárás után a hosszú pihenés órája tovább jár, a többi művelet a rendes játékszabályok szerint folytatódik. Jutalom a sikeres SDK-visszahívás és a hirdetés bezárása után írható jóvá. Az adatvédelmi lehetőségek a Beállításokból érhetők el. Az UMP űrlap elérhetősége készüléken ellenőrizendő.

## Éles build GitHub Actionsben

A kézi workflow-indításnál az `admob_app_id` a `hu.crusoe.standalone.fresh` Android-app AdMob-azonosítója, az `admob_rewarded_unit_id` pedig az ehhez tartozó Jutalmazott egység azonosítója. Egy egységet használ az összes bekötött játékon belüli hely.

A **Native Android update APK** workflow a szokásos aláírású `testN` és `rcN` APK-ba és AAB-ba alapból Google-mintahirdetést épít. Így a meglévő játék frissíthető, és ugyanazzal a mentéssel lehet tesztelni a jutalmat. A `play` buildben a mintahirdetés tiltott. A `live_rewarded_ads` kapcsoló éles hirdetést kér, és hibás, hiányzó vagy Google-mintaazonosítóval megszakítja a buildet. A `play` build a kapcsoló nélkül offline.

Helyi release buildnél a mintahirdetés kapcsolója `-PcrusoeSampleReleaseAds=true`. Éles buildnél a környezeti változók neve `CRUSOE_ADMOB_APP_ID` és `CRUSOE_ADMOB_REWARDED_UNIT_ID`, a kapcsoló `-PcrusoeLiveAds=true`.

A kézzel indított `github` címke a teljes verziószámot használja, és a mintahirdetéses, szokásos aláírású kiadást teszi közzé a mainről.

A saját, éles AdMob-azonosítókat a `native-v0.13-test131` kiadás `Crusoe.apk` fájlja tartalmazza (a test128 és a test130 is ugyanezeket). A test134 óta minden kiadásban a Google mintaazonosítói vannak. Az éleseket a nyilvános áruházi oldal és az AdMob-jóváhagyás után használd.

## Tulajdonosi teendők

1. [AdMob](https://admob.google.com/) → Alkalmazások → Alkalmazás hozzáadása → Android. A csomag hu.crusoe.standalone.fresh. Ha még nincs nyilvános áruházi oldal, vedd fel nem közzétett alkalmazásként és később kapcsold a Play-adatlaphoz.
2. Hirdetési egységek → Jutalmazott (Rewarded). Név „Crusoe – Jutalmazott műveletek”, alapjutalom 1 × „Játékon belüli jutalom”. A tényleges jutalmat a játék az adott művelethez rendeli.
3. Adatvédelem és üzenetek → Európai szabályozások. Állítsd be és tedd közzé a hozzájárulási üzenetet az apphoz, a nyilvános adatvédelmi tájékoztatóval. Ellenőrizd a célközönséget és az érintett országok követelményeit.
4. A fejlesztői webhely gyökerébe kerüljön az AdMob által adott app-ads.txt sor. A Play-adatlap fejlesztői webhelye ugyanarra a domainre mutasson. Ellenőrizd az alkalmazás összekapcsolását és jóváhagyását az AdMobban.
5. Play Console előtt frissítsd a hirdetésekre, hirdetésazonosítóra és adatbiztonságra vonatkozó nyilatkozatokat, a célközönséget és az adatkezelési tájékoztatót. Az offline változat korábbi leírása erre az SDK-s változatra nem érvényes.

## Készülékpróba és élesítés

- Importálj 0.13-as mentést és kapcsold be a QA kiadási mentési rendet. Ellenőrizd a sátrat, a kunyhót és a közeli ágyat, a kilépést alvás előtt és az ébredés után, illetve a halál utáni újraindítást.
- Próbáld ki az utolsó fogást a horgászbottal, a gyűjtés és a halcsapda duplázását, majd egy minijátékjutalom növelését két egymást követő hirdetéssel.
- Próbáld ki az offline várakozást, felébredést, reklámmegszakítást, sikeres jutalmat, visszalépést és hozzájárulás-módosítást. Teszthez kizárólag mintahirdetést vagy regisztrált teszteszközt használj.
- A saját egységgel készített első APK-t az AdMobban regisztrált tesztkészüléken próbáld. Ellenőrizd az UMP választást és módosítását, az offline működést és a jutalmak egyszeri jóváírását.

[Android beállítás](https://developers.google.com/admob/android/quick-start) · [Jutalmazott hirdetés](https://developers.google.com/admob/android/rewarded) · [UMP](https://developers.google.com/admob/android/privacy) · [Tesztelés](https://developers.google.com/admob/android/test-ads)
