package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

/** The map poses and minigame poses share the same saved wardrobe. */
final class PlayerArt {
    private static final int COLUMNS=9, ROWS=6, IDLE=8, ACTION_ROW=5;
    private static final int[] WALK_ROWS={2,1,0,1,2,3,4,3};
    private static final int[] GARMENT_COLORS={
        0xffc7ba8a,0xff96384a,0xffb5c5b6,0xffa77748, // Tops
        0xff649bbd,0xffd5a35b,0xff554b6a,0xff949c72, // Trousers and loincloth
        0xff8f5737,0xffd0dbd9,0xffe7b257,0xff9b8176, // Footwear
        0xff754f3a,0xffb99453,0xffe4c371,0xffa18d83  // Headwear
    };

    // The base atlas has blue knee-length cloth baked into every pose.
    private final LightingColorFilter bareLegs=new LightingColorFilter(0xffff9955,0xff361b0b);
    private final LightingColorFilter wrap=new LightingColorFilter(0xff71472e,0xff120800);
    private final Bitmap poses, clothing;
    private final Rect source=new Rect();
    private final RectF target=new RectF();
    private final Paint spritePaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint toolPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path curve=new Path();
    private final LightingColorFilter[] materials=new LightingColorFilter[GARMENT_COLORS.length];

    PlayerArt(Bitmap poses,Bitmap clothing){
        this.poses=poses;
        this.clothing=clothing;
        for(int i=0;i<materials.length;i++)materials[i]=new LightingColorFilter(GARMENT_COLORS[i],i>=4&&i<12?0xff150f07:0);
        toolPaint.setStrokeCap(Paint.Cap.ROUND);
        toolPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    void walk(Canvas canvas,GameEngine game,float x,float y){
        int facing=game.playerFacing();
        boolean mirror=facing>=3&&facing<=5;
        int row=WALK_ROWS[facing];
        if(!game.walking||game.afloat()){
            draw(canvas,game,row,IDLE,x,y,106,mirror);
            return;
        }
        // Transfer weight continuously between footfalls. Use the same ankle
        // pivot for the body and every garment, without blending two shoe poses.
        double phase=game.animation*Math.PI/4;
        float sway=(float)Math.sin(phase)*(row==2?0f:row==1||row==3?.7f:1f);
        float lean=(float)(1-Math.cos(2*phase))*.5f;
        canvas.save();
        canvas.translate(x,y);
        canvas.scale(1,1-.009f*lean);
        canvas.skew(-.017f*sway,0);
        draw(canvas,game,row,(int)game.animation,0,0,106,mirror);
        canvas.restore();
    }

    void idle(Canvas canvas,GameEngine game,float x,float y){
        draw(canvas,game,2,IDLE,x,y,106,false);
    }

    void archer(Canvas canvas,GameEngine game,float handX,float handY){
        draw(canvas,game,ACTION_ROW,0,handX-33,handY+88,124,false);
    }

    void angler(Canvas canvas,GameEngine game,float handX,float handY){
        draw(canvas,game,ACTION_ROW,1,handX-24,handY+53,100,false);
    }

    private void draw(Canvas canvas,GameEngine game,int row,int frame,float x,float y,int size,boolean mirror){
        target.set(x-size*.5f,y-size,x+size*.5f,y);
        if(mirror){
            canvas.save();
            canvas.scale(-1,1,x,y);
        }
        spritePaint.setColorFilter(null);
        drawCell(canvas,poses,row,frame,poses.getWidth()/COLUMNS);
        int sizeOfClothingCell=clothing.getWidth()/(2*COLUMNS);
        // Trousers first, so the shoe edge is visible on the ankle.
        int legs=game.wornItem(3);
        if(legs<0||legs==104){
            // Mask the old shorts, then restore a short wrap above the knees.
            spritePaint.setColorFilter(bareLegs);
            drawCell(canvas,clothing,ROWS+row,COLUMNS+frame,sizeOfClothingCell);
            if(legs<0){
                spritePaint.setColorFilter(wrap);
                drawCell(canvas,clothing,2*ROWS+row,frame,sizeOfClothingCell);
            }
        }
        garment(canvas,legs,3,row,frame,sizeOfClothingCell);
        garment(canvas,game.wornItem(2),2,row,frame,sizeOfClothingCell);
        garment(canvas,game.wornItem(1),1,row,frame,sizeOfClothingCell);
        garment(canvas,game.wornItem(0),0,row,frame,sizeOfClothingCell);
        spritePaint.setColorFilter(null);
        if(mirror)canvas.restore();
    }

    private void garment(Canvas canvas,int item,int layer,int row,int frame,int size){
        if(item<99||item>=99+materials.length)return;
        if(item==104)layer=4;
        spritePaint.setColorFilter(materials[item-99]);
        if(layer==2){
            // Extend the sole mask up to a visible ankle cuff in the current pose.
            canvas.save();
            canvas.translate(0,-target.height()*.037f);
            drawCell(canvas,clothing,ROWS+row,frame,size);
            canvas.restore();
        }
        drawCell(canvas,clothing,(layer/2)*ROWS+row,(layer%2)*COLUMNS+frame,size);
    }

    private void drawCell(Canvas canvas,Bitmap sheet,int row,int frame,int size){
        source.set(frame*size,row*size,(frame+1)*size,(row+1)*size);
        canvas.drawBitmap(sheet,source,target,spritePaint);
    }

    void bow(Canvas canvas,float angle,boolean drawn){
        canvas.save();
        canvas.translate(HarvestGame.LAUNCH_X,HarvestGame.LAUNCH_Y);
        canvas.rotate(-angle);
        // The grip lies 28 units along the arrow axis from the nock.
        curve.reset();
        curve.moveTo(14,-38);curve.quadTo(30,-23,28,0);
        curve.quadTo(30,23,14,38);
        stroke(canvas,curve,0xff573324,6);
        stroke(canvas,curve,0xffc18b53,3.5f);
        curve.reset();
        curve.moveTo(14,-38);curve.lineTo(drawn?0:14,0);curve.lineTo(14,38);
        stroke(canvas,curve,0xffece0ba,1.5f);
        toolPaint.setColor(0xff44332a);toolPaint.setStrokeWidth(5);
        canvas.drawLine(28,-6,28,6,toolPaint);
        canvas.restore();
    }

    void arrow(Canvas canvas,float x,float y,float angle){
        canvas.save();
        canvas.translate(x,y);
        canvas.rotate(angle);
        float tip=HarvestGame.ARROW_TIP;
        toolPaint.setColor(0xfff1d59e);toolPaint.setStrokeWidth(2.5f);
        canvas.drawLine(-tip,0,tip-6,0,toolPaint);
        toolPaint.setColor(0xffbd7950);toolPaint.setStrokeWidth(2);
        canvas.drawLine(-tip,0,-tip+5,-4,toolPaint);
        canvas.drawLine(-tip,0,-tip+5,4,toolPaint);
        curve.reset();
        curve.moveTo(tip,0);curve.lineTo(tip-7,-3);curve.lineTo(tip-7,3);curve.close();
        toolPaint.setStyle(Paint.Style.FILL);toolPaint.setColor(0xffe5e9e3);
        canvas.drawPath(curve,toolPaint);
        canvas.restore();
    }

    void rod(Canvas canvas,float handX,float handY,float hookX,float hookY,boolean hooked){
        float reach=Math.max(-36,Math.min(126,(hookX-handX)*.27f));
        float drop=Math.max(-20,Math.min(47,(hookY-handY)*.12f));
        float tipX=handX+72+reach,tipY=handY-42+drop+(hooked?13:0);
        curve.reset();
        curve.moveTo(handX-9,handY+6);curve.lineTo(handX,handY);
        curve.quadTo(handX+35,tipY-(hooked?23:9),tipX,tipY);
        stroke(canvas,curve,0xff47352d,5);
        stroke(canvas,curve,0xffd9aa67,2.7f);
        curve.reset();
        curve.moveTo(tipX,tipY);
        curve.quadTo((tipX+hookX)*.5f,hookY-(hooked?22:14),hookX,hookY);
        stroke(canvas,curve,0xa0102e2e,4);
        stroke(canvas,curve,Color.rgb(231,231,211),1.6f);
    }

    private void stroke(Canvas canvas,Path path,int color,float width){
        toolPaint.setColor(color);
        toolPaint.setStyle(Paint.Style.STROKE);
        toolPaint.setStrokeWidth(width);
        canvas.drawPath(path,toolPaint);
        toolPaint.setStyle(Paint.Style.FILL);
    }
}
