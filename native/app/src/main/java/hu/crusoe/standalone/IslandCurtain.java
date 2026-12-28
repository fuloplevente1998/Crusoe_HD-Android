package hu.crusoe.standalone;

import android.graphics.*;

/**
 * What he sees while the 3D view gets ready: its last picture when only the graphics change, or the painting of the title
 * screen. The game stands still behind it, and the map of the 2D view stays away unless he asks for it.
 */
final class IslandCurtain {
    /** Seconds until words come over it: most of the time it is ready before. After SLOW he may begin in 2D. */
    private static final float WORDS=.4f,SLOW=8;
    private final GameView view;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF whole=new RectF();
    private final Rect part=new Rect();
    private Bitmap kept;
    private boolean up;
    private long since,last;
    private float bar;
    IslandCurtain(GameView view){this.view=view;}

    boolean up(){return up;}
    /** The painting of the title screen covers everything, the HUD as well. */
    boolean painting(){return up&&kept==null&&(view.island==null||view.island.overheadAlpha()==255);}
    boolean painted(){return up&&kept==null;}
    /** `picture` of the 3D view as it was, or null for the painting. */
    void raise(Bitmap picture){
        up=true;kept=picture;bar=0;
        since=last=System.nanoTime();
        view.invalidate();
    }
    void drop(){up=false;kept=null;}
    private float seconds(){return (System.nanoTime()-since)/1e9f;}
    /** He would rather begin in 2D. */
    void tap(){if(painting()&&seconds()>SLOW)drop();}

    /** Over the whole view, `alpha` as far as it still hides the island. */
    void draw(Canvas c,float left,float top,float wide,float high,int alpha){
        if(kept!=null){
            // A phone turned meanwhile sees the middle of it.
            float fit=Math.min(kept.getWidth()/wide,kept.getHeight()/high);
            int w=Math.round(wide*fit),h=Math.round(high*fit),x=(kept.getWidth()-w)/2,y=(kept.getHeight()-h)/2;
            part.set(x,y,x+w,y+h);
            whole.set(left,top,left+wide,top+high);
            paint.setAlpha(alpha);
            c.drawBitmap(kept,part,whole,paint);
            return;
        }
        long now=System.nanoTime();
        float ready=view.island==null?0:view.island.readiness();
        bar+=(ready-bar)*(1-(float)Math.exp(-(now-last)/4e8));
        last=now;
        int layer=alpha<255?c.saveLayerAlpha(null,alpha):-1;
        view.home.loading(c,view.width(),view.height(),view.edge,bar,Math.min(1,Math.max(0,(seconds()-WORDS)*4)),seconds()>SLOW);
        if(layer>=0)c.restoreToCount(layer);
    }
    /** Under the picture that is kept, once it takes a while. */
    String words(){return up&&kept!=null&&seconds()>WORDS?"Az új grafika betöltése…":"";}
}
