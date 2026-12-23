# Opcionális jutalmazott hirdetések

A normál build offline, az AdMob és az UMP SDK-t sem tartalmazza. A 0.13-test127 mintahirdetéses próbához a native könyvtárból futtasd a következőt.

```sh
./gradlew -PcrusoeBuildLabel=test127 -PcrusoeDemoAds=true assembleQa
```

Ez a változat a Google Android-mintaazonosítóit és külön QA csomagazonosítót használ. A Beállítások QA pontjaiban kipróbálható a halál, az utolsó fogás előtt álló horgászbot és a kiadási mentési rend. A mintahirdetéses QA az alvás átugrását, a tarisznya megtartását, a gyűjtés és halcsapda hozamának duplázását, illetve a minijáték jutalmának növelését támogatja.

A hirdetés a játékos gombnyomására indul. A Google UMP ellenőrzi a hozzájárulást. Hálózati hiba vagy jutalom nélküli bezárás után a hosszú pihenés órája tovább jár, a többi művelet a rendes játékszabályok szerint folytatódik. Jutalom a sikeres SDK-visszahívás és a hirdetés bezárása után írható jóvá. Az adatvédelmi lehetőségek a Beállításokból érhetők el. Az UMP űrlap elérhetősége készüléken ellenőrizendő.

## Tulajdonosi teendők

1. [AdMob](https://admob.google.com/) → Alkalmazások → Alkalmazás hozzáadása → Android. A csomag hu.crusoe.standalone.fresh. Ha még nincs nyilvános áruházi oldal, vedd fel nem közzétett alkalmazásként és később kapcsold a Play-adatlaphoz.
2. Hirdetési egységek → Jutalmazott (Rewarded). Név „Éjszakai alvás”, jutalom 1 × „Alvás befejezése”. A fejlesztéshez az appazonosító (~) és az egységazonosító (/) kell. Fiókjelszót és aláírókulcsot ne adj át.
3. Adatvédelem és üzenetek → Európai szabályozások. Állítsd be és tedd közzé a hozzájárulási üzenetet az apphoz, a nyilvános adatvédelmi tájékoztatóval. Ellenőrizd a célközönséget és az érintett országok követelményeit.
4. A fejlesztői webhely gyökerébe kerüljön az AdMob által adott app-ads.txt sor. A Play-adatlap fejlesztői webhelye ugyanarra a domainre mutasson. Ellenőrizd az alkalmazás összekapcsolását és jóváhagyását az AdMobban.
5. Play Console előtt frissítsd a hirdetésekre, hirdetésazonosítóra és adatbiztonságra vonatkozó nyilatkozatokat, a célközönséget és az adatkezelési tájékoztatót. Az offline változat korábbi leírása erre az SDK-s változatra nem érvényes.

## Készülékpróba és élesítés

- Importálj 0.13-as mentést és kapcsold be a QA kiadási mentési rendet. Ellenőrizd a sátrat, a kunyhót és a közeli ágyat, a kilépést alvás előtt és az ébredés után, illetve a halál utáni újraindítást.
- Próbáld ki az utolsó fogást a horgászbottal, a gyűjtés és a halcsapda duplázását, majd egy minijátékjutalom növelését két egymást követő hirdetéssel.
- Próbáld ki az offline várakozást, felébredést, reklámmegszakítást, sikeres jutalmat, visszalépést és hozzájárulás-módosítást. Teszthez kizárólag mintahirdetést vagy regisztrált teszteszközt használj.
- Éles hirdetésekhez külön konfiguráció szükséges. A mintaazonosítót ne cseréld le a demóban. A saját appazonosítóval és tesztegységgel is ellenőrizd az UMP-t, mielőtt bevételszerzést kapcsolsz be.

[Android beállítás](https://developers.google.com/admob/android/quick-start) · [Jutalmazott hirdetés](https://developers.google.com/admob/android/rewarded) · [UMP](https://developers.google.com/admob/android/privacy) · [Tesztelés](https://developers.google.com/admob/android/test-ads)
