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
    private final Bitmap[] cooked=new Bitmap[Kitchen.PAIRS];
    // The mapping itself lives in ItemArtMap so engine checks can audit it
    // without Android; this class only renders it.
    public ItemArt(Context context,Bitmap objects){
        atlases=new Bitmap[]{objects,loadB64(context,"fauna"),loadB64(context,"shore"),loadB64(context,"gear"),loadB64(context,"supplies"),
            load(context,"broken-raft.png"),load(context,"camp.webp"),load(context,"expansion1.webp"),load(context,"expansion2.webp"),load(context,"worn1.webp"),load(context,"worn2.webp"),load(context,"torch.webp"),load(context,"expansion3.webp"),load(context,"expansion4.webp")};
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
        if(Kitchen.isCooked(id)){
            Bitmap made=cooked(id); // Draws the raw one, with the same rectangles.
            target.set(x-width/2,bottom-height,x+width/2,bottom);
            canvas.drawBitmap(made,null,target,paint);
            return;
        }
        int sheet=ItemArtMap.SHEET[id];
        if(sheet<0)return; // The unused placeholder of the original catalogue.
        Bitmap atlas=atlases[sheet];
        if(sheet==ItemArtMap.TORCH_SHEET){
            // A picture of its own, square.
            float side=Math.min(width,height);
            source.set(0,0,atlas.getWidth(),atlas.getHeight());
            target.set(x-side/2,bottom-side,x+side/2,bottom);
        }else if(sheet==ItemArtMap.BROKEN_RAFT_SHEET){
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
    private static final int PLATE=160;
    /** The picture of the raw one after the fire: browned with the marks of the spit, or bright and steaming from the pot. */
    private Bitmap cooked(int id){
        Bitmap made=cooked[Kitchen.pair(id)];
        if(made!=null)return made;
        made=Bitmap.createBitmap(PLATE,PLATE,Bitmap.Config.ARGB_8888);
        Canvas on=new Canvas(made);
        boolean boiled=Kitchen.boiled(id);
        draw(on,Kitchen.raw(id),PLATE*.5f,PLATE,PLATE,PLATE);
        Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        // Its colours turn warm, and the light parts of the picture stay the lightest.
        Bitmap raw=made.copy(Bitmap.Config.ARGB_8888,false);
        made.eraseColor(0);
        float r=.30f,g=.59f,b=.11f,own=boiled?.55f:.35f,to=1-own;
        float[] warm=boiled?new float[]{1.22f,.74f,.46f}:new float[]{.98f,.62f,.32f};
        float lift=boiled?10:0;
        pen.setColorFilter(new ColorMatrixColorFilter(new float[]{
            warm[0]*(own+to*r),warm[0]*to*g,warm[0]*to*b,0,lift,
            warm[1]*to*r,warm[1]*(own+to*g),warm[1]*to*b,0,lift*.4f,
            warm[2]*to*r,warm[2]*to*g,warm[2]*(own+to*b),0,0,
            0,0,0,1,0}));
        on.drawBitmap(raw,0,0,pen);
        raw.recycle();
        pen.setColorFilter(null);pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);
        if(!boiled){
            pen.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
            pen.setColor(0x8c3a1c08);pen.setStrokeWidth(PLATE*.035f);
            for(int i=0;i<7;i++){float at=PLATE*(.02f+.2f*i);on.drawLine(at,0,at-PLATE*.36f,PLATE,pen);}
            pen.setXfermode(null);
        }
        Path steam=new Path();
        for(int i=0;i<3;i++){
            float x=PLATE*(.36f+.14f*i),y=PLATE*(i==1?.20f:.26f),wave=PLATE*.035f;
            steam.moveTo(x,y);
            steam.cubicTo(x-wave,y-wave,x-wave,y-wave*1.6f,x,y-wave*2.4f);
            steam.cubicTo(x+wave,y-wave*3.2f,x+wave,y-wave*3.8f,x,y-wave*4.8f);
        }
        pen.setColor(0x66201408);pen.setStrokeWidth(PLATE*.034f);on.drawPath(steam,pen);
        pen.setColor(0xe6fff6e0);pen.setStrokeWidth(PLATE*.02f);on.drawPath(steam,pen);
        return cooked[Kitchen.pair(id)]=made;
    }
    public Drawable icon(int id){return new Drawable(){
        @Override public void draw(Canvas canvas){Rect b=getBounds();ItemArt.this.draw(canvas,id,b.exactCenterX(),b.bottom,b.width(),b.height());}
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    };}
}
