# Google Drive felhőmentés

A Beállítások → Google Drive · Felhőmentés menü külön működik az Android fájlválasztójától. A Google-fiókot a játékos erősíti meg. Az alkalmazás a TrainPilot GoogleSyncRepository és GoogleSyncTransport mintája alapján Google Identity engedélyezést és Drive v3 appDataFolder tárhelyet használ. A Google-hozzáférési tokent csak memóriában kezeli.

## Google Cloud és Play

1. A Crusoe Google Cloud-projektjében engedélyezd a Google Drive API-t. A Google Auth Platformon állítsd be az alkalmazás nevét, támogatási címét, adatvédelmi oldalát és a tesztelőket.
2. A kért jogosultságok az `openid`, a `https://www.googleapis.com/auth/userinfo.email` és a `https://www.googleapis.com/auth/drive.appdata`. Nincs szükség a teljes Drive elérésére.
3. Az Android OAuth-kliens csomagneve `hu.crusoe.standalone.fresh`. A Playből telepített példányhoz a Play Console alkalmazásaláíró tanúsítványának SHA-1 értékét használd. A közvetlen APK-hoz az APK aláíró tanúsítványa, a QA csomaghoz pedig külön `hu.crusoe.standalone.fresh.qatest` kliens és a QA-tanúsítvány kell. A TrainPilot azonosítóit ne másold át. A klienshez nem kell titkot beépíteni.
4. Frissítsd a publikált tájékoztatót és a Play adatbiztonsági nyilatkozatát. Ellenőrizd a hozzájárulási képernyőt és az esetleges Google-ellenőrzési követelményeket.

## Mentési szabályok és próba

- Az első engedélyezéskor és a sikeres helyi játékmentések után az Android JobScheduler hálózat mellett tölti fel a játékállást és az élő ellenőrzőpontot. A háttérfeladat összevonja a sűrű mentéseket. A normál ütemezés legalább egy percet vár, az Android tovább halaszthatja. A várakozó feladat újraindítás után a következő játékmentéskor jön létre ismét.
- Minden összekapcsolás külön másolatot kap. A telepítés csak a saját aktív példányát frissíti. A másik készülékről származó mentést a játékos dátum alapján választhatja ki. A játék ellenőrzi a fájlt és megerősítést kér a helyi állás cseréjéhez. Nincs automatikus letöltés vagy összeolvasztás.
- A leválasztás leállítja a további ütemezést, törli a helyi fiókadatokat és megőrzi a másolatokat. A már elküldött kérés befejeződhet. A Google-engedély külön vonható vissza a Google-fiókban.
- Két telefonon próbáld ki az első és az ismételt feltöltést, a második készülékes visszaállítást és annak megszakítását. Ellenőrizd a hálózat nélküli játékot, az újracsatlakozást, a visszavont engedélyt, a fiókváltást, a leválasztást és a kézi fájlmentést.
