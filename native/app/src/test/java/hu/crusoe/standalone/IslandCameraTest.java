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
