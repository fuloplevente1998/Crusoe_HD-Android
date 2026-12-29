package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.view.*;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** What the things are good for, through the buttons and the windows of the game. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ItemUseViewTest {
    private GameActivity activity;
    private GameView view;
    private GameEngine game;

    @Before public void begin(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit()
            .putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        activity=BarePhone.launch();
        activity.start(false);
        view=activity.gameView;game=activity.engine;
        game.hour=11;game.expansion.weatherOverride=0;
    }
    private static boolean says(View in,String text){
        if(in instanceof TextView t&&t.getVisibility()==View.VISIBLE&&t.getText().toString().contains(text))return true;
        if(in instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)if(says(group.getChildAt(i),text))return true;
        return false;
    }
    private View tagged(String tag){return activity.panels.top().findViewWithTag(tag);}
    private static View button(View in,String text){
        if(in instanceof android.widget.Button t&&t.getText().toString().startsWith(text))return in;
        if(in instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){View found=button(group.getChildAt(i),text);if(found!=null)return found;}
        return null;
    }
    private void press(String text){
        View found=button(activity.panels.top(),text);
        assertNotNull("button "+text,found);assertTrue(text,found.isEnabled());
        found.performClick();
    }
    private GameView.WorldAction action(String label){
        view.updateWorldActions();
        for(GameView.WorldAction a:view.worldActions)if(a.label().equals(label))return a;
        return null;
    }
    private int put(int item){
        int tile=game.buildingSites()[0];
        game.currentObjects()[tile]=(byte)(item+1);game.selected=tile;
        return tile;
    }

    @Test public void waterIsTakenAndTheSkinIsFilledAtTheBarrel(){
        int barrel=put(WaterStore.BARREL);
        game.expansion.barrel=3;game.inventory[ExpansionCatalog.WATER_SKIN]=1;game.water=20;
        assertNull("no empty skin yet",action("Tömlő megtöltése"));
        assertEquals("Hordó · 3 / 20",view.targetName(action("Vizet veszek")));
        activity.performWorldAction(action("Vizet veszek"));
        assertEquals(1,game.inventory[ExpansionCatalog.RAINWATER]);assertEquals(2,game.expansion.barrel);

        activity.inventory();
        tagged("inventory:"+ExpansionCatalog.WATER_SKIN).performClick();
        assertEquals(View.GONE,tagged("empty-skins").getVisibility());
        press("Fogyasztás");
        assertEquals(80,game.water,.01);
        assertEquals("Üres tömlő: 1",((TextView)tagged("empty-skins")).getText().toString());
        activity.panels.dismissAll();
        activity.inventory();
        View card=tagged("inventory:"+ExpansionCatalog.WATER_SKIN);
        assertNotNull("the empty one is still carried",card);
        assertTrue(says(card,"üres × 1"));
        activity.panels.dismissAll();

        game.selected=barrel;
        activity.performWorldAction(action("Tömlő megtöltése"));
        assertEquals(1,game.inventory[ExpansionCatalog.WATER_SKIN]);
        assertEquals(0,game.expansion.emptySkins);assertEquals(1,game.expansion.barrel);
        assertNull(action("Tömlő megtöltése"));
    }

    @Test public void aSharkIsOnlyLookedAt(){
        put(GameEngine.SHARK_ITEM);
        assertNull(action("Vadászat"));
        activity.performWorldAction(action("Megnézés"));
        assertTrue(game.notice,game.notice.contains("Maradj távol"));
    }
}
