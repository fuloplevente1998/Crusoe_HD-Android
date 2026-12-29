package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** The pictures of the lantern's button in the hut and the tent: it shows how the thing is now. */
final class HutIcons {
    private static final Paint GLOW=new Paint(Paint.ANTI_ALIAS_FLAG);
    static {
        GLOW.setShader(new RadialGradient(0,0,1,new int[]{0xccffc24a,0x66ffa030,0x00ff9020},new float[]{0,.5f,1},Shader.TileMode.CLAMP));
    }
    private HutIcons(){}

    /** Around the middle of the canvas, r from it at most. Whether the button is one of these. */
    static boolean draw(Canvas c,String name,float r){
        switch(name){
            case "Lámpás eloltása"->lantern(c,r,true);
            case "Lámpás meggyújtása"->lantern(c,r,false);
            default->{return false;}
        }
        return true;
    }
    private static void lantern(Canvas c,float r,boolean lit){
        if(lit){c.save();c.translate(0,r*.18f);c.scale(r,r);c.drawCircle(0,0,1,GLOW);c.restore();}
        Painted.stand(c,"lantern",0,r*.94f,r*1.05f,lit?255:205);
    }
}
