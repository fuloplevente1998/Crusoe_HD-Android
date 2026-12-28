package hu.crusoe.standalone;

/**
 * The stick only walks. After a while of walking a button appears above it; sliding the thumb onto it
 * makes him run, and lifting the thumb there lets him run on by himself until the stick is touched
 * again or he has to stop. On the button the way is forward, as the view looks. Nothing of this is saved.
 */
final class RunButton {
    /** Seconds of walking before it appears; how far above the middle of the stick, and how near counts. */
    static final float AFTER=5, ABOVE=150, REACH=48;
    /** A stop as short as the thumb crossing the middle of the stick is no stop. */
    private static final float BRIEF=.4f;
    /** As much of the stick as still walks (SurvivalRules.RUN_START is above it). */
    private static final float WALK=.92f;
    private float walked,halted;
    private boolean on,locked;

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
        return !before&&offered();
    }
    boolean offered(){return walked>=AFTER;}
    boolean running(){return on;}
    /** He runs on with no thumb on the stick. */
    boolean locked(){return locked;}
    /** The thumb at this place from the middle of the stick: true while it is on the button, and he runs. */
    boolean over(float dx,float dy){
        if(!offered()||Math.hypot(dx,dy+ABOVE)>REACH)return false;
        on=true;
        return true;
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
    void stop(){walked=0;halted=0;on=false;locked=false;}
}
