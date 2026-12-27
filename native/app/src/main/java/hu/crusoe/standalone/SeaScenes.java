package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.Random;

/**
 * What the pictures of the hut and the tent share: their frame, small things of the household and plants.
 * A picture is 1000 by 450; a wider window sees more at the sides, so sky, sea and ground go on there.
 */
class SeaScenes extends SeaArt {
    /** What the window shows of it. */
    float left,right,top,bottom,size;
    Random random;
    private final Path leaves=new Path();

    Bitmap paint(int scene,int wide,int high){
        Bitmap picture=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(picture);
        size=Math.max(high/450f,Math.min(wide/1000f,high/412f));
        left=500-wide/2f/size;right=500+wide/2f/size;top=(450-high/size)*.5f;bottom=top+high/size;
        random=new Random(17+scene);
        c.save();c.scale(size,size);c.translate(-left,-top);picture(c,scene);c.restore();
        // Round corners, as those of the panels.
        float r=Math.min(wide*.03f,high*.067f);
        Path corners=new Path();corners.setFillType(Path.FillType.EVEN_ODD);corners.addRect(-2,-2,wide+2,high+2,Path.Direction.CW);corners.addRoundRect(new RectF(0,0,wide,high),r,r,Path.Direction.CW);
        Paint cut=new Paint(Paint.ANTI_ALIAS_FLAG);cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));c.drawPath(corners,cut);
        return picture;
    }
    void picture(Canvas c,int scene){}
    void sun(float x,float y,float strength,int color,int ambient){
        float l=(float)Math.hypot(x,y);lightX=x/l;lightY=y/l;strong=strength;light=color;day=ambient;
    }

    // ---- small things of the household, for the picture of the hut and for the room

    /** An open journal with a feather: 76 wide, its middle at 0,0. */
    void journal(Canvas c){
        path.rewind();path.moveTo(-30,-9);path.quadTo(-14,-14,0,-8);path.quadTo(14,-14,30,-9);path.lineTo(38,8);path.quadTo(18,3,0,9);path.quadTo(-18,3,-38,8);path.close();edge=path;form(c,0xfff6e6bc,3,1.4f);line(c,0,-8,0,8,tone(0xaa7a5428),1.6f);
        for(int side=-1;side<2;side+=2)for(int i=0;i<4;i++)curve(c,side*6,-5+i*3.2f,side*16,-8+i*3.4f,side*(26+i),-5.4f+i*3.2f,tone(0x99785430),1);
        curve(c,8,2,26,-14,34,-40,tone(0xff6a4a28),1.6f);shape(18,-8,20,-24,32,-46,40,-52,38,-34,28,-14);form(c,0xfff4f0e6,3,1.1f);curve(c,10,1,24,-14,38,-48,tone(0x99806a50),1.2f);
    }
    void thing(Canvas c,float x,float y,float size,int color){c.save();c.translate(x,y);c.scale(size,size);jar(c,new int[]{0xffb8623a,0xff4f8a86,0xffd0a050,0xff8a4a34}[color]);c.restore();}
    /** Its back toward us, 11 wide. */
    void book(Canvas c,float x,float y,float high,int color){
        path.rewind();path.addRect(x,y-high,x+11,y,Path.Direction.CW);edge=path;form(c,new int[]{0xff8a3426,0xff2f5a6a,0xffb88a3a,0xff4a6a3a}[color&3],2.4f,1.2f);
        line(c,x+2.6f,y-high*.78f,x+8.4f,y-high*.78f,tone(0xffe8c870),1.6f);line(c,x+2.6f,y-high*.3f,x+8.4f,y-high*.3f,tone(0xffe8c870),1.6f);
    }
    /** The end of a rolled letter. */
    void scroll(Canvas c,float x,float y){
        path.rewind();path.addCircle(x,y,9.6f,Path.Direction.CW);edge=path;form(c,0xfff0dcae,3,1.3f);curve(c,x-4,y+1,x-1,y-6,x+4,y-1,tone(0xffa07a44),1.5f);curve(c,x+4,y-1,x+3,y+5,x-2,y+3,tone(0xffa07a44),1.5f);
    }
    void conch(Canvas c){
        shape(-20,4,-16,-10,-4,-18,8,-14,20,-16,15,-4,18,5,0,6);form(c,0xfff2c8a4,5,1.3f);shape(-12,3,-6,-6,6,-6,10,2,0,5);form(c,0xffe88a78,3,.9f);for(int i=0;i<3;i++)curve(c,6+i*4,-14,9+i*3,-9,7+i*4,-4,tone(0x99a06040),1.3f);
    }
    /** The jaw of a shark, 90 high, with two spears behind it. */
    void jaw(Canvas c,boolean spears){
        if(spears)for(int side=-1;side<2;side+=2){c.save();c.rotate(side*58);wood(c,0,84,0,-74,6,0xffa5713e);shape(-6,-74,-8,-84,0,-102,8,-84,6,-74);form(c,0xffb8c0c0,2.6f,1.3f);for(int i=0;i<3;i++)line(c,-4,-68+i*4,4,-70+i*4,tone(ROPE),2.6f);c.restore();}
        path.rewind();path.setFillType(Path.FillType.EVEN_ODD);path.addOval(-44,-46,44,46,Path.Direction.CW);path.addOval(-31,-30,31,33,Path.Direction.CW);edge=path;form(c,0xfff0e6d0,5,1.5f);path.setFillType(Path.FillType.WINDING);
        for(int i=0;i<22;i++){float a=i*360/22f+8;if(Math.abs(Math.sin(Math.toRadians(a)))<.22)continue;c.save();c.translate(round(0,32,a,true),round(1,32.5f,a,false));c.rotate(a+90);path.rewind();path.moveTo(-4.6f,-1);path.lineTo(0,11);path.lineTo(4.6f,-1);path.close();edge=path;form(c,0xfffffcf4,1.6f,1);c.restore();}
    }
    /** A round rug, plaited of strips of cloth: 326 wide, seen from right above. */
    void plait(Canvas c){
        int[] rings={0xffb8402c,0xffedd5a0,0xff3f6f82,0xffe0a03c,0xffb8402c,0xffedd5a0,0xff7c2a1a};
        for(int coat=0;coat<2;coat++)for(int i=0;i<36;i++){float a=i*10,r=coat==0?163:161;line(c,round(0,146,a,true),round(0,146,a,false),round(0,r,a+1.5f,true),round(0,r,a+1.5f,false),tone(coat==0?0xff8a6430:0xffedd5a0),coat==0?5:3);}
        for(int i=0;i<rings.length;i++){float r=150-i*21;p.setShader(null);p.setColor(mix(tone(rings[i]),INK,.7f));c.drawCircle(0,0,r,p);p.setColor(tone(rings[i]));c.drawCircle(0,0,r-2,p);
            for(int k=0;k<44-i*5;k++){float a=k*360f/(44-i*5);line(c,round(0,r-4,a,true),round(0,r-4,a,false),round(0,r-18,a+5,true),round(0,r-18,a+5,false),mix(tone(rings[i]),INK,.32f)&0xffffff|0x99000000,2.6f);}}
        shader(new LinearGradient(-150,-150,150,150,0x33ffe8b0,0x44200c08,Shader.TileMode.CLAMP));c.drawCircle(0,0,150,p);p.setShader(null);
    }

    // ---- sea and plants

    void sea(Canvas c,float from,float to,int far,int middle,int near,int glint){
        shader(new LinearGradient(0,from,0,to,new int[]{far,middle,near},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawRect(left-10,from,right+10,460,p);p.setShader(null);
        for(int i=0;i<150;i++){float t=random.nextFloat();t*=t;float y=from+2+t*(to-from),w=(3+t*26)*(.5f+random.nextFloat()),x=left+random.nextFloat()*(right-left);line(c,x-w,y,x+w,y,i%3==0?0x2a0a3a5a:glint&0xffffff|(int)((glint>>>24)*(.3f+.6f*random.nextFloat()))<<24,.8f+t*2);}
    }
    void frame(Canvas c,float strength,int color){
        float w=right-left,h=bottom-top;
        c.save();c.translate(500,(top+bottom)/2);c.scale(w*.62f,h*.66f);shader(new RadialGradient(0,0,1,new int[]{color&0xffffff,color&0xffffff,color&0xffffff|(int)(strength*255)<<24},new float[]{0,.62f,1},Shader.TileMode.CLAMP));c.drawRect(-2,-2,2,2,p);p.setShader(null);c.restore();
    }
    void grass(Canvas c,float x,float y,float high,int color){
        for(int i=-3;i<4;i++)curve(c,x+i*2.4f,y,x+i*3.4f,y-high*.6f,x+i*high*.22f,y-high+Math.abs(i)*high*.16f,tone(i%2==0?color:lit(color,.5f)),2);
    }
    /** A coconut palm; bend is how far its crown is to the side. */
    void palm(Canvas c,float x,float y,float high,float bend,float size){
        float tx=x+bend*1.6f,ty=y-high;
        tube(x,y,20*size,x+bend*.1f,y-high*.3f,13*size,x+bend*.7f,y-high*.68f,10.5f*size,tx,ty,9*size);form(c,0xff9a7450,3.6f*size,1.1f*size);
        c.save();c.clipPath(path);for(int i=1;i<22;i++){float t=i/22f,px=x+bend*1.6f*t*t,py=y-high*t;curve(c,px-12*size,py-2*size,px,py+3*size,px+12*size,py-2*size,tone(0x88442c18),1.6f*size);}c.restore();
        for(int i=0;i<11;i++){float a=new float[]{-172,-8,-150,-30,-128,-52,-108,-74,-164,-18,-91}[i];frond(c,tx,ty,a+(i%3-1)*4,(96+i%3*10)*size,(54-Math.abs(a+90)*.28f+i%2*10)*size,i<4?0xff3f7a34:i<8?0xff559a3c:0xff74b548,size);}
        grass(c,x-5*size,y+4*size,20*size,0xff4f8d3a);grass(c,x+6*size,y+5*size,15*size,0xff5b9a3c);
        for(int i=0;i<4;i++){shape(tx-12*size+i*7*size,ty+4*size,tx-7*size+i*7*size,ty-1*size,tx-1.5f*size+i*7*size,ty+4*size,tx-3*size+i*7*size,ty+11*size,tx-9*size+i*7*size,ty+11*size);form(c,0xff8a5a30,2.4f*size,1.1f*size);}
    }
    void frond(Canvas c,float x,float y,float angle,float length,float drop,int color,float size){
        double a=Math.toRadians(angle);float mx=x+(float)Math.cos(a)*length*.62f,my=y+(float)Math.sin(a)*length*.62f-length*.12f,ex=x+(float)Math.cos(a)*length*1.08f,ey=y+(float)Math.sin(a)*length*.7f+drop;
        color=tone(color);
        for(int side=-1;side<2;side+=2){
            leaves.rewind();
            for(int i=1;i<17;i++){
                float t=i/17f,u=1-t,px=u*u*x+2*u*t*mx+t*t*ex,py=u*u*y+2*u*t*my+t*t*ey,dx=2*u*(mx-x)+2*t*(ex-mx),dy=2*u*(my-y)+2*t*(ey-my),l=(float)Math.hypot(dx,dy);dx/=l;dy/=l;
                float far=length*.31f*(float)Math.sin(Math.PI*(.16f+t*.76f)),nx=-dy*side,ny=dx*side,w=length*.026f;
                float qx=px+dx*far*.7f+nx*far*.66f,qy=py+dy*far*.7f+ny*far*.66f+far*.34f;
                leaves.moveTo(px-dx*w,py-dy*w);leaves.quadTo((px+qx)/2+dx*w,(py+qy)/2+dy*w-far*.06f,qx,qy);leaves.quadTo((px+qx)/2-dx*w*2,(py+qy)/2-dy*w*2,px+dx*w,py+dy*w);leaves.close();
            }
            boolean upper=(side<0)==(ex>x);
            stroke(c,leaves,mix(color,0xff0c1a10,.66f),1.3f*size);p.setShader(null);p.setColor(upper?lit(color,strong):mix(color,0xff0c2016,.22f));c.drawPath(leaves,p);
        }
        curve(c,x,y,mx,my,ex,ey,lit(color,.6f),2*size);
    }
    void seashell(Canvas c,float x,float y,float r){
        c.save();c.translate(x,y);c.rotate(-20);soft(2);p.setShader(null);p.setColor(0x55704a20);box.set(-r,-r*.2f,r*1.2f,r*.7f);c.drawOval(box,p);soft(0);
        shape(-r*.2f,r*.3f,-r,-r*.2f,-r*.7f,-r*.85f,0,-r*1.05f,r*.7f,-r*.85f,r,-r*.2f,r*.2f,r*.3f);form(c,0xfff6d9c4,r*.25f,1);for(int i=-2;i<3;i++)line(c,0,r*.2f,i*r*.36f,-r*.8f+Math.abs(i)*r*.1f,0x99b87858,1);c.restore();
    }
}
