package hu.crusoe.standalone;

import static org.junit.Assert.*;
import org.junit.Test;

public final class StaminaTest {
    private final Stamina stamina=new Stamina();
    private long now;
    private int wish;
    private boolean resting;
    private void seconds(int count,int chosen,float hertz,float load,int heat){
        for(int i=0;i<count;i++){now+=1_000_000_000L;wish=stamina.wish(now,chosen,hertz,load,heat,resting);}
    }

    @Test public void itKeepsWhatWasAskedForWhileTheChipHasTime(){
        seconds(600,60,120,14.8f,2);
        assertEquals(60,wish);
        // The densest place of the walk, and a chip that does not tell its time.
        seconds(600,60,120,16.6f,1);
        seconds(60,60,120,0,0);
        assertEquals(60,wish);
        assertEquals(0,stamina.lowered());
    }
    @Test public void aChipThatCannotKeepUpGetsAnEvenFortyAndComesBackWhenItCan(){
        // A short heavy place is left alone.
        seconds(14,60,120,23,2);
        assertEquals(60,wish);
        seconds(3,60,120,23,2);
        assertEquals(45,wish);
        assertTrue(stamina.slowed());
        // 23 ms fit into the 25 of forty pictures a second.
        seconds(300,60,120,23,3);
        assertEquals(45,wish);
        seconds(59,60,120,14,3);
        assertEquals(45,wish);
        seconds(3,60,120,14,3);
        assertEquals(60,wish);
        assertFalse(stamina.slowed());
    }
    @Test public void whatDidNotLastIsTriedLater(){
        seconds(17,60,120,23,2);
        seconds(62,60,120,14,2);
        assertEquals(60,wish);
        seconds(17,60,120,23,2);
        assertEquals(45,wish);
        seconds(110,60,120,14,2);
        assertEquals(45,wish);
        seconds(15,60,120,14,2);
        assertEquals(60,wish);
    }
    @Test public void onlyAndroidsLoudestWarningsAreEnoughByThemselves(){
        seconds(600,60,120,12,Stamina.SEVERE);
        assertEquals(60,wish);
        seconds(1,60,120,12,Stamina.CRITICAL);
        assertEquals(45,wish);
        seconds(100,60,120,12,Stamina.CRITICAL);
        assertEquals(45,wish);
        seconds(1,60,120,12,Stamina.EMERGENCY);
        assertEquals(30,wish);
    }
    @Test public void aStillSlowerChipGetsThirtyAndNothingBelow(){
        seconds(17,60,120,40,2);
        seconds(17,60,120,40,2);
        assertEquals(30,wish);
        seconds(60,60,120,80,6);
        assertEquals(30,wish);
        // One step at a time on the way back.
        seconds(62,60,120,14,1);
        assertEquals(45,wish);
    }
    @Test public void itNeverGoesAboveWhatWasAskedForAndANewWishCounts(){
        seconds(600,30,120,5,0);
        assertEquals(30,wish);
        seconds(17,45,120,40,0);
        assertEquals(30,wish);
        seconds(300,45,120,8,0);
        assertEquals(45,wish);
        seconds(1,60,120,8,0);
        assertEquals(60,wish);
    }
    @Test public void onSixtyHertzThereIsOnlyOneSlowerBeat(){
        seconds(60,60,60,19,2);
        assertEquals(60,wish);
        seconds(17,60,60,21,2);
        assertEquals(2,FramePace.every(60,wish));
        seconds(60,60,60,60,5);
        assertEquals(1,stamina.lowered());
    }
    @Test public void whileHeOnlyLooksTheSlowClockOfTheChipSaysNothing(){
        resting=true;
        seconds(60,60,120,28,2);
        assertEquals(60,wish);
        resting=false;
        seconds(17,60,120,23,2);
        assertEquals(45,wish);
        // It cools down meanwhile.
        resting=true;
        seconds(62,60,120,23,1);
        assertEquals(60,wish);
    }
}
