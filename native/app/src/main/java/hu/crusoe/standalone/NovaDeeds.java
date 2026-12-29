package hu.crusoe.standalone;

import java.io.IOException;

/**
 * What he does with the second wave out on the main island: the wild hives, the stars, the rope bridges,
 * the salt pan and the trial pot. The rules are in WildHive, StarWatch, RopeBridges and DiscoveryCooking,
 * the state in Nova; here is the button where he stands, and every deed is saved whole or not at all.
 */
final class NovaDeeds {
    static final int HIVE=46, STARS=47, BRIDGE=48;
    /** How near he has to be. */
    static final float REACH=1.8f;
    private final GameEngine game;
    NovaDeeds(GameEngine game){this.game=game;}

    /** The full hive he stands at, or -1. */
    int hive(){
        if(game.inIsland())for(int i=0;i<WildHive.HIVES;i++)if(game.near(WildHive.tile(i),REACH)&&WildHive.ready(game,i))return i;
        return -1;
    }
    /** The gorge without a bridge he stands at, or -1. */
    int gorge(){
        if(game.inIsland())for(int site=0;site<RopeBridges.SITES;site++)
            if(!RopeBridges.built(game,site)&&(game.near(RopeBridges.endTile(site,0),REACH)||game.near(RopeBridges.endTile(site,1),REACH)))return site;
        return -1;
    }
    /** Below every story action of the first wave. */
    int action(){
        if(game.afloat()||game.isDead()||!game.inIsland()||game.indoors())return 0;
        return hive()>=0?HIVE:gorge()>=0?BRIDGE:StarWatch.offered(game)?STARS:0;
    }
    static String label(int action){
        return switch(action){
            case HIVE->"Kaptár";
            case STARS->"Csillagles";
            case BRIDGE->"Kötélhíd";
            default->"";
        };
    }
    /** Ground that must stay free: below the hives and at both ends of the bridges. */
    static boolean covers(int tile){return WildHive.hiveAt(tile)>=0||RopeBridges.siteAt(tile)>=0;}

    private interface Change{String run();}
    /** Homestead.doing keeps the bag, the ground and the state; his health is added here. */
    private String doing(Change change,GameEngine.SaveCommit save)throws IOException {
        float health=game.health;
        String[] told={""};
        try{game.homestead.doing("",()->told[0]=change.run(),save);}
        catch(IOException e){game.health=health;throw e;}
        game.say(told[0]);
        return told[0];
    }

    String harvestHive(GameEngine.SaveCommit save)throws IOException {
        int hive=hive();
        return hive<0?"Nincs teli kaptár a közeledben.":doing(()->WildHive.harvest(game,hive),save);
    }
    String observeStars(GameEngine.SaveCommit save)throws IOException {
        int before=StarWatch.found(game);
        String told=doing(()->{
            String seen=StarWatch.observe(game);
            if(!StarWatch.allFound(game)||before==StarWatch.COUNT||game.inventory[ExpansionCatalog.STAR_CHART]>=GameEngine.MAX_ITEM_AMOUNT)return seen;
            game.inventory[ExpansionCatalog.STAR_CHART]++;
            return seen+" Az utolsó képpel összeállt az ég térképe: elkészült a csillagtérképed.";
        },save);
        String note=StarWatch.found(game)>before&&game.homestead.friday.friend()?StarWatch.fridayNote(StarWatch.found(game)):null;
        if(note!=null)game.say(note);
        return told;
    }
    String buildBridge(GameEngine.SaveCommit save)throws IOException {
        int site=gorge();
        return site<0?"Nincs hídépítő hely a közeledben.":doing(()->RopeBridges.build(game,site),save);
    }
    String experimentCook(int fire,GameEngine.SaveCommit save)throws IOException {
        if(!game.canCookAt(fire))return "Menj vissza a tűzrakóhelyhez.";
        if(!DiscoveryCooking.anyPair(game))return "Most nincs nálad olyan alapanyag, amit érdemes lenne együtt kipróbálni.";
        return doing(()->DiscoveryCooking.tryCook(game,fire),save);
    }

    // ---- the salt pan

    boolean saltReady(){
        int weather=game.weather();
        return (weather==WeatherSystem.SUNNY||weather==WeatherSystem.HEAT)&&game.expansion.nova[Nova.PAN_DAY]!=game.day;
    }
    /** One tray of salt per sunny day, beside the sea. Saved with the next save, as everything he picks up. */
    String saltPan(int tile){
        if(!game.besideWater(tile))return "A sólepárlóhoz tengervíz kell. Vidd a partra, közvetlenül a víz mellé.";
        if(game.expansion.nova[Nova.PAN_DAY]==game.day)return "A sólepárlóból ma már szedtél sót. Holnap újra megpróbálhatod.";
        if(!saltReady())return "A sólepárlóban még víz áll. Napos időben só marad benne.";
        int salt=ExpansionCatalog.SALT;
        if(game.inventory[salt]>=GameEngine.MAX_ITEM_AMOUNT)
            return "Ebből már nem fér több a tarisznyádba: "+game.data.items[salt].name;
        game.expansion.nova[Nova.PAN_DAY]=game.day;
        game.inventory[salt]++;
        game.recordQuestEvent(QuestManager.EV_PICKUP,salt);
        game.deed.begin(Deed.GET,salt,tile,0);
        game.selected=-1;
        return "A sólepárlóban friss só várt. +1 Só";
    }

    // ---- for the 3D view

    /** [[kind, tile, a, b],...]: 1 a hive (a: full), 2 a gorge (its deck tile, a: bridged, b: 0 = runs west to east),
     *  3 a tide pool at low tide (a: searched today), 4 a salt pan (a: salt in it). */
    String places(){
        StringBuilder out=new StringBuilder("[");
        if(game.inIsland()){
            for(int i=0;i<WildHive.HIVES;i++)Homestead.add(out,1,WildHive.tile(i),WildHive.ready(game,i)?1:0,0);
            for(int i=0;i<RopeBridges.SITES;i++)Homestead.add(out,2,RopeBridges.deckTile(i),RopeBridges.built(game,i)?1:0,0);
        }else if(game.inReef()&&DriftwoodCove.lowTide(game.hour))
            for(int i=0;i<QuietReef.POOL_TILES.length;i++)Homestead.add(out,3,QuietReef.POOL_TILES[i],game.story.poolSearched(i)?1:0,0);
        byte[] world=game.currentObjects();
        for(int i=0;i<world.length;i++)if((world[i]&255)==ExpansionCatalog.SALT_PAN+1)
            Homestead.add(out,4,i,saltReady()&&game.besideWater(i)?1:0,0);
        return out.append(']').toString();
    }
}
