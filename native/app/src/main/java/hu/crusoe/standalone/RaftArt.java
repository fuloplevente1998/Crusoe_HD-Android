package hu.crusoe.standalone;

import android.graphics.*;
import java.util.Random;

/** Repaired raft in a 120-unit square. The deck centre is 24 units above the base. */
final class RaftArt {
    private static final int ROPE=0xffefc788, BARK=0xff512d17;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Bitmap image=Bitmap.createBitmap(360,360,Bitmap.Config.ARGB_8888);
    private final Canvas c=new Canvas(image);

    static Bitmap create(){return new RaftArt().image;}

    private RaftArt(){
        c.scale(3,3);
        p.setColor(0x55233c39);
        c.drawOval(5,87,115,119,p);
        Random random=new Random(94);
        // Slanted logs, each with a lit ridge, bark fissures and exposed end grain.
        for(int i=0;i<7;i++){
            int x=13+i*13, y=109+random.nextInt(5);
            c.save();
            c.rotate(18,x,y);
            int top=y-43-random.nextInt(6);
            p.setColor(BARK);
            c.drawRoundRect(x-7,top,x+7,y+3,4,4,p);
            p.setShader(new LinearGradient(x-6,0,x+6,0,
                new int[]{0xff82461d,0xffe6a658,0xffa1642d,0xff57301c},
                new float[]{0,.32f,.63f,1},Shader.TileMode.CLAMP));
            c.drawRoundRect(x-6,top+1,x+6,y,3,3,p);
            p.setShader(null);
            for(int j=0;j<12;j++){
                int sx=x-5+random.nextInt(10),sy=top+3+random.nextInt(30);
                line(sx,sy,sx+random.nextFloat()*2-1,sy+3+random.nextInt(7),.7f,0x88542a11);
            }
            p.setColor(BARK);c.drawOval(x-7,y-4,x+7,y+5,p);
            p.setColor(0xffd69a58);c.drawOval(x-6,y-3,x+6,y+4,p);
            p.setColor(0xff8a4b22);c.drawOval(x-3,y-2,x+4,y+2,p);
            p.setColor(0xffecba72);c.drawOval(x-2,y-1,x+2,y+1,p);
            c.restore();
        }
        for(int y:new int[]{78,102}){
            int x=y==78?18:10;
            line(x,y,x+90,y,5,BARK);
            line(x,y-1,x+90,y-1,2.4f,ROPE);
            for(int j=x+3;j<x+89;j+=5)line(j,y-2,j+2,y+1,1,0xff936031);
        }
        // Keep the mast to port so the survivor stands clear of it.
        line(32,13,12,99,1.8f,BARK);
        line(32,13,12,99,.9f,ROPE);
        line(32,9,32,89,6,BARK);
        line(31,9,31,87,2,0xffd79048);
        line(32,66,103,64,4,BARK);
        line(32,65,103,63,1.5f,0xffd69a58);
        Path sail=new Path();
        sail.moveTo(35,16);
        sail.quadTo(80,24,102,62);
        sail.quadTo(64,68,35,62);
        sail.close();
        p.setShader(new LinearGradient(35,48,98,36,
            new int[]{0xffac7544,0xfff0d99f,0xfffff6dc,0xffddbc7c,0xffac7242},null,Shader.TileMode.CLAMP));
        c.drawPath(sail,p);p.setShader(null);
        p.setStyle(Paint.Style.STROKE);p.setColor(0xff764523);p.setStrokeWidth(1.5f);
        c.drawPath(sail,p);
        c.save();c.clipPath(sail);
        for(int x:new int[]{48,66,84}){
            Path seam=new Path();seam.moveTo(x,18);seam.quadTo(x+10,44,x+3,67);
            p.setColor(0x6690623a);p.setStrokeWidth(1);c.drawPath(seam,p);
        }
        c.restore();p.setStyle(Paint.Style.FILL);
        for(int y:new int[]{17,62,81})for(int j=0;j<3;j++)
            line(28,y+j*2,36,y+j*2+1,1.4f,ROPE);
        Path flag=new Path();flag.moveTo(32,6);flag.quadTo(42,1,54,9);
        flag.quadTo(43,7,32,14);flag.close();
        p.setColor(0xffb63620);c.drawPath(flag,p);
    }

    private void line(float x,float y,float endX,float endY,float width,int color){
        p.setColor(color);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x,y,endX,endY,p);
    }
}
