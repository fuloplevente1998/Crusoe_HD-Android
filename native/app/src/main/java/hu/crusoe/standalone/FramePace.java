package hu.crusoe.standalone;

/** An even beat for the 3D view. A fast screen would take a picture as soon as the last one
 *  is done: 8 ms after one, 33 ms after the next, and the graphics chip never clears its queue.
 *  On 120 Hz every second refresh gets one, on 60 and 90 Hz every one. Times in nanoseconds. */
final class FramePace {
    private int every=1;
    private long refresh=16_666_667,sent=Long.MIN_VALUE;

    void screen(float hertz){
        if(!(hertz>20))return;
        every=every(hertz);
        refresh=(long)(1e9/hertz);
    }
    static int every(float hertz){return Math.max(1,(int)(hertz/60+.05f));}

    /** Half a refresh early is on time: a drawing never starts exactly on the refresh. */
    boolean due(long now){return every==1||sent==Long.MIN_VALUE||now<sent||now-sent>=(2L*every-1)*refresh/2;}
    void sent(long now){sent=now;}

    /** Milliseconds to wait before asking for the next refresh, so that the one asked for is due. */
    long rest(long now){
        if(every==1||sent==Long.MIN_VALUE)return 0;
        long spare=sent+(every-1)*refresh-now;
        return spare<=0?0:Math.min(50,spare/1_000_000+1);
    }
}
