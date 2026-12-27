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
    private static GameActivity create(){return BarePhone.launch();}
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
        assertTrue(second.gameView.curtain.painting());
        show(second);
        finishCurtain(second);
        // Back to 2D: that is remembered as soon as the camera leaves.
        second.gameView.toggleIsland();
        assertTrue(second.gameView.island.camera.returning());
        GameActivity third=create();
        third.start(true);
        assertFalse(third.gameView.islandOpen());
    }

    /** The native engine needs a while from its first answer to its first picture, and a camera that is there already does not wait. */
    @Test public void theOverheadViewStaysUntilThereIsSomethingToSee(){
        assertEquals(255,IslandRenderer.veil(true,true,0,255));
        int over=255,pictures=0;
        while(over>0){int next=IslandRenderer.veil(false,true,0,over);assertTrue(next<over);over=next;pictures++;}
        assertTrue(pictures>3&&pictures<12);
        assertEquals("on the way back it comes as the camera says",200,IslandRenderer.veil(false,true,200,40));
        assertEquals(0,IslandRenderer.veil(false,false,0,255));
    }

    @Test public void theGameGoesOnUnderAHudThatRests()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.toggleIsland();
        view.island.camera.settle();
        show(activity);
        draw(activity);
        assertFalse("the page draws in the window itself",view.island.alone());
        // As if the native engine had taken over.
        set(view.island,"handed",true);
        page(activity).setVisibility(View.INVISIBLE);
        assertTrue(view.island.alone());
        set(view,"hudAt",System.nanoTime()+60_000_000_000L);
        long before=view.lastFrame;
        view.nextPicture();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20));
        assertNotEquals("the game went on",before,view.lastFrame);
        assertFalse("without the HUD",(boolean)get(view,"stepped"));
    }
    private static java.lang.reflect.Field field(Object owner,String name)throws Exception {
        java.lang.reflect.Field field=owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
    private static void set(Object owner,String name,Object value)throws Exception {field(owner,name).set(owner,value);}
    private static Object get(Object owner,String name)throws Exception {return field(owner,name).get(owner);}

    @Test public void whileHeOnlyLooksAroundThereAreFewerPictures()throws Exception {
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.toggleIsland();
        view.island.camera.settle();
        show(activity);
        draw(activity);
        set(view.island,"handed",true);
        page(activity).setVisibility(View.INVISIBLE);
        Runnable step=()->{view.nextPicture();Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20));};
        step.run();
        step.run();
        assertEquals(1000f/60,view.island.beat(),.5f);
        set(view,"movedAt",System.nanoTime()-10_000_000_000L);
        step.run();
        assertEquals(1000f/IslandRenderer.CALM,view.island.beat(),.5f);
        long now=android.os.SystemClock.uptimeMillis();
        view.onTouchEvent(android.view.MotionEvent.obtain(now,now,android.view.MotionEvent.ACTION_DOWN,400,300,0));
        assertEquals("at once",1000f/60,view.island.beat(),.5f);
        // A measurement tells what the phone can do.
        set(view,"movedAt",System.nanoTime()-10_000_000_000L);
        view.perf.start("");
        step.run();
        assertEquals(1000f/60,view.island.beat(),.5f);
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

    private static void finishCurtain(GameActivity activity){
        GameView view=activity.gameView;
        for(int i=0;i<15&&view.island.overheadAlpha()>0;i++){
            draw(activity);
            answer(page(activity),"true");
        }
        assertEquals(0,view.island.overheadAlpha());
        draw(activity);
        assertFalse(view.curtain.up());
    }

    private static void reclaim(WebView web){
        Shadows.shadowOf(web).getWebViewClient().onRenderProcessGone(web,new RenderProcessGoneDetail(){
            @Override public boolean didCrash(){return false;}
            @Override public int rendererPriorityAtExit(){return 0;}
        });
    }

    @Test public void anUnseenPageReloadsOverThePlayableMap(){
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.toggleIsland();
        WebView first=page(activity);
        view.reloadIsland();
        assertNotSame(first,page(activity));
        assertFalse(view.curtain.up());
    }

    @Test public void aMissingPictureAfterTheFirstFrameReloadsWithThePainting()throws Exception{
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.toggleIsland();
        view.island.camera.settle();
        show(activity);
        WebView first=page(activity);
        set(view.island,"blank",true);
        set(view.island,"overheadAlpha",255);
        view.reloadIsland();
        assertNotSame(first,page(activity));
        assertTrue(view.curtain.painting());
        show(activity);
        finishCurtain(activity);
    }

    @Test public void aReclaimedPageAlsoRestartsBehindAPanel(){
        GameActivity activity=create();
        activity.start(false);
        GameView view=activity.gameView;
        view.toggleIsland();
        view.island.camera.settle();
        show(activity);
        activity.paused=true; // A panel in the foreground still lets the curtain load its picture.
        WebView first=page(activity);
        reclaim(first);
        assertTrue(view.curtain.painting());
        draw(activity);
        assertNotSame(first,page(activity));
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
        activity.onPause();
        reclaim(web);
        assertTrue(view.curtain.painting());
        draw(activity);
        assertSame("nothing loads in the background",web,page(activity));
        activity.onResume();
        draw(activity);
        assertNotSame(web,page(activity));
        assertTrue(activity.cameraSettings().view3d());
        assertEquals(1.4f,view.island.camera.zoom(),0);
        assertTrue(view.island.camera.settled());
        show(activity);
        finishCurtain(activity);
    }
}
