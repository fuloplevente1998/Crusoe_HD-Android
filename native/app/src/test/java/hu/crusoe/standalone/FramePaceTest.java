package hu.crusoe.standalone;

import static org.junit.Assert.*;
import org.junit.Test;

public final class FramePaceTest {
    @Test public void aFastScreenGetsEverySecondPicture(){
        assertEquals(1,FramePace.every(60));
        assertEquals(1,FramePace.every(59.94f));
        assertEquals(1,FramePace.every(90));
        assertEquals(2,FramePace.every(120));
        assertEquals(2,FramePace.every(119.88f));
        assertEquals(2,FramePace.every(144));
    }

    /** Draws at every refresh that was asked for, `work` ms after which the page answers. */
    private static int[] gaps(float hertz,double work){
        FramePace pace=new FramePace();
        pace.screen(hertz);
        double step=1e9/hertz;
        int[] gaps=new int[40];
        int last=-1,n=0;
        for(int tick=0;n<gaps.length;tick++){
            // Drawing begins one to three milliseconds after the refresh.
            long now=(long)(tick*step)+1_000_000+tick%3*1_000_000L;
            if(!pace.due(now))continue;
            pace.sent(now);
            if(last>=0)gaps[n++]=tick-last;
            last=tick;
            long done=now+(long)(work*1e6);
            long ask=done+pace.rest(done)*1_000_000;
            while((tick+1)*step<=ask)tick++;
        }
        return gaps;
    }
    @Test public void theBeatIsEvenWhateverTheWork(){
        for(double work:new double[]{2,5,8,11})for(int gap:gaps(120,work))assertEquals("work "+work,2,gap);
        for(int gap:gaps(60,8))assertEquals(1,gap);
        for(int gap:gaps(90,5))assertEquals(1,gap);
        // What takes longer comes with the next refresh, not a whole beat later.
        for(int gap:gaps(120,20))assertTrue(gap==3);
    }

    @Test public void aClockThatStandsOrJumpsNeverStopsThePicture(){
        FramePace pace=new FramePace();
        pace.screen(0);
        assertTrue(pace.due(5));
        pace.screen(120);
        pace.sent(1_000_000_000L);
        assertTrue(pace.due(5));
        assertEquals(0,pace.rest(3_000_000_000L));
        assertTrue(pace.rest(0)<=50);
    }
}
