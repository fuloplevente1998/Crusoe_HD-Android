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
    private final Matrix place=new Matrix();
    private Shader ring;

    void draw(Canvas c,GameEngine game,float left,float top,float width,float height){
        float strong=game.homestead.sky.rainbow(game);
        if(strong>.004f)rainbow(c,strong,left,top,width,height);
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
