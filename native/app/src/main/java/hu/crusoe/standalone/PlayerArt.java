package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

/** Robinson on the 2D map in his saved wardrobe, and the bow in his hands. */
final class PlayerArt {
    private static final int COLUMNS=9, ROWS=6, IDLE=8;
    private static final int[] WALK_ROWS={2,1,0,1,2,3,4,3};
    private static final int[] GARMENT_COLORS={
        0xffc7ba8a,0xff96384a,0xffb5c5b6,0xffa77748, // Tops
        0xff649bbd,0xffd5a35b,0xff554b6a,0xff949c72, // Trousers and loincloth
        0xff8f5737,0xffd0dbd9,0xffe7b257,0xff9b8176, // Footwear
        0xff754f3a,0xffb99453,0xffe4c371,0xffa18d83  // Headwear
    };

    // The base atlas has blue knee-length cloth baked into every pose.
    private final LightingColorFilter bareLegs=new LightingColorFilter(0xffff9955,0xff361b0b);
    private final Bitmap poses, clothing;
    private final Rect source=new Rect();
    private final RectF target=new RectF();
    private final Paint spritePaint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Paint toolPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SatchelArt satchel;
    private final Path curve=new Path();
    private final LightingColorFilter[] materials=new LightingColorFilter[GARMENT_COLORS.length];

    PlayerArt(Bitmap poses,Bitmap clothing,Bitmap satchel){
        this.poses=poses;
        this.clothing=clothing;
        this.satchel=new SatchelArt(satchel);
        for(int i=0;i<materials.length;i++)materials[i]=new LightingColorFilter(GARMENT_COLORS[i],i>=4&&i<12?0xff150f07:0);
        toolPaint.setStrokeCap(Paint.Cap.ROUND);
        toolPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    // The eight poses of his work (robinson-deeds.png, build_deed_atlas.py): bending down, a thing in the
    // palm, the hand at the mouth, drinking, the axe up and down, the hammer up and down.
    static final int BEND=0, HOLD=1, BITE=2, SIP=3, RAISE=4, HIT=5, LIFT=6, KNOCK=7;
    /** The hand of every pose in shares of its cell. */
    static final float[][] HANDS={{.591f,.823f},{.719f,.388f},{.591f,.291f},{.573f,.149f},{.606f,.176f},{.711f,.742f},{.433f,.364f},{.574f,.837f}};
    static final int SIZE=106;
    private Bitmap deeds,deedClothing;
    void deeds(Bitmap poses,Bitmap clothing){deeds=poses;deedClothing=clothing;}
    boolean works(){return deeds!=null;}

    /** One of them in his saved wardrobe, turned to the right or mirrored. */
    void work(Canvas canvas,GameEngine game,int pose,float x,float y,boolean mirror){
        target.set(x-SIZE*.5f,y-SIZE,x+SIZE*.5f,y);
        if(mirror){
            canvas.save();
            canvas.scale(-1,1,x,y);
        }
        int load=Satchel.fullness(game.inventory);
        float bagY=y+(pose==BEND?15:0);
        satchel.behind(canvas,1,load,x,bagY,0);
        spritePaint.setColorFilter(null);
        drawCell(canvas,deeds,0,pose,deeds.getHeight());
        // Trousers, footwear, top, hat; the hide wrap stands on the fifth row.
        int size=deedClothing.getWidth()/8;
        for(int layer=3;layer>=0;layer--){
            int item=game.wornItem(layer);
            if(item<99||item>=99+materials.length)continue;
            spritePaint.setColorFilter(materials[item-99]);
            drawCell(canvas,deedClothing,item==104?4:layer,pose,size);
        }
        spritePaint.setColorFilter(null);
        satchel.over(canvas,1,load,x,bagY,0);
        if(mirror)canvas.restore();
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
        boolean running=game.runs();
        canvas.scale(1,1-(running?.018f:.009f)*lean);
        float forward=row==2?(mirror?-1:1):row==1||row==3?(mirror?-.55f:.55f):0;
        canvas.skew(-.017f*sway-(running?.10f*forward:0),0);
        draw(canvas,game,row,(int)game.animation,0,0,106,mirror);
        canvas.restore();
    }

    private void draw(Canvas canvas,GameEngine game,int row,int frame,float x,float y,int size,boolean mirror){
        target.set(x-size*.5f,y-size,x+size*.5f,y);
        if(mirror){
            canvas.save();
            canvas.scale(-1,1,x,y);
        }
        int load=Satchel.fullness(game.inventory);
        float step=frame==IDLE?0:(float)Math.cos(frame*Math.PI/2)*1.1f;
        satchel.behind(canvas,row,load,x,y,step);
        spritePaint.setColorFilter(null);
        drawCell(canvas,poses,row,frame,poses.getWidth()/COLUMNS);
        int sizeOfClothingCell=clothing.getWidth()/(2*COLUMNS);
        // Trousers first, so the shoe edge is visible on the ankle.
        int legs=game.wornItem(3);
        if(legs==104){
            // Bare legs in place of the torn blue shorts, for the short hide wrap.
            spritePaint.setColorFilter(bareLegs);
            drawCell(canvas,clothing,ROWS+row,COLUMNS+frame,sizeOfClothingCell);
        }
        garment(canvas,legs,3,row,frame,sizeOfClothingCell);
        garment(canvas,game.wornItem(2),2,row,frame,sizeOfClothingCell);
        garment(canvas,game.wornItem(1),1,row,frame,sizeOfClothingCell);
        garment(canvas,game.wornItem(0),0,row,frame,sizeOfClothingCell);
        spritePaint.setColorFilter(null);
        satchel.over(canvas,row,load,x,y,step);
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

    /** Held out from (x,y) along `angle`; `strain` pulls the string back. */
    void bow(Canvas canvas,float x,float y,float angle,float strain){
        canvas.save();
        canvas.translate(x,y);
        canvas.rotate(angle);
        canvas.scale(.8f,.8f);
        float tip=16-4*strain,tall=38-3*strain;
        curve.reset();
        curve.moveTo(tip,-tall);curve.quadTo(33,-23,30,0);
        curve.quadTo(33,23,tip,tall);
        stroke(canvas,curve,0xff573324,6);
        stroke(canvas,curve,0xffc18b53,3.5f);
        curve.reset();
        curve.moveTo(tip,-tall);curve.lineTo(tip-16*strain,0);curve.lineTo(tip,tall);
        stroke(canvas,curve,0xffece0ba,1.5f);
        toolPaint.setColor(0xff44332a);toolPaint.setStrokeWidth(5);
        canvas.drawLine(30,-6,30,6,toolPaint);
        canvas.restore();
    }

    private static final float ARROW_TIP=21;
    void arrow(Canvas canvas,float x,float y,float angle){
        canvas.save();
        canvas.translate(x,y);
        canvas.rotate(angle);
        float tip=ARROW_TIP;
        toolPaint.setColor(0xaa3d2a16);toolPaint.setStrokeWidth(4);
        canvas.drawLine(-tip,0,tip-4,0,toolPaint);
        toolPaint.setColor(0xfff1d59e);toolPaint.setStrokeWidth(2.5f);
        canvas.drawLine(-tip,0,tip-6,0,toolPaint);
        toolPaint.setColor(0xffbd7950);toolPaint.setStrokeWidth(2);
        canvas.drawLine(-tip,0,-tip+5,-4,toolPaint);
        canvas.drawLine(-tip,0,-tip+5,4,toolPaint);
        curve.reset();
        curve.moveTo(tip,0);curve.lineTo(tip-7,-3.4f);curve.lineTo(tip-7,3.4f);curve.close();
        toolPaint.setStyle(Paint.Style.FILL);toolPaint.setColor(0xffe5e9e3);
        canvas.drawPath(curve,toolPaint);
        canvas.restore();
    }

    private void stroke(Canvas canvas,Path path,int color,float width){
        toolPaint.setColor(color);
        toolPaint.setStyle(Paint.Style.STROKE);
        toolPaint.setStrokeWidth(width);
        canvas.drawPath(path,toolPaint);
        toolPaint.setStyle(Paint.Style.FILL);
    }
}
