package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.*;
import java.io.*;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The coconuts, the rod and the net: one round button, played in the world itself. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FieldViewTest {
    private GameActivity activity;
    private GameView view;
    private GameEngine game;

    private GameActivity launch(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu")
            .putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        return BarePhone.launch();
    }
    private void begin(){
        activity=launch();
        activity.start(false);
        view=activity.gameView;game=activity.engine;
    }
    private void shore(int terrain){
        for(int y=1;y<179;y++)for(int x=1;x<179;x++)if(game.passable(x,y)){
            game.x=x+.5f;game.y=y+.5f;
            if(game.nearWater(terrain)){view.centerCamera();return;}
        }
        throw new AssertionError("Missing original shore");
    }
    private HarvestGame play(int tool){
        begin();
        int target=-1;
        if(tool==HarvestGame.COCONUT){game.inventory[3]=3;target=game.nearestPalm();}
        else if(tool==HarvestGame.ROD){shore(5);game.inventory[14]=1;game.inventory[90]=3;}
        else{shore(4);game.inventory[83]=1;game.inventory[26]=3;}
        assertEquals("",game.startHarvest(tool,target,42));
        view.screen=GameView.HARVEST;
        return game.harvest;
    }
    private Bitmap render(int width,int height){
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        view.layout(0,0,width,height);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
    /** `count` frames of .05 s on a 720 x 1500 screen. */
    private void tick(int count){for(int i=0;i<count;i++){view.lastFrame=System.nanoTime()-50_000_000;render(720,1500);}}
    private void screenshot(String name,Bitmap bitmap)throws IOException {
        File dir=new File(System.getProperty("crusoe.artifacts"));
        assertTrue(dir.isDirectory()||dir.mkdirs());
        try(OutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}
    }
    /** Pointers 0, 1, ... stand at the given places; `action` belongs to the last of them. */
    private void touch(int action,float... at){
        int count=at.length/2;
        var properties=new MotionEvent.PointerProperties[count];
        var places=new MotionEvent.PointerCoords[count];
        for(int i=0;i<count;i++){
            properties[i]=new MotionEvent.PointerProperties();properties[i].id=i;properties[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
            places[i]=new MotionEvent.PointerCoords();places[i].x=at[2*i];places[i].y=at[2*i+1];places[i].pressure=1;places[i].size=1;
        }
        if(count>1)action|=count-1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        MotionEvent event=MotionEvent.obtain(1000,1000,action,count,properties,places,0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
        view.onTouchEvent(event);
        event.recycle();
    }
    private void tap(float x,float y){touch(MotionEvent.ACTION_DOWN,x,y);touch(MotionEvent.ACTION_UP,x,y);}
    private float x(){return view.field.buttonX();}
    private float y(){return view.field.buttonY();}

    @Test public void theTimeAtTheRodIsWrittenInTheLanguageOfTheGame(){
        HarvestGame rod=play(HarvestGame.ROD);
        assertTrue(FieldView.seconds(rod).endsWith(" mp"));
        Texts.english=true;
        try{assertTrue(FieldView.seconds(rod).endsWith(" s"));}finally{Texts.english=false;}
    }
    private java.util.List<String> offered(){
        view.updateWorldActions();
        return view.worldActions.stream().map(GameView.WorldAction::label).toList();
    }
    @Test public void aPalmAndTheWaterAreInReachFromAFewStepsAway()throws Exception {
        begin();
        game.inventory[3]=2;game.inventory[14]=1;game.inventory[90]=2;
        int spot=-1;
        for(int tile=0;tile<180*180&&spot<0;tile++){
            if(!game.passable(tile%180,tile/180))continue;
            game.x=tile%180+.5f;game.y=tile/180+.5f;
            int palm=game.nearestPalm();
            if(palm>=0&&!game.near(palm,2.6f)&&!game.nearWater(5)&&Pool.water(game,5)>=0&&game.interactionTarget()<0)spot=tile;
        }
        assertTrue("a beach with a palm and the sea a few steps off",spot>=0);
        var offers=offered();
        assertTrue(""+offers,offers.contains("Kókusz")&&offers.stream().anyMatch(label->label.startsWith("Horgászat")));
        // Whatever lies at his feet comes first.
        game.objects[spot]=(byte)(3+1);
        offers=offered();
        assertEquals("Felvétel",offers.get(ThumbControls.main(game,view.worldActions)));
        assertTrue(offers.contains("Kókusz"));
        game.objects[spot]=0;
        view.updateWorldActions();
        activity.performWorldAction(view.worldActions.stream().filter(a->a.label().equals("Kókusz")).findFirst().orElseThrow());
        assertEquals(GameView.HARVEST,view.screen);
        tick(25);
        touch(MotionEvent.ACTION_DOWN,x(),y());
        touch(MotionEvent.ACTION_MOVE,x()+20,y()+70);
        screenshot("field-coconut-far",render(720,1500));
        touch(MotionEvent.ACTION_CANCEL,x()+20,y()+70);
        game.cancelHarvest();view.screen=GameView.WORLD;
        assertEquals("",game.startHarvest(HarvestGame.ROD,-1,5));
        assertTrue("the float lands on the water",game.waterTile((int)game.harvest.pool.x(),(int)game.harvest.pool.y()));
        view.screen=GameView.HARVEST;
        tick(40);
        screenshot("field-rod-far",render(720,1500));
    }

    @Test public void aStoneFliesWhenThePulledSlingIsLetGoAndNeverOtherwise()throws Exception {
        begin();
        game.inventory[3]=2;
        int palm=game.nearestPalm();
        assertTrue(palm>=0);
        activity.performWorldAction(new GameView.WorldAction(HarvestGame.COCONUT,palm,"Kókusz"));
        assertEquals(GameView.HARVEST,view.screen);
        assertEquals(1,game.inventory[3]);
        render(720,1500);
        HarvestGame throwing=game.harvest;
        // A tap without a pull, a cancelled touch and a lost window throw nothing.
        tap(x(),y());
        touch(MotionEvent.ACTION_DOWN,x(),y());
        touch(MotionEvent.ACTION_MOVE,x()+20,y()+70);
        assertTrue(throwing.aiming());
        touch(MotionEvent.ACTION_CANCEL,x()+20,y()+70);
        assertFalse(throwing.held);
        touch(MotionEvent.ACTION_UP,x()+20,y()+70);
        touch(MotionEvent.ACTION_DOWN,x(),y());
        touch(MotionEvent.ACTION_MOVE,x()+20,y()+70);
        activity.onPause();activity.onResume();
        assertFalse(throwing.held);
        touch(MotionEvent.ACTION_UP,x()+20,y()+70);
        assertEquals(0,throwing.attempts);
        // A press elsewhere is not a pull either, and a second finger does not disturb the first.
        tap(200,600);
        assertEquals(0,throwing.attempts);
        touch(MotionEvent.ACTION_DOWN,x(),y());
        touch(MotionEvent.ACTION_MOVE,x()+28,y()+70);
        touch(MotionEvent.ACTION_POINTER_DOWN,x()+28,y()+70,200,600);
        touch(MotionEvent.ACTION_POINTER_UP,x()+28,y()+70,200,600);
        assertTrue(throwing.aiming());
        assertEquals(.25f,throwing.dragX,.01);
        assertEquals(.625f,throwing.dragY,.01);
        screenshot("field-coconut",render(720,1500));
        screenshot("field-coconut-wide",render(1560,720));
        render(720,1500);
        // Turning the phone lets go of the sling without a throw.
        assertEquals(0,throwing.attempts);
        touch(MotionEvent.ACTION_CANCEL,x(),y());
        touch(MotionEvent.ACTION_DOWN,x(),y());
        touch(MotionEvent.ACTION_MOVE,x()+28,y()+70);
        touch(MotionEvent.ACTION_UP,x()+28,y()+70);
        assertTrue(throwing.flying);
        assertEquals(1,throwing.attempts);
        activity.onBackPressed();
        assertEquals(GameView.WORLD,view.screen);
        assertNull(game.harvest);
        assertEquals(1,game.inventory[3]);
    }

    @Test public void aFishIsHookedAtTheBitePulledInAndSavedExactlyOnce()throws Exception {
        HarvestGame rod=play(HarvestGame.ROD);
        int reward=rod.reward;
        assertEquals(2,game.inventory[90]);
        tick(25);
        assertEquals(HarvestGame.WAIT,rod.phase);
        assertEquals("Várd a kapást",view.field.plate(rod));
        tap(x(),y());
        assertFalse(rod.hooked);
        assertEquals("Még ne! Várj, amíg elmerül az úszó",view.field.plate(rod));
        for(int i=0;i<600&&rod.phase!=HarvestGame.BITE;i++)tick(1);
        assertEquals("Kapás! Nyomd meg a gombot",view.field.plate(rod));
        screenshot("field-bite",render(720,1500));
        touch(MotionEvent.ACTION_DOWN,x(),y());
        assertTrue(rod.hooked);
        // The line is held while it bears it, let go before it snaps.
        boolean held=true;
        for(int i=0;i<900&&!rod.finished;i++){
            boolean hold=rod.tension<(held?.7f:.45f);
            if(hold!=held)touch(hold?MotionEvent.ACTION_DOWN:MotionEvent.ACTION_UP,x(),y());
            held=hold;
            if(i==20)screenshot("field-reel",render(720,1500));
            // The finger is down when the fish is in.
            if(rod.reeled>.97f&&!held){touch(MotionEvent.ACTION_DOWN,x(),y());held=true;}
            tick(1);
        }
        assertTrue(rod.won);
        assertNull(game.harvest);
        assertEquals(1,game.inventory[reward]);
        GameEngine saved=new GameEngine(activity.data);
        saved.load(activity.localBackup().primary());
        assertEquals(1,saved.inventory[reward]);
        // The press that ended the game cannot close the card nobody has read yet.
        tick(3);
        if(held)touch(MotionEvent.ACTION_UP,x(),y());
        assertEquals(GameView.HARVEST,view.screen);
        RectF done=view.field.doneArea();
        touch(MotionEvent.ACTION_DOWN,done.centerX(),done.top-80);
        touch(MotionEvent.ACTION_UP,done.centerX(),done.centerY());
        assertEquals(GameView.HARVEST,view.screen);
        screenshot("field-caught",render(720,1500));
        tap(done.centerX(),done.centerY());
        assertEquals(GameView.WORLD,view.screen);
        assertEquals(1,game.inventory[reward]);
        assertEquals(2,game.inventory[90]);
        activity.start(true);
        assertEquals(1,activity.engine.inventory[reward]);
        assertEquals(2,activity.engine.inventory[90]);
    }

    @Test public void theNetFliesWhereTheFingerPointsAndPauseStopsTheFish()throws Exception {
        HarvestGame net=play(HarvestGame.NET);
        float x=game.x,y=game.y;
        tick(4);
        touch(MotionEvent.ACTION_DOWN,x(),y());
        float narrow=net.netR();
        touch(MotionEvent.ACTION_MOVE,x()+34,y()-56);
        tick(16);
        assertTrue(net.netR()>narrow);
        assertTrue(net.netU()>.2f&&net.netV()<-.4f);
        screenshot("field-net",render(720,1500));
        touch(MotionEvent.ACTION_UP,x()+34,y()-56);
        assertTrue(net.dropping);
        assertEquals(1,net.attempts);
        activity.paused=true;
        float time=net.elapsed;
        tick(3);
        assertEquals(time,net.elapsed,0);
        activity.paused=false;
        tick(3);
        assertTrue(net.elapsed>time);
        RectF back=view.field.backArea();
        tap(back.centerX(),back.centerY());
        assertEquals(GameView.WORLD,view.screen);
        assertNull(game.harvest);
        assertEquals(2,game.inventory[26]);
        assertEquals(x,game.x,0);
        assertEquals(y,game.y,0);
    }

    @Test public void everythingHasRoomOnTallShortAndWideScreens()throws Exception {
        for(int tool:new int[]{HarvestGame.COCONUT,HarvestGame.ROD,HarvestGame.NET}){
            HarvestGame shown=play(tool);
            int[][] sizes={{720,1500},{616,1280},{800,600},{1024,768},{1560,720}};
            for(int[] size:sizes){
                render(size[0],size[1]);
                RectF screen=new RectF(0,0,view.width(),view.height()),back=view.field.backArea();
                RectF button=new RectF(x()-FieldView.BUTTON,y()-FieldView.BUTTON,x()+FieldView.BUTTON,y()+FieldView.BUTTON+28);
                assertTrue(screen.contains(back)&&screen.contains(button));
                assertFalse(RectF.intersects(back,button));
            }
            // The scene goes on moving while nobody touches it.
            Bitmap before=render(720,1500);
            tick(6);
            Bitmap after=render(720,1500);
            assertFalse(before.sameAs(after));
            // The card carries the long words of a failure too.
            shown.finished=true;
            for(int[] size:sizes){
                Bitmap card=render(size[0],size[1]);
                RectF done=view.field.doneArea();
                assertTrue(new RectF(0,0,view.width(),view.height()).contains(done));
                if(size[0]==800)screenshot("field-failed-"+tool,card);
            }
            assertNull(game.harvest);
            assertEquals("PRÓBÁLD ÚJRA",FieldView.heading(shown,false));
            assertEquals("MENTÉSRE VÁR",FieldView.heading(shown,true));
            shown.won=true;
            assertEquals(tool==HarvestGame.COCONUT?"SIKERES KÓKUSZSZÜRET":"SIKERES FOGÁS",FieldView.heading(shown,false));
        }
    }

    @Test public void theIslandGetsTheSameMinigame()throws Exception {
        for(int tool:new int[]{HarvestGame.COCONUT,HarvestGame.ROD,HarvestGame.NET}){
            HarvestGame shown=play(tool);
            IslandFrame frame=new IslandFrame();
            assertFalse(new JSONObject(frame.update(game,0,0,1,15)).has("field"));
            frame.field=shown;frame.look=.5f;
            shown.press();
            if(tool==HarvestGame.COCONUT)shown.drag(.2f,.6f);
            shown.update(.1f);
            JSONObject json=new JSONObject(frame.update(game,33,0,1,15)),field=json.getJSONObject("field");
            assertEquals(tool,field.getInt("tool"));
            assertEquals(.5,field.getDouble("look"),.001);
            assertTrue(json.has("aim"));
            assertFalse(json.has("fight"));
            if(tool==HarvestGame.COCONUT){
                assertEquals(shown.nutHits.length,field.getJSONArray("nuts").length());
                assertEquals(shown.targetTile,field.getInt("palm"));
                assertEquals(.6,field.getJSONArray("pull").getDouble(3),.001);
                shown.release();shown.update(.1f);
                assertTrue(new JSONObject(frame.update(game,66,0,1,15)).getJSONObject("field").has("stone"));
            }else if(tool==HarvestGame.ROD){
                assertEquals(HarvestGame.CAST,field.getInt("phase"));
                // A tile centre is a whole number for the renderer.
                assertEquals(shown.pool.worldX(shown.bobU)-.5,field.getJSONArray("bob").getDouble(0),.01);
            }else{
                assertEquals(HarvestGame.SHOAL,field.getJSONArray("shoal").length());
                assertEquals(3,field.getJSONArray("net").length());
                shown.release();shown.update(.1f);
                assertEquals(6,new JSONObject(frame.update(game,66,0,1,15)).getJSONObject("field").getJSONArray("cast").length());
            }
        }
    }
}
