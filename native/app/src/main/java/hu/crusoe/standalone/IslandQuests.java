package hu.crusoe.standalone;

import java.io.*;

/** Shared CSV12 tail. Zero means untouched. Each quest ends in READY then DONE. */
final class IslandQuests {
    static final int TIDES=0, STORM=1, FISH=2, ROPE=3, FOG=4, FRUIT=5;
    static final int LOOT=6, DAYS=7, KEEPER=10;
    static final int READY=8, DONE=9;
    static final int[] REWARDS={0,91,24,0,0,91};
    static final int[] COUNTS={1,1,2,1,1,1};
    private static final int[] LAST={5,4,2,3,3,3};
    final int[] state=new int[11];
    final GameEngine game;
    IslandQuests(GameEngine game){this.game=game;}

    boolean touched(){for(int value:state)if(value!=0)return true;return false;}
    void write(DataOutputStream out)throws IOException{for(int value:state)out.writeInt(value);}
    void restore(int[] values){System.arraycopy(values,0,state,0,state.length);}
    static int[] read(DataInputStream in,boolean present,int day)throws IOException {
        int[] values=new int[11];
        if(!present)return values;
        for(int i=0;i<values.length;i++){
            int n=in.readInt();
            boolean valid=i<6?n<=LAST[i]||n==READY||n==DONE:
                i==LOOT?n<=Washed.LOOT.length:i==KEEPER?n<=6:n<=day+(i==DAYS?1L:2L);
            if(n<0||!valid)throw new IOException("Invalid island progress");
            values[i]=n;
        }
        if((values[STORM]>=3)!=(values[LOOT]>0))throw new IOException("Invalid storm find");
        return values;
    }

    static String t(String hu,String en){return Texts.english?en:hu;}
    boolean onFoot(){return !game.visit&&!game.afloat()&&!game.indoors()&&!game.isDead();}
    boolean camp(){
        Friday f=game.homestead.friday;
        return onFoot()&&game.inIsland()&&f.friend()&&game.near(f.camp(),1.8f);
    }
    boolean unlocked(int id){
        if(!game.homestead.friday.friend())return false;
        if(state[id]==0&&id>=FISH&&!reefRoute())return false;
        return id!=FRUIT||game.homestead.friday.helps();
    }
    // In the reef adventure the ship sails both ways (IslandCrossing).
    boolean reefRoute(){return game.story.storyHas(GameEngine.STORY_REEF_STARTED);}

    int fish(){
        for(int item:Friday.MEAL)if(game.inventory[item]>0)return item;
        return -1;
    }
    String interact(int id,GameEngine.SaveCommit save)throws IOException {
        if(!camp()||!unlocked(id))return TextsIsland.campHint();
        if(state[id]==0)return game.homestead.doing(TextsIsland.objective(this,id,1),()->state[id]=1,save);
        if(state[id]!=READY)return TextsIsland.status(this,id);
        int cost=id==FISH?fish():-1;
        if(id==FISH&&cost<0)return TextsIsland.fish();
        int item=REWARDS[id],count=COUNTS[id];
        if(!game.canAddReward(item,count))return full();
        return game.homestead.doing(TextsIsland.thanks(id),()->{
            if(cost>=0)game.inventory[cost]--;
            game.inventory[item]+=count;
            state[id]=DONE;
        },save);
    }
    static String full(){return TextsIsland.full();}

    void washedUp(){if(!game.visit&&state[STORM]==1)state[STORM]=2;}
    void collected(int kind){
        if(!game.visit&&state[STORM]==2){state[LOOT]=kind+1;state[STORM]=3;}
    }
    void fruitGift(){if(!game.visit&&state[FRUIT]==1)state[FRUIT]=2;}
    void event(int event,int item){
        if(event==QuestManager.EV_SAIL)departed();
        if(game.visit)return;
        if(event==QuestManager.EV_CRAFT&&item==Homestead.ROPE&&state[ROPE]==1)state[ROPE]=2;
        if(event==QuestManager.EV_MINIGAME&&item==HarvestGame.ROD&&state[FISH]==2&&game.exposure.dark())
            state[FISH]=READY;
        if(event==QuestManager.EV_EAT&&item==24&&game.inFog()&&onFoot()){
            if(state[FRUIT]==2&&game.near(FogIsland.WRECK_TILE,1.8f))state[FRUIT]=3;
            else if(state[FRUIT]==3&&game.near(FogIsland.LIGHTHOUSE_TILE,1.8f))state[FRUIT]=READY;
        }
    }
    void departed(){
        if(game.visit)return;
        if(state[FOG]>1&&state[FOG]<READY)state[FOG]=1;
        if(state[TIDES]==5)state[TIDES]=4;
    }
    /** Called on movement only. The ford must be crossed in order, never by tidal relocation. */
    void walked(float oldX,float oldY){
        if(!onFoot())return;
        int x=(int)game.x,y=(int)game.y;
        if(game.inCove()){
            if(game.coveLowTide()){
                if(state[TIDES]==5)state[TIDES]=4;
                if(y==13&&(int)oldY==13&&x==(int)oldX+1){
                    if(x==14&&state[TIDES]==1)state[TIDES]=2;
                    else if(x==15&&state[TIDES]==2)state[TIDES]=3;
                    else if(x==16&&state[TIDES]==3)state[TIDES]=4;
                }
                if(state[TIDES]==2&&x!=14||state[TIDES]==3&&x!=15)state[TIDES]=1;
                if(state[STORM]==4&&game.near(5*180+14,1.8f))state[STORM]=READY;
            }else{
                if(state[TIDES]==4&&((int)oldX==16&&(int)oldY>=10||x==16&&y>=10))state[TIDES]=5;
                if(state[TIDES]==5&&x<=13&&y<=11)state[TIDES]=READY;
                if(state[STORM]==3&&game.near(4*180+12,1.8f))state[STORM]=4;
            }
        }else if(game.inReef()){
            if(state[FISH]==1&&game.exposure.dark()&&game.near(QuietReef.HARBOR_TILE,1.8f))state[FISH]=2;
            if(game.inventory[Homestead.ROPE]>0){
                if(state[ROPE]==2&&game.near(QuietReef.SHORTCUT_SOUTH_TILE,1.1f))state[ROPE]=3;
                else if(state[ROPE]==3&&game.near(QuietReef.SHORTCUT_NORTH_TILE,1.1f))state[ROPE]=READY;
            }
        }else if(game.inFog()){
            if(state[FOG]==1&&(game.weather()==WeatherSystem.FOG||game.exposure.dark())
                    &&game.near(FogIsland.CAMP_TILE,1.8f))state[FOG]=2;
            else if(state[FOG]==2&&game.near(FogIsland.SPRING_TILE,1.8f))state[FOG]=3;
            else if(state[FOG]==3&&game.near(FogIsland.HARBOR_TILE,1.8f))state[FOG]=READY;
        }
    }
}
