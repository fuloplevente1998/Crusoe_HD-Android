# Főmenü, mentésszinkron és játék közbeni panelek

Kiindulás a 0.7.1-es **Robinson Crusoe – Új kaland** felülete. A főmenü illusztrációja, a meleg arany és a sötét zöld színvilág adja a Crusoe saját megjelenését. A TrainPilot **Native-AI-Studio** repója a beállítások, a Google-fiók csatlakoztatása és a Drive-szinkron működéséhez szolgál mintaként. [TrainPilot-beállítások](https://github.com/fuloplevente1998/Native-AI-Studio/blob/5b85b2b3b0e24f052f0b9ff3f50726980d53a00d/app/src/main/java/com/repforge/app/ui/settings/SettingsScreen.kt) · [Drive-szinkron](https://github.com/fuloplevente1998/Native-AI-Studio/blob/5b85b2b3b0e24f052f0b9ff3f50726980d53a00d/app/src/main/java/com/repforge/app/GoogleSyncRepository.kt)

## Főmenü és beállítások

- A főmenüből elérhető az **Új kaland**, a **Folytatás** és a **Beállítások**. Az utolsó élő mentés helyreállítása a Folytatáson keresztül továbbra is elérhető.
- A **Hang** és a **Rezgés** külön kapcsolható. A játék azonnal alkalmazza a választást, és újraindítás után is megjegyzi.
- A beállításokban külön **Szinkron és mentés** részben kezelhető a Google-fiók és a Google Drive. Látszik a kapcsolódás állapota és az utolsó sikeres szinkron ideje. Innen indítható a mentés feltöltése és a Drive-mentés visszaállítása.

## Google Drive-mentés

- A Google-fiók csatlakoztatása választható. A helyi mentés, folytatás és játék internet és bejelentkezés nélkül is működik.
- A Drive-mentés tartalmazza a fő mentést és a hozzá tartozó utolsó élő mentést, ha létezik. Visszaállítás előtt a játék ellenőrzi a mentés épségét és kompatibilitását.
- Ha a helyi és a Drive-mentés eltér, a játék megmutatja, melyik honnan származik és mikor készült, majd választást kér a cseréhez. Félbeszakadt szinkron vagy sérült felhőmentés esetén a meglévő helyi mentés használható marad.

## Játék közbeni panelek

- A **Készítés**, a **Tarisznya**, a **Napló** és a részleteik tömör, bezárható panelen jelennek meg. A játéktér egy része látható marad. Hosszabb tartalomnál a lista a panelen belül görgethető.
- A Készítés panelen megmarad az elkészíthető receptek szűrője és a recept részletezése. A Tarisznya panelen a tárgy neve, mennyisége és elérhető művelete olvasható marad.
- A játéktérkép **Művelet** gombja a közeli vagy kijelölt célponthoz és a játékos felszereléséhez igazodik. Ha az elsődleges művelet egyértelmű, a gomb megnevezheti, például **Felvétel**, **Pihenés** vagy **Horgászat**.
- A műveletgomb a kijelző alján nyit sávot a helyzethez illő műveletekkel. A sávból elérhető a szükséges eszköz vagy feltétel rövid magyarázata, ha egy releváns művelet éppen nem végezhető el. A sáv bezárásával visszakapjuk a térképes irányítást.

## Elfogadási próbák

- [ ] A főmenüből megnyitható a Beállítások. A hang kikapcsolása mellett a rezgés működik, illetve fordítva, és mindkét választás megmarad az app újraindítása után.
- [ ] Egy elmentett kaland Google Drive-ról egy másik készüléken visszaállítható. Az eltérő mentéseknél működik a választás, a megszakított vagy hibás visszaállítás után a helyi mentés továbbra is betölthető.
- [ ] A Készítés és a Tarisznya kisebb és nagyobb álló kijelzőn is úgy görgethető és bezárható, hogy közben látszik a játéktér.
- [ ] A műveletsáv tartalma a célpont váltásakor megváltozik. Az elérhető művelet végrehajtható, a hiányzó előfeltétel érthető, bezárás után folytatható a mozgás.
