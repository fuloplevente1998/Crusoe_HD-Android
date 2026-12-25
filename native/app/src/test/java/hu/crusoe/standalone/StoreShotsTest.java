package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.View;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/**
 * Az áruházi képek játékállásai: a valódi kezelőfelület átlátszó háttéren és
 * a 3D nézetnek küldött állapot. A képet art/island/tools/shoot_store.cjs
 * rakja össze. Csak CRUSOE_STORE_SHOTS=1 mellett fut.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StoreShotsTest {
    private static final int[] HANDMADE={111,99,107,103};
    private GameActivity activity;
    private GameEngine game;

    @Before public void onlyOnRequest(){Assume.assumeNotNull(System.getenv("CRUSOE_STORE_SHOTS"));}

    private void begin(float x,float y,float hour,int day)throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        game=activity.engine;
        game.x=x+.5f;game.y=y+.5f;game.hour=hour;game.day=day;
        while(!game.weatherName().equals("Napsütés")&&game.day<day+40)game.day++;
        game.health=92;game.food=78;game.water=71;game.energy=84;
        for(int item:HANDMADE){game.inventory[item]=1;assertTrue(game.toggleClothing(item,()->{}));}
    }
    private void put(int x,int y,int item){game.objects[y*180+x]=(byte)(item+1);}

    /** facing: a nyolc nézési irány egyike, yaw: a kamera iránya radiánban. */
    private void save(String name,boolean wide,int facing,float yaw,float lift)throws Exception {
        set(game,"spriteFacing",facing);
        game.say("");
        GameView view=activity.gameView;
        int w=wide?1280:720,h=wide?720:1280;
        view.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        view.layout(0,0,w,h);
        view.draw(new Canvas(Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)));
        view.toggleIsland();
        assertTrue(view.islandOpen());
        set(view.island,"rendered",true);
        Bitmap overlay=Bitmap.createBitmap(w*3/2,h*3/2,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(overlay);
        canvas.scale(1.5f,1.5f);
        view.drawHUD(canvas,0);
        IslandFrame frame=new IslandFrame();
        frame.lift=lift;
        File dir=new File(System.getProperty("crusoe.artifacts"),"store");
        dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+"-hud.png")))
            {overlay.compress(Bitmap.CompressFormat.PNG,100,out);}
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".json")))
            {out.write(frame.update(game,1000,yaw,1,15).getBytes(StandardCharsets.UTF_8));}
        view.closeIsland();
    }

    @Test public void night()throws Exception {
        begin(9,150,21,6);
        put(10,147,GameEngine.TENT_ITEM);put(11,150,GameEngine.CAMPFIRE_ITEM);put(13,148,50);
        save("1-ejszaka",true,facing(1.9f),1.9f-(float)Math.PI,.35f);
    }
    @Test public void sand()throws Exception {
        begin(26,135,10,3);
        put(25,136,1);put(28,137,41);
        save("2-homok",true,facing(.8f),.8f-(float)Math.PI,.35f);
    }
    @Test public void hillside()throws Exception {
        begin(143,54,9,12);
        save("3-domboldal",true,facing(5.5f),5.5f-(float)Math.PI,.35f);
    }
    @Test public void water()throws Exception {
        begin(8,146,17,18);
        int boat=144*180+11;
        game.x=12.5f;game.y=144.5f;
        game.objects[boat]=(byte)(GameEngine.RAFT_ITEM+1);
        game.useRaft(boat,()->{});
        assertTrue(game.afloat());
        set(game,"sailingRaft",true);
        game.x=121.5f;game.y=67.5f;
        save("4-viz",false,facing(-.4f),-.4f-(float)Math.PI,.35f);
    }
    @Test public void rocks()throws Exception {
        begin(121,156,10,21);
        save("5-hegyoldal",false,facing(0),-(float)Math.PI,.35f);
    }
    @Test public void camp()throws Exception {
        begin(12,151,20.6f,8);
        put(10,147,GameEngine.TENT_ITEM);put(11,150,GameEngine.CAMPFIRE_ITEM);put(13,148,50);
        save("6-tabor",false,facing(3.45f),3.45f-(float)Math.PI,.35f);
    }

    /** A README felülnézeti képe. */
    @Test public void fromAbove()throws Exception {
        begin(26,137,10,8);
        put(24,134,GameEngine.TENT_ITEM);put(28,136,GameEngine.CAMPFIRE_ITEM);put(26,133,50);put(26,138,1);
        game.say("");
        GameView view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1280,View.MeasureSpec.EXACTLY));
        view.layout(0,0,720,1280);
        view.centerCamera();
        Bitmap picture=Bitmap.createBitmap(720,1280,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(picture));
        File dir=new File(System.getProperty("crusoe.artifacts"),"store");
        dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,"readme-2d.png")))
            {picture.compress(Bitmap.CompressFormat.PNG,100,out);}
    }

    private static void set(Object owner,String name,Object value)throws Exception {
        var field=owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner,value);
    }
    /** A kamera irányához legközelebbi nyolcad (IslandFrame: face=(2-facing)*45°). */
    private static int facing(float look){return Math.floorMod(2-Math.round(look/(float)(Math.PI/4)),8);}
}
