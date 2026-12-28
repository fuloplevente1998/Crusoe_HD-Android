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

/** Friday's story through the game's own windows and the action button, in both languages' source text. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FridayViewTest {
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
            File dir=new File(System.getProperty("crusoe.artifacts"),"friday");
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
    private Friday friday(){return game.homestead.friday;}
    private void later(float seconds){for(float t=0;t<seconds;t+=.05f){game.food=game.water=game.health=100;game.update(.05f,0,0);}}
    private void page(String name)throws Exception{picture(activity.panels.top(),name,720,1280);}

    @Test public void theWholeStoryIsPlayedFromItsWindows()throws Exception{
        HomesteadPanel.journal(activity,activity.list());
        game.day=5;later(1);
        assertEquals(Friday.TRACKS,friday().step());
        int shore=friday().shore(),camp=friday().camp();
        stand(shore+1);
        picture(view,"nyomok-2d",720,1280);
        act();page("1-nyomok");press("A nyomok követése");
        assertNull("the page closes",activity.panels.top());
        assertEquals(Friday.TRAIL,friday().step());

        stand(camp+1);
        for(int item:Friday.GIFTS)game.inventory[item]=0;
        act();
        assertNull("nothing to give",button(activity.panels.top(),"Étel hagyása"));
        assertTrue(says(activity.panels.top(),"Nincs nálad ennivaló"));
        activity.panels.dismissAll();
        game.inventory[24]=1;
        act();page("2-tuzhely");press("Étel hagyása: Banán");
        picture(view,"ajandek-2d",720,1280);
        assertEquals(Friday.WAITING,friday().step());

        int fire=145*180+27;
        game.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        stand(fire+1);game.day++;game.hour=21.5f;later(1);
        assertTrue("he came",friday().tile()>=0);
        picture(view,"vendeg-2d",720,1280);
        stand(friday().tile()+1);
        if(game.storyAction()!=Friday.TALK)stand(friday().tile());
        act();page("3-talalkozas");press("Hellyel kínálod a tűznél");
        assertTrue(friday().friend());

        game.hour=11;stand(camp+2);
        act();
        assertNull(button(activity.panels.top(),"Kunyhó építése együtt"));
        activity.panels.dismissAll();
        for(int[] cost:new int[][]{Friday.HUT_COST,Friday.BONFIRE_COST})for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]+=cost[i+1];
        act();page("4-kunyho");press("Kunyhó építése együtt");
        picture(view,"tabor-2d",720,1280);
        assertTrue(friday().helps());

        game.inventory[40]=2;
        act();page("5-vacsora");press("Favágás");
        assertEquals(Friday.WOOD,friday().work());
        act();assertTrue(says(activity.panels.top(),"Péntek munkája: Favágás"));
        activity.panels.dismissAll();
        game.day++;
        act();page("6-segitseg");press("Köszönöm, elfogadom");
        assertEquals(0,friday().work());
        act();press("Közös vacsora");
        assertEquals(Friday.SHARED,friday().step());

        stand(shore-181);
        act();assertNull("not by day",button(activity.panels.top(),"Máglya meggyújtása"));
        activity.panels.dismissAll();
        game.hour=22;
        act();page("7-maglya");press("Máglya meggyújtása");
        assertEquals(Friday.BONFIRE,friday().step());
        picture(view,"maglya-2d",720,1280);
        game.hour=11;stand(camp+2);
        act();page("8-baratok");
        activity.panels.dismissAll();
        android.widget.LinearLayout journal=activity.list();
        FridayPanel.journal(activity,journal);
        assertTrue(says(journal,"Barátok vagytok"));
        String frame=new IslandFrame().update(game,0,0,1,15);
        assertTrue(frame.contains("[5,"+camp+",3,0]")&&frame.contains("[6,"+(camp+1)+",1,1]"));
    }

    private void islandAction(){
        view.updateWorldActions();
        for(GameView.WorldAction action:view.worldActions)if(action.tool()==GameView.ISLANDS){
            activity.performWorldAction(action);
            return;
        }
        fail("missing island action");
    }

    @Test public void islandSheetUsesTheJournalAndLocalButtons(){
        int[] f=game.expansion.home;
        f[Friday.STEP]=Friday.MET;
        f[Friday.CAMP]=158*180+37;
        f[Friday.SHORE]=163*180+24;
        stand(friday().camp()+1);
        activity.journal();
        press("Szigetek");
        assertTrue(says(activity.panels.top(),"kunyhót"));
        press("Vállalom");
        assertEquals(1,game.islands.state[IslandQuests.TIDES]);
        game.enterReef();
        stand(QuietReef.HARBOR_TILE);
        int shells=game.inventory[67];
        islandAction();
        press("Gyűjtés");
        assertEquals(shells+2,game.inventory[67]);
        game.area=GameEngine.Area.FOG;
        game.expansion.endgameFlags|=ExpansionState.END_LIGHTHOUSE;
        game.islands.state[IslandQuests.KEEPER]=KeeperStory.CAMP;
        game.inventory[ExpansionCatalog.HERB_TEA]=1;
        stand(FogIsland.CAMP_TILE+180);
        islandAction();
        press("A következő hajótöröttnek");
        press("Mégsem");
        assertEquals(1,game.inventory[ExpansionCatalog.HERB_TEA]);
        activity.panels.dismissAll();
        islandAction();
        press("A következő hajótöröttnek");
        press("A kikötőhöz");
        assertEquals(KeeperStory.HARBOR,KeeperStory.stage(game));
        assertEquals(0,game.inventory[ExpansionCatalog.HERB_TEA]);
        Texts.english=true;
        try{
            activity.journal();
            press("Islands");
            assertTrue(says(activity.panels.top(),"directions to the harbor"));
        }finally{Texts.english=false;}
    }
}
