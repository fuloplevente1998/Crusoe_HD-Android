package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;

/** A single cached path of diagonal strands, shared by the sheet and map styles. */
final class PanelRope {
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path rim=new Path(), strands=new Path();
    private final RectF last=new RectF();
    private final float unit;

    PanelRope(float unit){
        this.unit=unit;
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
    }

    void draw(Canvas canvas,float l,float t,float r,float b,float radius){
        if(last.left!=l||last.top!=t||last.right!=r||last.bottom!=b){
            last.set(l,t,r,b);
            rim.rewind();
            rim.addRoundRect(last,radius,radius,Path.Direction.CW);
            strands.rewind();
            PathMeasure measure=new PathMeasure(rim,true);
            float[] p=new float[2],v=new float[2];
            int count=Math.max(1,Math.round(measure.getLength()/(4.8f*unit)));
            for(int i=0;i<count;i++){
                measure.getPosTan(measure.getLength()*i/count,p,v);
                float dx=(v[0]-v[1])*unit,dy=(v[1]+v[0])*unit;
                strands.moveTo(p[0]-dx,p[1]-dy);
                strands.lineTo(p[0]+dx,p[1]+dy);
            }
        }
        stroke(canvas,rim,4.6f,0xff402611);
        stroke(canvas,rim,3.3f,0xffb77937);
        stroke(canvas,strands,1.5f,0xff784822);
        canvas.save();
        canvas.translate(0,-.7f*unit);
        stroke(canvas,strands,.86f,0xffffda8b);
        canvas.restore();
    }

    private void stroke(Canvas canvas,Path path,float width,int color){
        pen.setColor(color);
        pen.setStrokeWidth(width*unit);
        canvas.drawPath(path,pen);
    }
}
