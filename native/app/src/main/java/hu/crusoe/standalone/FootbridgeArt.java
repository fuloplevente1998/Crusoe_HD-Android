package hu.crusoe.standalone;

import android.graphics.*;
import java.util.Random;

/** One continuous timber deck per crossing, extending to the two bank centres. */
final class FootbridgeArt {
    private final Bitmap[] decks=new Bitmap[IslandTrail.FOOTBRIDGES.length];
    private final RectF[] bounds=new RectF[decks.length];
    private final Paint filter=new Paint(Paint.FILTER_BITMAP_FLAG);

    FootbridgeArt(float tile){
        for(int i=0;i<decks.length;i++){
            IslandTrail.Footbridge b=IslandTrail.FOOTBRIDGES[i];
            int span=b.eastBank()-b.westBank();
            bounds[i]=new RectF((b.westBank()+.5f)*tile,b.row()*tile,
                (b.eastBank()+.5f)*tile,(b.row()+1.125f)*tile);
            decks[i]=paintDeck(span,b.row());
        }
    }

    void draw(Canvas c){
        for(int i=0;i<decks.length;i++){
            if(!c.quickReject(bounds[i],Canvas.EdgeType.AA))
                c.drawBitmap(decks[i],null,bounds[i],filter);
        }
    }

    // Work in 48-unit tiles at double resolution. No per-frame plank geometry.
    private static Bitmap paintDeck(int span,int seed){
        int width=48*span;
        Bitmap image=Bitmap.createBitmap(width*2,108,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(image);
        c.scale(2,2);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Random r=new Random(seed);
        p.setColor(0x48203939);
        c.drawRoundRect(3,10,width,52,7,7,p);
        p.setColor(0xff462812);
        for(int y:new int[]{7,35})c.drawRoundRect(1,y,width-1,y+8,3,3,p);
        int[] tones={0xff9d5a28,0xffbb8147,0xffae7038,0xff885127,0xffca9153};
        for(int x=0;x<width;x+=12){
            int y=4+r.nextInt(4),bottom=42+r.nextInt(4);
            c.save();
            c.rotate(r.nextFloat()*4-2,x+6,24);
            p.setColor(0xff4a2a19);
            c.drawRoundRect(x,y,x+12,bottom+2,2,2,p);
            p.setShader(new LinearGradient(x,y,x+11,y+2,0xffedb974,
                tones[r.nextInt(tones.length)],Shader.TileMode.CLAMP));
            c.drawRoundRect(x+.6f,y,x+11,bottom,1.5f,1.5f,p);
            p.setShader(null);
            p.setColor(0x88432310);
            p.setStrokeWidth(.8f);
            for(int j=0;j<5;j++){
                float sx=x+2+r.nextInt(9),sy=y+r.nextInt(22);
                c.drawLine(sx,sy,sx+r.nextFloat()*2-1,sy+4+r.nextInt(10),p);
            }
            if(r.nextBoolean())c.drawOval(x+6,19,x+9,24,p);
            p.setColor(0xff492b1c);
            c.drawCircle(x+6,11,1.2f,p);
            c.drawCircle(x+6,37,1.2f,p);
            c.restore();
        }
        // Low rope edging with lashings, keeping the walking surface clear.
        for(int y:new int[]{7,41}){
            p.setColor(0xff56361f);
            p.setStrokeWidth(4);
            c.drawLine(6,y,width-6,y,p);
            p.setColor(0xffe6b369);
            p.setStrokeWidth(1.5f);
            c.drawLine(6,y-1,width-6,y-1,p);
            for(int i=0;i<=span;i+=2){
                int x=6+(width-12)*i/span;
                p.setColor(0xff472915);
                c.drawRoundRect(x-5,y-2,x+5,y+7,2,2,p);
                p.setColor(0xffd69a51);
                c.drawLine(x-5,y+1,x+5,y+4,p);
                c.drawLine(x-5,y+4,x+5,y+1,p);
                p.setColor(0xff603a20);
                c.drawCircle(x,y-2,5,p);
                p.setColor(0xffecc081);
                c.drawOval(x-4,y-6,x+4,y,p);
                p.setColor(0xffa66a36);
                c.drawOval(x-2,y-5,x+2,y-2,p);
            }
        }
        return image;
    }
}
