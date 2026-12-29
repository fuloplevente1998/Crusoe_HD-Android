# A Crusoe saját ablakai

A felület pergamen és bőr: krémszínű lapok, varrott bőrkeret, krém közepű kerek gombok kivágott ikonokkal. A felhasználó Muse-mockupjai alapján, „C” gombváltozattal jóváhagyva. A színek egy helyen vannak (`Paper.java`), a rajzolt anyagok az `art/hud/*.webp` fájlok (`HudArt.java`; a `native/scripts/build_hud_art.py` készíti az eredeti képekből, az eredetik nincsenek a repóban). A kivágott ikonlapokat a `native/scripts/cut_icon_sheets.py` állítja elő. A [régi, sötétzöld látványterv](crusoe-panels-mockup.png) már csak előzmény.

## Világos és sötét

Ugyanaz a rajz sötétítve, krém felirattal (`Paper.night`, `HudArt.tint`). **Beállítások → Játék → Felület:** Napszak (alap: a játékbeli éjszakában sötét), Világos, Sötét. A választás a `game-settings` `hudLook` kulcsa (0/1/2), nem a mentésé. Új felületi szín a `Paper` mezőiből jöjjön, a régi világos szövegszíneket `Paper.ink` fordítja a lap tintájára.

## Ablakok és visszajelzések

- **Recept- és tárgyrészletek.** A rövid adatlap a tartalomhoz igazodik, így a Nyárs feltételei és az Elkészítés gomb egyben látszanak. A gombok külön helyet kapnak az adatlap alján. Hosszabb receptnél a feltételek görgethetők, és a műveletgomb a helyén marad.
- **Készítés, Tarisznya, Napló és részleteik.** Az alsó panel fölött látható a sziget. A panel teljes magassága a rendelkezésre álló helyhez igazodik. A hosszú lista a címsor alatt görgethető. A Készítés és a Tarisznya tömör tárgykártyái a rendelkezésre álló szélességtől és betűmérettől függően kettő–hat oszlopba rendeződnek. Normál betűmérettel 320 és 360 dp szélességen négy, 450 dp-n hat oszlop fér el. Az oszlopszám a nyitott panel átméretezésekor is frissül. A bezárás vagy az Android vissza művelete a korábbi panelhez, majd a játékhoz tér vissza.
- **Visszajelzések.** Az alsó panelek fejlécében a főmenü iránytűje látható. A viselt tárgyat és az elkészíthető darabszámot sarokjelvény mutatja. Az állapot szövegesen is olvasható. A Napló napi feladatainál a keskeny sáv a számláló arányát mutatja, teljesítéskor aranyszínű.
- **Beállítások.** Teljes képernyős lap három füllel (`SettingsPanel.java`). A lap háttere a kijelzőkivágás alá is ér, a gombjai nem. Az utoljára használt fül nyílik meg egy mentési vagy Drive-lépés után. A tesztcsomagban negyedik, **Teszt** fül is van, a kiadott játékban nincs.
- **Szünet és megerősítések.** Középen nyíló kártyák. A mentéscsere mindkét változat idejét megmutatja, és külön gombot ad a megengedett műveletekhez.
- **Szövegdoboz és folyamatjelzés.** A rövid üzenet a játék saját szövegdobozában jelenik meg. A mentés ellenőrzése és visszaállítása közben ugyanehhez a felülethez tartozó folyamatpanel blokkolja az új műveleteket.
- **Műveletgombok.** A játéktér alján különálló, rövid feliratú gombok jelennek meg az elérhető műveletekhez. A gombok között látható a pálya.

## A játék közben

- **Kitűzött recept** (`PinnedRecipe`, `CardPin`): a receptkártya gombostűje egy receptet tesz a játékképernyőre, az állapotpanel alá, a meglévő és a szükséges mennyiséggel; koppintásra a Készítés nyílik. A `game-settings` `pinnedRecipe` kulcsa, nem a mentésé.
- **Gyors evés** (`HudExtras`): 35 alatti ételnél vagy víznél kerek gomb jelenik meg; a Tarisznya fejlécében mindig ott van. Egy darabot fogyaszt abból, ami most a legtöbbet ad (`BagGroups.bestMeal`), ártalmas ételt nem.
- **Darabszám:** a − / + / Max gombokkal az alapanyagok és a főzendő étel „Nálad / szükséges” sora is a választott darabhoz igazodik (`InventoryPanels.need`).
- **Névadás** (`CampPanel`): az „Eredmények és társak” lapon a papagájé, a karám ablakában a kecskéké. A beviteli mező a játék saját papírlapján áll, a billentyűzet kész gombja is ment.
- **Mese** (`CampPanel`): este a tűz mellett naponta egyszer megjelenő gomb és ablak.
- **Második hullám** (`NovaPanel`): kötélhíd terve a hozzávalókkal, a 2D nézet földalatti tava, kísérletezés a Főzés ablakban, a felfedezett ételek a „Mit hol találok?” lapon. A Naplóban a második kincsestérkép saját képet kap (`FindPanel`), a veteményes ablakában trágyázni is lehet (`HomesteadPanel`).
- **Fáklya a tarisznyában:** az adatlapján „Meggyújtom” gomb; amíg egy másikban egy óránál több van, a gomb nem él, és az ablak megmondja, miért.
- **Tarisznya csoportjai:** Mind, Étel, Eszköz, Alapanyag, Ruha (`BagGroups`); nem mentődik.
- **Készítés:** „Mind” és „Elkészíthető” fül, mindkettőn a darabszámmal.

- A tarisznya a hordott készletet jelzi Crusoe hátán. Lapos 0–7 tárgynál, félig telt 8–23 között, tömött 24-től. A készletpanel továbbra is ugyanazzal a gombbal nyílik.
- A kar peremén az iránynyilat két nyílhegy váltja fel, amíg Crusoe fut.
- A mentett 3D nézet indításakor és egy elveszett 3D-kép betöltése közben a főmenü festménye jelenik meg. Ha 2D-ből a 3D gombra koppintasz, addig a térképen folytathatod.

## Nagy térkép

Mind a négy területnek festett térképe van (`MapArt`, `art/map/*.webp`, a felhasználó Muse-képeiből); 2D és 3D nézetben ugyanaz. A kép a terület mezőit széltől szélig fedi, ezért a jelölők és a koppintás a játék koordinátáival egyeznek. Apálykor az öböl gázlója homokként látszik. A kis térkép ugyanebből a képből mutatja a környéket, bőr–réz gyűrűben. A 2D világ talaja továbbra is a `MapImages` színeiből készül: ha egy terület terepe változik, a festett térképét is újra kell készíteni.

Két ujjal négyszeresig nagyítható, egy ujjal mozgatható (`MapPan`). A jelek és a nevek mérete nem változik, a rácsszámok az ablak szélén maradnak. Úticélt csak az a koppintás ad, amelyik nem mozdult el. Térképpel a tarisznyában a saját sátor, kunyhó, menedék, láda és esővízgyűjtő is jelet kap. Nagyítva az „Egész térkép” gomb állítja vissza; a térkép újranyitása mindig az egészet mutatja. Nem mentődik.

## Kezdőlap és Beállítások

![Balról: kezdőlap mentett kalanddal, első indítás, Beállítások: Játék, Látvány, Mentés](title-settings.jpg)

- **Kezdőlap** (`TitleScreen.java`): ha van mentés, a „Folytatás” a fő gomb. Fölötte a mentett nap, óra, hely, a négy állapotsáv és a mentés ideje áll (`SaveSummary.java`). A kártya csak olvassa a mentést. Első indításkor az „Új kaland” a fő gomb, a „Van már mentésem” a Mentés fülre visz.
- **Játék:** hang, rezgés, nyelv, irányítás, 3D kamera. A Hang sorából nyílik a **Hangerő** panel (zene, környezet, hatások). **Látvány:** a három grafikai fokozat ugyanarról a partszakaszról készült képpel. **Mentés:** a mentett kaland, a Google Drive és a mentésfájl.
- Fekvő nézetben a kezdőlap gombjai balra kerülnek, a Beállítások fülei a kártyák mellé.

## Teljes képernyő

- A játék állóban és fekvőben is teljes képernyős (`FullScreen.java`). Az állapotsáv és a navigációs sáv rejtve van, a szélről behúzva néhány másodpercre látszik.
- A világ, a kezdőlap és az ablakok háttere a kamerakivágás mögé is ér. A gombok, az állapotpanel és az ablakok kártyái elkerülik a kivágást, fekvő módban a kijelző lekerekített sarkát is.
- Új felület a biztonságos margót a `FullScreen.safe` hívásból vegye.

## Helyválasztás lerakáskor

![Balra a 2D, jobbra a 3D nézet: sárga a szabad, fehér a kiválasztott mező](placement.jpg)

A „Lerakás”, a „Felállítás” és az építmények „Elkészítés” gombja bezárja a panelt, és a Crusoe melletti szabad, száraz mezők világítani kezdenek. A koppintással kijelölt mező fölött lebeg a tárgy. Koppintás nélkül az a mező a kiválasztott, amelyik felé Crusoe néz. Séta közben a választék követi.

- **Ide teszem:** a tárgy a kijelölt mezőre kerül, a játék ekkor ment. Sikertelen mentésnél minden marad a tarisznyában, a választás nyitva marad.
- **Mégsem** vagy a vissza gomb: semmi nem változik.
- A választás magától lezárul, ha Crusoe vízre száll, meghal, átkel egy másik szigetre, vagy a tárgy elfogy.

A szabad mezőket a játékmotor adja (`GameEngine.buildingSites()`), a lerakás feltételei nem változtak. A választás állapota (`Placement.java`) nem kerül a mentésbe.

Egy tárgynál minden művelethez egy gomb tartozik (`CampActions.java`). A mozgatható tábori tárgyakat a „Felvétel” gomb teszi vissza a tarisznyába. A nyárs és az edény mellett a „Főzés” is megjelenik, ha van elérhető tűz.

## Fejlesztési szabály

A játék saját ablakai, megerősítései, szövegdobozai és állapotjelzései a közös `GamePanels` felületre épülnek. A játékon belül az `AlertDialog`, a rendszerstílusú párbeszédablak és a rendszer-`Toast` helyett a játék saját elemeit használjuk. Az Android dokumentumválasztója kezeli a tárhely- és Google Drive-fájlok kiválasztását. A megerősítések és a szinkron állapotjelzései a játékban jelennek meg.

A térkép, a minijátékok és a főmenü saját játékfelületek. A minijáték a világ képén fut: felül egy lapka mondja, hogy áll, jobb felül a **Vissza**, jobb lent egyetlen kerek gomb van, az eredményt középen nyíló kártya mutatja (`FieldView.java`). Az a nyomás, amelyik a kört befejezte, nem zárhatja be a kártyát. A panel mérete nem változtat a recepteken, a játékidőn vagy a mentés formátumán.

## Kétkezes irányítás

- Alapértelmezett. A `ThumbControls.java` rajzolja és kezeli, a műveletek listája és feltételei a klasszikus gombokéval közösek (`GameView.updateWorldActions`).
- A nagy gomb sugara 56, a kisebbeké 38 egység. A nevük alattuk, sötétzöld lapkán áll. A nagy gomb fölött a tárgy neve vagy a hiányzó felszerelés olvasható.
- Támadó állat mellett az **Ütés**, íjjal a **Vadászat** kerül a nagy gombra. Az ütés a gomb lenyomásakor, a lövés az elengedésekor történik (`FightView.java`).
- A **Sátor bontása** soha nem kerül a nagy gombra.
- Álló módban a Tarisznya, a Készítés és a Napló a nagy gomb fölé kerül.
- Fekvő módban a minitérkép a jobb felső sarokban áll, alatta a három gomb, balra mellette a nézetváltó és a szünet. Az állapotpanel balra fent marad, alatta a teljes bal oldal a mozgásé.
