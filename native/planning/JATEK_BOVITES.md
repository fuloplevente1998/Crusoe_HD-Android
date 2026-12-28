# Játékbővítés

## 1. Szigetküldetések Péntekkel

**Jóváhagyásra váró terv.** Barátkozás után Péntek a fő szigeti táboránál adja a hat választható feladatot. Ugyanott hallgatja meg a beszámolót, veszi át a kért tárgyat és adja oda egyszer a jutalmat. Több feladat is vállalható, határidő nélkül. A Napló mutatja a következő lépést és a visszautat. A felkérés, a cél, a hiányzó feltétel és a lezárás magyarul és angolul is megjelenik.

### Uszadék-öböl

**1. Két út a partra / Two Ways Ashore** · 1 mangó  
„Merre juthatunk vissza, ha feljön a víz?” / “How do we get back when the tide comes in?”  
Apálykor kelj át gyalog a gázlón nyugatról keletre. Dagálykor a felső kerülőn érj vissza a nyugati partra. A két utat külön látogatáskor is megteheted. Pénteknek az útvonalról számolj be.  
**Régi mentés.** A korábbi átkelés, a csigaház és a hajónaplólap nem feltétel. Mindkét út újra bejárható. Ha keleten állsz, előbb térj haza a megbízásért.

**2. A vihar nyoma / In the Storm’s Wake** · 1 kötél  
„Vajon az öbölbe is jutott belőle?” / “Did any of it reach the cove?”  
A fő szigeten vedd fel a vihar után partra mosott holmit. A Napló megjegyzi a lelet fajtáját. Az öbölben dagálykor keresd fel a vászon lelőhelyét, majd apálykor a szögekét, majd mondd el Pénteknek, mit sodort partra a víz. A leletet megtarthatod.  
**Régi mentés.** A még földön lévő csomag felvehető. Ha már felvetted, mutass be Pénteknek egy meglévő leletfajtát (például deszkát vagy szárított halat) a felvétel helyett. Ez a lehetőség mindenkinek jár. Az öbölben az üres lelőhelyek is számítanak.

### Csendes-zátony

**3. Éjjeli kapás / Night Bite** · 2 banán  
„Hol harapnak sötétedés után?” / “Where do they bite after dark?”  
Sötétedés után figyeld meg a vizet a zátony kikötőpartján, majd fogj egy halat horgászbottal. A fogás a fő szigeten is teljesíthető éjjel. Egy halat adj át Pénteknek.  
**Régi mentés.** A már elolvasott táborlap és a korábbi fogás nem számít. Új sikeres horgászat kell. Ha a hal elfogyott, másik hal is leadható.

**4. Kötél a visszaútra / A Rope for the Way Back** · 1 mangó  
„Próbáljuk ki, meddig ér a kötél!” / “Let’s see how far the rope reaches!”  
Készíts egy kötelet a meglévő recepttel, majd kötéllel a tarisznyádban keresd fel a csatorna déli és északi partját ebben a sorrendben. A hosszú ösvény is jó. Pénteknek a mérésről számolj be, a kötél nálad marad.  
**Régi mentés.** A már átfordított rönk használható. A régi kötél önmagában nem igazolja az új készítést. Az alapanyagok otthonról hozhatók, a tábor készlete nem kell.

### Ködsziget

**5. Tájékozódás a ködben / Finding Our Way in Fog** · 1 mangó  
„Elvezet a víz hangja a forráshoz?” / “Can the sound of water guide you to the spring?”  
Ködben indulj el az expedíció táborából. Érd el a forrást, majd a kikötőt gyalog, hajóra szállás nélkül. Csak az induláshoz kell köd. Pénteknek a hazavezető útról számolj be.  
**Régi mentés.** A bejárt sziget és a javított torony mellett is működik. Üres táborból is indulhatsz. Korai hajóra szálláskor csak ezt az útvonalat kezdd újra.

**6. Útravaló két főre / Provisions for Two** · 1 kötél  
„Én hozom a gyümölcsöt. Te meddig jutnál vele?” / “I’ll bring the fruit. How far could you go on it?”  
Kérj Péntektől gyümölcsszedést, majd vedd át a másnapi banánokat. Ködszigeten egyél meg egy banánt a roncsnál, egyet pedig a világítótorony lábánál. Hazatérve számolj be az útról.  
**Régi mentés.** A függőben lévő gyümölcsajándék átvehető. Ha már átvetted, újra kérhető a napi segítség. Átvétel után bármely banán megfelel. A kifosztott roncs és a kész torony mellett is lehet enni.

### Mentés és ellenőrzés

- Feladatonként egy mentett lépés jelzi az állapotot a felvehetőtől a részlépéseken és a leadhatón át a lezártig. A második feladat a lelet típusát is őrzi. Csak vállalás utáni sikeres művelet vagy tényleges útvonal számít. A helyszín betöltése nem léptet.
- Régi mentésben mind a hat feladat felvehető, visszamenőleges jutalom nélkül. A történet, a tárgyak és Péntek napi segítsége változatlan marad. A leadás, a tárgylevonás, a jutalom és a lezárás egyetlen mentési művelet. Teli tarisznya vagy íráshiba esetén a leadás újrapróbálható.
- A klasszikus állás és a folytatás külön mentés marad. A folytatás létrehozásakor örökli az addigi lépéseket. Csak olyan állásban ajánlható fel küldetés, amelyből a cél és Péntek tábora is elérhető. A tesztlátogatás nem ad haladást.
- **Kódolás csak a terv jóváhagyása és a `codex/fajlbontas` beolvasztása után.** Előtte ellenőrizendő a tényleges oda-vissza út a folytatásban, a köd felismerése és a készítés feltételei. A mentés verzióját, mezőit és alapértékeit a beolvasztott állapot alapján kell dokumentálni.
- A logika külön `IslandQuests.java` fájlba kerül, amelyet fel kell venni a `native/scripts/test_engine.sh` forráslistájára. A `GameEngine.java` csak a bekötést kapja. Az `art/`, a `native/proba/`, a SHORE táblák, a `GapTable.java`, a `BulkTable.java` és Crusoe megjelenése érintetlen marad. Új sprite vagy modell nem készül.
- Próbák a hat régi mentési esetre, félbehagyott utakra, ismételt leadásra, mentési hibára és mindkét nyelvre. A `native` könyvtárban futtatandó a `bash scripts/test_engine.sh` és a `./gradlew testDebugUnitTest`. Végül `HANDOFF.md`-frissítés és piszkozat PR a `claude/filament-proba` ágra, mainre olvasztás és kiadás nélkül.
