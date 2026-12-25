package hu.crusoe.standalone;

import org.junit.Test;
import static org.junit.Assert.*;

public class IslandCameraTest {
    @Test public void travelStartsOverheadAndArrivesBehindEveryFacing(){
        for(int facing=0;facing<8;facing++){
            IslandCamera camera=new IslandCamera(facing);
            assertEquals(255,camera.overheadAlpha());
            assertEquals(0,camera.yaw(),.001);
            for(int i=0;i<IslandCamera.DURATION_MS/100;i++){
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
            for(int i=0;i<IslandCamera.DURATION_MS/100;i++)camera.advance(100);
            assertTrue(camera.finished());
            assertEquals(255,camera.overheadAlpha());
            assertEquals(0,camera.yaw(),.001);
        }
    }

    private static IslandCamera settledCamera(int facing){
        IslandCamera camera=new IslandCamera(facing);
        for(int i=0;i<IslandCamera.DURATION_MS/100;i++)camera.advance(100);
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

    /** Walks with the stick held still, and returns how far his course strayed. */
    private static double walk(IslandCamera camera,Course course,float stickX,float stickY,float seconds){
        double first=Double.NaN,strayed=0;
        for(int i=0;i<seconds*60;i++){
            double view=course.view(true,stickX,stickY,camera.heading());
            float moveX=(float)(stickX*Math.cos(view)+stickY*Math.sin(view))*.046f,moveY=(float)(stickY*Math.cos(view)-stickX*Math.sin(view))*.046f;
            double way=Math.atan2(-moveX,-moveY);
            if(Double.isNaN(first))first=way;
            strayed=Math.max(strayed,Math.abs(Math.IEEEremainder(way-first,2*Math.PI)));
            camera.chase(moveX,moveY,1f/60,true);
        }
        return strayed;
    }
    private static float chase(IslandCamera camera,float stickX,float stickY,float seconds){
        walk(camera,new Course(),stickX,stickY,seconds);
        return camera.heading();
    }

    @Test public void theCameraSwingsBehindAStickHeldAsideAndLeavesForwardAndBackAlone(){
        assertEquals(0,chase(settledCamera(6),0,-1,3),.001);
        assertEquals(0,Math.abs(chase(settledCamera(6),0,1,3)),.001);
        assertEquals(0,chase(settledCamera(6),.1f,-1,3),.001);
        // A sidestep leaves the view alone, a longer walk aside turns it unhurriedly.
        assertEquals(0,chase(settledCamera(6),-1,0,.5f),0);
        float left=chase(settledCamera(6),-1,0,1.6f);
        assertEquals(-chase(settledCamera(6),1,0,1.6f),left,.001);
        assertTrue(left>.4&&left<.9);
        // It comes to rest right behind him.
        assertEquals(Math.PI/2,chase(settledCamera(6),-1,0,8),.03);
    }

    @Test public void turningTheCameraNeverTurnsHisCourse(){
        // The view swings behind him while the stick stays put.
        for(float[] stick:new float[][]{{1,0},{-1,0},{.7f,-.7f},{-.6f,.5f},{0,1}})
            assertEquals(0,walk(settledCamera(6),new Course(),stick[0],stick[1],6),.0001);
        // The other finger drags the view right round.
        IslandCamera camera=settledCamera(6);
        Course course=new Course();
        float before=course.view(true,0,-1,camera.heading());
        for(int i=0;i<10;i++){
            camera.look(60,0);
            assertEquals(before,course.view(true,.08f,-.95f,camera.heading()),0);
        }
        assertTrue(Math.abs(camera.heading())>.5);
        // A new direction of the thumb, or a new touch, goes by the picture he sees.
        assertEquals(camera.heading(),course.view(true,1,0,camera.heading()),0);
        course.view(true,0,-1,0);
        course.view(false,0,0,0);
        assertEquals(camera.heading(),course.view(true,0,-1,camera.heading()),0);
    }

    @Test public void onARouteTheCameraSettlesBehindHimFromAnySide(){
        for(double course:new double[]{0,1,2.5,Math.PI,-2}){
            IslandCamera camera=settledCamera(6);
            for(int i=0;i<60*6;i++)camera.chase((float)-Math.sin(course)*.046f,(float)-Math.cos(course)*.046f,1f/60,false);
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
        assertTrue(chase(camera,-1,0,2)>looked+.2f);
        // With the follow switched off only the finger turns it.
        camera.setAutoFollow(false);
        looked=camera.heading();
        assertEquals(looked,chase(camera,-1,0,3),.0001);
    }

    private static IslandCamera open(){
        IslandCamera camera=new IslandCamera(2);
        while(!camera.settled())camera.advance(100);
        return camera;
    }
    private static double between(double a,double b){return Math.abs(Math.IEEEremainder(a-b,2*Math.PI));}

    @Test public void aMinigameBorrowsTheCameraAndGivesItBack(){
        IslandCamera camera=open();
        camera.orbit(1);camera.setLift(.4f);camera.setZoom(1.5f);
        // It comes there without a jump, the shorter way round.
        for(int i=0;i<12;i++){
            float before=camera.yaw();
            camera.field(-2.5f,.1f,.8f);camera.advance(100);
            assertTrue(between(before,camera.yaw())<.8);
        }
        assertEquals(0,between(-2.5,camera.yaw()),.001);
        assertEquals(.1f,camera.lift(),.001);assertEquals(.8f,camera.zoom(),.001);
        camera.leaveField();camera.leaveField();
        for(int i=0;i<12;i++)camera.advance(100);
        // His own height and distance again, still looking the same way.
        assertEquals(0,between(-2.5,camera.yaw()),.001);
        assertEquals(.4f,camera.lift(),.001);assertEquals(1.5f,camera.zoom(),.001);
    }

    @Test public void theBowTurnsTheViewOnlyAsFarAsNeeded(){
        IslandCamera camera=open();
        camera.orbit(0);
        // Ahead of him is (0,-1): already in sight.
        camera.watch(.1f,-3,.3f,.05f);
        assertEquals(0,camera.yaw(),0);
        for(int i=0;i<80;i++){
            float before=camera.yaw();
            camera.watch(3,0,.3f,.05f);
            assertTrue(between(before,camera.yaw())<.5);
        }
        assertEquals(.3,between(Math.atan2(-3,0),camera.yaw()),.01);
        float still=camera.yaw();
        camera.watch(0,0,.3f,.05f);camera.watch(3,0,.3f,Float.NaN);
        assertEquals(still,camera.yaw(),0);
    }
}
