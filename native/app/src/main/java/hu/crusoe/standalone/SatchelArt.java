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
    private static final int SHADE=0xff4c301c,HIDE=0xff9a693d,CORD=0xffcfa262;
    // At work, by pose, in the units of the cell: where it hangs behind his shoulder, the lean of his back
    // in degrees and its length; from where on his shoulder to where on his belt the strap goes.
    private static final float[][] WORK={
        {50,41,46,.86f,56,40,49,57},{47,34,18,.95f,50,35,58,54},{43,31,0,1,46,31,60,50},{40,32,-4,1,44,32,62,50},
        {41,39,-8,.95f,43,43,59,57},{47,45,38,.88f,53,43,50,61},{50,50,28,.88f,55,48,60,72},{53,52,36,.86f,58,50,56,72}};
    private final Bitmap views;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),line=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final DashPathEffect braid=new DashPathEffect(new float[]{1.6f,1.5f},0);
    private final Path path=new Path();
    private final Rect cell=new Rect();
    private final RectF place=new RectF();

    SatchelArt(Bitmap views){
        this.views=views;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.BUTT);
    }

    /** In profile, the arm and torso sit in front of the bag. */
    void behind(Canvas c,int row,int level,float x,float y,float step){
        if(row!=1&&row!=2)return;
        // The fuller it is, the further it stands out from his back.
        float wide=(row==2?14:12)*(1+.30f*level);
        bag(c,SIDE,x-(row==2?2.5f:7)-wide/2,y-46.5f+step,wide,29+level);
    }

    /** `x` and `y` are the corner of the cell. */
    void behindWork(Canvas c,int pose,int level,float x,float y){
        float[] at=WORK[pose];
        c.save();
        c.translate(x+at[0],y+at[1]);
        c.rotate(at[2]);
        c.scale(at[3],at[3]);
        float wide=12*(1+.30f*level);
        bag(c,SIDE,3-wide/2,28+level,wide,29+level);
        c.restore();
    }
    void overWork(Canvas c,int pose,float x,float y){
        float[] at=WORK[pose];
        c.save();
        c.translate(x+at[4],y+at[5]);
        strap(c,0,0,at[6]-at[4],at[7]-at[5]);
        c.restore();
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
        c.drawPath(path,line(SHADE,3.4f));
        c.drawPath(path,line(HIDE,2.4f));
        line.setPathEffect(braid);
        c.drawPath(path,line(CORD,1.5f));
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
