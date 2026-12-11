# Az eredeti Java ME-játék és a Crusoe Native 0.8 összevetése

A natív állapot alapja a [0.8-as PR](https://github.com/fuloplevente1998/Crusoe_HD-Android/pull/33). Az eredetihez a SHA-256-tal ellenőrzött [világadatcsomagot](../scripts/restore_world.py) és a [korábbi forrásvizsgálatok](gameplay-requirements.json) eredményeit használtuk. Az eredeti JAR nem érhető el ebben a környezetben, így új eredeti végigjátszás nem történt.

## Fűrész és a többi felszedhető szerszám

A **fűrész** (78) egyetlen eredeti térképi tárgy. A 45 recept egyikének sem kimenete. A natív szigeten a **Térkép → Fűrész** jelölőhöz sétálva, az akciógombbal felvehető. Az eredeti térképi kés, kalapács, gyalú, horgony, iránytű és bozótvágó szintén egyedi lelőhelyű tárgy, recept nélkül.

A 0.8-as motor bejárja az üres tarisznyás kezdőpartról a kés, a fűrész, a gyalú, a kalapács és a törött tutaj lelőhelyét. A tutaj javításához a fűrész és a kalapács szükséges, mindkettő megmarad. A deszkához a gyalú és a sátor kell. A receptpanel **Térképen** gombja kiemeli a hiányzó szerszám lelőhelyét, ha a tárgy az aktuális területen felszedhető. [Motorpróba](../tests/EngineChecks.java) · [Kezelés](../docs/CONTROLS.md)

## A 0.8-as eltérések és a nyitott kérdések

| Terület | Ellenőrzött natív állapot és hátralévő összevetés |
| --- | --- |
| Receptek és hozzáférés | Mind a 45 receptet külön, előkészített készlettel és helyszínnel ellenőrzi a motorpróba. Friss állásból a horgonyhoz, az iránytűhöz, a bozótvágóhoz és a kalózhajóroncshoz a gyalogos útkeresés nem talál utat. A bozótvágóhoz igazolt a tutajozás, a kikötés és a felvétel. A többi cél a szigeti vízi próbában leírt kikötésekkel és akadálybontással elérhető. [#5](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/5) · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) |
| Kaland vége | A motorpróba üres tarisznyával a kezdőparttól a mentett befejezésig fut. A JAR-ban a hajó megépítése indítja a zárójelenetet. A natív változat ugyanezen a ponton a saját összegzését nyitja meg. A telefonos útvonalpróba hátravan. [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) |
| Tábor, ruházat, felszerelés | A sátor és a kunyhó közelében lehet pihenni, a helyfüggő receptek ellenőrzöttek. A ruhák felvétele és cseréje menthető. A ruhák védelme, a tábori be- és kipakolás, valamint több építmény használata hiányzik. A szikla, óriásrönk és speciális eszközök eredeti műveleteit tételesen ellenőrizni kell. [#9](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/9) · [#11](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/11) |
| Árapály és időjárás | Működik a saját Uszadék-öböl árapálya. A fő szigeten a terep bejárhatósága nem változik napszakkal. Az eredeti átkelők, időzítés és időjárási hatások igazolása hátravan. A természeti készletek 04:00-s újratermelődése működik, saját mentésvédő kivételekkel. [#7](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/7) · [Erőforrások](RESPAWN_N12.md) |
| Túlélés | Fogyasztás, mérgezés, kritikus jelzés, halál és élő mentés visszatöltése működik. Az eredeti morál, betegség, részletes fogyás és alvásképlet a natív 0.8-ban nincs teljesen átültetve. [Korábbi forrásvizsgálat](SURVIVAL.md) |
| Állatok és minijátékok | A vadászat, horgászat, hálózás és kókuszdobálás játszható. A helyi szárazföldi mozgás működik. Az üldözés, a cápa mozgása, a többállatos vadászat és a ruházati védelem még hiányzik. A horgászat horogmozgása és a kókuszdobálás kőkopása is eltér a korábban ellenőrzött eredeti szabályoktól. [Korábbi forrásvizsgálat](MINIGAMES.md) · [#12](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) |

## Szigeti vízi próba

A javításhoz szükséges tárgyakkal előkészített natív motorpróba a roncsnál megépítette a tutajt, majd felszállt. A bozótvágó útvonala a (94, 94) indulási ponttól 184 vízi lépésen át vezetett a (98, 116) kikötéshez. A (98, 117) mezőn partra szállva a motor a (108, 172) lelőhelyhez gyalogolt, és az interakció a tarisznyába tette a bozótvágót. A koordináták nullától indulnak.

Az AI Studio terepelemzésének kikötőhelyeit a jelenlegi motorban ugyanarról az indulópontról, kormányzással és tényleges kikötéssel ellenőriztük. A szárazföldi motorpróba az adott kikötőhelyen állva ellenőrzi a gyaloglást, az akadály megszüntetését és a tárgy felvételét.

| Cél | Kikötés | Gyalogos szakasz |
| --- | --- | --- |
| Puskapor | (172, 166), délkelet | A (172, 170) mezőn felszedhető. |
| Szextáns | (165, 81), kelet | A (165, 76) mezőn felszedhető. |
| Térkép | (48, 10), északnyugat | A (34, 68) mezőn álló óriásrönk fűrésszel eltávolítható. A térkép a (65, 48) mezőn fekszik. |
| Horgony | (105, 6), észak | A (105, 23) sziklatömbhöz puskapor kell. A horgony a (106, 23) mezőn van. |
| Iránytű | (160, 20), északkelet | A (156, 19) és (156, 18) sziklatömb után elérhető a (119, 41) mező. |
| Kalózhajóroncs | (159, 26), északkelet | A (156, 30) mezőn felvett osztriga után járható a parti út a (152, 30) roncshoz. |

A natív motor a szikla eltávolításakor megtartja a puskaport és a rönk eltávolításakor megtartja a fűrészt. Az ellenőrzés ezt a natív szabályt és a meglévő recepteket használta. Az eredeti puskaporhasználat még igazolandó.

## A sátor és a vitorlavászon

A világadatokban a sátor (9) elkészíthető építmény, a felvételi mezője külön műveletet jelez. Ez nem igazolja, hogy a Java ME-változatban az épített sátor bontható volt. A kezdőparton egy vitorlavászon (12) található a (20, 159) mezőn. A térképkódja 13, amely nem szerepel az ismert Java ME betöltési kizárások között. A natív változatban a darab a 04:00-s frissítéskor pótlódik. Az Uszadék-öböl egy további, egyszer felszedhető darabja natív kiegészítés. A Java ME-változat teljes vászonbeszerzési folyamata további ellenőrzést igényel.

A natív tábor költöztethető. A bontás a sátrat a készletbe, a felállítás szabad száraz mezőre helyezi, és mindkét eset azonnal menthető. A mozgatás ugyanazt a tárgyazonosítót és a meglévő mentés mezőit használja. A sátor és a Nagy vitorla receptje a meglévő hozzávalókat kéri. A pótlás az eredeti lelőhelyet használja, régi mentésben foglalt mező esetén szabad szomszédot keres. A pályán egyszerre egy kezdőparti vászon várhat.

## A kalózhajó műhelylánca

A nagy vitorlához négy vitorlavászon, egy szövet, egy pamutfonal, tű és olló kell. A szövet külön pamutfonalat fogyaszt és a kunyhó mellett felépített szövőszéket használja. A hajótest a vitorlán felül 3 óriásrönköt, 8 szöget, 5 kötelet, 6 botot és 5 mohát kér. A Napló a meglévő készlet és építmények alapján a következő receptet nyitja meg.

Egy játékbeli időtől független bejárás az induló tutaj vízi körzetéből és az elérhető parti ösvényekből számolta a szárazföldi forrásokat. A feltételek szerint felszedhető akadályok után 13 szöget, 9 óriásrönköt és 51 mohát talált, a tű és az olló lelőhelye is megközelíthető volt. A szög és a moha a főszigeti 04:00-s utánpótlásban szerepel. A próba az elérhetőséget igazolja. A későbbi motoros végigjátszás üres tarisznyával a kezdőparton indult. A játékos a motor szokásos műveleteivel gyűjtött, evett, pihent, készített, kormányzott és kikötött. Megépítette a tutajt, a műhelyeket, a nagy vitorlát és a kalózhajót. A hajó és a felszerelés mentésből visszatöltve is megmaradt. A kalózhajó elkészítése lezárja a natív expedíciót.

A JAR receptadataiban a 117-es Szövőszék a Szövet, a 34-es Szövőkeret a Szőnyeg eszközfeltétele. A 88-as Fazekaskorong és a 16-os Tűzrakóhely együtt kell a Fazékhoz, a Tűzrakóhely a Nyárs feltétele is. Ezeknek az építményeknek a natív térképi Készítés gombja a hozzájuk tartozó recepteket nyitja meg. A sátor és a kunyhó helyfeltétele ugyanúgy érvényes. [Műhelyek kezelése](../docs/CONTROLS.md#műhelyek-a-pályán)

### A Java ME-befejezés

A felhasználótól kapott Exkee/JAM MIDP 2.0-s példány eltérő SHA-256-ú (`acaa44ca31968fb3820e72f08c0e5c119eab42e9f6270696d4554f23b5fa758f`). Mind az öt 180 × 180-as térképrétege byte-ra egyezik a natív világcsomagéval. A `data.a.G()` 180–323. bytekód-eltolásán a 19-es recept elkészítése beállítja a befejezésjelzőt és nullázza az időzítőt. A `data.v.b()` 2884–2933. eltolása több mint nyolc másodperc után a záróképernyőre vált. A játékosnak ehhez elegendő a már meglévő receptet elkészíteni a roncsnál. Az ellenőrzés bytekód alapján történt.

A natív változatban a sikeres mentés után azonnal megjelenik a Crusoe saját összegző panelje. Az összegzésből vissza lehet lépni a főmenübe vagy a szigetre. A megépült hajó mezője a meglévő mentésben jelzi a befejezést és onnan is újranyitja a panelt. Sikertelen mentésnél a roncs és a hozzávalók eredeti állapota visszaáll. A receptek és a mentésformátum változatlanok.

## Állatok a szigeten

A Java ME-példány a sziget bejárásakor külön egyedeket frissít. A `data.g` a tárgykód alapján választ viselkedést, a `data.u.a()` és társai a kezdőpozícióhoz képest elmozdítják az egyedeket, egyes ágakban a játékos közelségére is reagálnak. A ragadozói ág a játékos felé célozza a mozgást, ha mindkét tengelyen két mezőn belül van és az egyed az élőhelyén maradhat (`data.d.a()`, 10–149. bytekód-eltolás). Ugyanebben a metódusban az alligátor, a jaguár, a zöld kígyó és a boa a szigeten is képes sebezni (2296–2507. eltolás). Az ág mindkét tengelyen legfeljebb egy mezőnyi távolságot, nagyjából egy másodpercnyi közelséget és az eredeti védelem ellenőrzését használja. Ez külön működik a sikertelen vadászat sérülésétől.

A natív mozgás első lépésében a közeli szárazföldi és parti állatok a saját kezdőhelyüktől legfeljebb két lépésre járnak. Csak szabad, száraz mezőre mozdulnak, a játékos útvonala és az eredeti lerakóhelyek szabadon maradnak. A lépés animált. Érintéssel az egyed kijelölhető, a vadászat a tényleges pozícióját használja. A megváltozott pozíciót és az elejtést a meglévő mentés objektumrétege tárolja.

### Támadási időzítés és ruha

A 360×640-es Java ME-példány SHA-256 értéke egyezik a világcsomag forrásazonosítójával. A `data.d` számlálója egyedenként méri a közelséget. A találat küszöbe 1000 ms, utána a számláló újraindul, és eltávolodáskor nullázódik (2286–2600. eltolás). A támadás ágát a tutajozás kihagyja. A védelem az aligátor sebzését 50-ről 25-re, a jaguárét 50-ről 25-re, a zöld kígyóét 10-ről 5-re, a boáét 20-ról 10-re csökkenti. A vadászati kudarc ágai ugyanezeket a párokat használják (`data.s`, 795–1177. eltolás). A képlet az életsáv maximumával skálázza a százalékos sebzést. A natív életérték eleve 0–100 közötti.

A főszigeten a veszélyes állatok nagyjából másodpercenként támadnak, amíg a játékos mindkét tengelyen legfeljebb egy mezőre van. A számláló a mozgó állathoz tartozik, a távolodás és a visszatöltés új közelségi mérést indít. A natív játék a négy meglévő viseleti helyet használja, és ugyanazt a sebzéskezelést alkalmazza a vadászati kudarcra. Nulla életnél bármelyik ruházati állapotból a halálképernyő nyílik meg, ahonnan az utolsó élő mentés tölthető vissza.

A cápa vízi mozgása, a fajonkénti reakciók és a többállatos vadászat a [#12 feladat](https://github.com/fuloplevente1998/Crusoe_HD-Android/issues/12) részei.

## Tábori tárolás

A Java ME-példány a zászló (17), sátor (9) és kunyhó (10) műveleteinél ugyanazt a tábori menüt nyitja meg a `data.a.c(int)` és a `data.a.y()` ágában. A tárolóhoz tartozó lokalizációs bejegyzés a 66-os. A `data.ad.i()` az eredeti tárolt mennyiségből egy darabot vesz el, és az utolsó darabnál eltávolítja a készletlistából. A három hozzáférési hely ugyanahhoz a készlethez vezet. A súly- és kapacitásszabály teljes összevetése nyitott.

A natív saját panelen a Tarisznya és az Elrakva fül mutatja a két készletet. Egy darab és a teljes készlet áthelyezése is választható. A megosztott tároló minden érintett építménynél használható. A ruhát a levétel után lehet elrakni. A natív készletszámlálók meglévő mentési határa tárgyanként egymillió. Az áthelyezés a két készletet együtt menti. [Kezelés](../docs/CONTROLS.md#tábori-tároló)

## Folytatás

1. Telefonon kipróbálni a **Készítés → Tutaj → Fűrész → Térképen** útvonalat. A Napló receptgombja ugyanazt a receptpanelt nyitja meg.
2. Az eredeti példányon végigkövetni a horgony, az iránytű, az akadályok és a kalózhajóroncs útját. Minden lépéshez helyszínt, előfeltételt és játékbeli hatást kell rögzíteni. A natív hozzáférést üres tarisznyás indulásból is ellenőrizni kell.
3. Az eredeti példányban ellenőrizni a ruházat és a tárolás működését, majd az árapály, túlélés és állatmozgás szabályait a kapcsolódó issue-k alapján.

A helyi ellenőrzésen 42 Android-teszt, 726 motor-, 61 erőforrás- és 22 túlélési próba futott le. A motorpróba ellenőrzi mind a 13 egyszeri esemény visszatöltését is. Fizikai telefonos próba és új Java ME-végigjátszás hátravan.
