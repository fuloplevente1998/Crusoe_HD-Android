package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.*;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The whole screen in every mode: no bars, the world behind the camera hole, the controls clear of it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FullScreenTest {
    private static final int LONG=2340, SHORT=1080, HOLE=96;
    private GameActivity activity;
    private GameView view;

    @Before public void begin(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu")
            .putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        view=activity.gameView;
    }
    @After public void squareCornersForTheOtherTests(){BarePhone.plain();}
    /** A phone with a camera hole on its upper short edge, bars gone; `right` is lying down the other way round. */
    private Bitmap phone(String name,boolean wide,boolean right)throws Exception {
        android.graphics.Insets hole=android.graphics.Insets.of(wide&&!right?HOLE:0,wide?0:HOLE,wide&&right?HOLE:0,0);
        WindowInsets.Builder insets=new WindowInsets.Builder().setInsets(WindowInsets.Type.displayCutout(),hole);
        for(int corner=0;corner<4;corner++)insets.setRoundedCorner(corner,new RoundedCorner(corner,110,110,110));
        activity.panels.dispatchApplyWindowInsets(insets.build());
        int w=wide?LONG:SHORT,h=wide?SHORT:LONG;
        Bitmap picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        for(int i=0;i<2;i++){
            activity.panels.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
            activity.panels.layout(0,0,w,h);
            view.centerCamera();
            picture.eraseColor(0);
            activity.panels.draw(new Canvas(picture));
        }
        if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
            File dir=new File(System.getProperty("crusoe.artifacts"),"night");
            dir.mkdirs();
            try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){picture.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
        return picture;
    }

    @Test public void theBarsAreAskedToLeave(){
        Window window=activity.getWindow();
        assertEquals(WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS,window.getAttributes().layoutInDisplayCutoutMode);
        WindowInsetsController bars=window.getDecorView().getWindowInsetsController();
        assertEquals(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE,bars.getSystemBarsBehavior());
        // The file picker has shown them again.
        bars.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_DEFAULT);
        activity.onWindowFocusChanged(true);
        assertEquals(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE,bars.getSystemBarsBehavior());
    }

    @Test public void theWorldLiesBehindTheHoleAndTheControlsBesideIt()throws Exception {
        activity.start(false);
        activity.engine.say("");
        int ink=0xff102e2e;
        Bitmap standing=phone("teljes-allo",false,false);
        assertEquals(HOLE,view.getPaddingTop());
        for(int x=60;x<SHORT;x+=240)assertNotEquals("beach behind the hole at "+x,ink,standing.getPixel(x,HOLE/2));
        Bitmap lying=phone("teljes-fekvo",true,false);
        assertEquals("nothing is lost at the top",0,view.getPaddingTop());
        assertEquals(HOLE,view.getPaddingLeft());
        assertEquals("clear of the round corner",22,view.getPaddingRight());
        for(int y=300;y<SHORT-60;y+=200)assertNotEquals(ink,lying.getPixel(HOLE/2,y));
        phone("teljes-fekvo-jobb",true,true);
        assertEquals(HOLE,view.getPaddingRight());
    }

    @Test public void aPanelDarkensTheWholeWorld()throws Exception {
        activity.start(false);
        activity.engine.say("");
        Bitmap free=phone("teljes-szabad",false,false);
        activity.journal();
        Bitmap veiled=phone("teljes-naplo",false,false);
        for(int y:new int[]{HOLE/2,HOLE*2+300}){
            int before=free.getPixel(780,y),after=veiled.getPixel(780,y);
            assertTrue("as dark behind the hole as below it, at "+y,Color.green(after)<Color.green(before)-20);
        }
        activity.panels.top().cancel();
        activity.pauseMenu();
        Bitmap page=phone("teljes-piheno",false,false);
        int margin=page.getWidth()-3;
        // Its leather edge runs down both sides: the grain differs, the island must not show.
        for(int y:new int[]{HOLE/2,HOLE*2+300})for(int x:new int[]{3,margin}){
            int edge=page.getPixel(x,y);
            assertTrue("the pause page reaches under the cutout, at "+x+","+y,Color.red(edge)>Color.green(edge)&&Color.green(edge)>=Color.blue(edge));
        }
        activity.panels.top().cancel();
        activity.inventory();
        phone("teljes-tarisznya",true,false);
    }
}
