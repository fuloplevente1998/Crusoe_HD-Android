package hu.crusoe.standalone;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * The painted pictures of the newer things of the 2D view, one file each in assets/art/painted.
 * They are cut from the sheets of art/items/painted by scripts/build_painted_art.py. Used on the main thread only.
 */
final class Painted {
    private static final Paint PAINT=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),SHADE=new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF TO=new RectF();
    private static final Path CORNERS=new Path();
    private static float cornersWide,cornersHigh;
    private static final Rect FROM=new Rect();
    private static final Map<String,Bitmap> PICTURES=new HashMap<>();
    /** The last two pictures of the story, the newest first; they are large. */
    private static final Bitmap[] SCENES=new Bitmap[2];
    private static final String[] SCENE_NAMES=new String[2];
    /** Not yet earned: grey and faint. */
    private static final ColorFilter FAINT;
    private static AssetManager assets;
    static{
        ColorMatrix grey=new ColorMatrix();grey.setSaturation(.06f);FAINT=new ColorMatrixColorFilter(grey);
        SHADE.setShader(new RadialGradient(0,0,1,new int[]{0x801a140c,0x661a140c,0x001a140c},new float[]{0,.5f,1},Shader.TileMode.CLAMP));
    }
    private Painted(){}

    static void open(Context context){assets=context.getApplicationContext().getAssets();}

    private static Bitmap load(String name){
        try(InputStream in=assets.open("art/painted/"+name+".webp")){
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            Bitmap picture=BitmapFactory.decodeStream(in,null,options);
            if(picture==null)throw new IOException("Invalid image");
            return picture;
        }catch(IOException e){throw new IllegalStateException("Cannot load painted art: "+name,e);}
    }
    static Bitmap get(String name){
        Bitmap picture=PICTURES.get(name);
        if(picture==null){picture=load(name);picture.setHasMipMap(true);PICTURES.put(name,picture);}
        return picture;
    }

    /** Stands with the middle of its lower edge at x, foot. */
    static void stand(Canvas c,String name,float x,float foot,float wide){stand(c,name,x,foot,wide,255);}
    static void stand(Canvas c,String name,float x,float foot,float wide,int solid){
        Bitmap picture=get(name);float high=wide*picture.getHeight()/picture.getWidth();
        into(c,picture,x-wide/2,foot-high,wide,high,solid,null);
    }
    /** Lies round x, y; `size` is what one dot of the picture measures. */
    static void lie(Canvas c,String name,float x,float y,float size,int solid){
        Bitmap picture=get(name);float wide=picture.getWidth()*size,high=picture.getHeight()*size;
        into(c,picture,x-wide/2,y-high/2,wide,high,solid,null);
    }
    static void box(Canvas c,String name,float left,float top,float wide,float high){into(c,get(name),left,top,wide,high,255,null);}
    /** As large as fits a square of that size, on its lower edge. */
    static void fit(Canvas c,String name,float x,float foot,float size){
        Bitmap picture=get(name);stand(c,name,x,foot,size*Math.min(1,(float)picture.getWidth()/picture.getHeight()));
    }
    /** A strip of the picture, from and to as shares of its width. */
    static void strip(Canvas c,String name,float from,float to,float x,float foot,float wide,float high){
        Bitmap picture=get(name);
        FROM.set((int)(picture.getWidth()*from),0,(int)(picture.getWidth()*to),picture.getHeight());TO.set(x-wide/2,foot-high,x+wide/2,foot);
        plain(255,null);c.drawBitmap(picture,FROM,TO,PAINT);
    }
    static void medal(Canvas c,int medal,boolean earned,float x,float y,float size){
        into(c,get("medal-"+medal),x-size/2,y-size/2,size,size,earned?255:120,earned?null:FAINT);
    }
    /** The soft shadow of a thing on the ground. */
    static void shade(Canvas c,float x,float y,float wide,float high){
        c.save();c.translate(x,y);c.scale(wide,high);c.drawCircle(0,0,1,SHADE);c.restore();
    }
    /** A picture of the story over the whole of width by height; what is too much goes above and below. */
    static void scene(Canvas c,String name,float width,float height){
        if(width<8||height<8)return;
        if(!name.equals(SCENE_NAMES[0])){
            Bitmap picture=name.equals(SCENE_NAMES[1])?SCENES[1]:load("scene-"+name);
            SCENES[1]=SCENES[0];SCENE_NAMES[1]=SCENE_NAMES[0];SCENES[0]=picture;SCENE_NAMES[0]=name;
        }
        Bitmap picture=SCENES[0];
        int w=picture.getWidth(),h=picture.getHeight(),wide=Math.min(w,Math.round(h*width/height)),high=Math.min(h,Math.round(w*height/width));
        int left=(w-wide)/2,top=Math.round((h-high)*.62f);
        FROM.set(left,top,left+wide,top+high);TO.set(0,0,width,height);
        if(width!=cornersWide||height!=cornersHigh){
            float round=Math.min(width,height)*.07f;cornersWide=width;cornersHigh=height;
            CORNERS.rewind();CORNERS.addRoundRect(TO,round,round,Path.Direction.CW);
        }
        c.save();c.clipPath(CORNERS);plain(255,null);c.drawBitmap(picture,FROM,TO,PAINT);c.restore();
    }
    private static void into(Canvas c,Bitmap picture,float left,float top,float wide,float high,int solid,ColorFilter filter){
        TO.set(left,top,left+wide,top+high);plain(solid,filter);c.drawBitmap(picture,null,TO,PAINT);
    }
    private static void plain(int solid,ColorFilter filter){PAINT.setAlpha(solid);PAINT.setColorFilter(filter);}
}
