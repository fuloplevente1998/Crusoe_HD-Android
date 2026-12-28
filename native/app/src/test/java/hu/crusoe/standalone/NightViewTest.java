package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.view.View;
import java.io.*;
import java.util.List;
import java.nio.charset.StandardCharsets;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The night on the screen: how far he sees with and without a light, the torch button and what the panel says. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NightViewTest {
    private GameActivity activity;
    private GameEngine game;

    @Before public void begin()throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").putBoolean("view3d",false).commit();
        activity=BarePhone.launch();
        activity.start(false);
        game=activity.engine;
        game.x=26.5f;game.y=137.5f;game.day=2;game.hour=22;
        game.expansion.weatherOverride=WeatherSystem.SUNNY;
        for(int y=133;y<142;y++)for(int x=22;x<31;x++)game.objects[y*180+x]=0;
        game.say("");
    }
    private Bitmap picture(String name,int w,int h,int color)throws Exception {
        GameView view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        view.layout(0,0,w,h);
        if(!view.islandOpen())view.centerCamera();
        Bitmap picture=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        picture.eraseColor(color);
        set(night(),"seen",-1f);
        view.draw(new Canvas(picture));
        if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
            File dir=new File(System.getProperty("crusoe.artifacts"),"night");
            dir.mkdirs();
            try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){picture.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
        return picture;
    }
    private NightVeil night()throws Exception {
        var field=GameView.class.getDeclaredField("night");field.setAccessible(true);
        return (NightVeil)field.get(activity.gameView);
    }
    private static float light(Bitmap b,int x,int y){
        float sum=0;
        for(int dy=0;dy<24;dy++)for(int dx=0;dx<24;dx++){int c=b.getPixel(x+dx,y+dy);sum+=Color.red(c)+Color.green(c)+Color.blue(c);}
        return sum/(24*24*3);
    }

    @Test public void aLightOpensTheDark()throws Exception {
        // Two tiles to the left of him, on bare sand, away from every panel.
        int x=250,y=620;
        game.hour=12;float day=light(picture("2d-nappal",720,1280,0),x,y);
        game.hour=22;float dark=light(picture("2d-sotet",720,1280,0),x,y);
        game.inventory[ExpansionCatalog.LANTERN]=1;float lantern=light(picture("2d-lampas",720,1280,0),x,y);
        game.expansion.torch=3;float torch=light(picture("2d-faklya",720,1280,0),x,y);
        game.expansion.torch=0;game.inventory[ExpansionCatalog.LANTERN]=0;
        game.objects[137*180+28]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        game.update(.1f,0,0);game.update(.1f,0,0);game.update(.1f,0,0);
        float fire=light(picture("2d-tuz",720,1280,0),x,y);
        assertTrue("dark "+dark+" of "+day,dark<day*.8f&&dark>day*.3f);
        assertTrue("lantern "+lantern,lantern>dark*1.15f);
        assertTrue("torch "+torch,torch>dark*1.15f);
        assertTrue("fire "+fire,fire>dark*1.05f);
    }

    @Test public void theVeilLiesOverThe3dViewToo()throws Exception {
        game.inventory[ExpansionCatalog.LANTERN]=0;
        activity.gameView.toggleIsland();
        assertTrue(activity.gameView.islandOpen());
        set(activity.gameView.island,"rendered",true);
        set(activity.gameView.island,"overheadAlpha",0);
        for(int kind=0;kind<3;kind++){
            game.expansion.torch=kind==2?3:0;game.inventory[ExpansionCatalog.LANTERN]=kind==1?1:0;
            // The lantern just put in his bag would fly across the very spot that is measured.
            activity.gameView.flights.forget();
            Bitmap over=picture("3d-"+kind,1280,720,0);
            int middle=Color.alpha(over.getPixel(640,470)),edge=Color.alpha(over.getPixel(400,690));
            assertTrue("open around him "+kind+": "+middle+" "+edge,middle<(kind==0?95:40)&&edge>middle+15);
            if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
                IslandFrame frame=new IslandFrame();frame.lift=.35f;
                String state=frame.update(game,1000,.8f-(float)Math.PI,1,15);
                assertTrue(state.contains("\"lamp\":"+kind));
                try(FileOutputStream out=new FileOutputStream(new File(System.getProperty("crusoe.artifacts"),"night/3d-"+kind+".json")))
                    {out.write(state.getBytes(StandardCharsets.UTF_8));}
            }
        }
        game.hour=12;
        assertEquals(0,Color.alpha(picture("3d-nappal",1280,720,0).getPixel(640,470)));
    }

    @Test public void theTorchKeepsItsButton()throws Exception {
        GameView view=activity.gameView;
        view.updateWorldActions();
        assertTrue(view.worldActions.stream().noneMatch(a->a.tool()==GameView.SWITCH));
        game.expansion.torch=3;game.hour=22;
        view.updateWorldActions();
        assertEquals("Eloltás",view.worldActions.get(view.worldActions.size()-1).label());
        assertTrue("never the big button",ThumbControls.main(game,List.of(new GameView.WorldAction(GameView.SWITCH,-1,"Eloltás")))<0);
        float lit=light(picture("2d-eg",720,1280,0),250,620);
        activity.performWorldAction(view.worldActions.get(view.worldActions.size()-1));
        assertEquals(Exposure.NO_LIGHT,game.exposure.lamp());
        view.updateWorldActions();
        assertEquals("Meggyújtás",view.worldActions.get(view.worldActions.size()-1).label());
        for(int i=0;i<40;i++)picture("2d-eloltva",720,1280,0);
        assertTrue("dark again",light(picture("2d-eloltva",720,1280,0),250,620)<lit);
        picture("fekvo-eloltva",1560,720,0);
        activity.performWorldAction(view.worldActions.get(view.worldActions.size()-1));
        assertEquals(Exposure.TORCH,game.exposure.lamp());
        picture("fekvo-eg",1560,720,0);
    }

    @Test public void theTorchHasAButtonAtTheFire()throws Exception {
        game.inventory[Exposure.BRANCH]=1;game.inventory[Exposure.DRY_GRASS]=1;
        activity.gameView.updateWorldActions();
        assertNull(action("Fáklya"));
        game.objects[137*180+27]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        for(int i=0;i<4;i++)game.update(.1f,0,0);
        activity.gameView.updateWorldActions();
        assertNotNull(action("Főzés"));
        picture("2d-gomb",720,1280,0);
        activity.performWorldAction(action("Fáklya"));
        assertEquals(Exposure.TORCH,game.exposure.lamp());
        assertEquals(0,game.inventory[Exposure.BRANCH]);
        activity.gameView.updateWorldActions();
        assertNull(action("Fáklya"));
    }
    private GameView.WorldAction action(String label){
        for(GameView.WorldAction a:activity.gameView.worldActions)if(a.label().equals(label))return a;
        return null;
    }
    private static void set(Object owner,String name,Object value)throws Exception {
        var field=owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner,value);
    }
}
