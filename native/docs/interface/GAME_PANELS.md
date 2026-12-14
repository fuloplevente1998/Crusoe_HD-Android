# A Crusoe saját ablakai

A [jóváhagyott látványterv](crusoe-panels-mockup.png) balról jobbra a Beállításokat, a Készítést és a helyzetfüggő műveletgombokat mutatja. A sötétzöld kártyákat világos, talpas betűtípus és borostyánszínű gombszegély kíséri. A terven látható pálya és a receptnél szereplő mennyiségek a kompozíciót szemléltetik. A játékban a meglévő grafika és a játékállásból számolt értékek jelennek meg.

## Ablakok és visszajelzések

- **Recept- és tárgyrészletek.** A rövid adatlap a tartalomhoz igazodik, így a Nyárs feltételei és az Elkészítés gomb egyben látszanak. A gombok külön helyet kapnak az adatlap alján. Hosszabb receptnél a feltételek görgethetők, és a műveletgomb a helyén marad.
- **Készítés, Tarisznya, Napló és részleteik.** Az alsó panel fölött látható a sziget. A panel teljes magassága a rendelkezésre álló helyhez igazodik. A hosszú lista a címsor alatt görgethető. A Készítés és a Tarisznya tömör tárgykártyái a rendelkezésre álló szélességtől és betűmérettől függően kettő–hat oszlopba rendeződnek. Normál betűmérettel 360 dp szélességen négy, 450 dp-n öt, 540 dp-n hat oszlop fér el. Az oszlopszám a nyitott panel átméretezésekor is frissül. A bezárás vagy az Android vissza művelete a korábbi panelhez, majd a játékhoz tér vissza.
- **Visszajelzések.** Az alsó panelek fejlécében a főmenü iránytűje látható. Aranykeret emeli ki a viselt tárgyakat és az elkészíthető recepteket. Az állapot szövegesen is olvasható. A Napló napi feladatainál a keskeny sáv a számláló arányát mutatja, teljesítéskor aranyszínű.
- **Beállítások, szünet és megerősítések.** Középen nyíló kártyák. A hang és rezgés külön kapcsolható. A mentéscsere mindkét változat idejét megmutatja, és külön gombot ad a megengedett műveletekhez.
- **Szövegdoboz és folyamatjelzés.** A rövid üzenet a játék saját szövegdobozában jelenik meg. A mentés ellenőrzése és visszaállítása közben ugyanehhez a felülethez tartozó folyamatpanel blokkolja az új műveleteket.
- **Műveletgombok.** A játéktér alján különálló, rövid feliratú gombok jelennek meg az elérhető műveletekhez. A gombok között látható a pálya.

## Fejlesztési szabály

A játék saját ablakai, megerősítései, szövegdobozai és állapotjelzései a közös `GamePanels` felületre épülnek. A játékon belül az `AlertDialog`, a rendszerstílusú párbeszédablak és a rendszer-`Toast` helyett a játék saját elemeit használjuk. Az Android dokumentumválasztója kezeli a tárhely- és Google Drive-fájlok kiválasztását. A megerősítések és a szinkron állapotjelzései a játékban jelennek meg.

A térkép, a minijátékok és a főmenü saját játékfelületek. A panel mérete nem változtat a recepteken, a játékidőn vagy a mentés formátumán.
