package hu.crusoe.standalone;

import android.view.Display;

/** An even beat for the 3D view. A fast screen would take a picture as soon as the last one
 *  is done: 8 ms after one, 33 ms after the next, and the graphics chip never clears its queue.
 *  On 120 Hz every second refresh gets one, on 60 and 90 Hz every one.
 *  The player can ask for fewer, to spare the phone: every third or fourth on 120 Hz. Times in nanoseconds. */
final class FramePace {
    private int every=1;
    private long refresh=16_666_667,due=Long.MIN_VALUE;

    void screen(float hertz,int wish){
        if(!(hertz>20))return;
        every=every(hertz,wish);
        refresh=(long)(1e9/hertz);
    }
    /** `wish` is 60, 45 or 30 pictures a second. Only whole refreshes are even, so on 120 Hz
     *  45 means 40: at 45 some pictures would stay for two refreshes and some for three.
     *  45 and 30 spare the phone, so on 60 Hz both are 30, never 60. */
    static int every(float hertz,int wish){
        return Math.max(1,wish>=60?(int)(hertz/60+.05f):(int)Math.ceil(hertz/(wish>=45?48:30)-.05f));
    }
    /** The fastest the screen can go in its present size. It slows down to 60 Hz over a still
     *  panel, so what it does there says nothing about the 3D view. */
    static float fastest(Display display){
        Display.Mode now=display.getMode();
        float most=now.getRefreshRate();
        for(Display.Mode mode:display.getSupportedModes())
            if(mode.getPhysicalWidth()==now.getPhysicalWidth()&&mode.getPhysicalHeight()==now.getPhysicalHeight())most=Math.max(most,mode.getRefreshRate());
        return most;
    }
    /** Pictures a second at the most, for the settings. */
    static int most(float hertz,int wish){return Math.round(hertz/every(hertz,wish));}
    /** Milliseconds from one picture to the next. */
    float beat(){return every*refresh/1e6f;}

    /** Whether some refreshes of the screen are left without a picture. */
    boolean skips(){return every>1;}

    /** Half a refresh early is on time: a drawing never starts exactly on the refresh. */
    boolean due(long now){
        // A clock that has jumped back must not stop the picture.
        return every==1||due==Long.MIN_VALUE||now>=due-refresh/2||due-now>4*every*refresh;
    }

    /** What came a refresh late lets the next one come sooner, or every small delay would cost
     *  speed, and in the end resolution. No more than that is made up for: no queue builds. */
    void sent(long now){
        long late=due==Long.MIN_VALUE||now<due?0:(now-due+refresh/2)/refresh;
        due=now+(every-Math.min(every-1,late))*refresh;
    }

    /** The next refresh is due: he touches the screen after a calm while with fewer pictures. */
    void hurry(){due=Long.MIN_VALUE;}

    /** Milliseconds to wait before asking for the next refresh, so that the one asked for is due. */
    long rest(long now){
        if(every==1||due==Long.MIN_VALUE)return 0;
        long spare=due-refresh-now;
        return spare<=0?0:Math.min(50,spare/1_000_000+1);
    }
}
