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

/** The second wave through its buttons, windows and pictures on the 2D map, and what the 3D page is told of it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NovaViewTest {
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
            File dir=new File(System.getProperty("crusoe.artifacts"),"nova");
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
    private void close(){activity.panels.dismissAll();}
    private String frame(IslandFrame frames,long now){return frames.update(game,now,0,0,9);}
    /** How much of the middle of the picture is different. */
    private static int changed(Bitmap a,Bitmap b){
        int n=0;
        for(int y=440;y<840;y+=2)for(int x=160;x<560;x+=2)if(a.getPixel(x,y)!=b.getPixel(x,y))n++;
        return n;
    }

    @Test public void theBridgeIsPlannedPaidForAndShown()throws Exception{
        int here=RopeBridges.endTile(1,0);
        stand(here);
        IslandFrame frames=new IslandFrame();
        String before=frame(frames,0);
        assertTrue(before,before.contains("\"wave\":[[1,")&&before.contains("[2,"+RopeBridges.deckTile(1)+",0,0]"));
        assertFalse("nothing new",frame(frames,1000).contains("\"wave\""));
        Bitmap gorge=picture(view,"szoros-2d",720,1280);
        act();picture(activity.panels.top(),"hid-terv",720,1280);
        assertNull("it cannot be built yet",button(activity.panels.top(),"Kötélhíd építése"));
        assertTrue(says(activity.panels.top(),"Keskeny szoros"));
        close();
        int[] cost=RopeBridges.cost(1);
        for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]=cost[i+1];
        act();press("Kötélhíd építése");
        assertNull("the window closes",activity.panels.top());
        assertTrue(RopeBridges.built(game,1));
        assertTrue("the bridge is seen",changed(gorge,picture(view,"hid-2d",720,1280))>300);
        String after=frame(frames,2000);
        assertTrue("the ground is sent again",after.contains("\"terrain\"")&&after.contains("[2,"+RopeBridges.deckTile(1)+",1,0]"));
        assertFalse(frame(frames,3000).contains("\"terrain\""));
    }
    @Test public void hivesAndPoolsAreOnTheMap()throws Exception{
        int hive=WildHive.tile(1);
        stand(hive+179);
        picture(view,"kaptar-2d",720,1280);
        game.expansion.torch=3;act();
        assertEquals(2,game.inventory[ExpansionCatalog.HONEY]);
        assertTrue(game.notice,game.notice.contains("+2 Méz"));
        game.startQaReefAdventure(()->{});
        stand(QuietReef.POOL_TILES[0]);
        game.hour=0;while(!DriftwoodCove.lowTide(game.hour))game.hour+=.25f;
        Bitmap ebb=picture(view,"tocsa-2d",720,1280);
        assertTrue(new IslandFrame().update(game,0,0,0,9).contains("[3,"+QuietReef.POOL_TILES[0]+",0,0]"));
        act();close();
        assertTrue(game.notice,game.story.poolSearched(0));
        assertTrue("an emptied pool looks it",changed(ebb,picture(view,"tocsa-ures-2d",720,1280))>10);
    }
    @Test public void theLakeHasItsWindowWithoutThe3DView()throws Exception{
        stand(Discoveries.doorstep(Discoveries.caveTile(CaveRoom.LAKE_CAVE)));
        game.expansion.caves|=Discoveries.DEPTH<<CaveRoom.LAKE_CAVE*2;game.expansion.caveDays[CaveRoom.LAKE_CAVE]=game.day;
        act();assertTrue("dark",game.notice.startsWith("Koromsötét"));
        game.inventory[ExpansionCatalog.LANTERN]=game.inventory[HarvestGame.ROD]=1;
        act();picture(activity.panels.top(),"to-ablak",720,1280);
        press("Horgászás");
        assertEquals(1,game.inventory[ExpansionCatalog.VAKHAL]);
        close();act();press("Guanógyűjtés");
        assertEquals(2,game.inventory[ExpansionCatalog.GUANO]);
        assertFalse(game.finds.cave.window);
        close();assertEquals("nothing more today",0,game.storyAction());
    }
    @Test public void gardenAndPotUseTheGamesOwnButtons()throws Exception{
        int corner=-1;
        for(int i=181;i<32219&&corner<0;i++)if(game.homestead.free(i%180,i/180)&&game.homestead.free(i%180+1,i/180)&&game.homestead.free(i%180+2,i/180))corner=i;
        game.expansion.home[Homestead.GARDEN_TILE]=corner+1;stand(corner);
        game.inventory[ExpansionCatalog.GUANO]=1;game.inventory[Homestead.CROPS[1]]=1;
        game.homestead.sow(0,1,()->{});
        act();picture(activity.panels.top(),"kert",720,1280);
        press("Trágyázás");
        assertTrue(game.homestead.rich(0)&&says(activity.panels.top(),"trágyázva"));
        close();
        game.expansion.nova[Nova.DISHES]=1;
        android.widget.LinearLayout page=activity.list();
        NovaPanel.dishes(activity,page);
        assertTrue(says(page,"1/4")&&says(page,"Rák + Kagyló"));
    }
    @Test public void theSecondMapHasItsOwnPiecesAndPage()throws Exception{
        stand(Discoveries.stash2Tile(0));
        act();picture(activity.panels.top(),"masodik-terkep",720,1280);
        assertTrue(says(activity.panels.top(),"Új térképdarab: 1/3"));
        assertFalse("not a piece of the first",says(activity.panels.top(),"/6"));
        android.widget.LinearLayout page=activity.list();
        FindPanel.journal(activity,page);
        assertTrue(says(page,"Második kincsestérkép · 1/3")&&says(page,"0/6"));
    }
    @Test public void everyNewButtonHasAPicture(){
        for(String name:new String[]{"Kaptár","Csillagles","Kötélhíd","Apálytócsa","Sajt kivétele","Guanógyűjtés","Horgászás","Torony gondozása"}){
            Bitmap own=disc(name),plain=disc("Nincs ilyen gomb");
            assertFalse(name,own.sameAs(plain));
        }
    }
    @Test public void noRoomButtonStandsForTwoThings(){
        int[] fixed={RoomView.LAMP,RoomView.SHUTTERS,RoomView.FISH,RoomView.GUANO,RoomView.DOOR,RoomView.SEARCH};
        for(int i=0;i<fixed.length;i++){
            assertTrue(fixed[i]<RoomView.LIFT||fixed[i]>=RoomView.LIFT+Hut.COUNT);
            for(int k=0;k<i;k++)assertNotEquals(fixed[k],fixed[i]);
        }
    }
    private Bitmap disc(String name){
        Bitmap b=Bitmap.createBitmap(90,90,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);c.translate(45,45);view.hud.actionDisc(c,name,-1,40);
        return b;
    }
}
