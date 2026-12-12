package hu.crusoe.standalone;

/** Reversible camera travel, advanced only for frames the WebView can display. */
final class IslandCamera {
    static final int DURATION_MS=1500;
    /** How long a manual orbit suppresses the automatic follow. */
    static final float MANUAL_HOLD_SECONDS=4f;
    /** Slowest-feeling cap: about 37 degrees per second. */
    static final float MAX_FOLLOW_RATE=.65f;
    private int elapsed;
    private boolean returning;
    private float heading;
    private boolean autoFollow=true;
    private float manualHold;
    private float followX,followY;

    IslandCamera(int facing){
        // The native hero faces +Z at facing 2. Start behind the hero.
        heading=(float)Math.IEEEremainder((6-facing)*Math.PI/4,2*Math.PI);
    }

    void reverse(){returning=!returning;}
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
    void setAutoFollow(boolean enabled){autoFollow=enabled;if(!enabled){followX=followY=0;}}
    boolean autoFollow(){return autoFollow;}
    void orbit(float radians){
        if(settled()){
            heading=(float)Math.IEEEremainder(radians,2*Math.PI);
            // A deliberate look around wins for a few seconds; the follow
            // must not immediately drag the view back behind the hero.
            manualHold=MANUAL_HOLD_SECONDS;
            followX=followY=0;
        }
    }

    /**
     * Turns the camera slowly behind the hero's actual movement, so the
     * view opens toward where he is heading. Standing still, a fresh manual
     * orbit, a disabled setting or the overhead travel all leave the
     * heading untouched. The movement direction is smoothed first, so a
     * short sidestep or a route corner does not yank the camera around,
     * and the turn itself is rate-capped.
     */
    void follow(float moveX,float moveY,float dt){
        if(!settled()||!Float.isFinite(dt)||dt<=0)return;
        float step=Math.min(dt,.1f);
        if(manualHold>0){manualHold=Math.max(0,manualHold-step);return;}
        if(!autoFollow)return;
        float length=(float)Math.hypot(moveX,moveY);
        if(length<.0005f){followX=followY=0;return;}
        // Exponential smoothing of the heading of travel (~0.35 s memory).
        float mix=1-(float)Math.exp(-step/.35f);
        followX+=(moveX/length-followX)*mix;
        followY+=(moveY/length-followY)*mix;
        if(Math.hypot(followX,followY)<.25f)return;
        // World +x is east, +y is south; the constructor maps facing 2
        // (south) to heading PI, hence desired = 3PI/2 - atan2(dy,dx).
        float desired=(float)Math.IEEEremainder(1.5*Math.PI-Math.atan2(followY,followX),2*Math.PI);
        float diff=(float)Math.IEEEremainder(desired-heading,2*Math.PI);
        if(Math.abs(diff)<.06f)return;
        float turn=diff*(1-(float)Math.exp(-step*1.4f));
        float cap=MAX_FOLLOW_RATE*step;
        turn=Math.max(-cap,Math.min(cap,turn));
        heading=(float)Math.IEEEremainder(heading+turn,2*Math.PI);
    }
    int overheadAlpha(){
        return Math.round(255*(1-smooth(Math.min(1,elapsed/300f))));
    }
}
