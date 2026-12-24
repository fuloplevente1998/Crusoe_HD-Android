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

    @Test public void sensitivityControlsBothTheDragAndActualFollowAtDifferentRefreshRates(){
        for(int hz:new int[]{30,60,120}){
            float previous=0;
            for(int percent:new int[]{50,100,200}){
                IslandCamera camera=settledCamera(6);
                camera.setSensitivity(percent);
                for(int frame=0;frame<hz;frame++)camera.follow(.05f,0,1f/hz);
                float turn=Math.abs(camera.yaw());
                assertTrue(turn>previous*1.8f);
                previous=turn;
                for(int frame=0;frame<9*hz;frame++)camera.follow(.05f,0,1f/hz);
                assertEquals(-Math.PI/2,camera.yaw(),.025);
                camera.setAutoFollow(false);
                camera.drag(0,100);
                assertEquals(-.006f*percent,camera.yaw(),.0001);
            }
        }
    }

    @Test public void followTurnsBehindMovementAndStaysStillOnceAligned(){
        // Facing north (heading 0), then walking east: the camera must end
        // behind the hero, heading -PI/2, without snapping.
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

    @Test public void shortWalkFinishesTurningAfterReleaseAtDifferentFrameRates(){
        for(int fps:new int[]{15,30,60,120}){
            IslandCamera camera=settledCamera(6);
            float dt=1f/fps;
            // Calm follow: smoothing plus the sustained-steering gate need
            // about half a second of walking before the turn starts, and
            // the quarter turn then finishes a few seconds after release.
            for(int i=0;i<fps*8;i++){
                float previous=camera.yaw();
                camera.follow(i<fps/2?2.8f*dt:0,0,dt);
                assertTrue(Math.abs(previous-camera.yaw())<=IslandCamera.MAX_FOLLOW_RATE*dt+.0001f);
                if(i==fps/2)assertTrue(camera.yaw()<0 && camera.yaw()>-.32f);
            }
            assertEquals(-Math.PI/2,camera.yaw(),.018);
        }
    }

    @Test public void smallSteeringNoiseAndOneSlowFrameCannotSwingTheView(){
        IslandCamera camera=settledCamera(6);
        for(int i=0;i<180;i++)camera.follow(i%2==0?.002f:-.002f,-.04f,1f/60);
        camera.follow(.25f,0,.1f);
        assertEquals(0,camera.yaw(),.001);
        // Sustained east steering: the calm gate delays the start, so
        // give it most of a second before expecting a clear turn.
        for(int i=0;i<48;i++)camera.follow(.04f,0,1f/60);
        float before=camera.yaw();
        assertTrue(before<-.1f);
        camera.follow(.25f,0,.1f);
        assertTrue(Math.abs(camera.yaw()-before)<.085f);
    }

    @Test public void continuousTurnsFollowBothCornersAndReversals(){
        IslandCamera camera=settledCamera(6);
        for(float[] leg:new float[][]{{0,-1},{1,0},{-1,0},{0,1},{1,1}}){
            // At 0.52 rad/s a half-turn needs over 6 s before easing.
            for(int i=0;i<480;i++)camera.follow(leg[0]*.03f,leg[1]*.03f,1f/60);
            double target=Math.atan2(-leg[0],-leg[1]);
            assertEquals(0,Math.IEEEremainder(camera.yaw()-target,2*Math.PI),.025);
        }
    }

    @Test public void noisyAboutFaceKeepsOneTurnDirection(){
        for(int fps:new int[]{30,60,120}){
            IslandCamera camera=settledCamera(6);
            float dt=1f/fps, total=0;
            // Three seconds: jerk-limited acceleration turns slower at
            // first, but the chosen side must never flip and progress
            // stays real (over a radian even at the calm rate).
            for(int i=0;i<fps*3;i++){
                float previous=camera.yaw();
                camera.follow((i%2==0?.04f:-.04f)*dt,2*dt,dt);
                float turn=(float)Math.IEEEremainder(camera.yaw()-previous,2*Math.PI);
                assertTrue(total*turn>=0);
                assertTrue(Math.abs(turn)<=IslandCamera.MAX_FOLLOW_RATE*dt+.0001f);
                total+=turn;
            }
            assertTrue(Math.abs(total)>1);
        }
    }

    @Test public void reversingWhileTurningBrakesInsteadOfFreezing(){
        IslandCamera camera=settledCamera(6);
        float dt=1f/60, speed=0;
        for(int i=0;i<50;i++){
            float before=camera.yaw();
            camera.follow(i<30?.04f:-.04f,0,dt);
            float next=(camera.yaw()-before)/dt;
            assertTrue(Math.abs(next-speed)<=2.4f*dt+.001f);
            speed=next;
        }
    }

    @Test public void manualOrbitDisableAndTeleportCancelPendingTurns(){
        for(int cause=0;cause<3;cause++){
            IslandCamera camera=settledCamera(6);
            // Longer lead-in: the jerk-limited start turns slower than before.
            for(int i=0;i<60;i++)camera.follow(.05f,0,.016f);
            assertTrue(camera.yaw()<-.1f);
            if(cause==0)camera.orbit(.7f);
            if(cause==1)camera.setAutoFollow(false);
            if(cause==2)camera.follow(2,0,.016f);
            float angle=camera.yaw();
            for(int i=0;i<360;i++)camera.follow(0,0,.016f);
            assertEquals(angle,camera.yaw(),0);
        }
    }

    @Test public void manualOrbitOverridesFollowForAFewSeconds(){
        IslandCamera camera=settledCamera(6);
        camera.orbit(.8f);
        for(int i=0;i<120;i++)camera.follow(.05f,0,.016f); // ~1.9 s east
        assertEquals("manual view is not dragged back",.8f,camera.yaw(),.0001);
        for(int i=0;i<900;i++)camera.follow(.05f,0,.016f); // hold expires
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

    // ---- Two-handed controls

    private static float chase(IslandCamera camera,float stickX,float stickY,float seconds){
        for(int i=0;i<seconds*60;i++){
            double yaw=camera.heading();
            float moveX=(float)(stickX*Math.cos(yaw)+stickY*Math.sin(yaw))*.046f,moveY=(float)(stickY*Math.cos(yaw)-stickX*Math.sin(yaw))*.046f;
            camera.chase(moveX,moveY,1f/60,stickX,stickY,true);
        }
        return camera.heading();
    }

    @Test public void aStickHeldAsideBendsTheWalkWhileForwardAndBackLeaveTheViewAlone(){
        assertEquals(0,chase(settledCamera(6),0,-1,3),.001);
        assertEquals(0,chase(settledCamera(6),0,1,3),.001);
        assertEquals(0,chase(settledCamera(6),.1f,-1,3),.001);
        float right=chase(settledCamera(6),1,0,1),left=chase(settledCamera(6),-1,0,1);
        assertEquals(-right,left,.001);
        // About a radian a second: lively, but no spinning.
        assertTrue(left>.6&&left<1.1);
        // It comes to rest when he stops.
        IslandCamera camera=settledCamera(6);
        chase(camera,-1,0,1);
        for(int i=0;i<60;i++)camera.chase(0,0,1f/60,0,0,false);
        float rest=camera.heading();
        for(int i=0;i<60;i++)camera.chase(0,0,1f/60,0,0,false);
        assertEquals(rest,camera.heading(),.0001);
    }

    @Test public void onARouteTheCameraSettlesBehindHimFromAnySide(){
        for(double course:new double[]{0,1,2.5,Math.PI,-2}){
            IslandCamera camera=settledCamera(6);
            for(int i=0;i<60*6;i++)camera.chase((float)-Math.sin(course)*.046f,(float)-Math.cos(course)*.046f,1f/60,0,0,false);
            assertEquals(0,Math.IEEEremainder(camera.heading()-course,2*Math.PI),.03);
        }
    }

    @Test public void aDragTurnsAndRaisesTheCameraAndTheFollowWaits(){
        IslandCamera camera=settledCamera(6);
        camera.setLift(IslandCamera.DEFAULT_LIFT);
        camera.look(100,0);
        assertEquals(-.6f,camera.yaw(),.001);
        camera.look(0,100);
        assertTrue(camera.lift()>IslandCamera.DEFAULT_LIFT+.15f);
        for(int i=0;i<20;i++)camera.look(0,200);
        assertEquals(1,camera.lift(),0);
        for(int i=0;i<20;i++)camera.look(0,-200);
        assertEquals(0,camera.lift(),0);
        float looked=camera.heading();
        assertEquals(looked,chase(camera,-1,0,IslandCamera.LOOK_HOLD_SECONDS-.1f),.0001);
        assertTrue(chase(camera,-1,0,1)>looked+.2f);
        // With the follow switched off only the finger turns it.
        camera.setAutoFollow(false);
        looked=camera.heading();
        assertEquals(looked,chase(camera,-1,0,3),.0001);
    }
}
