package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The card of the guided first day: where it lies, what a tap does, and that it comes only once. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FirstDayCardTest {
    private GameActivity activity;
    private GameView view;

    @Before public void begin(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").putBoolean("view3d",false).commit();
        activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        view=activity.gameView;
    }
    private void picture(String name,int w,int h)throws Exception {
        view.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        view.layout(0,0,w,h);
        for(int i=0;i<20;i++)activity.engine.update(.05f,0,0);
        view.centerCamera();
        Bitmap picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(picture));
        if(System.getenv("CRUSOE_STORE_SHOTS")==null)return;
        File dir=new File(System.getProperty("crusoe.artifacts"),"night");
        dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){picture.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    private void tap(float x,float y){
        long now=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent event=MotionEvent.obtain(now,now+30,action,x,y,0);
            view.dispatchTouchEvent(event);event.recycle();
        }
    }

    @Test public void theCardLeadsAndCanBeClosed()throws Exception {
        activity.start(false);
        GameEngine game=activity.engine;
        assertEquals(FirstDay.WALK,game.expansion.guide);
        picture("kartya-1",720,1280);
        assertFalse(view.guide.bounds.isEmpty());
        game.expansion.distanceHundredths=500;game.inventory[76]=1;game.inventory[8]=1;game.say("");
        for(int i=0;i<20;i++)game.update(.05f,0,0);
        picture("kartya-3",720,1280);
        assertEquals(FirstDay.TENT_PARTS,game.firstDay.shown().number());
        RectF card=new RectF(view.guide.bounds);
        assertTrue("left of the map and above the stick "+card,card.right<=345&&card.top>100&&card.bottom<420);
        // A tap on the card opens the map at the target, the cross asks and closes it for good.
        tap(card.left+90,card.centerY()+8);
        assertEquals(GameView.MAP,view.screen);
        view.screen=GameView.WORLD;
        picture("kartya-3b",720,1280);
        tap(card.right-20,card.top+18);
        assertTrue("the cross asks first",game.expansion.guide!=FirstDay.OFF);
        activity.engine.firstDay.skip();activity.firstDayDone();
        picture("kartya-nincs",720,1280);
        assertTrue(view.guide.bounds.isEmpty());
        activity.start(false);
        assertEquals("only once on a device",FirstDay.OFF,activity.engine.expansion.guide);
    }

    @Test public void lyingDownItStaysBetweenThePanelAndTheButtons()throws Exception {
        activity.start(false);
        activity.engine.expansion.distanceHundredths=500;activity.engine.inventory[76]=1;activity.engine.say("Próba.");
        picture("kartya-fekvo",1280,720);
        RectF card=view.guide.bounds;
        assertTrue("between "+card,card.left>=440&&card.width()>=280&&card.bottom<130);
        Texts.english=true;
        picture("kartya-angol",1280,720);
        assertTrue(card.bottom<130);
    }
}
