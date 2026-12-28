package hu.crusoe.standalone;

/** Reversible camera travel, advanced only for frames the WebView can display. */
final class IslandCamera {
    static final int DURATION_MS=1000;
    /** How long a manual orbit suppresses the automatic follow. */
    static final float MANUAL_HOLD_SECONDS=4f;
    // Deliberately calm follow: small steering changes should not swing
    // the view immediately, and a quarter turn takes a few seconds.
    static final float MAX_FOLLOW_RATE=.52f;
    private static final float MAX_ACCELERATION=2.4f;
    private static final float MAX_JERK=8f;
    private static final float TURN_INTENT_SECONDS=.12f;
    private static final float TURN_DEAD_ZONE_RADIANS=.12f;
    private static final float FOLLOW_SMOOTHING_SECONDS=.28f;
    static final int MIN_PERCENT=50, MAX_PERCENT=200, DEFAULT_PERCENT=100;
    private float sensitivity=1f;
    private float turnRate,turnAccel;
    private int elapsed;
    private boolean returning;
    private float heading;
    private boolean autoFollow=true;
    private float manualHold;
    private float followX,followY,targetHeading;
    private boolean aligning;
    private float turnIntent;

    IslandCamera(int facing){
        // The native hero faces +Z at facing 2. Start behind the hero.
        heading=(float)Math.IEEEremainder((6-facing)*Math.PI/4,2*Math.PI);
    }

    void reverse(){returning=!returning;cancelFollow();}
    boolean returning(){return returning;}
    /** Already behind him: no travel from the overhead view. */
    void settle(){elapsed=DURATION_MS;returning=false;}
    boolean settled(){return elapsed==DURATION_MS&&!returning;}
    boolean finished(){return returning&&elapsed==0;}
    void advance(long millis){
        int step=(int)Math.max(0,Math.min(100,millis));
        elapsed=Math.max(0,Math.min(DURATION_MS,elapsed+(returning?-step:step)));
        inField=Math.max(0,Math.min(1,inField+(fielding?step:-step)/700f));
    }
    private static float smooth(float x){return x*x*(3-2*x);}
    float tilt(){return smooth(elapsed/(float)DURATION_MS);}
    float yaw(){return facing()*smooth(Math.max(0,(tilt()-.08f)/.92f));}
    float heading(){return heading;}
    /** At once, over a dark screen. */
    void face(float way){heading=fieldHeading=way;chaseRate=0;cancelFollow();}
    private float facing(){return heading+(float)Math.IEEEremainder(fieldHeading-heading,2*Math.PI)*smooth(inField);}
    void cancelFollow(){followX=followY=turnRate=turnAccel=turnIntent=0;aligning=false;}
    void setAutoFollow(boolean enabled){
        if(autoFollow==enabled)return;
        autoFollow=enabled;
        manualHold=0;
        cancelFollow();
    }
    boolean autoFollow(){return autoFollow;}
    void setSensitivity(int percent){
        sensitivity=Math.max(MIN_PERCENT,Math.min(MAX_PERCENT,percent))/100f;
    }
    void drag(float startYaw,float dx){
        orbit(startYaw-dx*.006f*sensitivity);
    }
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
        // Never catch up a stalled frame in one large rotation.
        step=Math.min(step,.05f);
        float length=(float)Math.hypot(moveX,moveY);
        if(!Float.isFinite(length)||length>1){cancelFollow();return;}
        if(length>=.0005f){
            float mix=1-(float)Math.exp(-step/FOLLOW_SMOOTHING_SECONDS);
            followX+=(moveX/length-followX)*mix;
            followY+=(moveY/length-followY)*mix;
            // Ignore accidental taps and the ambiguous middle of a reversal.
            if(Math.hypot(followX,followY)<.45f){
                turnIntent=0;
                // Brake through the uncertain middle of a reversal.
                if(aligning)rotateToward(0,step);
                return;
            }
            targetHeading=(float)Math.atan2(-followX,-followY);
            // A small steering wobble must not restart a settled camera.
            if(!aligning){
                if(Math.abs(Math.IEEEremainder(targetHeading-heading,2*Math.PI))<TURN_DEAD_ZONE_RADIANS){
                    turnIntent=0;
                    return;
                }
                // Require sustained steering, independent of display refresh rate.
                turnIntent+=step;
                if(turnIntent<TURN_INTENT_SECONDS || turnIntent==step)return;
                turnIntent=0;
            }
            aligning=true;
        }else{
            followX=followY=0;
            turnIntent=0;
        }
        if(!aligning)return;
        float diff=(float)Math.IEEEremainder(targetHeading-heading,2*Math.PI);
        // Near a U-turn a few pixels of stick noise can swap the shortest arc.
        // Keep the side already chosen until there is a clear shorter route.
        if(Math.abs(diff)>Math.PI-.20 && Math.abs(turnRate)>.001f
                && Math.signum(turnRate)!=Math.signum(diff)){
            diff+=Math.copySign((float)(2*Math.PI),turnRate);
        }
        if(Math.abs(diff)<.012f && Math.abs(turnRate)<=MAX_ACCELERATION*step*sensitivity){
            aligning=false;turnRate=turnAccel=0;return;
        }
        rotateToward(diff,step);
    }

    private void rotateToward(float diff,float step){
        // Braking profile: desired rate falls with sqrt(distance) so the
        // camera eases into the target instead of stopping abruptly, and
        // jerk limiting ramps the acceleration itself at turn start/end.
        // Scale the ramp as well as the cap so short turns respond to the slider.
        float limit=MAX_FOLLOW_RATE*sensitivity;
        float acceleration=MAX_ACCELERATION*sensitivity;
        float desired=(float)Math.copySign(
            Math.min(limit,Math.sqrt(2*acceleration*Math.abs(diff))*.9),diff);
        float accel=Math.max(-acceleration,Math.min(acceleration,
            (desired-turnRate)/Math.max(step,.001f)));
        float jerk=MAX_JERK*step*sensitivity;
        turnAccel+=Math.max(-jerk,Math.min(jerk,accel-turnAccel));
        turnRate+=turnAccel*step;
        turnRate=Math.max(-limit,Math.min(limit,turnRate));
        float turn=turnRate*step;
        if(Math.signum(turn)==Math.signum(diff)&&Math.abs(turn)>=Math.abs(diff)){
            turn=diff;
            turnRate=turnAccel=0;
        }
        heading=(float)Math.IEEEremainder(heading+turn,2*Math.PI);
    }
    // ---- Two-handed controls (ThumbControls)

    /** Height of the camera: 0 is low behind him, 1 the view of the classic controls. */
    static final float DEFAULT_LIFT=.3f;
    static final float TURN_RATE=.8f, ROUTE_RATE=1.6f, LOOK_HOLD_SECONDS=1.5f;
    private static final float WOBBLE=.3f, TOWARD=.65f, SIDESTEP_SECONDS=.6f;
    private float lift=1,chaseRate,aside;
    private boolean swinging;
    float lift(){return lift+(fieldLift-lift)*smooth(inField);}
    void setLift(float value){lift=Math.max(0,Math.min(1,value));}

    /** Distance from his head, as a share of the usual one. */
    static final float NEAREST=.4f, FARTHEST=2f;
    private float zoom=1;
    float zoom(){return zoom+(fieldZoom-zoom)*smooth(inField);}
    void setZoom(float value){if(Float.isFinite(value))zoom=Math.max(NEAREST,Math.min(FARTHEST,value));}

    /** The measuring tour of the test app goes round him by itself. */
    void turn(float radians){
        if(!settled())return;
        heading=(float)Math.IEEEremainder(heading+radians,2*Math.PI);
        manualHold=LOOK_HOLD_SECONDS;
        chaseRate=0;
        cancelFollow();
    }

    /** A drag of the finger: sideways it goes round him, down it climbs. */
    void look(float dx,float dy){
        if(!settled())return;
        heading=(float)Math.IEEEremainder(heading-dx*.006f*sensitivity,2*Math.PI);
        setLift(lift+dy*.0021f*sensitivity);
        manualHold=LOOK_HOLD_SECONDS;
        chaseRate=0;
        cancelFollow();
    }

    /**
     * Swings behind him while he walks, and leaves his course alone (see Course).
     * A wobble of the stick or a short sidestep turns nothing, and neither does
     * walking toward the camera with the stick pulled back.
     */
    void chase(float moveX,float moveY,float dt,boolean stick){
        if(!settled()||!autoFollow||!Float.isFinite(dt)||dt<=0)return;
        float step=Math.min(dt,.05f),length=(float)Math.hypot(moveX,moveY),wanted=0;
        if(manualHold>0){
            manualHold=Math.max(0,manualHold-Math.min(dt,.1f));
            swinging=false;
            aside=0;
        }else if(length>=.0005f&&length<1){
            double turn=Math.IEEEremainder(Math.atan2(-moveX,-moveY)-heading,2*Math.PI);
            float away=(float)Math.abs(turn);
            aside=away>WOBBLE&&away<Math.PI-TOWARD?aside+step:0;
            if(!stick||aside>SIDESTEP_SECONDS)swinging=true;
            if(away<.012f)swinging=false;
            if(swinging)wanted=Math.copySign(Math.min(stick?TURN_RATE:ROUTE_RATE,away*1.7f)*sensitivity,(float)turn);
        }else{
            swinging=false;
            aside=0;
        }
        chaseRate+=(wanted-chaseRate)*(1-(float)Math.exp(-step*(wanted==0?7:4)));
        if(wanted==0&&Math.abs(chaseRate)<.002f)chaseRate=0;
        heading=(float)Math.IEEEremainder(heading+chaseRate*step,2*Math.PI);
    }

    /** Turns until the target of the bow (dx,dy from him) stands within `margin` of the middle. */
    void watch(float dx,float dy,float margin,float dt){
        if(!settled()||dx==0&&dy==0||!Float.isFinite(dt)||dt<=0)return;
        float diff=(float)Math.IEEEremainder(Math.atan2(-dx,-dy)-heading,2*Math.PI);
        if(Math.abs(diff)<=margin)return;
        heading=(float)Math.IEEEremainder(heading+(diff-Math.copySign(margin,diff))*(1-(float)Math.exp(-Math.min(dt,.1f)*6)),2*Math.PI);
        manualHold=MANUAL_HOLD_SECONDS;
        cancelFollow();
    }

    // ---- Minigames: behind him, looking at the palm or the water

    private float inField,fieldHeading,fieldLift,fieldZoom=1;
    private boolean fielding;
    void field(float heading,float lift,float zoom){
        fielding=true;fieldHeading=heading;fieldLift=lift;fieldZoom=zoom;
        cancelFollow();
    }
    /** Back to his own height and distance; he keeps looking the same way. */
    void leaveField(){
        if(!fielding)return;
        fielding=false;
        heading=(float)Math.IEEEremainder(facing(),2*Math.PI);
        fieldHeading=heading;
    }

    int overheadAlpha(){
        return Math.round(255*(1-smooth(Math.min(1,elapsed/300f))));
    }
}
