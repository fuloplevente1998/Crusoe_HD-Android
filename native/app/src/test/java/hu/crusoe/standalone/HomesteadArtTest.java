package hu.crusoe.standalone;

import static org.junit.Assert.*;
import android.app.Application;
import android.graphics.*;
import java.io.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;

/** The pictures of the parrot, the pen, the garden and the medals: they are there, they differ, and they stay in their place. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=36,application=Application.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HomesteadArtTest {
    private final HomesteadArt art=new HomesteadArt();
    private Bitmap sheet;
    private Canvas on(int w,int h,int ground){
        sheet=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(sheet);
        c.drawColor(ground);
        return c;
    }
    private Bitmap save(String name)throws IOException {
        if(System.getenv("CRUSOE_STORE_SHOTS")!=null){
            File dir=new File(System.getProperty("crusoe.artifacts"),"home");
            dir.mkdirs();
            try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){sheet.compress(Bitmap.CompressFormat.PNG,100,out);}
        }
        return sheet;
    }
    /** The smallest box round everything that is painted. */
    private static Rect painted(Bitmap b){
        Rect r=new Rect(b.getWidth(),b.getHeight(),0,0);
        for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)if(b.getPixel(x,y)>>>24>40){r.left=Math.min(r.left,x);r.top=Math.min(r.top,y);r.right=Math.max(r.right,x);r.bottom=Math.max(r.bottom,y);}
        return r;
    }
    private static int differing(Bitmap a,Bitmap b){
        int n=0;
        for(int y=0;y<a.getHeight();y++)for(int x=0;x<a.getWidth();x++)if(a.getPixel(x,y)!=b.getPixel(x,y))n++;
        return n;
    }
    private Bitmap medal(int index,boolean earned){Canvas c=on(120,120,0);art.badge(c,index,earned,60,60,110);return sheet;}
    private Bitmap place(int kind,int a,int b,float clock){Canvas c=on(200,180,0);art.place(c,kind,a,b,100,160,clock);return sheet;}
    private static long colour(Bitmap b){
        long sum=0;
        for(int y=0;y<b.getHeight();y+=2)for(int x=0;x<b.getWidth();x+=2){int p=b.getPixel(x,y),r=Color.red(p),g=Color.green(p),l=Color.blue(p);sum+=Math.max(r,Math.max(g,l))-Math.min(r,Math.min(g,l));}
        return sum;
    }

    @org.junit.Before public void openArt(){Painted.open(org.robolectric.RuntimeEnvironment.getApplication());}
    @Test public void everyPlaceKeepsToItsTiles(){
        // The pen: three tiles by two, with room for the posts.
        Rect pen=painted(place(HomesteadArt.PEN,3,0,2));
        assertTrue("pen "+pen,pen.left>=20&&pen.right<=180&&pen.bottom<=171&&pen.top>=36);
        for(int stage=0;stage<4;stage++)for(int crop=0;crop<5;crop++){
            Rect bed=painted(place(HomesteadArt.BED,crop,stage,1));
            assertTrue("bed "+crop+" "+stage+" "+bed,bed.left>=72&&bed.right<=128&&bed.bottom<=163&&bed.top>=98);
        }
        Rect perch=painted(place(HomesteadArt.PERCH,0,0,1));
        assertTrue("perch "+perch,perch.left>=58&&perch.right<=142&&perch.bottom<=164);
    }
    @Test public void theStateIsSeen(){
        Bitmap empty=place(HomesteadArt.PEN,0,1,2);
        assertTrue("each goat",differing(empty,place(HomesteadArt.PEN,1,1,2))>300);
        assertTrue(differing(place(HomesteadArt.PEN,1,1,2),place(HomesteadArt.PEN,2,1,2))>300);
        assertTrue("the pail",differing(empty,place(HomesteadArt.PEN,0,0,2))>150);
        assertTrue("the goats move",differing(place(HomesteadArt.PEN,3,1,2),place(HomesteadArt.PEN,3,1,9))>200);
        for(int crop=1;crop<5;crop++)for(int stage=0;stage<3;stage++)
            assertTrue("growth "+crop+" "+stage,differing(place(HomesteadArt.BED,crop,stage,0),place(HomesteadArt.BED,crop,stage+1,0))>150);
        assertTrue("dark when watered",sum(place(HomesteadArt.BED,0,4,0))<.8*sum(place(HomesteadArt.BED,0,0,0)));
        assertTrue("fed once",differing(place(HomesteadArt.PERCH,0,0,1),place(HomesteadArt.PERCH,1,0,1))>60);
        assertTrue("lower when fed twice",differing(place(HomesteadArt.PERCH,1,0,1),place(HomesteadArt.PERCH,2,0,1))>400);
    }
    private static long sum(Bitmap b){
        long sum=0;
        for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++){int p=b.getPixel(x,y);sum+=Color.red(p)+Color.green(p)+Color.blue(p);}
        return sum;
    }
    @Test public void theTameParrotSitsByHisHeadAndFliesUpWhenAlarmed(){
        Canvas c=on(200,260,0);
        art.parrot(c,100,200,1,false,0);
        Rect calm=painted(sheet);
        assertTrue("on the shoulder "+calm,calm.top>90&&calm.bottom<160&&calm.left>=96&&calm.right<140);
        for(int i=0;i<8;i++){
            float angle=(float)(i*Math.PI/4);
            c=on(200,260,0);
            art.parrot(c,100,200,3.1f,true,angle);
            Rect up=painted(sheet);
            assertTrue("over his head "+up,up.top>=10&&up.top<96);
            // The hero himself stays free of it: his head and body are in the middle.
            for(int y=140;y<198;y++)for(int x=88;x<112;x++)assertEquals("clear of him "+angle,0,sheet.getPixel(x,y)>>>24);
            if(i==0)assertTrue("eastward",up.exactCenterX()>108);
            if(i==4)assertTrue("westward",up.exactCenterX()<92);
        }
    }
    @Test public void theMedalsDifferAndTheMissingOnesAreGrey(){
        Bitmap[] medals=new Bitmap[16];
        for(int i=0;i<16;i++){
            medals[i]=medal(i,true);
            assertTrue("grey "+i,colour(medal(i,false))*8<colour(medals[i]));
            for(int k=0;k<i;k++)assertTrue(k+" and "+i,differing(medals[i],medals[k])>150);
        }
    }
    /** Contact sheets for the eye; they are kept only when CRUSOE_STORE_SHOTS is set. */
    @Test public void sheets()throws Exception {
        float zoom=2.6f;
        Canvas c=on(1740,1290,0xffcdb27a);
        c.scale(zoom,zoom);
        art.place(c,HomesteadArt.PEN,3,0,95,140,2);art.place(c,HomesteadArt.PEN,2,1,275,140,9.4f);
        for(int i=0;i<3;i++)art.place(c,HomesteadArt.PERCH,i,0,420+i*92,140,i*3.7f+1);
        for(int crop=0;crop<5;crop++)for(int stage=0;stage<4;stage++)
            art.place(c,HomesteadArt.BED,crop,stage+(stage%2==1?4:0),36+crop%3*4*48+stage*48,230+crop/3*76,1.3f);
        for(int i=0;i<3;i++)art.place(c,HomesteadArt.BED,i+1,3+(i==1?4:0),500+i*48,306,1.3f);
        for(int i=0;i<4;i++){
            c.save();c.translate(40+i*64,444);
            hero(c);
            art.parrot(c,0,0,new float[]{1,9.5f,27.2f,28.4f}[i],false,0);
            c.restore();
        }
        for(int i=0;i<4;i++){
            c.save();c.translate(330+i*105,444);
            hero(c);
            art.parrot(c,0,0,3+i*.05f,true,new float[]{.2f,2.4f,-1.5f,1.5f}[i]);
            c.restore();
        }
        save("homestead-2d");
        c=on(1440,1080,0xff17393a);
        for(int i=0;i<16;i++)art.badge(c,i,true,90+i%8*180,95+i/8*180,164);
        for(int i=0;i<16;i++)art.badge(c,i,false,48+i*90,400,80);
        for(int i=0;i<16;i++)art.badge(c,i,true,48+i*90,490,58);
        art.icon(c,HomesteadArt.PERCH,0,130,780,230);art.icon(c,HomesteadArt.PEN,0,380,780,230);art.icon(c,HomesteadArt.MILK,0,630,780,230);
        for(int i=0;i<5;i++)art.icon(c,HomesteadArt.BED,i,130+i*250,1050,230);
        art.icon(c,HomesteadArt.PERCH,0,860,780,90);art.icon(c,HomesteadArt.PEN,0,960,780,90);art.icon(c,HomesteadArt.MILK,0,1060,780,90);
        save("homestead-windows");
    }
    private static void hero(Canvas c){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xffa5683f);c.drawRoundRect(-16,-66,16,-30,6,6,p);c.drawCircle(0,-76,12,p);
        p.setColor(0xff4a5230);c.drawRect(-11,-34,11,-20,p);p.setColor(0xffa5683f);c.drawRect(-10,-20,-2,0,p);c.drawRect(2,-20,10,0,p);
    }
}
