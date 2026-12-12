package hu.crusoe.standalone;

import org.junit.Test;
import static org.junit.Assert.*;

public class IslandCameraTest {
    @Test public void travelStartsOverheadAndArrivesBehindEveryFacing(){
        for(int facing=0;facing<8;facing++){
            IslandCamera camera=new IslandCamera(facing);
            assertEquals(255,camera.overheadAlpha());
            assertEquals(0,camera.yaw(),.001);
            for(int i=0;i<15;i++){
                float previous=camera.tilt();
                camera.advance(100);
                assertTrue(camera.tilt()>previous);
            }
            assertTrue(camera.settled());
            assertEquals(0,camera.overheadAlpha());
            assertEquals(-1,Math.cos(camera.yaw()-(2-facing)*Math.PI/4),.0001);
            camera.orbit(.8f);
            assertEquals(.8f,camera.yaw(),.0001);
            camera.reverse();
            for(int i=0;i<15;i++)camera.advance(100);
            assertTrue(camera.finished());
            assertEquals(255,camera.overheadAlpha());
            assertEquals(0,camera.yaw(),.001);
        }
    }

    private static IslandCamera settledCamera(int facing){
        IslandCamera camera=new IslandCamera(facing);
        for(int i=0;i<15;i++)camera.advance(100);
        assertTrue(camera.settled());
        return camera;
    }

    @Test public void followTurnsSlowlyBehindMovementAndStopsWhenStanding(){
        // Facing north (heading 0), then walking east: the camera must end
        // behind the hero, heading -PI/2, but only turn slowly.
        IslandCamera camera=settledCamera(6);
        assertEquals(0,camera.yaw(),.001);
        camera.follow(.05f,0,.016f);
        assertTrue("first frame turns only a little",Math.abs(camera.yaw())<.02f);
        for(int i=0;i<600;i++)camera.follow(.05f,0,.016f);
        assertEquals(-Math.PI/2,camera.yaw(),.07);
        float aligned=camera.yaw();
        for(int i=0;i<120;i++)camera.follow(0,0,.016f);
        assertEquals("standing still never rotates",aligned,camera.yaw(),.0001);
    }

    @Test public void manualOrbitOverridesFollowForAFewSeconds(){
        IslandCamera camera=settledCamera(6);
        camera.orbit(.8f);
        for(int i=0;i<120;i++)camera.follow(.05f,0,.016f); // ~1.9 s east
        assertEquals("manual view is not dragged back",.8f,camera.yaw(),.0001);
        for(int i=0;i<600;i++)camera.follow(.05f,0,.016f); // hold expires
        assertEquals(-Math.PI/2,camera.yaw(),.07);
    }

    @Test public void disabledFollowAndShortSidestepLeaveHeadingAlone(){
        IslandCamera camera=settledCamera(6);
        camera.setAutoFollow(false);
        for(int i=0;i<300;i++)camera.follow(.05f,0,.016f);
        assertEquals(0,camera.yaw(),.0001);
        camera.setAutoFollow(true);
        // One brief sidestep east, then north again: barely any turn.
        for(int i=0;i<6;i++)camera.follow(.05f,0,.016f);
        for(int i=0;i<300;i++)camera.follow(0,-.05f,.016f);
        assertEquals(0,camera.yaw(),.07);
    }

    @Test public void reverseMidTurnRetracesTheSameArcWithoutJumpingAfterPause(){
        IslandCamera camera=new IslandCamera(2);
        camera.advance(50000);
        assertTrue(camera.overheadAlpha()>0);
        camera.advance(100);
        int alpha=camera.overheadAlpha();
        float tilt=camera.tilt();
        for(int i=0;i<6;i++)camera.advance(100);
        float angle=camera.yaw();
        camera.reverse();
        assertEquals(angle,camera.yaw(),0);
        for(int i=0;i<6;i++)camera.advance(100);
        assertEquals(alpha,camera.overheadAlpha());
        assertEquals(tilt,camera.tilt(),0);
        camera.reverse();
        camera.advance(100);
        assertFalse(camera.returning());
        assertEquals(0,camera.overheadAlpha());
    }
}
