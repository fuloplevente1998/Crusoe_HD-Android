package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;

/** The dots of the way to a goal (Trail.java): on the ground of the 2D view and on both maps. The 3D view has its own (waymarks.js). */
final class TrailArt {
    private static final int INK=0x05120f,LIGHT=0xffedb0,GOLD=0xffd27a;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);

    /** How bright the i-th of n dots is: gone at his feet and at the far end, with a wave running to the goal. */
    static float glow(int i,int n,boolean ends,float seconds){
        float near=Math.min(1,(i+1)/2f),away=ends?1:Math.min(1,(n-i)/7f);
        float wave=.5f+.5f*(float)Math.sin(i*.75f-seconds*4.2f);
        return near*away*(.62f+.38f*wave);
    }

    void world(Canvas c,GameEngine game,float ox,float oy,float tile,float seconds){
        Trail trail=game.trail;
        int n=trail.dots();
        if(n==0)return;
        boolean ends=trail.left()<=Trail.AHEAD;
        // The first one would lie under his feet.
        for(int i=1;i<n;i++){
            float x=ox+trail.dotX(i)*tile,y=oy+trail.dotY(i)*tile,glow=glow(i,n,ends,seconds);
            float r=tile*(.078f+.034f*glow);
            paint.setColor(INK);paint.setAlpha((int)(130*glow));
            c.drawOval(x-r-3,y-r*.72f-1,x+r+3,y+r*.72f+5,paint);
            paint.setColor(LIGHT);paint.setAlpha((int)(255*glow));
            c.drawOval(x-r,y-r*.72f,x+r,y+r*.72f,paint);
        }
        if(ends)ring(c,ox+(trail.goal()%180+.5f)*tile,oy+(trail.goal()/180+.5f)*tile,tile*(.44f+.03f*(float)Math.sin(seconds*4.2f)));
    }
    private void ring(Canvas c,float x,float y,float r){
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(8);paint.setColor(INK);paint.setAlpha(120);
        c.drawOval(x-r,y-r*.62f,x+r,y+r*.62f,paint);
        paint.setStrokeWidth(4);paint.setColor(GOLD);paint.setAlpha(235);
        c.drawOval(x-r,y-r*.62f,x+r,y+r*.62f,paint);
        paint.setStyle(Paint.Style.FILL);
    }

    /** The way as small dots, at most the next `most` tiles of it; `unit` is a tile on that map. */
    void map(Canvas c,Trail trail,float left,float top,float unit,float r,int most){
        int n=trail.left(),end=Math.min(n,most),every=Math.max(1,Math.round(4.2f*r/unit));
        for(int pass=0;pass<2;pass++){
            paint.setColor(pass==0?0xb0000000|INK:0xff000000|LIGHT);
            // Counted from the goal, so that they stay where they are.
            for(int k=1;k<=end;k++)if((n-k)%every==0){
                int tile=trail.tile(k);
                c.drawCircle(left+(tile%180+.5f)*unit,top+(tile/180+.5f)*unit,pass==0?r+1.2f:r,paint);
            }
        }
        if(n>0&&end==n){
            int goal=trail.goal();
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);paint.setColor(0xff000000|GOLD);
            c.drawCircle(left+(goal%180+.5f)*unit,top+(goal/180+.5f)*unit,3.4f*r,paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }
}
