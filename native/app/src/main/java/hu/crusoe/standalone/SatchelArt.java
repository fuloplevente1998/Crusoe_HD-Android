package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** The satchel's layers in the same 106-pixel cell as Crusoe and his clothes. */
final class SatchelArt {
    private static final int SHADE=0xff4c301c,HIDE=0xff77502d,CORD=0xffd0a268;
    private static final float[] BULK={.68f,.89f,1.10f};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Shader cloth=new LinearGradient(-10,-8,12,16,0xffd4ae75,0xff94623a,Shader.TileMode.CLAMP);

    SatchelArt(){
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    /** In profile, the arm and torso sit in front of the bag. */
    void behind(Canvas c,int row,int level,float x,float y,float step){
        if(row!=1&&row!=2)return;
        c.save();
        c.translate(x-(row==2?13:9)-level*2,y-61+step);
        c.rotate(-8);
        c.scale((row==2?.55f:.47f)*BULK[level],1);
        pouch(c,level);
        c.restore();
    }

    /** From the back the flap is visible, from the front only the shoulder strap. */
    void over(Canvas c,int row,int level,float x,float y,float step){
        c.save();
        c.translate(x,y-61+step);
        if(row>=3){
            c.translate(row==3?-8:0,0);
            c.rotate(row==3?8:0);
            c.scale((row==3?.73f:1)*(.92f+.08f*level),1);
            strap(c,-9,-14,-8,0);
            pouch(c,level);
        }else if(row==2){
            strap(c,-4,-14,-5,4);
        }else{
            strap(c,row==0?-9:-5,-14,row==0?10:12,7);
        }
        c.restore();
    }

    private void strap(Canvas c,float x,float y,float endX,float endY){
        path.rewind();
        path.moveTo(x,y);
        path.quadTo((x+endX)*.53f,(y+endY)*.38f,endX,endY);
        c.drawPath(path,line(SHADE,4.4f));
        c.drawPath(path,line(0xff9a693d,3.0f));
        c.drawPath(path,line(CORD,1.15f));
    }

    private void pouch(Canvas c,int level){
        float base=13+level;
        path.rewind();
        path.moveTo(-10,-11);
        path.cubicTo(-14,-8,-15,base-3,-11,base);
        path.quadTo(0,base+4,11,base);
        path.cubicTo(15,base-2,14,-7,10,-10);
        path.quadTo(0,-12,-10,-11);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setShader(cloth);
        c.drawPath(path,p);
        p.setShader(null);
        c.drawPath(path,line(SHADE,1.5f));
        path.rewind();
        path.moveTo(-10,-10);
        path.quadTo(0,-13,11,-10);
        path.lineTo(10,0);
        path.quadTo(1,5,-11,0);
        path.close();
        p.setColor(0xffbd945f);p.setStyle(Paint.Style.FILL);
        c.drawPath(path,p);
        c.drawPath(path,line(HIDE,1.4f));
        c.drawOval(-2.2f,1.6f,2.2f,7.8f,line(CORD,1.2f));
        c.drawLine(-2.9f,4.6f,2.9f,4.6f,line(SHADE,1.8f));
        c.drawLine(-8,base-1,-5,base,line(CORD,.8f));
        c.drawLine(4,base,8,base-1,line(CORD,.8f));
    }

    private Paint line(int color,float width){
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        return p;
    }
}
