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

/** The living sea, the canoe, the hut and the challenge through the game's own windows and the action button. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SeaViewTest {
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
            File dir=new File(System.getProperty("crusoe.artifacts"),"sea");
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
    private void later(float seconds){for(float t=0;t<seconds;t+=.05f){game.food=game.water=game.health=100;game.update(.05f,0,0);}}
    private void page(String name)throws Exception{picture(activity.panels.top(),name,720,1280);}
    private void give(int[] cost){for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]+=cost[i+1];}

    @Test public void theCanoeIsFoundMendedAndSailed()throws Exception{
        game.day=5;later(1);
        Friday friday=game.homestead.friday;Canoe canoe=game.homestead.canoe;
        game.expansion.home[Friday.STEP]=Friday.BONFIRE;
        stand(friday.camp()+1);act();page("pentek-keres");press("Keressük meg együtt");
        assertEquals(Canoe.ASKED,canoe.step());
        stand(canoe.oar()+1);picture(view,"evezo-2d",720,1280);act();page("evezo");press("Tovább a kenuhoz");
        stand(canoe.hull()+1);picture(view,"roncs-2d",720,1280);act();page("roncs");press("Kimerjük a homokot");
        act();assertNull(button(activity.panels.top(),"A kenu közös javítása"));activity.panels.dismissAll();
        give(Canoe.COST);act();page("javitas");press("A kenu közös javítása");
        assertEquals(Canoe.MENDED,canoe.step());
        act();assertNull(button(activity.panels.top(),"Az első közös út"));activity.panels.dismissAll();
        game.day++;game.hour=11;picture(view,"kenu-2d",720,1280);act();page("elso-ut");press("Az első közös út");
        act();page("halaszat");activity.panels.dismissAll();
        stand(friday.camp()+1);act();page("pentek-dont");press("Tarts velem haza");
        assertTrue(canoe.leaves());
        act();press("Gyere velem a tutajra");assertTrue(canoe.aboard());
        act();press("Ez a te otthonod");assertTrue(canoe.stays()&&canoe.aboard());
        assertNull(activity.panels.top());
    }

    @Test public void theTurtleAndTheBottle()throws Exception{
        SeaLife sea=game.homestead.sea;
        game.day=5;game.hour=22;later(1);
        assertTrue(sea.turtle()>=0);
        stand(sea.turtle()+1);picture(view,"teknos-2d",720,1280);act();page("teknos");press("Csendben megvárom");
        int nest=sea.nest();assertTrue(nest>=0);
        game.day=11;game.hour=5;later(1);
        stand(nest+2);picture(view,"kikeles-2d",720,1280);
        game.hour=10;later(1);
        assertTrue(sea.bottle()>=0);
        stand(sea.bottle()+1);picture(view,"palack-2d",720,1280);act();page("palack");
        assertTrue(says(activity.panels.top(),"A kecskék megszöktek"));press("A levél eltétele");
        assertEquals(1,sea.letters());
        activity.journal();
        page("naplo");
        press("Palackposta · 1/10");
        page("levelek");
        assertTrue(says(activity.panels.top(),"A kecskék megszöktek"));
    }

    @Test public void theHutIsFurnishedPieceByPiece()throws Exception{
        int at=(int)game.y*180+(int)game.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&game.passable(t%180,t/180)&&game.objectAt(t)<0)place=t;
        game.objects[place]=(byte)(Exposure.HUT+1);
        later(1);
        act();frames(40);
        HutRoom room=game.homestead.room;
        assertTrue(room.inside());
        picture(view,"szoba-ures",720,1280);
        press("Berendezés",true);page("otthon-ures");
        for(int i=0;i<Hut.COUNT;i++){
            give(Hut.COSTS[i]);
            activity.panels.dismissAll();
            press("Berendezés",true);
            press("Elkészítem");
            assertTrue(i+": "+game.notice,game.homestead.hut.count()>=i+1);
        }
        page("otthon-kesz");
        assertEquals(Hut.COUNT,game.homestead.hut.count());
        assertNull(button(activity.panels.top(),"Elkészítem"));
        activity.panels.dismissAll();
        for(int[] size:new int[][]{{720,1280},{1280,720}}){
            picture(view,"szoba-"+size[0],size[0],size[1]);
        }
        room.x=5.5f;room.y=1.5f;
        press("Áthelyezés",true);
        assertTrue(room.held()>=0);
        picture(view,"szoba-kezben",720,1280);
        press("Mégsem",true);
        game.expansion.home[Friday.STEP]=Friday.HOUSED;
        game.day=4;game.hour=18.5f;
        picture(view,"szoba-este",720,1280);
        assertTrue(room.guest()>=0);
        room.x=room.guest()%7+.5f;room.y=room.guest()/7+.5f;
        press("Beszélgetés",true);page("vendeg");activity.panels.dismissAll();
        room.x=3.5f;room.y=4.4f;
        press("Kilépés",true);frames(40);
        assertFalse(room.inside());
        picture(view,"otthon-2d",720,1280);
    }
    @Test public void theDoorOfTheHutCloses()throws Exception{
        int at=(int)game.y*180+(int)game.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&game.passable(t%180,t/180)&&game.objectAt(t)<0)place=t;
        game.objects[place]=(byte)(Exposure.HUT+1);
        later(1);
        act();frames(40);
        HutRoom room=game.homestead.room;
        room.x=3.5f;room.y=4.4f;
        view.updateWorldActions();
        for(GameView.WorldAction action:view.worldActions)assertFalse("the 2D room has none",action.label().startsWith("Ajtó"));
        int others=view.worldActions.size();
        IslandRenderer island=new IslandRenderer(view);
        java.lang.reflect.Field alpha=IslandRenderer.class.getDeclaredField("overheadAlpha");
        alpha.setAccessible(true);alpha.setInt(island,0);view.island=island;
        try{
            view.updateWorldActions();
            assertEquals("no other button gives way",others+1,view.worldActions.size());
            assertEquals("Kilépés",view.worldActions.get(0).label());
            press("Ajtó becsukása",true);assertTrue(room.shut());
            press("Ajtó kinyitása",true);assertFalse(room.shut());
            press("Ajtó becsukása",true);
            press("Kilépés",true);assertFalse("it opens by itself",room.shut());
        }finally{view.island=null;}
        boolean was=Texts.english;
        Texts.english=true;
        try{assertEquals("Close door",Texts.t("Ajtó becsukása"));assertEquals("Open door",Texts.t("Ajtó kinyitása"));}
        finally{Texts.english=was;}
    }
    @Test public void theHangingLanternIsPutOutAndLit()throws Exception{
        int at=(int)game.y*180+(int)game.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&game.passable(t%180,t/180)&&game.objectAt(t)<0)place=t;
        game.objects[place]=(byte)(Exposure.HUT+1);
        game.expansion.sea[Hut.THINGS]=Hut.ALL;
        later(1);
        act();frames(40);
        HutRoom room=game.homestead.room;
        room.x=4.5f;room.y=3.4f;
        game.hour=12;view.updateWorldActions();
        int others=view.worldActions.size();
        for(GameView.WorldAction action:view.worldActions)assertFalse("not by day",action.label().startsWith("Lámpás"));
        game.hour=23;view.updateWorldActions();
        assertEquals("no other button gives way",others+1,view.worldActions.size());
        assertTrue(room.lit());
        picture(view,"lampas-eg",720,1280);
        press("Lámpás eloltása",true);assertFalse(room.lit());
        picture(view,"lampas-kioltva",720,1280);
        press("Lámpás meggyújtása",true);assertTrue(room.lit());
        boolean was=Texts.english;
        Texts.english=true;
        try{assertEquals("Put out lantern",Texts.t("Lámpás eloltása"));assertEquals("Light lantern",Texts.t("Lámpás meggyújtása"));}
        finally{Texts.english=was;}
    }
    @Test public void theHutIsClosedForTheNight()throws Exception{
        int at=(int)game.y*180+(int)game.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&game.passable(t%180,t/180)&&game.objectAt(t)<0)place=t;
        game.objects[place]=(byte)(Exposure.HUT+1);
        game.expansion.sea[Hut.THINGS]=Hut.ALL;
        later(1);
        game.hour=20;
        act();frames(40);
        HutRoom room=game.homestead.room;
        room.x=3.5f;room.y=4.4f;view.updateWorldActions();
        assertEquals("Kilépés",view.worldActions.get(0).label());
        int others=view.worldActions.size();
        game.hour=12;view.updateWorldActions();
        assertEquals("no other button gives way",others-1,view.worldActions.size());
        for(float hour:new float[]{20,12.5f}){
            game.hour=hour;String name=hour==20?"ejjel":"nappal";
            room.x=2.5f;room.y=1.4f;
            picture(view,"tabla-nyitva-"+name,720,1280);
            press("Zárás éjszakára",true);assertTrue(room.shutters()&&room.shut());
            assertTrue(room.lit());
            picture(view,"tabla-csukva-"+name,720,1280);
            if(hour==20){room.go();frames(40);assertFalse(room.inside());assertTrue(game.homestead.hut.closed());picture(view,"tabla-kint",720,1280);room.go();frames(40);assertTrue(room.shutters()&&!room.shut());room.x=2.5f;room.y=1.4f;}
            press("Ablakok kinyitása",true);assertFalse(room.shutters());
        }
        boolean was=Texts.english;
        Texts.english=true;
        try{assertEquals("Close for the night",Texts.t("Zárás éjszakára"));assertEquals("Open windows",Texts.t("Ablakok kinyitása"));}
        finally{Texts.english=was;}
    }
    @Test public void theTentIsARoomOfItsOwn()throws Exception{
        int at=(int)game.y*180+(int)game.x,place=-1;
        for(int t:new int[]{at+1,at-1,at+180,at-180})if(place<0&&game.passable(t%180,t/180)&&game.objectAt(t)<0)place=t;
        game.objects[place]=(byte)(GameEngine.TENT_ITEM+1);
        later(1);
        Hut tent=game.homestead.tent;
        press("Belépés",true);frames(40);
        HutRoom room=game.homestead.room;
        assertTrue(room.inside()&&room.tent());
        for(int i=0;i<Hut.COUNT;i++)if(tent.takes(i)){
            give(tent.cost(i));
            activity.panels.dismissAll();
            press("Berendezés",true);
            press("Elkészítem");
            assertTrue(i+": "+game.notice,tent.has(i));
        }
        assertTrue(says(activity.panels.top(),"3/3"));
        page("sator-kesz");
        activity.panels.dismissAll();
        picture(view,"sator",720,1280);
        room.x=2.4f;room.y=1.4f;
        press("Tároló",true);activity.panels.dismissAll();
        press("Áthelyezés",true);assertTrue(room.held()>=0);press("Mégsem",true);
        room.x=1.5f;room.y=.9f;
        press("Pihenés",true);assertTrue(says(activity.panels.top(),"2 perc"));activity.panels.dismissAll();
        room.y=3.4f;
        press("Kilépés",true);frames(40);
        assertFalse(room.inside());
    }
    @Test public void theJournalAndTheRecipesTellWhereThingsAre()throws Exception{
        activity.journal();
        press("Mit hol találok?");
        assertNotNull(activity.panels.top().findViewWithTag("hint:92"));
        page("mit-hol");
        activity.panels.top().findViewWithTag("hint-map:21").performClick();
        assertEquals(GameView.MAP,view.screen);
        view.closeMap();
        activity.crafting();
        activity.panels.top().findViewWithTag("recipe:94").performClick();
        assertNotNull(activity.panels.top().findViewWithTag("hint:13"));
        page("recept-tipp");
        activity.panels.dismissAll();
    }
    @Test public void theWordSavedIsShownForAMoment()throws Exception{
        activity.daySave.tick(0);
        activity.daySave.saved();
        picture(view,"mentve",720,1280);
        activity.daySave.saved();
        picture(view,"mentve-fekvo",1280,720);
        activity.daySave.tick(3);
        assertEquals(0,activity.daySave.shown(),0);
    }
    @Test public void theMapMarksTheBouldersToBlast()throws Exception{
        int anchor=23*180+105,south=19*180+156,north=18*180+156;
        assertTrue(marked(anchor)&&marked(south)&&!marked(north));
        view.openMap(-1);
        picture(view,"terkep-sziklak",720,1280);
        game.objects[south]=0;
        assertTrue(marked(north));
        game.objects[north]=0;game.objects[game.findObject(79)]=0;
        assertFalse(marked(north)||marked(anchor));
    }
    private boolean marked(int tile){
        for(int mark:MapImages.marks(game))if(mark==tile)return true;
        return false;
    }
    private void frames(int count){for(int i=0;i<count;i++)view.room.tick(.03f,0,0);}
    private void press(String label,boolean onScreen){
        view.updateWorldActions();
        for(GameView.WorldAction action:view.worldActions)if(action.label().equals(label)){activity.performWorldAction(action);return;}
        fail("no "+label+" among "+view.worldActions);
    }

    @Test public void theChallengeIsInTheJournal()throws Exception{
        game.day=9;game.hour=9;later(1);
        assertTrue(game.homestead.challenge.kind()>0);
        activity.journal();
        assertTrue(says(activity.panels.top(),"Napi kihívás"));
        assertTrue(says(activity.panels.top(),"0/"+game.homestead.challenge.goal()));
        page("kihivas");
    }

    @Test public void companyBesideTheRaftIsDrawn()throws Exception{
        java.lang.reflect.Field afloat=GameEngine.class.getDeclaredField("afloat");afloat.setAccessible(true);
        int sea=-1;
        for(int t=20*180;t<160*180&&sea<0;t++){
            boolean deep=t%180>10&&t%180<168;
            for(int y=-5;deep&&y<=5;y++)for(int x=-5;x<=5;x++)deep&=game.waterTile(t%180+x,t/180+y);
            if(deep)sea=t;
        }
        later(1);afloat.set(game,true);stand(sea);
        game.expansion.sea[Canoe.PLAN]=Canoe.ABOARD;
        later(14);assertEquals(SeaLife.DOLPHINS,game.homestead.sea.company());
        picture(view,"delfinek-2d",720,1280);
        for(int i=0;i<90&&game.homestead.sea.company()!=SeaLife.FIN;i++){game.hour=21;later(1);}
        later(3);picture(view,"capauszony-2d",720,1280);
        assertEquals(SeaLife.FIN,game.homestead.sea.company());
    }
}
