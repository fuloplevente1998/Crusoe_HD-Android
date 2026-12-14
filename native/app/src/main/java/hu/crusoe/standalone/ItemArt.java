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
            load(context,"broken-raft"),loadCamp(context)};
    }
    private static Bitmap load(Context context,String name){
        try(InputStream in=context.getAssets().open("art/"+name+".png")){
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            Bitmap bitmap=BitmapFactory.decodeStream(in,null,options);if(bitmap==null)throw new IOException("Invalid image");return bitmap;
        }catch(IOException e){throw new IllegalStateException("Cannot load item art: "+name,e);}
    }
    // The camp atlas ships base64-encoded (camp.png.b64): the snapshot push
    // that delivers this branch carries UTF-8 text only, no binary files.
    private static Bitmap loadCamp(Context context){
        try(InputStream in=context.getAssets().open("art/camp.png.b64")){
            byte[] encoded=in.readAllBytes();
            byte[] png=android.util.Base64.decode(encoded,android.util.Base64.DEFAULT);
            BitmapFactory.Options options=new BitmapFactory.Options();options.inScaled=false;
            Bitmap bitmap=BitmapFactory.decodeByteArray(png,0,png.length,options);
            if(bitmap==null)throw new IOException("Invalid image");return bitmap;
        }catch(IOException e){throw new IllegalStateException("Cannot load item art: camp",e);}
    }
    static float brokenRaftWaterline(float bottom,float height){return bottom-height*.22f;}

    public void draw(Canvas canvas,int id,float x,float bottom,float width,float height){
        if(id<0||id>=ExpansionCatalog.TOTAL_ITEMS)return;
        if(id==GameEngine.RAFT_ITEM||id==ExpansionCatalog.SAIL_RAFT){
            float side=Math.min(width,height);
            target.set(x-side/2,bottom-side,x+side/2,bottom);
            paint.setColor(Color.WHITE);paint.setShader(null);paint.setColorFilter(null);
            canvas.drawBitmap(raft,null,target,paint);
            if(id==ExpansionCatalog.SAIL_RAFT){
                canvas.save();canvas.translate(x-width/2,bottom-height);canvas.scale(width/100,height/100);
                line(canvas,50,78,50,14,0xff6b4a2a,5);
                Path sail=new Path();sail.moveTo(52,16);sail.lineTo(84,62);sail.lineTo(52,62);sail.close();
                paint.setColor(0xfff2e3bb);paint.setStyle(Paint.Style.FILL);canvas.drawPath(sail,paint);
                line(canvas,52,16,84,62,0xffb49b69,2);line(canvas,52,62,84,62,0xffb49b69,2);
                canvas.restore();
            }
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
            case 45:for(int i=0;i<3;i++){line(c,26+i*13,80,44+i*13,20,wood,3);line(c,44+i*13,20,37+i*13,31,steel,5);line(c,27+i*13,75,19+i*13,68,cloth,4);}break;
            case 14:line(c,22,86,66,16,wood,5);line(c,66,16,86,70,steel,1.5f);line(c,86,70,79,79,steel,3);break;
            case 55: // Distinct shark silhouette, rather than a branch or coconut.
                oval(c,13,38,80,68,0xff7399a4);Path fin=new Path();fin.moveTo(44,41);fin.lineTo(57,17);fin.lineTo(64,44);fin.close();paint.setColor(0xff527b89);c.drawPath(fin,paint);fin.reset();fin.moveTo(76,51);fin.lineTo(93,32);fin.lineTo(90,73);fin.close();c.drawPath(fin,paint);oval(c,24,46,28,50,0xff142f39);break;
            case 115:case 116:case 119:
                oval(c,23,20,77,84,id==116?cloth:0xffbaa088);for(int i=0;i<5;i++)line(c,30,31+i*10,70,42+i*7,id==116?0xffbaae86:0xffdfcdb6,2);break;
            case 118:rect(c,18,26,82,78,cloth);line(c,26,38,74,38,light,2);line(c,26,65,74,65,light,2);break;
            case 95:break; // Unused original placeholder is not a collectible.
            case ExpansionCatalog.HERB:
                for(int i=0;i<5;i++){float a=-50+i*25;line(c,50,86,50+(float)Math.sin(Math.toRadians(a))*34,86-(float)Math.cos(Math.toRadians(a))*52,0xff4d8a4a,5);
                    oval(c,42+(float)Math.sin(Math.toRadians(a))*30,24+(float)(1-Math.cos(Math.toRadians(a)))*18,58+(float)Math.sin(Math.toRadians(a))*30,44+(float)(1-Math.cos(Math.toRadians(a)))*18,0xff69b36b);}
                oval(c,43,72,57,88,0xff7a5a36);break;
            case ExpansionCatalog.RESIN:
                oval(c,34,22,66,84,0xffc47b2d);oval(c,42,34,56,62,0xffe8a84c);line(c,50,20,50,12,wood,5);break;
            case ExpansionCatalog.COIR:
                for(int i=0;i<7;i++)line(c,24+i*8,82,34+i*6,26,i%2==0?0xffa87c4f:0xffc49a63,4);
                line(c,22,58,80,58,0xff7a5a36,6);break;
            case ExpansionCatalog.CHARCOAL:
                oval(c,18,52,52,82,0xff2e2e33);oval(c,44,40,80,74,0xff3d3d44);oval(c,30,30,60,58,0xff242429);
                oval(c,34,62,42,68,0xff8a8a94);oval(c,58,50,66,56,0xff8a8a94);break;
            case ExpansionCatalog.DRIED_FISH:case ExpansionCatalog.SMOKED_FISH:
                oval(c,14,40,72,68,id==ExpansionCatalog.DRIED_FISH?0xffc9a86a:0xff9a6a45);
                Path tail=new Path();tail.moveTo(70,54);tail.lineTo(90,36);tail.lineTo(90,72);tail.close();
                paint.setColor(id==ExpansionCatalog.DRIED_FISH?0xffb08d4f:0xff7d5233);c.drawPath(tail,paint);
                oval(c,24,49,30,55,0xff283e36);for(int i=0;i<3;i++)line(c,40+i*9,44,40+i*9,64,0xffe8d8ae,2);
                if(id==ExpansionCatalog.SMOKED_FISH)for(int i=0;i<3;i++)line(c,34+i*14,34,40+i*14,20,0xff9aa8a4,3);
                break;
            case ExpansionCatalog.HERB_TEA:
                rect(c,28,42,72,80,0xff8a5a3a);oval(c,28,36,72,50,0xffbfe3d8);oval(c,38,40,62,48,0xff69b36b);
                line(c,72,52,84,58,0xff8a5a3a,5);line(c,40,30,44,18,0xffcfe8e2,3);line(c,56,30,60,18,0xffcfe8e2,3);break;
            case ExpansionCatalog.RAINWATER:
                Path drop=new Path();drop.moveTo(50,14);drop.cubicTo(72,44,78,58,78,68);drop.cubicTo(78,84,64,92,50,92);
                drop.cubicTo(36,92,22,84,22,68);drop.cubicTo(22,58,28,44,50,14);drop.close();
                paint.setColor(0xff5fb8d8);c.drawPath(drop,paint);oval(c,36,62,48,78,0xffcfeef8);break;
            case ExpansionCatalog.PRESERVED_FRUIT:
                rect(c,30,28,70,84,0xffd8e6e2);rect(c,28,20,72,32,0xff98683c);
                oval(c,36,44,52,62,0xffe8a33d);oval(c,50,58,66,76,0xffd97b4a);oval(c,40,66,54,80,0xffc95a4a);break;
            case ExpansionCatalog.RAIN_COLLECTOR:
                line(c,24,84,34,42,wood,6);line(c,76,84,66,42,wood,6);
                Path funnel=new Path();funnel.moveTo(14,26);funnel.lineTo(86,26);funnel.lineTo(58,52);funnel.lineTo(42,52);funnel.close();
                paint.setColor(0xffead8a8);c.drawPath(funnel,paint);line(c,14,26,86,26,0xffb49b69,4);
                rect(c,38,58,62,84,0xff7d5a3a);oval(c,44,64,56,74,0xff5fb8d8);break;
            case ExpansionCatalog.DRYING_RACK:
                line(c,22,86,22,30,wood,6);line(c,78,86,78,30,wood,6);line(c,16,32,84,32,wood,5);line(c,16,58,84,58,wood,4);
                for(int i=0;i<3;i++){oval(c,26+i*18,36,42+i*18,54,0xffc9a86a);line(c,30+i*18,62,40+i*18,76,0xffd97b4a,5);}break;
            case ExpansionCatalog.BIG_CHEST:case ExpansionCatalog.TREASURE:
                rect(c,16,42,84,82,id==ExpansionCatalog.TREASURE?0xff7d4a2a:0xff98683c);
                oval(c,16,26,84,58,id==ExpansionCatalog.TREASURE?0xff8f5a33:0xffa87c4f);
                line(c,16,54,84,54,0xff5f3f24,5);rect(c,44,48,56,66,0xffd9b76b);oval(c,47,53,53,59,0xff5f3f24);
                if(id==ExpansionCatalog.TREASURE){oval(c,24,34,34,44,0xffe8c84c);oval(c,66,34,76,44,0xffe8c84c);oval(c,45,28,55,38,0xffc95a6a);}
                break;
            case ExpansionCatalog.HAMMOCK:
                line(c,14,86,20,26,wood,7);line(c,86,86,80,26,wood,7);
                Path clothPath=new Path();clothPath.moveTo(20,34);clothPath.quadTo(50,78,80,34);
                clothPath.quadTo(50,62,20,34);clothPath.close();paint.setColor(0xffd97b6a);c.drawPath(clothPath,paint);
                line(c,20,34,50,62,0xffb49b69,2);line(c,80,34,50,62,0xffb49b69,2);break;
            case ExpansionCatalog.FISH_TRAP:
                oval(c,18,34,82,82,0xffa87c4f);for(int i=0;i<4;i++)line(c,26+i*16,38,26+i*16,78,0xff7a5a36,3);
                for(int i=0;i<3;i++)line(c,20,46+i*13,80,46+i*13,0xff7a5a36,3);
                oval(c,40,50,60,68,0xff5f4630);break;
            case ExpansionCatalog.LANTERN:
                rect(c,34,30,66,80,0xff5f4630);rect(c,39,36,61,74,0xffffd98a);
                oval(c,45,48,55,66,0xffffa143);line(c,38,30,50,16,0xff5f4630,4);line(c,62,30,50,16,0xff5f4630,4);
                line(c,34,80,66,80,0xff5f4630,6);break;
            case ExpansionCatalog.REPAIR_KIT:
                rect(c,20,38,80,80,0xff7d5a3a);line(c,20,52,80,52,0xff5f3f24,4);
                line(c,34,70,58,34,steel,6);oval(c,56,28,68,40,steel);line(c,66,72,50,44,0xffc95a4a,6);break;
            case ExpansionCatalog.WATER_SKIN:
                oval(c,30,34,72,86,0xffa16a43);rect(c,44,20,58,38,0xff7d5233);line(c,44,28,58,28,0xffd9b76b,4);
                line(c,36,58,66,58,0xff7d5233,3);break;
            case ExpansionCatalog.SHELTER:
                rect(c,26,52,74,86,0xffa87c4f);Path roof=new Path();roof.moveTo(12,56);roof.lineTo(50,18);roof.lineTo(88,56);roof.close();
                paint.setColor(0xffc9a86a);c.drawPath(roof,paint);
                for(int i=0;i<4;i++)line(c,24+i*16,50-i*2,34+i*12,34,0xffa87c4f,3);
                rect(c,43,62,57,86,0xff5f3f24);break;
            case ExpansionCatalog.NAV_KIT:
                oval(c,24,24,76,76,0xffd9b76b);oval(c,32,32,68,68,0xfff2e3bb);
                line(c,50,50,62,36,0xffc95a4a,5);line(c,50,50,40,62,0xff4a6a8a,5);oval(c,46,46,54,54,0xff5f4630);
                rect(c,64,66,86,84,0xffead8a8);line(c,68,74,82,74,0xff98683c,2);break;
            case ExpansionCatalog.SIGNAL_PART:
                rect(c,38,44,62,82,0xff8a8a94);oval(c,30,18,70,50,0xffffd98a);oval(c,40,26,60,44,0xffffa143);
                line(c,30,82,70,82,0xff5f4630,6);break;
            case ExpansionCatalog.EXPEDITION_PACK:
                rect(c,28,30,72,84,0xff6a7d4a);rect(c,36,20,64,38,0xff7d8f57);rect(c,38,54,62,76,0xff5a6b3d);
                line(c,28,48,72,48,0xffd9b76b,4);oval(c,72,40,84,58,0xff5fb8d8);break;
            case ExpansionCatalog.LIGHTHOUSE_LENS:
                oval(c,24,20,76,80,0xffbfe3f2);oval(c,34,30,58,56,0xffe8f6fc);line(c,50,80,50,90,0xffd9b76b,6);
                line(c,24,50,76,50,0xff8fc8de,3);break;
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
