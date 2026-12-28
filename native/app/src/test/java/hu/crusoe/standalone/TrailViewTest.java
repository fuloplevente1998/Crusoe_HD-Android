package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.Button;
import java.io.*;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The Journal shows the way to its goal instead of walking there: on the ground, on both maps and for the 3D view. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TrailViewTest {
    private GameActivity activity;
    private GameEngine game;

    private void begin(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu")
            .putBoolean("view3d",false).putBoolean("firstDayDone",true).remove("twoHandedControls").commit();
        activity=BarePhone.launch();
        activity.start(false);
        game=activity.engine;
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
    private void screenshot(String name,Bitmap bitmap)throws IOException {
        File dir=new File(System.getProperty("crusoe.artifacts"));
        assertTrue(dir.isDirectory()||dir.mkdirs());
        try(OutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}
    }
    private Button button(View view,String text){
        if(view instanceof Button b&&text.equals(b.getText().toString()))return b;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){Button found=button(group.getChildAt(i),text);if(found!=null)return found;}
        return null;
    }
    private void press(String text){
        activity.journal();
        Button button=button(activity.panels.top(),text);
        assertNotNull(text,button);
        button.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse(activity.paused);
    }
    private static int differs(Bitmap a,Bitmap b){
        int count=0;
        for(int y=0;y<a.getHeight();y+=2)for(int x=0;x<a.getWidth();x+=2)if(a.getPixel(x,y)!=b.getPixel(x,y))count++;
        return count;
    }

    @Test public void theJournalShowsTheWayAndHidesItAgain()throws Exception {
        begin();
        float x=game.x,y=game.y;
        press("Út a késhez");
        for(int i=0;i<20;i++)game.update(.05f,0,0);
        assertEquals(x,game.x,0);assertEquals(y,game.y,0);
        assertTrue(game.route.isEmpty());
        assertEquals(game.findObject(76),game.trail.goal());

        // The renderer hears of it once, in its own tiles, and again only when it changes.
        IslandFrame frame=new IslandFrame();
        JSONArray way=new JSONObject(frame.update(game,1000,0,0,15)).getJSONArray("way");
        assertEquals(2+2*game.trail.dots(),way.length());
        assertEquals(game.trail.goal(),way.getInt(1)*180+way.getInt(0));
        assertEquals(game.trail.dotX(0)-.5,way.getDouble(2),.006);
        assertFalse(new JSONObject(frame.update(game,1050,0,0,15)).has("way"));

        Bitmap shown=render();
        screenshot("trail-ground",shown);
        press("Az út elrejtése");
        assertFalse(game.trail.shown());
        assertEquals(0,new JSONObject(frame.update(game,1100,0,0,15)).getJSONArray("way").length());
        assertTrue(differs(shown,render())>300);
    }

    @Test public void theLongWayIsOnTheMapToo()throws Exception {
        begin();
        assertTrue(game.trail.show(game.findObject(84)));
        activity.gameView.openMap(-1);
        Bitmap shown=render();
        screenshot("trail-map",shown);
        game.trail.hide();
        assertTrue(differs(shown,render())>300);
    }

    /** The lighthouse in 3D is the ruin until he has repaired it (lighthouse.js). */
    @Test public void theRepairedLighthouseShines(){
        begin();
        game.visit(GameEngine.Area.FOG);
        assertFalse(new IslandFrame().update(game,0,0,1,15).contains("beacon"));
        game.expansion.endgameFlags|=ExpansionState.END_LIGHTHOUSE;
        assertTrue(new IslandFrame().update(game,0,0,1,15).contains("\"beacon\":true"));
        game.visit(GameEngine.Area.COVE);
        assertFalse(new IslandFrame().update(game,0,0,1,15).contains("beacon"));
    }
}
