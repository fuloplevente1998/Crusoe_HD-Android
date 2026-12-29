package hu.crusoe.standalone;

/**
 * Takes the 3D view to fewer pictures a second when the phone cannot keep up with what the player
 * asked for, mostly because it has grown hot and Android slows its graphics chip down. An even 40
 * is calmer than 60 that comes as 25 and 35 in turns, and it lets the phone cool. It goes back by
 * itself. Times in nanoseconds; nothing of this is saved.
 */
final class Stamina {
    private static final long SECOND=1_000_000_000L,TIRED=15*SECOND,FIRST=60*SECOND,LONGEST=300*SECOND;
    /** PowerManager: from CRITICAL on the chip is held back hard, from EMERGENCY on harder. A phone that
     *  is only SEVERE warm often still keeps up, so what counts then is the time the chip needs. */
    static final int SEVERE=3,CRITICAL=4,EMERGENCY=5;
    private static final int[] WISHES={60,45,30};
    private int chosen,at,lowered;
    private long hard=-1,calm=-1,raised=-1,patience=FIRST;

    /** The wish to go by now, to be asked about once a second. `load`: milliseconds the chip needs for
     *  a picture at the smallest size it may have (Pace.h), 0 while it is not known. `resting`: there are fewer
     *  pictures anyway for the moment, and what the chip needs for them says nothing. */
    int wish(long now,int chosen,float hertz,float load,int heat,boolean resting){
        if(chosen!=this.chosen){this.chosen=chosen;at=chosen>=60?0:chosen>=45?1:2;hard=calm=raised=-1;patience=FIRST;}
        if(!(hertz>20))return chosen;
        int slower=next(hertz,1),faster=chosen>WISHES[at]?next(hertz,-1):at;
        // Where the next slower beat is much slower, a little more has to be missing.
        if(!resting&&slower!=at&&load>beat(hertz,at)+.2f*(beat(hertz,slower)-beat(hertz,at))){if(hard<0)hard=now;}
        else hard=-1;
        if(slower!=at&&(hard>=0&&now-hard>=TIRED||heat>=CRITICAL&&at==0||heat>=EMERGENCY)){
            // A faster beat that did not last is not tried again so soon.
            patience=raised>=0&&now-raised<2*FIRST?Math.min(LONGEST,2*patience):FIRST;
            at=slower;lowered++;hard=calm=raised=-1;
        }else if(faster!=at&&heat<CRITICAL&&(resting||load>0&&load<1.05f*beat(hertz,faster))){
            // A chip with time to spare slows its clock down: it can do a little more than it says.
            if(calm<0)calm=now;
            if(now-calm>=patience){at=faster;raised=now;hard=calm=-1;}
        }else calm=-1;
        return slowed()?WISHES[at]:chosen;
    }
    boolean slowed(){return chosen>WISHES[at];}
    /** How often it has slowed down, for the report. */
    int lowered(){return lowered;}

    private int next(float hertz,int step){
        for(int i=at+step;i>=0&&i<WISHES.length&&WISHES[i]<=Math.max(chosen,30);i+=step)
            if(FramePace.every(hertz,WISHES[i])!=FramePace.every(hertz,WISHES[at]))return i;
        return at;
    }
    private static float beat(float hertz,int wish){return 1000*FramePace.every(hertz,WISHES[wish])/hertz;}
}
