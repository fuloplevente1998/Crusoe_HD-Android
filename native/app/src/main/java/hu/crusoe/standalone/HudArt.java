package hu.crusoe.standalone;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * The painted parts of the windows and buttons, from assets/art/hud (built by scripts/build_hud_art.py):
 * parchment, leather, the stitched frame, the cream button and the brass pin. Used on the main thread only.
 */
final class HudArt {
    private HudArt(){}
    /** The frame's border and the square of its brass corner, in the pixels of its picture. */
    private static final int BORDER=36, CORNER=52;
    private static final Map<String,Bitmap> PICTURES=new HashMap<>();
    private static final Paint PAINT=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private static final Rect FROM=new Rect();
    private static final RectF TO=new RectF();
    private static AssetManager assets;
    private static final ColorFilter NIGHT_SHEET=multiply(0xff253b42), NIGHT_BUTTON=multiply(0xff32505a), NIGHT_LEATHER=multiply(0xffaaa6b8);
    private static ColorFilter multiply(int color){return new PorterDuffColorFilter(color,PorterDuff.Mode.MULTIPLY);}

    static void open(Context context){assets=context.getApplicationContext().getAssets();}

    static Bitmap get(String name){
        Bitmap picture=PICTURES.get(name);
        if(picture==null){
            try(InputStream in=assets.open("art/hud/"+name+".webp")){
                BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
                picture=BitmapFactory.decodeStream(in,null,options);
                if(picture==null)throw new IOException("Invalid image");
            }catch(IOException e){throw new IllegalStateException("Cannot load HUD art: "+name,e);}
            PICTURES.put(name,picture);
        }
        return picture;
    }

    /** The picture as a ground that repeats, `tile` of the canvas wide. Mirrored, so no seam shows. */
    static Shader ground(String name,float tile){
        Bitmap picture=get(name);
        BitmapShader shader=new BitmapShader(picture,Shader.TileMode.MIRROR,Shader.TileMode.MIRROR);
        Matrix matrix=new Matrix();
        matrix.setScale(tile/picture.getWidth(),tile/picture.getWidth());
        shader.setLocalMatrix(matrix);
        return shader;
    }

    /** After dark the painted parts are the same pictures, darkened. */
    static ColorFilter tint(String name){
        if(!Paper.night()||name.equals("pin"))return null;
        return name.equals("parchment")?NIGHT_SHEET:name.equals("button")?NIGHT_BUTTON:NIGHT_LEATHER;
    }

    static void draw(Canvas canvas,String name,float left,float top,float right,float bottom,int alpha){
        PAINT.setColorFilter(tint(name));
        PAINT.setAlpha(alpha);
        TO.set(left,top,right,bottom);
        canvas.drawBitmap(get(name),null,TO,PAINT);
    }

    /** The stitched frame round the box; `border` is how wide its leather comes out. */
    static void frame(Canvas canvas,Rect box,float border){
        Bitmap picture=get("frame");
        int wide=picture.getWidth(),high=picture.getHeight();
        float scale=border/(BORDER-2),corner=Math.min(CORNER*scale,Math.min(box.width(),box.height())/2f),thick=BORDER*scale;
        PAINT.setColorFilter(tint("frame"));
        PAINT.setAlpha(255);
        // The straight edges repeat a whole number of times, so the stitches keep their length.
        run(canvas,picture,CORNER,0,wide-CORNER,BORDER,box.left+corner,box.top,box.right-corner,box.top+thick,true,scale);
        run(canvas,picture,CORNER,high-BORDER,wide-CORNER,high,box.left+corner,box.bottom-thick,box.right-corner,box.bottom,true,scale);
        run(canvas,picture,0,CORNER,BORDER,high-CORNER,box.left,box.top+corner,box.left+thick,box.bottom-corner,false,scale);
        run(canvas,picture,wide-BORDER,CORNER,wide,high-CORNER,box.right-thick,box.top+corner,box.right,box.bottom-corner,false,scale);
        for(int i=0;i<4;i++){
            boolean right=i%2==1,low=i>1;
            FROM.set(right?wide-CORNER:0,low?high-CORNER:0,right?wide:CORNER,low?high:CORNER);
            float x=right?box.right-corner:box.left,y=low?box.bottom-corner:box.top;
            TO.set(x,y,x+corner,y+corner);
            canvas.drawBitmap(picture,FROM,TO,PAINT);
        }
    }
    private static void run(Canvas canvas,Bitmap picture,int fromLeft,int fromTop,int fromRight,int fromBottom,
                            float left,float top,float right,float bottom,boolean across,float scale){
        float length=across?right-left:bottom-top;
        if(length<=0)return;
        int piece=across?fromRight-fromLeft:fromBottom-fromTop;
        int times=Math.max(1,Math.round(length/(piece*scale)));
        float step=length/times;
        FROM.set(fromLeft,fromTop,fromRight,fromBottom);
        for(int i=0;i<times;i++){
            if(across)TO.set(left+i*step,top,left+(i+1)*step,bottom);
            else TO.set(left,top+i*step,right,top+(i+1)*step);
            canvas.drawBitmap(picture,FROM,TO,PAINT);
        }
    }
}
