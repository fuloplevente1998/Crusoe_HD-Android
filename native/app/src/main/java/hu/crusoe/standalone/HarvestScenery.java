package hu.crusoe.standalone;

import android.graphics.*;

/** The four background plates share one atlas. Physics and touch use the original 680 x 640 field. */
final class HarvestScenery {
    private final Bitmap atlas;
    private final Rect source=new Rect();
    private final RectF area=new RectF();
    private final Path frame=new Path();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);

    HarvestScenery(Bitmap atlas){
        this.atlas=atlas;
    }

    void begin(Canvas canvas,int tool,HarvestLayout layout,boolean wide){
        int w=atlas.getWidth()/2,h=atlas.getHeight()/2;
        int x=(tool==HarvestGame.BOW||tool==HarvestGame.NET)?w:0;
        int y=(tool==HarvestGame.ROD||tool==HarvestGame.NET)?h:0;
        // Keep filtering inside each plate. Place the jetty under the angler's feet at y=100.
        source.set(x+2,y+(tool==HarvestGame.ROD?50:2),x+w-2,y+h-2);
        // Keep the hero on open sand and the moving animal inside the clearing.
        if(tool==HarvestGame.COCONUT)source.left+=88;
        if(tool==HarvestGame.BOW){source.left+=42;source.right-=115;}
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        if(wide){
            float left=layout.fieldX(0),top=layout.fieldY(0);
            area.set(left,top,720-left,640-top);
            paint.setAlpha(96);
            canvas.drawBitmap(atlas,source,area,paint);
            paint.setAlpha(255);
        }
        area.set(20,0,700,640);
        frame.rewind();
        frame.addRoundRect(area,32,32*layout.sx/layout.sy,Path.Direction.CW);
        canvas.save();
        canvas.clipPath(frame);
        canvas.drawBitmap(atlas,source,area,paint);
    }

    void end(Canvas canvas,int gold){
        canvas.restore();
        paint.setColor(gold);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        canvas.drawPath(frame,paint);
    }
}
