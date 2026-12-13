package hu.crusoe.standalone;

import android.graphics.*;

/** The four background plates share one atlas. Physics and touch use the original 680 x 640 field. */
final class HarvestScenery {
    private final Bitmap atlas;
    private final Rect source=new Rect(),visible=new Rect(),part=new Rect();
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
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        frame.rewind();
        canvas.save();
        if(wide){
            // Include the area behind a cutout. Only the controls use the safe bounds.
            canvas.getClipBounds(visible);
            if(tool==HarvestGame.ROD){
                // Stretch the outer scenery around the jetty, anchored at the angler's feet.
                int jettyX=source.left+source.width()*119/680;
                int jettyY=source.top+source.height()*100/640;
                for(int row=0;row<2;row++)for(int col=0;col<2;col++){
                    part.set(col==0?source.left:jettyX,row==0?source.top:jettyY,
                            col==0?jettyX:source.right,row==0?jettyY:source.bottom);
                    area.set(col==0?visible.left:139,row==0?visible.top:100,
                            col==0?139:visible.right,row==0?100:visible.bottom);
                    canvas.drawBitmap(atlas,part,area,paint);
                }
            }else canvas.drawBitmap(atlas,source,visible,paint);
            return;
        }
        // Keep the hero on open sand and the moving animal inside the clearing.
        if(tool==HarvestGame.COCONUT)source.left+=88;
        if(tool==HarvestGame.BOW){source.left+=42;source.right-=115;}
        area.set(20,0,700,640);
        frame.addRoundRect(area,32,32*layout.sx/layout.sy,Path.Direction.CW);
        canvas.clipPath(frame);
        canvas.drawBitmap(atlas,source,area,paint);
    }

    void end(Canvas canvas,int gold){
        canvas.restore();
        if(frame.isEmpty())return;
        paint.setColor(gold);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        canvas.drawPath(frame,paint);
    }
}
