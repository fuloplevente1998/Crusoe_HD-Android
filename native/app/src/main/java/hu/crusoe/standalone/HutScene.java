package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.Shader;
import java.util.Random;

/** Robinson's hut from the inside: every piece of furniture adds its own part, and the bare room is one as well. */
final class HutScene extends SeaScenes {
    private boolean lit;

    /** Here the scene is the bits of the furniture. */
    @Override void picture(Canvas c,int bits){
        random=new Random(23);lit=(bits&LANTERN)!=0;
        // By the evening light of the window, or in the warm one of the lantern.
        sun(lit?-.2f:.25f,-.9f,lit?.5f:.36f,lit?0xffffdc96:0xffffd8b0,lit?0xfffff0d8:0xffc8b8b0);
        wall(c);window(c);door(c);floor(c);
        if((bits&TROPHY)!=0)trophies(c);
        if((bits&SHELF)!=0)shelf(c);
        if((bits&RUG)!=0)rug(c);
        if((bits&BED)!=0)bed(c);else leaves(c);
        if((bits&TABLE)!=0)table(c);
        roof(c);
        if(lit)lantern(c);
        frame(c,lit?.42f:.5f,lit?0xff1c0c04:0xff140c14);
    }

    // ---- the room

    private void wall(Canvas c){
        for(int row=0;row<9;row++){
            float y=40+row*30;
            for(float x=left-40-row*67%120;x<right+20;x+=250){
                path.rewind();path.addRect(x,y,x+250,y+31,Path.Direction.CW);edge=path;form(c,mix(0xffa5713e,row*5%3==0?0xff7c4e28:0xffbc8850,random.nextFloat()*.6f),4,1.1f);
                c.save();c.clipPath(path);
                for(int i=0;i<6;i++){float at=x+random.nextFloat()*200,h=y+4+random.nextFloat()*23,l=40+random.nextFloat()*120;curve(c,at,h,at+l*.5f,h+(random.nextFloat()-.5f)*5,at+l,h,tone(i%3==0?0x55ffdca0:0x664a2812),1.2f);}
                if(random.nextInt(3)==0){float kx=x+40+random.nextFloat()*170;box.set(kx-8,y+9,kx+8,y+20);p.setShader(null);p.setColor(tone(0x88502c12));c.drawOval(box,p);box.inset(4,3);p.setColor(tone(0xcc3a1e0c));c.drawOval(box,p);}
                c.restore();
            }
        }
        // The dark under the roof and along the floor.
        shader(new LinearGradient(0,30,0,150,0xaa1c0e08,0x001c0e08,Shader.TileMode.CLAMP));c.drawRect(left-10,30,right+10,150,p);
        shader(new LinearGradient(0,220,0,302,0x001c0e08,0x881c0e08,Shader.TileMode.CLAMP));c.drawRect(left-10,220,right+10,310,p);p.setShader(null);
        for(float x:new float[]{left+6,364,622,858})post(c,x);
    }
    private void post(Canvas c,float x){
        soft(4);p.setShader(null);p.setColor(0x55140a06);c.drawRect(x+9,44,x+22,300,p);soft(0);wood(c,x,304,x,40,23,0xff9a6636);
        for(int i=0;i<4;i++)line(c,x-10,66+i*5,x+10,63+i*5,tone(i%2==0?0xffd8b46c:0xffb48c48),4);
    }
    private void window(Canvas c){
        c.save();path.rewind();path.addRect(440,106,572,206,Path.Direction.CW);c.clipPath(path);
        shader(new LinearGradient(0,106,0,172,new int[]{0xff6a6aa8,0xfff09a78,0xffffd890},new float[]{0,.62f,1},Shader.TileMode.CLAMP));c.drawRect(440,106,572,206,p);
        glow(c,528,166,60,0xddffeab0);p.setColor(0xfffff4c8);c.drawCircle(528,160,11,p);
        shader(new LinearGradient(0,168,0,206,0xffc87a78,0xff5a6a92,Shader.TileMode.CLAMP));c.drawRect(440,168,572,206,p);p.setShader(null);
        for(int i=0;i<14;i++){float y=170+i*2.5f,w=5+i*37%11+i*.6f;line(c,528-w+i*7%9-4,y,528+w,y,0xccffe6a8,1.4f);}
        int before=day;day=0xff6a4a60;c.save();c.translate(468,214);c.scale(.5f,.5f);palm(c,0,0,150,18,.8f);c.restore();day=before;c.restore();
        for(int i=0;i<2;i++){wood(c,430,102+i*106,582,102+i*106,i==0?13:16,0xffb67c44);wood(c,436+i*140,212,436+i*140,98,12,0xffa87038);}
        line(c,505,108,505,204,tone(0xff4a2a14),7);line(c,505,108,505,204,tone(0xffa87038),4.4f);
        // A shutter of cane, set open.
        path.rewind();path.moveTo(584,102);path.lineTo(606,112);path.lineTo(606,222);path.lineTo(584,210);path.close();edge=path;form(c,0xffc8a858,3,1.2f);for(int i=0;i<9;i++)line(c,585,112+i*11,605,121+i*11.2f,tone(0x99604018),1.6f);
    }
    /** The open door, with the evening beach before it. */
    private void door(Canvas c){
        c.save();path.rewind();path.addRect(884,96,980,306,Path.Direction.CW);c.clipPath(path);
        shader(new LinearGradient(0,96,0,208,new int[]{0xff6a6aa8,0xffee967a,0xffffd48c},new float[]{0,.6f,1},Shader.TileMode.CLAMP));c.drawRect(880,90,984,310,p);
        shader(new LinearGradient(0,204,0,250,0xffd08a78,0xff6a7298,Shader.TileMode.CLAMP));c.drawRect(880,204,984,310,p);p.setShader(null);
        for(int i=0;i<9;i++)line(c,892+i*31%70,210+i*4,910+i*31%70,210+i*4,0x99ffe6b0,1.5f);
        path.rewind();path.moveTo(870,252);path.quadTo(930,238,990,246);path.lineTo(990,310);path.lineTo(870,310);path.close();shader(new LinearGradient(0,244,0,306,0xffe0a878,0xffa87450,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
        curve(c,870,250,930,236,990,244,0xccfff0d8,3);
        int before=day;day=0xff7a5a60;palm(c,966,262,130,-20,.55f);day=before;c.restore();
        wood(c,880,308,880,92,15,0xffa87038);wood(c,984,308,984,92,15,0xffa87038);wood(c,868,90,996,89,17,0xffb67c44);
        // Shells on strings hang in it.
        for(int i=0;i<6;i++){float x=894+i*15,low=122+i*7%4*8;line(c,x,98,x,low,tone(0xffe0c080),1.4f);for(float y=108;y<=low;y+=9){p.setShader(null);p.setColor(tone(0xff4a2d1a));c.drawCircle(x,y,3.6f,p);p.setColor(tone((int)y%2==0?0xfffff2e0:0xffeab0a0));c.drawCircle(x,y,2.7f,p);}}
    }
    private void floor(Canvas c){
        shader(new LinearGradient(0,300,0,450,tone(0xff8a5c34),tone(0xffa87444),Shader.TileMode.CLAMP));c.drawRect(left-10,300,right+10,bottom+10,p);p.setShader(null);
        // Boards that run toward the viewer.
        for(int i=-9;i<20;i++){
            float x=500+(i-5)*62,near=500+(i-5)*104;
            path.rewind();path.moveTo(x,300);path.lineTo(x+62,300);path.lineTo(near+104,452);path.lineTo(near,452);path.close();p.setColor(tone(mix(0x005a3416,0x55e8b878,noise(i+30))));c.drawPath(path,p);
            line(c,x,300,near,452,tone(0xcc3a1e0c),2);line(c,x+2,300,near+3,452,tone(0x44ffdca0),1.4f);
            for(int k=0;k<3;k++){float t=noise(i*7+k),a=noise(i*3+k+60),y=304+t*120,sx=x+62*a+(near+104*a-x-62*a)*t;curve(c,sx,y,sx+(sx-500)*.03f,y+10,sx+(sx-500)*.07f,y+22+t*16,tone(0x55401e0c),1.2f);}
            float cut=.3f+noise(i+77)*.5f,y=300+152*cut,cx=x+(near-x)*cut;line(c,cx,y,cx+62+42*cut,y,tone(0xaa3a1e0c),1.8f);
        }
        shader(new LinearGradient(0,298,0,330,0x99140a06,0x00140a06,Shader.TileMode.CLAMP));c.drawRect(left-10,298,right+10,332,p);p.setShader(null);
        wood(c,left-10,300,874,300,9,0xff8a5a30);
        // What comes in by the window and the door.
        soft(7);p.setColor(lit?0x38ffd090:0x77ffb878);path.rewind();path.moveTo(436,336);path.lineTo(556,336);path.lineTo(530,412);path.lineTo(382,412);path.close();c.drawPath(path,p);
        path.rewind();path.moveTo(884,302);path.lineTo(980,302);path.lineTo(960,400);path.lineTo(812,400);path.close();c.drawPath(path,p);soft(0);
    }
    /** The beam and the thatch over the room. */
    private void roof(Canvas c){
        path.rewind();path.addRect(left-10,top-10,right+10,46,Path.Direction.CW);edge=path;form(c,0xff5a3a1c,0,0);
        for(int row=0;row<3;row++)for(float x=left-20+row*9;x<right+20;x+=19)leaf(c,x,row*13-16,82+noise((int)x+row*50)*18,(row==2?33:42)+noise((int)x+row)*(row==2?7:12),15,mix(row==2?0xffc49a52:0xff9a7438,0xffe0bc70,noise((int)x*3+row)*.5f),1);
        wood(c,left-20,50,right+20,48,20,0xffa06a38);
        for(float x=left+30;x<right;x+=118){wood(c,x,60,x+(x-500)*.07f,2,15,0xff8a5a30);for(int i=0;i<3;i++)line(c,x-10+i*5,42,x-4+i*5,60,tone(ROPE),3);}
        shader(new LinearGradient(0,top,0,54,0x99140a06,0x22140a06,Shader.TileMode.CLAMP));c.drawRect(left-10,top-10,right+10,54,p);p.setShader(null);
    }

    // ---- the pieces

    /** Without a bed he sleeps on leaves. */
    private void leaves(Canvas c){
        soft(8);p.setShader(null);p.setColor(0x77140a06);box.set(74,338,372,396);c.drawOval(box,p);soft(0);
        for(int i=0;i<54;i++){float t=i/53f,a=noise(i*3)*(float)Math.PI*2,r=(float)Math.sqrt(noise(i*5+1))*(1-t*.25f),x=222+r*122*(float)Math.cos(a),y=364-t*16+r*20*(float)Math.sin(a);leaf(c,x,y,noise(i+9)*360,40+noise(i)*16,15,mix(i%3==0?0xffa99a4c:i%3==1?0xff8a7a3a:0xff7a8a3e,0xffd0b060,noise(i+4)*.5f),1);}
    }
    private void bed(Canvas c){
        soft(8);p.setShader(null);p.setColor(0x88140a06);box.set(56,372,394,410);c.drawOval(box,p);soft(0);
        wood(c,362,306,362,362,14,0xff7a4c26);wood(c,86,250,86,372,15,0xff7a4c26);
        // The head board, the mattress of grass and the pillow.
        path.rewind();path.moveTo(70,266);path.lineTo(88,250);path.lineTo(88,340);path.lineTo(70,362);path.close();edge=path;form(c,0xffa5713e,4,1.3f);
        path.rewind();path.moveTo(92,306);path.lineTo(362,306);path.lineTo(384,340);path.lineTo(384,362);path.lineTo(72,362);path.lineTo(72,340);path.close();edge=path;form(c,0xffdcc080,7,1.4f);
        for(int i=0;i<30;i++){float x=76+i*10.4f;line(c,x,344+i%3*3,x+3,358,tone(0x88906a30),1.4f);}
        shape(86,324,96,304,122,298,152,304,160,322,150,338,112,340,90,336);form(c,0xfff2e6cc,8,1.4f);curve(c,100,312,112,320,104,332,tone(0x88a08860),1.8f);curve(c,146,308,140,320,148,330,tone(0x88a08860),1.8f);
        // The blanket, turned back at the top and hanging over the side.
        path.rewind();path.moveTo(176,303);path.cubicTo(230,296,310,300,364,304);path.lineTo(390,340);path.cubicTo(392,356,388,374,384,386);path.cubicTo(350,380,330,392,296,385);path.cubicTo(260,378,220,390,162,383);path.cubicTo(164,366,158,352,162,338);path.close();
        Path blanket=new Path(path);edge=path;form(c,0xffb8402c,10,1.5f);c.save();c.clipPath(blanket);
        for(int i=0;i<5;i++){float x=196+i*42;int color=tone(i%2==0?0xffedd5a0:0xffe0a03c);path.rewind();path.moveTo(x,296);path.lineTo(x-4+i*4,341);path.lineTo(x-5+i*4,392);stroke(c,path,color,8);path.offset(8,0);stroke(c,path,tone(0xff5a1e18),2.4f);path.offset(-16,0);stroke(c,path,tone(0xff5a1e18),2.4f);}
        soft(5);curve(c,150,344,270,336,396,344,0x44fff0c0,6);curve(c,150,354,270,346,396,354,0x55300c08,9);for(int i=0;i<5;i++)curve(c,190+i*46,350,186+i*46,366,192+i*46,394,0x55300c08,6);soft(0);c.restore();
        path.rewind();path.moveTo(170,304);path.lineTo(196,301);path.lineTo(188,340);path.lineTo(184,384);path.lineTo(160,383);path.quadTo(162,356,160,340);path.close();edge=path;form(c,0xfff0dcb0,5,1.4f);
        wood(c,70,366,162,366,12,0xffb67c44);wood(c,70,404,70,260,15,0xffb67c44);wood(c,388,404,388,326,15,0xffb67c44);
        for(int i=0;i<4;i++)line(c,62,358+i*5,78,361+i*5,tone(ROPE),3);
    }
    private void table(Canvas c){
        soft(8);p.setShader(null);p.setColor(0x88140a06);box.set(612,378,866,412);c.drawOval(box,p);soft(0);
        for(int i=0;i<2;i++)wood(c,664+i*142,318,662+i*146,380,12,0xff6e4422);
        for(int i=0;i<2;i++)wood(c,640+i*146,326,632+i*162,404,15,0xff9a6636);wood(c,636,372,792,372,9,0xff8a5a30);
        path.rewind();path.moveTo(650,298);path.lineTo(820,298);path.lineTo(850,328);path.lineTo(620,328);path.close();edge=path;form(c,0xffc48a4c,5,1.5f);
        c.save();c.clipPath(path);for(int i=1;i<4;i++)line(c,650-i*8,298+i*7.6f,820+i*8,298+i*7.6f,tone(0x994a2812),1.5f);for(int i=0;i<12;i++){float x=640+i*53%180,y=302+i*7%24;line(c,x,y,x+26,y,tone(0x55fff0c0),1.2f);}c.restore();
        path.rewind();path.addRect(620,328,850,340,Path.Direction.CW);edge=path;form(c,0xff9a6636,3,1.4f);
        soft(3);p.setColor(0x66301808);box.set(656,306,730,320);c.drawOval(box,p);box.set(744,308,812,324);c.drawOval(box,p);soft(0);
        c.save();c.translate(688,316);c.scale(.98f,.98f);bowl(c);c.restore();
        // His journal, open, with a feather, and a cup of clay.
        c.save();c.translate(772,312);journal(c);c.restore();
        c.save();c.translate(830,322);path.rewind();path.moveTo(-9,-20);path.lineTo(9,-20);path.lineTo(7,0);path.quadTo(0,3,-7,0);path.close();edge=path;form(c,0xff4f8a86,3,1.2f);box.set(-9,-23,9,-17);p.setShader(null);p.setColor(tone(0xff2a3a38));c.drawOval(box,p);c.restore();
        // The stool.
        c.save();c.translate(574,398);soft(5);p.setColor(0x77140a06);box.set(-34,-8,36,10);c.drawOval(box,p);soft(0);
        for(int i=-1;i<2;i++)wood(c,i*17,-34,i*24,i==0?6:1,9,0xff8a5a30);box.set(-31,-50,31,-28);p.setColor(mix(tone(0xffa5713e),INK,.75f));c.drawOval(box,p);path.rewind();path.addOval(-29.4f,-50,29.4f,-32,Path.Direction.CW);edge=path;form(c,0xffc89456,4,1);
        for(int i=0;i<2;i++){box.set(-20+i*9,-46+i*2.6f,20-i*9,-36-i*2.6f);path.rewind();path.addOval(box,Path.Direction.CW);stroke(c,path,tone(0x88643c1c),1.3f);}c.restore();
    }
    private void shelf(Canvas c){
        for(int row=0;row<2;row++){
            float y=150+row*70;
            soft(5);p.setShader(null);p.setColor(0x66140a06);c.drawRect(650,y+6,842,y+22,p);soft(0);
            for(int i=0;i<2;i++){float x=668+i*156;path.rewind();path.moveTo(x-5,y+4);path.lineTo(x+5,y+4);path.lineTo(x+5,y+26);path.quadTo(x-2,y+24,x-5,y+4);path.close();edge=path;form(c,0xff7a4c26,2,1.2f);}
        }
        // Above: jars, the bottle of a letter and a shell. Below: books, scrolls, half a coconut and a jar.
        thing(c,672,150,.92f,0);thing(c,712,150,.7f,1);
        c.save();c.translate(746,150);c.scale(.68f,.68f);glass(c,1.6f,true);c.restore();thing(c,780,150,.8f,2);
        c.save();c.translate(818,144);conch(c);c.restore();
        for(int i=0;i<4;i++)book(c,656+i*12,220,36+i*7%3*4,i);
        for(int i=0;i<3;i++)scroll(c,i==2?737:726+i*22,i==2?199:212);
        path.rewind();path.moveTo(766,202);path.quadTo(782,236,798,202);path.close();edge=path;form(c,0xff7a5230,3,1.3f);box.set(766,198,798,206);p.setShader(null);p.setColor(tone(0xfffbf4e4));c.drawOval(box,p);
        thing(c,822,220,.8f,3);
        for(int row=0;row<2;row++){float y=150+row*70;path.rewind();path.addRect(644,y,848,y+9,Path.Direction.CW);edge=path;form(c,0xffbc8448,2.6f,1.4f);line(c,650,y+2,842,y+2,tone(0x77ffe6b0),1.2f);}
    }
    private void trophies(Canvas c){
        soft(6);p.setShader(null);p.setColor(0x55140a06);box.set(112,92,330,214);c.drawOval(box,p);soft(0);
        c.save();c.translate(268,164);jaw(c,true);c.restore();
        c.save();c.translate(160,142);c.scale(1.12f,1.12f);horns(c);c.restore();
        // A string of shells under them.
        path.rewind();path.moveTo(112,204);path.quadTo(158,240,204,206);stroke(c,path,tone(0xff5a3a1c),2.4f);
        for(int i=0;i<8;i++){float t=(i+.5f)/8,u=1-t,x=u*u*112+2*u*t*158+t*t*204,y=u*u*204+2*u*t*240+t*t*206;if(i%2==0)seashell(c,x,y+7,8.6f);else{path.rewind();path.addCircle(x,y+3,4.6f,Path.Direction.CW);edge=path;form(c,i%4==1?0xffe08a70:0xfff6e8d0,1.8f,1.1f);}}
        for(int i=0;i<2;i++){p.setShader(null);p.setColor(tone(0xff2a2018));c.drawCircle(112+i*92,204+i*2,3.4f,p);}
    }
    private void rug(Canvas c){
        c.save();c.translate(474,386);c.scale(1,.26f);
        soft(9);p.setShader(null);p.setColor(0x88140a06);c.drawCircle(2,14,152,p);soft(0);plait(c);c.restore();
    }
    /** It hangs from the beam, and its light lies over all that is in the room. */
    private void lantern(Canvas c){
        glow(c,398,170,470,0x4dffa840);glow(c,398,150,210,0x66ffc060);
        c.save();c.translate(440,388);c.scale(1,.3f);glow(c,0,0,330,0x44ffc468);c.restore();
        rope(c,4.6f,398,50,399,72,398,92);
        c.save();c.translate(398,88);c.scale(1.24f,1.24f);lamp(c,true);c.restore();
        glow(c,398,146,70,0x77ffe49a);
    }
}
