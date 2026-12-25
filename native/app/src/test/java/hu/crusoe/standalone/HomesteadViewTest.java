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

/** The pen, the garden, the parrot and the medals on the screen: built, used and seen through the game's own windows. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HomesteadViewTest {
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
    private void stand(int tile){game.x=tile%180+.5f;game.y=tile/180+.5f;game.energy=100;game.say("");view.centerCamera();}
    private Bitmap picture(View of,String name,int w,int h)throws Exception {
        of.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        of.layout(0,0,w,h);
        if(of==view)view.centerCamera();
        Bitmap picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        of.draw(new Canvas(picture));
        if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
            File dir=new File(System.getProperty("crusoe.artifacts"),"home");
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
        if(in instanceof android.widget.Button t&&t.getText().toString().contains(text)&&t.isEnabled())return in;
        if(in instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){View found=button(group.getChildAt(i),text);if(found!=null)return found;}
        return null;
    }
    private void press(String text){
        View found=button(activity.panels.top(),text);
        assertNotNull("button "+text,found);
        found.performClick();
    }
    private void act(){
        view.updateWorldActions();
        for(GameView.WorldAction action:view.worldActions)if(action.tool()==GameView.STORY){activity.performWorldAction(action);return;}
        fail("no action here");
    }
    private void clearing(boolean pen){
        for(int t=180*30;t<180*170;t++)if(game.passable(t%180,t/180)&&!game.waterTile(t%180,t/180)){stand(t);if(game.homestead.site(pen)>=0)return;}
        fail("no room");
    }
    private void give(int[] cost){for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]+=cost[i+1];}

    @Test public void aPenIsBuiltFromItsWindowAndMilked()throws Exception{
        clearing(true);
        HomesteadPanel.plans(activity);
        assertNull("nothing to build it from",button(activity.panels.top(),"Karám építése"));
        activity.panels.dismissAll();
        give(Homestead.PEN_COST);
        HomesteadPanel.plans(activity);
        picture(activity.panels.top(),"tervek",720,1280);
        press("Karám építése");
        int pen=game.homestead.pen();
        assertTrue(pen>=0);
        assertFalse("a fence, not a boulder",game.boulder(pen%180,pen/180));
        game.expansion.home[Homestead.GOATS]=3;
        stand(pen+361);game.food=40;
        picture(view,"karam-2d",720,1280);
        act();
        assertEquals(64,game.food,.01f);
        act();
        assertTrue(says(activity.panels.top(),"Ma már fejtél"));
        picture(activity.panels.top(),"karam",720,1280);
        activity.panels.dismissAll();
        // The fence is no rock in the 3D view either, and both views are told the same.
        IslandFrame frame=new IslandFrame();
        String first=frame.update(game,0,0,1,15);
        assertTrue(first.contains("[2,"+pen+",3,1]"));
        assertFalse(frame.update(game,500,0,1,15).contains("\"home\""));
        byte[] cells=java.util.Base64.getDecoder().decode(first.replaceAll("(?s).*\"terrain\":\"([^\"]*)\".*","$1"));
        assertEquals("no rock",0,cells[pen*3+2]);
    }

    @Test public void theGardenIsSownWateredAndHarvested()throws Exception{
        clearing(false);
        give(Homestead.GARDEN_COST);
        HomesteadPanel.plans(activity);press("Veteményes ásása");
        int garden=game.homestead.garden();
        assertTrue(garden>=0);
        stand(garden+1);
        game.inventory[26]=1;game.inventory[Homestead.RAINWATER]=1;
        act();press("Vetés");
        assertTrue(says(activity.panels.top(),"Mit vetsz?")||says(activity.panels.top().getRootView(),"Burgonya"));
        press("Vetés");
        assertEquals(1,game.homestead.crop(0));
        assertTrue(says(activity.panels.top(),"vizet kér"));
        press("Öntözés");
        assertTrue(says(activity.panels.top(),"megöntözve"));
        activity.panels.dismissAll();
        game.expansion.home[Homestead.BED]=1|3<<3;game.expansion.home[Homestead.BED+1]=2|1<<3|32;game.expansion.home[Homestead.BED+2]=3|2<<3;
        stand(garden+1+180);
        picture(view,"vetemeny-2d",720,1280);
        act();
        picture(activity.panels.top(),"vetemeny",720,1280);
        press("Betakarítás");
        assertEquals(4,game.inventory[26]);
    }

    @Test public void theParrotIsFedAndTheJournalShowsItAll()throws Exception{
        stand(Homestead.PERCH_TILE+180);
        Bitmap wild=picture(view,"papagaj-ag",720,1280);
        assertNotNull(wild);
        game.inventory[24]=3;
        for(int day=0;day<3;day++){act();game.day++;}
        assertTrue(game.homestead.tame());
        Bitmap tame=picture(view,"papagaj-tars",720,1280);
        assertFalse("he is with him now",wild.sameAs(tame));
        game.expansion.home[Homestead.MEDALS]=0b0001_0101_0000_1111;
        activity.journal();
        press("Eredmények és társak");
        assertTrue(says(activity.panels.top(),"Az első tutaj"));
        assertTrue(says(activity.panels.top(),"Zöld papagáj, a társad"));
        picture(activity.panels.top(),"naplo",720,2600);
        picture(activity.panels.top(),"naplo-fekvo",1600,900);
    }
}
