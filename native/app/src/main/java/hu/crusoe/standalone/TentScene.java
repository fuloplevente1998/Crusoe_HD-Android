package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.util.Random;

/** The tent from the inside, looking out over the beach: the picture above its furnishing. */
final class TentScene extends TentPieces {
    private static final float X=500,TOP=54,BACK=306;
    /** A picture of its own: it needs nothing of the map. */
    TentScene(){super(null);}

    /** Here the scene is the bits of what is in it. */
    @Override void picture(Canvas c,int bits){
        random=new Random(29);boolean lit=(bits&LANTERN)!=0;
        // The morning sun stands on the right side of the cloth.
        sun(.3f,-.9f,.34f,0xfffff0cc,0xfff4e6d0);
        outside(c);far(c);side(c,-1);side(c,1);floor(c);poles(c);
        if((bits&BED)!=0)bag(c);
        if((bits&SHELF)!=0)chest(c);
        if(lit)lantern(c);
        frame(c,.3f,0xff2a1808);
    }
    private static float at(int side,float x){return side<0?x:2*X-x;}

    // ---- the tent

    private void outside(Canvas c){
        c.save();path.rewind();path.moveTo(500,60);path.lineTo(340,220);path.lineTo(340,312);path.lineTo(660,312);path.lineTo(660,220);path.close();c.clipPath(path);
        shader(new LinearGradient(0,70,0,206,0xff5cb4e4,0xffe2f2e6,Shader.TileMode.CLAMP));c.drawRect(340,60,660,320,p);
        shader(new LinearGradient(0,204,0,262,0xff2f9fc8,0xff84dcd2,Shader.TileMode.CLAMP));c.drawRect(340,204,660,320,p);p.setShader(null);
        path.rewind();path.moveTo(380,205);path.quadTo(440,176,486,196);path.lineTo(520,205);path.close();p.setColor(0xff7fb0b4);c.drawPath(path,p);
        for(int i=0;i<16;i++){float y=208+i*3,x=390+noise(i)*220;line(c,x-5-i*.6f,y,x+5+i*.6f,y,0x99ffffff,1.3f);}
        path.rewind();path.moveTo(340,264);path.quadTo(480,246,660,260);path.lineTo(660,320);path.lineTo(340,320);path.close();shader(new LinearGradient(0,250,0,314,0xfff6e2ac,0xffe4c07c,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
        curve(c,370,260,480,244,630,256,0xeeffffff,3.4f);
        int before=day;day=0xffffffff;palm(c,566,274,138,-26,.52f);day=before;
        seashell(c,452,284,7);grass(c,418,272,16,0xff62993c);grass(c,428,275,12,0xff4c8238);
        soft(8);p.setColor(0x99fff8d8);box.set(400,190,600,216);c.drawOval(box,p);soft(0);c.restore();
    }
    /** The end of the tent with the opening: two flaps, each drawn to its side. */
    private void far(Canvas c){
        for(int side=-1;side<2;side+=2){
            path.rewind();path.moveTo(at(side,X),TOP-6);path.lineTo(at(side,236),BACK+4);path.lineTo(at(side,404),BACK+2);path.cubicTo(at(side,398),268,at(side,384),236,at(side,404),214);path.cubicTo(at(side,440),190,at(side,476),130,at(side,X),84);path.close();
            Path all=new Path(path);edge=path;form(c,side<0?0xffe8d5aa:0xfff6e6be,9,1.6f);c.save();c.clipPath(all);
            for(int i=0;i<9;i++){float x=256+i*18;soft(4);curve(c,at(side,X-6),70,at(side,360+i*8),190,at(side,x),BACK,0x55806034,6);curve(c,at(side,X-4),70,at(side,366+i*8),190,at(side,x+7),BACK,0x66fff6d8,4);soft(0);}
            soft(5);curve(c,at(side,300),214,at(side,360),222,at(side,410),208,0x77684a24,8);soft(0);c.restore();
            for(int k=0;k<2;k++)curve(c,at(side,404),213,at(side,372),224,at(side,336),200,k==0?mix(ROPE,INK,.8f):tone(ROPE),k==0?7:4.6f);
            for(int k=0;k<2;k++)curve(c,at(side,400),216,at(side,408),232,at(side,402),250,k==0?mix(ROPE,INK,.8f):tone(ROPE),k==0?5:3);
        }
    }
    /** A long side, from the ridge over our head down to the ground beside us. */
    private void side(Canvas c,int side){
        float out=side<0?left-80:2*X-right-80;
        path.rewind();path.moveTo(X,TOP);path.lineTo(at(side,236),BACK+4);path.lineTo(at(side,out),500);path.lineTo(at(side,out),top-20);path.lineTo(X,top-20);path.close();Path all=new Path(path);edge=path;form(c,side<0?0xffeedcb4:0xfffbecc8,0,1.6f);
        c.save();c.clipPath(all);
        // The sun, and the shadow of a palm on the cloth.
        if(side>0){glow(c,800,128,240,0xccfffbe2);glow(c,800,128,90,0xddffffff);}
        else shader(new LinearGradient(X,60,left,360,0x005a3c18,0x4a5a3c18,Shader.TileMode.CLAMP));
        if(side<0){c.drawPath(all,p);p.setShader(null);}
        else fronds(c,838,150);
        for(int i=0;i<26;i++){
            if(i>7&&noise(i*3+side+11)<.55f)continue;
            float t=(i+noise(i+side*7)*.6f)/12,rx=X,ry=TOP-t*t*150,gx=236+(out-236)*t*t,gy=BACK+194*t*t,w=(4+Math.min(1.2f,t)*9)*(.6f+noise(i+side*5)*1.1f);
            soft(w*.45f);curve(c,rx,ry,at(side,(rx+gx)/2+14),(ry+gy)/2+24+t*30,at(side,gx),gy,0x50704c20,w);curve(c,rx,ry,at(side,(rx+gx)/2+14+w),(ry+gy)/2+24+t*30,at(side,gx+w),gy,0x55fff8e0,w*.8f);soft(0);
        }
        for(int i=0;i<2;i++){float t=i==0?.42f:.72f;seam(c,X,TOP-t*t*150,at(side,236+(out-236)*t*t),BACK+194*t*t,i==0?6:10);}
        if(side<0)patch(c,226,206,24,21,-24,0xffc49c62);else patch(c,690,238,19,22,22,0xffa9b8aa);
        // The dark along the ground.
        soft(14);curve(c,at(side,236),BACK+6,at(side,(236+out)/2),BACK+92,at(side,out),500,0x88482c10,34);soft(0);
        c.restore();
    }
    private void seam(Canvas c,float x0,float y0,float x1,float y1,float every){
        // It sags a little between the ridge and the ground.
        float mx=(x0+x1)/2,my=(y0+y1)/2+every*2.4f;curve(c,x0,y0,mx,my,x1,y1,tone(0x88806034),2.2f);
        for(float t=.04f;t<1;t+=every/320){float u=1-t,x=u*u*x0+2*u*t*mx+t*t*x1,y=u*u*y0+2*u*t*my+t*t*y1,s=every*.45f;line(c,x-s,y-s*.5f,x+s,y+s*.5f,tone(0xbb80602c),1.7f);}
    }
    private void fronds(Canvas c,float x0,float y0){
        soft(3);int dark=0x664e3818;
        for(int f=0;f<7;f++){
            double a=Math.toRadians(-168+f*34);float ex=x0+150*(float)Math.cos(a),ey=y0+104*(float)Math.sin(a)+34,mx=(x0+ex)/2,my=Math.min(y0,ey)-26;curve(c,x0,y0,mx,my,ex,ey,dark,4);
            for(int i=1;i<14;i++){float t=i/14f,u=1-t,x=u*u*x0+2*u*t*mx+t*t*ex,y=u*u*y0+2*u*t*my+t*t*ey,w=38*(1-t*.55f);for(int s=-1;s<2;s+=2)line(c,x,y,x+(ex-x0)*.10f+s*w*.35f,y+w*(s<0?.9f:.62f),dark,4.4f);}
        }
        curve(c,x0,y0,x0-20,y0+130,x0+6,y0+300,dark,14);soft(0);
    }
    private void floor(Canvas c){
        path.rewind();path.moveTo(236,BACK);path.lineTo(764,BACK);path.lineTo(right+80,500);path.lineTo(left-80,500);path.close();Path all=new Path(path);
        shader(new LinearGradient(0,BACK,0,450,tone(0xffc09a62),tone(0xffae8450),Shader.TileMode.CLAMP));c.drawPath(all,p);p.setShader(null);c.save();c.clipPath(all);
        for(int i=0;i<70;i++){float y=310+noise(i)*140,x=left+noise(i+90)*(right-left),w=8+noise(i+3)*22;soft(2);curve(c,x-w,y,x,y-3,x+w,y+1,i%2==0?0x55704a20:0x66f4d6a0,3);soft(0);}
        for(int i=0;i<120;i++){p.setColor(i%3==0?0x99f6dcaa:0x88745026);c.drawCircle(left+noise(i*3)*(right-left),308+noise(i*3+1)*144,1+noise(i)*1.4f,p);}
        mat(c);
        // The light that comes in at the opening.
        soft(9);shader(new LinearGradient(0,BACK,0,440,0xb8fff6d0,0x10fff0c0,Shader.TileMode.CLAMP));path.rewind();path.moveTo(404,BACK);path.lineTo(596,BACK);path.lineTo(610,452);path.lineTo(300,452);path.close();c.drawPath(path,p);p.setShader(null);soft(0);
        soft(10);p.setColor(0x884a2c10);c.drawRect(left,BACK-8,392,BACK+9,p);c.drawRect(608,BACK-8,right,BACK+9,p);soft(0);c.restore();
    }
    /** Plaited of green and dry grass, running toward us. */
    private void mat(Canvas c){
        soft(5);p.setShader(null);p.setColor(0x77301c0c);path.rewind();path.moveTo(376,322);path.lineTo(628,322);path.lineTo(736,456);path.lineTo(272,456);path.close();c.drawPath(path,p);soft(0);
        path.rewind();path.moveTo(378,317);path.lineTo(622,317);path.lineTo(730,460);path.lineTo(270,460);path.close();Path all=new Path(path);edge=path;form(c,0xffb7a75c,4,1.5f);c.save();c.clipPath(all);
        for(int row=0;row<18;row++){
            float t0=row/18f,t1=(row+1)/18f,y0=317+143*t0*(.55f+.45f*t0),y1=317+143*t1*(.55f+.45f*t1);
            for(int k=0;k<22;k++){
                float a=(k-11)/22f,b=(k-10)/22f,w0=244+216*(y0-317)/143,w1=244+216*(y1-317)/143;boolean up=k%2==0;
                int color=tone(row==2||row==3||row==14||row==15?mix(0xff6f8a3c,0xff94a850,noise(row*31+k)):mix(0xffc2ae62,0xffe6d694,noise(row*31+k)));float thick=(y1-y0)*.78f;
                line(c,X+a*w0,up?y1:y0,X+b*w0,up?y0:y1,0x885a4a20,thick+2);line(c,X+a*w0,up?y1:y0,X+b*w0,up?y0:y1,color,thick);
            }
        }
        c.restore();
        for(int i=0;i<34;i++){float x=380+i*7.3f;line(c,x,317,x+noise(i)*4-2,309-noise(i+4)*4,0xff7c7034,3);line(c,x,317,x+noise(i)*4-2,310-noise(i+4)*4,tone(i%4==0?0xff9fae58:0xffd9c67c),1.8f);}
        for(int side=-1;side<2;side+=2)leaf(c,X+side*170,338,side<0?200:-20,30,10,tone(0xff8f8a3e),1);
    }
    private void poles(Canvas c){
        for(int side=1;side>-2;side-=2){wood(c,at(side,226),BACK+12,at(side,524),24,15,side<0?0xffb0743a:0xffa0682f);for(int i=0;i<2;i++)for(int k=0;k<4;k++){float t=.30f+i*.34f,x=226+298*t,y=318-294*t+k*5;line(c,at(side,x-11),y-3,at(side,x+11),y+4,tone(k%2==0?ROPE:0xffb48c48),3.8f);}}
        // The ridge pole over our head comes nearer.
        path.rewind();path.moveTo(X-9,TOP-4);path.lineTo(X+9,TOP-4);path.lineTo(X+27,top-20);path.lineTo(X-27,top-20);path.close();edge=path;form(c,0xffa5703a,7,1.6f);for(int i=0;i<4;i++)line(c,X-6+i*4,TOP-8,X-18+i*12,top-20,tone(0x774a2812),1.6f);
        for(int i=0;i<5;i++)line(c,X-17+i,TOP-14+i*5+(i%2==0?4:-4),X+17-i,TOP-14+i*5+(i%2==0?-4:4),i%2==0?tone(ROPE):tone(0xffb48c48),5);
    }

    // ---- his things

    /** The bed roll lies along the left side, its head toward us. */
    private void bag(Canvas c){
        soft(9);p.setShader(null);p.setColor(0x99301808);box.set(44,374,404,430);c.drawOval(box,p);soft(0);
        shape(62,372,112,352,220,346,330,348,372,358,386,382,376,406,330,418,210,422,104,420,60,408,48,390);Path all=new Path(path);form(c,0xff4f7488,14,1.7f);c.save();c.clipPath(all);
        for(int i=0;i<8;i++){float x=184+i*25;soft(3);curve(c,x+12,344,x-5,372,x,424,0x77182c3a,6);curve(c,x+18,344,x+1,372,x+6,424,0x66b8dcec,4);soft(0);
            for(int k=0;k<8;k++){float t=k/8f,u=1-t,y=348+k*9.4f;line(c,x+12*u*u-10*u*t,y,x+12*u*u-10*u*t-1.4f+t*2,y+4.4f,tone(0xbbe8dcc0),1.6f);}}
        for(int k=0;k<3;k++)curve(c,346,342,328,376,336,426,k==0?INK:tone(k==1?0xffb8432e:0xffe8c884),k==0?21:k==1?17:4);
        soft(9);curve(c,60,412,220,430,384,404,0x88142430,16);soft(0);c.restore();stroke(c,all,INK,1.7f);
        c.save();c.translate(262,386);c.skew(-.12f,.02f);patch(c,0,0,17,14,-4,0xffb99a64);c.restore();
        // The lining turned back, and a rolled shirt for a pillow.
        shape(132,350,182,344,192,366,188,398,190,421,146,423,140,396,146,372);form(c,0xfff0e2c2,8,1.6f);for(int i=0;i<7;i++)line(c,150,354+i*10,178,352+i*10.4f,tone(0x66b08850),1.8f);
        shape(66,350,90,334,122,334,146,348,152,370,140,392,112,398,80,396,58,384,54,366);form(c,0xfffaf2de,11,1.7f);
        for(int i=0;i<3;i++)curve(c,82+i*22,342,76+i*22,364,84+i*22,390,tone(0x88a48c60),2);line(c,62,356,58,378,tone(0xffb8432e),3.4f);line(c,145,354,147,376,tone(0xffb8432e),3.4f);
    }
    private void chest(Canvas c){
        soft(9);p.setShader(null);p.setColor(0x88301808);box.set(682,398,900,436);c.drawOval(box,p);soft(0);
        c.save();c.translate(692,342);wicker(c,0,0,184,74,0xffb07c3c,9);for(int i=0;i<2;i++)wood(c,5+i*174,82,5+i*174,0,10,0xff9a6630);wood(c,-2,76,186,76,10,0xffa87038);
        shader(new LinearGradient(0,0,0,26,0x77241408,0x00241408,Shader.TileMode.CLAMP));c.drawRect(0,0,184,26,p);p.setShader(null);
        path.rewind();path.moveTo(-8,2);path.cubicTo(-4,-34,14,-46,30,-46);path.lineTo(154,-46);path.cubicTo(170,-46,188,-34,192,2);path.close();Path lid=new Path(path);c.save();c.clipPath(lid);wicker(c,-10,-48,194,4,0xffc8934a,50);
        shader(new RadialGradient(120,-34,120,0x77fff4cc,0x44301808,Shader.TileMode.CLAMP));c.drawPath(lid,p);p.setShader(null);c.restore();stroke(c,lid,INK,8.6f);stroke(c,lid,tone(0xffb88240),5.8f);
        path.rewind();path.addRoundRect(-10,-2,194,9,4,4,Path.Direction.CW);edge=path;form(c,0xffc08a46,3,1.6f);for(int x=0;x<190;x+=11)line(c,x,-1,x+4,8,0x99603810,2);
        for(int i=0;i<2;i++){float x=40+i*104;for(int k=0;k<2;k++)curve(c,x+(i==0?4:-4),-46,x-(i==0?2:-2),-20,x,34,k==0?INK:tone(0xff7a4426),k==0?13:9.6f);p.setColor(tone(0xffe0b050));c.drawCircle(x,22,3.2f,p);}
        for(int k=0;k<2;k++)curve(c,80,4,92,44,104,4,k==0?INK:tone(ROPE),k==0?8:5);wood(c,76,26,108,23,9,0xffe0c088);
        for(int side=0;side<2;side++)for(int k=0;k<2;k++){float x=side==0?0:184,s=side==0?-1:1;curve(c,x,22,x+s*26,46,x,54,k==0?mix(ROPE,INK,.8f):tone(ROPE),k==0?9:6);}
        c.restore();
        // A folded cloth and a shell on its lid.
        path.rewind();path.moveTo(726,290);path.lineTo(782,288);path.lineTo(786,302);path.lineTo(724,304);path.close();edge=path;form(c,0xffb8432e,3,1.4f);line(c,725,297,785,295,tone(0xffe8c884),2.4f);
        c.save();c.translate(830,292);c.scale(1.05f,1.05f);conch(c);c.restore();
    }
    private void wicker(Canvas c,float l,float t,float r,float b,int color,int seed){
        path.rewind();path.addRect(l,t,r,b,Path.Direction.CW);p.setShader(null);p.setColor(tone(mix(color,INK,.6f)));c.drawPath(path,p);c.save();c.clipPath(path);
        int row=0;for(float y=t+4;y<b+4;y+=8,row++)for(float x=l-12+row%2*12;x<r;x+=24){int shade=tone(mix(color,0xfff0c884,noise(seed+row*13+(int)x)*.55f));curve(c,x,y+2,x+12,y-3.6f,x+24,y+2,mix(shade,INK,.45f),8.4f);curve(c,x+1.5f,y+1.6f,x+12,y-3.8f,x+22.5f,y+1.6f,shade,6);}
        c.restore();
    }
    private void lantern(Canvas c){
        glow(c,X,104,330,0x40ffa840);rope(c,4.6f,X,top-4,X+1,10,X,24);
        c.save();c.translate(X,20);c.scale(1.24f,1.24f);lamp(c,true);c.restore();glow(c,X,78,96,0x88ffd88a);
    }
}
