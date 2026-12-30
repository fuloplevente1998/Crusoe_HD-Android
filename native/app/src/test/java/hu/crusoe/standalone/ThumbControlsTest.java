package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import java.io.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The two-handed controls: stick, camera drag, the big action button and its arc. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ThumbControlsTest {
    private static final int ALLIGATOR=42;
    private long clock=1000;

    private GameActivity start(){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0);
        prefs.edit().putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).remove("twoHandedControls").commit();
        GameActivity activity=BarePhone.launch();
        activity.start(false);
        assertTrue(activity.twoHanded());
        GameEngine game=activity.engine;
        for(int tile=0;tile<game.objects.length;tile++){
            game.x=tile%180+.5f;game.y=tile/180+.5f;
            if(game.passable(tile%180,tile/180)&&game.buildingSites().length==8&&game.interactionTarget()<0&&!game.nearWater(5))break;
        }
        activity.gameView.centerCamera();
        render(activity,720,1500);
        return activity;
    }
    private Bitmap render(GameActivity activity,int width,int height){
        GameView view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width,height);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
    private void screenshot(String name,Bitmap bitmap)throws IOException {
        File folder=new File("build/screenshots");
        folder.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(folder,name+".png"))){bitmap.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    /** x0,y0,x1,y1,… of every finger that is down; the last one is the one that changed. */
    private void touch(GameActivity activity,int action,float... at){
        int count=at.length/2;
        MotionEvent.PointerProperties[] fingers=new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] places=new MotionEvent.PointerCoords[count];
        for(int i=0;i<count;i++){
            fingers[i]=new MotionEvent.PointerProperties();
            fingers[i].id=i;
            places[i]=new MotionEvent.PointerCoords();
            places[i].x=at[i*2];places[i].y=at[i*2+1];
        }
        if(count>1&&action!=MotionEvent.ACTION_MOVE)
            action=(action==MotionEvent.ACTION_DOWN?MotionEvent.ACTION_POINTER_DOWN:MotionEvent.ACTION_POINTER_UP)|(count-1)<<MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        MotionEvent event=MotionEvent.obtain(clock,clock,action,count,fingers,places,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
        activity.gameView.onTouchEvent(event);
        event.recycle();
    }
    private void tap(GameActivity activity,float x,float y){
        touch(activity,MotionEvent.ACTION_DOWN,x,y);
        clock+=60;
        touch(activity,MotionEvent.ACTION_UP,x,y);
        clock+=400;
    }
    private static int beside(GameEngine game,int dx,int dy){return ((int)game.y+dy)*180+(int)game.x+dx;}
    // Middle of the big button on a 720 x 1500 picture (scale 1).
    private static final float MAIN_X=720-123, MAIN_Y=1500-215;

    @Test public void theBigButtonTakesTheNearestThingAndAnAnimalThatAttacksComesFirst()throws Exception {
        GameActivity activity=start();
        GameEngine game=activity.engine;
        int item=26;
        // Something that can be picked up with bare hands.
        while(activity.data.items[item].attributes[0]>0
            ||!"Felvétel".equals(CampActions.label(game,put(game,beside(game,1,0),item),activity.data.items[item].attributes[2])))item++;
        List<GameView.WorldAction> actions=activity.gameView.worldActions;
        activity.gameView.updateWorldActions();
        assertEquals("Felvétel",actions.get(ThumbControls.main(game,actions)).label());
        int target=beside(game,1,0),bag=game.inventory[item];
        screenshot("thumb-pickup",render(activity,720,1500));
        // The stick stays under the left thumb while the right one picks something up.
        touch(activity,MotionEvent.ACTION_DOWN,112,1500-215-60);
        assertTrue(activity.gameView.joyY<-.9f);
        touch(activity,MotionEvent.ACTION_DOWN,112,1500-215-60,MAIN_X,MAIN_Y);
        touch(activity,MotionEvent.ACTION_UP,112,1500-215-60,MAIN_X,MAIN_Y);
        assertTrue(game.inventory[item]>bag);
        assertEquals(-1,game.objectAt(target));
        assertTrue(activity.gameView.joyY<-.9f);
        touch(activity,MotionEvent.ACTION_UP,112,1500-215-60);
        assertEquals(0,activity.gameView.joyY,0);

        // An alligator next to him outranks the thing at his feet once he has a bow, a harmless animal never does.
        int harmless=0;
        while(activity.data.items[harmless].attributes[2]!=81||GameEngine.animalThreat(harmless)!=null)harmless++;
        for(int animal:new int[]{ALLIGATOR,harmless}){
            // The one before may have walked on while the pictures were taken.
            for(int tile=0;tile<game.objects.length;tile++)if(game.huntable(tile)&&game.combat.distance(tile)<9)game.objects[tile]=0;
            put(game,target,item);
            put(game,beside(game,0,1),animal);
            activity.gameView.updateWorldActions();
            List<String> labels=new ArrayList<>();
            for(GameView.WorldAction action:actions)labels.add(action.label());
            assertTrue(labels.toString(),labels.contains("Vadászat")&&labels.contains("Felvétel"));
            if(animal==ALLIGATOR){
                assertFalse(game.combat.armed());
                assertTrue(game.combat.inReach()<0);
                assertEquals("Felvétel",actions.get(ThumbControls.main(game,actions)).label());
                Arrays.fill(game.inventory,1);
                game.energy=100;
                assertTrue(game.combat.armed());
                assertEquals(beside(game,0,1),game.combat.inReach());
                activity.gameView.updateWorldActions();
            }
            assertEquals(animal==ALLIGATOR?"Ütés":"Felvétel",actions.get(ThumbControls.main(game,actions)).label());
            if(animal==ALLIGATOR){
                screenshot("thumb-attack",render(activity,720,1500));
                screenshot("thumb-attack-wide",render(activity,1560,720));
                render(activity,720,1500);
            }
        }
    }
    private static int put(GameEngine game,int tile,int item){game.objects[tile]=(byte)(item+1);return tile;}

    @Test public void theTentIsNeverPackedByTheBigButton(){
        GameActivity activity=start();
        List<GameView.WorldAction> actions=List.of(new GameView.WorldAction(GameView.PACK_TENT,5,"Sátor bontása"));
        assertEquals(-1,ThumbControls.main(activity.engine,actions));
    }

    @Test public void theStickSettlesUnderTheThumbAndAQuickTapThereStillWalks(){
        GameActivity activity=start();
        GameView view=activity.gameView;
        touch(activity,MotionEvent.ACTION_DOWN,200,1050);
        assertEquals(0,view.joyX,0);
        touch(activity,MotionEvent.ACTION_MOVE,260,1050);
        assertEquals(1,view.joyX,.05f);
        assertEquals(0,view.joyY,.05f);
        touch(activity,MotionEvent.ACTION_UP,260,1050);
        assertEquals(0,view.joyX,0);
        assertTrue(activity.engine.route.isEmpty());
        // Two tiles to the left and below him: the same tap as anywhere else on the ground.
        GameEngine game=activity.engine;
        float x=360-48,y=1500*.49f+3*48;
        tap(activity,Math.min(x,250),Math.max(y,940));
        assertEquals(0,view.joyX,0);
        assertEquals(-1,view.joyPointer);
    }

    @Test public void theStickStaysPutAndALiftAlwaysEndsTheWalk(){
        GameActivity activity=start();
        GameView view=activity.gameView;
        touch(activity,MotionEvent.ACTION_DOWN,140,1360);
        touch(activity,MotionEvent.ACTION_MOVE,540,1360);
        assertEquals(1,view.joyX,.01f);
        // A short way back is still the same way: the middle of the stick did not come along.
        touch(activity,MotionEvent.ACTION_MOVE,390,1360);
        assertEquals(1,view.joyX,.01f);
        // A lift that a panel swallows stops him all the same.
        activity.paused=true;
        touch(activity,MotionEvent.ACTION_UP,390,1360);
        assertEquals(-1,view.joyPointer);
        assertEquals(0,view.joyX,0);
    }

    @Test public void atTheEndOfTheStickHeRunsAndTheArrowShowsIt()throws Exception {
        GameActivity activity=start();
        GameEngine game=activity.engine;
        GameView view=activity.gameView;
        float x=140,y=1360,homeX=game.x,homeY=game.y;
        touch(activity,MotionEvent.ACTION_DOWN,x,y);
        Bitmap[] seen=new Bitmap[2];
        for(int hard=0;hard<2;hard++){
            clock+=60;
            game.x=homeX;game.y=homeY;
            // A finger's way of 40 is half the stick, far outside is its end.
            touch(activity,MotionEvent.ACTION_MOVE,x+(hard==0?28:160),y);
            for(int i=0;i<4;i++)game.update(.05f,view.joyX,view.joyY);
            assertEquals("run "+hard,hard==1,game.running());
            view.centerCamera();
            // The arrow shows the way he really went from one picture to the next.
            render(activity,720,1500);
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(50));
            float before=game.x;
            seen[hard]=render(activity,720,1500);
            assertTrue("he got on "+hard,game.x>before);
            screenshot(hard==0?"stick-walk":"stick-run",seen[hard]);
        }
        touch(activity,MotionEvent.ACTION_UP,x+160,y);
        game.update(.05f,view.joyX,view.joyY);
        assertFalse(game.running());
    }

    @Test public void aDragOutsideTheStickTurnsTheCameraAndDoesNotTap(){
        GameActivity activity=start();
        GameView view=activity.gameView;
        tap(activity,580,60);
        assertTrue(view.islandOpen());
        IslandCamera camera=view.island.camera;
        assertEquals(IslandCamera.DEFAULT_LIFT,camera.lift(),.001);
        while(!camera.settled())camera.advance(100);
        float yaw=camera.heading();
        touch(activity,MotionEvent.ACTION_DOWN,500,700);
        touch(activity,MotionEvent.ACTION_MOVE,508,700);
        assertEquals(0,Math.IEEEremainder(camera.heading()-yaw,2*Math.PI),.0001);
        touch(activity,MotionEvent.ACTION_MOVE,520,700);
        // It begins without a jump.
        assertEquals(0,Math.IEEEremainder(camera.heading()-yaw,2*Math.PI),.0001);
        touch(activity,MotionEvent.ACTION_MOVE,570,760);
        assertEquals(-.3,Math.IEEEremainder(camera.heading()-yaw,2*Math.PI),.001);
        assertTrue(camera.lift()>IslandCamera.DEFAULT_LIFT+.1f);
        touch(activity,MotionEvent.ACTION_UP,570,760);
        assertTrue(activity.engine.route.isEmpty());
        assertEquals(camera.lift(),activity.cameraSettings().lift(),.001);
        // Back to the classic controls: the high view, and the old place of the tabs.
        activity.settings();
        View page=activity.panels.top();
        android.widget.Button classic=button(page,"Klasszikus");
        assertFalse(classic.isSelected());
        classic.performClick();
        assertTrue(classic.isSelected());
        assertFalse(activity.twoHanded());
        assertEquals(1,camera.lift(),0);
        button(page,"Kétkezes").performClick();
        assertTrue(camera.lift()<1);
    }
    private static android.widget.Button button(View view,String text){
        if(view instanceof android.widget.Button b&&text.equals(b.getText().toString()))return b;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            android.widget.Button found=button(group.getChildAt(i),text);
            if(found!=null)return found;
        }
        return null;
    }
}
