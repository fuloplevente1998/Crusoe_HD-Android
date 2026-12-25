package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.SeekBar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** Two fingers bring the camera nearer or take it farther, with either controls. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PinchZoomTest {
    private long clock=1000;
    private GameActivity activity;
    private GameView view;

    private void start(boolean twoHanded){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0);
        prefs.edit().putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).putBoolean("twoHandedControls",twoHanded).commit();
        activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1500,View.MeasureSpec.EXACTLY));
        view.layout(0,0,720,1500);
        draw();
    }
    private void draw(){view.draw(new Canvas(Bitmap.createBitmap(720,1500,Bitmap.Config.ARGB_8888)));}
    private IslandCamera open(){
        view.toggleIsland();
        IslandCamera camera=view.island.camera;
        while(!camera.settled())camera.advance(100);
        return camera;
    }
    /** `changed` is the place of the finger that lands or leaves; id,x,y of every finger that is down. */
    private void touch(int action,int changed,float... at){
        int count=at.length/3;
        MotionEvent.PointerProperties[] fingers=new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] places=new MotionEvent.PointerCoords[count];
        for(int i=0;i<count;i++){
            fingers[i]=new MotionEvent.PointerProperties();
            fingers[i].id=(int)at[i*3];
            places[i]=new MotionEvent.PointerCoords();
            places[i].x=at[i*3+1];places[i].y=at[i*3+2];
        }
        if(count>1&&action==MotionEvent.ACTION_DOWN)action=MotionEvent.ACTION_POINTER_DOWN;
        if(count>1&&action==MotionEvent.ACTION_UP)action=MotionEvent.ACTION_POINTER_UP;
        MotionEvent event=MotionEvent.obtain(clock,clock,action|changed<<MotionEvent.ACTION_POINTER_INDEX_SHIFT,count,fingers,places,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
        view.onTouchEvent(event);
        event.recycle();
    }
    private void down(int changed,float... at){touch(MotionEvent.ACTION_DOWN,changed,at);}
    private void move(float... at){touch(MotionEvent.ACTION_MOVE,0,at);}
    private void up(int changed,float... at){touch(MotionEvent.ACTION_UP,changed,at);}

    private void pinchFromUsual(){
        IslandCamera camera=open();
        assertEquals(1,camera.zoom(),0);
        float yaw=camera.heading();
        down(0, 0,400,600);
        clock+=300;
        down(1, 0,400,600, 1,600,600);
        move(0,300,600, 1,700,600);
        assertEquals("twice as far apart, twice as near",.5f,camera.zoom(),.001);
        move(0,100,600, 1,700,600);
        assertEquals(IslandCamera.NEAREST,camera.zoom(),0);
        move(0,450,600, 1,550,600);
        assertEquals(IslandCamera.FARTHEST,camera.zoom(),0);
        move(0,420,600, 1,580,600);
        assertEquals(1.25f,camera.zoom(),.001);
        up(1, 0,420,600, 1,580,600);
        // The other finger neither turns the camera nor taps.
        move(0,200,700);
        clock+=40;
        up(0, 0,200,700);
        assertEquals(yaw,camera.heading(),0);
        assertTrue(activity.engine.route.isEmpty());
        assertEquals(1.25f,activity.cameraSettings().zoom(),.001);
        assertTrue(view.joyPointer<0);
    }

    @Test public void twoFingersZoomWithTheTwoHandedControls(){
        start(true);
        pinchFromUsual();
        // It stays for the next time.
        view.closeIsland();
        assertEquals(1.25f,open().zoom(),.001);
    }

    @Test public void twoFingersZoomWithTheClassicControls(){
        start(false);
        pinchFromUsual();
        assertEquals("the height of the two-handed view is left alone",IslandCamera.DEFAULT_LIFT,activity.cameraSettings().lift(),0);
    }

    @Test public void walkingAndLookingRoundAreNoPinch(){
        start(true);
        IslandCamera camera=open();
        // One thumb on the stick, then the other turns the view.
        down(0, 0,112,1285);
        move(0,112,1220);
        assertEquals(0,view.joyPointer);
        clock+=30;
        down(1, 0,112,1220, 1,500,700);
        move(0,112,1220, 1,600,700);
        assertEquals(1,camera.zoom(),0);
        assertTrue(view.joyY<-.9f);
        // A third finger beside the second one zooms, and the walk goes on.
        clock+=300;
        down(2, 0,112,1220, 1,600,700, 2,400,700);
        float yaw=camera.heading();
        move(0,112,1220, 1,650,700, 2,350,700);
        assertEquals(2/3f,camera.zoom(),.001);
        assertEquals(yaw,camera.heading(),0);
        assertEquals(0,view.joyPointer);
        assertTrue(view.joyY<-.9f);
        up(2, 0,112,1220, 1,650,700, 2,350,700);
        up(1, 0,112,1220, 1,650,700);
        up(0, 0,112,1220);
        assertEquals(0,view.joyY,0);
    }

    @Test public void theCornerOfTheStickCountsOnlyWhenBothFingersLandTogether(){
        start(true);
        IslandCamera camera=open();
        down(0, 0,250,1080);
        assertEquals(0,view.joyPointer);
        clock+=60;
        down(1, 0,250,1080, 1,450,900);
        assertEquals("the stick lets go",-1,view.joyPointer);
        move(0,250,1080, 1,350,990);
        assertTrue(camera.zoom()>1.5f);
        up(1, 0,250,1080, 1,350,990);
        up(0, 0,250,1080);
        float zoom=camera.zoom();
        clock+=1000;
        down(0, 0,250,1080);
        clock+=400;
        down(1, 0,250,1080, 1,450,900);
        move(0,250,1080, 1,350,990);
        assertEquals(zoom,camera.zoom(),0);
        assertEquals(0,view.joyPointer);
    }

    @Test public void withoutTheThreeDViewNothingChanges(){
        start(true);
        down(0, 0,400,600);
        down(1, 0,400,600, 1,600,600);
        move(0,300,600, 1,700,600);
        up(1, 0,300,600, 1,700,600);
        up(0, 0,300,600);
        assertEquals(1,activity.cameraSettings().zoom(),0);
    }

    @Test public void theSliderSetsTheSameDistance(){
        start(true);
        IslandCamera camera=open();
        activity.cameraSettings().keepZoom(1.23f);
        activity.settings();
        SeekBar distance=activity.panels.top().findViewWithTag("camera-distance");
        assertEquals("opening the panel rounds nothing",1.23f,activity.cameraSettings().zoom(),0);
        distance.setProgress(distance.getMax());
        assertEquals(IslandCamera.FARTHEST,camera.zoom(),.001);
        distance.setProgress(0);
        assertEquals(IslandCamera.NEAREST,camera.zoom(),.001);
        assertEquals(IslandCamera.NEAREST,activity.cameraSettings().zoom(),.001);
    }

    @Test public void theRendererHearsAboutTheDistance(){
        start(true);
        IslandFrame frame=new IslandFrame();
        frame.zoom=1.5f;frame.head=true;
        String json=frame.update(activity.engine,0,0,1,15);
        assertTrue(json.contains("\"zoom\":1.5,\"head\":true"));
        IslandCamera camera=new IslandCamera(2);
        camera.setZoom(Float.NaN);
        assertEquals(1,camera.zoom(),0);
    }
}
