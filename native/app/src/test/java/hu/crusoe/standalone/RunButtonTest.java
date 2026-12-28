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
        assertFalse(button.over(0,-RunButton.ABOVE));
        walk(.4f);
        assertTrue(button.offered());
        assertFalse(button.over(0,-60));
        assertTrue(button.over(0,-RunButton.ABOVE));
        assertTrue(1*button.share(1)>=SurvivalRules.RUN_START);
        assertTrue(.3f*button.share(.3f)>=SurvivalRules.RUN_START);
    }
    @Test public void liftedOnTheButtonHeRunsOnAndElsewhereHeStops(){
        walk(6);
        button.over(0,-RunButton.ABOVE);
        button.lift(false);
        assertFalse(button.running()||button.locked()||button.offered());
        walk(6);
        button.over(0,-RunButton.ABOVE);
        button.lift(true);
        assertTrue(button.running()&&button.locked());
        button.stop();
        assertFalse(button.running()||button.locked());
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
