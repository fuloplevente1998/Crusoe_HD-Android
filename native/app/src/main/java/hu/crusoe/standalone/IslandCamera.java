package hu.crusoe.standalone;

/** Reversible camera travel, advanced only for frames the WebView can display. */
final class IslandCamera {
    static final int DURATION_MS=1500;
    private int elapsed;
    private boolean returning;
    private float heading;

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
    void orbit(float radians){
        if(settled())heading=(float)Math.IEEEremainder(radians,2*Math.PI);
    }
    int overheadAlpha(){
        return Math.round(255*(1-smooth(Math.min(1,elapsed/300f))));
    }
}
