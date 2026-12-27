package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** The caves, stashes and the cross of Discoveries, and the treasure map. */
final class DiscoveryArt {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path path=new Path();

    /** On the ground of the 2D view: x is the middle, y the foot of the tile. */
    void onTile(Canvas c,Discoveries finds,int tile,float x,float y){
        int kind=finds.kindAt(tile);
        if(kind==Discoveries.NOTHING)return;
        float size=kind==Discoveries.CAVE?124:kind==Discoveries.STASH?62:70;
        float foot=y+(kind==Discoveries.CAVE?14:4);
        if(kind!=Discoveries.CROSS)Painted.shade(c,x+size*.05f,foot-size*.07f,size*.5f,size*.13f);
        draw(c,kind,finds.emptied(tile),x,foot,size);
    }
    /** x is the middle, y the lower edge. */
    void draw(Canvas c,int kind,boolean emptied,float x,float y,float size){
        Painted.fit(c,kind==Discoveries.CAVE?"cave":kind==Discoveries.STASH?emptied?"cairn-open":"cairn":emptied?"hole":"planks",x,y,size);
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
