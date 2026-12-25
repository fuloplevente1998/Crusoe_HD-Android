package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;

/** Friday, his camp and the pictures of his story: they are there, they differ, and nothing is cut off. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FridayArtTest {
    private static final int W=240,H=260,X=120,Y=220;
    private final FridayArt art=new FridayArt();

    private static Bitmap save(Bitmap sheet,String name)throws IOException {
        if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
            File dir=new File(System.getProperty("crusoe.artifacts"),"friday");
            dir.mkdirs();
            try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
        return sheet;
    }
    private Bitmap place(int kind,int a,int b,float clock){
        Bitmap sheet=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        art.place(new Canvas(sheet),kind,a,b,X,Y,clock);return sheet;
    }
    private Bitmap scene(int scene,int wide,int high){
        Bitmap sheet=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);
        art.scene(new Canvas(sheet),scene,wide,high);return sheet;
    }
    /** The smallest box round everything that is at least so solid. */
    private static Rect painted(Bitmap b,int alpha){
        Rect r=new Rect(b.getWidth(),b.getHeight(),-1,-1);
        for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)if(b.getPixel(x,y)>>>24>alpha){r.left=Math.min(r.left,x);r.top=Math.min(r.top,y);r.right=Math.max(r.right,x);r.bottom=Math.max(r.bottom,y);}
        return r;
    }
    private static int differing(Bitmap a,Bitmap b){
        int n=0;
        for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(a.getPixel(x,y)!=b.getPixel(x,y))n++;
        return n;
    }

    @Test public void fridayIsAsTallAsRobinson(){
        // The hero reaches from 98 above to 5 above the place he is drawn at, which is 4 below his own.
        for(int friend=0;friend<2;friend++){
            Rect r=painted(place(FridayArt.MAN,friend,0,1),200);
            assertTrue("his height "+r,r.height()>=89&&r.height()<=97);
            assertTrue("his feet "+r,r.bottom<=Y+1&&r.bottom>=Y-5);
            assertTrue("his middle "+r,Math.abs(r.exactCenterX()-X)<6&&r.width()<48);
        }
    }
    @Test public void heBreathesAndLiftsHisHand(){
        assertTrue("wary or a friend",differing(place(FridayArt.MAN,0,0,1),place(FridayArt.MAN,1,0,1))>250);
        assertTrue("he breathes",differing(place(FridayArt.MAN,1,0,1),place(FridayArt.MAN,1,0,1.8f))>100);
        assertTrue("he waves",differing(place(FridayArt.MAN,1,0,1),place(FridayArt.MAN,1,1,1))>250);
        assertTrue("the hand goes",differing(place(FridayArt.MAN,1,1,1),place(FridayArt.MAN,1,1,1.15f))>80);
        assertEquals("then he rests",0,differing(place(FridayArt.MAN,1,0,4),place(FridayArt.MAN,1,1,4)));
        assertTrue("a stranger lifts it as well",differing(place(FridayArt.MAN,0,0,1),place(FridayArt.MAN,0,1,1))>250);
    }
    @Test public void theCampGrowsAndLeavesHisPlaceFree(){
        Bitmap[] stages=new Bitmap[4];
        for(int a=0;a<4;a++){
            stages[a]=place(FridayArt.CAMP,a,0,1.3f);
            for(int k=0;k<a;k++)assertTrue(k+" and "+a,differing(stages[a],stages[k])>200);
            // Friday stands on the tile to the right.
            for(int y=Y-47;y<Y;y++)for(int x=X+32;x<X+72;x++)assertTrue("free "+a+" "+x+" "+y,stages[a].getPixel(x,y)>>>24<200);
        }
        Rect hearth=painted(stages[0],40);
        assertTrue("on its tile "+hearth,hearth.left>=X-28&&hearth.right<=X+28&&hearth.top>=Y-36&&hearth.bottom<=Y+4);
        Rect hut=painted(stages[3],200);
        assertTrue("the hut is behind the fire "+hut,hut.top>=Y-151&&hut.top<=Y-136);
        assertTrue("the flames move",differing(place(FridayArt.CAMP,2,0,1),place(FridayArt.CAMP,2,0,1.2f))>200);
        assertEquals("the ash does not",0,differing(place(FridayArt.CAMP,0,0,1),place(FridayArt.CAMP,0,0,1.2f)));
    }
    @Test public void theTrailLeadsEightWays(){
        Bitmap[] ways=new Bitmap[8];
        for(int a=0;a<8;a++){
            ways[a]=place(FridayArt.TRAIL,a,0,1);
            Rect r=painted(ways[a],24);
            assertTrue("there "+a+" "+r,r.width()>8&&r.height()>8&&r.left>X-44&&r.right<X+44&&r.top>Y-60&&r.bottom<Y+12);
            for(int k=0;k<a;k++)assertTrue(k+" and "+a,differing(ways[a],ways[k])>150);
        }
        assertTrue("east is wide",painted(ways[0],24).width()>2*painted(ways[0],24).height());
        assertTrue("south is long",painted(ways[2],24).height()>2*painted(ways[2],24).width());
    }
    @Test public void theGreatFireIsHigherThanTheMen(){
        Rect burning=painted(place(FridayArt.PYRE,1,0,1),200),charred=painted(place(FridayArt.PYRE,0,0,1),200);
        assertTrue("tall "+burning,burning.height()>105&&burning.bottom<=Y+8);
        assertTrue("low "+charred,charred.height()<40&&charred.width()>50&&charred.bottom<=Y+8);
    }
    /** Every picture kept for the map ends before the edge of its bitmap. */
    @Test public void nothingIsCutOff()throws Exception {
        for(int a=0;a<4;a++)place(FridayArt.CAMP,a,0,1);
        for(int a=0;a<2;a++){place(FridayArt.PYRE,a,0,1);for(float t=0;t<8;t+=.06f)place(FridayArt.MAN,a,1,t);}
        place(FridayArt.TRAIL,0,0,1);
        int n=0;
        for(String name:new String[]{"men","hearths","piles","tongues","prints"}){
            Field field=FridayArt.class.getDeclaredField(name);field.setAccessible(true);
            Object kept=field.get(art);
            for(Bitmap b:kept instanceof Bitmap one?new Bitmap[]{one}:(Bitmap[])kept){
                assertNotNull(name,b);n++;
                Rect r=painted(b,16);
                assertTrue(name+" "+n+" "+r+" in "+b.getWidth()+" "+b.getHeight(),r.left>0&&r.top>0&&r.right<b.getWidth()-1&&r.bottom<b.getHeight()-1&&r.width()>20);
            }
        }
        assertEquals(22,n);
    }
    @Test public void everySceneFillsItsWindow(){
        for(int[] size:new int[][]{{700,315},{280,126},{900,320}}){
            Bitmap[] scenes=new Bitmap[7];
            for(int i=0;i<7;i++){
                Bitmap b=scenes[i]=scene(i,size[0],size[1]);
                for(int x=0;x<2;x++)for(int y=0;y<2;y++)assertEquals("round corner "+i,0,b.getPixel(x*(size[0]-1),y*(size[1]-1))>>>24);
                Set<Integer> colours=new HashSet<>();
                for(int y=24;y<size[1]-24;y+=3)for(int x=0;x<size[0];x+=3){assertEquals("full "+i,255,b.getPixel(x,y)>>>24);colours.add(b.getPixel(x,y)&0xf8f8f8);}
                assertTrue("painted "+i+" "+colours.size(),colours.size()>180);
                for(int k=0;k<i;k++)assertTrue(k+" and "+i,differing(b,scenes[k])>size[0]*size[1]/2);
            }
        }
    }
    @Test public void onlyTheLastTwoScenesAreKept()throws Exception {
        Field field=FridayArt.class.getDeclaredField("shown");field.setAccessible(true);
        Bitmap[] kept=(Bitmap[])field.get(art);
        scene(0,400,180);Bitmap first=kept[0];
        scene(1,400,180);assertSame(first,kept[1]);
        scene(0,400,180);assertSame("not painted again",first,kept[0]);
        scene(2,400,180);scene(3,400,180);
        assertEquals(2,kept.length);assertNotSame(first,kept[0]);assertNotSame(first,kept[1]);
        scene(3,3000,1350);assertTrue("no larger than it needs to be",kept[0].getWidth()<=1200);
        // A window that is not laid out yet, or a page that does not exist.
        art.scene(new Canvas(first),3,0,0);art.scene(new Canvas(first),7,100,45);
    }
    /** Contact sheets for the eye; they are kept only when CRUSOE_STORE_SHOTS is set. */
    @Test public void sheets()throws Exception {
        float zoom=2.6f;
        Bitmap sheet=Bitmap.createBitmap(1820,1160,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(sheet);c.drawColor(0xffdcc58c);c.scale(zoom,zoom);
        for(int a=0;a<3;a++)art.place(c,FridayArt.CAMP,a,0,50+a*92,150,1+a);
        art.place(c,FridayArt.CAMP,3,0,350,158,1.7f);art.place(c,FridayArt.MAN,1,0,398,158,3.4f);hero(c,446,158);
        art.place(c,FridayArt.MAN,0,0,494,158,1);art.place(c,FridayArt.MAN,0,1,540,158,1);
        for(int i=0;i<2;i++)art.place(c,FridayArt.MAN,1,1,602+i*58,158,new float[]{1,1.3f}[i]);
        for(int a=0;a<8;a++)art.place(c,FridayArt.TRAIL,a,0,50+a%4*92,250+a/4*92,1);
        art.place(c,FridayArt.PYRE,1,0,450,400,1.3f);hero(c,505,400);art.place(c,FridayArt.PYRE,0,0,562,400,1);art.place(c,FridayArt.PYRE,1,0,645,400,2.3f);
        save(sheet,"friday-2d");
        sheet=Bitmap.createBitmap(2020,1830,Bitmap.Config.ARGB_8888);c=new Canvas(sheet);c.drawColor(0xff17393a);
        for(int i=0;i<7;i++){c.save();c.translate(5+i%2*1010,5+i/2*457);art.scene(c,i,1000,450);c.restore();}
        c.translate(1015,1376);art.scene(c,3,560,190);c.translate(0,200);art.scene(c,2,280,126);c.translate(290,0);art.scene(c,6,280,126);
        save(sheet,"friday-scenes");
    }
    /** Robinson beside him, as PlayerArt puts him on the map. */
    private static void hero(Canvas c,float x,float y)throws IOException {
        File atlas=new File("src/main/assets/art/robinson.png");
        if(!atlas.isFile())return;
        byte[] png=Files.readAllBytes(atlas.toPath());
        Bitmap poses=BitmapFactory.decodeByteArray(png,0,png.length);int size=poses.getWidth()/9;
        c.drawBitmap(poses,new Rect(8*size,0,9*size,size),new RectF(x-53,y+4-106,x+53,y+4),new Paint(Paint.FILTER_BITMAP_FLAG));
    }
}
