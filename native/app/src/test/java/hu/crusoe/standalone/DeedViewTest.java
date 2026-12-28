package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.io.*;
import java.time.Duration;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowSystemClock;

/** What his hands do is only seen: the game counts everything at once, and the movement tells the same story in both views. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DeedViewTest {
    private GameActivity activity;
    private GameEngine game;

    @Before public void begin(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu")
            .putBoolean("view3d",false).putBoolean("firstDayDone",true).remove("twoHandedControls").commit();
        activity=BarePhone.launch();
        activity.start(false);
        game=activity.engine;
        game.x=52.5f;game.y=110.5f;
        for(int dy=-3;dy<=3;dy++)for(int dx=-3;dx<=3;dx++)game.objects[(110+dy)*180+52+dx]=0;
        activity.gameView.centerCamera();
        render();
    }
    private Bitmap render(){
        View view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1500,View.MeasureSpec.EXACTLY));
        view.layout(0,0,720,1500);
        Bitmap bitmap=Bitmap.createBitmap(720,1500,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
    private static final int TILE=110*180+53;
    private void put(int item){game.objects[TILE]=(byte)(item+1);game.selected=TILE;}
    private static void wait(int millis){ShadowSystemClock.advanceBy(Duration.ofMillis(millis));}
    /** One row of a sheet: the middle of the picture at the given times. */
    private void row(Canvas sheet,int row,int... times){
        int at=0;
        // What the rows before put into the bag would still fly past him.
        if(row>8)activity.gameView.flights.forget();
        for(int i=0;i<times.length;i++){
            wait(times[i]-at);at=times[i];
            sheet.drawBitmap(render(),new Rect(220,600,500,860),new Rect(i*280,row*260,i*280+280,row*260+260),new Paint(Paint.FILTER_BITMAP_FLAG));
        }
    }

    @Test public void everyMovementCanBeSeenOnTheMap()throws Exception{
        Bitmap sheet=Bitmap.createBitmap(280*8,260*14,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(sheet);
        put(0);int had=game.inventory[0];
        game.interact(()->{});
        assertEquals("counted at once",had+1,game.inventory[0]);
        assertEquals(Deed.TAKE,game.deed.kind);assertEquals(TILE,game.deed.tile);
        row(canvas,0,20,200,320,450,600,750,1100);
        assertEquals("and over",Deed.NONE,game.deed.kind);
        game.inventory[5]=1;put(11);
        game.interact(()->{});assertEquals(Deed.CHOP,game.deed.kind);
        row(canvas,1,20,200,350,520,780,1900,2400);
        game.inventory[76]=1;put(6);
        game.interact(()->{});assertEquals(Deed.CUT,game.deed.kind);
        row(canvas,2,20,200,340,420,600,900,1300);
        game.inventory[24]=1;game.eat(24);assertEquals(Deed.EAT,game.deed.kind);
        row(canvas,3,20,200,400,600,900,1200,1700);
        game.inventory[game.data.items[1].attributes[1]]=1;game.inventory[1]=1;game.eat(1);assertEquals(Deed.DRINK,game.deed.kind);
        row(canvas,4,20,200,400,600,900,1200,1750);
        game.deed.begin(Deed.MAKE,5,-1,0);
        row(canvas,5,20,200,340,600,1400,1700,2300);
        game.inventory[78]=1;put(93);
        game.interact(()->{});assertEquals(Deed.SAW,game.deed.kind);
        row(canvas,6,20,200,340,440,900,1900,2400);
        game.inventory[92]=1;put(21);
        game.interact(()->{});assertEquals(Deed.BLAST,game.deed.kind);
        row(canvas,7,20,300,780,840,1000,1250,1500,1750);
        assertNotEquals("the rock is not simply gone",Deed.NONE,game.deed.kind);
        // On his way: held, so that the game does not take the step back.
        put(3);game.interact(()->{});
        activity.paused=true;game.deed.age(SystemClock.uptimeMillis(),true);activity.paused=true;game.walking=true;
        row(canvas,8,20,150,300,450);
        game.walking=false;activity.paused=false;
        // At the fire: it turns on the spit, then he takes it off.
        game.objects[TILE]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        game.deed.begin(Deed.COOK,Kitchen.cooked(30),TILE,0);
        row(canvas,9,20,300,900,1500,2200,2500,2900);
        // Standing about: the water flies off him, he trembles, he is out of breath.
        game.objects[TILE]=0;
        game.deed.begin(Deed.SHAKE,-1,-1,0);row(canvas,10,150,400,700,900,1100);
        game.deed.begin(Deed.SHIVER,-1,-1,0);row(canvas,11,150,400,900,1500,2100);
        game.deed.begin(Deed.PANT,-1,-1,0);row(canvas,12,150,600,1200,2000,2900);
        // What a storm leaves on the shore: each of its five kinds looks different.
        java.util.Set<Integer> looks=new java.util.HashSet<>();
        for(int kind=0;kind<Washed.LOOT.length;kind++){
            game.expansion.sea[Washed.AT]=TILE+1;game.expansion.sea[Washed.KIND]=kind;
            Bitmap picture=render();int look=0;
            for(int y=680;y<800;y+=2)for(int x=340;x<460;x+=2)look=look*31+picture.getPixel(x,y);
            looks.add(look);
            canvas.drawBitmap(picture,new Rect(220,600,500,860),new Rect(kind*280,13*260,kind*280+280,14*260),new Paint(Paint.FILTER_BITMAP_FLAG));
        }
        assertEquals(Washed.LOOT.length,looks.size());
        File dir=new File(System.getProperty("crusoe.artifacts"));
        assertTrue(dir.isDirectory()||dir.mkdirs());
        try(OutputStream out=new FileOutputStream(new File(dir,"deeds-2d.png"))){assertTrue(sheet.compress(Bitmap.CompressFormat.PNG,100,out));}
    }

    @Test public void thePanelHidesItAndTheFirstStepEndsIt(){
        Deed deed=game.deed;
        game.inventory[24]=2;game.eat(24);
        long now=SystemClock.uptimeMillis();
        assertTrue("it waits under a panel",deed.age(now+60000,false)<0);
        assertEquals(Deed.EAT,deed.kind);
        assertEquals(0,deed.age(now+61000,true),.001f);
        assertEquals(.5f,deed.age(now+61500,true),.001f);
        // Held, so that the game does not take the step back.
        activity.paused=true;game.walking=true;render();
        assertEquals("he eats as he walks",Deed.EAT,deed.kind);
        put(11);deed.begin(Deed.CHOP,11,TILE,5);render();
        assertEquals("work ends",Deed.NONE,deed.kind);
        put(3);deed.begin(Deed.TAKE,3,TILE,0);render();
        assertEquals("a stone is picked up without stopping",Deed.TAKE,deed.kind);
        game.walking=false;
    }

    @Test public void whatCouldNotBeSavedIsNotShown(){
        put(0);
        assertThrows(IOException.class,()->game.interact(()->{throw new IOException("full");}));
        assertEquals(Deed.NONE,game.deed.kind);
        game.inventory[24]=1;
        assertThrows(IOException.class,()->game.eatAndSave(24,()->{throw new IOException("full");}));
        assertEquals(Deed.NONE,game.deed.kind);
    }

    @Test public void theThreeDimensionalViewIsToldWhileItLasts(){
        IslandFrame frame=new IslandFrame();
        put(0);
        try{game.interact(()->{});}catch(IOException e){throw new AssertionError(e);}
        long now=SystemClock.uptimeMillis();
        assertFalse(frame.update(game,now,0,1,15).contains("\"deed\""));
        frame.open=true;
        String told="\"deed\":["+game.deed.count+","+Deed.TAKE+",0,"+TILE+",0]";
        assertTrue(frame.update(game,now+20,0,1,15).contains(told));
        assertTrue(frame.update(game,now+900,0,1,15).contains(told));
        assertFalse(frame.update(game,now+1200,0,1,15).contains("\"deed\""));
    }
}
