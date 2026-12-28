package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

/** The satchel's layers in the same 106-pixel cell as Crusoe and his clothes (satchel.png, build_satchel_atlas.py). */
final class SatchelArt {
    private static final int BACK=0,ASIDE=1,SIDE=2,VIEWS=3;
    private static final int SHADE=0xff4c301c,HIDE=0xff9a693d,CORD=0xffd9b071;
    private final Bitmap views;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),line=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DashPathEffect braid=new DashPathEffect(new float[]{1.7f,1.1f},0);
    private final Path path=new Path();
    private final Rect cell=new Rect();
    private final RectF place=new RectF();

    SatchelArt(Bitmap views){
        this.views=views;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    /** In profile, the arm and torso sit in front of the bag. */
    void behind(Canvas c,int row,int level,float x,float y,float step){
        if(row!=1&&row!=2)return;
        // The fuller it is, the further it stands out from his back.
        float wide=(row==2?14:12)*(1+.30f*level);
        bag(c,SIDE,x-(row==2?2.5f:7)-wide/2,y-46.5f+step,wide,29+level);
    }

    /** From the back the flap is visible, from the front only the shoulder strap. */
    void over(Canvas c,int row,int level,float x,float y,float step){
        c.save();
        c.translate(x,y-61+step);
        if(row==4){
            strap(c,-9,-15,-8,-6);
            bag(c,BACK,0,14.5f+level*.7f,24+2.2f*level,28+level);
        }else if(row==3){
            strap(c,-3,-15,-6,-6);
            bag(c,ASIDE,-7-level,14.5f+level*.7f,19.5f+2.6f*level,29+level);
        }else if(row==2){
            strap(c,-3,-14,-3.5f,4);
        }else{
            strap(c,row==0?-9:-5,-14,row==0?10:12,7);
        }
        c.restore();
    }

    private void strap(Canvas c,float x,float y,float endX,float endY){
        path.rewind();
        path.moveTo(x,y);
        path.quadTo((x+endX)*.53f,(y+endY)*.38f,endX,endY);
        c.drawPath(path,line(SHADE,3.8f));
        c.drawPath(path,line(HIDE,2.6f));
        line.setPathEffect(braid);
        c.drawPath(path,line(CORD,1.7f));
        line.setPathEffect(null);
    }

    /** `y` is its lower edge. */
    private void bag(Canvas c,int view,float x,float y,float wide,float high){
        int size=views.getWidth()/VIEWS;
        cell.set(view*size,0,view*size+size,views.getHeight());
        // The cells are as high as the bag; each view fills its own share of the width.
        float share=view==SIDE?.57f:.96f,tall=view==BACK?.85f:.97f;
        place.set(x-wide/share/2,y-high/tall,x+wide/share/2,y);
        c.drawBitmap(views,cell,place,paint);
    }

    private Paint line(int color,float width){
        line.setColor(color);
        line.setStrokeWidth(width);
        return line;
    }
}
