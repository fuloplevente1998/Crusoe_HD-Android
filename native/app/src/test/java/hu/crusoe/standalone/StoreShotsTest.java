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
 * Az áruházi képek játékállásai: öt 3D-s és három 2D-s jelenet, állóban és
 * fekvőben, magyarul és angolul. A 3D-s jelenethez a valódi kezelőfelület
 * átlátszó háttéren és a 3D nézetnek küldött állapot készül el. A háttért az
 * art/island/tools/shoot_store.cjs, a kész képet a scripts/store_pictures.py
 * adja. Csak CRUSOE_STORE_SHOTS=1 mellett fut.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class,qualifiers="w411dp-h731dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StoreShotsTest {
    private static final int[] HANDMADE={111,99,107,103};
    private static final float PI=(float)Math.PI;
    private interface Scene {void play()throws Exception;}
    private GameActivity activity;
    private GameEngine game;
    private String language;
    private boolean wide;

    @Before public void onlyOnRequest(){Assume.assumeNotNull(System.getenv("CRUSOE_STORE_SHOTS"));}

    private void each(Scene scene)throws Exception {
        for(String next:new String[]{"hu","en"})for(boolean lying:new boolean[]{false,true}){
            language=next;wide=lying;
            RuntimeEnvironment.setQualifiers(wide?"w731dp-h411dp-land-420dpi":"w411dp-h731dp-port-420dpi");
            RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language",next)
                .putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
            scene.play();
        }
    }
    private void begin(float x,float y,float hour,int day)throws Exception {
        activity=BarePhone.launch();
        activity.start(false);
        game=activity.engine;
        game.x=x+.5f;game.y=y+.5f;game.hour=hour;game.day=day;
        while(!game.weatherName().equals("Napsütés")&&game.day<day+40)game.day++;
        game.health=92;game.food=78;game.water=71;game.energy=84;
        for(int item:HANDMADE){game.inventory[item]=1;assertTrue(game.toggleClothing(item,()->{}));}
    }
    private void put(int x,int y,int item){game.objects[y*180+x]=(byte)(item+1);}
    private void tent(){
        put(10,147,GameEngine.TENT_ITEM);put(11,150,GameEngine.CAMPFIRE_ITEM);put(13,148,50);
    }

    /** Nothing within reach of the camera hides the picture. */
    private void sweep(int radius){
        for(int y=(int)game.y-radius;y<=game.y+radius;y++)for(int x=(int)game.x-radius;x<=game.x+radius;x++)
            if(x>=0&&y>=0&&x<180&&y<180)game.objects[y*180+x]=0;
    }

    private File file(String name){
        File dir=new File(System.getProperty("crusoe.artifacts"),"store/"+language);
        dir.mkdirs();
        return new File(dir,name.replace("*",wide?"fekvo":"allo"));
    }
    private void png(String name,Bitmap picture)throws IOException {
        try(FileOutputStream out=new FileOutputStream(file(name+".png"))){picture.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    private Bitmap draw(View view){
        int w=wide?1920:1080,h=wide?1080:1920;
        view.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        view.layout(0,0,w,h);
        Bitmap picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(picture));
        return picture;
    }
    /** turned: a kamera iránya radiánban, Crusoe arrafelé néz. */
    private void inside(String name,float turned,Runnable again)throws Exception {
        float yaw=turned;
        set(game,"spriteFacing",Math.floorMod(2-Math.round((yaw+PI)/(PI/4)),8));
        GameView view=activity.gameView;
        draw(view);
        view.toggleIsland();
        assertTrue(view.islandOpen());
        set(view.island,"rendered",true);
        Bitmap overlay=null;
        for(int i=0;i<6;i++){
            game.say("");
            if(again!=null)again.run();
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(100));
            set(view.island,"overheadAlpha",0);set(view.island,"shownYaw",yaw);
            view.lastFrame=System.nanoTime();
            overlay=draw(view);
        }
        png(name+"-*-hud",overlay);
        IslandFrame frame=new IslandFrame();
        frame.field=view.field.onScreen();
        if(frame.field!=null){
            // The minigame's own camera, once it has arrived.
            for(int i=0;i<30;i++){view.island.camera.advance(100);draw(view);}
            frame.look=yaw=view.field.look;
            frame.lift=view.island.camera.lift();frame.zoom=view.island.camera.zoom();frame.head=true;
        }else frame.lift=.35f;
        try(FileOutputStream out=new FileOutputStream(file(name+"-*.json")))
            {out.write(frame.update(game,1000,yaw,1,15).getBytes(StandardCharsets.UTF_8));}
    }
    private void above(String name)throws Exception {
        GameView view=activity.gameView;
        for(int i=0;i<14;i++){game.say("");view.lastFrame=System.nanoTime()-100_000_000L;draw(view);if(i<3&&view.screen==GameView.WORLD)view.centerCamera();}
        png(name+"-*",draw(view));
    }

    // ---- 3D

    @Test public void sea()throws Exception {
        each(()->{
            if(wide)begin(143,54,9,12);else begin(121,156,10,21);
            inside("1-sziget",wide?5.5f-PI:-PI,null);
        });
    }
    @Test public void night()throws Exception {
        each(()->{
            if(wide)begin(9,150,21,6);else begin(12,151,20.6f,8);
            tent();
            inside("2-ejszaka",wide?1.9f-PI:3.45f-PI,null);
        });
    }
    @Test public void water()throws Exception {
        each(()->{
            begin(8,146,17,18);
            int boat=144*180+11;
            game.x=12.5f;game.y=144.5f;
            game.objects[boat]=(byte)(GameEngine.RAFT_ITEM+1);
            game.useRaft(boat,()->{});
            assertTrue(game.afloat());
            set(game,"sailingRaft",true);
            game.x=121.5f;game.y=67.5f;
            inside("3-tutaj",-.4f-PI,null);
        });
    }
    @Test public void fishing()throws Exception {
        each(()->{
            begin(8,146,9,5);
            shore();sweep(4);
            game.inventory[HarvestGame.ROD]=1;game.inventory[90]=3;
            assertEquals("",game.startHarvest(HarvestGame.ROD,-1,5));
            activity.gameView.screen=GameView.HARVEST;
            HarvestGame g=game.harvest;
            while(g.phase!=HarvestGame.BITE)g.update(.05f);
            g.press();g.update(.1f);
            inside("4-horgaszat",0,()->{g.tension=.55f;g.reeled=.45f;});
        });
    }
    private void shore(){
        for(int y=140;y<160;y++)for(int x=5;x<60;x++)if(game.passable(x,y)){
            game.x=x+.5f;game.y=y+.5f;
            if(game.nearWater(5))return;
        }
        throw new AssertionError("Missing original shore");
    }
    @Test public void bow()throws Exception {
        each(()->{
            begin(26,138,10,9);
            java.util.Arrays.fill(game.objects,(byte)0);
            game.inventory[81]=1;game.inventory[45]=1;game.inventory[96]=1;
            put(29,137,43);
            int foe=137*180+29;
            inside("5-harc",-PI/2-(wide?.28f:.15f),()->{game.combat.draw(foe);game.combat.update(1.1f);game.health=92;});
        });
    }
    /** A weboldal külön képe. */
    @Test public void cave()throws Exception {
        each(()->{
            begin(30,75,11,12);
            inside("w-barlang",.12f,null);
        });
    }

    // ---- 2D

    @Test public void camp()throws Exception {
        each(()->{
            begin(26,137,10,8);
            put(24,134,GameEngine.TENT_ITEM);put(28,136,GameEngine.CAMPFIRE_ITEM);put(26,133,50);put(26,138,1);
            above("6-tabor");
        });
    }
    @Test public void crafting()throws Exception {
        each(()->{
            begin(12,151,9,8);tent();
            for(int item=0;item<98;item++)game.inventory[item]=Math.max(game.inventory[item],4);
            draw(activity.gameView);
            activity.gameView.centerCamera();
            game.say("");
            activity.crafting();
            for(int i=0;i<3;i++){game.say("");draw(activity.panels);}
            png("7-keszites-*",draw(activity.panels));
        });
    }
    @Test public void coconuts()throws Exception {
        each(()->{
            begin(12,146,10,4);
            int palm=-1;
            for(int t=140*180;t<165*180&&palm<0;t++)if(game.coconutPalm(t)&&game.passable(t%180-1,t/180)&&game.passable(t%180-2,t/180)&&t%180>8){
                palm=t;game.x=t%180-.8f;game.y=t/180+.5f;
            }
            game.inventory[3]=3;
            assertEquals("",game.startHarvest(HarvestGame.COCONUT,palm,5));
            activity.gameView.screen=GameView.HARVEST;
            HarvestGame g=game.harvest;
            g.nutHits[1]=1;g.nutAge[1]=3;g.nutHits[3]=2;g.nutFall[3]=1;g.total=1;g.attempts=3;
            g.press();g.drag(.25f,.62f);
            above("8-kokusz");
        });
    }

    private static void set(Object owner,String name,Object value)throws Exception {
        var field=owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner,value);
    }
}
