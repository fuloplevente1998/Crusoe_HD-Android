package hu.crusoe.standalone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.view.MotionEvent;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * A look around for a picture: the buttons go, the island stands still, a drag turns the view and
 * two fingers bring it nearer. The picture is saved where Android's file chooser says.
 */
final class PhotoMode {
    static final int CREATE=4177;
    private static final float SHUTTER=52, CLOSE=34, HINT=4;
    private final GameView view;
    private final GameActivity activity;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    boolean on;
    private boolean shooting;
    private int finger=-1;
    private float lastX, lastY, downX, downY, shown;
    private String said="";
    private float saidFor;
    private long at;
    /** The picture taken and not yet written. */
    private Bitmap taken;

    PhotoMode(GameView view,GameActivity activity){this.view=view;this.activity=activity;}

    void open(){
        on=true;finger=-1;shown=0;said="";saidFor=0;at=0;
        view.resetInput();view.invalidate();
    }
    void close(){
        on=false;finger=-1;
        view.resetInput();view.invalidate();
    }

    private float shutterX(){return view.wide()/2;}
    private float shutterY(){return view.high()-view.edge.bottom-90;}
    private float closeX(){return view.wide()-view.edge.right-62;}
    private float closeY(){return view.edge.top+62;}

    void draw(Canvas c){
        if(shooting)return;
        long now=System.nanoTime();
        float dt=at==0?0:Math.min(.1f,(now-at)/1e9f);
        at=now;shown+=dt;saidFor=Math.max(0,saidFor-dt);
        float x=shutterX(),y=shutterY();
        p.setStyle(Paint.Style.FILL);p.setColor(0x99102e2e);c.drawCircle(x,y,SHUTTER,p);
        p.setColor(0xfffff6e0);c.drawCircle(x,y,SHUTTER-12,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);p.setColor(0xffe7c46a);c.drawCircle(x,y,SHUTTER-3,p);
        x=closeX();y=closeY();
        p.setStyle(Paint.Style.FILL);p.setColor(0x99102e2e);c.drawCircle(x,y,CLOSE,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(6);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(0xfffff6e0);
        c.drawLine(x-12,y-12,x+12,y+12,p);c.drawLine(x-12,y+12,x+12,y-12,p);
        p.setStyle(Paint.Style.FILL);
        String words=saidFor>0?said:shown<HINT?"Húzd a képet a körbenézéshez":"";
        if(!words.isEmpty())view.plate(c,words,shutterY()-SHUTTER-28);
    }

    /** All fingers are its own, but for the two that pinch. */
    boolean touch(MotionEvent event,int action,int index,int pointer){
        float x=view.touchX(event.getX(index)),y=view.touchY(event.getY(index));
        if((action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN)&&finger<0){
            finger=pointer;lastX=downX=x;lastY=downY=y;
        }else if(action==MotionEvent.ACTION_MOVE){
            int i=event.findPointerIndex(finger);
            if(i>=0){
                float mx=view.touchX(event.getX(i)),my=view.touchY(event.getY(i));
                view.look(mx-lastX,my-lastY);
                lastX=mx;lastY=my;
                view.invalidate();
            }
        }else if((action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP)&&pointer==finger){
            finger=-1;
            if(Math.hypot(x-downX,y-downY)<30){
                view.performClick();
                if(Math.hypot(x-shutterX(),y-shutterY())<SHUTTER+14)shoot();
                else if(Math.hypot(x-closeX(),y-closeY())<CLOSE+18)close();
            }
        }else if(action==MotionEvent.ACTION_CANCEL)finger=-1;
        return true;
    }

    /** The 3D picture from its own surface, or the view's drawing without the buttons. */
    void shoot(){
        if(taken!=null)return;
        IslandRenderer island=view.island();
        if(island!=null&&island.shows())island.picture(under->{
            if(under==null)tell("Nem sikerült menteni a képet.");else develop(under);
        });
        else develop(null);
    }
    private void develop(Bitmap under){
        int wide=view.getWidth(),high=view.getHeight();
        if(!on||wide<=0||high<=0)return;
        try{
            Bitmap out=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(out);
            c.drawColor(0xff102e2e);
            if(under!=null)c.drawBitmap(under,null,new Rect(0,0,wide,high),new Paint(Paint.FILTER_BITMAP_FLAG));
            shooting=true;
            try{view.draw(c);}finally{shooting=false;}
            taken=out;
        }catch(OutOfMemoryError none){
            tell("Nem sikerült menteni a képet.");
            return;
        }
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/png")
            .putExtra(Intent.EXTRA_TITLE,"crusoe-"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))+".png");
        try{activity.startActivityForResult(intent,CREATE);}
        catch(android.content.ActivityNotFoundException none){
            taken=null;
            tell("A fájlválasztó nem érhető el ezen az eszközön.");
        }
    }

    /** The answer of the file chooser. */
    void result(int resultCode,Intent data){
        Bitmap picture=taken;
        Uri to=data==null?null:data.getData();
        if(resultCode!=Activity.RESULT_OK||to==null){taken=null;return;}
        if(picture==null){tell("Nem sikerült menteni a képet.");return;}
        // Packing a whole screen takes a moment: not on the thread that draws.
        new Thread(()->{
            boolean kept=write(picture,to);
            view.post(()->{taken=null;tell(kept?"Kép elmentve":"Nem sikerült menteni a képet.");});
        },"photo").start();
    }
    private boolean write(Bitmap picture,Uri to){
        try(OutputStream out=activity.getContentResolver().openOutputStream(to,"w")){
            return out!=null&&picture.compress(Bitmap.CompressFormat.PNG,100,out);
        }catch(IOException|RuntimeException failed){return false;}
    }
    private void tell(String words){
        said=words;saidFor=3;at=0;
        view.invalidate();
    }
    String told(){return saidFor>0?said:"";}
}
