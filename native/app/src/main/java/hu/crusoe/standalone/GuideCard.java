package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;

/** The card of the guided first day on the screen: what to do, how far and which way. */
final class GuideCard {
    private static final int GOLD=0xffedc37e, IVORY=0xfff6efd9, INK=0xe6102e2e;
    final RectF bounds=new RectF();
    private final RectF close=new RectF();
    private final TextPaint text=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path arrow=new Path();
    private int shownStep;
    private float fresh;

    GuideCard(){
        arrow.moveTo(0,-15);arrow.lineTo(11,11);arrow.lineTo(0,5);arrow.lineTo(-11,11);arrow.close();
    }

    /** yaw: the camera of the 3D view, 0 in 2D. */
    void draw(Canvas c,GameEngine game,FirstDay.Step step,boolean twoHanded,float left,float top,float width,float yaw,float dt){
        bounds.setEmpty();close.setEmpty();
        if(step==null){shownStep=0;return;}
        if(step.number()!=shownStep){shownStep=step.number();fresh=1.4f;}
        fresh=Math.max(0,fresh-dt);
        String body=Texts.t(step.number()!=FirstDay.WALK?step.text()
            :twoHanded?"A bal oldali karral jársz, jobb oldalt húzva nézel körül.":"A karral jársz, vagy koppints oda, ahová menni szeretnél.");
        boolean way=step.target()>=0;
        float side=way?66:0,inner=width-32-side;
        text.setTypeface(GamePanels.BODY);text.setTextSize(17);
        java.util.List<String> lines=wrap(body,inner);
        float height=46+lines.size()*22;
        bounds.set(left,top,left+width,top+Math.max(height,way?88:0));
        pen.setStyle(Paint.Style.FILL);pen.setColor(INK);
        c.drawRoundRect(bounds,15,15,pen);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(fresh>0?3:1.6f);
        pen.setColor(fresh>0?0xffffdc97:0xffb49b69);
        c.drawRoundRect(bounds,15,15,pen);
        // The first line of the card: the step in gold, and a cross to be rid of the guide.
        text.setTypeface(GamePanels.HEADING);
        String title=Texts.t(step.title()),count=step.number()+"/"+FirstDay.STEPS;
        text.setTextSize(15);
        float counted=text.measureText(count),right=left+width-40;
        text.setColor(0xff9ddbdd);c.drawText(count,right-counted,top+27,text);
        text.setTextSize(19);
        text.setTextSize(Math.min(19,19*(right-counted-12-left-16)/text.measureText(title)));
        text.setColor(GOLD);c.drawText(title,left+16,top+28,text);
        close.set(left+width-40,top,left+width,top+40);
        pen.setColor(0xffc9b88d);pen.setStrokeWidth(2.4f);pen.setStrokeCap(Paint.Cap.ROUND);
        float x=close.centerX()-2,y=close.centerY()+1;
        c.drawLine(x-6,y-6,x+6,y+6,pen);c.drawLine(x+6,y-6,x-6,y+6,pen);
        text.setTypeface(GamePanels.BODY);text.setTextSize(17);text.setColor(IVORY);
        for(int i=0;i<lines.size();i++)c.drawText(lines.get(i),left+16,top+51+i*22,text);
        if(!way)return;
        float dx=step.target()%180+.5f-game.x,dy=step.target()/180+.5f-game.y;
        double sin=Math.sin(yaw),cos=Math.cos(yaw);
        float turn=(float)Math.toDegrees(Math.atan2(dx*cos-dy*sin,-(dx*sin+dy*cos)));
        c.save();c.translate(left+width-36,top+50);
        c.rotate(turn);
        pen.setStyle(Paint.Style.FILL);pen.setColor(GOLD);c.drawPath(arrow,pen);
        c.restore();
        text.setTextSize(14);text.setColor(0xff9ddbdd);
        String steps=Math.max(1,Math.round((float)Math.hypot(dx,dy)))+(Texts.english?" steps":" lépés");
        c.drawText(steps,left+width-36-text.measureText(steps)/2,top+79,text);
    }
    boolean onClose(float x,float y){return close.contains(x,y);}

    private java.util.List<String> wrap(String s,float width){
        java.util.List<String> lines=new java.util.ArrayList<>();
        String line="";
        for(String word:s.split(" ")){
            String longer=line.isEmpty()?word:line+" "+word;
            if(!line.isEmpty()&&text.measureText(longer)>width){lines.add(line);line=word;}
            else line=longer;
        }
        lines.add(line);
        return lines;
    }
}
