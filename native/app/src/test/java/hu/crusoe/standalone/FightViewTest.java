package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.*;
import java.io.*;
import java.util.*;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The bow and the blow on the big button, over the map and for the 3D view. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FightViewTest {
    private static final int BIRD=51,JAGUAR=43,X=720-123,Y=1500-215;
    private GameActivity activity;
    private GameView view;
    private GameEngine game;

    private GameActivity launch(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu")
            .putBoolean("view3d",false).putBoolean("firstDayDone",true).remove("twoHandedControls").commit();
        return BarePhone.launch();
    }
    /** An open place without anything on it. */
    private void begin(){
        activity=launch();
        activity.start(false);
        view=activity.gameView;game=activity.engine;
        Arrays.fill(game.objects,(byte)0);
        game.x=26.5f;game.y=138.5f;game.hour=10;
        view.centerCamera();
        render(720,1500);
    }
    private int put(int x,int y,int item){game.objects[y*180+x]=(byte)(item+1);return y*180+x;}
    private Bitmap render(int width,int height){
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width,height);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
    private void tick(int count){for(int i=0;i<count;i++){view.lastFrame=System.nanoTime()-50_000_000;render(720,1500);}}
    private void screenshot(String name,Bitmap bitmap)throws IOException {
        File dir=new File(System.getProperty("crusoe.artifacts"));
        assertTrue(dir.isDirectory()||dir.mkdirs());
        try(OutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}
    }
    private void touch(int action,float x,float y){
        MotionEvent event=MotionEvent.obtain(1000,1000,action,x,y,0);
        view.onTouchEvent(event);
        event.recycle();
    }

    @Test public void aBirdIsShotByHoldingTheButtonAndSavedOnce()throws Exception {
        begin();
        int bird=put(29,137,BIRD);
        game.inventory[81]=1;game.inventory[45]=1;
        view.updateWorldActions();
        render(720,1500);
        // A short tap shoots nothing, and tells what to do.
        touch(MotionEvent.ACTION_DOWN,X,Y);
        assertTrue(game.combat.drawing);
        touch(MotionEvent.ACTION_UP,X,Y);
        assertFalse(game.combat.drawing);
        assertEquals(0,game.combat.shots);
        assertTrue(game.notice.contains("Tartsd nyomva"));
        assertEquals(1,game.inventory[45]);
        // Neither does a cancelled touch.
        touch(MotionEvent.ACTION_DOWN,X,Y);
        tick(10);
        touch(MotionEvent.ACTION_CANCEL,X,Y);
        assertFalse(game.combat.drawing);
        assertEquals(0,game.combat.shots);

        int shots=0;
        while(game.inventory[BIRD]==0&&shots<10){
            game.combat.reset();
            touch(MotionEvent.ACTION_DOWN,X,Y);
            assertTrue(game.combat.drawing);
            assertEquals(BIRD,game.objectAt(game.combat.target));
            tick(22);
            if(shots==0)screenshot("fight-bow",render(720,1500));
            touch(MotionEvent.ACTION_UP,X,Y);
            shots++;
            assertEquals(Combat.SHOTS-shots,game.combat.arrows());
            tick(12);
        }
        assertEquals(1,game.inventory[BIRD]);
        assertEquals(-1,game.findObject(BIRD));
        assertEquals(GameView.WORLD,view.screen);
        GameEngine saved=new GameEngine(activity.data);
        saved.load(activity.localBackup().primary());
        assertEquals(1,saved.inventory[BIRD]);
        assertEquals(Combat.SHOTS-shots,saved.combat.arrows());
        assertNotEquals(bird,-1);
    }

    @Test public void aBlowFallsWhenTheFingerComesDownAndOnlyOnce()throws Exception {
        begin();
        int jaguar=put(27,138,JAGUAR);
        view.updateWorldActions();
        assertTrue(view.worldActions.stream().noneMatch(action->action.tool()==GameView.STRIKE));
        game.inventory[GameEngine.MACHETE_ITEM]=1;
        view.updateWorldActions();
        assertEquals("Ütés",view.worldActions.get(ThumbControls.main(game,view.worldActions)).label());
        tick(12);
        assertTrue(game.windup(jaguar)>0);
        touch(MotionEvent.ACTION_DOWN,X,Y);
        assertEquals(1,game.combat.blows);
        assertEquals(0,game.windup(jaguar),.01);
        screenshot("fight-blow",render(720,1500));
        screenshot("fight-blow-wide",render(1560,720));
        render(720,1500);
        touch(MotionEvent.ACTION_UP,X,Y);
        assertEquals(1,game.combat.blows);
        assertEquals(100,game.health,.5);
    }

    @Test public void theViewDoesNotTurnUnderTheFingerThatHoldsTheBow(){
        begin();
        put(29,137,JAGUAR);
        game.inventory[81]=1;game.inventory[45]=1;
        view.updateWorldActions();
        render(720,1500);
        touch(MotionEvent.ACTION_DOWN,X,Y);
        assertTrue(game.combat.drawing);
        touch(MotionEvent.ACTION_MOVE,X-160,Y-40);
        tick(4);
        assertTrue(game.combat.drawing);
        assertTrue(game.combat.drawn>.1f);
        // A sheet or another screen puts the bow down.
        view.resetInput();
        assertFalse(game.combat.drawing);
        assertEquals(1,game.inventory[45]);
    }

    @Test public void theIslandShowsTheSameFight()throws Exception {
        begin();
        IslandFrame frame=new IslandFrame();
        JSONObject quiet=new JSONObject(frame.update(game,0,0,1,15));
        assertFalse(quiet.has("fight")||quiet.has("aim"));
        int jaguar=put(27,138,JAGUAR);
        game.inventory[81]=1;game.inventory[45]=1;game.inventory[GameEngine.MACHETE_ITEM]=1;
        for(int i=0;i<8;i++)game.update(.1f,0,0);
        JSONObject fight=new JSONObject(frame.update(game,33,0,1,15)).getJSONObject("fight");
        assertEquals(27,fight.getJSONArray("beasts").getJSONArray(0).getDouble(0),.01);
        assertTrue(fight.getJSONArray("beasts").getJSONArray(0).getDouble(3)>0);
        assertFalse(fight.has("draw")||fight.has("arrow")||fight.has("swing"));

        assertTrue(game.combat.draw(jaguar));
        game.combat.update(1);
        JSONObject drawn=new JSONObject(frame.update(game,66,0,1,15));
        assertEquals(Math.PI/2,drawn.getDouble("aim"),.01);
        assertEquals(1,drawn.getJSONObject("fight").getJSONArray("draw").getDouble(4),.01);
        assertTrue(game.combat.release(0,0));
        game.combat.update(.02f);
        JSONArray arrow=new JSONObject(frame.update(game,99,0,1,15)).getJSONObject("fight").getJSONArray("arrow");
        assertEquals(26,arrow.getDouble(0),.01);
        assertEquals(27,arrow.getDouble(2),.01);
        assertTrue(arrow.getDouble(4)<1);
        for(int i=0;i<10;i++)game.combat.update(.05f);

        assertTrue(game.combat.strike());
        fight=new JSONObject(frame.update(game,132,0,1,15)).getJSONObject("fight");
        assertEquals(GameEngine.MACHETE_ITEM,fight.getInt("weapon"));
        assertEquals(0,fight.getDouble("swing"),.01);
        assertTrue(fight.getJSONArray("beasts").getJSONArray(0).getDouble(5)<1);
    }

    @Test public void theIslandShowsWhoHasSeenHimAndWhoRuns()throws Exception {
        activity=launch();
        activity.start(false);
        view=activity.gameView;game=activity.engine;game.hour=10;
        // The goat of the western meadow (WaryChecks tries all of them).
        int goat=154*180+60;
        assertEquals(4,game.objectAt(goat));
        game.x=60.5f;game.y=157.5f;
        IslandFrame frame=new IslandFrame();
        assertFalse(new JSONObject(frame.update(game,0,0,1,15)).has("watch"));
        game.combat.scare(goat,1);
        game.update(.05f,0,0);
        JSONObject seen=new JSONObject(frame.update(game,33,0,1,15));
        JSONArray step=null,steps=seen.getJSONArray("glide");
        for(int i=0;i<steps.length();i++)if(steps.getJSONArray(i).getInt(1)==goat)step=steps.getJSONArray(i);
        assertNotNull(step);
        assertEquals(1,step.getDouble(2),.2);
        assertEquals("it runs",4,step.getInt(3)&4);
        // The new tile comes in the same frame.
        assertTrue(seen.has("objects"));
        JSONArray watch=seen.getJSONArray("watch").getJSONArray(0);
        assertEquals(step.getInt(0),watch.getInt(0));
        assertTrue(watch.getDouble(1)>.8);
        view.centerCamera();
        screenshot("wary-goat",render(720,1500));
    }
}
