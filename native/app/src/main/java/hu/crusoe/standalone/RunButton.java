package hu.crusoe.standalone;

/**
 * The stick only walks. After a while of walking a button appears beyond the thumb, on the side he is walking
 * to; pushing the thumb on out onto it makes him run that way, pulling back walks again, and lifting the thumb
 * out there lets him run on by himself until the stick is touched again or he has to stop. Nothing of this is saved.
 */
final class RunButton {
    /** Seconds of walking before it appears, and how far from the middle of the stick it stands. */
    static final float AFTER=5, FAR=112;
    /** The thumb this far out runs, and back inside the smaller circle walks again. */
    static final float ENTER=94, LEAVE=80;
    /** A stop as short as the thumb crossing the middle of the stick is no stop. */
    private static final float BRIEF=.4f;
    /** As much of the stick as still walks (SurvivalRules.RUN_START is above it). */
    private static final float WALK=.92f;
    /** Nearer the middle than this the thumb shows no way. */
    private static final float MIDDLE=12;
    private float walked,halted,reach,wayX,wayY=-1;
    private boolean on,locked,ready;

    /** Once a step of the game. `going`: he walks by the stick and could run. True in the step it appears. */
    boolean frame(float dt,boolean going){
        if(!going){
            halted+=dt;
            if(halted>BRIEF)stop();
            return false;
        }
        halted=0;
        boolean before=offered();
        walked+=dt;
        if(before||!offered())return false;
        // A thumb already out there has to come back once: the button appearing starts no run by itself.
        ready=reach<ENTER;
        return true;
    }
    boolean offered(){return walked>=AFTER;}
    boolean running(){return on;}
    /** He runs on with no thumb on the stick. */
    boolean locked(){return locked;}
    /** The way the thumb pushed last, one long: where the button stands, and where he runs on. */
    float wayX(){return wayX;}
    float wayY(){return wayY;}
    /** The thumb at this place from the middle of the stick: true while it is out on the button, and he runs. */
    boolean over(float dx,float dy){
        reach=(float)Math.hypot(dx,dy);
        if(reach>MIDDLE){wayX=dx/reach;wayY=dy/reach;}
        if(!offered())return false;
        if(reach<ENTER)ready=true;
        on=ready&&reach>=(on?LEAVE:ENTER);
        return on;
    }
    /** The thumb is lifted. On the button he runs on, anywhere else the running ends. */
    void lift(boolean onButton){
        if(on&&onButton)locked=true;
        else stop();
    }
    /** What of a stick pushed this far goes to the game: its full length to run, less than that to walk. */
    float share(float length){
        if(on)return length>0?1/length:0;
        return length>WALK?WALK/length:1;
    }
    void stop(){walked=0;halted=0;on=false;locked=false;ready=false;}
}
