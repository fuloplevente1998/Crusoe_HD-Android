package hu.crusoe.standalone;

import static org.junit.Assert.*;
import org.junit.Test;

public final class FramePaceTest {
    @Test public void aFastScreenGetsEverySecondPicture(){
        assertEquals(1,FramePace.every(60,60));
        assertEquals(1,FramePace.every(59.94f,60));
        assertEquals(1,FramePace.every(90,60));
        assertEquals(2,FramePace.every(120,60));
        assertEquals(2,FramePace.every(119.88f,60));
        assertEquals(2,FramePace.every(144,60));
    }

    @Test public void aSparedPhoneGetsFewerButEvenPictures(){
        int[][] most={{120,60,40,30},{90,90,45,30},{60,60,30,30},{144,72,48,29}};
        for(int[] row:most)for(int i=0;i<3;i++)assertEquals(row[0]+" Hz",row[i+1],FramePace.most(row[0],new int[]{60,45,30}[i]));
        for(double work:new double[]{2,8,14,19})for(int gap:gaps(120,work,work,1,45))assertEquals("work "+work,3,gap);
        for(double work:new double[]{2,14,27})for(int gap:gaps(120,work,work,1,30))assertEquals("work "+work,4,gap);
        for(int gap:gaps(60,8,8,1,30))assertEquals(2,gap);
        FramePace pace=new FramePace();
        pace.screen(120,45);
        assertEquals(25,pace.beat(),.01);
    }

    /** Draws at every refresh that was asked for, `work` ms after which the page answers. */
    private static int[] gaps(float hertz,double work){return gaps(hertz,work,work,1,60);}
    private static int[] gaps(float hertz,double work,double slow,int often){return gaps(hertz,work,slow,often,60);}
    /** Every `often`th answer takes `slow` ms. */
    private static int[] gaps(float hertz,double work,double slow,int often,int wish){
        FramePace pace=new FramePace();
        pace.screen(hertz,wish);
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
        pace.screen(0,60);
        assertTrue(pace.due(5));
        pace.screen(120,60);
        pace.sent(1_000_000_000L);
        assertTrue(pace.due(5));
        assertEquals(0,pace.rest(3_000_000_000L));
        assertTrue(pace.rest(0)<=50);
    }

    /** Pictures that take `work` refreshes: the refreshes with a drawing, and between pictures. */
    private static int[] screen(boolean paced,double... work){return screen(2,paced,work);}
    private static int[] screen(int every,boolean paced,double... work){
        IslandPage.Beat beat=new IslandPage.Beat();
        java.util.List<Double> under=new java.util.ArrayList<>();
        int drawings=0,uneven=0,last=-1,pictures=0;
        boolean waiting=false;
        for(int tick=0;tick<400;tick++){
            boolean hud=tick%every==0,picture=false;
            // One refresh before the beat the page is let through again.
            if(hud&&beat.open())picture=true;
            if(!under.isEmpty()&&under.get(0)<=tick){
                under.remove(0);
                if(beat.pass())picture=true;
            }
            if(picture){
                beat.drawn(tick);
                if(last>=0&&tick-last!=every)uneven++;
                last=tick;pictures++;
            }
            if(hud){
                double from=under.isEmpty()?tick:Math.max(tick,under.get(under.size()-1));
                beat.sent(paced,tick);
                under.add(from+work[tick/every%work.length]);
            }
            if(hud||picture)drawings++;
        }
        return new int[]{drawings,uneven,pictures};
    }
    @Test public void anEarlyPictureWaitsForTheHud(){
        // One picture in two is done a refresh early.
        int[] loose=screen(false,.9,1.9),even=screen(true,.9,1.9);
        assertTrue(loose[0]+" drawings",loose[0]>=290&&loose[1]>150);
        assertTrue(even[0]+" drawings, uneven "+even[1],even[0]<=202&&even[1]<=1);
        assertTrue(even[2]>=loose[2]-1);
    }
    @Test public void fewerPicturesAreEvenToo(){
        for(int every:new int[]{3,4}){
            int[] even=screen(every,true,.9,every-.1,1.9);
            assertTrue(every+": "+even[0]+" drawings, uneven "+even[1],even[0]<=400/every+3&&even[1]<=1);
        }
    }
    @Test public void aLatePictureIsNotHeldUp(){
        IslandPage.Beat beat=new IslandPage.Beat();
        beat.sent(true,0);
        assertFalse(beat.pass());
        assertTrue(beat.open());
        assertFalse(beat.open());
        // Not on the screen when the next is asked for.
        beat.sent(true,2);
        assertTrue(beat.pass());
        beat.drawn(3);
        // The next one is still to come, and the last did not come with the HUD.
        beat.sent(true,4);
        assertTrue(beat.pass());
        beat.drawn(6);
        beat.sent(true,6);
        assertFalse(beat.pass());
        beat.open();
        // Off, or a screen that shows every picture: nothing waits.
        beat.sent(false,8);
        assertTrue(beat.pass());
    }
    @Test public void thePageWorksForEveryOtherPictureOnlyAtSixty(){
        for(float hertz:new float[]{60,90,120})for(int wish:new int[]{60,45,30}){
            FramePace pace=new FramePace();
            pace.screen(hertz,wish);
            assertEquals(hertz+" Hz, "+wish,wish==60,IslandRenderer.halves(pace.beat()));
        }
    }
    @Test public void aTouchDoesNotWaitForTheBeat(){
        FramePace pace=new FramePace();
        pace.screen(120,30);
        pace.sent(0);
        assertFalse(pace.due(10_000_000));
        pace.hurry();
        assertTrue(pace.due(10_000_000));
    }
}
