# Történet-bővítés · Csendes-zátony

Natív bővítés, nem eredeti Java ME tartalom. A grafika külön feladat
(#87): az új helyszínek meglévő csempe- és tárgyazonosítókból állnak,
új sprite, textúra vagy paletta ebben a munkában nem készül.

## A ág · `muse/crusoe-2d-map-expansion`

- `QuietReef.java`: külön régió (területazonosító 2), külön 32×32-es
  pályaadat. Az eredeti 180×180-as pálya, járhatóság és `world.pack`
  változatlan. A járhatóság csak ebből az adatból következik; a 2D és a
  2,5D nézet ugyanazt olvassa a motoron keresztül, második játékszabály
  nincs.
- Helyszínek (csempe = y*180+x): Kikötőpart érkezés (6,27) száraz
  homokon, pálma-félkörrel; Elhagyott tábor sátorral (9,18), kihűlt
  tűzrakóhellyel (10,19), hordóval (11,18) és késsel (10,18); Északi
  szirt jelzőhelye (24,5) sziklagyűrűben, először a nyugati hosszú
  ösvényen érhető el a (20,6) résen át. A jelzőtűz anyaga (kő, ág,
  száraz fű) a szigeten beszerezhető.
- Rönkös rövidítés: farönk (11-es tárgy) a csatornán (24,12), a szirt
  lejtője (24,11) és a déli part (24,13) között. Csak a mentett
  `reefShortcutOpen` állapot megnyitása után járható; a hosszú út
  mindkét állapotban működik. A keleti és nyugati fél sziklafallal
  (x=17) válik el, talajkapcsolat csak a déli parton van, ezért a
  megnyitott rövidítés valódi megtakarítás.
- Uszadék-öböl: új történeti interakciós pont a keleti füves sávon
  (16,11), külön történeti adatként (`DriftwoodCove.LOG_PAGE_*`). A régi
  csemperétegek, útvonalak és árapály-szabály nem változnak; a pont nem
  fizikai akadály. A történeti réteg helyezi oda a meglévő hordójelölőt
  és kezeli az interakciót.
- Mentés: CSV8 csak akkor íródik, ha a zátony állapota eltér a
  kezdetitől (terület, tárgyak vagy rövidítés). Tartalma a CSV7 mezői
  plusz a zátony tárgyai és a rövidítés állapota. CSV1–CSV7 betöltése
  változatlan, zátony-alapértékekkel.
- Az új régió játékból még nem elérhető: a motor `enterReef()` belépési
  pontját ebben az ágban egyetlen képernyő sem hívja. A térképnézet és a
  2,5D adatút már a zátonyt is megjeleníti a meglévő jelölőkkel
  (sátor, tűzrakóhely, hordó, farönk), ha a motor ott áll.
- Próba: `EngineChecks.reefMapChecks` — oda-vissza út a három fő pont
  között, rövidítés előtte/utána és betöltés után, koordináták nem
  keverednek a mentésben, eredeti térképadat változatlan.

## Grafikai agentnek átadandó (későbbi, külön feladat)

- Meglévő assetekkel kirakott új helyszínek: kikötőpart pálma-félkörrel,
  elhagyott tábor (sátor, kihűlt tűz, hordó), északi szirt jelzőhelye,
  csatornán fekvő rönk.
- Opcionális ötlet, csak az új szigetre: világos homokos/türkizvizes
  paletta a régi sziget és a közös assetek módosítása nélkül.

## B ág · `muse/crusoe-story-finale` (az A ágra építve)

- I. Hajótörés: a meglévő kezdőhely, kés- és sátorvezetés marad; a Napló
  a tűzre, élelemre és az opcionális gyűjtésre is terel, blokkolás
  nélkül. Opcionális tevékenység csak tényleges sikernél számít (napi
  feladat eseménye).
- II. Törött tutaj: meglévő jelölő, javítórecept, vízre szállás,
  kikötés és visszaút. Az első tényleges öbölkikötés rögzíti a
  fejezetet (`STORY_COVE_LANDED`) és kimondja a gázlón túli csillanást.
- III. Apályi titok: opcionális hajónapló-lap a keleti füves sávon
  (16,11), apálykor gázlón, dagálykor felső kerülőn elérhető, egyszeri
  mentett bejegyzés. Kihagyása sem a klasszikus befejezést, sem a
  zátonyt nem zárja el; a táborlap önállóan is megadja a célt.
- IV. Klasszikus befejezés: változatlan alkatrészek és szabályok, egyszer
  mentett állapot. A zárópanelen „Befejezés” és „Új kaland: A
  Csendes-zátony” választható. A folytatás külön mentéspárban él
  (`story-continuation.save` + élő ellenőrzőpont), a klasszikus
  befejezett mentést nem írja felül, ismételt koppintás nem készít
  második másolatot; meglévő folytatásba tér vissza.
- V. Csendes-zátony: kikötési szöveg, elhagyott tábor hordólapja
  (öböl-lappal összekötve, ha megvan), hosszú ösvény a szirtre,
  opcionális rönkös rövidítés, jelzőtűz a meglévő tűzrakó-anyagokkal
  (3 száraz fű, 2 ág, 2 kő; hiány esetén felsorolva, részleges fogyás
  nélkül), „A túloldalról fény válaszolt.” mentett állapotként, majd a
  kikötőben „Hazatérek” / „Maradok még a szigeten”. Mindkettő rögzíti a
  fejezetet; maradás után szabad játék működő Naplóval, később is
  választható hazatérés. Egyik választás sem töröl mentést.
- VI. Napi feladatok: két opcionális cél játéknaponként a már elérhető
  tevékenységekből (3 kő gyűjtése, sikeres horgászás, sikeres
  kókuszdobálás); ha kevesebb érvényes van, kevesebb jelenik meg. A
  haladást játékesemény adja, nem a telefon órája vagy menünyitás.
  Ugyanazon a napon betöltéskor ugyanaz a lista és állapot jár;
  napváltáskor a befejezetlen és át nem vett feladat lejár. Jutalom
  +1 Mangó feladatonként, egyszer átvehető, tranzakciós mentéssel.
- Mentés: CSV8 a történetjelzőkkel és napi állapottal bővül; CSV1–CSV7
  alapértékekkel töltődik. Migráció csak bizonyítható mérföldkövet jelöl
  (elkészült hajó = klasszikus befejezés), visszamenőleges jutalom
  nélkül. Minden történeti művelet tranzakciós: mentési hibánál nincs
  dupla fogyás vagy dupla jutalom.
- Próba: `EngineChecks.storyChecks` (öböl mindkét vízállással,
  klasszikus befejezés kihagyott öbölszál mellett is, zátony üres
  behozott készlettel, rövidítés, egyszeri jelzőtűz-válasz, mindkét
  fináléválasztás és későbbi hazatérés, napi lista napváltással és
  ismételt jutalommal, migráció) és egy felületi próba a
  `GameActivityTest`-ben (Napló → folytatás → záró választás meglévő
  panelen; GitHubon fut).
- Kézi telefonpróba (még nem futott): új játékból kés és sátor;
  tutajjavítás és első öbölkikötés; hajónapló-lap apálykor és
  dagálykor; hajóépítés és zárópanel; Új kaland indítása, majd
  főmenüből visszatérés a klasszikus álláshoz és a folytatáshoz;
  táborlap, feljutás, rönk átfordítása, jelzőtűz hiányzó anyaggal és
  sikerrel; mindkét fináléválasztás; napi feladat teljesítése,
  jutalomátvétel és napváltás; 2D/2,5D váltás a zátonyon.
