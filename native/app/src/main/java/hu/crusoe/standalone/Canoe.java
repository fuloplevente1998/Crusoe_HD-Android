package hu.crusoe.standalone;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.BitSet;

/** Friday's canoe: lost in the storm, found, mended and sailed together, and what the two decide then. */
final class Canoe {
    /** The fields of ExpansionState.sea, after those of SeaLife. */
    static final int STEP=8, DAY=9, OAR=10, HULL=11, PLAN=12;
    static final int NONE=0, ASKED=1, OAR_FOUND=2, FOUND=3, MENDED=4, SAILED=5;
    /** The bits of PLAN: he rides on the raft, he stays here, he comes home too. */
    static final int ABOARD=1, STAYS=2, LEAVES=4;
    /** storyAction() of GameEngine. */
    static final int LOOK=41, BOAT=42;
    static final int[] COST={37,3,Homestead.ROPE,2,121,1}, CATCH={56,1,40,1};
    private static final int OAR_TILE=122*180+13, HULL_TILE=66*180+12;
    private static final int APART=30;
    private static final float REACH=1.9f;

    private final GameEngine game;
    private final Homestead home;
    Canoe(GameEngine game,Homestead home){this.game=game;this.home=home;}

    private int[] state(){return game.expansion.sea;}
    int step(){return state()[STEP];}
    int oar(){return state()[OAR]-1;}
    int hull(){return state()[HULL]-1;}
    boolean aboard(){return (state()[PLAN]&ABOARD)!=0;}
    boolean stays(){return (state()[PLAN]&STAYS)!=0;}
    boolean leaves(){return (state()[PLAN]&LEAVES)!=0;}
    /** He is on the raft with him now. */
    boolean rides(){return aboard()&&game.afloat();}

    static boolean valid(int[] f){
        if(f[STEP]>SAILED||f[PLAN]>5||(f[PLAN]&6)==6||f[PLAN]>0&&f[STEP]<SAILED)return false;
        if(f[STEP]==NONE)return f[DAY]==0&&f[OAR]==0&&f[HULL]==0;
        return Friday.room(f[OAR]-1)&&Friday.room(f[HULL]-1);
    }

    boolean lies(){return step()==ASKED;}
    boolean stands(){return step()>=OAR_FOUND;}
    boolean blocks(int tile){return stands()&&tile==hull();}
    boolean covers(int tile){return lies()&&tile==oar()||step()>NONE&&Friday.around(tile,hull());}
    void places(StringBuilder out){
        if(lies())Homestead.add(out,11,oar(),0,0);
        if(stands())Homestead.add(out,12,hull(),step()>=MENDED?1:0,home.sea.toWater(hull()));
    }
    int action(){
        if(lies()&&game.near(oar(),REACH))return LOOK;
        return stands()&&game.near(hull(),REACH+.4f)?BOAT:0;
    }
    /** What Friday would like to talk about. */
    boolean asks(){return home.friday.step()==Friday.BONFIRE&&step()==NONE;}

    /** The roomy place by the water nearest to the one meant for it that can be walked to from Friday, or -1. */
    private int beach(int target,int apart){
        BitSet seen=new BitSet();
        ArrayDeque<Integer> way=new ArrayDeque<>();
        int from=(int)game.y*180+(int)game.x,best=-1;
        double closest=1e9;
        seen.set(from);way.add(from);
        while(!way.isEmpty()){
            int tile=way.remove();
            double away=Math.hypot(tile%180-target%180,tile/180-target/180);
            if(away<closest&&(apart<0||Math.hypot(tile%180-apart%180,tile/180-apart/180)>APART)&&open(tile)&&home.sea.beach(tile)){closest=away;best=tile;}
            for(int next:new int[]{tile+1,tile-1,tile+180,tile-180}){
                if(next<0||next>=180*180||Math.abs(next%180-tile%180)>1||seen.get(next)||!game.passable(next%180,next/180))continue;
                seen.set(next);way.add(next);
            }
        }
        return best;
    }
    /** Free all around, so the hull never closes a way. */
    private boolean open(int tile){
        if(!Friday.room(tile))return false;
        for(int y=-1;y<=1;y++)for(int x=-1;x<=1;x++)
            if(!home.clear(tile%180+x,tile/180+y)||tile+y*180+x==(int)game.y*180+(int)game.x)return false;
        return true;
    }
    String ask(GameEngine.SaveCommit save)throws IOException {
        if(!asks())return home.tell("Nincs itt senki.");
        int oar=beach(OAR_TILE,-1),hull=oar<0?-1:beach(HULL_TILE,oar);
        if(hull<0)return home.tell("Most nincs szabad part a kereséshez.");
        return home.doing(Texts.t("Péntek szerint az áramlat a nyugati partra visz mindent. Nézz szét ott")+": "+game.finds.way(oar)+".",()->{
            state()[STEP]=ASKED;state()[DAY]=game.day;state()[OAR]=oar+1;state()[HULL]=hull+1;
        },save);
    }
    String look(GameEngine.SaveCommit save)throws IOException {
        if(action()!=LOOK)return home.tell("Itt nincs mit megnézni.");
        return home.doing(Texts.t("Péntek evezője! A törése friss, a kenu nem lehet messze. Ugyanezen a parton, odébb keresd")+": "+game.finds.way(hull())+".",
            ()->state()[STEP]=OAR_FOUND,save);
    }
    String find(GameEngine.SaveCommit save)throws IOException {
        if(step()!=OAR_FOUND||action()!=BOAT)return home.tell("Itt nincs mit megnézni.");
        return home.doing("Megvan Péntek kenuja! Az oldala behasadt, de ketten meg tudjátok javítani.",()->state()[STEP]=FOUND,save);
    }
    String mend(GameEngine.SaveCommit save)throws IOException {
        if(step()!=FOUND||action()!=BOAT)return home.tell("Itt nincs mit megjavítani.");
        if(!home.friday.has(COST))return home.tell("Hiányzik hozzá alapanyag.");
        return home.doing("Kész a kenu! Holnapra megszárad a gyanta, és kievezhettek.",()->{
            home.friday.pay(COST);state()[STEP]=MENDED;state()[DAY]=game.day;
        },save);
    }
    boolean ready(){return step()>=MENDED&&game.day>state()[DAY];}
    /** Once a day, by daylight and in fair weather. */
    String sail(GameEngine.SaveCommit save)throws IOException {
        if(step()<MENDED||action()!=BOAT)return home.tell("Itt nincs kenu.");
        if(!ready())return home.tell(step()==MENDED?"A gyanta még szárad. Holnap kievezhettek.":"Ma már kint voltatok. Holnap újra mehettek.");
        if(game.exposure.dark()||game.weather()>=WeatherSystem.RAIN)return home.tell("Péntek a fejét rázza: sötétben és rossz időben nem száll vízre.");
        for(int i=0;i<CATCH.length;i+=2)if(game.inventory[CATCH[i]]+CATCH[i+1]>GameEngine.MAX_ITEM_AMOUNT)return home.tell("Ennyi nem fér a tarisznyádba.");
        boolean first=step()==MENDED;
        String told=home.doing(first?"Az első közös utatok! Delfinek között eveztetek, és két hallal tértetek vissza.":"Kieveztetek Péntekkel, és két halat fogtatok.",()->{
            for(int i=0;i<CATCH.length;i+=2)game.inventory[CATCH[i]]+=CATCH[i+1];
            game.energy=Math.min(100,game.energy+12);
            state()[STEP]=SAILED;state()[DAY]=game.day;
        },save);
        game.recordQuestEvent(QuestManager.EV_PICKUP,CATCH[0]);
        return told;
    }
    String ride(boolean aboard,GameEngine.SaveCommit save)throws IOException {
        if(step()<SAILED)return home.tell("Nincs itt senki.");
        return home.doing(aboard?"Péntek ezentúl felül melléd a tutajra. Ketten evezve feleannyira fáradsz.":"Péntek ezentúl a szigeten vár, amíg hajózol.",
            ()->state()[PLAN]=state()[PLAN]&~ABOARD|(aboard?ABOARD:0),save);
    }
    String decide(int plan,GameEngine.SaveCommit save)throws IOException {
        if(step()<SAILED||plan!=STAYS&&plan!=LEAVES)return home.tell("Nincs itt senki.");
        return home.doing(plan==STAYS?"Péntek a szigeten marad, ha te hazatérsz. Ez az otthona, és mindig visszavár."
            :"Péntek veled tart, ha hazatérsz. Kíváncsi rá, milyen a világ a tengeren túl.",()->state()[PLAN]=state()[PLAN]&ABOARD|plan,save);
    }
}
