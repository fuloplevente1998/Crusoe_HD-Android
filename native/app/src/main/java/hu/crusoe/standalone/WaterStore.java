package hu.crusoe.standalone;

import java.io.IOException;

/**
 * Rain put by for later: the collector holds a little, what runs over goes into the barrel, and an emptied
 * water skin can be filled again. One store for the camp, like its chest: it stays when a collector or a
 * barrel is moved. The three numbers are saved in ExpansionState (slots 36-38).
 */
final class WaterStore {
    static final int COLLECTOR_HOLDS=5, BARREL_HOLDS=20, BARREL=50;
    private final GameEngine game;
    WaterStore(GameEngine game){this.game=game;}

    /** What the time from this hour on brings: a portion for every full hour it rained, asleep or awake. */
    void rain(float hours){
        int from=(int)Math.floor(game.hour),to=(int)Math.floor(game.hour+hours),wet=0;
        for(int h=from;h<to;h++){
            int sky=game.expansion.weatherOverride>=0?game.expansion.weatherOverride
                :WeatherSystem.scheduled(game.day+h/24,WeatherSystem.blockOf(h%24));
            if(sky==WeatherSystem.RAIN||sky==WeatherSystem.STORM)wet++;
        }
        if(wet==0)return;
        boolean collects=false,runsOver=false;
        for(GameEngine.Area area:GameEngine.Area.values()){
            byte[] world=world(area);
            boolean here=false,barrel=false;
            for(int i=0;i<world.length;i++){
                int item=(world[i]&255)-1;
                here|=item==ExpansionCatalog.RAIN_COLLECTOR;
                barrel|=item==BARREL&&!ofTheStory(area,i);
            }
            collects|=here;runsOver|=here&&barrel;
        }
        if(!collects)return;
        int more=Math.min(wet,COLLECTOR_HOLDS-game.expansion.collector);
        game.expansion.collector+=more;
        if(runsOver)game.expansion.barrel=Math.min(BARREL_HOLDS,game.expansion.barrel+wet-more);
    }
    private byte[] world(GameEngine.Area area){
        return switch(area){case ISLAND->game.objects;case COVE->game.coveObjects;case REEF->game.reefObjects;case FOG->game.fogObjects;};
    }
    /** The barrels with a page of the story in them are nobody's water barrel. */
    static boolean ofTheStory(GameEngine.Area area,int tile){
        return area==GameEngine.Area.REEF&&tile==QuietReef.CAMP_BARREL_TILE
            ||area==GameEngine.Area.COVE&&tile==DriftwoodCove.LOG_PAGE_TILE;
    }

    /** A collector, or a barrel of his own. */
    boolean holds(int tile){
        int item=tile<0?-1:game.objectAt(tile);
        return item==ExpansionCatalog.RAIN_COLLECTOR||item==BARREL&&!ofTheStory(game.area,tile);
    }
    int amount(int tile){return !holds(tile)?0:game.objectAt(tile)==BARREL?game.expansion.barrel:game.expansion.collector;}
    /** "3 / 5" for the name over the button. */
    String level(int tile){return amount(tile)+" / "+(game.objectAt(tile)==BARREL?BARREL_HOLDS:COLLECTOR_HOLDS);}
    private void drain(int tile){if(game.objectAt(tile)==BARREL)game.expansion.barrel--;else game.expansion.collector--;}

    /** One portion into the satchel; GameEngine.interact saves it or takes it back. */
    String take(int tile){
        if(amount(tile)==0)return game.objectAt(tile)==BARREL?"A hordó üres. Esőben ide folyik, ami a teli esővízgyűjtőből kicsordul."
            :"Az esővízgyűjtő üres. Esőben óránként egy adag víz gyűlik benne.";
        if(game.inventory[ExpansionCatalog.RAINWATER]>=GameEngine.MAX_ITEM_AMOUNT)return "A tarisznyád tele van esővízzel.";
        drain(tile);
        game.inventory[ExpansionCatalog.RAINWATER]++;
        game.recordQuestEvent(QuestManager.EV_PICKUP,ExpansionCatalog.RAINWATER);
        game.deed.begin(Deed.GET,ExpansionCatalog.RAINWATER,tile,0);
        game.selected=-1;
        return "+1 Esővíz";
    }

    private boolean atSpring(){return game.inFog()&&FogIsland.nearSpring((int)game.x,(int)game.y);}
    /** He has an empty skin and stands beside water that is good to drink. */
    boolean canFill(int tile){
        return game.expansion.emptySkins>0&&!game.isDead()&&!game.afloat()
            &&game.inventory[ExpansionCatalog.WATER_SKIN]<GameEngine.MAX_ITEM_AMOUNT
            &&(atSpring()||amount(tile)>0&&game.near(tile,1.8f));
    }
    /** One skin for one portion; the spring never runs dry. */
    String fill(int tile,GameEngine.SaveCommit save)throws IOException {
        if(!canFill(tile))return "Tömlőt esővízgyűjtőnél, hordónál vagy a Ködsziget forrásánál tölthetsz.";
        ExpansionState.Snapshot before=game.expansion.snapshot();
        if(!atSpring())drain(tile);
        game.expansion.emptySkins--;
        game.inventory[ExpansionCatalog.WATER_SKIN]++;
        try{save.commit();}
        catch(IOException e){game.expansion.restore(before);game.inventory[ExpansionCatalog.WATER_SKIN]--;throw e;}
        game.deed.begin(Deed.GET,ExpansionCatalog.WATER_SKIN,atSpring()?-1:tile,0);
        return "Megtöltötted a víztömlőt.";
    }

    /** Portions the garden can have: from the satchel, or from a barrel that stands on the island. */
    int forGarden(){return game.inventory[ExpansionCatalog.RAINWATER]+(game.expansion.barrel>0&&barrelOnIsland()?game.expansion.barrel:0);}
    void waterGarden(){
        if(game.inventory[ExpansionCatalog.RAINWATER]>0)game.inventory[ExpansionCatalog.RAINWATER]--;
        else game.expansion.barrel--;
    }
    private boolean barrelOnIsland(){
        for(byte b:game.objects)if((b&255)==BARREL+1)return true;
        return false;
    }
}
