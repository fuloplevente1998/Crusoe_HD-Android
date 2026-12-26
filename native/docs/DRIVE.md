# Google Drive felhőmentés

A Beállítások → Google Drive · Felhőmentés menü külön működik az Android fájlválasztójától. A Google-fiókot a játékos erősíti meg. Az alkalmazás a TrainPilot GoogleSyncRepository és GoogleSyncTransport mintája alapján Google Identity engedélyezést és Drive v3 appDataFolder tárhelyet használ. A Google-hozzáférési tokent csak memóriában kezeli.

## Google Cloud és Play

1. A Crusoe Google Cloud-projektjében engedélyezd a Google Drive API-t. A Google Auth Platformon állítsd be az alkalmazás nevét, támogatási címét, adatvédelmi oldalát és a tesztelőket.
2. A kért jogosultságok az `openid`, a `https://www.googleapis.com/auth/userinfo.email` és a `https://www.googleapis.com/auth/drive.appdata`. Nincs szükség a teljes Drive elérésére.
3. Az Android OAuth-kliens csomagneve `hu.crusoe.standalone.fresh`. A Playből telepített példányhoz a Play Console alkalmazásaláíró tanúsítványának SHA-1 értékét használd. A közvetlen APK-hoz az APK aláíró tanúsítványa, a QA csomaghoz pedig külön `hu.crusoe.standalone.fresh.qatest` kliens és a QA-tanúsítvány kell. A TrainPilot azonosítóit ne másold át. A klienshez nem kell titkot beépíteni.
4. Frissítsd a publikált tájékoztatót és a Play adatbiztonsági nyilatkozatát. Ellenőrizd a hozzájárulási képernyőt és az esetleges Google-ellenőrzési követelményeket.

## Ha a bejelentkezés nem sikerül

A játék minden kísérlet végén ablakban mondja meg az eredményt: hova és mikor töltötte fel a mentést, vagy mi volt a baj. Az első engedélyezés és a „Feltöltés most” a játékos előtt fut le. Ha közben az Android bezárta a játékot, a válasz az újraindult játékhoz érkezik (`step` a `drive-backup` beállításokban).

| Üzenet | Teendő |
| --- | --- |
| A bejelentkezés félbeszakadt (16-os kód vagy kód nélkül), rögtön a fiók kiválasztása után; vagy 10-es kód | A Google Cloud-projektben hiányzik vagy eltér az Android OAuth-kliens. Csomagnév: `hu.crusoe.standalone.fresh`. A GitHubról telepített APK SHA-1 értéke `EB:01:2C:B1:02:47:84:40:66:68:C3:72:7D:DD:AD:FC:21:A3:11:89`. A Playből telepítetthez **külön** kliens kell a Play Console → Alkalmazásaláírás oldalon látható SHA-1 értékkel. Tesztállapotú projektnél a fiókot a tesztelők közé is fel kell venni. |
| Ugyanez a **teszt** alkalmazásban („Crusoe TESZT”) | Saját Android-kliens kell neki: csomagnév `hu.crusoe.standalone.fresh.test`, SHA-1 `EB:01:2C:B1:02:47:84:40:66:68:C3:72:7D:DD:AD:FC:21:A3:11:89`. |
| 403, „nincs bekapcsolva a Google Drive API” | Google Cloud → API-k → Google Drive API → Engedélyezés. |
| „Nem kapott engedélyt a Drive-hoz” | A Google ablakában a Drive melletti négyzet üresen maradt. |

## Mentési szabályok és próba

- Az első engedélyezéskor és a sikeres helyi játékmentések után az Android JobScheduler hálózat mellett tölti fel a játékállást és az élő ellenőrzőpontot. A háttérfeladat összevonja a sűrű mentéseket. A normál ütemezés legalább egy percet vár, az Android tovább halaszthatja. A várakozó feladat újraindítás után a következő játékmentéskor jön létre ismét.
- Minden összekapcsolás külön másolatot kap. A telepítés csak a saját aktív példányát frissíti. A másik készülékről származó mentést a játékos dátum alapján választhatja ki. A játék ellenőrzi a fájlt és megerősítést kér a helyi állás cseréjéhez. Nincs automatikus letöltés vagy összeolvasztás.
- A leválasztás leállítja a további ütemezést, törli a helyi fiókadatokat és megőrzi a másolatokat. A már elküldött kérés befejeződhet. A Google-engedély külön vonható vissza a Google-fiókban.
- Két telefonon próbáld ki az első és az ismételt feltöltést, a második készülékes visszaállítást és annak megszakítását. Ellenőrizd a hálózat nélküli játékot, az újracsatlakozást, a visszavont engedélyt, a fiókváltást, a leválasztást és a kézi fájlmentést.
