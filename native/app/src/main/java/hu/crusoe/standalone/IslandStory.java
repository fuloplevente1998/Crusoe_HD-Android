package hu.crusoe.standalone;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

import hu.crusoe.standalone.GameEngine.Area;
import hu.crusoe.standalone.GameEngine.SaveCommit;

import static hu.crusoe.standalone.GameEngine.*;

/** Story transitions, quest events and daily tasks. */
final class IslandStory {
    private final GameEngine game;

    IslandStory(GameEngine game){
        this.game=game;
    }

    int storyFlags;
    int dailyDay;
    final int[] dailyTask={-1,-1};
    final int[] dailyProgress=new int[2];
    int dailyClaimed;

    /** Feed a gameplay event to quests (and matching daily types). */
    void recordQuestEvent(int event,int item){
        game.islands.event(event,item);
        switch(event){
            case QuestManager.EV_PICKUP->game.expansion.countPickup();
            case QuestManager.EV_CRAFT->game.expansion.countCraft(item);
            case QuestManager.EV_EAT->game.expansion.countEat();
            case QuestManager.EV_REST->game.expansion.countRest();
            case QuestManager.EV_SAIL->game.expansion.countSail();
            case QuestManager.EV_MINIGAME->game.expansion.countMinigame();
            default->{}
        }
        game.homestead.challenge.event(event,item);
        int completed=game.quests.record(event,item);
        if(completed>0)game.say("Küldetés teljesítve! A Naplóban veheted át a jutalmat.");
        switch(event){
            case QuestManager.EV_CRAFT->recordDailyEvent(DAILY_CRAFT);
            case QuestManager.EV_EAT->recordDailyEvent(DAILY_EAT);
            case QuestManager.EV_REST->recordDailyEvent(DAILY_REST);
            case QuestManager.EV_SAIL->recordDailyEvent(DAILY_SAIL);
            case QuestManager.EV_PICKUP->recordDailyEvent(DAILY_PICKUP);
            case QuestManager.EV_MINIGAME->recordDailyEvent(DAILY_MINIGAME);
            case QuestManager.EV_COVE,QuestManager.EV_REEF,QuestManager.EV_FOG->recordDailyEvent(DAILY_VISIT);
            default->{}
        }
    }
    void checkSelfSufficient(){
        if(game.expansion.endgame(ExpansionState.END_SELF_SUFFICIENT))return;
        boolean shelter=false,collector=false,chest=false,rack=false;
        for(byte[] world:new byte[][]{game.objects,game.coveObjects,game.reefObjects,game.fogObjects})
            for(byte b:world){
                int id=(b&255)-1;
                if(id==ExpansionCatalog.SHELTER)shelter=true;
                if(id==ExpansionCatalog.RAIN_COLLECTOR)collector=true;
                if(id==ExpansionCatalog.BIG_CHEST)chest=true;
                if(id==ExpansionCatalog.DRYING_RACK)rack=true;
            }
        if(shelter&&collector&&chest&&rack){
            game.expansion.endgameFlags|=ExpansionState.END_SELF_SUFFICIENT;
            recordQuestEvent(QuestManager.EV_ENDGAME,ExpansionState.END_SELF_SUFFICIENT);
            game.say("Önellátó tábor: menedék, vízgyűjtő, láda és szárítóállvány is kész.");
        }
    }
    String expeditionRequirement(){
        if(game.inventory[ExpansionCatalog.EXPEDITION_PACK]>0)return "";
        boolean food=game.inventory[ExpansionCatalog.DRIED_FISH]>0
            ||game.inventory[ExpansionCatalog.SMOKED_FISH]>0
            ||game.inventory[ExpansionCatalog.PRESERVED_FRUIT]>0;
        boolean drink=game.inventory[ExpansionCatalog.WATER_SKIN]>0
            ||game.inventory[ExpansionCatalog.RAINWATER]>0;
        boolean light=game.inventory[ExpansionCatalog.LANTERN]>0
            ||game.inventory[ExpansionCatalog.NAV_KIT]>0;
        if(food&&drink&&light)return "";
        return "Az expedícióhoz készíts Expedíciós csomagot, vagy vigyél tartós élelmet, vizet és lámpást.";
    }
    /** Reef harbor -> Fog Island, with preparation; return is always free. */
    String sailToFogIsland(SaveCommit save)throws IOException {
        if(!game.inReef()||!game.near(QuietReef.HARBOR_TILE,1.8f))
            return "Az expedíció a Csendes-zátony kikötőjéből indul.";
        if(WeatherSystem.sailingBlocked(game.weather()))
            return "Viharban nem indul expedíció. Várd meg a csendesebb időt.";
        if(WeatherSystem.needsLight(game.weather())
            &&game.inventory[ExpansionCatalog.LANTERN]==0
            &&game.inventory[ExpansionCatalog.NAV_KIT]==0
            &&game.inventory[ExpansionCatalog.EXPEDITION_PACK]==0)
            return "Ködben lámpás vagy hajózási készlet kell az expedícióhoz.";
        String need=expeditionRequirement();
        if(!need.isEmpty())return need;
        Area previousArea=game.area;float previousX=game.x,previousY=game.y;
        int previousDirection=game.direction,previousSelected=game.selected;
        StorySnapshot before=storySnapshot();
        int[] previousInventory=game.inventory.clone();
        if(game.inventory[ExpansionCatalog.EXPEDITION_PACK]>0)
            game.inventory[ExpansionCatalog.EXPEDITION_PACK]--;
        else{
            if(game.inventory[ExpansionCatalog.DRIED_FISH]>0)game.inventory[ExpansionCatalog.DRIED_FISH]--;
            else if(game.inventory[ExpansionCatalog.SMOKED_FISH]>0)game.inventory[ExpansionCatalog.SMOKED_FISH]--;
            else game.inventory[ExpansionCatalog.PRESERVED_FRUIT]--;
            if(game.inventory[ExpansionCatalog.RAINWATER]>0)game.inventory[ExpansionCatalog.RAINWATER]--;
        }
        game.area=Area.FOG;game.afloat=false;
        game.x=FogIsland.ARRIVAL_X+.5f;game.y=FogIsland.ARRIVAL_Y+.5f;
        game.direction=3;game.selected=-1;game.stop();
        game.expansion.countExpedition();
        game.expansion.endgameFlags|=ExpansionState.END_FOG_VISITED;
        game.expansion.visitArea(Area.FOG.saveId);
        recordQuestEvent(QuestManager.EV_FOG,-1);
        recordQuestEvent(QuestManager.EV_SAIL,-1);
        try{save.commit();}
        catch(IOException e){
            game.area=previousArea;game.x=previousX;game.y=previousY;
            game.direction=previousDirection;game.selected=previousSelected;
            storyRestore(before);
            System.arraycopy(previousInventory,0,game.inventory,0,game.inventory.length);
            throw e;
        }
        String arrival="Ködön át érkeztél a Ködsziget kikötőjébe. Nyugatra erdő, északkeletre sziklás magaslat és világítótorony látszik. A visszaút innen mindig nyitva áll.";
        game.say(arrival);return arrival;
    }
    String returnFromFogIsland(SaveCommit save)throws IOException {
        if(!game.inFog()||!game.near(FogIsland.HARBOR_TILE,1.8f))
            return "A visszaút a Ködsziget kikötőjéből indul.";
        Area previousArea=game.area;float previousX=game.x,previousY=game.y;
        int previousDirection=game.direction,previousSelected=game.selected;
        StorySnapshot before=storySnapshot();
        game.islands.departed();
        game.area=Area.REEF;game.afloat=false;
        game.x=QuietReef.ARRIVAL_X+.5f;game.y=QuietReef.ARRIVAL_Y+.5f;
        game.direction=3;game.selected=-1;game.stop();
        recordQuestEvent(QuestManager.EV_REEF,-1);
        try{save.commit();}
        catch(IOException e){
            game.area=previousArea;game.x=previousX;game.y=previousY;
            game.direction=previousDirection;game.selected=previousSelected;
            storyRestore(before);
            throw e;
        }
        String back="Visszaértél a Csendes-zátony kikötőjébe.";
        game.say(back);return back;
    }
    String repairLighthouse(SaveCommit save)throws IOException {
        if(!game.inFog()||!game.near(FogIsland.LIGHTHOUSE_TILE,1.8f))
            return "A világítótorony a Ködsziget északkeleti magaslatán áll.";
        if(game.expansion.endgame(ExpansionState.END_LIGHTHOUSE))
            return "A világítótorony már működik.";
        int[][] needed={{ExpansionCatalog.SIGNAL_PART,1},
            {ExpansionCatalog.LIGHTHOUSE_LENS,1},{ExpansionCatalog.CHARCOAL,2},
            {ExpansionCatalog.RESIN,1}};
        java.util.ArrayList<String> missing=new java.util.ArrayList<>();
        for(int[] part:needed)if(game.inventory[part[0]]<part[1])
            missing.add((part[1]-game.inventory[part[0]])+" × "+game.data.items[part[0]].name);
        if(!missing.isEmpty())
            return "A világítótoronyhoz hiányzik: "+String.join(", ",missing);
        StorySnapshot before=storySnapshot();
        int[] previousInventory=game.inventory.clone();
        for(int[] part:needed)game.inventory[part[0]]-=part[1];
        game.expansion.endgameFlags|=ExpansionState.END_LIGHTHOUSE;
        // The repair's charcoal fills the lamp: it starts lit, then needs tending.
        game.expansion.nova[Nova.LIGHT_DAY]=game.day;
        game.expansion.nova[Nova.LIGHT_FUEL]=3;
        recordQuestEvent(QuestManager.EV_ENDGAME,ExpansionState.END_LIGHTHOUSE);
        try{save.commit();}
        catch(IOException e){
            storyRestore(before);
            System.arraycopy(previousInventory,0,game.inventory,0,game.inventory.length);
            throw e;
        }
        String done="A világítótorony fénye újra forog a köd fölött.";
        game.say(done);return done;
    }
    /** Repaired and burning: it lights the nights of Fog Island. */
    boolean beaconLit(){return game.expansion.endgame(ExpansionState.END_LIGHTHOUSE)&&lighthouseFuel()>0;}
    /** Fuel left in the lamp, in days: what tending stored, less the days since. A tower repaired before
     *  there was any tending burns on until he first tends it. */
    int lighthouseFuel(){
        int day=game.expansion.nova[Nova.LIGHT_DAY];
        if(day<=0)return game.expansion.endgame(ExpansionState.END_LIGHTHOUSE)?1:0;
        return Math.max(0,game.expansion.nova[Nova.LIGHT_FUEL]-(game.day-day));
    }
    /** The keeper's round: charcoal in the lamp and a clean lens buy three more nights of light. */
    String tendLighthouse(SaveCommit save)throws IOException {
        if(!game.inFog()||!game.near(FogIsland.LIGHTHOUSE_TILE,1.8f))
            return "A világítótorony a Ködsziget északkeleti magaslatán áll.";
        if(!game.expansion.endgame(ExpansionState.END_LIGHTHOUSE))
            return "Előbb állítsd helyre a világítótornyot.";
        if(lighthouseFuel()>=3)return "A lámpa tele van, a lencse tiszta. A torony ma éjjel is világít.";
        // Wax burns in the lamp as well as charcoal.
        int fuel=game.inventory[ExpansionCatalog.CHARCOAL]>0?ExpansionCatalog.CHARCOAL:ExpansionCatalog.WAX;
        if(game.inventory[fuel]<1)return "A torony gondozásához faszén vagy viasz kell a lámpába.";
        int previousDay=game.expansion.nova[Nova.LIGHT_DAY],previousFuel=game.expansion.nova[Nova.LIGHT_FUEL];
        game.inventory[fuel]--;
        game.expansion.nova[Nova.LIGHT_DAY]=game.day;
        game.expansion.nova[Nova.LIGHT_FUEL]=3;
        try{save.commit();}
        catch(IOException e){
            game.inventory[fuel]++;
            game.expansion.nova[Nova.LIGHT_DAY]=previousDay;
            game.expansion.nova[Nova.LIGHT_FUEL]=previousFuel;
            throw e;
        }
        String done=fuel==ExpansionCatalog.WAX?"Viaszt tettél a lámpába és letörölted a lencsét. A torony három éjjelen át világít."
            :"Faszenet tettél a lámpába és letörölted a lencsét. A torony három éjjelen át világít.";
        game.say(done);return done;
    }
    String signalRescueShip(SaveCommit save)throws IOException {
        if(!game.inFog()||!game.near(FogIsland.LIGHTHOUSE_TILE,1.8f))
            return "A jelzést a Ködsziget világítótornyából adhatod.";
        if(!game.expansion.endgame(ExpansionState.END_LIGHTHOUSE))
            return "Előbb állítsd helyre a világítótornyot.";
        if(game.expansion.endgame(ExpansionState.END_RESCUE_SIGNAL))
            return "A mentőhajó már tudja, hol keressen. A játék folytatódhat.";
        StorySnapshot before=storySnapshot();
        game.expansion.endgameFlags|=ExpansionState.END_RESCUE_SIGNAL;
        recordQuestEvent(QuestManager.EV_ENDGAME,ExpansionState.END_RESCUE_SIGNAL);
        try{save.commit();}
        catch(IOException e){storyRestore(before);throw e;}
        String done="Jelzést adtál a világítótoronyból. A mentőhajó úton van; addig is szabadon játszhatsz tovább.";
        game.say(done);return done;
    }
    String drinkSpring(SaveCommit save)throws IOException {
        if(!game.inFog()||!FogIsland.nearSpring((int)game.x,(int)game.y))
            return "Az édesvízi forrás a Ködsziget közepén van.";
        float previousWater=game.water;
        game.water=100;
        try{save.commit();}
        catch(IOException e){game.water=previousWater;throw e;}
        game.quests.hear(QuestManager.EV_EAT,ExpansionCatalog.RAINWATER);
        game.deed.swallow(ExpansionCatalog.RAINWATER,true);
        return "Ittál a forrásból. A vized feltöltődött.";
    }
    String chooseEndless(SaveCommit save)throws IOException {
        if(game.expansion.endgame(ExpansionState.END_ENDLESS))
            return "A végtelen túlélés már aktív.";
        ExpansionState.Snapshot before=game.expansion.snapshot();
        game.expansion.endgameFlags|=ExpansionState.END_ENDLESS;
        try{save.commit();}
        catch(IOException e){game.expansion.restore(before);throw e;}
        return "Végtelen túlélés: a történet után is folytatódik a játék, a mentésed megmarad.";
    }
    int explorationPercent(){
        int score=game.expansion.placesVisited()*10
            +Math.min(40,game.quests.completedCount())
            +(game.expansion.endgame(ExpansionState.END_TREASURE)?10:0)
            +(game.expansion.endgame(ExpansionState.END_LIGHTHOUSE)?10:0)
            +(game.expansion.endgame(ExpansionState.END_SELF_SUFFICIENT)?10:0);
        return Math.min(100,score);
    }
    /** QA-only: Fog Island ready to test, with expedition supplies. */
    String startQaFogIsland(SaveCommit save)throws IOException {
        ExpansionState.Snapshot before=game.expansion.snapshot();
        Area previousArea=game.area;float previousX=game.x,previousY=game.y;
        int[] previousInventory=game.inventory.clone();
        game.inventory[ExpansionCatalog.EXPEDITION_PACK]++;
        game.inventory[ExpansionCatalog.LANTERN]++;
        game.expansion.weatherOverride=WeatherSystem.FOG;
        game.area=Area.FOG;game.afloat=false;game.visitedCove=true;
        game.x=FogIsland.ARRIVAL_X+.5f;game.y=FogIsland.ARRIVAL_Y+.5f;
        game.direction=3;game.selected=-1;game.stop();
        game.expansion.endgameFlags|=ExpansionState.END_FOG_VISITED;
        game.expansion.visitArea(Area.FOG.saveId);
        try{save.commit();}
        catch(IOException e){
            game.expansion.restore(before);game.area=previousArea;game.x=previousX;game.y=previousY;
            System.arraycopy(previousInventory,0,game.inventory,0,game.inventory.length);
            throw e;
        }
        return "Teszt: Ködsziget, ködös idővel és expedíciós csomaggal.";
    }
    /** QA-only: storm weather plus endgame goals near completion. */
    String startQaWeatherEndgame(SaveCommit save)throws IOException {
        ExpansionState.Snapshot before=game.expansion.snapshot();
        int[] previousInventory=game.inventory.clone();
        game.expansion.weatherOverride=WeatherSystem.STORM;
        game.inventory[ExpansionCatalog.SIGNAL_PART]++;
        game.inventory[ExpansionCatalog.LIGHTHOUSE_LENS]++;
        game.inventory[ExpansionCatalog.CHARCOAL]+=2;
        game.inventory[ExpansionCatalog.RESIN]++;
        try{save.commit();}
        catch(IOException e){
            game.expansion.restore(before);
            System.arraycopy(previousInventory,0,game.inventory,0,game.inventory.length);
            throw e;
        }
        return "Teszt: vihar és végjáték-alkatrészek előkészítve.";
    }
    String claimQuestReward(int index,SaveCommit save)throws IOException {
        if(index<0||index>=QuestCatalog.DEFS.length||!game.quests.canClaim(index))
            return "Ehhez a küldetéshez nincs átvehető jutalom.";
        QuestCatalog.Def def=QuestCatalog.DEFS[index];
        if(game.inventory[def.rewardItem()]+def.rewardCount()>MAX_ITEM_AMOUNT)
            return "A jutalom nem fér a tarisznyádba: "+game.data.items[def.rewardItem()].name;
        QuestManager.Snapshot before=game.quests.snapshot();
        game.quests.markClaimed(index);
        game.inventory[def.rewardItem()]+=def.rewardCount();
        try{save.commit();}
        catch(IOException e){
            game.quests.restore(before);
            game.inventory[def.rewardItem()]-=def.rewardCount();
            throw e;
        }
        return "Küldetésjutalom: +"+def.rewardCount()+" "+game.data.items[def.rewardItem()].name;
    }
    /** QA-only: make quest chains testable without a full playthrough. */
    String startQaQuests(SaveCommit save)throws IOException {
        QuestManager.Snapshot before=game.quests.snapshot();
        // Complete the first quest of each chain ready-to-claim, sync story.
        for(String id:new String[]{"expedition_log","lighthouse_ruins","storm_cargo"}){
            int i=QuestCatalog.indexOf(id);
            game.quests.record(QuestCatalog.DEFS[i].event(),QuestCatalog.DEFS[i].item());
        }
        game.quests.syncStory(storyFlags);
        try{save.commit();}
        catch(IOException e){game.quests.restore(before);throw e;}
        return "Teszt: küldetések előkészítve. Nyisd meg a Naplót.";
    }

    boolean storyHas(int flag){return (storyFlags&flag)!=0;}
    int storyFlags(){return storyFlags;}

    // Progress and its completion notice belong to the same transaction as the action.
    record StorySnapshot(int flags,int dailyDay,int[] tasks,int[] progress,int claimed,
                                 QuestManager.Snapshot quests,ExpansionState.Snapshot expansion,int[] islands,CampLife.Snapshot life,String notice,int revision) {}
    StorySnapshot storySnapshot(){
        return new StorySnapshot(storyFlags,dailyDay,dailyTask.clone(),dailyProgress.clone(),dailyClaimed,
            game.quests.snapshot(),game.expansion.snapshot(),game.islands.state.clone(),game.life.snapshot(),game.notice,game.noticeRevision);
    }
    /** Runs a change of the story and saves it; when the save fails everything is as before. */
    void savingStory(Runnable change,Runnable undo,SaveCommit save)throws IOException {
        StorySnapshot before=storySnapshot();
        change.run();
        try {
            save.commit();
        }catch(IOException e){
            undo.run();storyRestore(before);
            throw e;
        }
    }
    void storyRestore(StorySnapshot snapshot){
        storyFlags=snapshot.flags();dailyDay=snapshot.dailyDay();
        System.arraycopy(snapshot.tasks(),0,dailyTask,0,2);
        System.arraycopy(snapshot.progress(),0,dailyProgress,0,2);
        dailyClaimed=snapshot.claimed();
        game.quests.restore(snapshot.quests());
        game.expansion.restore(snapshot.expansion());
        game.islands.restore(snapshot.islands());game.life.restore(snapshot.life());
        game.notice=snapshot.notice();game.noticeRevision=snapshot.revision();
    }

    /** Two optional tasks per game day, from activities already available. */
    void ensureDailyTasks(){
        if(dailyDay==game.day)return;
        dailyDay=game.day;dailyClaimed=0;
        Arrays.fill(dailyProgress,0);Arrays.fill(dailyTask,-1);
        ArrayList<Integer> available=new ArrayList<>();
        available.add(DAILY_STONE);
        if(game.inventory[14]>0)available.add(DAILY_FISHING);
        if(game.inventory[3]>0)available.add(DAILY_COCONUT);
        available.add(DAILY_CRAFT);available.add(DAILY_EAT);
        available.add(DAILY_REST);available.add(DAILY_PICKUP);
        if(game.visitedCove||storyHas(STORY_REEF_STARTED)){
            available.add(DAILY_SAIL);available.add(DAILY_VISIT);
        }
        available.add(DAILY_MINIGAME);
        int start=available.isEmpty()?0:Math.floorMod(game.day,available.size());
        for(int i=0;i<Math.min(2,available.size());i++)
            dailyTask[i]=available.get((start+i)%available.size());
    }
    int dailyTaskCount(){ensureDailyTasks();return dailyTask[1]<0?(dailyTask[0]<0?0:1):2;}
    int dailyTaskId(int slot){ensureDailyTasks();return dailyTask[slot];}
    int dailyTaskTarget(int slot){
        return switch(dailyTask[slot]){
            case DAILY_STONE,DAILY_PICKUP->3;
            case DAILY_EAT->2;
            default->1;
        };
    }
    int dailyTaskProgress(int slot){ensureDailyTasks();return dailyProgress[slot];}
    boolean dailyTaskClaimed(int slot){ensureDailyTasks();return (dailyClaimed&(1<<slot))!=0;}
    String dailyTaskLabel(int slot){
        return switch(dailyTask[slot]){
            case DAILY_STONE->"Gyűjts 3 követ";
            case DAILY_FISHING->"Fogj halat horgászbottal";
            case DAILY_COCONUT->"Verj le kókuszt dobálással";
            case DAILY_CRAFT->"Készíts egy tárgyat";
            case DAILY_EAT->"Egyél kétszer";
            case DAILY_REST->"Pihenj egyet";
            case DAILY_SAIL->"Szállj tutajra";
            case DAILY_PICKUP->"Gyűjts 3 tárgyat";
            case DAILY_MINIGAME->"Nyerj egy minijátékot";
            case DAILY_VISIT->"Látogass meg egy másik területet";
            default->"";
        };
    }
    void recordDailyEvent(int kind){
        ensureDailyTasks();
        for(int slot=0;slot<2;slot++)
            if(dailyTask[slot]==kind&&dailyProgress[slot]<dailyTaskTarget(slot))
                dailyProgress[slot]++;
    }
    String claimDailyTask(int slot,SaveCommit save)throws IOException {
        ensureDailyTasks();
        if(slot<0||slot>1||dailyTask[slot]<0)return "Nincs ilyen napi feladat.";
        if(dailyTaskClaimed(slot))return "A napi feladat jutalmát már átvetted.";
        if(dailyProgress[slot]<dailyTaskTarget(slot))return "A napi feladat még nincs kész.";
        if(game.inventory[0]>=MAX_ITEM_AMOUNT)return "A jutalom nem fér a tarisznyádba: Mangó";
        StorySnapshot before=storySnapshot();
        dailyClaimed|=1<<slot;game.inventory[0]++;
        recordQuestEvent(QuestManager.EV_DAILY,slot);
        try {
            save.commit();
        }catch(IOException e){
            storyRestore(before);game.inventory[0]--;
            throw e;
        }
        return "Napi feladat kész: +1 Mangó";
    }

    /**
     * QA-only entry: starts the reef finale on a fresh continuation state
     * without playing the classic ending first. Only reachable from the
     * .qatest package (see GameActivity.qaBuild); the classic save and
     * the normal story rules are untouched.
     */
    String startQaReefAdventure(SaveCommit save)throws IOException {
        if(storyHas(STORY_REEF_STARTED))return "A Csendes-zátony kalandja már elkezdődött.";
        storyFlags|=STORY_CLASSIC_DONE;
        return startReefAdventure(save);
    }

    String startReefAdventure(SaveCommit save)throws IOException {
        if(storyHas(STORY_REEF_STARTED))return "A Csendes-zátony kalandja már elkezdődött.";
        if(!storyHas(STORY_CLASSIC_DONE)&&!game.voyageCompleted())
            return "Előbb fejezd be a kalózhajót a klasszikus befejezéshez.";
        Area previousArea=game.area;
        float previousX=game.x,previousY=game.y;
        int previousSelected=game.selected,previousDirection=game.direction,previousFacing=game.spriteFacing;
        boolean previousAfloat=game.afloat,previouslyVisited=game.visitedCove;
        StorySnapshot before=storySnapshot();
        storyFlags|=STORY_CLASSIC_DONE|STORY_REEF_STARTED;
        game.enterReef();
        ensureDailyTasks();
        recordQuestEvent(QuestManager.EV_REEF,-1);
        try {
            save.commit();
        }catch(IOException e){
            game.area=previousArea;game.x=previousX;game.y=previousY;game.selected=previousSelected;
            game.direction=previousDirection;game.spriteFacing=previousFacing;
            game.afloat=previousAfloat;game.visitedCove=previouslyVisited;
            storyRestore(before);
            throw e;
        }
        String arrival="Füstöt láttam a zátony mögött. Mire a partra értem, már elült. "
            +"A Csendes-zátony kikötőpartján állsz; az elhagyott tábor nyugat felé van.";
        game.say(arrival);
        return arrival;
    }

    /** Context story action near the signal site, the log or the harbor. */
    int storyAction(){
        if(game.afloat||game.isDead())return 0;
        if(game.inCove()&&storyHas(STORY_COVE_LANDED)&&!storyHas(STORY_COVE_LOG)
                &&game.near(DriftwoodCove.LOG_PAGE_TILE,1.8f))return 4;
        if(game.inFog()){
            if(game.near(FogIsland.LIGHTHOUSE_TILE,1.8f)){
                if(!game.expansion.endgame(ExpansionState.END_LIGHTHOUSE))return 10;
                // The rescue ship never has to wait for the lamp.
                return lighthouseFuel()<=1&&game.expansion.endgame(ExpansionState.END_RESCUE_SIGNAL)?13:11;
            }
            if(FogIsland.nearSpring((int)game.x,(int)game.y))return 12;
            if(game.near(FogIsland.HARBOR_TILE,1.8f))return 9;
            return 0;
        }
        if(!game.inReef())return game.finds.action()>0||!game.inIsland()?game.finds.action():game.homestead.action();
        if(storyHas(STORY_ANSWER_SEEN)&&game.near(QuietReef.HARBOR_TILE,1.8f)
            &&(storyHas(STORY_STAY)||storyHas(STORY_HOME)))return 8;
        if(!storyHas(STORY_SIGNAL_LIT)&&game.near(QuietReef.SIGNAL_TILE,1.8f))return 1;
        if(!game.reefShortcutOpen&&game.near(QuietReef.SHORTCUT_NORTH_TILE,1.8f))return 2;
        if(storyHas(STORY_ANSWER_SEEN)&&!storyHas(STORY_HOME)){
            if(!storyHas(STORY_PATH_CAMP)&&game.near(QuietReef.CAMP_TILE,1.8f))return 5;
            if(!storyHas(STORY_PATH_HARBOR)&&game.near(QuietReef.HARBOR_TILE,1.8f))return 6;
            if(!storyHas(STORY_PATH_SIGNAL)&&game.near(QuietReef.SIGNAL_TILE,1.8f))return 7;
            if(game.near(QuietReef.HARBOR_TILE,1.8f))return 3;
        }
        if(DriftwoodCove.lowTide(game.hour))
            {int pool=nearPool();if(pool>=0&&!poolSearched(pool))return 14;}
        return 0;
    }
    /** The pool beside him, one he has not searched today before all others, or -1. */
    private int nearPool(){
        int found=-1;
        for(int i=0;i<QuietReef.POOL_TILES.length;i++)if(game.near(QuietReef.POOL_TILES[i],1.8f)&&(found<0||poolSearched(found)))found=i;
        return found;
    }
    boolean poolSearched(int pool){
        int[] nova=game.expansion.nova;
        return nova[Nova.POOL_DAY]==game.day&&(nova[Nova.POOLS]>>pool&1)!=0;
    }
    /** What the ebb left in one southern pool: a crab, a clam, a starfish or a shell, once a day each. */
    String gatherPool(SaveCommit save)throws IOException {
        if(!game.inReef())return "Az apálytócsák a Csendes-zátony déli partján vannak.";
        if(!DriftwoodCove.lowTide(game.hour))return "Dagálykor a tócsák víz alatt vannak. Apálykor nézz vissza.";
        int pool=nearPool();
        if(pool<0)return "Menj egy apálytócsa mellé a déli parton.";
        int[] nova=game.expansion.nova;
        int prevDay=nova[Nova.POOL_DAY],prevPools=nova[Nova.POOLS];
        if(poolSearched(pool))return "Ezt a tócsát ma már átkutattad.";
        int[] finds={41,67,73,70};
        int item=finds[(pool+game.day)%finds.length];
        if(game.inventory[item]>=GameEngine.MAX_ITEM_AMOUNT)
            return "Ebből már nem fér több a tarisznyádba: "+game.data.items[item].name;
        if(prevDay!=game.day){nova[Nova.POOL_DAY]=game.day;nova[Nova.POOLS]=0;}
        nova[Nova.POOLS]|=1<<pool;
        game.inventory[item]++;
        try{save.commit();}
        catch(IOException e){nova[Nova.POOL_DAY]=prevDay;nova[Nova.POOLS]=prevPools;game.inventory[item]--;throw e;}
        String done="Az apálytócsában találtad: +1 "+game.data.items[item].name;
        game.say(done);return done;
    }
    String storyActionLabel(){
        return switch(storyAction()){
            case 1->"Jelzőtűz";
            case 2->"Rönk átfordítása";
            case 3->"Döntés";
            case 4->"Hajónapló-lap";
            case 5,6,7->"Megfigyelés";
            case 8->"Expedíció a Ködszigetre";
            case 9->"Visszaút a zátonyra";
            case 10->"Világítótorony javítása";
            case 11->"Mentőhajó jelzése";
            case 12->"Ivás a forrásból";
            case 13->"Torony gondozása";
            case 14->"Apálytócsa";
            case Discoveries.CAVE_ACTION->"Barlang";
            case Discoveries.STASH_ACTION->"Átkutatás";
            case Discoveries.DIG_ACTION->"Ásás";
            default->game.homestead.label();
        };
    }

    String readCoveLog(SaveCommit save)throws IOException {
        if(!game.inCove()||!game.near(DriftwoodCove.LOG_PAGE_TILE,1.8f))
            return "A hajónapló-lap az Uszadék-öböl keleti füves sávján van.";
        if(storyHas(STORY_COVE_LOG))return "A hajónapló-lapot már elolvastad.";
        StorySnapshot before=storySnapshot();
        storyFlags|=STORY_COVE_LOG;
        try {
            save.commit();
        }catch(IOException e){
            storyRestore(before);
            throw e;
        }
        String text="Hajónapló-lap: „Az északi ormok mögött védett kikötő lapul. "
            +"A hajóról csak apálykor látni a jelet.” A Naplóba feljegyeztem.";
        game.say(text);
        return text;
    }

    String openReefShortcut(SaveCommit save)throws IOException {
        if(!game.inReef())return "A rönk a Csendes-zátonyon van.";
        if(game.reefShortcutOpen)return "A rönkös rövidítés már járható.";
        if(!game.near(QuietReef.SHORTCUT_NORTH_TILE,1.8f))
            return "A rönköt a szirt felőli oldalról tudod átfordítani.";
        game.reefShortcutOpen=true;
        try {
            save.commit();
        }catch(IOException e){
            game.reefShortcutOpen=false;
            throw e;
        }
        return "Átfordítottad a rönköt: a rövidítés a kikötő felé járható.";
    }

    String lightSignalFire(SaveCommit save)throws IOException {
        if(!game.inReef())return "A jelzőhely a Csendes-zátony északi szirtjén van.";
        if(storyHas(STORY_SIGNAL_LIT))return "A jelzőtűz már ég.";
        if(!game.near(QuietReef.SIGNAL_TILE,1.8f))return "Menj a szirt jelzőhelyéhez.";
        // The existing fire-making materials, without partial consumption.
        int[][] needed={{7,3},{8,2},{3,2}};
        ArrayList<String> missing=new ArrayList<>();
        for(int[] part:needed)
            if(game.inventory[part[0]]<part[1])
                missing.add((part[1]-game.inventory[part[0]])+" × "+game.data.items[part[0]].name);
        if(!missing.isEmpty())return "A jelzőtűzhöz hiányzik: "+String.join(", ",missing);
        StorySnapshot before=storySnapshot();
        byte previous=game.reefObjects[QuietReef.SIGNAL_TILE];
        for(int[] part:needed)game.inventory[part[0]]-=part[1];
        game.reefObjects[QuietReef.SIGNAL_TILE]=(byte)(CAMPFIRE_ITEM+1);
        storyFlags|=STORY_SIGNAL_LIT|STORY_ANSWER_SEEN;
        try {
            save.commit();
        }catch(IOException e){
            for(int[] part:needed)game.inventory[part[0]]+=part[1];
            game.reefObjects[QuietReef.SIGNAL_TILE]=previous;
            storyRestore(before);
            throw e;
        }
        game.say("A túloldalról fény válaszolt.");
        return "A túloldalról fény válaszolt. A kikötőben dönthetsz: hazatérsz, vagy maradsz még.";
    }

    // Optional side story (new native content, not an original rule):
    // after the answering light, three observation points on existing
    // reef locations, in any order. Going home stays available.
    int glowingPathCount(){
        int count=0;
        if(storyHas(STORY_PATH_CAMP))count++;
        if(storyHas(STORY_PATH_HARBOR))count++;
        if(storyHas(STORY_PATH_SIGNAL))count++;
        return count;
    }
    String observeGlowingPath(SaveCommit save)throws IOException {
        int action=storyAction();
        if(action<5||action>7)return "A megfigyelőpontok a válaszfény után nyílnak meg a zátonyon.";
        int flag=action==5?STORY_PATH_CAMP:action==6?STORY_PATH_HARBOR:STORY_PATH_SIGNAL;
        StorySnapshot before=storySnapshot();
        storyFlags|=flag;
        try {
            save.commit();
        }catch(IOException e){
            storyRestore(before);
            throw e;
        }
        String text=switch(action){
            case 5->"Napló: a tábor kihűlt tűzhelye körül apró, világító kövek sorakoznak nyugat felé. Valaki utat jelölt ki magának a sötétben.";
            case 6->"Napló: a kikötőparton a dagályvonal fölött három lapos kő áll egymásra téve. Aki itt várt, a víz felől várta a fényt.";
            default->"Napló: a szirtről a jelzőtűz fénye és a túloldali válasz egy vonalba esik. A világító ösvény nem út a térképen, hanem ígéret: valaki figyelt.";
        };
        if(glowingPathCount()==3)
            text+=" Mindhárom megfigyelés kész: a Naplóba berajzoltam a világító ösvényt, a tábor dísze lett.";
        game.say(text);
        return text;
    }
    /** QA-only: reef with the answering light already seen. */
    String startQaGlowingPath(SaveCommit save)throws IOException {
        if(!storyHas(STORY_REEF_STARTED)){
            String arrival=startQaReefAdventure(save);
            if(!storyHas(STORY_REEF_STARTED))return arrival;
        }
        if(storyHas(STORY_ANSWER_SEEN))return "A világító ösvény már elérhető.";
        StorySnapshot before=storySnapshot();
        byte previous=game.reefObjects[QuietReef.SIGNAL_TILE];
        game.reefObjects[QuietReef.SIGNAL_TILE]=(byte)(CAMPFIRE_ITEM+1);
        storyFlags|=STORY_SIGNAL_LIT|STORY_ANSWER_SEEN;
        try {
            save.commit();
        }catch(IOException e){
            game.reefObjects[QuietReef.SIGNAL_TILE]=previous;
            storyRestore(before);
            throw e;
        }
        return "Teszt: a válaszfény már megérkezett, a világító ösvény megfigyelőpontjai nyitva vannak.";
    }

    String chooseFinale(boolean home,SaveCommit save)throws IOException {
        if(!game.inReef()||!storyHas(STORY_ANSWER_SEEN))
            return "Előbb gyújts jelzőtüzet a szirten.";
        if(storyHas(STORY_HOME))return "A hazatérés már rögzítve van.";
        if(!game.near(QuietReef.HARBOR_TILE,1.8f))return "A döntéshez térj vissza a kikötőpartra.";
        if(!home&&storyHas(STORY_STAY))return "Már a szabad játékban vagy; később is hazatérhetsz innen.";
        StorySnapshot before=storySnapshot();
        storyFlags|=home?STORY_HOME:STORY_STAY;
        try {
            save.commit();
        }catch(IOException e){
            storyRestore(before);
            throw e;
        }
        String result=home
            ?"A jelzést észrevették. A következő hajó már tudni fogja, hol köthet ki. Ideje hazamennem."
            :"Maradok még a szigeten. A megnyitott helyszínek és a Napló továbbra is működnek; a kikötőben később is hazatérhetsz.";
        game.say(result);
        return result;
    }
}
