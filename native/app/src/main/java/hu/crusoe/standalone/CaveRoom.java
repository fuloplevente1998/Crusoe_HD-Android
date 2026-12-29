package hu.crusoe.standalone;

import java.io.IOException;

/**
 * A cave from the inside, in the 3D view: three chambers one behind the other, as deep as Discoveries counts,
 * and a fourth, deepest chamber with an underground lake in one of the caves (LAKE_CAVE), past the third one.
 * The 2D view keeps its window (FindPanel). While he is in there he stands before the mouth for everything else in the
 * game, so a saved game always goes on outside. Nothing of this class is saved; the lake's days live in the Nova block.
 * Places are in units of the 3D view from the middle of the mouth, x to the east and z to the south; every second cave
 * is a mirror image. art/island/cave-plan.js has the same numbers, a test there compares them.
 */
final class CaveRoom {
    private static final float TILE=2.56f;
    /** The chambers: x, z, half the width, half the depth. */
    static final float[][] ROOMS={{0,-4.8f,4.1f,4.5f},{.4f,-17,4.8f,5.2f},{-.2f,-29.4f,5.1f,5.4f},{0,-42.5f,5f,4.6f}};
    /** The ways between them, the first one out: x, z, x, z, half the width. */
    static final float[][] WAYS={{0,1.6f,0,-3,1.5f},{.9f,-7,.5f,-14,1.2f},{-.6f,-20,-.3f,-26.5f,1.2f},{-.3f,-33,-.1f,-38.5f,1.2f}};
    /** What he walks around: x, z, radius. The first of the last four is the lake itself. */
    static final float[][] BLOCKS={{2.9f,-6.6f,.7f},{-3.2f,-15.4f,.9f},{3.4f,-17.6f,1.9f},{-1.9f,-20.6f,.45f},{2.2f,-21,.5f},
        {-.1f,-30.6f,.95f},{2.9f,-31.5f,1.1f},{-2.9f,-31.2f,1.1f},{.8f,-44,2.3f},{3.6f,-40.5f,1f},{-3.8f,-40.8f,.8f},{3.4f,-46,.8f}};
    /** Where something is to be found in each chamber: x, z. */
    static final float[][] SPOTS={{-2.1f,-5.8f},{-2.5f,-16.2f},{-.1f,-29.3f}};
    /** The cave whose fourth chamber holds the lake (its tile is (120,53)); the others end at the third chamber. */
    static final int LAKE_CAVE=2;
    /** Where he stands to fish, on the shore south of the lake: x, z. */
    static final float[] LAKE={0.8f,-41.2f};
    /** Where the guano lies, at the foot of the wall west of the lake: x, z. */
    static final float[] GUANO={-2.6f,-43.4f};
    /** How much work the fishing and the gathering are, in energy. */
    private static final float CASTING=4, SCOOPING=2;
    /** How far before the middle of the tile of a cave its mouth is. */
    static final float FRONT=2.2f;
    private static final float BODY=.36f, SPEED=4.35f, REACH=1.55f, FADE=.28f;
    /** Chamber in which the sea washes new things in. */
    private static final int WASHED=0;

    private final GameEngine game;
    private boolean inside, going;
    private float shade;
    private int cave;
    /** His feet, and how far he has come since the sounds last asked, in tiles. */
    float x, z;
    private float way;
    /** Counts every way in and out, for the camera. */
    int changes;
    CaveRoom(GameEngine game){this.game=game;}

    boolean inside(){return inside;}
    boolean busy(){return going;}
    /** How dark the change between inside and outside is now, 0 to 1. */
    float shade(){return shade;}

    /** In, or out again: over a dark moment, as at the door of the hut. */
    void go(){
        if(going||!inside&&game.finds.nearCave()<0)return;
        going=true;game.stop();
        if(!inside)game.exposure.needLight();
    }
    /** Every frame while the game runs, after GameEngine.update. */
    void tick(float dt,float joyX,float joyY){
        if(inside&&(game.isDead()||game.afloat()||!game.inIsland()))leave();
        if(going){
            shade=Math.min(1,shade+dt/FADE);
            if(shade==1){going=false;if(inside)leave();else enter();}
            return;
        }
        shade=Math.max(0,shade-dt/FADE);
        if(inside)walk(dt,joyX,joyY);
    }
    /** Without the pause at the mouth: he sets out for a place on the map, or the 2D view opens. */
    void out(){if(inside){leave();shade=1;}}
    private void enter(){
        int near=game.finds.nearCave();
        if(near<0)return;
        cave=near;inside=true;changes++;
        x=0;z=-.9f;way=0;
        game.selected=-1;
        game.face(0,-1);
    }
    private void leave(){
        inside=false;changes++;
        game.face(0,1);
    }

    private void walk(float dt,float joyX,float joyY){
        float push=(float)Math.hypot(joyX,joyY);
        if(!(push>.12f))return;
        float step=SPEED*dt*Math.min(1,push),wasX=x,wasZ=z;
        double way=Math.atan2(joyY,joyX);
        // Along a wall or around a stone he goes the nearest way that is free.
        for(int turn=0;turn<=7;turn++){
            boolean gone=false;
            for(int side=1;side>=(turn==0?1:-1)&&!gone;side-=2){
                double to=way+side*turn*.2;
                float far=step*(float)Math.cos(turn*.2),toX=x+far*(float)Math.cos(to),toZ=z+far*(float)Math.sin(to);
                if(open(toX,toZ)){x=toX;z=toZ;gone=true;}
            }
            if(gone)break;
        }
        float gone=(float)Math.hypot(x-wasX,z-wasZ);
        game.face(joyX,joyY);
        if(gone==0)return;
        way+=gone/TILE;
        game.walking=true;
        game.animation=(game.animation+gone/TILE*8/1.3f)%8;
        if(z>.9f)go();
    }
    /** Whether his feet have room there. */
    boolean open(float toX,float toZ){
        float px=mirrored()?-toX:toX;
        for(float[] b:BLOCKS){
            double away=Math.hypot(px-b[0],toZ-b[1]),was=Math.hypot((mirrored()?-x:x)-b[0],z-b[1]);
            if(away<b[2]+BODY&&away<was)return false;
        }
        for(int i=0;i<ROOMS.length;i++){
            if(i==3&&!deepOpen())continue;
            float[] r=ROOMS[i];
            float dx=(px-r[0])/(r[2]-BODY),dz=(toZ-r[1])/(r[3]-BODY);
            if(dx*dx+dz*dz<=1)return true;
        }
        for(int i=0;i<WAYS.length;i++){
            if(i==3&&!deepOpen())continue;
            float[] w=WAYS[i];
            float ax=w[2]-w[0],az=w[3]-w[1],t=Math.max(0,Math.min(1,((px-w[0])*ax+(toZ-w[1])*az)/(ax*ax+az*az)));
            if(Math.hypot(px-w[0]-t*ax,toZ-w[1]-t*az)<=w[4]-BODY)return true;
        }
        return false;
    }
    /** The way into the fourth chamber: only in the lake cave, and only once the third chamber is his. */
    boolean deepOpen(){return cave==LAKE_CAVE&&game.finds.caveDepth(cave)>=Discoveries.DEPTH;}

    // ---- the lake in the fourth chamber

    /** The 2D view has no chambers to walk in: there the window of the lake is open instead (WavePanel). */
    boolean window;
    /** He stands before the cave of the lake, knows the way down, and has something to do there today. */
    boolean lakeCalls(){
        return game.finds.nearCave()==LAKE_CAVE&&game.finds.caveDepth(LAKE_CAVE)>=Discoveries.DEPTH&&(!fishedToday()||guanoReady());
    }
    /** He stands on the shore of the underground lake. */
    boolean atLake(){return window||deepOpen()&&Math.hypot((mirrored()?-x:x)-LAKE[0],z-LAKE[1])<REACH;}
    /** He stands where the guano lies. */
    boolean atGuano(){return window||deepOpen()&&Math.hypot((mirrored()?-x:x)-GUANO[0],z-GUANO[1])<REACH;}
    /** The lake gives one blind fish a day. */
    boolean fishedToday(){return game.expansion.nova[Nova.LAKE_DAY]==game.day;}
    /** The bats gather the guano again in three days. */
    boolean guanoReady(){int day=game.expansion.nova[Nova.GUANO_DAY];return day==0||game.day-day>=3;}

    /**
     * One cast into the dark water: a blind fish, once a day, with the rod wearing as it does
     * on the shore. No light, no fishing: in the deep chamber he sees nothing without one.
     */
    String fish(GameEngine.SaveCommit save)throws IOException {
        if(!atLake())return "";
        if(!game.finds.hasLight())return "Koromsötét van idelent. Lámpás vagy égő fáklya nélkül nem látszik a tó vize.";
        if(game.inventory[HarvestGame.ROD]<=0)return "Horgászbot nélkül nem fogsz vakhalat.";
        if(fishedToday())return "Ma már horgásztál a tavon. A vakhalak holnap újra harapnak.";
        if(game.inventory[ExpansionCatalog.VAKHAL]>=GameEngine.MAX_ITEM_AMOUNT)
            return "Ebből már nem fér több a tarisznyádba: "+game.data.items[ExpansionCatalog.VAKHAL].name;
        if(game.energy<CASTING)return "Túl fáradt vagy hozzá. Előbb pihenj egyet.";
        boolean[] broke={false,false};
        ExpansionState.Snapshot before=game.expansion.snapshot();
        int[] bag=game.inventory.clone();float energy=game.energy;
        game.savingStory(()->{
            game.expansion.nova[Nova.LAKE_DAY]=game.day;
            game.energy=Math.max(1,game.energy-CASTING);
            game.inventory[ExpansionCatalog.VAKHAL]++;
            game.recordQuestEvent(QuestManager.EV_PICKUP,ExpansionCatalog.VAKHAL);
            if(++game.expansion.rodCatches>=SurvivalRules.CATCHES_PER_ROD){
                // The repair kit saves the rod here too, as in GameEngine.finishHarvest.
                broke[1]=game.inventory[ExpansionCatalog.REPAIR_KIT]>0;broke[0]=!broke[1];
                game.inventory[broke[1]?ExpansionCatalog.REPAIR_KIT:HarvestGame.ROD]--;game.expansion.rodCatches=0;
            }
        },()->{game.expansion.restore(before);System.arraycopy(bag,0,game.inventory,0,bag.length);game.energy=energy;},save);
        game.deed.begin(Deed.GET,ExpansionCatalog.VAKHAL,-1,0);
        return "A sötét vízben vakhal akadt a horogra. +1 "+game.data.items[ExpansionCatalog.VAKHAL].name
            +(broke[0]?" · A horgászbot eltört.":broke[1]?" · A horgászbot megrepedt. A javítókészlettel rendbe hoztad.":"");
    }

    /** Guano from the foot of the wall, two at a time, and again in three days. */
    String gather(GameEngine.SaveCommit save)throws IOException {
        if(!atGuano())return "";
        if(!game.finds.hasLight())return "Koromsötét van idelent. Lámpás vagy égő fáklya nélkül nem találod a guanót.";
        if(!guanoReady())return "Itt most csak vékony réteg maradt. A denevérek pár nap alatt újra összehordják.";
        if(game.inventory[ExpansionCatalog.GUANO]+2>GameEngine.MAX_ITEM_AMOUNT)
            return "Ebből már nem fér több a tarisznyádba: "+game.data.items[ExpansionCatalog.GUANO].name;
        if(game.energy<SCOOPING)return "Túl fáradt vagy hozzá. Előbb pihenj egyet.";
        ExpansionState.Snapshot before=game.expansion.snapshot();
        int[] bag=game.inventory.clone();float energy=game.energy;
        game.savingStory(()->{
            game.expansion.nova[Nova.GUANO_DAY]=game.day;
            game.energy=Math.max(1,game.energy-SCOOPING);
            game.inventory[ExpansionCatalog.GUANO]+=2;
            game.recordQuestEvent(QuestManager.EV_PICKUP,ExpansionCatalog.GUANO);
        },()->{game.expansion.restore(before);System.arraycopy(bag,0,game.inventory,0,bag.length);game.energy=energy;},save);
        game.deed.begin(Deed.GET,ExpansionCatalog.GUANO,-1,0);
        return "A fal tövében guanót gyűjtöttél. +2 "+game.data.items[ExpansionCatalog.GUANO].name;
    }
    float walked(){float now=way;way=0;return now;}
    boolean mirrored(){return (cave&1)==1;}

    /** The chamber whose find lies within his reach, or -1. */
    private int beside(){
        for(int i=0;i<SPOTS.length;i++)
            if(Math.hypot((mirrored()?-x:x)-SPOTS[i][0],z-SPOTS[i][1])<REACH)return i;
        return -1;
    }
    boolean atMouth(){return z>-2.2f;}
    /** Whether there is something to look at where he stands. */
    boolean atFind(){int here=beside();return here>=0&&(here>=game.finds.caveDepth(cave)||here==WASHED&&game.finds.refilled(cave));}
    /** The chambers go in their order: "" when this one has its turn, else what he says. */
    String wait(int depth){
        return beside()>depth?beside()==2?"A láda be van szorulva. Előbb nézz szét az előző teremben.":"Előbb nézz szét az előző teremben.":"";
    }
    String hold(){return wait(game.finds.caveDepth(cave));}

    // ---- for the 3D view

    /** Where he is on the island, in the renderer's tiles. */
    float islandX(){return Discoveries.caveTile(cave)%180+x/TILE;}
    float islandZ(){return Discoveries.caveTile(cave)/180+(z+FRONT)/TILE;}
    void write(StringBuilder json){
        if(!inside)return;
        json.append(",\"cave\":{\"tile\":").append(Discoveries.caveTile(cave)).append(",\"flip\":").append(mirrored()?1:0)
            .append(",\"depth\":").append(game.finds.caveDepth(cave)).append(",\"fresh\":").append(game.finds.refilled(cave)?1:0).append('}');
    }
}
