package hu.crusoe.standalone;

import static org.junit.Assert.*;
import org.junit.Test;

public final class RunButtonTest {
    private final RunButton button=new RunButton();
    private void walk(float seconds){for(int i=0;i<Math.round(seconds*10);i++)button.frame(.1f,true);}

    @Test public void theStickAloneOnlyWalks(){
        walk(60);
        assertTrue(1.6f*button.share(1.6f)<SurvivalRules.RUN_START);
        assertEquals(1,button.share(.5f),0);
        assertFalse(button.running());
    }
    @Test public void itAppearsAfterFiveSecondsOfWalking(){
        walk(4.8f);
        assertFalse(button.over(0,-60));
        walk(.4f);
        assertTrue(button.offered());
        assertFalse(button.over(0,-60));
        assertTrue(button.over(0,-RunButton.FAR));
        assertTrue(1*button.share(1)>=SurvivalRules.RUN_START);
    }
    @Test public void itStandsOnTheSideHeWalksToAndRunsThatWay(){
        walk(6);
        for(float[] way:new float[][]{{0,1},{1,0},{-1,0},{0,-1}}){
            assertFalse(button.over(way[0]*60,way[1]*60));
            assertEquals(way[0],button.wayX(),1e-4f);
            assertEquals(way[1],button.wayY(),1e-4f);
            assertTrue(button.over(way[0]*RunButton.FAR,way[1]*RunButton.FAR));
        }
    }
    @Test public void pullingBackWalksAgain(){
        walk(6);
        button.over(0,60);
        button.over(0,RunButton.FAR);
        assertTrue(button.over(0,RunButton.LEAVE+2));
        assertFalse(button.over(0,60));
        assertTrue(button.offered()&&!button.running());
        assertTrue(1*button.share(1)<SurvivalRules.RUN_START);
    }
    @Test public void aThumbAlreadyFarOutRunsAsSoonAsTheButtonAppears(){
        button.over(0,130);
        walk(4.8f);
        assertFalse(button.running());
        walk(.4f);
        assertTrue(button.running());
    }
    @Test public void aWalkingThumbStartsNoRunWhenTheButtonAppears(){
        button.over(0,60);
        walk(6);
        assertTrue(button.offered()&&!button.running());
    }
    @Test public void theButtonGoesOutUnderAThumbPushedPastIt(){
        walk(6);
        button.over(0,60);
        assertEquals(RunButton.FAR,button.out(),0);
        assertTrue(button.over(0,300));
        assertEquals(300,button.out(),1e-3f);
        assertTrue(button.over(0,150));
        assertEquals(150,button.out(),1e-3f);
    }
    @Test public void stoppingLeavesNothingOfTheRun(){
        walk(6);
        button.over(0,60);
        button.over(0,RunButton.FAR);
        button.stop();
        assertFalse(button.running()||button.offered());
    }
    @Test public void aShortHaltIsNoStopButALongOneIs(){
        walk(6);
        button.frame(.1f,false);
        button.frame(.1f,false);
        assertTrue(button.offered());
        for(int i=0;i<5;i++)button.frame(.1f,false);
        assertFalse(button.offered());
    }
}
