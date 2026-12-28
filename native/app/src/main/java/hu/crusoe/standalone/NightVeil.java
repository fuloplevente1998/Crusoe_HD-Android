package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * The night over both views: dark at the edges and as far open around Crusoe
 * as his light reaches. One full-screen draw, as the plain tint before it.
 * In 2D it also draws the lantern or the torch in his hand; in 3D he carries
 * a modelled one (art/island/lamp.js).
 */
final class NightVeil {
    private static final int NIGHT=0x0d2458, STEPS=48;
    private final Paint paint=new Paint(), glow=new Paint(Paint.ANTI_ALIAS_FLAG), line=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix place=new Matrix();
    private Shader veil;
    private int inner=-1,outer=-1;
    private float seen=-1;

    NightVeil(){
        glow.setShader(new RadialGradient(0,0,1,new int[]{0x80ffc070,0x40ff9638,0x00ff8420},new float[]{0,.45f,1},Shader.TileMode.CLAMP));
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    /** How dark it looks. The sky dims a little before the dark matters. */
    static float dusk(float hour){
        float t=hour<12?Math.max(0,Math.min(1,6-hour)):Math.max(0,Math.min(1,(hour-18.5f)/1.2f));
        return t*t*(3-2*t);
    }

    /** x, y: Crusoe on the screen; reach: from him to where the veil is thickest. */
    void draw(Canvas c,GameEngine game,float x,float y,float reach,float dt){
        float night=dusk(game.hour);
        boolean light=game.exposure.lamp()!=Exposure.NO_LIGHT||game.exposure.firelit()||game.afloat();
        float goal=light?1:0;
        seen=seen<0?goal:seen+(goal-seen)*(1-(float)Math.exp(-dt*3));
        if(night<=0)return;
        int near=Math.round(STEPS*night*(.31f-.22f*seen)),far=Math.round(STEPS*night*(.68f-.12f*seen));
        if(veil==null||near!=inner||far!=outer){
            inner=near;outer=far;
            veil=new RadialGradient(0,0,1,new int[]{shade(near),shade((near*3+far)/4f),shade(far)},new float[]{.16f,.5f,1},Shader.TileMode.CLAMP);
            paint.setShader(veil);
        }
        place.setScale(reach,reach);
        place.postTranslate(x,y);
        veil.setLocalMatrix(place);
        c.drawPaint(paint);
    }
    private static int shade(float step){return Math.round(255*step/STEPS)<<24|NIGHT;}

    /** The light on the ground, below everything that stands. */
    void pool(Canvas c,GameEngine game,float x,float y,float tile,float time){
        int lamp=game.exposure.lamp();
        if(lamp==Exposure.NO_LIGHT)return;
        float flicker=lamp==Exposure.TORCH?1+.05f*(float)Math.sin(time*9)+.03f*(float)Math.sin(time*14.3f):1;
        c.save();c.translate(x,y);c.scale(tile*3.1f*flicker,tile*2.1f*flicker);
        glow.setAlpha((int)(255*Exposure.darkness(game.hour)));
        c.drawCircle(0,0,1,glow);
        c.restore();
    }
    /** In his hand: beside him, on the side he is not turned away from. */
    void held(Canvas c,GameEngine game,ItemArt art,float x,float y,float time){
        int lamp=game.exposure.lamp();
        if(lamp==Exposure.NO_LIGHT||game.afloat())return;
        int facing=game.playerFacing();
        float side=facing>=3&&facing<=5?-1:1,hand=x+side*25,height=y-46;
        if(lamp==Exposure.TORCH)torch(c,hand,height,1,time,true);
        else art.draw(c,ExpansionCatalog.LANTERN,hand,height+22,34,34);
    }
    void torch(Canvas c,float x,float y,float size,float time,boolean burning){
        c.save();c.translate(x,y);c.scale(size,size);
        line.setStyle(Paint.Style.STROKE);
        line.setColor(0xff3d2413);line.setStrokeWidth(7);c.drawLine(-2,20,2,-14,line);
        line.setColor(0xff9a6436);line.setStrokeWidth(4);c.drawLine(-2,20,2,-14,line);
        line.setColor(0xffc79a52);line.setStrokeWidth(8);c.drawLine(1.6f,-11,2.4f,-17,line);
        line.setStyle(Paint.Style.FILL);
        float sway=1.6f*(float)Math.sin(time*7);
        for(int i=0;i<3&&burning;i++){
            line.setColor(i==0?0xffff6a1c:i==1?0xffffb02e:0xfffff0a0);
            float r=8.5f-i*2.6f,lift=(17-i*4)*(1+.10f*(float)Math.sin(time*(9+i*2)));
            c.drawCircle(3,-20,r,line);
            c.drawOval(3-r*.72f+sway*.4f,-20-lift,3+r*.72f+sway*.4f,-18,line);
        }
        c.restore();
    }
}
