package hu.crusoe.standalone;

/** An even beat for the 3D view. A fast screen would take a picture as soon as the last one
 *  is done: 8 ms after one, 33 ms after the next, and the graphics chip never clears its queue.
 *  On 120 Hz every second refresh gets one, on 60 and 90 Hz every one. Times in nanoseconds. */
final class FramePace {
    private int every=1;
    private long refresh=16_666_667,due=Long.MIN_VALUE;

    void screen(float hertz){
        if(!(hertz>20))return;
        every=every(hertz);
        refresh=(long)(1e9/hertz);
    }
    static int every(float hertz){return Math.max(1,(int)(hertz/60+.05f));}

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

    /** Milliseconds to wait before asking for the next refresh, so that the one asked for is due. */
    long rest(long now){
        if(every==1||due==Long.MIN_VALUE)return 0;
        long spare=due-refresh-now;
        return spare<=0?0:Math.min(50,spare/1_000_000+1);
    }
}
