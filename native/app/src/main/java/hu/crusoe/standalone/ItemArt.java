package hu.crusoe.standalone;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.io.*;

/** One item identity across the world, backpack and crafting requirements. */
public final class ItemArt {
    private final Bitmap[] atlases;
    private final Bitmap raft=RaftArt.create();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Rect source=new Rect();
    private final RectF target=new RectF();
    // The mapping itself lives in ItemArtMap so engine checks can audit it
    // without Android; this class only renders it.
    private static final ColorFilter[] TINTS=new ColorFilter[6];
    static {
        // Pale: mostly desaturated and brightened (seagull, pelican).
        TINTS[ItemArtMap.TINT_PALE]=new ColorMatrixColorFilter(new float[]{
            .32f,.32f,.32f,0,72, .32f,.32f,.32f,0,76, .32f,.32f,.32f,0,82, 0,0,0,1,0});
        // Red shift (red ibis).
        TINTS[ItemArtMap.TINT_RED]=new ColorMatrixColorFilter(new float[]{
            1.35f,.25f,0,0,28, .1f,.42f,.1f,0,0, .1f,.1f,.4f,0,0, 0,0,0,1,0});
        // Dark body (toucan).
        TINTS[ItemArtMap.TINT_DARK]=new ColorMatrixColorFilter(new float[]{
            .42f,.1f,.1f,0,6, .1f,.42f,.1f,0,6, .1f,.1f,.5f,0,14, 0,0,0,1,0});
        // Warm pale (pelican against the seagull, finished large sail).
        TINTS[ItemArtMap.TINT_WARM]=new ColorMatrixColorFilter(new float[]{
            .38f,.3f,.2f,0,66, .3f,.34f,.2f,0,52, .2f,.24f,.3f,0,30, 0,0,0,1,0});
        // Brown-olive (boa, against the green snake).
        TINTS[ItemArtMap.TINT_BROWN]=new ColorMatrixColorFilter(new float[]{
            .95f,.35f,0,0,18, .3f,.72f,.1f,0,6, .1f,.2f,.35f,0,0, 0,0,0,1,0});
    }
    public ItemArt(Context context,Bitmap objects,Bitmap fauna){
        atlases=new Bitmap[]{objects,fauna,load(context,"shore"),load(context,"gear"),load(context,"supplies"),
            load(context,"broken-raft")};
    }
    private static Bitmap load(Context context,String name){
        try(InputStream in=context.getAssets().open("art/"+name+".png")){
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            Bitmap bitmap=BitmapFactory.decodeStream(in,null,options);if(bitmap==null)throw new IOException("Invalid image");return bitmap;
        }catch(IOException e){throw new IllegalStateException("Cannot load item art: "+name,e);}
    }
    static float brokenRaftWaterline(float bottom,float height){return bottom-height*.22f;}

    public void draw(Canvas canvas,int id,float x,float bottom,float width,float height){
        if(id<0||id>=120)return;
        if(id==GameEngine.RAFT_ITEM){
            float side=Math.min(width,height);
            target.set(x-side/2,bottom-side,x+side/2,bottom);
            paint.setColor(Color.WHITE);paint.setShader(null);paint.setColorFilter(null);
            canvas.drawBitmap(raft,null,target,paint);
            return;
        }
        int sheet=ItemArtMap.SHEET[id];
        if(sheet>=0){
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
                if(sheet==0&&id==16)source.top+=source.height()/7; // Exclude a neighboring atlas cell's leaf tips.
                if(sheet==1&&cell==2)source.bottom-=source.height()/9; // Keep the next row's goat horns out of the yellow-fish sprite.
                target.set(x-width/2,bottom-height,x+width/2,bottom);
            }
            paint.setColor(Color.WHITE);paint.setShader(null);paint.setStyle(Paint.Style.FILL);
            paint.setColorFilter(TINTS[ItemArtMap.TINT[id]]);
            canvas.drawBitmap(atlas,source,target,paint);
            paint.setColorFilter(null);
        }else{
            canvas.save();canvas.translate(x-width/2,bottom-height);canvas.scale(width/100,height/100);drawEquipment(canvas,id);canvas.restore();
        }
    }
    private void line(Canvas c,float x,float y,float xx,float yy,int color,float stroke){paint.setColor(color);paint.setStrokeWidth(stroke);paint.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,xx,yy,paint);}
    private void rect(Canvas c,float l,float t,float r,float b,int color){paint.setColor(color);paint.setStyle(Paint.Style.FILL);target.set(l,t,r,b);c.drawRoundRect(target,4,4,paint);}
    private void oval(Canvas c,float l,float t,float r,float b,int color){paint.setColor(color);paint.setStyle(Paint.Style.FILL);c.drawOval(l,t,r,b,paint);}
    private void drawEquipment(Canvas c,int id){
        final int wood=0xff98683c,light=0xffddb177,steel=0xffb9c8c4,cloth=0xffead8a8;
        if(id>=99&&id<=114){
            int color=new int[]{0xffc6b58b,0xff7d3841,0xffddd3b6,0xffa16a43}[id%4];
            if(id<=102){ // Jackets and shirts.
                rect(c,30,30,70,84,color);line(c,30,33,14,59,color,17);line(c,70,33,86,59,color,17);
                oval(c,40,22,60,38,0xff283e36);line(c,50,40,50,79,light,2);
                if(id!=99)for(int y=46;y<80;y+=10)oval(c,54,y,57,y+3,steel);
            }else if(id<=106){rect(c,27,22,73,47,color);rect(c,27,42,46,84,color);rect(c,54,42,73,84,color);line(c,30,30,70,30,wood,4);}
            else if(id<=110){rect(c,17,52,45,81,color);rect(c,55,39,83,68,color);rect(c,13,73,46,84,wood);rect(c,54,63,87,72,wood);}
            else {oval(c,12,57,88,77,color);rect(c,30,30,70,65,color);line(c,31,58,69,58,wood,7);}
            return;
        }
        switch(id){
            case 10:rect(c,23,40,77,84,wood);for(int i=0;i<5;i++)line(c,24,45+i*7,76,45+i*7,light,2);Path roof=new Path();roof.moveTo(13,43);roof.lineTo(50,16);roof.lineTo(87,43);roof.close();paint.setColor(0xff704b2e);c.drawPath(roof,paint);rect(c,42,53,59,84,0xff3c3326);break;
            case 45:for(int i=0;i<3;i++){line(c,26+i*13,80,44+i*13,20,wood,3);line(c,44+i*13,20,37+i*13,31,steel,5);line(c,27+i*13,75,19+i*13,68,cloth,4);}break;
            case 14:line(c,22,86,66,16,wood,5);line(c,66,16,86,70,steel,1.5f);line(c,86,70,79,79,steel,3);break;
            case 15:case 85:
                line(c,15,40,15,85,wood,7);line(c,85,40,85,85,wood,7);rect(c,15,45,85,72,wood);rect(c,20,40,80,60,cloth);rect(c,23,39,41,50,steel);if(id==85)rect(c,50,39,72,50,steel);break;
            case 34:case 88:case 117:
                rect(c,20,20,28,87,wood);rect(c,72,20,80,87,wood);rect(c,17,20,83,28,light);rect(c,17,76,83,84,light);
                if(id==88){oval(c,23,34,77,54,steel);rect(c,43,47,57,80,wood);oval(c,39,30,61,47,wood);}
                else {for(int i=0;i<7;i++)line(c,32+i*6,30,32+i*6,74,cloth,2);for(int i=0;i<(id==117?6:3);i++)line(c,27,40+i*6,74,40+i*6,id==117?0xff799c85:0xffae6d58,4);}
                break;
            case 50:case 87:
                oval(c,22,60,78,88,wood);rect(c,22,30,78,73,id==50?wood:0xffa56f49);oval(c,22,20,78,42,id==50?light:0xff64492f);
                if(id==50){line(c,23,42,77,42,steel,6);line(c,23,69,77,69,steel,6);}else {line(c,20,40,10,45,wood,5);line(c,80,40,90,45,wood,5);}break;
            case 60:rect(c,12,25,88,78,0xffa65c45);rect(c,22,34,78,69,cloth);line(c,25,51,74,51,0xff52877c,12);break;
            case 82:line(c,18,26,18,83,wood,6);line(c,82,26,82,83,wood,6);line(c,12,36,89,36,steel,4);oval(c,34,31,67,54,0xffa66036);break;
            case 55: // Distinct shark silhouette, rather than a branch or coconut.
                oval(c,13,38,80,68,0xff7399a4);Path fin=new Path();fin.moveTo(44,41);fin.lineTo(57,17);fin.lineTo(64,44);fin.close();paint.setColor(0xff527b89);c.drawPath(fin,paint);fin.reset();fin.moveTo(76,51);fin.lineTo(93,32);fin.lineTo(90,73);fin.close();c.drawPath(fin,paint);oval(c,24,46,28,50,0xff142f39);break;
            case 115:case 116:case 119:
                oval(c,23,20,77,84,id==116?cloth:0xffbaa088);for(int i=0;i<5;i++)line(c,30,31+i*10,70,42+i*7,id==116?0xffbaae86:0xffdfcdb6,2);break;
            case 118:rect(c,18,26,82,78,cloth);line(c,26,38,74,38,light,2);line(c,26,65,74,65,light,2);break;
            case 95:break; // Unused original placeholder is not a collectible.
            default:rect(c,25,24,75,78,wood);line(c,30,35,70,65,light,5);break;
        }
    }
    public Drawable icon(int id){return new Drawable(){
        @Override public void draw(Canvas canvas){Rect b=getBounds();ItemArt.this.draw(canvas,id,b.exactCenterX(),b.bottom,b.width(),b.height());}
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    };}
}
