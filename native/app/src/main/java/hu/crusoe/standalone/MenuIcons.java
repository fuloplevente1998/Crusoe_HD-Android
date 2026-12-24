package hu.crusoe.standalone;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Line icons of the title screen and the settings, drawn on a 24 unit grid. */
final class MenuIcons {
    static final int FLAG=0,CLOUD=1,SLIDERS=2,ARROW=3,CLOSE=4,BACK=5,SOUND=6,PICTURE=7,BUZZ=8,CHECK=9;
    private MenuIcons(){}

    static void draw(Canvas c,Paint p,int kind,float x,float y,float size,int color,float weight){
        c.save();
        c.translate(x,y);
        c.scale(size/24,size/24);
        p.setShader(null);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(weight);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(shape(kind),p);
        p.setStyle(Paint.Style.FILL);
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStrokeJoin(Paint.Join.MITER);
        p.setStrokeWidth(0);
        c.restore();
    }

    private static Path shape(int kind){
        Path s=new Path();
        switch(kind){
            case FLAG -> {
                line(s,6,21,6,4);
                s.moveTo(6,4.5f);s.cubicTo(10,2.1f,13,6.7f,18,4.5f);s.lineTo(18,13.1f);
                s.cubicTo(13,15.3f,10,10.7f,6,13.1f);
            }
            case CLOUD -> {
                s.moveTo(7,18.5f);s.lineTo(17,18.5f);
                s.cubicTo(22,18.4f,22.6f,11.3f,17.6f,10.6f);
                s.cubicTo(16.6f,4,7.6f,3.4f,6.2f,9.4f);
                s.cubicTo(1.6f,10,1.8f,18.2f,7,18.5f);
                line(s,12,16,12,11);line(s,9.7f,13.2f,12,11,14.3f,13.2f);
            }
            case SLIDERS -> {
                for(int i=0;i<3;i++){
                    float y=7+5*i,knob=i==0?14.5f:i==1?9.5f:15.5f;
                    line(s,4,y,knob-2.3f,y);
                    line(s,knob+2.3f,y,20,y);
                    s.addCircle(knob,y,2.3f,Path.Direction.CW);
                }
            }
            case ARROW -> {line(s,5,12,18,12);line(s,13,6.5f,18.5f,12,13,17.5f);}
            case BACK -> {line(s,19,12,6,12);line(s,11,6.5f,5.5f,12,11,17.5f);}
            case CLOSE -> {line(s,6,6,18,18);line(s,18,6,6,18);}
            case SOUND -> {
                line(s,4,9.5f,8,9.5f,13,5.5f,13,18.5f,8,14.5f,4,14.5f,4,9.5f);
                s.moveTo(16.5f,9);s.quadTo(18.8f,12,16.5f,15);
                s.moveTo(19,6.5f);s.quadTo(23,12,19,17.5f);
            }
            case PICTURE -> {
                s.addRoundRect(3,5,21,19,2.5f,2.5f,Path.Direction.CW);
                line(s,3.5f,16.5f,8.5f,11.5f,12.5f,15.5f,15.1f,12.9f,20.5f,17.9f);
                s.addCircle(16,9.3f,1.4f,Path.Direction.CW);
            }
            case BUZZ -> {
                s.addRoundRect(8,4,16,20,2,2,Path.Direction.CW);
                line(s,4.5f,9,4.5f,15);line(s,19.5f,9,19.5f,15);
            }
            case CHECK -> line(s,5,12.5f,9.6f,17.1f,19,7.5f);
            default -> throw new IllegalArgumentException("icon "+kind);
        }
        return s;
    }

    private static void line(Path s,float... points){
        s.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2)s.lineTo(points[i],points[i+1]);
    }

    /** The same icon beside the text of an ordinary button. */
    static final class Icon extends Drawable {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int kind,size,color,selected;
        private final float weight;

        Icon(int kind,int size,int color,int selected,float weight){
            this.kind=kind;this.size=size;this.color=color;this.selected=selected;this.weight=weight;
            setBounds(0,0,size,size);
        }
        @Override public void draw(Canvas canvas){
            boolean on=false;
            for(int state:getState())on|=state==android.R.attr.state_selected;
            Rect at=getBounds();
            float side=Math.min(at.width(),at.height());
            MenuIcons.draw(canvas,paint,kind,at.exactCenterX()-side/2,at.exactCenterY()-side/2,side,on?selected:color,weight);
        }
        @Override public boolean isStateful(){return color!=selected;}
        @Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
        @Override public int getIntrinsicWidth(){return size;}
        @Override public int getIntrinsicHeight(){return size;}
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
