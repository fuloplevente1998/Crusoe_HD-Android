# Opcionális ébredés jutalmazott reklámmal

A normál build offline, az AdMob és az UMP SDK-t sem tartalmazza. A 0.8-test4 próbához az aláíró környezetben a native könyvtárból futtasd a következőt.

```sh
./gradlew -PcrusoeBuildLabel=test4 -PcrusoeDemoAds=true assembleRelease
```

Ez a változat kizárólag a Google Android-mintaazonosítóit használja. A testN utótagú offline és mintaazonosítós tesztverziókban a hosszú pihenés a „Pihenés átugrása (teszt)” gombbal azonnal befejezhető, várakozás nélkül. A stabil 0.9 és az rcN változat nem kínál tesztátugrást. Éles hirdetési egységekkel készülő változatban a `RestAds.freeSkip()`-nek `false`-t kell visszaadnia, és akkor a hirdetés csak gombnyomásra indul, az alvás önállóan lejár. A Google UMP ellenőrzi a hozzájárulást. Sikertelen ellenőrzésnél, hálózat hiányában és bezárt videónál a számláló megy tovább. Az időzítést csak a jutalom visszahívása rövidítheti le. Az adatvédelmi lehetőségek a Beállításokból érhetők el. A tesztazonosítókkal az UMP űrlap elérhetősége készüléken ellenőrizendő.

## Tulajdonosi teendők

1. [AdMob](https://admob.google.com/) → Alkalmazások → Alkalmazás hozzáadása → Android. A csomag hu.crusoe.standalone.fresh. Ha még nincs nyilvános áruházi oldal, vedd fel nem közzétett alkalmazásként és később kapcsold a Play-adatlaphoz.
2. Hirdetési egységek → Jutalmazott (Rewarded). Név „Éjszakai alvás”, jutalom 1 × „Alvás befejezése”. A fejlesztéshez az appazonosító (~) és az egységazonosító (/) kell. Fiókjelszót és aláírókulcsot ne adj át.
3. Adatvédelem és üzenetek → Európai szabályozások. Állítsd be és tedd közzé a hozzájárulási üzenetet az apphoz, a nyilvános adatvédelmi tájékoztatóval. Ellenőrizd a célközönséget és az érintett országok követelményeit.
4. A fejlesztői webhely gyökerébe kerüljön az AdMob által adott app-ads.txt sor. A Play-adatlap fejlesztői webhelye ugyanarra a domainre mutasson. Ellenőrizd az alkalmazás összekapcsolását és jóváhagyását az AdMobban.
5. Play Console előtt frissítsd a hirdetésekre, hirdetésazonosítóra és adatbiztonságra vonatkozó nyilatkozatokat, a célközönséget és az adatkezelési tájékoztatót. Az offline változat korábbi leírása erre az SDK-s változatra nem érvényes.

## Készülékpróba és élesítés

- Tölts be test3 mentést, ellenőrizd a sátort, kunyhót és közeli ágyat. Zárd be és indítsd újra az appot az alvás alatt, majd a határidő után is.
- Próbáld ki az offline várakozást, felébredést, reklámmegszakítást, sikeres jutalmat, visszalépést és hozzájárulás-módosítást. Teszthez kizárólag mintahirdetést vagy regisztrált teszteszközt használj.
- Éles hirdetésekhez külön konfiguráció szükséges. A mintaazonosítót ne cseréld le a demóban. A saját appazonosítóval és tesztegységgel is ellenőrizd az UMP-t, mielőtt bevételszerzést kapcsolsz be.

[Android beállítás](https://developers.google.com/admob/android/quick-start) · [Jutalmazott hirdetés](https://developers.google.com/admob/android/rewarded) · [UMP](https://developers.google.com/admob/android/privacy) · [Tesztelés](https://developers.google.com/admob/android/test-ads)
