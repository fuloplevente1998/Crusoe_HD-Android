package hu.crusoe.standalone;

/**
 * What his hands are doing just now: for the eyes and the ears only. The game has already
 * counted it, nobody waits for the movement, and it is never saved. deeds.js moves him in the
 * 3D view, DeedView over the 2D map, and SoundScene waits for the hand.
 */
final class Deed {
    static final int NONE=0, TAKE=1, CHOP=2, SAW=3, CUT=4, EAT=5, DRINK=6, MAKE=7, PUT=8, GET=9;
    /** When the first hit, bite or touch comes, and how long all of it takes. */
    private static final float[] TOUCH={0,.30f,.34f,.30f,.34f,.52f,.50f,.34f,.30f,.30f}, LONG={0,1.05f,2.3f,2.3f,1.2f,1.65f,1.7f,2.2f,.95f,1.1f};
    private static final int AXE=5, SAW_TOOL=78, KNIFE=76, MACHETE=96, SHEARS=97, POWDER=92;

    /** Grows with every one, so that the same thing done twice is seen twice. */
    int count;
    int kind,item=-1,tile=-1,tool;
    private long from;

    void begin(int kind,int item,int tile,int tool){
        count++;this.kind=kind;this.item=item;this.tile=tile;this.tool=tool;from=0;
    }
    /** It could not be saved: nothing has happened. */
    void undo(){kind=NONE;}
    /** Something is taken from the ground, a tree or a bush. */
    void gather(int item,int tile,int tool){
        if(tool==POWDER)return; // He stands well back.
        begin(tool==AXE?CHOP:tool==SAW_TOOL?SAW:tool==KNIFE||tool==MACHETE||tool==SHEARS?CUT:TAKE,item,tile,tool);
    }
    void swallow(int item,boolean drink){begin(drink?DRINK:EAT,item,-1,0);}

    /** Seconds since it began to be seen; with a panel over the island it waits for its beginning. Negative when there is nothing. */
    float age(long millis,boolean open){
        if(kind==NONE)return -1;
        if(from==0){
            if(!open)return -1;
            from=millis;
        }
        float age=(millis-from)/1000f;
        if(age<=LONG[kind])return age;
        kind=NONE;
        return -1;
    }
    float touch(){return TOUCH[kind];}
    float length(){return LONG[kind];}
}
