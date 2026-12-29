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

    @Test public void aTorchIsLitFromTheBag(){
        game.hour=12;game.inventory[ExpansionCatalog.TORCH]=2;
        activity.inventory();
        tagged("inventory:"+ExpansionCatalog.TORCH).performClick();
        View light=button(activity.panels.top(),"Meggyújtom");
        assertTrue("at noon too",light.isEnabled());
        light.performClick();
        assertEquals(1,game.inventory[ExpansionCatalog.TORCH]);
        assertTrue(game.exposure.burning());
        activity.inventory();
        tagged("inventory:"+ExpansionCatalog.TORCH).performClick();
        assertFalse("one at a time",button(activity.panels.top(),"Meggyújtom").isEnabled());
        activity.panels.dismissAll();
        // Burned down in the dark: the button for the next one is there without a fire.
        game.hour=22;game.expansion.torch=0;
        view.updateWorldActions();
        activity.performWorldAction(view.worldActions.stream().filter(a->a.label().equals("Fáklya")).findFirst().orElseThrow());
        assertTrue(game.exposure.burning());
        assertEquals(0,game.inventory[ExpansionCatalog.TORCH]);
        // Its picture has something on it.
        android.graphics.Bitmap picture=android.graphics.Bitmap.createBitmap(64,64,android.graphics.Bitmap.Config.ARGB_8888);
        view.itemArt.draw(new android.graphics.Canvas(picture),ExpansionCatalog.TORCH,32,64,64,64);
        int drawn=0;
        for(int i=0;i<64*64;i++)if(picture.getPixel(i%64,i/64)>>>24>0)drawn++;
        assertTrue("drawn "+drawn,drawn>150&&drawn<2000);
    }

    @Test public void theInstrumentsHelpOnLand(){
        int tent=put(GameEngine.TENT_ITEM);
        assertFalse("no paper map",java.util.Arrays.stream(MapImages.marks(game)).anyMatch(t->t==tent));
        game.inventory[GameEngine.ISLAND_MAP_ITEM]=1;
        assertEquals("once",1,java.util.Arrays.stream(MapImages.marks(game)).filter(t->t==tent).count());
        activity.journal();
        assertNull(tagged("sextant"));
        activity.panels.dismissAll();
        game.inventory[Instruments.SEXTANT]=1;
        activity.journal();
        assertTrue(says(tagged("sextant"),"Szextánssal, holnap: 0–6 "));
        activity.panels.dismissAll();
        // The camp at the rim of the little map: only with the compass, and only when it is far.
        for(int i=0;i<game.objects.length;i++)if(game.objects[i]==18)game.objects[i]=0;
        int away=-1;
        for(int i=tent%180+40+tent/180*180;away<0&&i<game.objects.length;i++)if(game.passable(i%180,i/180)&&Math.hypot(i%180-tent%180,i/180-tent/180)>40)away=i;
        game.x=away%180+.5f;game.y=away/180+.5f;game.selected=-1;
        int[] without=little(),with;
        game.inventory[GameEngine.COMPASS_ITEM]=1;
        with=little();
        assertFalse("a mark at the rim",java.util.Arrays.equals(without,with));
        assertEquals(tent,Instruments.camp(game));
    }
    private int[] little(){
        android.graphics.Bitmap picture=android.graphics.Bitmap.createBitmap(720,1280,android.graphics.Bitmap.Config.ARGB_8888);
        view.hud.layout(720,1280,false);
        view.hud.minimap(new android.graphics.Canvas(picture),game,view.painted.current(game));
        int[] pixels=new int[720*1280];picture.getPixels(pixels,0,720,0,0,720,1280);
        return pixels;
    }

    @Test public void aSharkIsOnlyLookedAt(){
        put(GameEngine.SHARK_ITEM);
        assertNull(action("Vadászat"));
        activity.performWorldAction(action("Megnézés"));
        assertTrue(game.notice,game.notice.contains("Maradj távol"));
    }
}
