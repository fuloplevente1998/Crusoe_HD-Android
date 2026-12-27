# Minijátékok és kis harc

Kókuszdobálás, horgászat és hálózás a sziget valódi pálmáján és vizén, 2D-ben és 3D-ben is. A vadászat helyét kis léptékű harc vette át magában a világban. A PR #187 része. A 0.6–0.16 kiadások külön pályára rajzolt, érintőkaros változata megszűnt, leírása a fájl korábbi állapotában olvasható (`git show native-v0.16:native/planning/MINIGAMES.md`).

## Egy gomb mindenhez

A minijátéknak és a harcnak is a jobb alsó kerek gomb a vezérlője. Megérintés, tartás, húzás és elengedés: ennyi a teljes bemenet. Másik ujj, hívás, panel vagy a telefon elforgatása elengedi a gombot, és ilyenkor semmi sem repül el.

| Játék | A gomb | Cél |
| --- | --- | --- |
| Kókusz | Húzd lefelé, mint egy csúzlit. A pontsor és az arany gyűrű mutatja, mit találna el. Elengedve repül a kő. | Dobásonként egy kő fogy, legfeljebb 10 dobás; kókuszonként két találat, 5 kókusznál vége |
| Horgászat | Várd meg, amíg az úszó elmerül, és nyomd meg. Tartva húzod a halat, elengedve lazul a zsinór. | Egy hal 45 másodperc alatt |
| Hálózás | Tartva nyílik a háló, az ujjad a halak felé viszi, elengedve repül. | 10 hal legfeljebb 5 dobásból |
| Íj (**Vadászat**) | Tartva feszül az íj, és a kör az állatra szűkül. Elengedve repül a nyíl. | Az elejtett állat a tarisznyába kerül |
| Szerszám (**Ütés**) | Egy érintés egy ütés, az ujj lenyomásakor. | Elűzi a támadót |

## Változatlan szabályok

- **Költség.** Egy kő, egy giliszta vagy egy burgonya egy kör, indításkor fogy el. Megszakításkor nem jár vissza.
- **Kókusz.** A 18-as kódú pálmákra 3,5 mezőről lehet dobni, 5–7 kókusszal. Az első találat 11 másodpercig érvényes, ezt a fogyó gyűrű mutatja. Egy kő két egymás melletti kókuszt is eltalálhat. Minden dobás egy követ visz el a hátizsákból, így legfeljebb annyi dobás van, amennyi kő. A jutalom annyi kókusz, amennyi leesett, félbehagyáskor is. Már egy kókusz is siker.
- **Bot.** 14-es eszköz, 90-es giliszta, 5-ös terepkód 4 mezőn belül. A fogások: 40, 56, 57, 58, a horgászhely minősége szerint.
- **Háló.** 83-as eszköz, 26-os burgonya, 4-es terepkód 4 mezőn belül. Jutalom: 59, 60 vagy 2.
- **Íj.** 81-es eszköz, 45-ös nyílköteg, tíz lövés kötegenként. Az elejtett állat eltűnik a világból, és egy darab kerül a tarisznyába.
- A minijáték alatt a világ ideje áll. A harc alatt nem, az a világban zajlik.
- A jutalom és a mentés egy lépés. Ha a mentés nem sikerül, a kártya **Mentés újra** gombot ad, a harcban pedig az állat a helyén marad, és egy újabb nyíllal elejthető.

## Mi változott

- **Hatótáv.** A kókuszhoz, a bothoz és a hálóhoz nem kell a pálma vagy a víz mellé állni. Ami közvetlenül Crusoe mellett van, annak a művelete megelőzi a távolabbiakat a nagy gombon.
- **Horgászat.** A halra várni kell. A túl korai nyomás kicsit késlelteti a kapást. Fárasztáskor a zsinór feszülését sáv mutatja, a pirosban kilenc tized másodperc után elszakad.
- **Hálózás.** Két halraj körbejár a vízben, a háló oda esik, ahová viszed. A túl sokáig nyitva tartott háló visszaereszkedik.
- **Medence.** A játék a parton állva megkeresi a legnagyobb szabad vizet (`Pool.java`), és ehhez méri a halak útját. Keskeny csatornában sem nehezebb.
- **Vadászat helyett harc.** Az íj az egész világban használható 8 mezőn belül (oldalra 7, ennyi látszik álló telefonon), ha szikla nem takarja az állatot. A nyilak egyesével fogynak.

## Kis harc · `Combat.java`

- **Íj.** A kör egy másodperc alatt szűkül össze, 2,6 másodperc után elfárad a kar, és újra tágulni kezd. A nyíl a körön belül bárhová eshet. Teljesen megfeszítve kettőt sebez, félig egyet. Negyed másodpercnél rövidebb nyomás nem lő. Feszítve fele sebességgel jár Crusoe.
- **Erő.** Alligátor 8, jaguár 6, óriáskígyó és pekari 4, a többi állat 2. A sérült állat fölött sáv mutatja, mennyi ereje maradt. Egy perc nyugalom után felépül.
- **Ütés.** Bozótvágóval, fejszével, késsel vagy kalapáccsal, ha a támadó 1,8 mezőn belül van. A kígyó egy ütésre elmenekül, a jaguár és az alligátor kettőre. A támadás előtti utolsó pillanatban elég egy is. Az elűzött állat 45 másodpercig kerüli Crusoet. Ütéssel nem lehet vadászni.
- **Jelzés.** Támadás előtt piros gyűrű szűkül az állatra, fölötte felkiáltójel. A támadások ereje, ideje és a ruhák védelme változatlan.
- **Félénk állatok.** A közelükbe csapódó nyíl elől 8 másodpercig menekülnek.

## Mentés

A megkezdett köteg maradék nyilai a CSV10 bővítési blokk 35-ös helyére kerülnek ([ISLAND_LIFE.md](ISLAND_LIFE.md)). Az állatok sérülése, ijedtsége és a futó minijáték nem mentődik. A régi mentések nyílkötegei egész kötegként megmaradnak.

## Felépítés

| Rész | Fájl |
| --- | --- |
| Szabályok és idő | `HarvestGame.java`, `Pool.java`, `Palm.java`, `Combat.java` |
| 2D rajz, lapkák, gomb, eredménykártya | `FieldView.java`, `FightView.java` |
| Ami a 3D nézethez kerül | `SceneFrame.java` (a képkocka `field`, `fight` és `aim` mezője) |
| 3D rajz | `field.js`, `fight.js`, karok: `arms.js`, jelek: `marks.js`, zsinórok és botok: `strands.js` |
| Kamera | `IslandCamera.field`, `leaveField`, `watch` |

A 3D kamera a minijáték idejére Crusoe mögé áll, a pálma koronája, a víz vagy az állat felé, és utána visszaadja a beállított magasságot és távolságot. A korona helyét a `Palm.heart` és a `world.js` `crown` függvénye azonos képlettel számolja. A kókuszok a levelek előtt rajzolódnak, a korona elé lógó más fák áttetszővé válnak. Íjfeszítéskor annyit fordul, hogy a célpont látsszon, mozgás közben nem.

## Ellenőrzés

`FieldChecks` és `CombatChecks` a szabályokat, a mentést és a nehézséget nézi. Lejátszott körökben a pontosan célzó játékos kókusznál 86–100%-ban, a botnál és a hálónál mindig nyer, a véletlen nyomkodás a botnál 15%, a célzatlan háló 0%. `FieldViewTest`, `FightViewTest` és `IslandCameraTest` az érintéseket, a kártyákat, a képernyőméreteket és a 3D-nek átadott adatokat ellenőrzi, a `playing.test.mjs` a 3D rajzot.

## Horgászhelyek és táborparti horgászat

A mély víz melletti parti mező horgászhelyként három minőségű lehet: szegényes, átlagos vagy gazdag. A minőség a legközelebbi mély vizű mező koordinátájából determinisztikusan adódik, ezért nem kerül a mentésbe. A szegényes hely főleg barna halat ad (60%), a gazdag hely a kék, sárga és gömbhalat (25/30/35%). Az átlagos hely az eddigi egyenlő esélyt tartja. Ha a játékos zászlója, sátra vagy kunyhója 8 mezőn belül van, a hely egy fokozatot javul, és „Táborparti" előtagot kap. A gazdag hely gombja csillagot kap, a minijáték lapkája kiírja a hely nevét. Az arányok és a 8 mezős sugár új natív megvalósítás, nem igazoltan az eredeti szabálya. A tesztek: `SurvivalChecks`.
