package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** Gameplay expansion stage 1: quest catalog, chains, claims, CSV9 saves. */
public final class QuestChecks {
    private static int checks;
    private static void check(boolean ok,String what){
        checks++;if(!ok)throw new AssertionError(what);
    }
    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));

        // Catalog shape: 3 chains, >=15 side, >=5 secret, stable unique ids, HU+EN.
        Set<String> ids=new HashSet<>(),chains=new HashSet<>();
        int side=0,secret=0,main=0;
        for(QuestCatalog.Def d:QuestCatalog.DEFS){
            check(ids.add(d.id()),"duplicate quest id "+d.id());
            check(!d.titleHu().isEmpty()&&!d.titleEn().isEmpty()
                &&!d.descHu().isEmpty()&&!d.descEn().isEmpty(),"HU/EN text "+d.id());
            check(d.target()>0&&d.rewardCount()>0,"target/reward "+d.id());
            check(d.rewardItem()>=0&&d.rewardItem()<120,"reward item "+d.id());
            if(!d.prereq().isEmpty())
                check(QuestCatalog.indexOf(d.prereq())>=0,"prereq exists "+d.id());
            switch(d.kind()){
                case "main"->{main++;chains.add(d.chain());}
                case "side"->side++;
                case "secret"->secret++;
                default->check(false,"kind "+d.kind());
            }
        }
        check(chains.size()>=3,"at least 3 chains: "+chains);
        check(main>=12,"chain quests "+main);
        check(side>=15,"side quests "+side);
        check(secret>=5,"secret quests "+secret);

        // Chain gating: later steps inactive until prerequisite completes.
        QuestManager q=new QuestManager();
        int log=QuestCatalog.indexOf("expedition_log");
        int camp=QuestCatalog.indexOf("expedition_camp");
        check(q.active(log)&&!q.active(camp),"chain gating");
        q.record(QuestManager.EV_STORY,16);
        check(!q.done(camp),"camp blocked before log");
        q.record(QuestManager.EV_STORY,2);
        check(q.done(log)&&q.active(camp),"log done unlocks camp");
        q.record(QuestManager.EV_STORY,16);
        check(q.done(camp),"camp done after unlock");
        // Secret visibility.
        int machete=QuestCatalog.indexOf("secret_machete");
        check(!q.visible(machete),"secret hidden");
        q.record(QuestManager.EV_PICKUP,96);
        check(q.visible(machete)&&q.done(machete),"secret revealed on completion");
        // Encode/decode round trip + validation.
        QuestManager restored=new QuestManager();
        restored.decode(q.encode());
        check(restored.done(log)&&restored.done(camp)&&restored.done(machete),"decode round trip");
        boolean rejected=false;
        try{restored.decode(new int[]{1,0,0,2});}catch(IllegalArgumentException e){rejected=true;}
        check(rejected,"claimed-before-done rejected");

        // Engine: QA entry, one-time claim, save/load keeps quest state (CSV9).
        GameEngine game=new GameEngine(data);
        check(game.quests.isDefault(),"fresh quests default");
        byte[] oldSave=game.encodeSave();
        check(new java.io.DataInputStream(new java.io.ByteArrayInputStream(oldSave)).readInt()
            !=0x43535639,"untouched save is not CSV9");
        GameEngine fromOld=new GameEngine(data);
        fromOld.load(oldSave);
        check(fromOld.quests.isDefault(),"old save loads with quest defaults");
        game.startQaQuests(()->{});
        int first=QuestCatalog.indexOf("expedition_log");
        check(game.quests.canClaim(first),"QA first chain quest claimable");
        int mangoBefore=game.inventory[0];
        String claim=game.claimQuestReward(first,()->{});
        check(claim.contains("+2"),"claim grants reward: "+claim);
        check(game.inventory[0]==mangoBefore+2,"reward in inventory");
        String again=game.claimQuestReward(first,()->{});
        check(again.contains("nincs"),"second claim refused");
        check(game.inventory[0]==mangoBefore+2,"no double reward");
        byte[] save=game.encodeSave();
        check(new java.io.DataInputStream(new java.io.ByteArrayInputStream(save)).readInt()
            ==0x43535639,"quest state writes CSV9");
        GameEngine loaded=new GameEngine(data);
        loaded.load(save);
        check(loaded.quests.done(first)&&loaded.quests.claimed(first),"CSV9 quest state restored");
        check(loaded.inventory[0]==mangoBefore+2,"CSV9 inventory restored");
        // Failed save rolls the claim back.
        int second=QuestCatalog.indexOf("lighthouse_ruins");
        check(loaded.quests.canClaim(second),"second chain claimable after load");
        boolean threw=false;
        try{loaded.claimQuestReward(second,()->{throw new java.io.IOException("disk");});}
        catch(java.io.IOException e){threw=true;}
        check(threw&&loaded.quests.canClaim(second),"failed save rolls claim back");

        // Save exactly what was committed, without giving autosave a second chance.
        GameEngine daily=new GameEngine(data);
        daily.inventory[0]=6;
        int meals=QuestCatalog.indexOf("side_eat"),routine=QuestCatalog.indexOf("side_daily");
        int slot=0;
        for(daily.day=1;daily.day<=10&&daily.dailyTaskId(0)!=GameEngine.DAILY_EAT;daily.day++){}
        check(daily.day<=10,"meal daily available");
        byte[][] committed=new byte[1][];
        for(int count=1;count<=2;count++){
            daily.eatAndSave(0,()->committed[0]=daily.encodeSave());
            GameEngine reopened=new GameEngine(data);
            reopened.load(committed[0]);
            check(reopened.quests.progress(meals)==count,"meal and quest commit together");
            check(reopened.expansion.eats==count,"meal counter persisted");
            check(reopened.dailyTaskProgress(slot)==count,"meal and daily commit together");
        }
        daily.claimDailyTask(slot,()->committed[0]=daily.encodeSave());
        daily.load(committed[0]);
        check(daily.dailyTaskClaimed(slot)&&daily.quests.progress(routine)==1,"claim and routine commit together");
        int tile=(int)daily.y*180+(int)daily.x+1;
        daily.objects[tile]=4;
        daily.selected=tile;
        int stones=QuestCatalog.indexOf("side_stones");
        for(int retry=0;retry<2;retry++){
            boolean failed=false;
            try{daily.interact(()->{throw new java.io.IOException("disk");});}
            catch(java.io.IOException e){failed=true;}
            check(failed&&daily.quests.progress(stones)==0&&daily.objects[tile]==4,"failed pickup rolls back");
            check(daily.expansion.pickups==0,"failed pickup restores counter");
        }
        daily.interact(()->committed[0]=daily.encodeSave());
        daily.load(committed[0]);
        check(daily.quests.progress(stones)==1,"retried pickup counted once");
        Set<String> labels=new HashSet<>();
        daily.inventory[14]=1;
        daily.startQaReefAdventure(()->{});
        for(int day=1;day<=10;day++){
            daily.day=day;
            daily.ensureDailyTasks();
            labels.add(daily.dailyTaskLabel(0));
        }
        check(labels.size()==10&&!labels.contains(""),"ten different daily labels");
        // Event hooks advance side quests.
        GameEngine hooks=new GameEngine(data);
        hooks.recordQuestEvent(QuestManager.EV_EAT,-1);
        hooks.recordQuestEvent(QuestManager.EV_EAT,-1);
        int eat=QuestCatalog.indexOf("side_eat");
        check(hooks.quests.progress(eat)==2,"eat hook progress");
        for(int i=0;i<10;i++)hooks.recordQuestEvent(QuestManager.EV_PICKUP,3);
        check(hooks.quests.done(QuestCatalog.indexOf("side_stones")),"stone side quest done");
        System.out.println("QuestChecks OK "+checks);
    }
}
