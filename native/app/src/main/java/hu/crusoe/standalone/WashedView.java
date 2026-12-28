package hu.crusoe.standalone;

import android.graphics.*;

/** What the storm has washed up (Washed.java) on the 2D map: in a wet hollow of the sand, with the weed it came in. */
final class WashedView {
    /** For each kind: item, middle x, foot y, size, angle. The later ones lie on top. */
    private static final float[][] LIE={
        {37,-14,-6,46,-24, 37,12,-9,48,16, 91,15,3,32,-8},
        {12,-6,-2,56,-9, 13,24,3,34,24},
        {38,16,-6,48,64, 11,-7,-1,54,-7},
        {67,-20,-5,34,-16, 73,14,-1,44,14, 67,-5,5,25,22},
        {124,17,-10,32,-22, 124,25,-1,33,8, 124,13,6,32,28}};
    private static final int SACK=4, KELP=0xff8a8a34, GREEN=0xff4d8f55, DARK=0xff262a12;
    private final ItemArt art;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Shader wet=new RadialGradient(0,0,1,new int[]{0xa8503a22,0x8c5c4426,0x00705030},new float[]{0,.66f,1},Shader.TileMode.CLAMP);
    private final Path back=new Path(), left=new Path(), front=new Path(), foam=new Path(), sack=new Path();

    WashedView(ItemArt art){
        this.art=art;
        p.setStrokeJoin(Paint.Join.ROUND);
        weed(back,30,-30,14,-42,-10,-24,-34,-30,9);
        weed(left,-20,-4,-34,-2,-40,-14,-54,-10,7);
        weed(front,-26,6,-6,-6,14,14,46,-2,10);
        for(int i=0;i<4;i++){float x=-42+i*24,y=i%3==0?-2:6;foam.moveTo(x-9,y-2);foam.quadTo(x,y+5,x+10,y);}
        sack.moveTo(8,-22);sack.cubicTo(-4,-36,-34,-34,-39,-15);sack.cubicTo(-42,2,-20,7,-2,3);sack.cubicTo(6,1,8,-5,10,-8);
        sack.lineTo(17,-4);sack.lineTo(19,-24);sack.close();
    }
    /** A frond along a curve from (x0,y0) to (x3,y3): a stem that thins out, with blades to both sides. */
    private static void weed(Path out,float x0,float y0,float x1,float y1,float x2,float y2,float x3,float y3,int blades){
        float px=x0,py=y0;
        for(int i=1;i<=blades;i++){
            float t=i/(float)blades,s=1-t,x=s*s*s*x0+3*s*s*t*x1+3*s*t*t*x2+t*t*t*x3,y=s*s*s*y0+3*s*s*t*y1+3*s*t*t*y2+t*t*t*y3;
            float dx=x-px,dy=y-py,l=Math.max(.01f,(float)Math.hypot(dx,dy)),wide=1.7f*(1.15f-t);dx/=l;dy/=l;
            out.moveTo(px-dy*wide,py+dx*wide);out.lineTo(x-dy*wide*.8f,y+dx*wide*.8f);out.lineTo(x+dy*wide*.8f,y-dx*wide*.8f);out.lineTo(px+dy*wide,py-dx*wide);out.close();
            // The blades bend toward its tip, one longer than the next.
            float side=i%2==0?1:-1,far=(9+i*5%4)*(1.1f-.6f*t),ex=x+(dx*.72f-dy*side*.62f)*far,ey=y+(dy*.72f+dx*side*.62f)*far*.8f,mx=(x+ex)/2,my=(y+ey)/2,bx=(ey-y)*.26f,by=(x-ex)*.26f;
            out.moveTo(x,y);out.quadTo(mx+bx,my+by,ex,ey);out.quadTo(mx-bx,my-by,x,y);out.close();
            px=x;py=y;
        }
    }
    private void frond(Canvas c,Path way,int color){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);p.setColor(DARK);c.drawPath(way,p);
        p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(way,p);
    }
    /** (x,y): the middle of the lower edge of its tile. */
    void draw(Canvas c,int kind,float x,float y){
        c.save();c.translate(x,y-9);
        c.save();c.translate(0,-7);c.scale(56,28);p.setColor(Color.WHITE);p.setShader(wet);c.drawCircle(0,0,1,p);p.setShader(null);c.restore();
        // What is left of the wave that brought it.
        p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(1.8f);p.setColor(0x78fffdf0);c.drawPath(foam,p);p.setStyle(Paint.Style.FILL);
        frond(c,back,GREEN);frond(c,left,KELP);
        if(kind==SACK){
            p.setColor(0xff2a1a0e);c.save();c.translate(0,1);c.drawPath(sack,p);c.restore();
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.6f);c.drawPath(sack,p);p.setStyle(Paint.Style.FILL);
            p.setColor(0xffb8925a);c.drawPath(sack,p);
            c.save();c.clipPath(sack);
            p.setColor(0x885a3e20);c.drawOval(-46,-12,22,20,p);p.setColor(0x55f4dca4);c.drawOval(-32,-34,2,-19,p);
            p.setColor(0x3a5a3e20);p.setStrokeWidth(.8f);for(int i=0;i<17;i++){c.drawLine(-46+i*4,-36,-49+i*4,8,p);c.drawLine(-44,-33+i*2.6f,22,-35+i*2.6f,p);}
            p.setStyle(Paint.Style.STROKE);p.setColor(0x8c5a3a1a);p.setStrokeWidth(1.8f);c.drawArc(-36,-26,-8,6,200,70,false,p);c.drawArc(-24,-20,10,10,210,80,false,p);p.setStyle(Paint.Style.FILL);
            p.setColor(0xffe0c284);p.setStrokeWidth(3);c.drawLine(10,-25,12,-5,p);c.restore();
        }
        float[] lie=LIE[kind];
        for(int i=0;i<lie.length;i+=5){
            float size=lie[i+3];
            c.save();c.translate(lie[i+1],lie[i+2]-size*.4f);c.rotate(lie[i+4]);art.draw(c,(int)lie[i],0,size*.5f,size,size);c.restore();
        }
        // One frond lies over all of it, with the bladders that carry it.
        frond(c,front,KELP);
        for(int i=0;i<3;i++){float bx=-14+i*19,by=i==1?3.4f:1.4f;p.setColor(DARK);c.drawCircle(bx,by,3,p);p.setColor(0xffc0b04c);c.drawCircle(bx,by,2.1f,p);p.setColor(0xbbfff8c8);c.drawCircle(bx-.6f,by-.7f,.8f,p);}
        c.restore();
    }
}
