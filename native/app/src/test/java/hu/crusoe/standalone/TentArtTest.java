package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import java.io.*;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;

/** The tent from the inside in 2D: its things, its light, and that nothing is painted twice. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TentArtTest {
    private static final int N=HutRoom.TENT_WIDE, WIDE=720, HIGH=1560;
    private static final int[] THINGS={HutRoom.BED,HutRoom.SHELF,HutRoom.LAMP};
    private TentArt art;
    private GameEngine game;
    private HutRoom room;
    private PlayerArt player;
    private int calls;

    @Before public void begin()throws Exception {
        try(InputStream in=new FileInputStream("src/main/assets/world.pack")){game=new GameEngine(new GameData(in));}
        art=new TentArt(RoomArtTest.world());
        player=new PlayerArt(atlas("robinson.png"),atlas("robinson-clothing.png"),atlas("satchel.png"));
        room=game.homestead.room;room.beside(game.homestead.tent);assertTrue(room.tent());
        Field inside=HutRoom.class.getDeclaredField("inside");inside.setAccessible(true);inside.setBoolean(room,true);
        game.day=3;game.hour=11;game.expansion.weatherOverride=WeatherSystem.SUNNY;furnish(Hut.TENT_ALL);room.x=1.5f;room.y=2.6f;
    }
    private static Bitmap atlas(String name)throws IOException {try(InputStream in=new FileInputStream("src/main/assets/art/"+name)){return BitmapFactory.decodeStream(in);}}
    private void furnish(int things){game.expansion.sea[Hut.TENT_THINGS]=things;}
    private void place(int thing,int col,int row,int turn){game.expansion.sea[HutRoom.field(true,thing)]=1+(row*N+col)*4+turn;}
    private Bitmap draw(int wide,int high,float clock){
        Bitmap b=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);calls=0;
        art.draw(c,room,game,wide,high,clock,()->{calls++;player.walk(c,game,0,0);});
        assertEquals("the hero is drawn once",1,calls);
        assertEquals("the canvas is as it was",1,c.getSaveCount());
        return b;
    }
    private static int differ(Bitmap a,Bitmap b){
        int w=a.getWidth(),n=0;int[] p=new int[w],q=new int[w];
        for(int y=0;y<a.getHeight();y++){a.getPixels(p,0,w,0,y,w,1);b.getPixels(q,0,w,0,y,w,1);
            for(int x=0;x<w;x++)if(Math.abs((p[x]>>16&255)-(q[x]>>16&255))+Math.abs((p[x]>>8&255)-(q[x]>>8&255))+Math.abs((p[x]&255)-(q[x]&255))>24)n++;}
        return n;
    }
    private static int spot(Bitmap b,float x,float y){float s=TentArt.size(b.getWidth(),b.getHeight());return b.getPixel(Math.round(b.getWidth()/2f+(x-150)*s),Math.round(TentArt.top(b.getHeight(),b.getWidth())+y*s));}
    /** Mean of a square around that point of the tent, 0 to 255, or warm: red less blue. */
    private static float mean(Bitmap b,float x,float y,boolean warm){
        long sum=0;int n=0;for(int j=-9;j<10;j++)for(int i=-9;i<10;i++){int k=spot(b,x+i,y+j);sum+=warm?Color.red(k)-Color.blue(k):(Color.red(k)+Color.green(k)+Color.blue(k))/3;n++;}
        return (float)sum/n;
    }

    @org.junit.Before public void openArt(){Painted.open(org.robolectric.RuntimeEnvironment.getApplication());}
    @Test public void everyPieceIsSeenInEveryTurn(){
        for(int thing:THINGS){
            furnish(0);Bitmap empty=draw(WIDE,HIGH,0);furnish(1<<thing);Bitmap last=null;
            for(int turn=0;turn<4;turn++){
                place(thing,1,1,turn);Bitmap now=draw(WIDE,HIGH,0);
                assertTrue(thing+" is not seen in turn "+turn,differ(empty,now)>900);
                if(last!=null&&thing!=HutRoom.LAMP)assertTrue(thing+" does not turn to "+turn,differ(last,now)>400);
                last=now;
            }
        }
    }
    @Test public void whatHeCarriesIsGreenOrRed(){
        furnish(1<<HutRoom.SHELF);place(HutRoom.SHELF,0,0,0);room.x=1.5f;room.y=1.5f;game.face(1,0);
        Bitmap without=draw(WIDE,HIGH,0);room.lift(HutRoom.SHELF);assertTrue(room.fits());
        Bitmap good=draw(WIDE,HIGH,0);assertTrue(differ(without,good)>1500);assertTrue(tint(good)>0);
        room.y=2.6f;game.face(0,1);assertFalse("the door stays free",room.fits());assertTrue(tint(draw(WIDE,HIGH,0))<0);
        room.letGo();
    }
    /** Green less red along the front of the cell he looks at. */
    private float tint(Bitmap b){
        int at=room.place(room.held())/4;long sum=0;for(int i=8;i<92;i++){int k=spot(b,at%N*100+i,at/N*82+78);sum+=Color.green(k)-Color.red(k);}return sum;
    }
    @Test public void heIsBehindWhatStandsBeforeHim(){
        furnish(1<<HutRoom.SHELF);place(HutRoom.SHELF,0,2,0);
        room.x=2.5f;room.y=1;int chest=spot(draw(WIDE,HIGH,0),50,2*82-12);
        room.x=.5f;room.y=1.8f;assertEquals("he is hidden by it",Color.red(chest),Color.red(spot(draw(WIDE,HIGH,0),50,2*82-12)),14);
        room.y=3.4f;Bitmap before=draw(WIDE,HIGH,0);room.x=2.5f;assertTrue("he stands before it",differ(before,draw(WIDE,HIGH,0))>2000);
    }
    @Test public void lightFollowsTheHourTheWeatherAndTheLamp(){
        furnish(0);room.x=.4f;room.y=3.6f;Bitmap noon=draw(WIDE,HIGH,0);float day=mean(noon,220,200,false),blue=mean(noon,220,200,true);
        assertTrue("the cloth lets the light in",mean(noon,110,-110,false)>day);
        game.hour=18.3f;assertTrue("the evening is golden",mean(draw(WIDE,HIGH,0),220,200,true)>blue);
        game.hour=11;game.expansion.weatherOverride=WeatherSystem.RAIN;Bitmap wet=draw(WIDE,HIGH,0);assertTrue("rain dims it",mean(wet,220,200,false)<day);
        Bitmap later=draw(WIDE,HIGH,.31f);int drops=0;for(int x=60;x<240;x++)for(int y=-150;y<0;y++)if(spot(wet,x,y)!=spot(later,x,y))drops++;assertTrue("drops run down the cloth",drops>60);
        game.expansion.weatherOverride=WeatherSystem.SUNNY;game.hour=23.5f;float night=mean(draw(WIDE,HIGH,0),220,200,false);assertTrue("night "+night+" of "+day,night<day*.6f);
        furnish(1<<HutRoom.LAMP);place(HutRoom.LAMP,1,1,0);assertTrue(room.lit());Bitmap lit=draw(WIDE,HIGH,0);
        assertTrue("the lantern lights it",mean(lit,220,200,false)>night*1.5f);assertTrue("and is warm",mean(lit,220,200,true)>20);
        furnish(0);game.expansion.torch=2;room.x=.5f;room.y=3;Bitmap torch=draw(WIDE,HIGH,0);assertTrue("the torch lights around him",mean(torch,110,250,false)>mean(torch,270,60,false)*1.2f);
    }
    /** Everything the art holds on to. */
    private static Set<Object> kept(Object from)throws Exception {
        Set<Object> all=Collections.newSetFromMap(new IdentityHashMap<>());
        for(Class<?> k=from.getClass();k!=Object.class;k=k.getSuperclass())for(Field f:k.getDeclaredFields()){
            f.setAccessible(true);if(java.lang.reflect.Modifier.isStatic(f.getModifiers()))continue;Object v=f.get(from);
            if(v instanceof Bitmap||v instanceof RoomPieces.Piece||v instanceof Shader)all.add(v);
            else if(v instanceof Object[])for(int i=0;i<Array.getLength(v);i++)if(Array.get(v,i)!=null)all.add(Array.get(v,i));
        }
        return all;
    }
    @Test public void nothingIsPaintedAgainWhileHeWalks()throws Exception {
        game.hour=20.2f;game.expansion.torch=3;game.expansion.weatherOverride=WeatherSystem.RAIN;
        draw(WIDE,HIGH,1);Set<Object> first=kept(art);assertTrue(first.size()>10);
        for(int i=0;i<40;i++){room.x=.4f+i*.05f;room.y=1.2f+i*.05f;draw(WIDE,HIGH,i*.11f);}
        Set<Object> later=kept(art);later.removeAll(first);assertTrue("made again: "+later,later.isEmpty());
    }

    // ---- pictures for the eye, only when CRUSOE_STORE_SHOTS is set

    private void shot(String name,int wide,int high,float clock)throws IOException {save(draw(wide,high,clock),name);}
    private static void save(Bitmap b,String name)throws IOException {
        if(System.getenv("CRUSOE_STORE_SHOTS")==null)return;
        File dir=new File(System.getProperty("crusoe.artifacts"),"tent");dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    @Test public void pictures()throws Exception {
        game.face(0,1);room.x=1.6f;room.y=3.1f;
        shot("day",720,1560,1);shot("day-wide",1560,720,1);
        furnish(0);shot("empty",720,1560,1);shot("empty-wide",1560,720,1);furnish(Hut.TENT_ALL);
        game.hour=18.3f;shot("evening",720,1560,5);shot("evening-wide",1560,720,5);
        game.hour=23.4f;shot("night",720,1560,1);shot("night-wide",1560,720,1);
        furnish(5);shot("dark-wide",1560,720,1);game.expansion.torch=3;shot("torch-wide",1560,720,1);game.expansion.torch=0;furnish(Hut.TENT_ALL);
        game.hour=13;game.expansion.weatherOverride=WeatherSystem.RAIN;shot("rain",720,1560,1.3f);shot("rain-wide",1560,720,1.3f);
        game.expansion.weatherOverride=WeatherSystem.SUNNY;game.hour=8;
        place(HutRoom.BED,2,0,1);place(HutRoom.SHELF,0,2,3);place(HutRoom.LAMP,2,1,0);room.x=1.5f;room.y=2.4f;shot("other-wide",1560,720,1);
        place(HutRoom.BED,2,3,2);place(HutRoom.SHELF,0,1,2);place(HutRoom.LAMP,0,1,0);room.x=.5f;room.y=.9f;shot("third-wide",1560,720,1);
        place(HutRoom.BED,0,1,3);place(HutRoom.SHELF,2,3,1);place(HutRoom.LAMP,1,0,0);room.x=1.5f;room.y=3.4f;game.face(0,-1);shot("fourth-wide",1560,720,1);
        for(int thing:THINGS)game.expansion.sea[HutRoom.field(true,thing)]=0;
        room.x=1.5f;room.y=2.6f;game.face(1,0);room.lift(HutRoom.SHELF);assertTrue(room.fits());shot("held",720,1560,1);
        game.face(0,1);room.lift(HutRoom.BED);assertFalse(room.fits());shot("held-bad",720,1560,1);room.letGo();
        Bitmap sheet=Bitmap.createBitmap(2020,1830,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(sheet);c.drawColor(0xff17393a);SeaArt sea=new SeaArt();
        for(int i=0;i<6;i++){c.save();c.translate(5+i%2*1010,5+i/2*457);sea.scene(c,SeaArt.TENT,new int[]{0,13,1,4,8,5}[i],1000,450);c.restore();}
        c.translate(5,1376);sea.scene(c,SeaArt.TENT,13,480,190);save(sheet,"scenes");
    }
    /** How long a frame takes here, printed for the eye. */
    @Test public void frames(){
        game.hour=20.6f;game.expansion.torch=3;game.expansion.weatherOverride=WeatherSystem.STORM;Bitmap b=Bitmap.createBitmap(1560,720,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Runnable none=()->{};
        long made=System.nanoTime();art.draw(c,room,game,1560,720,0,none);made=System.nanoTime()-made;
        for(int i=0;i<60;i++)art.draw(c,room,game,1560,720,i*.016f,none);
        long begun=System.nanoTime();for(int i=0;i<200;i++){room.x=.4f+i*.01f;art.draw(c,room,game,1560,720,i*.016f,none);}
        float walk=(System.nanoTime()-begun)/200e6f;
        // Only what the game itself does for a frame, without filling the picture.
        Picture list=new Picture();begun=System.nanoTime();for(int i=0;i<200;i++){room.x=.4f+i*.01f;art.draw(list.beginRecording(1560,720),room,game,1560,720,i*.016f,none);list.endRecording();}
        System.out.printf(Locale.ROOT,"tent: first %.0f ms, frame %.2f ms, recording %.2f ms%n",made/1e6f,walk,(System.nanoTime()-begun)/200e6f);
    }
}
