package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.*;
import android.widget.TextView;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** Caves and stashes in the 2D view and on the map, their window, and the page in the journal. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DiscoveryViewTest {
    private GameActivity activity;
    private GameView view;
    private GameEngine game;

    @Before public void begin(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit()
            .putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        view=activity.gameView;game=activity.engine;
    }
    private void stand(int x,int y){game.x=x+.5f;game.y=y+.5f;game.energy=100;game.say("");view.centerCamera();}
    private Bitmap picture(View of,String name,int w,int h)throws Exception {
        of.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        of.layout(0,0,w,h);
        if(of==view)view.centerCamera();
        Bitmap picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        of.draw(new Canvas(picture));
        if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
            File dir=new File(System.getProperty("crusoe.artifacts"),"night");
            dir.mkdirs();
            try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){picture.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
        return picture;
    }
    private static boolean says(View in,String text){
        if(in instanceof TextView t&&t.getText().toString().contains(text))return true;
        if(in instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)if(says(group.getChildAt(i),text))return true;
        return false;
    }
    private static View button(View in,String text){
        if(in instanceof android.widget.Button t&&t.getText().toString().contains(text))return in;
        if(in instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){View found=button(group.getChildAt(i),text);if(found!=null)return found;}
        return null;
    }
    private void act(){
        view.updateWorldActions();
        for(GameView.WorldAction action:view.worldActions)if(action.tool()==GameView.STORY){activity.performWorldAction(action);return;}
        fail("no action here");
    }

    @Test public void aCaveIsSeenEnteredAndMarked()throws Exception {
        stand(27,129);
        Bitmap before=picture(view,"barlang-2d",720,1280);
        // The mouth is dark: two tiles above him the picture is nearly black.
        int dark=before.getPixel(360,(int)(1280*.49f)-48-24-22);
        assertTrue("dark mouth "+Integer.toHexString(dark),Color.red(dark)+Color.green(dark)+Color.blue(dark)<120);
        stand(27,128);
        act();
        assertTrue(says(activity.panels.top(),"Koromsötét"));
        activity.panels.dismissAll();
        game.inventory[ExpansionCatalog.LANTERN]=1;
        act();
        assertTrue(says(activity.panels.top(),"Agyag"));
        picture(activity.panels.top(),"barlang-ablak",720,1280);
        button(activity.panels.top(),"Tovább a mélybe").performClick();
        button(activity.panels.top(),"Tovább a mélybe").performClick();
        assertEquals(1,game.finds.pieceCount());
        assertTrue(says(activity.panels.top(),"Térképdarab: 1/6"));
        assertNull(button(activity.panels.top(),"Tovább a mélybe"));
        picture(activity.panels.top(),"terkepdarab-ablak",720,1280);
        activity.panels.dismissAll();
        for(int i=0;i<16;i++)game.update(.05f,0,0);
        assertEquals(1,game.finds.marked().length);
    }

    @Test public void theMapAndTheJournalShowWhatHeKnows()throws Exception {
        game.expansion.caves=0b00111111;game.expansion.stashes=0b010010;game.expansion.placesKnown=0b1110111111;
        stand(54,117);
        picture(view,"rejtek-2d",720,1280);
        activity.journal();
        assertTrue(says(activity.panels.top(),"Kincsestérkép · 5/6 darab")&&says(activity.panels.top(),"A következő nyom: "));
        activity.panels.dismissAll();
        LinearJournal.show(activity);
        picture(activity.panels.top(),"kincses-naplo",720,900);
        activity.panels.dismissAll();
        game.expansion.caves=0xff;
        view.openMap(-1);
        picture(view,"kincses-terkep",720,1280);
        assertEquals(10,game.finds.marked().length);
        // A tap on a mark sends him to its doorstep.
        int cave=game.finds.markNear(27.4f,126.2f,672/180f);
        assertEquals(128*180+27,cave);
        assertEquals(-1,game.finds.markNear(8,8,672/180f));
        view.screen=GameView.WORLD;
        stand(143,47);
        picture(view,"kereszt-2d",720,1280);
        stand(144,46);
        act();
        assertTrue(says(activity.panels.top(),"Kalózkabát")&&game.finds.dug());
        picture(activity.panels.top(),"kincs-ablak",720,1280);
    }
    /** Only the page of the map, so the picture shows it without scrolling. */
    private static final class LinearJournal {
        static void show(GameActivity activity){
            android.widget.LinearLayout content=activity.list();
            FindPanel.journal(activity,content);
            activity.panels.show("Napló",content,true,()->{});
        }
    }
}
