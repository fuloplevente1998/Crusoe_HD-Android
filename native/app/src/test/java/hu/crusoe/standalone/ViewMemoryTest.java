package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Looper;
import android.view.View;
import android.webkit.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowWebView;

/** The game opens in the view it was left in, and the 3D world stays behind the map. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ViewMemoryTest {
    @Before public void hungarian(){
        SharedPreferences prefs=RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0);
        prefs.edit().putString("language","hu").putBoolean("view3d",false).commit();
    }
    private static GameActivity create(){return Robolectric.buildActivity(GameActivity.class).setup().get();}
    private static Bitmap draw(GameActivity activity){
        GameView view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1500,View.MeasureSpec.EXACTLY));
        view.layout(0,0,720,1500);
        Bitmap picture=Bitmap.createBitmap(720,1500,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(picture));
        return picture;
    }
    private static WebView page(GameActivity activity){
        for(int i=0;i<activity.panels.getChildCount();i++)if(activity.panels.getChildAt(i) instanceof WebView web)return web;
        return null;
    }
    private static void answer(WebView web,String value){
        ShadowWebView shadow=Shadows.shadowOf(web);
        shadow.getLastEvaluatedJavascriptCallback().onReceiveValue(value);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
    /** The page has loaded and has shown its first picture. */
    private static void show(GameActivity activity){
        WebView web=page(activity);
        Shadows.shadowOf(web).getWebViewClient().onPageFinished(web,"");
        answer(web,"1");
        draw(activity);
        answer(web,"true");
    }

    @Test public void theViewComesBackAfterLeavingTheGame(){
        GameActivity first=create();
        first.start(false);
        assertFalse("2D until he chooses",first.gameView.islandOpen());
        first.gameView.toggleIsland();
        first.returnToTitle();
        assertFalse(first.gameView.islandOpen());

        GameActivity second=create();
        assertFalse("the title screen needs no island",second.gameView.islandOpen());
        second.start(true);
        assertTrue(second.gameView.islandOpen());
        assertTrue("already behind him",second.gameView.island.camera.settled());
        show(second);
        assertEquals(0,second.gameView.island.overheadAlpha());
        // Back to 2D: that is remembered as soon as the camera leaves.
        second.gameView.toggleIsland();
        assertTrue(second.gameView.island.camera.returning());
        GameActivity third=create();
        third.start(true);
        assertFalse(third.gameView.islandOpen());
    }

    @Test public void theFirstAdventureStartsInThreeD(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().remove("view3d").commit();
        GameActivity activity=create();
        assertTrue(activity.cameraSettings().view3d());
        activity.start(false);
        assertTrue(activity.gameView.islandOpen());
        assertTrue(activity.gameView.island.camera.settled());
        // Who goes over to 2D stays there.
        show(activity);
        activity.gameView.toggleIsland();
        assertFalse(activity.cameraSettings().view3d());
        // A phone with little memory is not asked to do it unbidden.
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().remove("view3d").commit();
        Shadows.shadowOf((android.app.ActivityManager)RuntimeEnvironment.getApplication().getSystemService("activity")).setIsLowRamDevice(true);
        assertFalse(create().cameraSettings().view3d());
    }

    @Test public void aViewThatCannotOpenIsNotTriedAtEveryStart(){
        GameActivity activity=create();
        activity.start(false);
        activity.gameView.toggleIsland();
        assertTrue(activity.cameraSettings().view3d());
        WebView web=page(activity);
        Shadows.shadowOf(web).getWebViewClient().onPageFinished(web,"");
        answer(web,"-1");
        assertFalse(activity.gameView.islandOpen());
        assertFalse(activity.cameraSettings().view3d());
    }

    @Test public void theThreeDWorldStaysBehindTheMap(){
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.openMap(-1);
        assertEquals("the 2D world covers the screen",255,Color.alpha(draw(activity).getPixel(360,20)));
        view.closeMap();
        view.toggleIsland();
        view.island.camera.settle();
        show(activity);
        view.openMap(-1);
        Bitmap map=draw(activity);
        assertEquals("only the dark veil lies over the 3D world",0xa5,Color.alpha(map.getPixel(360,20)),3);
        assertEquals(255,Color.alpha(map.getPixel(360,750)));
        assertTrue(view.islandOpen());
    }

    @Test public void aPageLostInTheBackgroundOpensAgainInTheSameView(){
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.toggleIsland();
        view.island.camera.settle();
        view.island.camera.setZoom(1.4f);
        show(activity);
        WebView web=page(activity);
        activity.paused=true;
        Shadows.shadowOf(web).getWebViewClient().onRenderProcessGone(web,new RenderProcessGoneDetail(){
            @Override public boolean didCrash(){return false;}
            @Override public int rendererPriorityAtExit(){return 0;}
        });
        draw(activity);
        assertSame("nothing loads in the background",web,page(activity));
        activity.paused=false;
        draw(activity);
        assertNotSame(web,page(activity));
        assertTrue(activity.cameraSettings().view3d());
        assertEquals(1.4f,view.island.camera.zoom(),0);
        assertTrue(view.island.camera.settled());
        show(activity);
        assertEquals(0,view.island.overheadAlpha());
    }
}
