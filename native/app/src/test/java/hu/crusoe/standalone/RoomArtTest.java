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

/** The hut from the inside in 2D: its furniture, its light, and that nothing is painted twice. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RoomArtTest {
    private static final int N=HutRoom.WIDE, WIDE=720, HIGH=1560;
    private RoomArt art;
    private GameEngine game;
    private HutRoom room;
    private PlayerArt player;
    private int calls;

    @Before public void begin()throws Exception {
        try(InputStream in=new FileInputStream("src/main/assets/world.pack")){game=new GameEngine(new GameData(in));}
        art=new RoomArt(world());
        player=new PlayerArt(atlas("robinson.png"),atlas("robinson-clothing.png"),atlas("satchel.png"));
        room=game.homestead.room;
        Field inside=HutRoom.class.getDeclaredField("inside");inside.setAccessible(true);inside.setBoolean(room,true);
        game.day=3;game.hour=11;game.expansion.weatherOverride=WeatherSystem.SUNNY;furnish(Hut.ALL);
    }
    /** The ground, the plants and the things of the map, as GameView has them. */
    static RoomWorld world()throws IOException {
        android.content.Context context=org.robolectric.RuntimeEnvironment.getApplication();Bitmap objects=ItemArt.loadB64(context,"objects");
        return new RoomWorld(atlas("terrain.png"),objects,new ItemArt(context,objects));
    }
    private static Bitmap atlas(String name)throws IOException {try(InputStream in=new FileInputStream("src/main/assets/art/"+name)){return BitmapFactory.decodeStream(in);}}
    private void furnish(int things){game.expansion.sea[Hut.THINGS]=things;}
    private void place(int thing,int col,int row,int turn){game.expansion.sea[HutRoom.PLACES+thing]=1+(row*N+col)*4+turn;}
    private void friday(int day){game.expansion.home[Friday.STEP]=Friday.BONFIRE;game.day=day;}
    private Bitmap draw(int wide,int high,float clock){
        Bitmap b=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        calls=0;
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
    /** Mean of a square around a cell, 0 to 255, or warm: red less blue. */
    private static float mean(Bitmap b,float col,float row,boolean warm){
        float s=RoomArt.size(b.getWidth(),b.getHeight()),left=b.getWidth()/2f-350*s,top=RoomArt.top(b.getHeight(),b.getWidth());
        int x=Math.round(left+col*100*s),y=Math.round(top+row*82*s),n=0;long sum=0;
        for(int j=-9;j<10;j++)for(int i=-9;i<10;i++){int k=b.getPixel(x+i,y+j);sum+=warm?Color.red(k)-Color.blue(k):(Color.red(k)+Color.green(k)+Color.blue(k))/3;n++;}
        return (float)sum/n;
    }

    @Test public void everyPieceIsSeenInEveryTurn(){
        for(int thing=0;thing<Hut.COUNT;thing++){
            furnish(0);Bitmap empty=draw(WIDE,HIGH,0);furnish(1<<thing);Bitmap last=null;
            for(int turn=0;turn<4;turn++){
                if(thing==HutRoom.TROPHIES){int[][] walls={{3,0},{6,1},{3,4},{0,3}};place(thing,walls[turn][0],walls[turn][1],turn);}
                else place(thing,3,2,turn);
                if(thing==HutRoom.TROPHIES&&turn==2)place(thing,0,4,2);
                Bitmap now=draw(WIDE,HIGH,0);
                assertTrue(thing+" is not seen in turn "+turn,differ(empty,now)>600);
                if(last!=null&&thing!=HutRoom.LAMP)assertTrue(thing+" does not turn to "+turn,differ(last,now)>400);
                last=now;
            }
        }
    }
    @Test public void whatHeCarriesIsGreenOrRed(){
        furnish(1<<HutRoom.TABLE);place(HutRoom.TABLE,1,1,0);room.x=3.5f;room.y=2.6f;game.face(0,1);
        Bitmap without=draw(WIDE,HIGH,0);room.lift(HutRoom.TABLE);assertTrue(room.fits());
        Bitmap good=draw(WIDE,HIGH,0);assertTrue(differ(without,good)>1500);
        assertTrue(tint(good)>0);
        room.y=3.6f;assertFalse("the door stays free",room.fits());assertTrue(tint(draw(WIDE,HIGH,0))<0);
        room.letGo();
    }
    /** Green less red over the place he looks at. */
    private float tint(Bitmap b){
        float s=RoomArt.size(WIDE,HIGH),left=360-350*s,top=RoomArt.top(HIGH,WIDE);int at=room.place(room.held())/4;long sum=0;
        for(int i=8;i<92;i++){int k=b.getPixel(Math.round(left+(at%N*100+i)*s),Math.round(top+(at/N*82+77)*s));sum+=Color.green(k)-Color.red(k);}
        return sum;
    }
    @Test public void heIsBehindWhatStandsBeforeHim(){
        furnish(1<<HutRoom.SHELF);place(HutRoom.SHELF,3,2,2);
        float s=RoomArt.size(WIDE,HIGH);int x=Math.round(360),y=Math.round(RoomArt.top(HIGH,WIDE)+(2*82-20)*s);
        room.x=.6f;room.y=3.5f;int shelf=draw(WIDE,HIGH,0).getPixel(x,y);
        room.x=3.5f;room.y=1.72f;assertEquals("he is hidden by it",Color.red(shelf),Color.red(draw(WIDE,HIGH,0).getPixel(x,y)),12);
        room.y=3.4f;assertTrue("he stands before it",differ(draw(WIDE,HIGH,0),withHeroAway())>2000);
    }
    private Bitmap withHeroAway(){float x=room.x;room.x=.6f;Bitmap b=draw(WIDE,HIGH,0);room.x=x;return b;}
    @Test public void lightFollowsTheHourTheWeatherAndTheLamp(){
        furnish(0);float day=mean(draw(WIDE,HIGH,0),3.5f,2.5f,false);
        float blue=mean(draw(WIDE,HIGH,0),3.5f,2.5f,true);
        game.hour=18.3f;assertTrue("the evening is golden",mean(draw(WIDE,HIGH,0),3.5f,2.5f,true)>blue);
        game.hour=11;game.expansion.weatherOverride=WeatherSystem.RAIN;float rain=mean(draw(WIDE,HIGH,0),3.5f,2.5f,false);assertTrue("rain dims it",rain<day);
        assertTrue("rain falls",differ(draw(WIDE,HIGH,0),draw(WIDE,HIGH,.31f))>60);
        game.expansion.weatherOverride=WeatherSystem.SUNNY;game.hour=23.5f;float night=mean(draw(WIDE,HIGH,0),3.5f,2.5f,false);assertTrue("night "+night+" of "+day,night<day*.6f);
        furnish(1<<HutRoom.LAMP);place(HutRoom.LAMP,3,2,0);assertTrue(room.lit());Bitmap lit=draw(WIDE,HIGH,0);
        assertTrue("the lantern lights it",mean(lit,2.8f,3.2f,false)>night*1.5f);assertTrue("and is warm",mean(lit,2.8f,3.2f,true)>20);
        furnish(0);game.expansion.torch=2;room.x=1.5f;room.y=3;assertTrue("the torch lights around him",mean(draw(WIDE,HIGH,0),2.3f,3.2f,false)>mean(draw(WIDE,HIGH,0),6.3f,3.2f,false)*1.3f);
    }
    @Test public void fridayLettersAndMedalsAreSeen(){
        game.hour=18;friday(3);Bitmap alone=draw(WIDE,HIGH,0);friday(4);assertTrue(room.guest()>=0);
        assertTrue("Friday sits there",differ(alone,draw(WIDE,HIGH,5))>1200);
        friday(3);game.hour=11;Bitmap bare=draw(WIDE,HIGH,0);
        game.expansion.sea[SeaLife.LETTERS]=0xf;assertTrue(differ(bare,draw(WIDE,HIGH,0))>40);
        game.expansion.sea[SeaLife.LETTERS]=0;game.expansion.home[Homestead.MEDALS]=0x3ff;assertTrue(differ(bare,draw(WIDE,HIGH,0))>40);
        // The same number of medals: what differs is the catch below the board.
        game.expansion.home[Homestead.MEDALS]=1;Bitmap one=draw(WIDE,HIGH,0);
        game.expansion.home[Homestead.MEDALS]=1<<2;assertTrue("the first catch hangs there",differ(one,draw(WIDE,HIGH,0))>40);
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
        game.hour=20.2f;friday(4);game.expansion.torch=3;game.expansion.weatherOverride=WeatherSystem.RAIN;
        draw(WIDE,HIGH,1);draw(WIDE,HIGH,4.15f);room.x=2;Set<Object> first=kept(art);assertTrue(first.size()>12);
        for(int i=0;i<40;i++){room.x=1+i*.12f;room.y=2.2f+i*.05f;draw(WIDE,HIGH,i*.11f);}
        Set<Object> later=kept(art);later.removeAll(first);assertTrue("made again: "+later,later.isEmpty());
    }

    // ---- pictures for the eye, only when CRUSOE_STORE_SHOTS is set

    private void shot(String name,int wide,int high,float clock)throws IOException {
        Bitmap b=draw(wide,high,clock);if(System.getenv("CRUSOE_STORE_SHOTS")==null)return;
        File dir=new File(System.getProperty("crusoe.artifacts"),"room");dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    @Test public void pictures()throws Exception {
        game.expansion.sea[SeaLife.LETTERS]=0x3f;game.expansion.home[Homestead.MEDALS]=0x7ff;
        room.x=3.4f;room.y=3.4f;game.face(0,1);
        shot("day",720,1560,1);shot("day-wide",1560,720,1);
        game.expansion.home[Homestead.MEDALS]=0xfffff;shot("kept",720,1560,1);shot("kept-wide",1560,720,1);game.expansion.home[Homestead.MEDALS]=0x7ff;
        furnish(0);shot("empty",720,1560,1);shot("empty-wide",1560,720,1);furnish(Hut.ALL);
        game.hour=18.3f;friday(4);shot("evening",720,1560,5);shot("evening-wide",1560,720,5);
        game.hour=23.4f;friday(3);shot("night",720,1560,1);shot("night-wide",1560,720,1);
        furnish(Hut.ALL&~8);shot("dark-wide",1560,720,1);game.expansion.torch=3;shot("torch-wide",1560,720,1);game.expansion.torch=0;furnish(Hut.ALL);
        game.hour=13;game.expansion.weatherOverride=WeatherSystem.RAIN;shot("rain",720,1560,1.3f);shot("rain-wide",1560,720,1.3f);
        game.expansion.weatherOverride=WeatherSystem.SUNNY;game.hour=8;
        // Other places and turns, with the things from behind and from the side.
        place(HutRoom.BED,2,0,3);place(HutRoom.TABLE,5,3,3);place(HutRoom.SHELF,0,1,3);place(HutRoom.TROPHIES,6,3,1);place(HutRoom.LAMP,2,2,0);place(HutRoom.RUG,2,3,1);room.x=1.6f;room.y=2.7f;shot("other-wide",1560,720,1);
        place(HutRoom.BED,1,3,2);place(HutRoom.TABLE,4,2,2);place(HutRoom.SHELF,6,2,1);place(HutRoom.TROPHIES,0,3,3);place(HutRoom.RUG,3,1,2);room.x=4.5f;room.y=2.1f;shot("third-wide",1560,720,1);
        place(HutRoom.BED,5,3,1);place(HutRoom.SHELF,2,3,2);place(HutRoom.TABLE,1,1,1);place(HutRoom.TROPHIES,0,4,2);room.x=2.5f;room.y=3.3f;shot("fourth-wide",1560,720,1);
        for(int i=HutRoom.PLACES;i<HutRoom.END;i++)game.expansion.sea[i]=0;
        room.x=2.5f;room.y=2.7f;game.face(1,0);
        room.lift(HutRoom.TABLE);assertTrue(room.fits());shot("held",720,1560,1);room.lift(HutRoom.SHELF);room.x=3.5f;room.y=3.4f;game.face(0,1);assertFalse(room.fits());shot("held-bad",720,1560,1);room.letGo();
    }
    /** How long a frame takes here, printed for the eye. */
    @Test public void frames(){
        game.hour=20.6f;friday(4);game.expansion.torch=3;Bitmap b=Bitmap.createBitmap(1560,720,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);Runnable none=()->{};
        long made=System.nanoTime();art.draw(c,room,game,1560,720,0,none);made=System.nanoTime()-made;
        game.hour=20.68f;long turned=0;for(int i=0;i<3;i++){long one=System.nanoTime();art.draw(c,room,game,1560,720,0,none);turned=Math.max(turned,System.nanoTime()-one);}
        for(int i=0;i<60;i++)art.draw(c,room,game,1560,720,i*.016f,none);
        long begun=System.nanoTime();for(int i=0;i<200;i++){room.x=1+i*.02f;art.draw(c,room,game,1560,720,i*.016f,none);}
        float walk=(System.nanoTime()-begun)/200e6f;
        // Only what the game itself does for a frame, without filling the picture.
        Picture list=new Picture();begun=System.nanoTime();for(int i=0;i<200;i++){room.x=1+i*.02f;art.draw(list.beginRecording(1560,720),room,game,1560,720,i*.016f,none);list.endRecording();}
        System.out.printf(Locale.ROOT,"room: first %.0f ms, longest later %.1f ms, frame %.2f ms, recording %.2f ms%n",made/1e6f,turned/1e6f,walk,(System.nanoTime()-begun)/200e6f);
    }
}
