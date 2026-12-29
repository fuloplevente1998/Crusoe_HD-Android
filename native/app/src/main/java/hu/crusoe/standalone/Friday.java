package hu.crusoe.standalone;

import java.io.IOException;
import java.util.*;

/**
 * Friday, the other castaway of the main island, and how the two become friends:
 * footprints on the shore, a hearth that is not his, a meeting by the fire at night,
 * then work done together, a meal, and one great fire lit side by side.
 * All of it lives in ExpansionState.home; nothing older waits for it.
 */
final class Friday {
    /** The fields of ExpansionState.home, after those of Homestead. */
    static final int STEP=11, DAY=12, CAMP=13, SHORE=14, WORK=15;
    static final int NONE=0, TRACKS=1, TRAIL=2, WAITING=3, MET=4, HOUSED=5, SHARED=6, BONFIRE=7;
    /** storyAction() of GameEngine. */
    static final int LOOK=35, HEARTH=36, TALK=37, LIGHT=38;
    static final int FIRST_DAY=4;
    static final int FISHING=1, WOOD=2, FRUIT=3, WATERING=4;
    /** What he brings the next day, by the work. */
    static final int[][] BRINGS={{},{40,2},{8,4,36,1},{24,3},{}};
    static final int[] HUT_COST={8,6,38,4,Homestead.ROPE,2}, BONFIRE_COST={8,10,7,4};
    /** Something to leave at a stranger's hearth, the plainest first. */
    static final int[] GIFTS={24,0,25,28,27,26,1,128,ExpansionCatalog.DRIED_FISH,ExpansionCatalog.SMOKED_FISH,40,56,57};
    /** What makes a meal for two. */
    static final int[] MEAL={40,56,57,58,ExpansionCatalog.DRIED_FISH,ExpansionCatalog.SMOKED_FISH};
    static final int MEAL_FISH=2;
    private static final int SHORE_TILE=163*180+23, CAMP_TILE=158*180+36, ROOM=2;
    private static final float REACH=1.8f;

    private final GameEngine game;
    private final Homestead home;
    /** Where he stands on the night they meet, or -1. It is not saved: he comes again the next night. */
    private int guest=-1;
    private String news;
    Friday(GameEngine game,Homestead home){this.game=game;this.home=home;}

    private int[] state(){return game.expansion.home;}
    private int here(){return (int)game.y*180+(int)game.x;}
    int step(){return state()[STEP];}
    int camp(){return state()[CAMP]-1;}
    int shore(){return state()[SHORE]-1;}
    int work(){return state()[WORK];}
    boolean friend(){return step()>=MET;}
    boolean helps(){return step()>=HOUSED;}
    boolean done(){return work()>0&&game.day>state()[DAY];}
    /** He waits on the shore for the great fire once it is dark. */
    boolean onShore(){return step()==SHARED&&game.exposure.dark();}

    static boolean valid(int[] f){
        int step=f[STEP];
        if(step>BONFIRE||f[WORK]>WATERING||f[WORK]>0&&step<HOUSED)return false;
        if(step==NONE)return f[DAY]==0&&f[CAMP]==0&&f[SHORE]==0;
        return room(f[CAMP]-1)&&room(f[SHORE]-1);
    }
    static boolean room(int tile){
        int x=tile%180,y=tile/180;
        return tile>=0&&x>=ROOM&&y>=ROOM&&x<180-ROOM&&y<180-ROOM;
    }

    // ---- where things are

    /** His fire, his hut, and the burnt pile on the shore. */
    boolean blocks(int tile){
        return friend()&&tile==camp()||step()>=HOUSED&&tile==camp()-180||step()==BONFIRE&&tile==shore();
    }
    boolean covers(int tile){
        return step()>NONE&&(around(tile,camp())||around(tile,shore()));
    }
    static boolean around(int tile,int middle){
        return Math.abs(tile%180-middle%180)<=1&&Math.abs(tile/180-middle/180)<=1;
    }
    /** A fire that warms and gives light. */
    boolean fire(int tile){
        return friend()&&tile==camp()||step()==BONFIRE&&tile==shore()&&game.exposure.dark();
    }
    /** Where he is now, or -1. */
    int tile(){return home.canoe.rides()?-1:friend()?(onShore()?shore():camp())+1:guest;}
    /** For the 3D view and the map picture, see Homestead.places. */
    void places(StringBuilder out){
        if(step()==NONE)return;
        if(step()<=TRAIL)Homestead.add(out,4,shore(),towards(shore(),camp()),step()==TRAIL?1:0);
        if(step()==BONFIRE)Homestead.add(out,7,shore(),game.exposure.dark()?1:0,0);
        Homestead.add(out,5,camp(),campStage(),0);
        if(tile()>=0)Homestead.add(out,6,tile(),friend()?1:0,hasNews()?1:0);
    }
    /** 0 a cold hearth, 1 with the gift, 2 a burning fire, 3 and his hut. */
    int campStage(){return step()<WAITING?0:step()==WAITING?1:step()==MET?2:3;}
    /** One of eight ways, 0 to the east and 2 to the south. */
    static int towards(int from,int to){
        return (int)Math.round(Math.atan2(to/180-from/180,to%180-from%180)/(Math.PI/4))+8&7;
    }
    boolean hasNews(){return step()==WAITING||done()||step()==MET||step()==HOUSED||step()==SHARED||helps()&&work()==0;}

    // ---- time

    /** Twice a second, from Homestead. */
    void update(){
        if(!game.inIsland()){guest=-1;return;}
        if(step()==NONE&&game.day>=FIRST_DAY)begin();
        if(step()==WAITING)meet();
    }
    String news(){String told=news;news=null;return told;}
    private void begin(){
        int shore=findRoom(SHORE_TILE,-1),camp=shore<0?-1:findRoom(CAMP_TILE,shore);
        if(camp<0)return;
        state()[STEP]=TRACKS;state()[SHORE]=shore+1;state()[CAMP]=camp+1;
        news=Texts.t("Idegen lábnyomok látszanak a parton")+": "+game.finds.way(shore)+".";
    }
    /** The nearest free ground that can be walked to from the place meant for it: he may have built there. */
    int findRoom(int from,int apart){
        BitSet seen=new BitSet();
        ArrayDeque<Integer> way=new ArrayDeque<>();
        seen.set(from);way.add(from);
        while(!way.isEmpty()){
            int tile=way.remove();
            if(roomy(tile)&&(apart<0||Math.max(Math.abs(tile%180-apart%180),Math.abs(tile/180-apart/180))>2*ROOM+1))return tile;
            for(int next:new int[]{tile+1,tile-1,tile+180,tile-180}){
                if(next<0||next>=180*180||seen.get(next)||!game.passable(next%180,next/180))continue;
                seen.set(next);way.add(next);
            }
        }
        return -1;
    }
    private boolean roomy(int tile){
        if(!room(tile))return false;
        for(int y=-ROOM;y<=ROOM;y++)for(int x=-ROOM;x<=ROOM;x++)
            if(!home.free(tile%180+x,tile/180+y)||tile+y*180+x==here())return false;
        return true;
    }
    /** After dark, by his own fire, the night after the gift or later. */
    private void meet(){
        boolean night=game.exposure.dark()&&game.day>state()[DAY]&&!game.afloat()&&!game.near(camp(),8);
        if(guest>=0){
            if(!night||!game.near(guest,10))guest=-1;
            return;
        }
        if(!night)return;
        int px=(int)game.x,py=(int)game.y,fire=-1;
        for(int y=py-4;y<=py+4;y++)for(int x=px-4;x<=px+4;x++)
            if(x>=0&&y>=0&&x<180&&y<180&&game.objectAt(y*180+x)==GameEngine.CAMPFIRE_ITEM)fire=y*180+x;
        if(fire<0)return;
        double best=99;
        for(int y=py-4;y<=py+4;y++)for(int x=px-4;x<=px+4;x++){
            double away=Math.hypot(x+.5-game.x,y+.5-game.y),warm=Math.hypot(x-fire%180,y-fire/180);
            if(away<2||warm<1.5||warm>3.2||!home.free(x,y))continue;
            double value=Math.abs(away-3)+Math.abs(warm-2);
            if(value<best){best=value;guest=y*180+x;}
        }
        if(guest>=0)news="Áll valaki a tűz fényének szélén. Nem fut el, csak figyel.";
    }
    /** At four in the morning: did he water the beds? */
    boolean watersTonight(){return work()==WATERING;}
    void dawn(){if(work()==WATERING)state()[WORK]=0;}

    // ---- the button where he stands

    int action(){
        if(step()==NONE)return 0;
        if(tile()>=0&&game.near(tile(),REACH))return TALK;
        if(step()==TRACKS&&game.near(shore(),REACH))return LOOK;
        if(step()<=TRAIL&&game.near(camp(),REACH))return HEARTH;
        return step()==SHARED&&game.near(shore(),REACH)?LIGHT:0;
    }
    String label(int action){
        return switch(action){
            case LOOK->"Lábnyomok";
            case HEARTH->"Idegen tűzhely";
            case TALK->friend()?"Péntek":"Megszólítás";
            case LIGHT->"Közös máglya";
            default->"";
        };
    }

    // ---- the story

    String look(GameEngine.SaveCommit save)throws IOException {
        if(action()!=LOOK)return home.tell("Itt nincs mit megnézni.");
        return home.doing(Texts.t("Mezítlábas nyom, és nem a tiéd. Valaki más is él a szigeten! A nyomok a szárazföld felé tartanak")+": "+game.finds.way(camp())+".",
            ()->state()[STEP]=TRAIL,save);
    }
    int gift(){for(int item:GIFTS)if(game.inventory[item]>0)return item;return -1;}
    String leaveGift(GameEngine.SaveCommit save)throws IOException {
        if(action()!=HEARTH)return home.tell("Itt nincs mit megnézni.");
        int item=gift();
        if(item<0)return home.tell("Nincs nálad ennivaló, amit itt hagyhatnál.");
        return home.doing("Ott hagytad az ételt egy levélen. Aki itt tüzel, érteni fogja: barátként jöttél.",()->{
            game.inventory[item]--;state()[STEP]=WAITING;state()[DAY]=game.day;
        },save);
    }
    String greet(GameEngine.SaveCommit save)throws IOException {
        if(step()!=WAITING||action()!=TALK)return home.tell("Nincs itt senki.");
        String told=home.doing("Már nem vagy egyedül. Péntek a saját táborában vár, nézd meg nappal is.",()->{state()[STEP]=MET;state()[DAY]=game.day;},save);
        guest=-1;
        return told;
    }
    boolean has(int[] cost){
        for(int i=0;i<cost.length;i+=2)if(game.inventory[cost[i]]<cost[i+1])return false;
        return true;
    }
    void pay(int[] cost){for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]-=cost[i+1];}
    String buildHut(GameEngine.SaveCommit save)throws IOException {
        if(step()!=MET||action()!=TALK)return home.tell("Nincs itt senki.");
        if(!has(HUT_COST))return home.tell("Hiányzik hozzá alapanyag.");
        if(here()==camp()-180)return home.tell("Lépj egy kicsit arrébb, ide kerül a kunyhó.");
        return home.doing("Együtt húztátok fel a kunyhót. Péntek mától szívesen segít neked is.",()->{pay(HUT_COST);state()[STEP]=HOUSED;},save);
    }
    /** A carving he would take, or -1. He collects what Crusoe makes. */
    int carving(){for(int item:new int[]{ExpansionCatalog.CARVED_BIRD,ExpansionCatalog.CARVED_GOAT,ExpansionCatalog.CARVED_SHIP})if(game.inventory[item]>0)return item;return -1;}
    boolean tradeReady(){return friend()&&carving()>=0&&(game.expansion.nova[Nova.TRADE_DAY]==0||game.day>=game.expansion.nova[Nova.TRADE_DAY]+7);}
    /** A carving for goods from his own gathering, once a week. */
    String tradeCarving(GameEngine.SaveCommit save)throws IOException {
        if(action()!=TALK||!tradeReady())return home.tell("Péntek most nem cserél faragványt.");
        int item=carving();
        int[][] goods=item==ExpansionCatalog.CARVED_BIRD?new int[][]{{ExpansionCatalog.HERB,2}}
            :item==ExpansionCatalog.CARVED_GOAT?new int[][]{{ExpansionCatalog.PRESERVED_FRUIT,1}}
            :new int[][]{{ExpansionCatalog.RESIN,2},{13,2}};
        for(int[] g:goods)if(game.inventory[g[0]]+g[1]>GameEngine.MAX_ITEM_AMOUNT)return home.tell("Ennyi nem fér a tarisznyádba.");
        return home.doing("Péntek forgatja a faragványt, bólint, és cserébe a saját gyűjtéséből ad.",()->{
            game.inventory[item]--;
            for(int[] g:goods)game.inventory[g[0]]+=g[1];
            game.expansion.nova[Nova.TRADE_DAY]=game.day;
        },save);
    }
    int fish(){int n=0;for(int item:MEAL)n+=game.inventory[item];return n;}
    String shareMeal(GameEngine.SaveCommit save)throws IOException {
        if(step()!=HOUSED||action()!=TALK)return home.tell("Nincs itt senki.");
        if(fish()<MEAL_FISH)return home.tell("Két hal kell a közös vacsorához.");
        return home.doing("Megsütöttétek a halat, és jóllaktatok. Péntek terve: gyújtsatok a parton akkora tüzet, amit a tengerről is látni.",()->{
            int left=MEAL_FISH;
            for(int item:MEAL)while(left>0&&game.inventory[item]>0){game.inventory[item]--;left--;}
            game.food=Math.min(100,game.food+35);game.energy=Math.min(100,game.energy+15);
            state()[STEP]=SHARED;
        },save);
    }
    String light(GameEngine.SaveCommit save)throws IOException {
        if(step()!=SHARED||!game.near(shore(),REACH+1))return home.tell("Itt nincs mit meggyújtani.");
        if(!game.exposure.dark())return home.tell("Gyere vissza sötétedés után, a tűz fénye akkor látszik messzire.");
        if(!has(BONFIRE_COST))return home.tell("Hiányzik hozzá alapanyag.");
        if(here()==shore())return home.tell("Lépj egy kicsit arrébb, ide kerül a máglya.");
        return home.doing("Ég a közös máglya, a fénye messze a tenger fölött is látszik. Már nem egyedül vártok.",()->{pay(BONFIRE_COST);state()[STEP]=BONFIRE;},save);
    }

    // ---- the help of a friend, once a day

    String ask(int work,GameEngine.SaveCommit save)throws IOException {
        if(!helps()||action()!=TALK||work<FISHING||work>WATERING)return home.tell("Nincs itt senki.");
        if(work()>0)return home.tell("Péntek már dolgozik valamin. Holnap nézz vissza hozzá.");
        if(work==WATERING&&home.garden()<0)return home.tell("Nincs még veteményesed.");
        return home.doing(work==WATERING?"Péntek hajnalig megöntözi a veteményesedet.":"Péntek bólint, és nekilát. Holnap nézz vissza hozzá.",
            ()->{state()[WORK]=work;state()[DAY]=game.day;},save);
    }
    String take(GameEngine.SaveCommit save)throws IOException {
        if(!done()||action()!=TALK)return home.tell("Péntek még dolgozik rajta.");
        int[] brought=BRINGS[work()];
        for(int i=0;i<brought.length;i+=2)if(game.inventory[brought[i]]+brought[i+1]>GameEngine.MAX_ITEM_AMOUNT)return home.tell("Ennyi nem fér a tarisznyádba.");
        String told=home.doing(game.finds.list(brought),()->{
            if(work()==FRUIT)game.islands.fruitGift();
            for(int i=0;i<brought.length;i+=2)game.inventory[brought[i]]+=brought[i+1];
            state()[WORK]=0;
        },save);
        if(brought.length>0)game.quests.hear(QuestManager.EV_PICKUP,brought[0]);
        return told;
    }
}
