# Túlélés – 0.7.0 alap, 2. lépés (#8, #9) javításokkal

## Mi változott a játékban?

- A tarisznya fogyasztható tárgyainál látszik az élelem-, víz- és élethatás, a szükséges eszköz és az ártalmas hatás figyelmeztetése. Hiányzó eszközzel a Fogyasztás gomb inaktív. Az eszköz megmarad, egy tárgy fogy.
- A tűzrakóhely saját Főzés panelje a tarisznyából szűri a tűzhöz kötött ételeket, és ugyanazokat a tápértékeket és figyelmeztetést mutatja. Az elkészítés és az elfogyasztás egy művelet. Mentési hibánál az adag és a három érintett túlélési érték visszaáll.
- A felső állapotsáv legfeljebb 10%-os élet-, víz-, élelem- vagy erőértéknél figyelmeztet. A tárgyfelvétel és más művelet üzenetét nem takarja el.
- Nullára csökkenő életnél a kaland megáll: nincs mozgás, időléptetés, evés, gyűjtés, készítés vagy minijáték-jutalom. A halálképernyőről az utolsó élő mentés, megerősített újrakezdés vagy a főmenü választható. A vadászati sérülés és a mérgező étel ugyanide vezet.
- A tábori hosszú pihenés előtt látszik a nyolcórás időugrás, a várható élelem- és vízfogyás, valamint készlethiány esetén a figyelmeztetés. A rövid pihenés tíz másodperc után 30 életpontot ad, legfeljebb 100-ig. A natív visszaszámlálás alatt a sziget ideje áll. Megszakításkor, az app háttérbe küldésekor és sikertelen mentéskor elmarad a gyógyulás.
- A 2. lépésben a hosszú pihenés, a tarisznyás evés és a tárgyfelvétel tranzakciós lett: mentési hibánál az időugrás, a 04:00-megújulás, az elfogyasztott adag, a túlélési értékek és a térképi tárgy is visszaáll, így újrapróbálva sem duplázódik a hatás. Az előnézet a végrehajtással azonos számításból jön: ételnél a 100-as korláttal számolt eredmény, pihenésnél pontos tizedes érték, új nap és hajnali megújulás jelzése.
- Tűzhöz kötött étel csak lehelyezett tűzrakóhely közelében fogyasztható, a főzéspanellel azonos távolságban; tarisznyában lévő tűzrakóhely nem teljesíti a feltételt. Egy főzés/fogyasztás egy adagot fogyaszt. A fazék elkészítéskor a nyárshoz hasonlóan lehelyeződik. Az ágy, nyárs és fazék interakciója a Pihenés, illetve Főzés panelre irányít; külön hatásuk bizonyíték hiányában nincs.
- Éhezés vagy szomjazás okozta halál mentési hibája esetén az élő checkpoint változatlan marad; újraindításkor az utolsó sikeresen mentett élő állapot töltődik vissza, nem rögzül kitalált halálmentés.

## Az eredetiben ellenőrzött alapok

A helyi eredeti JAR ellenőrzőösszege a `gameplay-requirements.json` állományban található. Az eredeti fájl és visszafejtett kód nincs a nyilvános repóban.

- Az eredeti `data.y` tárgyadat-betöltője és `data.ad.g()` fogyasztási művelete külön élelem-, víz- és életértéket használ. A kivont tárgyadat élelem/víz oszlopában a **-1 „nincs hatás”**, nem egy pont levonása.
- Példák a kivont adatokból: mangó +3 élelem, +15 víz, +8 élet; kókusz +3/+25/+8 és kőeszköz; vörös gomba -50 élet és tűzfeltétel. A natív motor a tárgyadat életmódosítóját egyszer alkalmazza. Az eredeti fogyasztási kód minden eszközfüggő ága és esetleges többszörös mellékhatása még nincs teljesen egyeztetve.
- Az eredeti tárgyadat fogyasztási feltételként 16 tárgynál hivatkozik a tűzrakóhelyre (16). A nyársra (82) és a fazékra (87) ebben az oszlopban nincs hivatkozás. A panel szűrése a natív adatcsomag ugyanezen feltételoszlopát olvassa. A nyárs és a fazék esetleges további szerepéhez az eredeti használati ágakat még ellenőrizni kell.
- Az eredeti `data.ad.b()` és a sérülést kezelő `b(int)` nulla életnél a halálállapotra vált; a natív motorban eddig nem volt működő halálállapot.
- Az eredeti HUD (`data.aa`) a legfeljebb 10%-os főértékeket kiemeli. A natív változat ehhez szöveges, magyar figyelmeztetést ad.

### Tábori pihenés és ágyak

- A helyi eredeti JAR-ban a zászló (17), a sátor (9) és a kunyhó (10) közös interakciós ágat használ (`data.a.c(int)`, 18–59). A pihenés menü első ága pihenőállapotot indít, a második mentési menübe lép (`data.a.m()`, 51–132).
- A rövid pihenés időzítője 10 000 ms átlépésekor 30 pontot tesz hozzá az élethez (`data.ad.d()`, 0–33). Az életet módosító rutin 100%-nál korlátoz (`data.ad.b(int)`, 0–61). Az eredeti állapot megszakításának egyik ágában időarányos gyógyulás szerepel (`data.d.a()`, 2538–2586). A natív Mégsem művelet a visszaszámlálás befejezéséig megszakítható és elveti az eredményt.
- Az egy- és kétszemélyes ágy receptje a sátorhoz, illetve a kunyhóhoz kötött (15 és 85). A megvizsgált tábori és rövid pihenési ágakban nincs ágyfeltétel. Az ágyak esetleges hatása a morálra vagy a hosszabb alvásra, valamint az eredeti kimerülés időfüggő szabálya további ellenőrzést igényel.

## Mentés és visszatöltés

Az `island-v1.save` formátuma és neve változatlan. Nulla életből a halálállapot új mező nélkül visszaállítható. A korábbi 0.3.1-es és 0.5.0-s natív mentések továbbra is a meglévő tesztbemenetek.

Új helyi fájl az **`island-checkpoint-v1.save`**. Élő játékos mentésekor először ez, utána a fő mentés készül el, fájlonként a korábbi atomikus írással. Halott állapot mentése csak a fő fájlt írja, az élő mentést nem. Régi élő mentés folytatásakor azonnal elkészül az élő másolat is. A fő fájl a halált megőrzi, így az app újraindítása önmagában nem támaszt fel.

A visszatöltés külön játékállapotban ellenőrzi a másolatot, az élő állapotot a fő fájlba menti, majd vált át rá. Sérült vagy halott másolatnál a jelenlegi állapotot nem cseréli le. Új kaland csak megerősítés után írja felül mindkét mentést; így egy régi kaland élő másolata nem kerül át az új játékba. Az élő másolat betöltése tudatos visszalépés a mentés időpontjához, az azóta végzett műveletek elvesznek.

Az N12 napi 04:00-s, **36 természetes tárgykódot / 1 024 lelőhelyet** érintő frissítése változatlan. Halott mentés betöltése nem indít kőhiányos mentésmentő visszatöltést.

## Tudatosan még egyszerűsített

Ez **nem a teljes eredeti túlélési rendszer**. A natív világóra sebessége, az éhezés/szomjazás fokozatos élethatása és az extra erősáv korábbi modellje megmaradt. Az eredeti teljes időfüggő fogyás, betegség/morál, tarisznyasúly és alvásképlet további N04/N05/N02 munka. A nyolcórás pihenés, -8 élelem, -12 víz és teljes erő a jelenlegi natív modell, nem újonnan igazolt eredeti képlet. Ugyanígy bizonyíték nélkül nyitva marad az ágyak, a nyárs és a fazék esetleges eredeti hatása, valamint a sátor és kunyhó közötti különbség: ezekhez az eredeti JAR használati ágait kell ellenőrizni, a tárgyadat fel nem használt oszlopaihoz nem rendelünk morált vagy súlyt.

Az élő mentéshez visszalépés a natív változat játékossegítő funkciója; az eredeti halál utáni teljes mentéspolitikával való egyezését nem állítjuk. A két mentés fájlonként atomikus, nem közös tranzakció. A teljes N10 mentési és folyamatkilövési vizsgálat még hátra van.

## Ellenőrzés

`bash scripts/test_engine.sh` a 2. lépés után: 61 erőforráspróba, 1172 motorellenőrzés és 30 túlélési próba, mind zöld helyben (JDK 21). A túlélési próbák az eredeti ételadat, eszközmegőrzés, mérgezés, nulla élet, clampelt előnézet, figyelmeztetési küszöbök és fogyási ütemek mellett a pihenés/főzés/evés/felvétel mentési hibájának visszaállítását is ellenőrzik. Az Android-tesztek száma 62; ezek a hibrid munkarend szerint GitHub Actionsben futnak, helyben nem.

Az Android/Skia vizsgálatokban tényleges tarisznya- és fogyasztásgomb, mérgezés után bezáruló menük, két felbontású halálképernyő, app-újralétrehozás utáni halál, érintéses élőmentés-visszatöltés, pihenés megerősítése/megszakítása, sérült másolat, megszakított és megerősített újrakezdés, valamint halálos vadászati kudarc szerepel. Fizikai telefonon ezeket még ellenőrizni kell.

### 0.8-test4 – új natív alvásszabályok

A rövid pihenés marad 10 másodperc és +30 élet. A hosszú pihenés zászlónál 5 perc és 8 játékóra. Sátorban 5 perc és +70 élet, kunyhóban 3 perc és teljes élet. Az elérhető, lerakott ágy 2 percre csökkenti a várakozást és teljes életet ad. Sátorban és kunyhóban a következő 06:00 az ébredés, zászlónál marad a nyolc óra. Az erő 100, a költség minden esetben 8 élelem és 12 víz. A 04:00-s megújulást a világóra végzi. Ezek új játékszabályok, a JAR-ra vonatkozó korábbi megfigyeléseket nem módosítják.

A helyi night-rest beállítás az aktív mentés SHA-256 lenyomatát, a tábor mezőjét és a befejezés idejét tárolja. A CSV és CSB formátum változatlan. A visszaszámlálás készülékhez kötött, a Drive csak a mentett játékállást viszi át. Megszakításkor nincs jóváírás. Mentési hibánál az időugrás is visszaáll, a befejezés újrapróbálható. [Opció teszthirdetéssel](../docs/ADMOB.md)
