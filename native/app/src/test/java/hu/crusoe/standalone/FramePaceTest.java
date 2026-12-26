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
    private static int[] gaps(float hertz,double work){return gaps(hertz,work,work,1);}
    /** Every `often`th answer takes `slow` ms. */
    private static int[] gaps(float hertz,double work,double slow,int often){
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
            long done=now+(long)((n%often==often-1?slow:work)*1e6);
            long ask=done+pace.rest(done)*1_000_000;
            while((tick+1)*step<=ask)tick++;
        }
        return gaps;
    }
    @Test public void theBeatIsEvenWhateverTheWork(){
        for(double work:new double[]{2,5,8,11})for(int gap:gaps(120,work))assertEquals("work "+work,2,gap);
        for(int gap:gaps(60,8))assertEquals(1,gap);
        for(int gap:gaps(90,5))assertEquals(1,gap);
    }

    @Test public void aSmallDelayIsMadeUpForAndABigOneIsNot(){
        // The screen's own beat is never exactly the one it names.
        for(float hertz:new float[]{119.6f,120,120.4f}){
            int sum=0,longest=0;
            for(int gap:gaps(hertz,5,19,8)){sum+=gap;longest=Math.max(longest,gap);}
            assertEquals(3,longest);
            assertEquals("the average stays",2*40,sum,1);
        }
        int short1=0,two=0;
        for(int gap:gaps(120,5,95,20)){if(gap==1)short1++;if(gap==2)two++;}
        assertTrue("one quick picture after each stop, not a row of them",short1<=2&&two>=34);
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
