package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.view.*;
import android.widget.EditText;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** Naming the animals, the story at the fire, and the rows of a card for more than one piece. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CampLifeViewTest {
    private GameActivity activity;
    private GameEngine game;

    @Before public void begin(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit()
            .putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true).commit();
        activity=BarePhone.launch();
        activity.start(false);
        game=activity.engine;
        game.hour=11;game.expansion.weatherOverride=0;
    }
    private static boolean says(View in,String text){
        if(in instanceof TextView t&&t.getText().toString().contains(text))return true;
        if(in instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)if(says(group.getChildAt(i),text))return true;
        return false;
    }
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
    private <T extends View> T tagged(String tag){return activity.panels.top().findViewWithTag(tag);}

    @Test public void theAnimalsGetNames(){
        game.expansion.home[Homestead.TRUST]=Homestead.TAME;
        game.expansion.home[Homestead.PEN_TILE]=(int)game.y*180+(int)game.x+2;game.expansion.home[Homestead.GOATS]=2;
        HomesteadPanel.medals(activity);
        assertEquals("Zöld papagáj · nevet adok",((TextView)tagged("name:0")).getText().toString());
        tagged("name:0").performClick();
        EditText input=tagged("name-input");
        input.setText("Rikkancs és a többiek sokan");
        assertEquals("no longer than it may be",CampLife.LONGEST,input.length());
        input.setText("Rikkancs");
        press("Mentés");
        assertEquals("Rikkancs",game.life.name(0));
        assertTrue("the page again",says(activity.panels.top(),"Rikkancs · Zöld papagáj, a társad"));
        assertEquals("Zöld papagáj: Rikkancs · átnevezem",((TextView)tagged("name:0")).getText().toString());
        activity.panels.dismissAll();

        HomesteadPanel.act(activity,Homestead.PEN);
        assertNotNull(tagged("name:1"));assertNull("two goats",tagged("name:3"));
        tagged("name:2").performClick();
        input=tagged("name-input");input.setText("Bözsi");
        input.onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        assertEquals("Bözsi",game.life.name(2));
        assertTrue(says(activity.panels.top(),"2. kecske: Bözsi"));
        activity.panels.dismissAll();
        HomesteadPanel.medals(activity);
        assertTrue(says(activity.panels.top(),"Bözsi. Ma még fejhetsz."));
    }

    @Test public void aStoryIsToldAtTheEveningFireOnceADay(){
        game.hour=20;
        assertNull(story());
        game.objects[game.buildingSites()[0]]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        for(int i=0;i<4;i++)game.update(.1f,0,0);
        GameView.WorldAction story=story();
        assertNotNull(story);
        activity.performWorldAction(story);
        assertNotNull(tagged("fire-story"));
        assertTrue(says(activity.panels.top(),CampLife.stories(false)[game.day%CampLife.stories(false).length]));
        press("Rendben");
        assertNull("once a day",story());
    }
    private GameView.WorldAction story(){
        activity.gameView.updateWorldActions();
        for(GameView.WorldAction a:activity.gameView.worldActions)if(a.label().equals("Mese"))return a;
        return null;
    }

    @Test public void theRowsOfACardFollowTheChosenNumber(){
        game.inventory[Exposure.BRANCH]=3;game.inventory[Exposure.DRY_GRASS]=5;
        activity.recipeDetails(game.data.recipe(ExpansionCatalog.TORCH),false,-1);
        String branch="quantity:"+Exposure.BRANCH,grass="quantity:"+Exposure.DRY_GRASS;
        assertEquals("Nálad / szükséges · 3 / 1",((TextView)tagged(branch)).getText().toString());
        tagged("amount:more").performClick();
        assertEquals("Nálad / szükséges · 3 / 2",((TextView)tagged(branch)).getText().toString());
        tagged("amount:max").performClick();
        assertEquals("Nálad / szükséges · 3 / 3",((TextView)tagged(branch)).getText().toString());
        assertEquals("Nálad / szükséges · 5 / 3",((TextView)tagged(grass)).getText().toString());
        tagged("amount:fewer").performClick();
        assertEquals("Nálad / szükséges · 3 / 2",((TextView)tagged(branch)).getText().toString());
        press("Elkészítés (×2)");
        assertEquals(2,game.inventory[ExpansionCatalog.TORCH]);assertEquals(1,game.inventory[Exposure.BRANCH]);
        activity.panels.dismissAll();

        // The same at the fire.
        int fire=game.buildingSites()[0];
        game.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        game.inventory[67]=4;
        activity.gameView.updateWorldActions();
        for(GameView.WorldAction a:activity.gameView.worldActions)if(a.label().equals("Főzés")){activity.performWorldAction(a);break;}
        tagged("camp-food:67").performClick();
        assertEquals("Nálad / szükséges · 4 / 1",((TextView)tagged("quantity:67")).getText().toString());
        tagged("amount:max").performClick();
        assertEquals("Nálad / szükséges · 4 / 4",((TextView)tagged("quantity:67")).getText().toString());
    }
}
