package hu.crusoe.standalone;

/** What he has just put into his satchel flies to its button: whatever the count of it grew by. */
final class Flights {
    /** Seconds on the way, between two that set off together, and how long the button swells. */
    static final float TIME=.7f, GAP=.16f, BUMP=.3f;
    /** A whole load shows only its first few. */
    static final int MOST=4;
    private final int[] item=new int[MOST], count=new int[MOST];
    private final float[] start=new float[MOST];
    private GameEngine seen;
    private int[] had;
    private float landed=-9;

    Flights(){java.util.Arrays.fill(start,-9);}

    /** With every drawing: `now` is the clock of the game, `delay` what his hand needs to get there. */
    void look(GameEngine e,float now,float delay){
        if(e!=seen||had==null||had.length!=e.inventory.length){
            // A loaded game brings nothing new into the bag.
            seen=e;had=e.inventory.clone();java.util.Arrays.fill(start,-9);landed=-9;
            return;
        }
        for(int i=0;i<MOST;i++)if(start[i]>-9&&now>=start[i]+TIME){landed=Math.max(landed,start[i]+TIME);start[i]=-9;}
        float wait=delay;
        for(int id=0;id<had.length;id++){
            int more=e.inventory[id]-had[id];
            had[id]=e.inventory[id];
            if(more<=0)continue;
            int free=-1;
            for(int i=0;i<MOST;i++){
                if(start[i]>-9&&item[i]==id&&start[i]>now){count[i]+=more;more=0;break;}
                if(start[i]<=-9&&free<0)free=i;
            }
            if(more==0||free<0)continue;
            item[free]=id;count[free]=more;start[free]=now+wait;wait+=GAP;
        }
    }
    /** Nothing flies, and what is in the bag now is what it had. */
    void forget(){seen=null;}
    /** How far this one has got, 0 to 1, or -1 if there is nothing to draw. */
    float way(int i,float now){
        float t=(now-start[i])/TIME;
        return start[i]<=-9||t<0||t>=1?-1:t;
    }
    int item(int i){return item[i];}
    int count(int i){return count[i];}
    /** How swollen the button is from what has just arrived, 0 to 1. */
    float bump(float now){
        float t=(now-landed)/BUMP;
        return t<0||t>=1?0:(float)Math.sin(Math.PI*t);
    }
    /** Something still moves: the drawing must not rest. */
    boolean busy(float now){
        for(float s:start)if(s>-9)return true;
        return now-landed<BUMP;
    }
}
