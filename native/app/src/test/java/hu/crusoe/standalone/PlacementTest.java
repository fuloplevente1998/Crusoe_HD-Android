package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import java.io.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** Buttons of placed camp gear, and choosing the tile where something is set down. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PlacementTest {
    private static final int SPIT=GameEngine.ROASTING_SPIT_ITEM, TENT=GameEngine.TENT_ITEM, FIRE=GameEngine.CAMPFIRE_ITEM;

    private GameActivity start(){
        RuntimeEnvironment.getApplication().getSharedPreferences("game-settings",0).edit().putString("language","hu").putBoolean("view3d",false).putBoolean("firstDayDone",true)
            .putBoolean("twoHandedControls",false).commit();
        GameActivity activity=Robolectric.buildActivity(GameActivity.class).setup().get();
        activity.start(false);
        GameEngine game=activity.engine;
        // Open ground: every one of the eight tiles around him is a free plot.
        for(int tile=0;tile<game.objects.length;tile++){
            game.x=tile%180+.5f;game.y=tile/180+.5f;
            if(game.passable(tile%180,tile/180)&&game.buildingSites().length==8&&game.interactionTarget()<0)break;
        }
        assertEquals(8,game.buildingSites().length);
        activity.gameView.centerCamera();
        render(activity);
        return activity;
    }
    private Bitmap render(GameActivity activity){
        GameView view=activity.gameView;
        view.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1280,View.MeasureSpec.EXACTLY));
        view.layout(0,0,720,1280);
        Bitmap bitmap=Bitmap.createBitmap(720,1280,Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bitmap));
        return bitmap;
    }
    private void tap(GameActivity activity,float x,float y){
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            long now=android.os.SystemClock.uptimeMillis();
            MotionEvent event=MotionEvent.obtain(now,now,action,x,y,0);
            activity.gameView.onTouchEvent(event);
            event.recycle();
        }
        render(activity);
    }
    private void tapTile(GameActivity activity,int tile){
        GameEngine game=activity.engine;
        tap(activity,360+(tile%180+.5f-game.x)*48,1280*.49f+(tile/180+.5f-game.y)*48);
    }
    private void confirm(GameActivity activity){tap(activity,500,1112);}
    private void cancel(GameActivity activity){tap(activity,328,1112);}
    private android.widget.Button button(View view,String text){
        if(view instanceof android.widget.Button b&&text.equals(b.getText().toString()))return b;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            android.widget.Button found=button(group.getChildAt(i),text);
            if(found!=null)return found;
        }
        return null;
    }
    private void press(GameActivity activity,String tag,String text){
        assertTrue(activity.panels.top().findViewWithTag(tag).performClick());
        assertTrue(button(activity.panels.top(),text).performClick());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        render(activity);
    }
    private List<String> labels(GameActivity activity){
        render(activity);
        List<String> labels=new ArrayList<>();
        for(GameView.WorldAction action:activity.gameView.worldActions)labels.add(action.label());
        return labels;
    }
    private GameEngine saved(GameActivity activity)throws IOException {
        GameEngine saved=new GameEngine(activity.data);
        saved.load(activity.localBackup().primary());
        return saved;
    }
    private void saveShot(String name,Bitmap bitmap)throws IOException {
        File out=new File("build/reports/"+name+".png");
        out.getParentFile().mkdirs();
        try(OutputStream stream=new FileOutputStream(out)){bitmap.compress(Bitmap.CompressFormat.PNG,100,stream);}
    }

    @Test public void everyPieceOfCampGearHasOneButtonOfEachKind(){
        GameActivity activity=start();
        GameEngine game=activity.engine;
        int tile=game.buildingSites()[4];
        for(int item=0;item<activity.data.items.length;item++){
            if(!BuildingGround.standsOnBuildingGround(item))continue;
            game.objects[tile]=(byte)(item+1);
            List<String> labels=labels(activity);
            String name=activity.data.items[item].name+" "+labels;
            assertEquals(name,new HashSet<>(labels).size(),labels.size());
            assertEquals(name,GameEngine.isMovableCampItem(item),labels.contains("Felvétel"));
            assertEquals(name,item==TENT,labels.contains("Sátor bontása"));
        }
    }

    /** A "Felvétel" button on anything found on the four maps really picks it up. */
    @Test public void pickUpIsOnlyOfferedWhereItWorks(){
        GameActivity activity=start();
        GameEngine game=activity.engine;
        int tile=game.buildingSites()[4];
        Set<Integer> found=new TreeSet<>();
        for(byte[] world:new byte[][]{game.objects,DriftwoodCove.initialObjects(),QuietReef.initialObjects(),FogIsland.initialObjects()})
            for(byte object:world)if(object!=0)found.add((object&255)-1);
        assertTrue(found.size()>20);
        List<String> broken=new ArrayList<>();
        for(int item:found){
            if(item==GameEngine.PLACEHOLDER_ITEM)continue;
            game.objects[tile]=(byte)(item+1);
            game.selected=tile;
            render(activity);
            boolean offered=false;
            for(GameView.WorldAction action:activity.gameView.worldActions)
                offered|=action.tool()==GameView.INTERACT&&action.target()==tile&&action.label().equals("Felvétel");
            if(!offered)continue;
            int tool=activity.data.items[item].attributes[0];
            if(tool>0)game.inventory[tool]=1;
            game.energy=100;
            int before=game.inventory[item];
            String result=game.interact();
            if(game.inventory[item]!=before+1||game.objectAt(tile)>=0)broken.add(item+" "+activity.data.items[item].name+": "+result);
        }
        assertEquals(List.of(),broken);
    }

    @Test public void theSpitIsPickedUpWithItsOnlyPickUpButton(){
        GameActivity activity=start();
        GameEngine game=activity.engine;
        int[] sites=game.buildingSites();
        game.objects[sites[4]]=(byte)(SPIT+1);
        game.selected=sites[4];
        assertEquals("Felvétel",labels(activity).get(0));
        // A fire he can reach from here lets him cook beside the spit.
        game.objects[sites[3]]=(byte)(FIRE+1);
        List<String> labels=labels(activity);
        assertEquals("Felvétel",labels.get(0));
        assertTrue(labels.toString(),labels.contains("Főzés"));
        int before=game.inventory[SPIT];
        tap(activity,500,1112);
        assertEquals(before+1,game.inventory[SPIT]);
        assertEquals(-1,game.objectAt(sites[4]));
    }

    @Test public void gearIsSetDownOnTheTappedTile()throws Exception {
        GameActivity activity=start();
        GameEngine game=activity.engine;
        game.inventory[SPIT]=1;
        activity.inventory();
        press(activity,"inventory:"+SPIT,"Lerakás");
        assertNull(activity.panels.top());
        assertNotNull(activity.gameView.placement);
        assertEquals(List.of("Ide teszem","Mégsem"),labels(activity));
        assertEquals("Choosing changes nothing yet",1,game.inventory[SPIT]);
        for(int tile:game.buildingSites()){
            tapTile(activity,tile);
            assertEquals(tile,activity.gameView.placement.tile());
            assertTrue("A tap must not send him walking",game.route.isEmpty());
        }
        int picked=game.buildingSites()[1],far=picked-3*180;
        tapTile(activity,picked);
        tapTile(activity,far);
        assertEquals("A tile out of reach leaves the choice",picked,activity.gameView.placement.tile());
        saveShot("placement-2d",render(activity));
        confirm(activity);
        assertNull(activity.gameView.placement);
        assertEquals(SPIT,game.objectAt(picked));
        assertEquals(0,game.inventory[SPIT]);
        GameEngine saved=saved(activity);
        assertEquals(SPIT,saved.objectAt(picked));
        assertEquals(0,saved.inventory[SPIT]);
    }

    @Test public void cancellingKeepsTheTentInTheBag(){
        GameActivity activity=start();
        GameEngine game=activity.engine;
        game.inventory[TENT]=1;
        byte[] before=game.objects.clone();
        activity.inventory();
        press(activity,"inventory:"+TENT,"Felállítás");
        cancel(activity);
        assertNull(activity.gameView.placement);
        activity.inventory();
        press(activity,"inventory:"+TENT,"Felállítás");
        activity.onBackPressed();
        assertNull("Back leaves the choice, not the game",activity.panels.top());
        assertNull(activity.gameView.placement);
        assertEquals(1,game.inventory[TENT]);
        assertArrayEquals(before,game.objects);
    }

    @Test public void buildingsAreCraftedOnTheChosenTile()throws Exception {
        GameActivity activity=start();
        GameEngine game=activity.engine;
        GameData.Recipe recipe=activity.data.recipe(TENT);
        for(int[] part:recipe.ingredients)game.inventory[part[0]]=part[1];
        for(int[] tool:recipe.tools)game.inventory[tool[0]]+=tool[1];
        activity.crafting();
        press(activity,"recipe:"+TENT,"Elkészítés");
        assertNull(activity.panels.top());
        for(int[] part:recipe.ingredients)assertTrue("Nothing is used before he confirms",game.inventory[part[0]]>=part[1]);
        int picked=game.buildingSites()[6];
        tapTile(activity,picked);
        confirm(activity);
        assertEquals(TENT,game.objectAt(picked));
        for(int[] part:recipe.ingredients)assertEquals(0,game.inventory[part[0]]);
        assertEquals(TENT,saved(activity).objectAt(picked));
    }

    @Test public void theChoiceFollowsHimAndEndsWithTheItem()throws Exception {
        GameActivity activity=start();
        GameEngine game=activity.engine;
        game.inventory[SPIT]=1;
        activity.inventory();
        press(activity,"inventory:"+SPIT,"Lerakás");
        // Without a tap it stays ahead of him, whichever way he faces.
        for(game.direction=0;game.direction<4;game.direction++){
            double turn=game.playerFacing()*Math.PI/4;
            int tile=activity.gameView.placement.tile();
            assertEquals(Math.round(Math.cos(turn)),tile%180-(int)game.x);
            assertEquals(Math.round(Math.sin(turn)),tile/180-(int)game.y);
        }
        game.direction=0;
        org.json.JSONArray place=frame(activity,activity.gameView.placement);
        assertEquals(SPIT,place.getInt(0));
        assertEquals(activity.gameView.placement.tile(),place.getInt(1));
        assertEquals(2+8,place.length());
        assertNull(frame(activity,null));
        // The engine refuses a tile that is not beside him.
        assertFalse(game.placeItem(SPIT,game.buildingSites()[0]-180,()->fail("Must not save")));
        assertThrows(IOException.class,()->game.placeItem(SPIT,game.buildingSites()[0],()->{throw new IOException();}));
        assertEquals(1,game.inventory[SPIT]);
        game.inventory[SPIT]=0;
        render(activity);
        assertNull(activity.gameView.placement);
    }
    private org.json.JSONArray frame(GameActivity activity,Placement placement)throws Exception {
        IslandFrame frame=new IslandFrame();
        frame.placement=placement;
        return new org.json.JSONObject(frame.update(activity.engine,0,0,1,15)).optJSONArray("place");
    }
}
