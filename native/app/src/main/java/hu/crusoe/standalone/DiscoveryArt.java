package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** The caves, stashes and the cross of Discoveries, painted once and then drawn as pictures. */
final class DiscoveryArt {
    private static final int SIDE=240;
    private final Bitmap[] pictures=new Bitmap[8];
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF box=new RectF();
    private final Path path=new Path();

    /** On the ground of the 2D view: x is the middle, y the foot of the tile. */
    void onTile(Canvas c,Discoveries finds,int tile,float x,float y){
        int kind=finds.kindAt(tile);
        if(kind==Discoveries.NOTHING)return;
        float size=kind==Discoveries.CAVE?124:kind==Discoveries.STASH?62:70;
        draw(c,kind,finds.emptied(tile),x,y+(kind==Discoveries.CAVE?14:4),size);
    }
    /** x is the middle, y the lower edge. */
    void draw(Canvas c,int kind,boolean emptied,float x,float y,float size){
        int cell=kind*2+(emptied?1:0);
        if(pictures[cell]==null)pictures[cell]=paint(kind,emptied);
        box.set(x-size/2,y-size,x+size/2,y);
        p.setShader(null);p.setAlpha(255);p.setStyle(Paint.Style.FILL);
        c.drawBitmap(pictures[cell],null,box,p);
    }

    /** The marks of the places he knows, on the big map. */
    void marks(Canvas c,GameEngine game,float left,float top,float side){
        if(!game.inIsland())return;
        for(int tile:game.finds.marked()){
            int kind=game.finds.kindAt(tile);
            float x=left+(tile%180+.5f)/180*side,y=top+(tile/180+.5f)/180*side;
            p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(0xe6102e2e);
            c.drawCircle(x,y,14,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(kind==Discoveries.CROSS?0xffff9d6b:0xffedc37e);
            c.drawCircle(x,y,14,p);
            draw(c,kind,game.finds.emptied(tile),x,y+10,21);
            if(game.finds.done(tile)){
                // Nothing more to do there.
                p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(3.4f);p.setColor(0xff9fd58a);
                c.drawLine(x+3,y+7,x+7,y+11,p);c.drawLine(x+7,y+11,x+14,y+1,p);
                p.setStrokeCap(Paint.Cap.BUTT);
            }
        }
        p.setStyle(Paint.Style.FILL);
    }

    private Bitmap paint(int kind,boolean emptied){
        Bitmap picture=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(picture);
        if(kind==Discoveries.CAVE)cave(c);
        else if(kind==Discoveries.STASH)stash(c,emptied);
        else cross(c,emptied);
        p.setShader(null);
        return picture;
    }
    private void cave(Canvas c){
        shade(c,120,218,112,16);
        // Stones behind, the dark mouth, then the stones that frame it.
        for(float[] s:new float[][]{{62,74,46,38},{120,52,54,36},{180,72,48,40},{30,128,30,46},{212,126,30,48}})stone(c,s[0],s[1],s[2],s[3]);
        path.rewind();
        path.moveTo(74,222);path.lineTo(74,140);path.cubicTo(74,96,98,78,120,78);path.cubicTo(144,78,166,96,166,140);path.lineTo(166,222);path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(120,148,92,new int[]{0xff050607,0xff0b0b0c,0xff2d2823},new float[]{0,.62f,1},Shader.TileMode.CLAMP));
        c.drawPath(path,p);
        p.setShader(new LinearGradient(0,176,0,222,0x00000000,0xaa5d4a35,Shader.TileMode.CLAMP));
        c.drawPath(path,p);
        for(float[] s:new float[][]{{52,192,34,34},{190,192,36,34},{54,138,27,32},{188,136,28,34},{76,92,30,24},{166,92,31,25},{121,70,35,22}})stone(c,s[0],s[1],s[2],s[3]);
        for(float[] s:new float[][]{{84,214,13,9},{158,217,11,8},{26,216,14,9}})stone(c,s[0],s[1],s[2],s[3]);
        grass(c,40,216);grass(c,204,218);grass(c,98,58);
    }
    private void stash(Canvas c,boolean emptied){
        shade(c,120,212,86,15);
        if(emptied){
            p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(120,190,62,0xff2c1f14,0xff6e5236,Shader.TileMode.CLAMP));
            box.set(62,168,178,212);c.drawOval(box,p);
            for(float[] s:new float[][]{{44,186,32,23},{198,190,30,21},{152,214,27,17},{84,220,22,14}})stone(c,s[0],s[1],s[2],s[3]);
            return;
        }
        line(c,60,210,66,26,0xff6a4427,9);line(c,61,208,66,28,0xffa9743f,4);
        path.rewind();path.moveTo(68,28);path.cubicTo(98,22,112,44,140,34);path.lineTo(134,72);path.cubicTo(110,80,96,62,67,70);path.close();
        p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(68,28,138,74,0xffe05a45,0xff96281f,Shader.TileMode.CLAMP));c.drawPath(path,p);
        for(float[] s:new float[][]{{126,190,62,29},{122,146,49,24},{128,109,38,20},{121,80,27,15},{58,208,24,14},{194,212,20,12}})stone(c,s[0],s[1],s[2],s[3]);
    }
    private void cross(Canvas c,boolean emptied){
        if(emptied){
            p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(120,168,96,new int[]{0xffb9905c,0xff8f6b42,0x008f6b42},new float[]{.55f,.86f,1},Shader.TileMode.CLAMP));
            box.set(20,104,220,226);c.drawOval(box,p);
            p.setShader(new RadialGradient(120,176,62,0xff1d140d,0xff57402a,Shader.TileMode.CLAMP));
            box.set(62,132,178,204);c.drawOval(box,p);
            return;
        }
        shade(c,120,176,92,34);
        plank(c,40,112,200,212);plank(c,200,112,40,212);
        for(int i=0;i<3;i++)line(c,102+i*9,146,112+i*9,178,0xffd9b06f,5);
    }

    private void plank(Canvas c,float x0,float y0,float x1,float y1){
        line(c,x0,y0+3,x1,y1+3,0xff5b3a20,30);
        line(c,x0,y0,x1,y1,0xffc2935c,25);
        line(c,x0,y0-7,x1,y1-7,0xffe0b981,4);
        line(c,x0,y0+5,x1,y1+5,0xffa1743f,3);
    }
    private void shade(Canvas c,float x,float y,float wide,float high){
        p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(0x4d1d1a10);
        box.set(x-wide,y-high,x+wide,y+high);c.drawOval(box,p);
    }
    /** A worn stone lit from the upper left, with moss on its shoulder. */
    private void stone(Canvas c,float x,float y,float wide,float high){
        path.rewind();
        for(int i=0;i<=24;i++){
            double a=i*Math.PI/12,bump=1+.06*Math.sin(a*3+x)+.045*Math.sin(a*5+y);
            float px=(float)(x+wide*bump*Math.cos(a)),py=(float)(y+high*bump*Math.sin(a));
            if(i==0)path.moveTo(px,py);else path.lineTo(px,py);
        }
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(x-wide*.35f,y-high*.55f,wide*1.7f,new int[]{0xffc9c2b0,0xff8f8a7c,0xff45443f},new float[]{0,.48f,1},Shader.TileMode.CLAMP));
        c.drawPath(path,p);
        c.save();c.clipPath(path);
        p.setShader(new RadialGradient(x+wide*.35f,y-high*.95f,wide*.8f,0xb56f8f3c,0x006f8f3c,Shader.TileMode.CLAMP));
        c.drawCircle(x+wide*.35f,y-high*.95f,wide*.8f,p);
        line(c,x-wide*.5f,y+high*.1f,x-wide*.1f,y+high*.35f,0x55302e2a,2.5f);
        line(c,x+wide*.05f,y-high*.3f,x+wide*.4f,y,0x44302e2a,2.2f);
        c.restore();
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.6f);p.setColor(0xd02f2d28);
        c.drawPath(path,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void grass(Canvas c,float x,float y){
        for(int i=-3;i<=3;i++)line(c,x+i*4,y,x+i*9,y-22+Math.abs(i)*4,i%2==0?0xff5f9a34:0xff86bf45,3.4f);
    }
    private void line(Canvas c,float x0,float y0,float x1,float y1,int color,float wide){
        p.setShader(null);p.setColor(color);p.setStrokeWidth(wide);p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);c.drawLine(x0,y0,x1,y1,p);
        p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.BUTT);
    }

    /** The treasure map: six torn pieces on a table of dark cloth, empty where one is missing. */
    void treasureMap(Canvas c,float left,float top,float width,float height,int pieces){
        c.save();c.translate(left,top);c.scale(width/360,height/200);
        for(int i=0;i<Discoveries.PIECES;i++){
            float x=i%3*120,y=i/3*100;
            path.rewind();
            path.moveTo(x+edge(i%3>0,3),y+edge(i>2,3));
            for(int k=1;k<=6;k++)path.lineTo(x+k*20-(k==6?edge(i%3<2,3):0),y+edge(i>2,3)+(i>2?2.4f*(float)Math.sin(k*2.3+i%3):0));
            for(int k=1;k<=5;k++)path.lineTo(x+120-edge(i%3<2,3)+(i%3<2?2.4f*(float)Math.sin(k*2.7+i):0),y+k*20-(k==5?edge(i<3,3):0));
            for(int k=5;k>=0;k--)path.lineTo(x+k*20+(k==0?edge(i%3>0,3):0),y+100-edge(i<3,3)+(i<3?2.4f*(float)Math.sin(k*2.3+i%3):0));
            path.close();
            boolean found=(pieces>>i&1)!=0;
            p.setStyle(Paint.Style.FILL);
            if(!found){
                p.setShader(null);p.setColor(0x33f2dca4);c.drawPath(path,p);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setColor(0x88d8bd84);c.drawPath(path,p);
                p.setStyle(Paint.Style.FILL);p.setTypeface(GamePanels.HEADING);p.setTextSize(34);p.setColor(0x88d8bd84);
                c.drawText("?",x+60-p.measureText("?")/2,y+62,p);
                continue;
            }
            p.setShader(new RadialGradient(180,100,220,0xfff3dfac,0xffc99f5e,Shader.TileMode.CLAMP));c.drawPath(path,p);
            c.save();c.clipPath(path);drawing(c);c.restore();
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setShader(null);p.setColor(0xff7d5a2e);c.drawPath(path,p);
        }
        p.setStyle(Paint.Style.FILL);p.setShader(null);
        c.restore();
    }
    private static float edge(boolean torn,float gap){return torn?gap:0;}
    private final Path coast=new Path();
    /** What the whole map shows: a coast, hills, the way and the cross. */
    private void drawing(Canvas c){
        if(coast.isEmpty()){
            coast.moveTo(26,120);coast.cubicTo(10,70,58,22,120,30);coast.cubicTo(170,12,226,20,262,36);coast.cubicTo(330,34,352,84,336,122);
            coast.cubicTo(330,172,262,186,214,176);coast.cubicTo(168,196,120,170,92,182);coast.cubicTo(52,184,34,154,26,120);coast.close();
        }
        p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(0x2e6b8f4a);c.drawPath(coast,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xff6b4823);c.drawPath(coast,p);
        for(float[] hill:new float[][]{{84,84},{106,76},{214,64},{236,72},{150,132},{296,128}}){
            line(c,hill[0]-12,hill[1]+10,hill[0],hill[1]-9,0xff7d5a2e,2.6f);line(c,hill[0],hill[1]-9,hill[0]+13,hill[1]+10,0xff7d5a2e,2.6f);
        }
        for(int i=0;i<13;i++){
            float t=i/12f,x=60+t*212,y=148-60*t+16*(float)Math.sin(t*7);
            if(i%2==0)line(c,x,y,x+9,y-3,0xffa33a24,3.4f);
        }
        line(c,272,74,290,92,0xffb5261a,6);line(c,290,74,272,92,0xffb5261a,6);
        // A compass rose in the corner.
        line(c,40,166,40,192,0xff7d5a2e,2.4f);line(c,27,179,53,179,0xff7d5a2e,2.4f);
        p.setStyle(Paint.Style.FILL);
    }
}
