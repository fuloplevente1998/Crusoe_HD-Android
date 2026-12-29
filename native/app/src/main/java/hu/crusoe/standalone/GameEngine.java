package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/** Native game rules for the island and its neighboring waters. */
public final class GameEngine {
    final IslandStory story=new IslandStory(this);
    final IslandQuests islands=new IslandQuests(this);
    final CampLife life=new CampLife(this);
    private final IslandCrafting crafting=new IslandCrafting(this);
    final WaterStore waters=new WaterStore(this);
    private final CampRest campRest=new CampRest(this);
    private static final int SAVE_V1 = 0x43535631; // CSV1
    private static final int SAVE_V2 = 0x43535632; // CSV2
    private static final int SAVE_V3 = 0x43535633; // CSV3
    private static final int SAVE_V4 = 0x43535634; // CSV4
    private static final int SAVE_V5 = 0x43535635; // CSV5
    private static final int SAVE_V6 = 0x43535636; // CSV6
    private static final int SAVE_V7 = 0x43535637; // CSV7: camp storage + last stone-recovery day
    private static final int SAVE_V8 = 0x43535638; // CSV8: Csendes-zátony objects + log shortcut
    private static final int SAVE_V9 = 0x43535639; // CSV9: CSV8 + quest state (gameplay expansion)
    private static final int SAVE_V10 = 0x43535640; // CSV10: + Fog Island, new items, weather/stats/endgame
    private static final int SAVE_V11 = 0x43535641; // CSV11: CSV10 with cooked food (ids 144-159) in both item lists
    private static final int SAVE_V12=0x43535642; // CSV12: island adventures
    private static final int SAVE_V13=0x43535643; // CSV13: CSV12 + every item from the torch (id 160) on in both item lists, names, the evening story and the second wave (Nova)
    static final int MAX_ITEM_AMOUNT = 1_000_000;
    private static final int CLOTHING_SLOTS = 4;
    static final int BAMBOO_ITEM = 38;
    static final int MACHETE_ITEM = 96;
    static final int RAFT_ITEM = 94;
    static final int TENT_ITEM = 9;
    static final int CAMPFIRE_ITEM = 16;
    static final int SINGLE_BED_ITEM = 15;
    static final int ROASTING_SPIT_ITEM = 82;
    static final int DOUBLE_BED_ITEM = 85;
    static final int POT_ITEM = 87;
    static final int PLACEHOLDER_ITEM = 95; // Unused original dummy: never a pickup target.
    private static final int GUNPOWDER_ITEM = 92, SAW_ITEM = 78;
    static final int ANCHOR_ITEM = 79, COMPASS_ITEM = 80, ISLAND_MAP_ITEM = 23;
    // Native long-rest model (not a newly proven original formula): the preview
    // and the execution below share these exact values.
    static final float LONG_REST_HOURS = 8;
    static final float LONG_REST_FOOD = 8;
    static final float LONG_REST_WATER = 12;
    static final int PIRATE_SHIP = 19;
    static final int SAILCLOTH_ITEM = 12;
    static final int LARGE_SAIL_ITEM = 54;
    static final int SAILCLOTH_SITE = 159 * 180 + 20;
    private static final int[] STEP_X={0,-1,1,0},STEP_Y={1,0,0,-1};
    static final int SHARK_ITEM=55;
    private static final float ANIMAL_ATTACK_INTERVAL=1f;
    private static final int HEADWEAR=0, TOP=1, FOOTWEAR=2, TROUSERS=3;

    private enum AnimalThreat {
        ALLIGATOR(42, FOOTWEAR, 50),
        JAGUAR(43, TOP, 50),
        GREEN_SNAKE(48, TROUSERS, 10),
        BOA(49, HEADWEAR, 20);

        final int item, protectionSlot, damage;

        AnimalThreat(int item,int protectionSlot,int damage){
            this.item=item;
            this.protectionSlot=protectionSlot;
            this.damage=damage;
        }
    }
    private static final AnimalThreat[] ANIMAL_THREATS=AnimalThreat.values();
    public final GameData data;
    public final int[] inventory=new int[ExpansionCatalog.TOTAL_ITEMS];
    private final int[] campStorage=new int[inventory.length];
    private final int[] clothing={-1,-1,-1,-1};
    public final byte[] objects;
    final byte[] coveObjects=DriftwoodCove.initialObjects();
    final byte[] reefObjects=QuietReef.initialObjects();
    final byte[] fogObjects=FogIsland.initialObjects();
    final ExpansionState expansion=new ExpansionState();
    final Exposure exposure=new Exposure(this);
    final FirstDay firstDay=new FirstDay(this);
    final Discoveries finds=new Discoveries(this);
    final Homestead homestead=new Homestead(this);
    final Combat combat=new Combat(this);
    final Trail trail=new Trail(this);
    final Wary wary=new Wary(this);
    final Roam roam=new Roam(this);
    boolean reefShortcutOpen;
    public final BitSet seen=new BitSet(13);
    public final ArrayDeque<Integer> route=new ArrayDeque<>();
    public float x,y,hour=8,health=100,food=100,water=100,energy=100,animation;
    public int day=1,direction=0,selected=-1;
    public boolean walking;
    boolean sprint;
    int spriteFacing=-1;
    // Smoothed manual velocity (tiles/s); transient, never saved.
    private float velX,velY;
    boolean afloat;
    private boolean sailingRaft;
    // Game day of the last zero-stone rescue spawn; 0 = never (default for CSV1-CSV6).
    private int lastStoneRecoveryDay;
    Area area=Area.ISLAND;
    boolean visitedCove;
    private final Map<Integer,Float> animalContact=new HashMap<>();
    private String animalDeathNotice="";
    public HarvestGame harvest;
    public String notice="A hullámok partra sodortak. Keresd meg a roncsból szétszóródott felszerelést.";
    public int noticeRevision;
    public static final String DEAD_MESSAGE="Ez a kaland véget ért. Töltsd vissza az utolsó mentést, vagy indíts új kalandot.";
    public boolean isDead(){return health<=0;}

    int playerFacing(){
        if(spriteFacing>=0)return spriteFacing;
        return switch(direction){case 0->2;case 1->4;case 2->0;default->6;};
    }

    boolean voyageCompleted(){
        for(byte item:objects)if((item&255)==PIRATE_SHIP+1)return true;
        return false;
    }

    enum Area {
        ISLAND(0,180,97,96),
        COVE(1,DriftwoodCove.SIZE,12,19),
        // The reef passage tile is its harbor arrival, not a raft buoy:
        // the story transition lands the player there on dry sand.
        REEF(2,QuietReef.SIZE,QuietReef.ARRIVAL_X,QuietReef.ARRIVAL_Y),
        FOG(3,FogIsland.SIZE,FogIsland.ARRIVAL_X,FogIsland.ARRIVAL_Y);

        final int saveId,size,passageX,passageY;
        Area(int saveId,int size,int passageX,int passageY){
            this.saveId=saveId;this.size=size;this.passageX=passageX;this.passageY=passageY;
        }
        boolean contains(float x,float y){return x>=0&&y>=0&&x<size&&y<size;}
    }

    public GameEngine(GameData data){
        this.data=data;objects=data.layers[GameData.OBJECTS].clone();
        // Original new-game coordinates are one-based (8,148).
        int start=startTile();x=start%180+.5f;y=start/180+.5f;
        ensureDailyTasks();
        visit();
    }
    public void say(String text){notice=text;noticeRevision++;}
    boolean inCove(){return area==Area.COVE;}
    boolean inReef(){return area==Area.REEF;}
    boolean inFog(){return area==Area.FOG;}
    boolean inIsland(){return area==Area.ISLAND;}
    int areaId(){return area.saveId;}
    boolean reefShortcutOpen(){return reefShortcutOpen;}
    String areaName(){return switch(area){case ISLAND->"A sziget";case COVE->DriftwoodCove.NAME;case REEF->QuietReef.NAME;case FOG->FogIsland.NAME;};}
    boolean visitedCove(){return visitedCove;}
    boolean coveLowTide(){return inCove()&&DriftwoodCove.lowTide(hour);}
    int remainingCoveSalvage(){return DriftwoodCove.remainingSalvage(coveObjects);}
    int nextCoveSalvage(){return DriftwoodCove.nextSalvage(coveObjects);}
    boolean coveKeepsakeAvailable(){return DriftwoodCove.keepsakeAvailable(coveObjects);}
    int mapSize(){return area.size;}
    int passageTile(){return area.passageY*180+area.passageX;}
    byte[] currentObjects(){return switch(area){case ISLAND->objects;case COVE->coveObjects;case REEF->reefObjects;case FOG->fogObjects;};}
    int mapTile(int layer,int tx,int ty){return mapTile(area,layer,tx,ty);}
    int mapTile(Area map,int layer,int tx,int ty){
        return switch(map){case ISLAND->data.tile(layer,tx,ty);case COVE->DriftwoodCove.tile(layer,tx,ty);case REEF->QuietReef.tile(layer,tx,ty);case FOG->FogIsland.tile(layer,tx,ty);};
    }
    public int objectAt(int index){return (currentObjects()[index]&255)-1;}
    public int findObject(int item){
        byte[] world=area==Area.ISLAND?objects:currentObjects();
        for(int i=0;i<world.length;i++)if((world[i]&255)-1==item)return i;
        return -1;
    }
    private int findWalkable(int sx,int sy){
        for(int r=0;r<180;r++)for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
            int tx=sx+dx,ty=sy+dy;if(passable(tx,ty))return ty*180+tx;
        }
        throw new IllegalStateException("No usable starting tile");
    }
    private int findWalkable(Area map,byte[] world,int sx,int sy,float atHour){
        for(int r=0;r<map.size;r++)for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
            int tx=sx+dx,ty=sy+dy;if(passable(map,world,tx,ty,atHour))return ty*180+tx;
        }
        return -1;
    }
    public boolean passable(int tx,int ty){
        return passable(area,currentObjects(),tx,ty,hour);
    }
    boolean passable(Area map,byte[] world,int tx,int ty,float atHour){
        if(!map.contains(tx,ty))return false;
        int i=ty*180+tx;
        if(waterTile(map,tx,ty)){
            if(map==Area.COVE)return DriftwoodCove.ford(tx,ty)&&DriftwoodCove.lowTide(atHour)&&world[i]==0;
            // The fallen log is a bridge only once its saved state is open.
            if(map==Area.REEF)return reefShortcutOpen&&QuietReef.shortcutTile(tx,ty);
            // A moored raft below a footbridge shares the cell with the deck above it.
            return IslandTrail.hasFootbridge(tx,ty)&&(world[i]==0||(world[i]&255)==RAFT_ITEM+1);
        }
        if(map==Area.ISLAND&&campGround(i))return true;
        // A built rope bridge deck is walkable over the rock it spans.
        if(map==Area.ISLAND&&RopeBridges.crosses(this,tx,ty))return true;
        return !wall(map,tx,ty)
            // A roaming animal can cross a trail without making it impassable.
            &&(world[i]==0||map==Area.ISLAND&&world[i]!=data.layers[GameData.OBJECTS][i]&&isRoamingSpecies((world[i]&255)-1));
    }
    /** Two dummies of the original map stood unseen on either side of the camp's flag, and nobody got past it. */
    private static boolean campGround(int tile){return tile==129*180+23||tile==129*180+25;}
    /** A tile of dry land that is closed by itself: a cliff, a boulder, a trunk or a bush, whatever lies on it. */
    boolean wall(int tx,int ty){return !area.contains(tx,ty)||wall(area,tx,ty);}
    private boolean wall(Area map,int tx,int ty){
        int r=mapTile(map,GameData.ROCKS,tx,ty);
        boolean rock=r>=50||r==0||r==10||r==11||r==12||r==18||r==20||r==22||r==23||r==24||r==30||r==31||r==32||r==38||r>=41&&r<=47;
        return map==Area.ISLAND&&homestead.blocks(ty*180+tx)||!(rock||map==Area.ISLAND&&IslandTrail.isCleared(tx,ty))||mapTile(map,GameData.DECOR,tx,ty)!=0;
    }

    boolean waterTile(int tx,int ty){
        return waterTile(area,tx,ty);
    }
    boolean waterTile(Area map,int tx,int ty){
        if(!map.contains(tx,ty))return false;
        return switch(mapTile(map,GameData.TERRAIN,tx,ty)){case 5,6,12,13,14->true;default->false;};
    }

    int raftArt(){return sailingRaft?ExpansionCatalog.SAIL_RAFT:RAFT_ITEM;}
    public boolean afloat(){return afloat;}

    boolean canStand(float nextX,float nextY){
        if(!area.contains(nextX,nextY))return false;
        int tx=(int)nextX,ty=(int)nextY;
        if(afloat)return waterTile(tx,ty)&&currentObjects()[ty*180+tx]==0;
        if(HutWalls.stop(this,x,y,nextX,nextY))return false;
        if(Bulk.stands(this,nextX,nextY))return true;
        // Leaving the tile you stand on must stay possible even if an
        // object (e.g. the lit signal fire) appeared under the player.
        return tx==(int)x&&ty==(int)y&&!Bulk.stands(this,x,y);
    }
    private final float[] led=new float[2];
    /** One step, sliding along whatever is in the way. Against a gap between two trunks he is led into it. */
    private void step(float dx,float dy,float wishX,float wishY,float dt){
        int parts=afloat?1:Math.max(1,(int)Math.ceil(Math.hypot(dx,dy)/Bulk.STEP));
        for(int i=0;i<parts;i++)part(dx/parts,dy/parts,wishX/parts,wishY/parts,dt/parts);
    }
    private void part(float dx,float dy,float wishX,float wishY,float dt){
        float fromX=x,fromY=y;
        if(!afloat&&(Gaps.lets(this,x,y)||Gaps.lets(this,x+dx,y+dy))&&canStand(x+dx,y+dy)||!afloat&&Bulk.free(this,dx,dy)){x+=dx;y+=dy;return;}
        // Round a trunk, along a boulder.
        if(!afloat&&(Bulk.slide(this,dx,dy,led)||Bulk.slide(this,wishX,wishY,led))){
            x+=led[0];y+=led[1];velX=led[0]/dt;velY=led[1]/dt;
            return;
        }
        boolean blocked=false;
        if(canStand(x+dx,y))x+=dx;else{velX=0;blocked=true;}
        if(canStand(x,y+dy))y+=dy;else{velY=0;blocked=true;}
        if(afloat||!blocked||Math.hypot(x-fromX,y-fromY)>.5*Math.hypot(wishX,wishY)||!Gaps.lead(this,x,y,wishX,wishY,led))return;
        x+=led[0];y+=led[1];velX=(x-fromX)/dt;velY=(y-fromY)/dt;
    }

    int landingTile(){
        if(!afloat)return -1;
        int xTile=(int)x,yTile=(int)y;
        for(int offset=0;offset<4;offset++){
            int side=(direction+offset)%4;
            int tx=xTile+STEP_X[side],ty=yTile+STEP_Y[side];
            if(passable(tx,ty)&&!waterTile(tx,ty))return ty*180+tx;
        }
        return -1;
    }

    private int launchTile(int raft){
        if(raft<0||raft>=objects.length
            ||objectAt(raft)!=RAFT_ITEM&&objectAt(raft)!=ExpansionCatalog.SAIL_RAFT
            ||!near(raft,1.8f))return -1;
        int xTile=(int)x,yTile=(int)y,rx=raft%180,ry=raft/180;
        if(!passable(xTile,yTile)||waterTile(xTile,yTile))return -1;
        if(waterTile(rx,ry)){
            return Math.abs(xTile-rx)+Math.abs(yTile-ry)==1?raft:-1;
        }
        return waterBesidePlayer();
    }

    private int waterBesidePlayer(){
        int xTile=(int)x,yTile=(int)y;
        for(int side=0;side<4;side++){
            int tx=xTile+STEP_X[side],ty=yTile+STEP_Y[side];
            if(waterTile(tx,ty)&&currentObjects()[ty*180+tx]==0)return ty*180+tx;
        }
        return -1;
    }

    String raftRequirement(int raft){
        if(isDead())return DEAD_MESSAGE;
        if(afloat)return landingTile()<0?"Kormányozz szabad partszakasz mellé.":"";
        return launchTile(raft)<0?"A tutaj mellett, a víz szélén tudsz felszállni.":"";
    }

    String useRaft(int raft,SaveCommit save)throws IOException {
        String requirement=raftRequirement(raft);
        if(!requirement.isEmpty())return requirement;
        boolean wasAfloat=afloat;
        IslandStory.StorySnapshot previousStory=story.storySnapshot();
        int destination=wasAfloat?landingTile():launchTile(raft);
        int boatTile=wasAfloat?(int)y*180+(int)x:raft;
        byte[] objects=currentObjects();
        byte previousBoat=objects[boatTile];
        float previousX=x,previousY=y;
        int previousSelection=selected;

        int boatItem=wasAfloat?(sailingRaft?ExpansionCatalog.SAIL_RAFT:RAFT_ITEM)
            :objectAt(boatTile);
        objects[boatTile]=wasAfloat?(byte)(boatItem+1):0;
        boolean previousSailing=sailingRaft;
        if(!wasAfloat)sailingRaft=boatItem==ExpansionCatalog.SAIL_RAFT;
        if(sailingRaft)expansion.endgameFlags|=ExpansionState.SAILING_RAFT;
        else expansion.endgameFlags&=~ExpansionState.SAILING_RAFT;
        boolean firstCoveLanding=wasAfloat&&inCove()&&!storyHas(STORY_COVE_LANDED);
        if(firstCoveLanding)story.storyFlags|=STORY_COVE_LANDED;
        afloat=!wasAfloat;
        x=destination%180+.5f;y=destination/180+.5f;
        selected=wasAfloat?boatTile:-1;
        stop();
        // Landing back on the island is the first moment a zero-stone rescue
        // deferred in the cove or on the raft can appear on reachable land.
        int previousRecoveryDay=lastStoneRecoveryDay;
        int recovery=wasAfloat?maybeStoneRecovery():-1;
        if(!wasAfloat)recordQuestEvent(QuestManager.EV_SAIL,-1);
        if(firstCoveLanding)recordQuestEvent(QuestManager.EV_COVE,-1);
        try {
            save.commit();
        } catch(IOException e) {
            if(recovery>=0)objects[recovery]=0;
            lastStoneRecoveryDay=previousRecoveryDay;
            objects[boatTile]=previousBoat;
            story.storyRestore(previousStory);
            sailingRaft=previousSailing;
            if(sailingRaft)expansion.endgameFlags|=ExpansionState.SAILING_RAFT;
            else expansion.endgameFlags&=~ExpansionState.SAILING_RAFT;
            afloat=wasAfloat;
            x=previousX;y=previousY;selected=previousSelection;
            throw e;
        }
        animalContact.clear();combat.reset();wary.reset();roam.reset();
        String message=wasAfloat?"Kikötöttél. A tutaj a part mellett maradt."
            :"Vízre szálltál. Irányítsd a tutajt az érintőkarral.";
        if(firstCoveLanding)message+=" Apálykor valami megcsillant a gázlón túl.";
        if(recovery>=0)message+=" A kimerült kőlelőhelyek egyikén új kő jelent meg: "
                +(recovery%180+1)+", "+(recovery/180+1)+".";
        return message;
    }

    /**
     * Story transition entry to the reef harbor. No game screen calls this
     * yet: the map-expansion branch only provides the region, its data and
     * its saved state; the story branch wires the arrival to the finale.
     */
    void enterReef(){
        area=Area.REEF;visitedCove=true;afloat=false;
        x=QuietReef.ARRIVAL_X+.5f;y=QuietReef.ARRIVAL_Y+.5f;
        selected=-1;direction=3;spriteFacing=-1;stop();
    }
    void setReefShortcutOpen(boolean open){reefShortcutOpen=open;}
    /** A look round a small island from the test app (Visit): this engine is never saved. */
    boolean visit;
    void visit(Area where){
        visit=true;enterReef();area=where;
        if(where==Area.FOG){x=FogIsland.ARRIVAL_X+.5f;y=FogIsland.ARRIVAL_Y+.5f;}
        // The cove is reached on the raft; a look round starts on its dry eastern strip.
        if(where==Area.COVE){x=DriftwoodCove.LOG_PAGE_X+.5f;y=DriftwoodCove.LOG_PAGE_Y+.5f;}
    }

    boolean atSeaPassage(){
        return !isDead()&&afloat&&near(passageTile(),1.35f);
    }

    String crossSeaPassage(SaveCommit save)throws IOException {
        if(!atSeaPassage())return "Kormányozd a tutajt az átjárót jelző bójához.";
        Area previousArea=area;
        Area destination=inCove()?Area.ISLAND:Area.COVE;
        byte[] destinationObjects=destination==Area.COVE?coveObjects:objects;
        int arrival=destination.passageY*180+destination.passageX;
        if(!waterTile(destination,destination.passageX,destination.passageY)||destinationObjects[arrival]!=0){
            return "Az átjáró túloldala foglalt.";
        }
        float previousX=x,previousY=y;
        int previousSelection=selected,previousDirection=direction,previousFacing=spriteFacing;
        boolean previouslyVisited=visitedCove;
        IslandStory.StorySnapshot before=story.storySnapshot();
        area=destination;
        visitedCove=true;
        x=area.passageX+.5f;y=area.passageY+.5f;
        selected=-1;direction=inCove()?3:1;spriteFacing=-1;
        stop();
        if(inCove())recordQuestEvent(QuestManager.EV_COVE,-1);
        try {
            save.commit();
        } catch(IOException e) {
            story.storyRestore(before);
            area=previousArea;visitedCove=previouslyVisited;
            x=previousX;y=previousY;selected=previousSelection;direction=previousDirection;spriteFacing=previousFacing;
            throw e;
        }
        return inCove()?"Megérkeztél az Uszadék-öbölbe. Észak felé, a homokos partnál köthetsz ki."
            :"Visszaértél a szigethez. A roncs helye nyugatra van.";
    }
    int weather(){
        return expansion.weatherOverride>=0?expansion.weatherOverride
            :WeatherSystem.scheduled(day,WeatherSystem.blockOf(hour));
    }
    int forecastWeather(){return WeatherSystem.next(day,hour);}
    String weatherName(){return WeatherSystem.NAMES[weather()];}
    void advanceTime(float hours){
        if(hours<=0)return;
        float previousHour=hour;
        int previousWeather=weather();
        waters.rain(hours);
        // Original Java ME data.ad.s() reloads all eligible BIGislandObjects at 04:00,
        // once while the in-game hour equals four; keep this clock boundary.
        boolean crossesFour=previousHour<4
                ? previousHour+hours>=4 : previousHour+hours>=28;
        hour+=hours;
        int previousDay=day;
        while(hour>=24){hour-=24;day++;}
        if(day!=previousDay)ensureDailyTasks();
        if(weather()!=previousWeather&&weather()>=WeatherSystem.RAIN){
            String warning=WeatherSystem.warning(forecastWeather());
            say("Időjárás: "+weatherName()+"."+(warning.isEmpty()?"":" "+warning));
        }
        if(inCove()&&!afloat&&DriftwoodCove.lowTide(previousHour)&&!coveLowTide())handleFloodedFord();
        if(crossesFour){
            ResourceRespawn.restoreOriginalResources(
                data.layers[GameData.OBJECTS],objects,area!=Area.ISLAND?-1:x,area!=Area.ISLAND?-1:y);
            DawnEvents.restoreSailcloth(this);
            DawnEvents.arrive(this);
            homestead.dawn(previousWeather);
        }
    }

    private void handleFloodedFord(){
        if(DriftwoodCove.ford((int)x,(int)y)){
            x=DriftwoodCove.fordBank((int)x)+.5f;
            y=DriftwoodCove.FORD_ROW+.5f;
            stop();
            say("Megjött a dagály. Visszaléptél a száraz partra.");
            return;
        }
        int goal=-1;
        for(int tile:route){
            if(DriftwoodCove.ford(tile%180,tile/180)){
                goal=route.getLast();
                break;
            }
        }
        if(goal>=0&&navigate(goal%180,goal/180))say("A dagály elöntötte a gázlót. A felső ösvényen folytatod.");
    }
    public void stop(){route.clear();walking=sprint=false;velX=velY=0;}
    boolean running(){return walking&&sprint&&energy>0&&!afloat&&!indoors();}
    /**
     * Spawns at most one rescue stone per game day when the backpack has none
     * and no approachable stone remains on the island. Returns its tile, or
     * -1 when no rescue is due (cove, raft, death, stone held or reachable,
     * or today's rescue was already used). The day is only recorded when a
     * stone actually appears, so a deferred rescue is not lost.
     */
    private int maybeStoneRecovery(){
        if(area!=Area.ISLAND||afloat||isDead()||inventory[ResourceRespawn.STONE_ITEM_ID]!=0
                ||lastStoneRecoveryDay==day)return -1;
        int recovery=restoreReachableStone(true);
        if(recovery>=0)lastStoneRecoveryDay=day;
        return recovery;
    }
    private int restoreReachableStone(boolean onlyIfNoApproachableStone){
        int startX=(int)x,startY=(int)y;
        if(!passable(startX,startY))return -1;
        boolean[] reachable=new boolean[32400];
        int[] queue=new int[32400];
        int head=0,tail=0,start=startY*180+startX;
        queue[tail++]=start;reachable[start]=true;
        while(head<tail){
            int at=queue[head++],cx=at%180,cy=at/180;
            for(int n=0;n<4;n++){
                int nx=cx+(n==0?1:n==1?-1:0),ny=cy+(n==2?1:n==3?-1:0);
                if(nx<0||ny<0||nx>=180||ny>=180)continue;
                int next=ny*180+nx;
                if(!reachable[next]&&passable(nx,ny)){
                    reachable[next]=true;queue[tail++]=next;
                }
            }
        }
        if(onlyIfNoApproachableStone&&ResourceRespawn.hasApproachableStone(objects,reachable))return -1;
        return ResourceRespawn.restoreNearestStone(
                data.layers[GameData.OBJECTS],objects,x,y,reachable);
    }

    public void update(float delta,float joyX,float joyY){
        float previousStepX=x,previousStepY=y;
        if(isDead()){stop();harvest=null;return;}
        if(!Float.isFinite(delta))return;
        float dt=Math.max(0,Math.min(.1f,delta));
        if(dt==0)return; // A fresh display frame must not cancel a pending route.
        boolean wasWalking=walking;
        walking=false;
        float dx=joyX,dy=joyY;
        float input=Float.isFinite(dx)&&Float.isFinite(dy)?(float)Math.hypot(dx,dy):0;
        boolean manual=input>.12f;
        sprint=manual&&!afloat&&!indoors()&&energy>0
                &&input>=(sprint?SurvivalRules.RUN_STOP:SurvivalRules.RUN_START);
        if(manual){route.clear();}
        else if(!route.isEmpty()){
            while(!route.isEmpty()){
                int next=route.peek();dx=Gaps.x(next)-x;dy=Gaps.y(next)-y;
                if(Math.hypot(dx,dy)>=.015)break;
                x=Gaps.x(next);y=Gaps.y(next);route.remove();dx=dy=0;
            }
        }else{dx=dy=0;velX=velY=0;}
        float length=(float)Math.hypot(dx,dy);
        if(length>.01){
            float pace=energy<=0?SurvivalRules.TIRED_SPEED:
                    sprint?SurvivalRules.RUN_SPEED:afloat?SurvivalRules.ROUTE_SPEED:SurvivalRules.WALK_SPEED;
            float speed=pace*exposure.pace()*combat.pace()*(afloat&&sailingRaft?SurvivalRules.SAIL_FACTOR:1)*dt;
            float stick=Math.min(1,(input-.12f)/((afloat||energy<=0)?.88f:.78f));
            float step=manual?(sprint?speed:speed*stick):Math.min(length,speed);
            dx=dx/length*step;dy=dy/length*step;
            float wishX=dx,wishY=dy;
            if(manual&&dt<.04f){
                // Blend the velocity vector instead of snapping to the new
                // stick direction: sharp turns arc and briefly slow down
                // (a U-turn passes through near-zero speed), top speed and
                // route walking are unchanged.
                float wantX=dx/dt,wantY=dy/dt;
                float want=(float)Math.hypot(wantX,wantY);
                float have=(float)Math.hypot(velX,velY);
                // While braking, restoring the old direction to a fixed speed
                // every frame can prevent an exact reversal from crossing zero.
                float align=have==0?1:Math.max(-1,Math.min(1,(velX*wantX+velY*wantY)/(have*want)));
                float factor=1-.4f*(1-align)/2;
                float blend=1-(float)Math.exp(-dt/.09f);
                velX+=(wantX-velX)*blend;velY+=(wantY-velY)*blend;
                float blended=(float)Math.hypot(velX,velY);
                float speedLimit=want*factor;
                if(blended>.01f && (align>=0 || blended>speedLimit)){
                    velX*=speedLimit/blended;
                    velY*=speedLimit/blended;
                }
                dx=velX*dt;dy=velY*dt;
            }else{velX=dx/dt;velY=dy/dt;}
            float previousX=x,previousY=y;
            step(dx,dy,wishX,wishY,dt);
            if(x!=previousX||y!=previousY)islands.walked(previousX,previousY);
            float movedX=x-previousX,movedY=y-previousY;
            walking=movedX!=0||movedY!=0;
            if(walking){
                if(!afloat)animation=(animation+(float)Math.hypot(movedX,movedY)*8/SurvivalRules.spriteCycle(running()))%8;
                dx=movedX;dy=movedY;
            }else route.clear();
            if(Math.abs(dx)>Math.abs(dy))direction=dx<0?1:2;else direction=dy<0?3:0;
            // Hold the previous pose for another 4.5 degrees at an octant seam.
            // Use circular distance so the same rule works across east (7 -> 0).
            double octant=Math.atan2(dy,dx)*4/Math.PI;
            if(!manual||!wasWalking||!walking||spriteFacing<0
                    ||Math.abs(Math.IEEEremainder(octant-spriteFacing,8))>.6)
                spriteFacing=Math.floorMod((int)Math.round(octant),8);
        }
        float stepHour=hour;
        advanceTime(dt/18f);
        if(inCove()&&!afloat&&DriftwoodCove.floodSoon(hour)&&DriftwoodCove.ford((int)x,(int)y)
                &&(!DriftwoodCove.floodSoon(stepHour)||!DriftwoodCove.ford((int)previousStepX,(int)previousStepY))){
            say("Közeleg a dagály! Hagyd el a gázlót!");
        }
        int currentWeather=weather();
        food=Math.max(0,food-dt*SurvivalRules.FOOD_PER_SECOND);
        water=Math.max(0,water-dt*SurvivalRules.WATER_PER_SECOND*Clothes.thirst(this,currentWeather));
        energy=Math.max(0,energy-dt*(walking?SurvivalRules.WALKING_ENERGY_PER_SECOND*(sprint?SurvivalRules.RUNNING_ENERGY_FACTOR:afloat||energy<=0?1:SurvivalRules.STROLL_ENERGY_FACTOR)*WeatherSystem.energyFactor(currentWeather)*exposure.energyFactor()*homestead.ease():SurvivalRules.IDLE_ENERGY_PER_SECOND));
        if(energy<=0)sprint=false;
        if(food<=0||water<=0)health=Math.max(0,health-dt*SurvivalRules.STARVATION_DAMAGE_PER_SECOND);
        if(isDead()){stop();harvest=null;return;}
        exposure.update(dt);firstDay.update(dt);finds.update(dt);homestead.update(dt);
        if(!afloat)HutWalls.makeRoom(this,dt);
        if(walking)expansion.addDistance((float)Math.hypot(x-previousStepX,y-previousStepY));
        expansion.visitArea(area.saveId);
        combat.update(dt);trail.update();
        if(!afloat&&!indoors()&&(area==Area.ISLAND||area==Area.FOG)){
            if(harvest==null){wary.update(dt);roam.update(dt);}
            if(area==Area.ISLAND)visit();
            if(harvest==null)updateAnimalAttacks(dt);
        }else animalContact.clear();
    }

    /** In the hut, the tent or a cave: he stands at the door of it for the rest of the game. */
    int startTile(){return findWalkable(7,147);}
    /** The walkable tile of this area nearest to the given one, or where a new game starts. */
    int dryNear(int from){
        for(int r=0;r<14;r++){
            int best=-1,bestDistance=Integer.MAX_VALUE;
            for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
                if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;
                int x=from%180+dx,y=from/180+dy,distance=dx*dx+dy*dy;
                if(x<0||y<0||x>=mapSize()||y>=mapSize()||distance>=bestDistance)continue;
                if(passable(x,y)){best=y*180+x;bestDistance=distance;}
            }
            if(best>=0)return best;
        }
        return startTile();
    }
    boolean indoors(){return homestead.room.inside()||finds.cave.inside();}
    void moveAnimal(int from,int to){
        byte[] world=currentObjects();
        world[to]=world[from];world[from]=0;
        if(animalContact.containsKey(from))animalContact.put(to,animalContact.remove(from));
        combat.moved(from,to);wary.moved(from,to);roam.moved(from,to);
    }
    /** A tile a running animal may enter. */
    boolean wildFree(int tx,int ty,int home){
        return passable(tx,ty)&&!waterTile(tx,ty)&&(tx!=(int)x||ty!=(int)y)&&unclaimed(ty*180+tx,home);
    }
    /** No animal crosses a planned way, takes the place of a find, or goes where another is just leaving. */
    boolean unclaimed(int tile,int home){
        return currentObjects()[tile]==0&&tile!=selected&&!Gaps.onWay(this,tile)
            &&!roam.steps().containsValue(tile)&&!wary.steps().containsValue(tile)
            &&(area!=Area.ISLAND||tile==home||data.layers[GameData.OBJECTS][tile]==0);
    }

    private void updateAnimalAttacks(float dt){
        int playerX=(int)x,playerY=(int)y;
        animalContact.keySet().removeIf(tile->Math.abs(tile%180-playerX)>1||Math.abs(tile/180-playerY)>1);
        StringJoiner hits=null;
        for(int row=Math.max(0,playerY-1);row<=Math.min(area.size-1,playerY+1)&&!isDead();row++){
            for(int col=Math.max(0,playerX-1);col<=Math.min(area.size-1,playerX+1)&&!isDead();col++){
                int tile=row*180+col;
                AnimalThreat threat=animalThreat(objectAt(tile));
                if(threat==null||combat.scared(tile)||Exposure.fearsFire(threat.item)&&exposure.guarded(playerX,playerY)){
                    animalContact.remove(tile);
                    continue;
                }
                float contact=animalContact.getOrDefault(tile,0f)+dt;
                if(contact+0.00001f<ANIMAL_ATTACK_INTERVAL){
                    animalContact.put(tile,contact);
                    continue;
                }
                animalContact.remove(tile);
                if(hits==null)hits=new StringJoiner(" · ");
                hits.add(takeAnimalHit(threat));
            }
        }
        if(hits!=null)say(hits.toString());
        if(isDead())stop();
    }

    /** How near an attacker beside him is to its attack, 0 to 1. */
    float windup(int tile){return Math.min(1,animalContact.getOrDefault(tile,0f)/ANIMAL_ATTACK_INTERVAL);}
    void calm(int tile){animalContact.remove(tile);}
    boolean huntable(int tile){return tile>=0&&area.contains(tile%180,tile/180)&&isRoamingSpecies(objectAt(tile));}
    boolean boulder(int tx,int ty){return mapTile(GameData.ROCKS,tx,ty)>0&&!passable(tx,ty)&&!(inIsland()&&homestead.blocks(ty*180+tx));}
    void face(float dx,float dy){
        if(dx==0&&dy==0)return;
        spriteFacing=Math.floorMod((int)Math.round(Math.atan2(dy,dx)*4/Math.PI),8);
        direction=Math.abs(dx)>Math.abs(dy)?dx<0?1:2:dy<0?3:0;
    }
    /** One animal of the hunt goes into the backpack, or nothing happens. */
    void takeQuarry(int tile,SaveCommit save)throws IOException {
        int item=objectAt(tile),previousSelection=selected;
        byte[] layer=currentObjects();
        byte previous=layer[tile];
        IslandStory.StorySnapshot previousStory=story.storySnapshot();
        layer[tile]=0;inventory[item]++;animalContact.remove(tile);
        if(selected==tile)selected=-1;
        recordQuestEvent(QuestManager.EV_MINIGAME,HarvestGame.BOW);
        try{save.commit();}
        catch(IOException e){
            story.storyRestore(previousStory);
            layer[tile]=previous;inventory[item]--;selected=previousSelection;
            throw e;
        }
    }

    static AnimalThreat animalThreat(int item){
        for(AnimalThreat threat:ANIMAL_THREATS)if(threat.item==item)return threat;
        return null;
    }

    private String takeAnimalHit(AnimalThreat threat){
        int worn=clothing[threat.protectionSlot];
        int damage=worn<0?threat.damage:threat.damage/2;
        health=clamp(health-damage);
        String hit=data.items[threat.item].name+" támadt (−"+damage+" életpont).";
        if(worn>=0)hit+=" Védelem · "+data.items[worn].name+".";
        if(isDead())animalDeathNotice=hit;
        return hit;
    }

    String animalDeathNotice(){return animalDeathNotice;}

    // Sharks stay offshore, away from embarkation tiles, the passage and bridge decks.
    boolean openSeaForShark(int x,int y){
        if(!waterTile(x,y)||IslandTrail.hasFootbridge(x,y)
            ||Math.abs(x-area.passageX)+Math.abs(y-area.passageY)<=2)return false;
        for(int i=0;i<STEP_X.length;i++)
            if(!waterTile(x+STEP_X[i],y+STEP_Y[i]))return false;
        return true;
    }

    boolean isRoamingSpecies(int item){
        return item>=0&&item!=SHARK_ITEM&&data.items[item].attributes[2]==81;
    }

    // Derive the animal's home from the original layer so old saves need no extra fields.
    int wildlifeHome(int col,int row,int item,int range){
        byte[] seeds=area==Area.FOG?FogIsland.initialObjects():data.layers[GameData.OBJECTS];
        int home=-1,best=range+1;
        for(int yy=Math.max(0,row-range);yy<=Math.min(area.size-1,row+range);yy++){
            for(int xx=Math.max(0,col-range);xx<=Math.min(area.size-1,col+range);xx++){
                int distance=Math.abs(xx-col)+Math.abs(yy-row),tile=yy*180+xx;
                if(distance<best&&(seeds[tile]&255)==item+1){
                    home=tile;
                    best=distance;
                }
            }
        }
        return home;
    }

    int wildlifeStepOrigin(int tile){return (wary.left(tile)>=0?wary.steps():roam.steps()).getOrDefault(tile,tile);}
    int wildlifeTurn(){return roam.turns+wary.turns;}
    /** The part of its step an animal still has ahead, 1 to 0. */
    float stepLeft(int tile){float left=wary.left(tile);return left>=0?left:roam.left(tile);}
    // Destination tile -> origin tile for animals still gliding between
    // tiles, so every view can draw the same continuous movement.
    Map<Integer,Integer> wildlifeGlides(){return wary.with(roam.steps());}
    int wildlifeTapTarget(int tile){
        for(var step:wildlifeGlides().entrySet())if(step.getValue()==tile&&stepLeft(step.getKey())>=.5f)return step.getKey();
        return tile;
    }

    private void visit(){
        int code=data.tile(4,(int)x,(int)y);
        for(int i=0;i<data.events.length;i++)if(data.events[i].code==code&&!seen.get(i)){
            seen.set(i);say(data.events[i].title);break;
        }
    }
    public boolean navigate(int tx,int ty){
        if(isDead()){stop();return false;}
        if(afloat){say("A tutajt az érintőkarral irányítsd.");return false;}
        route.clear();if(!area.contains(tx,ty))return false;
        int target=ty*180+tx;
        boolean mooredRaft=objectAt(target)==RAFT_ITEM&&waterTile(tx,ty);
        if(!mooredRaft&&inCove()&&DriftwoodCove.ford(tx,ty)&&!coveLowTide()){
            say("A gázló dagálykor víz alatt van. A felső ösvény járható.");
            return false;
        }
        if(Gaps.route(this,arrivals(target,selected!=target||objectAt(target)<0),route)){
            // The ford of the cove is asked for tile by tile when the tide comes.
            if(!inCove())Gaps.straighten(this,route);
            return true;
        }
        say(navigationFailure(target));
        return false;
    }
    /** Where a way to a tile may end: on it (`onto`) if it is free, else on the free tiles beside it. -1 is none. */
    int[] arrivals(int target,boolean onto){
        int tx=target%180,ty=target/180;
        int[] ends={-1,-1,-1,-1};
        boolean mooredRaft=objectAt(target)==RAFT_ITEM&&waterTile(tx,ty);
        if(!mooredRaft&&onto&&passable(tx,ty))ends[0]=target;
        else for(int side=0;side<4;side++){
            int nx=tx+STEP_X[side],ny=ty+STEP_Y[side];
            // A bridge deck above a moored raft is walkable but cannot be used to board it.
            if(passable(nx,ny)&&(!mooredRaft||!waterTile(nx,ny)))ends[side]=ny*180+nx;
        }
        return ends;
    }
    /**
     * Why a walking route failed, in player terms. The map and the journal
     * show this verbatim, so an unreachable landmark names the missing
     * tool, obstacle or raft landing instead of a generic dead end.
     * Native feedback only; it changes no original rule (gunpowder and
     * the saw are still retained when clearing, as audited).
     */
    String navigationFailure(int target){
        if(inReef())return reefShortcutOpen
            ?"Innen nincs szabad gyalogút oda. A rönkös rövidítés a szirt és a kikötő között járható."
            :"Innen nincs szabad gyalogút oda. A szirtre a nyugati hosszú ösvény vezet; a csatornán fekvő rönk még nem járható.";
        if(inCove())return "Innen nincs szabad gyalogút oda. Dagálykor a felső ösvény járható, "
            +"a gázló apálykor (06:00–12:00 és 18:00–00:00) nyílik meg.";
        int item=objectAt(target);
        if(item==ANCHOR_ITEM||item==COMPASS_ITEM||item==21){
            if(inventory[GUNPOWDER_ITEM]==0&&campStorage[GUNPOWDER_ITEM]>0)
                return "Innen nincs szabad gyalogút oda: a sziklatömbhöz Puskapor kell, "
                    +"és a puskaporod a tábori tárolóban van. Vedd ki, majd bontsd el a sziklatömböt.";
            if(inventory[GUNPOWDER_ITEM]==0)
                return "Innen nincs szabad gyalogút oda: a sziklatömbhöz Puskapor kell. "
                    +"A puskapor a délkeleti parton van, tutajjal közelítsd meg és köss ki mellette.";
            return "Innen nincs szabad gyalogút oda: sziklatömb zárja el. "
                +"Menj a közelébe tutajjal és kikötéssel, majd bontsd el puskaporral.";
        }
        if(item==ISLAND_MAP_ITEM){
            if(inventory[SAW_ITEM]==0&&campStorage[SAW_ITEM]>0)
                return "Innen nincs szabad gyalogút oda: az óriásrönkhöz Fűrész kell, "
                    +"és a fűrészed a tábori tárolóban van. Vedd ki, majd vágd el az óriásrönköt.";
            if(inventory[SAW_ITEM]==0)
                return "Innen nincs szabad gyalogút oda: az óriásrönkhöz Fűrész kell. "
                    +"A fűrész lelőhelyét a térkép jelöli.";
            return "Innen nincs szabad gyalogút oda: óriásrönk zárja el. "
                +"Menj a közelébe tutajjal és kikötéssel, majd vágd el fűrésszel.";
        }
        if(item==GUNPOWDER_ITEM||item==22||item==MACHETE_ITEM)
            return "Innen nincs szabad gyalogút oda: tutajjal közelítsd meg a partot, "
                +"köss ki szabad partszakaszon, és onnan gyalogolj tovább.";
        if(item==18)
            return "Innen nincs szabad gyalogút oda: tutajjal köss ki az északkeleti öbölben, "
                +"a parti ösvényen az osztriga felszedése nyitja meg az utat a roncshoz.";
        if(waterTile(txOf(target),tyOf(target)))
            return "Innen nincs szabad gyalogút oda: víz zárja el. Tutajjal tudsz átkelni.";
        return "Innen nincs szabad gyalogút oda: víz vagy akadály zárja el. "
            +"Tutajjal és kikötéssel, vagy az akadály elbontásával juthatsz tovább.";
    }
    private static int txOf(int tile){return tile%180;}
    private static int tyOf(int tile){return tile/180;}
    public boolean near(int index,float distance){return index>=0&&Math.hypot(index%180+.5-x,index/180+.5-y)<=distance;}
    // The destination owns the item and its save state. Only its displayed position
    // moves during a step, so use that position for both targeting and reach.
    float visibleX(int tile){
        int from=wildlifeStepOrigin(tile);
        return tile%180+.5f+(from%180-tile%180)*stepLeft(tile);
    }
    float visibleY(int tile){
        int from=wildlifeStepOrigin(tile);
        return tile/180+.5f+(from/180-tile/180)*stepLeft(tile);
    }
    private double interactionDistance(int tile){
        if(!isRoamingSpecies(objectAt(tile)))return Math.hypot(tile%180+.5-x,tile/180+.5-y);
        return Math.hypot(visibleX(tile)-x,visibleY(tile)-y);
    }
    private static final float INTERACTION_REACH=1.8f;
    boolean withinReach(int tile){
        return tile>=0&&interactionDistance(tile)<=INTERACTION_REACH;
    }
    public int nearest(){return nearest(false);}
    int nearestAnimal(){return nearest(true);}
    private int nearest(boolean animalsOnly){return nearest(animalsOnly,-1);}
    private int nearest(boolean animalsOnly,int exclude){
        byte[] objects=currentObjects();
        int best=-1;
        double distance=Double.POSITIVE_INFINITY;
        // A visible animal can be one tile closer than its destination.
        int radius=wildlifeGlides().isEmpty()?2:3;
        for(int yy=Math.max(0,(int)y-radius);yy<=Math.min(area.size-1,(int)y+radius);yy++){
            for(int xx=Math.max(0,(int)x-radius);xx<=Math.min(area.size-1,(int)x+radius);xx++){
                int tile=yy*180+xx,item=(objects[tile]&255)-1;
                if(tile==exclude||item<0||item==PLACEHOLDER_ITEM||animalsOnly&&!isRoamingSpecies(item))continue;
                double d=interactionDistance(tile);
                if(d<=INTERACTION_REACH&&d<distance){distance=d;best=tile;}
            }
        }
        return best;
    }
    public String interact(){
        try {
            return interact(()->{});
        }catch(IOException impossible){
            throw new AssertionError(impossible);
        }
    }

    /**
     * World interaction as one saved operation. A pickup or obstacle clearing
     * that cannot be saved is rolled back completely, so the backpack and the
     * map never disagree with the last valid save after a restart.
     */
    String interact(SaveCommit save)throws IOException {
        int index=interactionTarget();
        if(!isDead()&&!afloat&&index>=0&&near(index,1.8f)){
            int id=objectAt(index);
            if(id==17||id==9||id==10||id==ExpansionCatalog.HAMMOCK
                ||id==ExpansionCatalog.SHELTER)return longRest(index,save);
        }
        int[] previousInventory=inventory.clone();
        byte[] previousObjects=objects.clone();
        byte[] previousCoveObjects=coveObjects.clone();
        byte[] previousReefObjects=reefObjects.clone();
        byte[] previousFogObjects=fogObjects.clone();
        ExpansionState previousExpansion=new ExpansionState();
        previousExpansion.restore(expansion.snapshot());
        int previousFishTrapDay=expansion.fishTrapDay;
        float previousEnergy=energy;
        IslandStory.StorySnapshot previousStory=story.storySnapshot();
        int previousSelected=selected,previousNoticeRevision=noticeRevision;
        String previousNotice=notice;
        String result=interactInternal();
        boolean changed=previousEnergy!=energy||previousSelected!=selected
            ||previousFishTrapDay!=expansion.fishTrapDay
            ||!Arrays.equals(previousFogObjects,fogObjects)
            ||!Arrays.equals(previousExpansion.encode(),expansion.encode())
            ||previousStory.flags()!=story.storyFlags||previousStory.claimed()!=story.dailyClaimed
            ||!Arrays.equals(previousStory.progress(),story.dailyProgress)
            ||!Arrays.equals(previousInventory,inventory)
            ||!Arrays.equals(previousObjects,objects)
            ||!Arrays.equals(previousCoveObjects,coveObjects)
            ||!Arrays.equals(previousReefObjects,reefObjects);
        if(!changed)return result;
        try {
            save.commit();
        }catch(IOException e){
            System.arraycopy(previousInventory,0,inventory,0,inventory.length);
            System.arraycopy(previousObjects,0,objects,0,objects.length);
            System.arraycopy(previousCoveObjects,0,coveObjects,0,coveObjects.length);
            System.arraycopy(previousReefObjects,0,reefObjects,0,reefObjects.length);
            System.arraycopy(previousFogObjects,0,fogObjects,0,fogObjects.length);
            expansion.fishTrapDay=previousFishTrapDay;
            energy=previousEnergy;selected=previousSelected;
            story.storyRestore(previousStory);
            notice=previousNotice;noticeRevision=previousNoticeRevision;deed.undo();
            throw e;
        }
        return result;
    }

    private String interactInternal(){
        if(isDead())return DEAD_MESSAGE;
        if(afloat)return "Szállj partra a tárgy használatához.";
        int index=interactionTarget();
        if(index<0)return "Nincs elérhető tárgy a közelben.";
        if(!near(index,1.8f))return "Menj közelebb: "+data.items[objectAt(index)].name;
        int id=objectAt(index);
        if(inReef()&&index==QuietReef.CAMP_BARREL_TILE&&id==50){
            boolean first=!storyHas(STORY_CAMP_FOUND);
            story.storyFlags|=STORY_CAMP_FOUND;
            String note="A hordóban egy lap: „Ha ezt olvasod, gyújtsd meg a tüzet a szirten. "
                +"A vízről csak azt a pontot látni.”";
            if(first&&storyHas(STORY_COVE_LOG))
                note+=" Ugyanaz a kéz írta, mint az öböl hajónapló-lapját.";
            return first?note:"Az elhagyott tábor hordója. A lap üzenete: jelzőtűz a szirten.";
        }
        if(id==PLACEHOLDER_ITEM)return "Ez nem felszedhető tárgy.";
        if(id==17||id==9||id==10)return rest(index);
        if(id==SINGLE_BED_ITEM||id==DOUBLE_BED_ITEM)
            return "Ágy: a Felvétel gombbal felveheted és máshol lerakhatod. Pihenni a zászlónál, a sátornál vagy a kunyhónál tudsz a Pihenés gombbal.";
        if(id==ROASTING_SPIT_ITEM||id==POT_ITEM)
            return data.items[id].name+": a Felvétel gombbal felveheted és máshol lerakhatod. Főzni a tűzrakóhely Főzés gombjával tudsz.";
        if(id==18||id==84)return "Itt építhetsz: "+data.items[id==18?19:94].name+". Nyisd meg a Készítés menüt.";
        if(isWorkshop(id))return data.items[id].name+" · A Készítés gombbal nyithatod meg a helyhez tartozó recepteket.";
        if(id==PIRATE_SHIP)return "A hajó elkészült. Megnyithatod a kaland összegzését.";
        if(id==RAFT_ITEM||id==ExpansionCatalog.SAIL_RAFT)
            return "A Felszállás gombbal használhatod a tutajt.";
        if(waters.holds(index))return waters.take(index);
        if(id==ExpansionCatalog.FISH_TRAP){
            // One catch per day, tracked by the trap's saved day marker.
            if(expansion.fishTrapDay==day)return "A halcsapda ma már adott halat. Holnap újra megnézheted.";
            if(inventory[40]>=MAX_ITEM_AMOUNT)
                return "Ebből már nem fér több a tarisznyádba: "+data.items[40].name;
            expansion.fishTrapDay=day;
            // By the water, where it belongs, twice as many swim into it.
            boolean two=besideWater(index)&&inventory[40]<MAX_ITEM_AMOUNT-1;
            inventory[40]+=two?2:1;
            recordQuestEvent(QuestManager.EV_PICKUP,40);
            deed.begin(Deed.GET,40,index,0);
            selected=-1;return two?"A halcsapdában két barna hal vár. +2 Barna hal":"A halcsapdában egy barna hal vár. +1 Barna hal";
        }
        if(id==ExpansionCatalog.SALT_PAN){
            // One tray of salt per sunny day, tracked in the Nova block.
            if(weather()!=WeatherSystem.SUNNY&&weather()!=WeatherSystem.HEAT)
                return "A sólepárlóban még víz áll. Napos időben só marad benne.";
            if(expansion.nova[Nova.PAN_DAY]==day)return "A sólepárlóból ma már szedtél sót. Holnap újra megpróbálhatod.";
            if(inventory[ExpansionCatalog.SALT]>=MAX_ITEM_AMOUNT)
                return "Ebből már nem fér több a tarisznyádba: "+data.items[ExpansionCatalog.SALT].name;
            expansion.nova[Nova.PAN_DAY]=day;
            inventory[ExpansionCatalog.SALT]++;
            recordQuestEvent(QuestManager.EV_PICKUP,ExpansionCatalog.SALT);
            deed.begin(Deed.GET,ExpansionCatalog.SALT,index,0);
            selected=-1;return "A sólepárlóban friss só várt. +1 Só";
        }
        if(id==ExpansionCatalog.BIG_CHEST)
            return "Fejlesztett láda: a Tároló gombbal nyithatod meg, nagyobb kapacitással.";
        if(id==ExpansionCatalog.HAMMOCK||id==ExpansionCatalog.SHELTER)
            return rest(index);
        if(id==ExpansionCatalog.TREASURE){
            currentObjects()[index]=0;
            if(inventory[id]<MAX_ITEM_AMOUNT)inventory[id]++;
            expansion.endgameFlags|=ExpansionState.END_TREASURE;
            recordQuestEvent(QuestManager.EV_PICKUP,id);
            deed.gather(id,index,0);
            recordQuestEvent(QuestManager.EV_ENDGAME,ExpansionState.END_TREASURE);
            selected=-1;
            return "Megtaláltad a Ködsziget kincsét: egy vasalt láda, tele régi érmékkel. +1 Kincsesláda";
        }
        GameData.Item item=data.items[id];
        if(id==SHARK_ITEM)return "Cápa! Íjjal nem ejtheted el. Maradj távol tőle.";
        if(item.attributes[2]>0)return "Ehhez használd: "+data.items[item.attributes[2]].name+".";
        int tool=id==37||id==Homestead.ROPE?0:item.attributes[0]; // The pack only knows crafted planks and ropes; those washed ashore are picked up by hand.
        if(tool<0)return "Ehhez külön művelet kell, amely ebben a próbaváltozatban még nem érhető el.";
        if(tool>0&&inventory[tool]==0)return "Szükséges eszköz: "+data.items[tool].name
            +(campStorage[tool]>0?". A tábori tárolóban van: vedd ki a zászlónál, sátornál vagy kunyhónál.":".");
        if(inventory[id]>=MAX_ITEM_AMOUNT)return "Ebből már nem fér több a tarisznyádba: "+item.name;
        currentObjects()[index]=0;inventory[id]++;energy=Math.max(0,energy+Math.min(0,item.attributes[6]));
        if(id==3)recordDailyEvent(DAILY_STONE);
        recordQuestEvent(QuestManager.EV_PICKUP,id);
        deed.gather(id,index,tool);
        selected=-1;return "+1 "+item.name;
    }
    /** The sea, a channel or the tidal flat touches this tile; the spring of Fog Island holds no fish. */
    boolean besideWater(int tile){
        for(int step:new int[]{1,-1,180,-180}){
            int xx=(tile+step)%180,yy=(tile+step)/180;
            if(tile+step>=0&&Math.abs(xx-tile%180)<2&&area.contains(xx,yy)
                &&(waterTile(xx,yy)||area!=Area.FOG&&mapTile(GameData.TERRAIN,xx,yy)==4))return true;
        }
        return false;
    }
    int interactionTarget(){
        if(selected<0||objectAt(selected)<0||objectAt(selected)==PLACEHOLDER_ITEM)return nearest();
        if(withinReach(selected))return selected;
        int local=nearest();
        return local>=0?local:selected;
    }

    static boolean isWorkshop(int item){
        return item==CAMPFIRE_ITEM||item==34||item==88||item==117||item==ExpansionCatalog.DRYING_RACK;
    }

    boolean isClothing(int item){
        if(item<0||item>=data.items.length)return false;
        int slot=data.items[item].clothingSlot;
        return slot>=0&&slot<clothing.length;
    }

    boolean isWorn(int item){
        return isClothing(item)&&clothing[data.items[item].clothingSlot]==item;
    }

    int wornItem(int slot){return clothing[slot];}

    String clothingProtection(int item){
        if(isClothing(item)){
            for(AnimalThreat threat:ANIMAL_THREATS){
                if(threat.protectionSlot==data.items[item].clothingSlot){
                    return data.items[threat.item].name+" támadásakor viselve felezi a sebzést.";
                }
            }
        }
        return "";
    }

    boolean toggleClothing(int item,SaveCommit save)throws IOException {
        if(isDead()||!isClothing(item)||(!isWorn(item)&&inventory[item]==0))return false;
        int slot=data.items[item].clothingSlot;
        int previous=clothing[slot];
        if(previous>=0&&inventory[previous]>=MAX_ITEM_AMOUNT)return false;
        if(previous>=0)inventory[previous]++;
        if(previous!=item)inventory[item]--;
        clothing[slot]=previous==item?-1:item;
        try {
            save.commit();
        }catch(IOException e){
            clothing[slot]=previous;
            if(previous!=item)inventory[item]++;
            if(previous>=0)inventory[previous]--;
            throw e;
        }
        return true;
    }
    private String rest(int index){
        return campRest.rest(index);
    }
    int restMinutes(int tile){
        return campRest.restMinutes(tile);
    }
    float weatherRestFactor(int tile){
        return campRest.weatherRestFactor(tile);
    }
    String campPreview(int tile){
        return campRest.campPreview(tile);
    }
    float longRestFood(){
        return campRest.longRestFood();
    }
    float longRestWater(){
        return campRest.longRestWater();
    }
    String longRest(int tile,SaveCommit save)throws IOException{
        return campRest.longRest(tile, save);
    }
    public boolean restTarget(){
        return campRest.restTarget();
    }
    String shortRestPreview(){
        return campRest.shortRestPreview();
    }
    boolean shortRest(int tile,SaveCommit save)throws IOException{
        return campRest.shortRest(tile, save);
    }
    private boolean canReachCampObject(int tile){
        return campRest.canReachCampObject(tile);
    }
    boolean canRestAt(int tile){
        return campRest.canRestAt(tile);
    }
    private static boolean restingPlace(int item){
        return CampRest.restingPlace(item);
    }
    boolean canOpenCampStorage(int tile){
        if(!canReachCampObject(tile))return false;
        int item=objectAt(tile);
        return (restingPlace(item)&&item!=SINGLE_BED_ITEM&&item!=DOUBLE_BED_ITEM)
            ||item==ExpansionCatalog.BIG_CHEST;
    }

    int campAmount(int item){return campStorage[item];}

    int campStorageCapacity(){
        // Existing stores above the base capacity stay readable and
        // removable; the cap only limits putting more in.
        return contextAvailable(ExpansionCatalog.BIG_CHEST)?1000:300;
    }
    int campStoredTotal(){int n=0;for(int amount:campStorage)n+=amount;return n;}
    int campTransferLimit(int tile,int item,boolean take){
        if(item<0||item>=inventory.length||!canOpenCampStorage(tile))return 0;
        int source=take?campStorage[item]:inventory[item];
        int destination=take?inventory[item]:campStorage[item];
        int limit=Math.min(source,MAX_ITEM_AMOUNT-destination);
        if(!take)limit=Math.min(limit,Math.max(0,campStorageCapacity()-campStoredTotal()));
        return Math.max(0,limit);
    }

    boolean transferCampItems(int tile,int item,int count,boolean take,SaveCommit save)throws IOException {
        if(count<=0||count>campTransferLimit(tile,item,take))return false;
        int inventoryChange=take?count:-count;
        inventory[item]+=inventoryChange;
        campStorage[item]-=inventoryChange;
        try {
            save.commit();
        }catch(IOException e){
            inventory[item]-=inventoryChange;
            campStorage[item]+=inventoryChange;
            throw e;
        }
        return true;
    }
    static String statText(float value){
        float rounded=Math.round(value*10)/10f;
        return rounded==Math.round(rounded)?Integer.toString(Math.round(rounded))
            :Float.toString(rounded).replace('.',',');
    }

    public String restPreview(){
        boolean crossesDawn=hour<4||hour+LONG_REST_HOURS>=28;
        boolean newDay=hour+LONG_REST_HOURS>=24;
        return "8 óra telik el. Élelem: "+statText(food)+" → "+statText(longRestFood())
                +", víz: "+statText(water)+" → "+statText(longRestWater())
                +". Erő: "+statText(energy)+" → 100. Élet: változatlan."
                +(newDay?" Új nap kezdődik.":"")
                +(crossesDawn?" Hajnalban (04:00) megújulnak a természeti készletek.":"")
                +(longRestFood()<=0||longRestWater()<=0
                    ?" Kevés a készleted: pihenés előtt egyél és igyál!":"");
    }
    public boolean contextAvailable(int context){
        return crafting.contextAvailable(context);
    }
    private int availableTool(int id){
        return crafting.availableTool(id);
    }
    public int toolAmount(int id){
        return crafting.toolAmount(id);
    }
    boolean hasRecipeIngredients(GameData.Recipe recipe){
        return crafting.hasRecipeIngredients(recipe);
    }
    public String missing(GameData.Recipe recipe){
        return crafting.missing(recipe);
    }
    public String craft(int id){
        return crafting.craft(id);
    }
    String craftAndSave(int id,SaveCommit save)throws IOException{
        return crafting.craftAndSave(id, save);
    }
    String craftAndSave(int id,int site,SaveCommit save)throws IOException{
        return crafting.craftAndSave(id, site, save);
    }
    int[] buildingSites(){
        return crafting.buildingSites();
    }
    boolean dryBuildingGround(int tx,int ty){
        return crafting.dryBuildingGround(tx, ty);
    }
    private boolean dryBuildingGround(Area map,int tx,int ty){
        return crafting.dryBuildingGround(map, tx, ty);
    }
    private void relocateWetBuildings(Area map,byte[] world,float atHour,int playerTile){
        crafting.relocateWetBuildings(map, world, atHour, playerTile);
    }
    static boolean isMovableCampItem(int id){
        return IslandCrafting.isMovableCampItem(id);
    }
    boolean canPackCampItem(int tile){
        return crafting.canPackCampItem(tile);
    }
    boolean packCampItem(int tile,SaveCommit save)throws IOException{
        return crafting.packCampItem(tile, save);
    }
    boolean placeCampItem(int id,SaveCommit save)throws IOException{
        return crafting.placeCampItem(id, save);
    }
    boolean placeItem(int id,int tile,SaveCommit save)throws IOException{
        return crafting.placeItem(id, tile, save);
    }
    boolean canPackTent(int tile){
        return crafting.canPackTent(tile);
    }
    boolean packTent(int tile,SaveCommit save)throws IOException{
        return crafting.packTent(tile, save);
    }
    boolean placeTent(SaveCommit save)throws IOException{
        return crafting.placeTent(save);
    }
    public String eat(int id){
        try{
            return eatAndSave(id,()->{});
        }catch(IOException impossible){
            throw new AssertionError(impossible);
        }
    }

    boolean canCookAt(int tile){
        return !isDead()&&!afloat&&harvest==null&&tile>=0&&tile<currentObjects().length
            &&near(tile,1.8f)&&objectAt(tile)==CAMPFIRE_ITEM;
    }

    boolean isCampfireFood(int item){
        return item>=0&&item<data.items.length&&data.items[item].attributes[1]==CAMPFIRE_ITEM;
    }

    String cookAndEat(int tile,int item,SaveCommit save)throws IOException {
        if(!canCookAt(tile))return "Menj vissza a tűzrakóhelyhez.";
        if(!isCampfireFood(item))return "Ezt az ételt itt nem kell elkészíteni.";
        return eatAndSave(item,save);
    }

    String eatAndSave(int id,SaveCommit save)throws IOException {
        String need=consumptionRequirement(id);if(!need.isEmpty())return need;
        float previousFood=food,previousWater=water,previousHealth=health;
        int previousIllness=expansion.nova[Nova.ILL];
        IslandStory.StorySnapshot before=story.storySnapshot();
        GameData.Item item=data.items[id];int eaten=Meals.food(this,id),drunk=Meals.water(this,id);inventory[id]--;
        if(id==ExpansionCatalog.WATER_SKIN)expansion.emptySkins=Math.min(MAX_ITEM_AMOUNT,expansion.emptySkins+1);
        // -1 in the original nutrition columns means no effect, not -1 point.
        food=clamp(food+eaten);water=clamp(water+drunk);
        health=clamp(health+item.attributes[6]);
        // Herbal tea eases an illness, honey tea more so (Exposure keeps the state).
        if(id==ExpansionCatalog.HERB_TEA)exposure.changeIllness(-35);
        else if(id==ExpansionCatalog.HONEY_TEA)exposure.changeIllness(-70);
        recordQuestEvent(QuestManager.EV_EAT,id);
        try{
            save.commit();
        }catch(IOException e){
            inventory[id]++;
            food=previousFood;
            water=previousWater;
            health=previousHealth;story.storyRestore(before);
            expansion.nova[Nova.ILL]=previousIllness;
            throw e;
        }
        if(isDead()){stop();harvest=null;}
        else deed.swallow(id,SoundScene.isDrink(this,id));
        return "Elfogyasztottad: "+item.name+(isDead()?". Az életerőd elfogyott.":"");
    }
    public String consumptionRequirement(int id){
        if(isDead())return DEAD_MESSAGE;
        if(id<0||id>=inventory.length||inventory[id]<=0)return "Nincs nálad ilyen tárgy.";
        GameData.Item item=data.items[id];if(item.attributes[1]<0)return "Ez nem fogyasztható.";
        int tool=item.attributes[1];
        if(tool==CAMPFIRE_ITEM){
            // A campfire is a place, not a backpack tool: only a placed fire
            // within the same distance as the cooking panel satisfies it.
            for(int yy=Math.max(0,(int)y-2);yy<=Math.min(179,(int)y+2);yy++)
                for(int xx=Math.max(0,(int)x-2);xx<=Math.min(179,(int)x+2);xx++){
                    int i=yy*180+xx;
                    if(objectAt(i)==CAMPFIRE_ITEM&&near(i,1.8f))return "";
                }
            return "Szükséges: "+data.items[tool].name+" a közelben";
        }
        return tool>0&&availableTool(tool)==0?"Szükséges: "+data.items[tool].name:"";
    }
    static int nutritionEffect(int value){return value==-1?0:value;}
    private static String signed(int value){return value>0?"+"+value:Integer.toString(value);}
    public String consumptionEffects(int id){
        GameData.Item item=data.items[id];
        return "Élelem "+signed(Meals.food(this,id))+" · Víz "
                +signed(Meals.water(this,id))+" · Élet "+signed(item.attributes[6]);
    }

    /**
     * The panel preview: the original item effect plus the exact clamped
     * result eatAndSave will produce from the current values, so a full bar
     * never promises more than the execution delivers.
     */
    public String consumptionPreview(int id){
        return consumptionEffects(id)+"\n"+consumptionPreview(id,1);
    }
    /** Where his needs would stand after eating that many. */
    String consumptionPreview(int id,int count){
        GameData.Item item=data.items[id];
        return "Élelem "+statText(food)+" → "+statText(clamp(food+count*Meals.food(this,id)))
                +" · Víz "+statText(water)+" → "+statText(clamp(water+count*Meals.water(this,id)))
                +" · Élet "+statText(health)+" → "+statText(clamp(health+count*item.attributes[6]));
    }
    public String survivalWarning(){
        if(isDead())return "Az életerőd elfogyott.";
        if(health<=10)return "Veszélyesen kevés élet! Keress biztonságot és gyógyító élelmet.";
        if(water<=10)return "Kevés a víz! Egy lédús gyümölcs segíthet.";
        if(food<=10)return "Kevés az élelem! Egyél a tarisznyádból.";
        if(energy<=10)return "Kimerültél. Keress tábort a pihenéshez.";
        return "";
    }
    static float clamp(float n){return Math.max(0,Math.min(100,n));}
    public boolean nearWater(int terrain){
        int tx=(int)x,ty=(int)y;
        for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){int xx=tx+d[0],yy=ty+d[1];
            if(area.contains(xx,yy)&&mapTile(GameData.TERRAIN,xx,yy)==terrain)return true;
        }return false;
    }
    public boolean coconutPalm(int tile){
        return tile>=0&&area.contains(tile%180,tile/180)&&mapTile(GameData.DECOR,tile%180,tile/180)==18;
    }
    public int nearestPalm(){return Palm.nearest(this);}
    static final int CAMP_FISHING_RADIUS=8;
    /** Quality of the deep-water spot he can cast to: 0 poor, 1 average, 2 rich; -1 without one. */
    public int fishingSpotQuality(){
        int tile=Pool.water(this,5);
        if(tile<0)return -1;
        if(Instruments.anchored(this))return 2;
        int quality=Math.floorMod(tile*2654435761L>>>7,3)==0?0:Math.floorMod(tile*40503L>>>3,3)==0?2:1;
        return nearOwnCamp()?Math.min(2,quality+1):quality;
    }
    public boolean nearOwnCamp(){
        byte[] objs=currentObjects();
        for(int yy=Math.max(0,(int)y-CAMP_FISHING_RADIUS);yy<=Math.min(179,(int)y+CAMP_FISHING_RADIUS);yy++)
            for(int xx=Math.max(0,(int)x-CAMP_FISHING_RADIUS);xx<=Math.min(179,(int)x+CAMP_FISHING_RADIUS);xx++){
                int tile=yy*180+xx;
                if(tile>=objs.length)continue;
                int item=(objs[tile]&255)-1;
                if((item==17||item==TENT_ITEM||item==10)&&Math.hypot(xx+.5-x,yy+.5-y)<=CAMP_FISHING_RADIUS)return true;
            }
        return false;
    }
    public String fishingSpotName(){
        int q=fishingSpotQuality();
        if(q<0)return "";
        return (nearOwnCamp()?"Táborparti ":"")+(q==0?"szegényes":q==1?"átlagos":"gazdag")+" horgászhely";
    }
    private int harvestConsumable(int tool){return tool==14?90:tool==83?26:tool==81?45:3;}
    public String harvestRequirement(int tool,int target){
        if(isDead())return DEAD_MESSAGE;
        if(afloat)return "Szállj partra az eszköz használatához.";
        if(harvest!=null)return "Már folyamatban van egy művelet.";
        if(tool!=14&&tool!=83&&tool!=81&&tool!=HarvestGame.COCONUT)return "Ez nem használható ebben a minijátékban.";
        if(inventory[tool]<=0)return "Szükséges eszköz: "+data.items[tool].name;
        int bait=harvestConsumable(tool);
        if(inventory[bait]<=0&&!(tool==HarvestGame.BOW&&expansion.arrows>0))return "Szükséges: "+data.items[bait].name;
        if(tool==HarvestGame.COCONUT){
            if(!coconutPalm(target))return "Állj egy kókuszpálma mellé, vagy válaszd ki a pályán.";
            if(!near(target,Palm.THROW))return "Menj közelebb a kókuszpálmához.";
        }else if(tool==81){
            if(!huntable(target))return "Válassz egy vadászható állatot.";
            if(!combat.inSight(target))return "Menj közelebb az állathoz.";
        }else if(Pool.water(this,tool==83?4:5)<0)return tool==83?"A hálót sekély víz (világos part) mellett használd.":"A botot mélyebb víz (türkiz tenger) mellett használd.";
        return "";
    }
    public String startHarvest(int tool,int target,long seed){
        String missing=harvestRequirement(tool,target);if(!missing.isEmpty())return missing;
        if(tool==HarvestGame.BOW)return "Az íjat a gomb nyomva tartásával feszítsd meg.";
        if(tool!=HarvestGame.COCONUT)inventory[harvestConsumable(tool)]--; // Reserve once, also on cancellation/restart.
        stop();combat.letGo();
        harvest=new HarvestGame(tool,target,seed,tool==14?fishingSpotQuality():1);
        if(tool==HarvestGame.COCONUT){harvest.bag=inventory;face(target%180+.5f-x,target/180+.5f-y);}
        else{
            harvest.pool=Pool.find(this,tool==HarvestGame.NET?4:5);
            face(harvest.pool.x()-x,harvest.pool.y()-y);
        }
        return "";
    }
    /** The caller can undo a reservation if it could not save the start. */
    void rollbackHarvestStart(){
        if(harvest.tool!=HarvestGame.COCONUT)inventory[harvestConsumable(harvest.tool)]++;
        harvest=null;
    }
    public String finishHarvest(){
        if(isDead()){harvest=null;stop();return DEAD_MESSAGE;}
        HarvestGame game=harvest;if(game==null||!game.finished)return "A művelet még tart.";
        animalContact.clear();
        harvest=null;
        if(game.won){
            int reward=game.reward;
            if(inventory[reward]>=MAX_ITEM_AMOUNT)
                return "Siker! A tarisznyád tele van, a jutalom nem fért el: "+data.items[reward].name;
            int amount=Math.min(game.amount(),MAX_ITEM_AMOUNT-inventory[reward]);
            inventory[reward]+=amount;
            boolean rodBroke=false,mended=false;
            if(game.tool==HarvestGame.ROD){
                recordDailyEvent(DAILY_FISHING);
                if(++expansion.rodCatches>=SurvivalRules.CATCHES_PER_ROD){
                    expansion.rodCatches=0;
                    mended=inventory[ExpansionCatalog.REPAIR_KIT]>0;
                    rodBroke=!mended;
                    inventory[mended?ExpansionCatalog.REPAIR_KIT:HarvestGame.ROD]--;
                }
            }
            if(game.tool==HarvestGame.COCONUT)recordDailyEvent(DAILY_COCONUT);
            recordQuestEvent(QuestManager.EV_MINIGAME,game.tool);
            return "Siker! +"+amount+" "+data.items[reward].name+(rodBroke?" · A horgászbot eltört.":mended?" · A horgászbot megrepedt. A javítókészlettel rendbe hoztad.":"");
        }
        if(game.snapped)return "Elszakadt a zsinór. Engedj rajta, amikor a mutató pirosba ér.";
        if(game.rodTimeExpired())
            return "Lejárt a horgászat 45 másodperce. A giliszta elfogyott, hal nem került a tarisznyába.";
        return game.tool==83?"Most "+game.total+" hal került a hálóba; a cél 10. Próbáld újra.":game.tool==HarvestGame.COCONUT?"Most nem esett le kókusz. Egy kő egy kókuszt ver le.":"Ezúttal nem sikerült. Próbáld újra.";
    }
    @FunctionalInterface
    interface SaveCommit {
        void commit() throws IOException;
    }

    String finishHarvestAndSave(SaveCommit save) throws IOException {
        HarvestGame game=harvest;
        if(game==null||!game.finished)throw new IllegalStateException("No finished minigame");
        float previousHealth=health;
        IslandStory.StorySnapshot previousStory=story.storySnapshot();
        String previousDeathNotice=animalDeathNotice;
        Map<Integer,Float> previousContact=new HashMap<>(animalContact);
        int previousSelection=selected;
        int reward=game.won?game.reward:-1;
        int previousAmount=reward>=0?inventory[reward]:0;
        int previousRods=inventory[HarvestGame.ROD],previousKits=inventory[ExpansionCatalog.REPAIR_KIT];

        String result=finishHarvest();
        try {
            save.commit();
        } catch(IOException e) {
            harvest=game;
            story.storyRestore(previousStory);
            health=previousHealth;
            animalDeathNotice=previousDeathNotice;
            animalContact.clear();animalContact.putAll(previousContact);
            selected=previousSelection;
            if(reward>=0)inventory[reward]=previousAmount;
            inventory[HarvestGame.ROD]=previousRods;inventory[ExpansionCatalog.REPAIR_KIT]=previousKits;
            throw e;
        }
        return result;
    }

    boolean canAddReward(int item,int amount){
        return !isDead()&&amount>0&&item>=0&&item<inventory.length
            &&amount<=MAX_ITEM_AMOUNT-inventory[item];
    }

    boolean addRewardBonus(int item,int amount,SaveCommit save)throws IOException {
        if(!canAddReward(item,amount))return false;
        inventory[item]+=amount;
        try{save.commit();}
        catch(IOException e){inventory[item]-=amount;throw e;}
        return true;
    }

    public void cancelHarvest(){harvest=null;animalContact.clear();stop();say("A művelet megszakadt. Az elhasznált csali vagy kő nem jár vissza.");}
    // ---- Story expansion (native, not original content) ----
    // Stable one-time chapter flags, saved in CSV8. The classic route and
    // its ending need none of these; they only record the optional cove
    // thread, the reef finale and the daily-task state.
    static final int STORY_COVE_LANDED=1, STORY_COVE_LOG=2, STORY_CLASSIC_DONE=4,
        STORY_REEF_STARTED=8, STORY_CAMP_FOUND=16, STORY_SIGNAL_LIT=32,
        STORY_ANSWER_SEEN=64, STORY_HOME=128, STORY_STAY=256,
        STORY_PATH_CAMP=512, STORY_PATH_HARBOR=1024, STORY_PATH_SIGNAL=2048;
    static final int DAILY_STONE=0, DAILY_FISHING=1, DAILY_COCONUT=2,
        DAILY_CRAFT=3, DAILY_EAT=4, DAILY_REST=5, DAILY_SAIL=6,
        DAILY_PICKUP=7, DAILY_MINIGAME=8, DAILY_VISIT=9;
    final QuestManager quests=new QuestManager();
    final Deed deed=new Deed();
    final SitRest sit=new SitRest(this);
    void recordQuestEvent(int event,int item){
        story.recordQuestEvent(event, item);
    }
    void checkSelfSufficient(){
        story.checkSelfSufficient();
    }
    String expeditionRequirement(){
        return story.expeditionRequirement();
    }
    String sailToFogIsland(SaveCommit save)throws IOException{
        return story.sailToFogIsland(save);
    }
    String returnFromFogIsland(SaveCommit save)throws IOException{
        return story.returnFromFogIsland(save);
    }
    String repairLighthouse(SaveCommit save)throws IOException{
        return story.repairLighthouse(save);
    }
    String tendLighthouse(SaveCommit save)throws IOException{
        return story.tendLighthouse(save);
    }
    String gatherPool(SaveCommit save)throws IOException{
        return story.gatherPool(save);
    }
    String signalRescueShip(SaveCommit save)throws IOException{
        return story.signalRescueShip(save);
    }
    String drinkSpring(SaveCommit save)throws IOException{
        return story.drinkSpring(save);
    }
    String chooseEndless(SaveCommit save)throws IOException{
        return story.chooseEndless(save);
    }
    int explorationPercent(){
        return story.explorationPercent();
    }
    String startQaFogIsland(SaveCommit save)throws IOException{
        return story.startQaFogIsland(save);
    }
    String startQaWeatherEndgame(SaveCommit save)throws IOException{
        return story.startQaWeatherEndgame(save);
    }
    String claimQuestReward(int index,SaveCommit save)throws IOException{
        return story.claimQuestReward(index, save);
    }
    String startQaQuests(SaveCommit save)throws IOException{
        return story.startQaQuests(save);
    }
    boolean storyHas(int flag){
        return story.storyHas(flag);
    }
    int storyFlags(){
        return story.storyFlags();
    }
    void savingStory(Runnable change,Runnable undo,SaveCommit save)throws IOException{
        story.savingStory(change, undo, save);
    }
    void ensureDailyTasks(){
        story.ensureDailyTasks();
    }
    int dailyTaskCount(){
        return story.dailyTaskCount();
    }
    int dailyTaskId(int slot){
        return story.dailyTaskId(slot);
    }
    int dailyTaskTarget(int slot){
        return story.dailyTaskTarget(slot);
    }
    int dailyTaskProgress(int slot){
        return story.dailyTaskProgress(slot);
    }
    boolean dailyTaskClaimed(int slot){
        return story.dailyTaskClaimed(slot);
    }
    String dailyTaskLabel(int slot){
        return story.dailyTaskLabel(slot);
    }
    private void recordDailyEvent(int kind){
        story.recordDailyEvent(kind);
    }
    String claimDailyTask(int slot,SaveCommit save)throws IOException{
        return story.claimDailyTask(slot, save);
    }
    String startQaReefAdventure(SaveCommit save)throws IOException{
        return story.startQaReefAdventure(save);
    }
    String startReefAdventure(SaveCommit save)throws IOException{
        return story.startReefAdventure(save);
    }
    /** Second-wave story actions, below every first-wave one. */
    static final int ACTION_HIVE=46, ACTION_STARS=47, ACTION_BRIDGE=48;
    int storyAction(){
        int action=story.storyAction();
        if(action!=0||afloat||isDead()||!inIsland())return action;
        for(int hive=0;hive<3;hive++)if(near(WildHive.tile(hive),1.8f)&&WildHive.ready(this,hive))return ACTION_HIVE;
        for(int site=0;site<RopeBridges.SITES;site++)
            if((near(RopeBridges.endTile(site,0),1.8f)||near(RopeBridges.endTile(site,1),1.8f))&&RopeBridges.canBuild(this,site))return ACTION_BRIDGE;
        if(StarWatch.clearNight(this)&&(inventory[22]>0||inventory[ExpansionCatalog.NAV_KIT]>0)&&!StarWatch.allFound(this))return ACTION_STARS;
        return 0;
    }
    String storyActionLabel(){
        return switch(storyAction()){
            case ACTION_HIVE->"Kaptár";
            case ACTION_STARS->"Csillagles";
            case ACTION_BRIDGE->"Kötélhíd építése";
            default->story.storyActionLabel();
        };
    }
    private int[] novaBackup(){return expansion.nova.clone();}
    private void novaRestore(int[] backup){System.arraycopy(backup,0,expansion.nova,0,backup.length);}
    String harvestHive(SaveCommit save)throws IOException{
        int hive=-1;
        for(int h=0;h<3;h++)if(near(WildHive.tile(h),1.8f)){hive=h;break;}
        if(hive<0)return "Nincs kaptár a közeledben.";
        int[] bag=inventory.clone();float hp=health;int[] nova=novaBackup();
        String result=WildHive.harvest(this,hive);
        try{save.commit();}
        catch(IOException e){System.arraycopy(bag,0,inventory,0,bag.length);health=hp;novaRestore(nova);throw e;}
        return result;
    }
    String observeStars(SaveCommit save)throws IOException{
        int[] bag=inventory.clone();int[] nova=novaBackup();
        String result=StarWatch.observe(this);
        if(StarWatch.allFound(this)&&inventory[ExpansionCatalog.STAR_CHART]==0){
            inventory[ExpansionCatalog.STAR_CHART]++;
            result+=" Az utolsó képpel összeállt az ég térképe: elkészült a csillagtérképed.";
        }
        String note=StarWatch.fridayNote(StarWatch.found(this));
        try{save.commit();}
        catch(IOException e){System.arraycopy(bag,0,inventory,0,bag.length);novaRestore(nova);throw e;}
        if(note!=null)say(note);
        return result;
    }
    String buildBridge(SaveCommit save)throws IOException{
        int site=-1;
        for(int s=0;s<RopeBridges.SITES;s++)
            if(near(RopeBridges.endTile(s,0),1.8f)||near(RopeBridges.endTile(s,1),1.8f)){site=s;break;}
        if(site<0)return "Nincs hídépítő hely a közeledben.";
        int[] bag=inventory.clone();int[] nova=novaBackup();
        String result=RopeBridges.build(this,site);
        try{save.commit();}
        catch(IOException e){System.arraycopy(bag,0,inventory,0,bag.length);novaRestore(nova);throw e;}
        return result;
    }
    String experimentCook(int tile,SaveCommit save)throws IOException{
        int[] bag=inventory.clone();int[] nova=novaBackup();
        String result=DiscoveryCooking.tryCook(this,tile);
        if(result==null)return "Most nincs nálad olyan alapanyag, amit érdemes lenne együtt kipróbálni.";
        try{save.commit();}
        catch(IOException e){System.arraycopy(bag,0,inventory,0,bag.length);novaRestore(nova);throw e;}
        return result;
    }
    String readCoveLog(SaveCommit save)throws IOException{
        return story.readCoveLog(save);
    }
    String openReefShortcut(SaveCommit save)throws IOException{
        return story.openReefShortcut(save);
    }
    String lightSignalFire(SaveCommit save)throws IOException{
        return story.lightSignalFire(save);
    }
    int glowingPathCount(){
        return story.glowingPathCount();
    }
    String observeGlowingPath(SaveCommit save)throws IOException{
        return story.observeGlowingPath(save);
    }
    String startQaGlowingPath(SaveCommit save)throws IOException{
        return story.startQaGlowingPath(save);
    }
    String chooseFinale(boolean home,SaveCommit save)throws IOException{
        return story.chooseFinale(home, save);
    }

    /** CSV10 is written only once expansion state actually differs. */
    private boolean expansionTouched(){
        if(!expansion.isDefault()||area==Area.FOG)return true;
        for(int i=120;i<inventory.length;i++)
            if(inventory[i]>0||campStorage[i]>0)return true;
        if(!Arrays.equals(fogObjects,FogIsland.initialObjects()))return true;
        for(byte[] world:new byte[][]{objects,coveObjects,reefObjects})
            for(byte b:world)if((b&255)>120)return true;
        int[] questData=quests.encode();
        for(int i=1;i+2<questData.length;i+=3)if(questData[i]>=32)return true;
        return false;
    }
    /** Written only while he has cooked food, so that every other save keeps its layout. */
    private boolean cookedFood(){
        for(int i=Kitchen.FIRST;i<ExpansionCatalog.TORCH;i++)if(inventory[i]>0||campStorage[i]>0)return true;
        return false;
    }
    /** Pinned per version: the released builds wrote 160 items into CSV11 and CSV12, however many are known now. */
    private int savedItems(int version){return version>=SAVE_V13?inventory.length:version>=SAVE_V11?ExpansionCatalog.TORCH:version==SAVE_V10?Kitchen.FIRST:120;}
    /** Something only a CSV13 can hold: an item from the torch on in the bag, the chest or on the ground, names, the story, the second wave. */
    private boolean needsV13(){
        if(life.touched()||expansion.novaActive())return true;
        for(int i=ExpansionCatalog.TORCH;i<inventory.length;i++)if(inventory[i]>0||campStorage[i]>0)return true;
        for(byte[] world:new byte[][]{objects,coveObjects,reefObjects,fogObjects})
            for(byte b:world)if((b&255)>ExpansionCatalog.TORCH)return true;
        return false;
    }
    byte[] encodeSave()throws IOException {
        // Never write a save the loader would reject: validate every field
        // the loader range-checks before producing any bytes.
        if(direction<0||direction>3)throw new IOException("Invalid character direction");
        if(!area.contains(x,y)||!Float.isFinite(hour)||hour<0||hour>=24||day<1
                ||lastStoneRecoveryDay<0||lastStoneRecoveryDay>day)
            throw new IOException("Invalid saved position/time");
        for(float value:new float[]{health,food,water,energy})
            if(!Float.isFinite(value)||value<0||value>100)throw new IOException("Invalid stats");
        for(int amount:inventory)
            if(amount<0||amount>MAX_ITEM_AMOUNT)throw new IOException("Invalid item amount");
        for(int amount:campStorage)
            if(amount<0||amount>MAX_ITEM_AMOUNT)throw new IOException("Invalid item amount");
        for(int slot=0;slot<clothing.length;slot++){
            int item=clothing[slot];
            if(item!=-1&&(!isClothing(item)||data.items[item].clothingSlot!=slot))
                throw new IOException("Invalid equipped item");
        }
        boolean hasStorage=false;
        for(int amount:campStorage)if(amount>0){hasStorage=true;break;}
        // CSV7 is only written once a stone rescue happened, so untouched
        // saves keep the CSV5/CSV6 layout older builds can still read.
        // CSV8 likewise appears only once the reef state differs from its
        // initial data; it carries the CSV7 fields plus the reef objects
        // and the log-shortcut state. CSV1-CSV7 load with reef defaults.
        ensureDailyTasks();
        quests.syncStory(story.storyFlags);
        boolean version13=needsV13(),version12=version13||islands.touched(),version11=version12||cookedFood(),version10=version11||expansionTouched();
        boolean version9=version10||!quests.isDefault();
        boolean version8=version9||area==Area.REEF||reefShortcutOpen||story.storyFlags!=0
            ||story.dailyProgress[0]>0||story.dailyProgress[1]>0||story.dailyClaimed!=0
            ||!Arrays.equals(reefObjects,QuietReef.initialObjects());
        boolean version7=version8||lastStoneRecoveryDay>0;
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        DataOutputStream out=new DataOutputStream(bytes);
        out.writeInt(version13?SAVE_V13:version12?SAVE_V12:version11?SAVE_V11:version10?SAVE_V10:version9?SAVE_V9:version8?SAVE_V8:version7?SAVE_V7:hasStorage?SAVE_V6:SAVE_V5);
        out.writeUTF(data.sourceHash);
        out.writeFloat(x);out.writeFloat(y);out.writeFloat(hour);
        out.writeInt(day);
        for(float value:new float[]{health,food,water,energy})out.writeFloat(value);
        int itemCount=savedItems(version13?SAVE_V13:version11?SAVE_V11:version10?SAVE_V10:0);
        for(int i=0;i<itemCount;i++)out.writeInt(inventory[i]);
        out.write(objects);
        long[] flags=seen.toLongArray();
        out.writeLong(flags.length==0?0:flags[0]);
        out.writeByte(direction);
        out.writeInt(savedSelection(selected,currentObjects()));
        out.writeBoolean(afloat);
        out.writeByte(area.saveId);
        out.writeBoolean(visitedCove);
        for(int row=0;row<DriftwoodCove.SIZE;row++)out.write(coveObjects,row*180,DriftwoodCove.SIZE);
        for(int item:clothing)out.writeByte(item+1);
        if(hasStorage||version7)for(int i=0;i<itemCount;i++)out.writeInt(campStorage[i]);
        if(version7)out.writeInt(lastStoneRecoveryDay);
        if(version8){
            for(int row=0;row<QuietReef.SIZE;row++)out.write(reefObjects,row*180,QuietReef.SIZE);
            out.writeBoolean(reefShortcutOpen);
            out.writeInt(story.storyFlags);
            out.writeInt(story.dailyDay);
            out.writeByte(story.dailyTask[0]+1);out.writeByte(story.dailyTask[1]+1);
            out.writeInt(story.dailyProgress[0]);out.writeInt(story.dailyProgress[1]);
            out.writeByte(story.dailyClaimed);
        }
        if(version9){
            int[] questData=quests.encode();
            out.writeInt(questData.length);
            for(int value:questData)out.writeInt(value);
        }
        if(version10){
            for(int row=0;row<FogIsland.SIZE;row++)out.write(fogObjects,row*180,FogIsland.SIZE);
            int[] expansionData=expansion.encode();
            out.writeInt(expansionData.length);
            for(int value:expansionData)out.writeInt(value);
        }
        if(version12)islands.write(out);
        if(version13)life.write(out);
        byte[] payload=bytes.toByteArray();
        CRC32 crc=new CRC32();
        crc.update(payload);
        out.writeLong(crc.getValue());
        return bytes.toByteArray();
    }

    private int savedSelection(int tile,byte[] world){
        if(tile<0||!area.contains(tile%180,tile/180))return -1;
        return world[tile]!=0||coconutPalm(tile)?tile:-1;
    }

    public void save(File file)throws IOException {
        File temp=new File(file.getPath()+".tmp");
        Files.write(temp.toPath(),encodeSave());
        Files.move(temp.toPath(),file.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
    }
    public void load(File file)throws IOException {
        if(Files.size(file.toPath())>100000)throw new IOException("Invalid save size");
        load(Files.readAllBytes(file.toPath()));
    }
    void load(byte[] bytes)throws IOException {
        if(bytes.length<100||bytes.length>100000)throw new IOException("Invalid save size");
        int length=bytes.length-8;CRC32 crc=new CRC32();crc.update(bytes,0,length);
        if(new DataInputStream(new ByteArrayInputStream(bytes,length,8)).readLong()!=crc.getValue())throw new IOException("Save checksum mismatch");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes,0,length));
        int version=in.readInt();
        if(version<SAVE_V1||version>SAVE_V13||!in.readUTF().equals(data.sourceHash))throw new IOException("Unsupported save");
        float nx=in.readFloat(),ny=in.readFloat(),nh=in.readFloat();int nd=in.readInt();
        float[] stats=new float[4];for(int i=0;i<4;i++){stats[i]=in.readFloat();if(!Float.isFinite(stats[i])||stats[i]<0||stats[i]>100)throw new IOException("Invalid stats");}
        int[] inv=readItemAmounts(in,savedItems(version));
        byte[] world=new byte[objects.length];in.readFully(world);long flags=in.readLong();
        int facing=version!=SAVE_V1?in.readUnsignedByte():0;
        int target=version!=SAVE_V1?in.readInt():-1;
        int boatState=version>=SAVE_V3?in.readUnsignedByte():0;
        Area loadedArea=Area.ISLAND;
        boolean loadedVisit=false;
        byte[] cove=DriftwoodCove.initialObjects();
        if(version>=SAVE_V4){
            int areaId=in.readUnsignedByte(),visit=in.readUnsignedByte();
            if((areaId!=Area.ISLAND.saveId&&areaId!=Area.COVE.saveId
                    &&!(version>=SAVE_V8&&areaId==Area.REEF.saveId)
                    &&!(version>=SAVE_V10&&areaId==Area.FOG.saveId))
                ||visit>1||areaId!=Area.ISLAND.saveId&&visit==0){
                throw new IOException("Invalid saved area");
            }
            loadedArea=areaId==Area.COVE.saveId?Area.COVE
                :areaId==Area.REEF.saveId?Area.REEF
                :areaId==Area.FOG.saveId?Area.FOG:Area.ISLAND;
            loadedVisit=visit==1;
            for(int row=0;row<DriftwoodCove.SIZE;row++){
                in.readFully(cove,row*180,DriftwoodCove.SIZE);
                for(int col=0;col<DriftwoodCove.SIZE;col++){
                    int item=cove[row*180+col]&255;
                    if(item>savedItems(version))throw new IOException("Invalid cove item");
                }
            }
        }
        int[] worn=new int[CLOTHING_SLOTS];
        Arrays.fill(worn,-1);
        if(version>=SAVE_V5){
            for(int slot=0;slot<worn.length;slot++){
                int item=in.readUnsignedByte()-1;
                if(item!=-1&&(!isClothing(item)||data.items[item].clothingSlot!=slot))
                    throw new IOException("Invalid equipped item");
                worn[slot]=item;
            }
        }
        int[] stored=version>=SAVE_V6?readItemAmounts(in,savedItems(version)):new int[campStorage.length];
        // CSV1-CSV6 predate the rescue-day marker; 0 keeps their first
        // zero-stone rescue available exactly as before.
        int recoveryDay=version>=SAVE_V7?in.readInt():0;
        if(recoveryDay<0||recoveryDay>nd)throw new IOException("Invalid stone recovery day");
        byte[] reef=QuietReef.initialObjects();
        boolean loadedShortcut=false;
        if(version>=SAVE_V8){
            for(int row=0;row<QuietReef.SIZE;row++){
                in.readFully(reef,row*180,QuietReef.SIZE);
                for(int col=0;col<QuietReef.SIZE;col++){
                    int item=reef[row*180+col]&255;
                    if(item>savedItems(version))throw new IOException("Invalid reef item");
                }
            }
            int shortcut=in.readUnsignedByte();
            if(shortcut>1)throw new IOException("Invalid shortcut state");
            loadedShortcut=shortcut==1;
        }
        int loadedStory=0,loadedDailyDay=0,loadedClaimed=0;
        int[] loadedTasks={-1,-1},loadedProgress=new int[2];
        if(version>=SAVE_V8){
            loadedStory=in.readInt();
            if(loadedStory<0||(loadedStory&~0xfff)!=0)throw new IOException("Invalid story state");
            loadedDailyDay=in.readInt();
            if(loadedDailyDay<0||loadedDailyDay>nd)throw new IOException("Invalid daily task day");
            for(int slot=0;slot<2;slot++){
                loadedTasks[slot]=in.readUnsignedByte()-1;
                if(loadedTasks[slot]<-1||loadedTasks[slot]>9)
                    throw new IOException("Invalid daily task");
            }
            for(int slot=0;slot<2;slot++){
                loadedProgress[slot]=in.readInt();
                if(loadedProgress[slot]<0||loadedProgress[slot]>3)
                    throw new IOException("Invalid daily progress");
            }
            loadedClaimed=in.readUnsignedByte();
            if(loadedClaimed>3)throw new IOException("Invalid daily claim");
        }
        QuestManager loadedQuests=new QuestManager();
        if(version>=SAVE_V9){
            int questLength=in.readInt();
            if(questLength<1||questLength>1+QuestCatalog.DEFS.length*3)
                throw new IOException("Invalid quest state");
            int[] questData=new int[questLength];
            for(int i=0;i<questLength;i++)questData[i]=in.readInt();
            try{loadedQuests.decode(questData);}
            catch(IllegalArgumentException e){throw new IOException("Invalid quest state");}
        }
        byte[] fog=FogIsland.initialObjects();
        ExpansionState loadedExpansion=new ExpansionState();
        if(version>=SAVE_V10){
            for(int row=0;row<FogIsland.SIZE;row++){
                in.readFully(fog,row*180,FogIsland.SIZE);
                for(int col=0;col<FogIsland.SIZE;col++){
                    int item=fog[row*180+col]&255;
                    if(item>savedItems(version))throw new IOException("Invalid fog item");
                }
            }
            int expansionLength=in.readInt();
            if(expansionLength<1||expansionLength>128)
                throw new IOException("Invalid expansion state");
            int[] expansionData=new int[expansionLength];
            for(int i=0;i<expansionLength;i++)expansionData[i]=in.readInt();
            try{loadedExpansion.decode(expansionData);}
            catch(IllegalArgumentException e){throw new IOException("Invalid expansion state");}
            if(loadedExpansion.lastEventDay>nd||loadedExpansion.fishTrapDay>nd)
                throw new IOException("Invalid expansion day");
        }
        int[] loadedIslands=IslandQuests.read(in,version>=SAVE_V12,nd);
        CampLife.Snapshot loadedLife=CampLife.read(in,version>=SAVE_V13,nd);
        if(facing>3||target<-1||target>=world.length)throw new IOException("Invalid saved direction or target");
        if(!loadedArea.contains(nx,ny)||!Float.isFinite(nh)||nh<0||nh>=24||nd<1)throw new IOException("Invalid saved position/time");
        byte[] activeWorld=switch(loadedArea){case ISLAND->world;case COVE->cove;case REEF->reef;case FOG->fog;};
        int tx=(int)nx,ty=(int)ny;
        boolean aground=boatState==1&&loadedArea==Area.COVE&&!waterTile(loadedArea,tx,ty);
        if(boatState>1||boatState==1&&!aground&&(!waterTile(loadedArea,tx,ty)||activeWorld[ty*180+tx]!=0)){
            throw new IOException("Invalid saved raft state");
        }
        boolean stranded=false;
        if(loadedArea==Area.COVE&&boatState==0&&!passable(loadedArea,cove,tx,ty,nh)){
            // The ford is only tide-blocked, and a save written mid-ford
            // is still rejected at high tide, exactly as before. A tile
            // blocked at every tide is blocked by the map data itself
            // (which can change between versions) and relocates instead.
            if(passable(loadedArea,cove,tx,ty,8f))throw new IOException("Invalid saved cove landing");
            stranded=true;
        }
        if(loadedArea==Area.REEF&&boatState!=0)throw new IOException("Invalid saved reef state");
        if(loadedArea==Area.FOG&&boatState!=0)throw new IOException("Invalid saved fog state");
        if(loadedArea==Area.FOG&&!passable(loadedArea,fog,tx,ty,nh)
            &&(fog[ty*180+tx]&255)!=CAMPFIRE_ITEM+1)
            stranded=true;
        // The shortcut flag must be known before checking a landing on the log.
        boolean previousShortcut=reefShortcutOpen;
        reefShortcutOpen=loadedShortcut;
        // Standing on the lit signal fire is a reachable state (the fire
        // appears under the player, who can walk off it), so its tile is
        // a valid landing even though the fire object blocks entry.
        boolean reefLandingOk=loadedArea!=Area.REEF||passable(loadedArea,reef,tx,ty,nh)
            ||(reef[ty*180+tx]&255)==CAMPFIRE_ITEM+1;
        reefShortcutOpen=previousShortcut;
        if(!reefLandingOk)stranded=true;
        if(in.read()!=-1)throw new IOException("Unexpected trailing save data");
        for(byte b:world)if((b&255)>savedItems(version))throw new IOException("Invalid world item");
        // Buildings and camp gear saved on water or tidal ground (older
        // saves pitched tents on the tidal flat; shorelines also move
        // between versions) shift to the nearest free dry plot of their
        // own area. Vessels stay on the water; an item without a free
        // plot stays put rather than being lost.
        int playerTile=ty*180+tx;
        relocateWetBuildings(Area.ISLAND,world,nh,loadedArea==Area.ISLAND?playerTile:-1);
        relocateWetBuildings(Area.COVE,cove,nh,loadedArea==Area.COVE?playerTile:-1);
        relocateWetBuildings(Area.REEF,reef,nh,loadedArea==Area.REEF?playerTile:-1);
        relocateWetBuildings(Area.FOG,fog,nh,loadedArea==Area.FOG?playerTile:-1);
        ShoreChanges.settle(this,Area.COVE,cove,DriftwoodCove.initialObjects(),nh);
        ShoreChanges.settle(this,Area.REEF,reef,QuietReef.initialObjects(),nh);
        ShoreChanges.settle(this,Area.FOG,fog,FogIsland.initialObjects(),nh);
        if(aground){
            int start=ShoreChanges.nearest(this,loadedArea,activeWorld,tx,ty,nh,true);
            if(start<0)throw new IOException("Invalid saved position");
            tx=start%180;ty=start/180;nx=tx+.5f;ny=ty+.5f;
        }
        if(stranded){
            // Map data is code, not save data, and shorelines can change
            // between versions: a spot that was walkable when the save
            // was written may be water or blocked now. Move the player
            // to the nearest walkable tile of the same area instead of
            // rejecting an otherwise valid save.
            boolean previousShortcutState=reefShortcutOpen;
            reefShortcutOpen=loadedShortcut;
            int start=findWalkable(loadedArea,activeWorld,tx,ty,nh);
            reefShortcutOpen=previousShortcutState;
            if(start<0)throw new IOException("Invalid saved position");
            tx=start%180;ty=start/180;nx=tx+.5f;ny=ty+.5f;
        }
        // Apply only after the complete save passed validation.
        x=nx;y=ny;hour=nh;day=nd;health=stats[0];food=stats[1];water=stats[2];energy=stats[3];
        Arrays.fill(inventory,0);
        System.arraycopy(inv,0,inventory,0,inv.length);
        System.arraycopy(world,0,objects,0,32400);
        System.arraycopy(stored,0,campStorage,0,campStorage.length);
        System.arraycopy(worn,0,clothing,0,clothing.length);
        System.arraycopy(cove,0,coveObjects,0,cove.length);
        System.arraycopy(reef,0,reefObjects,0,reef.length);
        System.arraycopy(fog,0,fogObjects,0,fog.length);
        expansion.restore(loadedExpansion.snapshot());
        islands.restore(loadedIslands);life.restore(loadedLife);
        sailingRaft=expansion.endgame(ExpansionState.SAILING_RAFT);
        area=loadedArea;visitedCove=loadedVisit;lastStoneRecoveryDay=recoveryDay;
        reefShortcutOpen=loadedShortcut;
        story.storyFlags=loadedStory;story.dailyDay=loadedDailyDay;story.dailyClaimed=loadedClaimed;
        System.arraycopy(loadedTasks,0,story.dailyTask,0,2);
        System.arraycopy(loadedProgress,0,story.dailyProgress,0,2);
        // Migration marks only provable milestones, without retroactive
        // rewards: a built ship is the classic ending.
        quests.restore(loadedQuests.snapshot());
        if(voyageCompleted())story.storyFlags|=STORY_CLASSIC_DONE;
        quests.syncStory(story.storyFlags);
        ensureDailyTasks();
        seen.clear();seen.or(BitSet.valueOf(new long[]{flags}));
        direction=facing;spriteFacing=-1;animation=0;selected=savedSelection(target,activeWorld);afloat=boatState==1;harvest=null;stop();
        animalContact.clear();animalDeathNotice="";combat.reset();wary.reset();roam.reset();trail.hide();
        // Salvage exhausted worlds without replacing the save,
        // resetting inventory or inventing new stone locations. At most
        // one rescue per game day; in the cove or on the raft it is
        // deferred until landing on the island (see useRaft).
        int recovery=maybeStoneRecovery();
        if(recovery>=0){
            say("A mentést betöltöttem. A kimerült kőlelőhelyek egyikén új kő jelent meg: "
                    +(recovery%180+1)+", "+(recovery/180+1)+".");
        }else say("A mentést betöltöttem.");
    }

    byte[] respawn(boolean keepBackpack)throws IOException {
        if(!isDead())throw new IOException("Respawn requires a dead player");
        // Resolve on a copy, so disk failure cannot clear the live backpack.
        GameEngine revived=new GameEngine(data);
        revived.load(encodeSave());
        revived.recoverAtCamp(keepBackpack);
        return revived.encodeSave();
    }

    private void recoverAtCamp(boolean keepBackpack){
        if(!keepBackpack){Arrays.fill(inventory,0);expansion.rodCatches=expansion.emptySkins=0;}
        if(afloat)currentObjects()[(int)y*180+(int)x]=(byte)(raftArt()+1);
        byte[][] worlds={objects,coveObjects,reefObjects,fogObjects};
        byte[][] seeds={data.layers[GameData.OBJECTS],DriftwoodCove.initialObjects(),
            QuietReef.initialObjects(),FogIsland.initialObjects()};
        boolean[] secured=new boolean[inventory.length];
        for(int i=0;i<secured.length;i++)secured[i]=inventory[i]>0||campStorage[i]>0;
        for(byte cell:objects){
            int item=(cell&255)-1;
            if(item==RAFT_ITEM||item==ExpansionCatalog.SAIL_RAFT)secured[84]=true;
        }
        secured[18]|=voyageCompleted();
        secured[84]|=secured[RAFT_ITEM]||secured[ExpansionCatalog.SAIL_RAFT];
        for(Area map:Area.values()){
            byte[] world=worlds[map.saveId];
            RecoverySpawns.restore(map.saveId,seeds[map.saveId],world,secured,
                tile->replacementSpawn(map,world,tile));
        }

        Area home=expansion.sleepArea<0?area:Area.values()[expansion.sleepArea];
        byte[] homeWorld=worlds[home.saveId];
        int camp=expansion.sleepTile;
        if(camp<0||!home.contains(camp%180,camp/180)||!restingPlace((homeWorld[camp]&255)-1)){
            camp=-1;
            for(int i=0;i<homeWorld.length;i++)if(restingPlace((homeWorld[i]&255)-1)){
                if(camp<0||Math.hypot(i%180-x,i/180-y)<Math.hypot(camp%180-x,camp/180-y))camp=i;
            }
        }
        int col=camp>=0?camp%180:home==Area.ISLAND?7:home.passageX;
        int row=camp>=0?camp/180:home==Area.ISLAND?147:home.passageY;
        int start=findWalkable(home,homeWorld,col,row,hour);
        if(start<0){home=Area.ISLAND;start=findWalkable(home,objects,7,147,hour);}
        area=home;afloat=false;selected=-1;stop();
        x=start%180+.5f;y=start/180+.5f;
        health=100;food=100;water=100;energy=100;
    }

    private int replacementSpawn(Area map,byte[] world,int tile){
        for(int r=1;r<=4;r++)for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
            int tx=tile%180+dx,ty=tile/180+dy;
            if(passable(map,world,tx,ty,hour)&&dryBuildingGround(map,tx,ty)&&world[ty*180+tx]==0)
                return ty*180+tx;
        }
        return -1;
    }

    private int[] readItemAmounts(DataInputStream in,int count)throws IOException {
        int[] amounts=new int[inventory.length];
        for(int item=count;item<amounts.length;item++)amounts[item]=0;
        for(int item=0;item<count;item++){
            amounts[item]=in.readInt();
            if(amounts[item]<0||amounts[item]>MAX_ITEM_AMOUNT)throw new IOException("Invalid item amount");
        }
        return amounts;
    }
}
