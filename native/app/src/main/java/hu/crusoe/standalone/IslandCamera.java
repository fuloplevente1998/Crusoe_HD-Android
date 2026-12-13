package hu.crusoe.standalone;

/** Reversible camera travel, advanced only for frames the WebView can display. */
final class IslandCamera {
    static final int DURATION_MS=1500;
    /** How long a manual orbit suppresses the automatic follow. */
    static final float MANUAL_HOLD_SECONDS=4f;
    // A quarter turn takes about 0.8 s including the eased finish.
    static final float MAX_FOLLOW_RATE=2.9f;
    private int elapsed;
    private boolean returning;
    private float heading;
    private boolean autoFollow=true;
    private float manualHold;
    private float followX,followY,targetHeading;
    private boolean aligning;

    IslandCamera(int facing){
        // The native hero faces +Z at facing 2. Start behind the hero.
        heading=(float)Math.IEEEremainder((6-facing)*Math.PI/4,2*Math.PI);
    }

    void reverse(){returning=!returning;cancelFollow();}
    boolean returning(){return returning;}
    boolean settled(){return elapsed==DURATION_MS&&!returning;}
    boolean finished(){return returning&&elapsed==0;}
    void advance(long millis){
        int step=(int)Math.max(0,Math.min(100,millis));
        elapsed=Math.max(0,Math.min(DURATION_MS,elapsed+(returning?-step:step)));
    }
    private static float smooth(float x){return x*x*(3-2*x);}
    float tilt(){return smooth(elapsed/(float)DURATION_MS);}
    float yaw(){return heading*smooth(Math.max(0,(tilt()-.08f)/.92f));}
    float heading(){return heading;}
    void cancelFollow(){followX=followY=0;aligning=false;}
    void setAutoFollow(boolean enabled){
        if(autoFollow==enabled)return;
        autoFollow=enabled;
        manualHold=0;
        cancelFollow();
    }
    boolean autoFollow(){return autoFollow;}
    void orbit(float radians){
        if(settled()){
            heading=(float)Math.IEEEremainder(radians,2*Math.PI);
            // A deliberate look around wins for a few seconds; the follow
            // must not immediately drag the view back behind the hero.
            manualHold=MANUAL_HOLD_SECONDS;
            cancelFollow();
        }
    }

    // Smooth actual travel rather than the eight sprite frames. A short move can
    // finish turning after release, without a new target for every idle frame.
    void follow(float moveX,float moveY,float dt){
        if(!settled()||!autoFollow||!Float.isFinite(dt)||dt<=0)return;
        float step=Math.min(dt,.1f);
        if(manualHold>0){manualHold=Math.max(0,manualHold-step);return;}
        float length=(float)Math.hypot(moveX,moveY);
        if(!Float.isFinite(length)||length>1){cancelFollow();return;}
        if(length>=.0005f){
            float mix=1-(float)Math.exp(-step/.105f);
            followX+=(moveX/length-followX)*mix;
            followY+=(moveY/length-followY)*mix;
            // Ignore accidental taps and the ambiguous middle of a reversal.
            if(Math.hypot(followX,followY)<.38f)return;
            targetHeading=(float)Math.atan2(-followX,-followY);
            aligning=true;
        }else{
            followX=followY=0;
        }
        if(!aligning)return;
        float diff=(float)Math.IEEEremainder(targetHeading-heading,2*Math.PI);
        if(Math.abs(diff)<.012f){aligning=false;return;}
        float cap=MAX_FOLLOW_RATE*step;
        float turn=diff*(1-(float)Math.exp(-step*7.5f));
        heading=(float)Math.IEEEremainder(heading+Math.max(-cap,Math.min(cap,turn)),2*Math.PI);
    }
    int overheadAlpha(){
        return Math.round(255*(1-smooth(Math.min(1,elapsed/300f))));
    }
}
