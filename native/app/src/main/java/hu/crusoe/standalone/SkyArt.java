package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** The signs of the sky (SkySigns) over the 2D view. In 3D art/island/sky-signs.js has them. */
final class SkyArt {
    private static final int[] BOW={0x00c86aff,0x99a878ff,0xb05a9cff,0xb052d8b0,0xb0b4ec60,0xb8ffe04c,0xb8ff9c40,0xa0ff5a50,0x00ff5048};
    private static final float[] AT={.900f,.914f,.927f,.940f,.952f,.963f,.974f,.986f,1};
    private final Paint bow=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix place=new Matrix();
    private Shader ring;

    void draw(Canvas c,GameEngine game,float left,float top,float width,float height){
        float strong=game.homestead.sky.rainbow(game);
        if(strong>.004f)rainbow(c,strong,left,top,width,height);
        float star=game.homestead.sky.star(game);
        if(star>=0)star(c,star,game.homestead.sky.side(game),left,top,width,height);
    }
    /** Its head at `t` of its way, the tail thinner and fainter behind it. */
    private void star(Canvas c,float t,float side,float left,float top,float width,float height){
        float way=Math.min(width,height),x=left+width*(.5f+.30f*side)-Math.signum(side)*way*.62f*t,y=top+height*.17f+way*.30f*t;
        float shown=Math.min(1,Math.min(t*7,(1-t)*3)),tail=way*.30f*Math.min(1,t*3),dx=Math.signum(side)*.90f*tail,dy=-.435f*tail;
        line.setStrokeCap(Paint.Cap.BUTT);
        for(int i=9;i>=0;i--){
            float near=i/10f,far=(i+1)/10f;
            line.setStrokeWidth(5.2f*(1-.85f*near));line.setColor((int)(235*shown*(1-near)*(1-near))<<24|0xe4f0ff);
            c.drawLine(x+dx*near,y+dy*near,x+dx*far,y+dy*far,line);
        }
        line.setColor((int)(36*shown)<<24|0xbcd8ff);c.drawCircle(x,y,9,line);
        line.setColor((int)(255*shown)<<24|0xffffff);c.drawCircle(x,y,3.6f,line);
    }
    /** One ring, its ends beyond the sides of the screen. */
    private void rainbow(Canvas c,float strong,float left,float top,float width,float height){
        if(ring==null)bow.setShader(ring=new RadialGradient(0,0,1,BOW,AT,Shader.TileMode.CLAMP));
        float r=Math.max(width*.74f,height*.40f),x=left+width/2,y=top+height*(height>width?.25f:.16f)+r;
        place.setScale(r,r);place.postTranslate(x,y);ring.setLocalMatrix(place);
        bow.setAlpha(Math.round(120*strong));
        c.save();c.clipRect(left,top,left+width,Math.min(top+height,y));c.drawCircle(x,y,r,bow);c.restore();
    }
}
