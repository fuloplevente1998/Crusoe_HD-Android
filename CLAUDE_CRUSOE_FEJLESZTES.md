# Claude feladat · Hosszabb és változatosabb Crusoe-kaland

**Projekt:** https://github.com/fuloplevente1998/Crusoe_HD-Android  
**Kiindulás:** a Muse natív integrációja a #58-as PR-ban, megjelent tesztpont `native-v0.8-test2`. Az aktuális paneljavítást annak PR-jából vedd át, ha még fejlesztői ágon van. Olvasd el az `AGENTS.md`, `HANDOFF.md`, `native/docs/CODEMAP.md`, `native/docs/CONTROLS.md` és `native/planning/ROADMAP.md` fájlokat. A játék natív Java/Canvas formában folytatódjon.

## Első bővítés · az Uszadék-öböl adjon okot a visszatérésre

Bővítsd a meglévő öblöt egy opcionális, többlépéses expedícióval. Javasolt cél a régi parti jelzőhely megtalálása és rendbehozatala. A Napló három különböző feladatot kövessen: az átkelő megfigyelése, egy roncsnyom felkutatása, majd a jelzőhely helyreállítása. Építs a meglévő gázlóra és felső ösvényre: az apályos rövid út és a hosszabb, állandóan járható út adjon valódi választást. A helyreállítás előtt a játék jelezze az eszközigényt és a hiányzó anyagot.

A jutalom egyszeri, a kalózhajó építéséhez nem kötelező. Jó első jutalom egy új naplóbejegyzés, térképes támpont és saját tábori dísz. A meglévő hajóépítési recepteket és a szerszámok beszerzési sorrendjét őrizd meg. A feladat közben és befejezve is vissza lehessen térni a főszigetre, és a következő lépés mentés után is látszódjon. Új mentési mező előtt ellenőrizd, levezethető-e az állapot a meglévő világállapotból. Új sémánál dokumentáld az alapértéket és a CSV1–CSV7 migrációját.

## Következő lépések

1. Fajonként eltérő állatreakciók és különböző horgászhelyek, a meglévő minijátékok megtartásával. A veszély, zsákmány és mentés ellenőrizhető játékszabályból jöjjön.
2. Az öböl sikeres tesztje után egy új, kicsi sziget vagy partvidék saját tájjal, saját alapanyaggal és eltérő navigációval. A játékos a meglévő tutajfejlődést felhasználva jusson oda és vissza. A hosszabb játékidőt a különböző feladatok és útválasztások adják.
3. Később opcionális tábori fejlesztések és kozmetikai választások. A Play-változat ingyenes lesz. Az önkéntes, kozmetikai jutalmat adó AdMob külön feladat legyen, és a fő expedíció működjön reklám nélkül.

Kezdd az első kis expedíció adatainak és a hozzá tartozó Napló-lépéseknek a megtervezésével. Csak az első, teljesen tesztelhető szakaszt implementáld. Próbáld üres tarisznyás friss állásból, meglévő mentésből, apály és dagály mellett, mentési hiba után és a korábbi teljes hajóépítési útvonalon. Futtasd a `native/` könyvtárból a `bash scripts/test_engine.sh` és a `./gradlew testDebugUnitTest` parancsot. Adj kis fejlesztői PR-t az eredményekkel és a következő lépéssel.
