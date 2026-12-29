#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
TASK_JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
TASK_JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"
mkdir -p build/engine-tests
"$TASK_JAVAC" -encoding UTF-8 -d build/engine-tests \
  app/src/main/java/hu/crusoe/standalone/GameData.java \
  app/src/main/java/hu/crusoe/standalone/HungarianTexts.java \
  app/src/main/java/hu/crusoe/standalone/Texts.java app/src/main/java/hu/crusoe/standalone/WholeWords.java \
  app/src/main/java/hu/crusoe/standalone/TextsPart1.java \
  app/src/main/java/hu/crusoe/standalone/TextsPart2.java \
  app/src/main/java/hu/crusoe/standalone/TextsPart3.java \
  app/src/main/java/hu/crusoe/standalone/TextsPart4.java app/src/main/java/hu/crusoe/standalone/TextsPart5.java app/src/main/java/hu/crusoe/standalone/TextsPart6.java app/src/main/java/hu/crusoe/standalone/TextsPart7.java app/src/main/java/hu/crusoe/standalone/TextsPart8.java \
  app/src/main/java/hu/crusoe/standalone/ItemArtMap.java \
  app/src/main/java/hu/crusoe/standalone/PerfMeter.java \
  app/src/main/java/hu/crusoe/standalone/GameEngine.java \
  app/src/main/java/hu/crusoe/standalone/IslandQuests.java app/src/main/java/hu/crusoe/standalone/IslandCrossing.java app/src/main/java/hu/crusoe/standalone/TextsIsland.java \
  app/src/main/java/hu/crusoe/standalone/IslandGathering.java \
  app/src/main/java/hu/crusoe/standalone/KeeperStory.java \
  app/src/main/java/hu/crusoe/standalone/IslandStory.java \
  app/src/main/java/hu/crusoe/standalone/IslandCrafting.java app/src/main/java/hu/crusoe/standalone/CampActions.java app/src/main/java/hu/crusoe/standalone/Batches.java \
  app/src/main/java/hu/crusoe/standalone/CampRest.java \
  app/src/main/java/hu/crusoe/standalone/BuildingGround.java \
  app/src/main/java/hu/crusoe/standalone/ShoreChanges.java \
  app/src/main/java/hu/crusoe/standalone/SurvivalRules.java \
  app/src/main/java/hu/crusoe/standalone/RecoverySpawns.java \
  app/src/main/java/hu/crusoe/standalone/IslandCamera.java \
  app/src/main/java/hu/crusoe/standalone/IslandTrail.java app/src/main/java/hu/crusoe/standalone/Trail.java app/src/main/java/hu/crusoe/standalone/Gaps.java app/src/main/java/hu/crusoe/standalone/GapTable.java app/src/main/java/hu/crusoe/standalone/Bulk.java app/src/main/java/hu/crusoe/standalone/BulkTable.java \
  app/src/main/java/hu/crusoe/standalone/JourneyJournal.java \
  app/src/main/java/hu/crusoe/standalone/QuestCatalog.java \
  app/src/main/java/hu/crusoe/standalone/QuestManager.java \
  app/src/main/java/hu/crusoe/standalone/DriftwoodCove.java \
  app/src/main/java/hu/crusoe/standalone/QuietReef.java \
  app/src/main/java/hu/crusoe/standalone/ExpansionCatalog.java \
  app/src/main/java/hu/crusoe/standalone/FogIsland.java \
  app/src/main/java/hu/crusoe/standalone/WeatherSystem.java app/src/main/java/hu/crusoe/standalone/WaterStore.java app/src/main/java/hu/crusoe/standalone/CampLife.java app/src/main/java/hu/crusoe/standalone/Instruments.java \
  app/src/main/java/hu/crusoe/standalone/ExpansionState.java \
  app/src/main/java/hu/crusoe/standalone/Nova.java app/src/main/java/hu/crusoe/standalone/NovaDeeds.java app/src/main/java/hu/crusoe/standalone/WildHive.java app/src/main/java/hu/crusoe/standalone/StarWatch.java \
  app/src/main/java/hu/crusoe/standalone/DiscoveryCooking.java app/src/main/java/hu/crusoe/standalone/RopeBridges.java \
  app/src/main/java/hu/crusoe/standalone/Exposure.java app/src/main/java/hu/crusoe/standalone/Clothes.java app/src/main/java/hu/crusoe/standalone/Deed.java app/src/main/java/hu/crusoe/standalone/SitRest.java \
  app/src/main/java/hu/crusoe/standalone/FirstDay.java \
  app/src/main/java/hu/crusoe/standalone/Discoveries.java app/src/main/java/hu/crusoe/standalone/CaveRoom.java app/src/main/java/hu/crusoe/standalone/HutWalls.java app/src/main/java/hu/crusoe/standalone/Doorway.java \
  app/src/main/java/hu/crusoe/standalone/Hints.java \
  app/src/main/java/hu/crusoe/standalone/DawnEvents.java \
  app/src/main/java/hu/crusoe/standalone/Homestead.java app/src/main/java/hu/crusoe/standalone/Kitchen.java app/src/main/java/hu/crusoe/standalone/Meals.java app/src/main/java/hu/crusoe/standalone/Flights.java app/src/main/java/hu/crusoe/standalone/Reactions.java app/src/main/java/hu/crusoe/standalone/FridayTalk.java app/src/main/java/hu/crusoe/standalone/SkySigns.java app/src/main/java/hu/crusoe/standalone/Keepsakes.java app/src/main/java/hu/crusoe/standalone/Washed.java app/src/main/java/hu/crusoe/standalone/Achievements.java app/src/main/java/hu/crusoe/standalone/Friday.java \
  app/src/main/java/hu/crusoe/standalone/SeaLife.java app/src/main/java/hu/crusoe/standalone/Canoe.java app/src/main/java/hu/crusoe/standalone/Hut.java app/src/main/java/hu/crusoe/standalone/HutRoom.java app/src/main/java/hu/crusoe/standalone/Challenge.java \
  app/src/main/java/hu/crusoe/standalone/ResourceRespawn.java \
  app/src/main/java/hu/crusoe/standalone/HarvestGame.java \
  app/src/main/java/hu/crusoe/standalone/Pool.java app/src/main/java/hu/crusoe/standalone/Palm.java \
  app/src/main/java/hu/crusoe/standalone/Combat.java app/src/main/java/hu/crusoe/standalone/Wary.java app/src/main/java/hu/crusoe/standalone/Roam.java \
  app/src/main/java/hu/crusoe/standalone/SoundMix.java \
  app/src/main/java/hu/crusoe/standalone/SoundScene.java \
  tests/FieldChecks.java tests/CaveChecks.java tests/NovaChecks.java tests/HutWallChecks.java tests/DoorwayChecks.java tests/TrailChecks.java tests/GapChecks.java tests/BulkChecks.java tests/BatchChecks.java tests/WaryChecks.java tests/RoamChecks.java tests/CombatChecks.java tests/ExposureChecks.java tests/FirstDayChecks.java tests/DiscoveryChecks.java tests/HomesteadChecks.java tests/IslandChecks.java tests/FridayChecks.java tests/SeaChecks.java tests/SoundChecks.java tests/EngineChecks.java tests/VoyageChecks.java tests/PlaythroughChecks.java tests/SurvivalChecks.java tests/TextsChecks.java tests/QuestChecks.java tests/ExpansionChecks.java tests/ItemUseChecks.java tests/CampLifeChecks.java
bash scripts/test_respawn.sh
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.EngineChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests SurvivalChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.TextsChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.QuestChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.BatchChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.ExpansionChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.ExposureChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.FirstDayChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.DiscoveryChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.CaveChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.HutWallChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.DoorwayChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.BulkChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.HomesteadChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.IslandChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.FridayChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.SeaChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.SoundChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.FieldChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.CombatChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.TrailChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.GapChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.WaryChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.RoamChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.ItemUseChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.CampLifeChecks app/src/main/assets/world.pack
"$TASK_JAVA" -ea -cp build/engine-tests hu.crusoe.standalone.NovaChecks app/src/main/assets/world.pack
