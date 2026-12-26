package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;

/** The living sea, the canoe and the furnished hut: they are there, they differ, and nothing is cut off. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SeaArtTest {
    private static final int W=320,H=320,X=160,Y=230;
    private final SeaArt art=new SeaArt();

    private static void save(Bitmap sheet,String name)throws IOException {
        if(System.getenv("CRUSOE_STORE_SHOTS")==null)return;
        File dir=new File(System.getProperty("crusoe.artifacts"),"sea");dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}
    }
    private interface Painter {void on(Canvas c);}
    private static Bitmap paint(int w,int h,Painter painter){Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);painter.on(new Canvas(b));return b;}
    private static int[] pixels(Bitmap b){int[] p=new int[b.getWidth()*b.getHeight()];b.getPixels(p,0,b.getWidth(),0,0,b.getWidth(),b.getHeight());return p;}
    private static int seen(Bitmap b){int n=0;for(int p:pixels(b))if(p>>>24>40)n++;return n;}
    private static int differ(Bitmap a,Bitmap b){int[] p=pixels(a),q=pixels(b);int n=0;for(int i=0;i<p.length;i++)if(p[i]!=q[i])n++;return n;}
    /** Something is there, and none of it is cut off at the edge. */
    private static void whole(String what,Bitmap b){
        assertTrue(what+" is not there",seen(b)>60);int w=b.getWidth(),h=b.getHeight();int[] p=pixels(b);
        for(int i=0;i<w*h;i++)if(i<w||i>=w*(h-1)||i%w==0||i%w==w-1)assertTrue(what+" is cut off at "+i%w+","+i/w,p[i]>>>24<24);
    }
    private Bitmap place(int kind,int a,int b,float clock){return paint(W,H,c->art.place(c,kind,a,b,X,Y,clock));}

    @org.junit.Before public void openArt(){Painted.open(org.robolectric.RuntimeEnvironment.getApplication());}
    @Test public void everythingOnTheMapIsThereAndWhole(){
        int[][] kinds={{8,7,0},{9,0,0},{9,1,0},{10,0,0},{11,0,0},{12,0,7},{12,1,7},{13,63,0}};
        for(int[] k:kinds){
            whole("place "+k[0]+" "+k[1],place(k[0],k[1],0,2.2f));
            for(int turn=1;turn<=Math.max(k[2],k[0]==8?k[1]:0);turn++){
                Bitmap now=k[0]==8?place(8,turn,0,.4f):place(k[0],k[1],turn,.4f),before=k[0]==8?place(8,turn-1,0,.4f):place(k[0],k[1],turn-1,.4f);
                whole("place "+k[0]+" turned "+turn,now);assertTrue(k[0]+" turns to "+turn,differ(now,before)>200);
            }
        }
        for(int kind=1;kind<=2;kind++)for(float t=0;t<13;t+=.37f){int k=kind;float clock=t;Bitmap b=paint(420,320,c->art.company(c,k,1,210,180,clock));if(seen(b)>60)whole("company "+kind+" at "+t,b);}
        for(int kind=1;kind<=2;kind++){int k=kind,most=0;for(float t=0;t<13;t+=.37f){float clock=t;most=Math.max(most,seen(paint(420,320,c->art.company(c,k,1,210,180,clock))));}assertTrue("company "+kind+" never comes",most>150);}
        assertEquals("nobody is there before they come",0,seen(paint(420,320,c->art.company(c,1,0,210,180,1))));
        whole("mate",paint(W,H,c->art.mate(c,X,Y,1)));
    }
    @Test public void iconsAndBadgesAreThereAndDiffer(){
        Bitmap last=null;
        for(int kind=8;kind<=14;kind++)for(int a=0;a<(kind==9||kind==12?2:1);a++){
            int k=kind,part=a;Bitmap now=paint(260,260,c->art.icon(c,k,part,130,240,200));whole("icon "+kind,now);
            if(last!=null)assertTrue(differ(last,now)>800);last=now;
        }
        last=null;
        for(int medal=16;medal<20;medal++){
            int k=medal;Bitmap now=paint(220,220,c->art.badge(c,k,true,110,110,164)),grey=paint(220,220,c->art.badge(c,k,false,110,110,164));
            whole("badge "+medal,now);whole("badge "+medal,grey);assertTrue("not earned looks other",differ(now,grey)>3000);
            if(last!=null)assertTrue(differ(last,now)>600);last=now;
        }
    }
    @Test public void scenesFillTheirFrameAndEveryPieceIsSeen(){
        Bitmap last=null;
        for(int scene=0;scene<=SeaArt.TENT;scene++)for(int[] size:new int[][]{{640,288},{480,190}}){
            int k=scene;Bitmap now=paint(size[0]+40,size[1]+40,c->{c.translate(20,20);art.scene(c,k,63,size[0],size[1]);});
            int[] p=pixels(now);int w=now.getWidth();
            assertTrue("scene "+scene+" fills its frame",seen(now)>size[0]*size[1]*.97f);
            for(int i=0;i<p.length;i++)if(i%w<19||i%w>w-20||i/w<19||i/w>now.getHeight()-20)assertEquals("scene "+scene+" stays in its frame",0,p[i]>>>24);
            if(size[0]==640){if(last!=null)assertTrue(differ(last,now)>50000);last=now;}
        }
        Bitmap empty=paint(640,288,c->art.scene(c,SeaArt.ROOM,0,640,288)),full=paint(640,288,c->art.scene(c,SeaArt.ROOM,63,640,288));
        for(int i=0;i<6;i++){int bit=1<<i;
            assertTrue("piece "+i+" is seen alone",differ(empty,paint(640,288,c->art.scene(c,SeaArt.ROOM,bit,640,288)))>300);
            assertTrue("piece "+i+" is missed",differ(full,paint(640,288,c->art.scene(c,SeaArt.ROOM,63&~bit,640,288)))>300);}
        Bitmap bare=paint(640,288,c->art.scene(c,SeaArt.TENT,0,640,288));
        for(int bit:new int[]{1,4,8})assertTrue("in the tent "+bit+" is seen",differ(bare,paint(640,288,c->art.scene(c,SeaArt.TENT,bit,640,288)))>300);
    }
    private static Map<String,Object> kept(Object from)throws Exception {
        Map<String,Object> all=new HashMap<>();
        for(Class<?> k=from.getClass();k!=Object.class;k=k.getSuperclass())for(Field f:k.getDeclaredFields()){
            if(java.lang.reflect.Modifier.isStatic(f.getModifiers()))continue;f.setAccessible(true);Object v=f.get(from);
            if(v instanceof Bitmap)all.put(f.getName(),v);else if(v instanceof Bitmap[] many)for(int i=0;i<many.length;i++)if(many[i]!=null)all.put(f.getName()+i,many[i]);
        }
        return all;
    }
    private void round(Canvas c,float clock){
        for(int d=0;d<8;d++){art.place(c,8,d,0,X,Y,clock);for(int a=0;a<2;a++)art.place(c,12,a,d,X,Y,clock);}
        art.place(c,9,0,0,X,Y,clock);art.place(c,9,1,0,X,Y,clock);art.place(c,10,0,0,X,Y,clock);art.place(c,11,0,0,X,Y,clock);art.place(c,13,63,0,X,Y,clock);
        for(int kind=1;kind<=2;kind++)art.company(c,kind,1,X,Y,clock);art.mate(c,X,Y,clock);
        for(int kind=8;kind<=14;kind++)art.icon(c,kind,0,X,Y,90);for(int m=16;m<20;m++)art.badge(c,m,m%2==0,X,Y,58);art.scene(c,SeaArt.ROOM,62,300,135);
    }
    @Test public void nothingIsPaintedTwice()throws Exception {
        Canvas c=new Canvas(Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888));for(int i=0;i<40;i++)round(c,i*.31f);
        Map<String,Object> first=kept(art);assertTrue(first.size()>8);for(int i=0;i<40;i++)round(c,20+i*.29f);
        Map<String,Object> later=kept(art);assertEquals(first.keySet(),later.keySet());for(String k:first.keySet())assertSame(k,first.get(k),later.get(k));
    }

    /** Contact sheets for the eye; they are kept only when CRUSOE_STORE_SHOTS is set. */
    @Test public void sheets()throws Exception {
        float zoom=2.6f;
        Bitmap sheet=Bitmap.createBitmap(1900,1600,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(sheet);c.drawColor(0xfff0d489);c.scale(zoom,zoom);
        for(int d=0;d<8;d++)art.place(c,8,d,0,45+d*88,62,new float[]{.1f,.5f,.8f}[d%3]);
        hero(c,40,190);art.place(c,9,0,0,95,185,1);for(int i=0;i<3;i++)art.place(c,9,1,new int[]{0,2,5}[i],190+i*120,150,2+i);
        art.place(c,10,0,0,560,140,1);art.place(c,10,0,0,630,140,.35f);art.place(c,11,0,0,600,200,1);
        for(int d=0;d<8;d++)for(int a=0;a<2;a++)art.place(c,12,a,d,50+d*90,290+a*105,1);
        for(int i=0;i<4;i++){float x=100+i*180,y=600;hut(c,x,y);art.place(c,13,new int[]{63,8,1|2|32,4|16}[i],0,x,y,1);}
        save(sheet,"places");
        sheet=Bitmap.createBitmap(1900,900,Bitmap.Config.ARGB_8888);c=new Canvas(sheet);c.drawColor(0xff0a5fc4);c.scale(zoom,zoom);
        for(int i=0;i<3;i++){float x=130+i*240,y=120;raft(c,x,y);hero(c,x,y);art.mate(c,x,y,1);art.company(c,1,1,x,y,1.1f+i*1.63f);}
        for(int i=0;i<3;i++){float x=130+i*240,y=280;raft(c,x,y);hero(c,x,y);art.company(c,2,i==2?.4f:1,x,y,1+i*3.2f);}
        save(sheet,"company");
        HomesteadArt old=new HomesteadArt();
        sheet=Bitmap.createBitmap(1440,1180,Bitmap.Config.ARGB_8888);c=new Canvas(sheet);c.drawColor(0xff17393a);
        for(int i=12;i<20;i++){float x=90+(i-12)*180;if(i<16){old.badge(c,i,true,x,95,164);old.badge(c,i,false,x,230,80);old.badge(c,i,true,x,310,58);}else{art.badge(c,i,true,x,95,164);art.badge(c,i,false,x,230,80);art.badge(c,i,true,x,310,58);}}
        old.icon(c,1,0,100,560,180);old.icon(c,2,0,300,560,180);
        int n=0;for(int[] k:new int[][]{{8,0},{9,0},{9,1},{10,0},{11,0},{12,0},{12,1},{13,0},{14,0}}){float x=130+n%5*250,y=n<5?820:1080;art.icon(c,k[0],k[1],x,y,230);art.icon(c,k[0],k[1],500+n*85,560,76);n++;}
        save(sheet,"windows");
        sheet=Bitmap.createBitmap(2020,1830,Bitmap.Config.ARGB_8888);c=new Canvas(sheet);c.drawColor(0xff17393a);
        for(int i=0;i<7;i++){c.save();c.translate(5+i%2*1010,5+i/2*457);art.scene(c,i,63,1000,450);c.restore();}
        c.translate(1015,1376);art.scene(c,5,0,480,190);c.translate(0,200);art.scene(c,1,0,280,126);c.translate(290,0);art.scene(c,3,0,280,126);
        save(sheet,"scenes");
        sheet=Bitmap.createBitmap(2020,1830,Bitmap.Config.ARGB_8888);c=new Canvas(sheet);c.drawColor(0xff17393a);
        for(int i=0;i<8;i++){c.save();c.translate(5+i%2*1010,5+i/2*457);art.scene(c,SeaArt.ROOM,new int[]{0,63,8,55,1|32,2|8|16,4|2|1,16|32|8}[i],1000,450);c.restore();}
        save(sheet,"rooms");
    }
    private static Bitmap atlas(String name)throws IOException {
        File file=new File("src/main/assets/art/"+name);if(!file.isFile())return null;
        byte[] data=Files.readAllBytes(file.toPath());return BitmapFactory.decodeByteArray(data,0,data.length);
    }
    private static void cell(Canvas c,String name,int across,int cell,float x,float bottom,float size)throws IOException {
        Bitmap b=atlas(name);if(b==null)return;int s=b.getWidth()/across;
        c.drawBitmap(b,new Rect(cell%across*s,cell/across*s,(cell%across+1)*s,(cell/across+1)*s),new RectF(x-size/2,bottom-size,x+size/2,bottom),new Paint(Paint.FILTER_BITMAP_FLAG));
    }
    /** The hero, the raft and the hut of the game beside them, as GameView puts them on the map. */
    private static void hero(Canvas c,float x,float y)throws IOException {cell(c,"robinson.png",9,8,x,y+4,106);}
    private static void raft(Canvas c,float x,float y)throws IOException {cell(c,"expansion2.webp",4,8,x,y+28.6f,123);}
    private static void hut(Canvas c,float x,float y)throws IOException {cell(c,"camp.webp",4,1,x,y,195);}
}
