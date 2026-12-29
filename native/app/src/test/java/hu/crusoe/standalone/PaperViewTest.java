package hu.crusoe.standalone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The satchel's groups and quick bite, the pinned recipe, and the light or dark of the windows. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class,qualifiers="w360dp-h740dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PaperViewTest {
    private static GameActivity start(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit()
            .putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        GameActivity activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        return activity;
    }
    @After public void daylight(){Paper.night(false);}

    private static final int MANGO=0, STONE=3, AXE=5;

    @Test public void theSatchelShowsOneGroupAtATime(){
        GameActivity activity=start();
        activity.engine.inventory[MANGO]=1;activity.engine.inventory[STONE]=1;activity.engine.inventory[AXE]=1;
        activity.inventory();
        activity.panels.top().findViewWithTag("bag-group:"+BagGroups.FOOD).performClick();
        assertNotNull(activity.panels.top().findViewWithTag("inventory:"+MANGO));
        assertNull(activity.panels.top().findViewWithTag("inventory:"+STONE));
        activity.panels.top().findViewWithTag("bag-group:"+BagGroups.TOOL).performClick();
        assertNotNull(activity.panels.top().findViewWithTag("inventory:"+AXE));
        assertNull(activity.panels.top().findViewWithTag("inventory:"+MANGO));
    }

    @Test public void theQuickBiteEatsOneWhenHeIsHungry(){
        GameActivity activity=start();
        activity.engine.inventory[MANGO]=2;
        activity.engine.food=10;
        assertEquals(MANGO,BagGroups.bestMeal(activity.engine));
        activity.inventory();
        activity.panels.top().findViewWithTag("quick-eat").performClick();
        assertEquals(1,activity.engine.inventory[MANGO]);
        assertTrue(activity.engine.food>10);
    }

    @Test public void onlyOneRecipeIsPinnedAndItsLineCountsWhatHeHas(){
        GameActivity activity=start();
        activity.getSharedPreferences("game-settings",0).edit().remove("pinnedRecipe").commit();
        assertNull(PinnedRecipe.line(activity));
        activity.engine.inventory[STONE]=1;
        activity.crafting();
        activity.panels.top().findViewWithTag("pin:"+AXE).performClick();
        assertEquals(AXE,PinnedRecipe.item(activity));
        assertTrue(PinnedRecipe.line(activity).contains("1/"));
        activity.panels.top().findViewWithTag("pin:"+AXE).performClick();
        assertEquals(-1,PinnedRecipe.item(activity));
    }

    @Test public void theWindowsAreDarkAtNightUnlessHeChoosesOtherwise(){
        GameActivity activity=start();
        android.content.SharedPreferences prefs=activity.getSharedPreferences("game-settings",0);
        prefs.edit().remove(Paper.LOOK).commit();
        activity.engine.hour=12;Paper.follow(activity);
        assertTrue(!Paper.night());
        activity.engine.hour=23;Paper.follow(activity);
        assertTrue(Paper.night());
        activity.settings();
        View light=activity.panels.top().findViewWithTag("look:1");
        light.performClick();
        assertTrue(!Paper.night());
        activity.panels.top().findViewWithTag("look:2").performClick();
        activity.engine.hour=12;Paper.follow(activity);
        assertTrue(Paper.night());
    }
}
