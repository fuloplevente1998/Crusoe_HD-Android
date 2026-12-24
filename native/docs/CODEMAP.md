# Kódtérkép

A források a `native/app/src/main/java/hu/crusoe/standalone/` csomagban vannak.

| Terület | Forrás és ellenőrzés |
| --- | --- |
| Játékállapot, útkeresés, készítés és tutaj | [GameEngine.java](../app/src/main/java/hu/crusoe/standalone/GameEngine.java), [GameData.java](../app/src/main/java/hu/crusoe/standalone/GameData.java), [EngineChecks.java](../tests/EngineChecks.java) |
| Az Uszadék-öböl terepe, árapálya és tárgyai | [DriftwoodCove.java](../app/src/main/java/hu/crusoe/standalone/DriftwoodCove.java) |
| A Csendes-zátony pályaadata és helyszínei | [QuietReef.java](../app/src/main/java/hu/crusoe/standalone/QuietReef.java), [STORY_EXPANSION.md](../planning/STORY_EXPANSION.md) |
| A napló útmutatása az aktuális játékállás alapján | [JourneyJournal.java](../app/src/main/java/hu/crusoe/standalone/JourneyJournal.java) |
| Android-életciklus, főmenü és érintéses vezérlés | [GameActivity.java](../app/src/main/java/hu/crusoe/standalone/GameActivity.java), [GameView.java](../app/src/main/java/hu/crusoe/standalone/GameView.java), [GameActivityTest.java](../app/src/test/java/hu/crusoe/standalone/GameActivityTest.java) |
| Saját játékon belüli panelek, megerősítések és visszajelzések | [GamePanels.java](../app/src/main/java/hu/crusoe/standalone/GamePanels.java) és a [jóváhagyott felületterv](interface/GAME_PANELS.md) |
| A 2,5D nézet grafikai fokozatai | [GraphicsSettings.java](../app/src/main/java/hu/crusoe/standalone/GraphicsSettings.java), [quality.js](../../art/island/quality.js), gyorsítás: [draw-order.js](../../art/island/draw-order.js), [detail.js](../../art/island/detail.js), [terrain-window.js](../../art/island/terrain-window.js), [leírás](interface/0.14/TIERS.md) |
| A 2,5D nézet tájai, növényei és sziklái | [biomes.js](../../art/island/biomes.js), [trees.js](../../art/island/trees.js), [plant-shapes.js](../../art/island/plant-shapes.js), [leaf-paint.js](../../art/island/leaf-paint.js), [leaf-cards.js](../../art/island/leaf-cards.js), [boulder.js](../../art/island/boulder.js), [stone-paint.js](../../art/island/stone-paint.js) |
| A 2,5D nézet tárgyai, tábora, hajói és állatai | [items.js](../../art/island/items.js) (`items-*.js`), [camp-homes.js](../../art/island/camp-homes.js), [camp-work.js](../../art/island/camp-work.js), [camp-ships.js](../../art/island/camp-ships.js), [beasts.js](../../art/island/beasts.js), anyagok: [craft.js](../../art/island/craft.js), [coat.js](../../art/island/coat.js), modellezőkészlet: [sculpt.js](../../art/island/sculpt.js), [organic.js](../../art/island/organic.js) |
| Crusoe teste, arca és varrott ruhái a 2,5D nézetben | [robinson.js](../../art/island/robinson.js), [outfit.js](../../art/island/outfit.js), [needlework.js](../../art/island/needlework.js), [castaway.js](../../art/island/castaway.js), [attire.js](../../art/island/attire.js) |
| Hely kiválasztása lerakáshoz és építéshez, műveletgombok | [Placement.java](../app/src/main/java/hu/crusoe/standalone/Placement.java), [CampActions.java](../app/src/main/java/hu/crusoe/standalone/CampActions.java), [placing.js](../../art/island/placing.js), [PlacementTest.java](../app/src/test/java/hu/crusoe/standalone/PlacementTest.java) |
| A 2,5D nézet köde, a tárgyak mérete és fényköre | [mist.js](../../art/island/mist.js), [pickups.js](../../art/island/pickups.js), [daylight.js](../../art/island/daylight.js), [visible.test.mjs](../../art/island/visible.test.mjs) |
| Helyi mentés, függő eredmény, Drive | [SaveBackup.java](../app/src/main/java/hu/crusoe/standalone/SaveBackup.java), [SaveSync.java](../app/src/main/java/hu/crusoe/standalone/SaveSync.java), valamint a `GameEngine` mentéskódja |
| Minijátékok és erőforrások | [HarvestGame.java](../app/src/main/java/hu/crusoe/standalone/HarvestGame.java), [ResourceRespawn.java](../app/src/main/java/hu/crusoe/standalone/ResourceRespawn.java), [SurvivalChecks.java](../tests/SurvivalChecks.java) |
| Csomagnév, aláírás, APK és CI | [android-identity.json](../config/android-identity.json), [build_update.sh](../scripts/build_update.sh), [native-update.yml](../../.github/workflows/native-update.yml) |
