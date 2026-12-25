package hu.crusoe.standalone;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.io.*;

/** One item identity across the world, backpack and crafting requirements. */
public final class ItemArt {
    private final Bitmap[] atlases;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect source=new Rect();
    private final RectF target=new RectF();
    // The mapping itself lives in ItemArtMap so engine checks can audit it
    // without Android; this class only renders it.
    public ItemArt(Context context,Bitmap objects){
        atlases=new Bitmap[]{objects,loadB64(context,"fauna"),loadB64(context,"shore"),loadB64(context,"gear"),loadB64(context,"supplies"),
            load(context,"broken-raft.png"),load(context,"camp.webp"),load(context,"expansion1.webp"),load(context,"expansion2.webp"),load(context,"worn1.webp"),load(context,"worn2.webp")};
    }
    private static Bitmap load(Context context,String name){
        try(InputStream in=context.getAssets().open("art/"+name)){
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            Bitmap bitmap=BitmapFactory.decodeStream(in,null,options);if(bitmap==null)throw new IOException("Invalid image");return bitmap;
        }catch(IOException e){throw new IllegalStateException("Cannot load item art: "+name,e);}
    }
    // Some atlases ship base64-encoded (*.png.b64): the snapshot push
    // that delivers this branch carries UTF-8 text only, no binary files.
    static Bitmap loadB64(Context context,String name){
        try(InputStream in=context.getAssets().open("art/"+name+".png.b64")){
            // InputStream.readAllBytes is missing before Android 13.
            ByteArrayOutputStream encoded=new ByteArrayOutputStream(Math.max(1024,in.available()));
            byte[] part=new byte[16384];
            for(int count;(count=in.read(part))>0;)encoded.write(part,0,count);
            byte[] png=android.util.Base64.decode(encoded.toByteArray(),android.util.Base64.DEFAULT);
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            Bitmap bitmap=BitmapFactory.decodeByteArray(png,0,png.length,options);
            if(bitmap==null)throw new IOException("Invalid image");return bitmap;
        }catch(IOException e){throw new IllegalStateException("Cannot load item art: "+name,e);}
    }
    static float brokenRaftWaterline(float bottom,float height){return bottom-height*.22f;}

    public void draw(Canvas canvas,int id,float x,float bottom,float width,float height){
        if(id<0||id>=ExpansionCatalog.TOTAL_ITEMS)return;
        int sheet=ItemArtMap.SHEET[id];
        if(sheet<0)return; // The unused placeholder of the original catalogue.
        Bitmap atlas=atlases[sheet];
        if(sheet==ItemArtMap.BROKEN_RAFT_SHEET){
            source.set(0,0,atlas.getWidth(),atlas.getHeight());
            float drawWidth=width*.78f;
            float drawHeight=drawWidth*atlas.getHeight()/atlas.getWidth();
            float waterline=brokenRaftWaterline(bottom,height);
            target.set(x-drawWidth/2,waterline-drawHeight,x+drawWidth/2,waterline);
        }else{
            int cell=ItemArtMap.CELL[id];
            source.set(cell%4*atlas.getWidth()/4,cell/4*atlas.getHeight()/4,(cell%4+1)*atlas.getWidth()/4,(cell/4+1)*atlas.getHeight()/4);
            // Every sheet keeps a margin around its cells, so no
            // per-cell crop correction is needed.
            target.set(x-width/2,bottom-height,x+width/2,bottom);
        }
        canvas.drawBitmap(atlas,source,target,paint);
    }
    public Drawable icon(int id){return new Drawable(){
        @Override public void draw(Canvas canvas){Rect b=getBounds();ItemArt.this.draw(canvas,id,b.exactCenterX(),b.bottom,b.width(),b.height());}
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    };}
}
