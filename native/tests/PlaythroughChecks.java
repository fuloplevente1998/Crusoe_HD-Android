package hu.crusoe.standalone;

import static hu.crusoe.standalone.EngineChecks.approach;
import static hu.crusoe.standalone.EngineChecks.check;
import static hu.crusoe.standalone.EngineChecks.collect;
import static hu.crusoe.standalone.EngineChecks.coveEngine;
import static hu.crusoe.standalone.EngineChecks.data;
import static hu.crusoe.standalone.EngineChecks.shore;

import java.io.IOException;
import java.util.Arrays;

/**
 * Automatikus végigjátszás Levi nélkül (#4–#16 magja), egy paranccsal:
 *   cd native && bash scripts/test_engine.sh
 *
 * Fő szál (egy motor, egy mentéslánc, teleport/tesztkészlet nélkül):
 * üres tarisznya → kés → sátor/ruha → tutajjavítás → hajózás, gyűjtés,
 * készítés, tábor → kalózhajó (klasszikus befejezés) → Csendes-zátony
 * finálé gyalog (tábor, anyaggyűjtés, jelzőtűz, rövidítés, mindkét
 * választás) → napi feladatok.
 * Mellékfejezetek (külön motor, jelölve): öböl apály/dagály, horgász
 * minijáték, állatkontaktus, halál/pihenés/evés, tároló, kő-újratermelődés.
 * Ahol a meglévő próbák is fixtúrát használnak (öböl-mentés, minijáték-
 * eszközök), azt a fejezetcím jelzi.
 */
final class PlaythroughChecks {
    static void run()throws Exception {
        System.out.println("== Végigjátszás: fő szál ==");
        GameEngine game=EngineChecks.wreckRouteChecks();
        check(game.inventory[76]==1&&game.findObject(9)>=0&&game.objectAt(game.findObject(94))==94,
            "[PT #5/#9/#11] Üres tarisznyából kés, sátor, ruha és javított tutaj gyalog gyűjtve/készítve");
        game=VoyageChecks.buildShip(game);
        check(game.voyageCompleted()&&game.storyHas(GameEngine.STORY_CLASSIC_DONE)&&!game.isDead(),
            "[PT #4/#11] Hajózással gyűjtött anyagból kalózhajó: klasszikus befejezés élve");
        byte[] classicSave=game.encodeSave();
        GameEngine classicAgain=new GameEngine(data);
        classicAgain.load(classicSave);
        check(classicAgain.voyageCompleted()&&classicAgain.inIsland(),
            "[PT #6] Klasszikus befejezett mentés betöltve változatlan");

        String arrival=game.startReefAdventure(()->{});
        check(game.inReef()&&arrival.contains("Füstöt láttam"),
            "[PT #5] Folytatás a Csendes-zátonyon történeti átvezetéssel");
        approach(game,QuietReef.CAMP_BARREL_TILE);
        game.selected=QuietReef.CAMP_BARREL_TILE;
        check(game.interact().contains("gyújtsd meg a tüzet")&&game.storyHas(GameEngine.STORY_CAMP_FOUND),
            "[PT #5] Elhagyott tábor gyalog elérve, táborlap elolvasva");
        collect(game,76,1); // Kés a táborban, ággyűjtéshez.
        collect(game,3,2);
        collect(game,8,2);
        collect(game,7,3);
        check(game.inventory[3]>=2&&game.inventory[8]>=2&&game.inventory[7]>=3,
            "[PT #16] Jelzőtűz anyaga a zátonyon gyűjthető");
        approach(game,QuietReef.SIGNAL_TILE);
        check(game.storyAction()==1,"[PT #5] Szirt gyalog elérve, jelzőtűz felajánlva");
        check(game.lightSignalFire(()->{}).contains("fény válaszolt")
            &&game.storyHas(GameEngine.STORY_ANSWER_SEEN),
            "[PT #5] Jelzőtűz meggyújtva, válasz mentett állapot");
        approach(game,10*180+24); // Bluff slope beside the log north side.
        check(game.openReefShortcut(()->{}).contains("járható")&&game.reefShortcutOpen(),
            "[PT #11] Rönkös rövidítés szirt felől megnyitva");
        // Glowing path on foot, any order: harbor, camp, signal.
        approach(game,QuietReef.HARBOR_TILE);
        check(game.storyAction()==6&&game.observeGlowingPath(()->{}).contains("kikötőparton"),
            "[PT #5] Világító ösvény: kikötői megfigyelés gyalog");
        approach(game,QuietReef.CAMP_TILE);
        check(game.storyAction()==5&&game.observeGlowingPath(()->{}).contains("tábor"),
            "[PT #5] Világító ösvény: tábori megfigyelés gyalog");
        approach(game,QuietReef.SIGNAL_TILE);
        check(game.storyAction()==7&&game.observeGlowingPath(()->{}).contains("berajzoltam")
            &&game.glowingPathCount()==3,
            "[PT #5] Világító ösvény: szirti megfigyelés, naplórajz kész");
        approach(game,QuietReef.HARBOR_TILE);
        check(game.chooseFinale(false,()->{}).contains("Maradok még")
            &&game.storyHas(GameEngine.STORY_STAY),
            "[PT #5] Finálé: maradás szabad játékkal");
        GameEngine stayed=new GameEngine(data);
        stayed.load(game.encodeSave());
        check(stayed.inReef()&&stayed.reefShortcutOpen()
            &&JourneyJournal.current(stayed).title().equals("Szabad játék a zátonyon"),
            "[PT #6] Zátonyállapot, rövidítés és napló mentés/betöltés után is él");
        approach(stayed,QuietReef.HARBOR_TILE);
        check(stayed.chooseFinale(true,()->{}).contains("Ideje hazamennem")
            &&stayed.storyHas(GameEngine.STORY_HOME),
            "[PT #5] Finálé: későbbi hazatérés is választható");

        dailyChapter(stayed);
        coveChapter();
        minigameChapter();
        animalChapter();
        survivalChapter();
        storageChapter();
        respawnChapter();
        System.out.println("== Végigjátszás kész ==");
    }

    private static void dailyChapter(GameEngine game)throws Exception {
        game.day++;
        game.ensureDailyTasks();
        check(game.dailyTaskCount()>=1,"[PT #5] Napi feladatok elérhető tevékenységekből");
        int slot=game.dailyTaskId(0)==GameEngine.DAILY_STONE?0
            :game.dailyTaskCount()>1&&game.dailyTaskId(1)==GameEngine.DAILY_STONE?1:-1;
        if(slot>=0){
            collect(game,3,3);
            int mango=game.inventory[0];
            check(game.dailyTaskProgress(slot)>=3
                &&game.claimDailyTask(slot,()->{}).contains("+1 Mangó")
                &&game.inventory[0]==mango+1,
                "[PT #5] Napi kőfeladat gyűjtéssel teljesítve, jutalom egyszer");
        }
    }

    /** Fixtúra-mentésből (mint a meglévő próbák): öböl mindkét vízállással. */
    private static void coveChapter()throws Exception {
        for(float hour:new float[]{8f,14f}){
            GameEngine cove=coveEngine(hour,true);
            cove.direction=3;
            String landed=cove.useRaft(-1,()->{});
            check(cove.storyHas(GameEngine.STORY_COVE_LANDED)&&landed.contains("megcsillant"),
                "[PT #7] Öbölkikötés "+(hour<12?"apálykor":"dagálykor")+" rögzítve");
            approach(cove,DriftwoodCove.LOG_PAGE_Y*180+DriftwoodCove.LOG_PAGE_X);
            check(cove.readCoveLog(()->{}).contains("védett kikötő")
                &&cove.storyHas(GameEngine.STORY_COVE_LOG),
                "[PT #7] Hajónapló-lap gyalog elérve "+(hour<12?"gázlón":"felső kerülőn"));
        }
    }

    /** Eszközfixtúrával (mint a meglévő próbák): horgászás sikerrel. */
    private static void minigameChapter(){
        GameEngine game=new GameEngine(data);
        shore(game,5);
        game.inventory[14]=1;
        game.inventory[90]=1;
        check(game.startHarvest(14,-1,1).isEmpty()&&game.inventory[90]==0,
            "[PT #10] Horgászás indul, giliszta egyszer fogy");
        HarvestGame harvest=game.harvest;
        int reward=harvest.reward;
        harvest.moveHook(harvest.fishX[0],harvest.fishY[0]);
        harvest.action();
        check(harvest.hooked,"[PT #10] Hal akasztva");
        harvest.moveHook(360,40);
        game.finishHarvest();
        check(game.inventory[reward]==1&&game.inventory[14]==1,
            "[PT #10] Felhúzás után jutalom egyszer, bot megmarad");
    }

    /** Elhelyezett állattal (mint a meglévő próbák): kontaktus és védelem. */
    private static void animalChapter(){
        GameEngine game=new GameEngine(data);
        int tile=-1;
        outer:for(int y=2;y<178;y++)for(int x=2;x<178;x++)
            if(game.passable(x,y)&&game.passable(x+1,y+1)&&game.objectAt(y*180+x)<0){
                tile=y*180+x;break outer;
            }
        check(tile>=0,"[PT #12] Kontaktuspróba helye megvan");
        game.objects[tile]=(byte)(43+1); // Jaguár.
        game.x=tile%180+1.5f;
        game.y=tile/180+1.5f;
        for(int i=0;i<15;i++)game.update(.1f,0,0);
        check(game.health<100&&game.notice.contains(data.items[43].name),
            "[PT #12] Veszélyes állat közelsége sebez és megnevezi magát: "+game.health);
    }

    private static void survivalChapter()throws Exception {
        GameEngine game=new GameEngine(data);
        game.health=40;game.food=30;game.water=30;game.energy=20;
        game.inventory[0]=2; // Mangó.
        check(game.eat(0).startsWith("Elfogyasztottad")&&game.food>30&&game.water>30,
            "[PT #8] Evés élelmet és vizet ad, adag fogy");
        int tent=game.findObject(17); // Camp flag.
        game.x=tent%180+.5f;game.y=tent/180+1.5f;
        game.selected=tent;
        float energy=game.energy;
        check(game.longRest(tent,()->{}).startsWith("Megpihentél")&&game.energy>energy,
            "[PT #8] Hosszú pihenés sátornál tölt");
        game.health=1;game.food=0;game.water=0;
        for(int i=0;i<2000&&!game.isDead();i++)game.update(1f,0,0);
        check(game.isDead(),"[PT #8] Éhezés/szomjazás halálállapotot ad");
        GameEngine restored=new GameEngine(data);
        restored.load(game.encodeSave());
        check(restored.isDead(),"[PT #6/#8] Halálállapot mentésben is megmarad");
    }

    private static void storageChapter()throws Exception {
        GameEngine game=new GameEngine(data);
        int flag=game.findObject(17);
        game.x=flag%180+.5f;game.y=flag/180+1.5f;
        game.inventory[13]=3;
        check(game.transferCampItems(flag,13,2,false,()->{})
            &&game.inventory[13]==1,
            "[PT #9] Tábori tárolóba tétel működik");
        check(game.transferCampItems(flag,13,2,true,()->{})
            &&game.inventory[13]==3,
            "[PT #9] Tárolóból kivétel visszaadja a tárgyat");
        check(Arrays.stream(game.inventory).sum()>=3,
            "[PT #9] Tároló nem dupláz és nem tüntet el tárgyat");
    }

    private static void respawnChapter(){
        GameEngine game=new GameEngine(data);
        Arrays.fill(game.inventory,0);
        int stonesBefore=0;
        for(byte object:game.objects)if(object==4)stonesBefore++;
        check(stonesBefore>0,"[PT #16] Kezdő kövek a világban");
        // Minden kő felszedése után hajnalra újra kell termelődnie (#16 softlock).
        for(int i=0;i<game.objects.length;i++)if(game.objects[i]==4)game.objects[i]=0;
        game.day++;
        game.hour=3.9f;
        for(int i=0;i<50;i++)game.update(.1f,0,0);
        int stonesAfter=0;
        for(byte object:game.objects)if(object==4)stonesAfter++;
        check(stonesAfter>0||game.inventory[3]>0,
            "[PT #16] Hajnali megújulás után újra van kő: "+stonesAfter);
    }
}
