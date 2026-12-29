package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** The pictures of the buttons for the lantern and the shutters in the hut and the tent: they show how the thing is now. */
final class HutIcons {
    private static final Paint GLOW=new Paint(Paint.ANTI_ALIAS_FLAG);
    static {
        GLOW.setShader(new RadialGradient(0,0,1,new int[]{0xccffc24a,0x66ffa030,0x00ff9020},new float[]{0,.5f,1},Shader.TileMode.CLAMP));
    }
    private static final Paint WOOD=new Paint(Paint.ANTI_ALIAS_FLAG);
    private HutIcons(){}

    /** Around the middle of the canvas, r from it at most. Whether the button is one of these. */
    static boolean draw(Canvas c,String name,float r){
        switch(name){
            case "Lámpás eloltása"->lantern(c,r,true);
            case "Lámpás meggyújtása"->lantern(c,r,false);
            case "Zárás éjszakára"->shutters(c,r,false);
            case "Ablakok kinyitása"->shutters(c,r,true);
            default->{return false;}
        }
        return true;
    }
    private static void board(Canvas c,float left,float top,float right,float bottom,int color){
        WOOD.setColor(0xff3a2414);c.drawRoundRect(left-1.2f,top-1.2f,right+1.2f,bottom+1.2f,2.4f,2.4f,WOOD);
        WOOD.setColor(color);c.drawRoundRect(left,top,right,bottom,1.6f,1.6f,WOOD);
    }
    /** A window: the evening in it between open leaves, or the leaves closed with a bar across. */
    private static void shutters(Canvas c,float r,boolean closed){
        float w=r*.52f,h=r*.66f;
        board(c,-w-4,-h-4,w+4,h+4,0xffa8713f);
        board(c,-w,-h,w,h,0xff3f5f9c);
        if(closed){
            for(int i=0;i<4;i++)board(c,-w+i*w/2+.7f,-h,-w+(i+1)*w/2-.7f,h,(i&1)==0?0xff2a9187:0xff237d75);
            board(c,-w-1,-3,w+1,4,0xffc58a4c);
        }else{
            WOOD.setColor(0xffffe9a8);c.drawCircle(w*.25f,-h*.35f,w*.30f,WOOD);
            board(c,-1.4f,-h,1.4f,h,0xffa8713f);
            for(int side=-1;side<2;side+=2){
                float a=side<0?-w-4-r*.34f:w+4;
                board(c,a,-h-2,a+r*.34f,h+2,0xff2a9187);
                board(c,a+1,-h*.55f,a+r*.34f-1,-h*.55f+4,0xff1b635d);
                board(c,a+1,h*.55f-4,a+r*.34f-1,h*.55f,0xff1b635d);
            }
        }
    }
    private static void lantern(Canvas c,float r,boolean lit){
        if(lit){c.save();c.translate(0,r*.18f);c.scale(r,r);c.drawCircle(0,0,1,GLOW);c.restore();}
        Painted.stand(c,"lantern",0,r*.94f,r*1.05f,lit?255:205);
    }
}
