package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.Random;

/**
 * The painter of the letters, the turtle and the canoe, with the things of SeaArt and the people of FridayArt.
 * A picture is 1000 by 450; a wider window sees more at the sides, so sky, sea and ground go on there.
 */
class SeaScenes extends SeaArt {
    /** What the window shows of it. */
    float left,right,top,bottom,size;
    Random random;
    private final Path leaves=new Path();

    Bitmap paint(int scene,int wide,int high){
        Bitmap picture=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(picture);
        size=Math.max(high/450f,Math.min(wide/1000f,high/412f));
        left=500-wide/2f/size;right=500+wide/2f/size;top=(450-high/size)*.5f;bottom=top+high/size;
        random=new Random(17+scene);
        c.save();c.scale(size,size);c.translate(-left,-top);picture(c,scene);c.restore();
        // Round corners, as those of the panels.
        float r=Math.min(wide*.03f,high*.067f);
        Path corners=new Path();corners.setFillType(Path.FillType.EVEN_ODD);corners.addRect(-2,-2,wide+2,high+2,Path.Direction.CW);corners.addRoundRect(new RectF(0,0,wide,high),r,r,Path.Direction.CW);
        Paint cut=new Paint(Paint.ANTI_ALIAS_FLAG);cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));c.drawPath(corners,cut);
        return picture;
    }
    void picture(Canvas c,int scene){
        switch(scene){
            case BOTTLE->letter(c);
            case TURTLE->night(c);
            case PADDLE->found(c);
            case WRECK->wreck(c);
            case REPAIR->repair(c);
            default->outing(c);
        }
    }
    void sun(float x,float y,float strength,int color,int ambient){
        float l=(float)Math.hypot(x,y);lightX=x/l;lightY=y/l;strong=strength;light=color;day=ambient;
    }

    // ---- the six pictures

    private void letter(Canvas c){
        sun(-.6f,-.8f,.42f,0xffffefc8,0xffffffff);
        sky(c,150,0xff4aa9dc,0xffa8e0ea,0xfffff2d4);glow(c,230,70,210,0xaafff6d8);
        cloud(c,440,50,200,0xfffffaf0);cloud(c,760,78,170,0xfffdf6ee);cloud(c,120,96,130,0xfffff4e6);
        hill(c,800,151,250,44,0xff86b4b4);hill(c,640,151,150,24,0xff9cc4bf);
        sea(c,149,300,0xff2f9cc0,0xff43bccb,0xff8fe2d4,0x99ffffff);
        gull(c,330,92,1);gull(c,392,70,.7f);gull(c,610,104,.6f);
        // The sea runs up from the right; the last wave has left the sand dark.
        path.rewind();path.moveTo(left-10,214);path.cubicTo(220,206,420,226,560,262);path.cubicTo(700,298,860,300,right+10,330);path.lineTo(right+10,bottom+10);path.lineTo(left-10,bottom+10);path.close();
        beach(c,205,450);
        for(int i=0;i<3;i++)grass(c,left+14+i*34,226+i*4,34+i%2*10,0xff5b9a3c);
        palm(c,46,262,236,34,1.05f);thicket(c,left-20,left+124,276,74,0xff2f6b34,0xff69a53c,10);
        // The bottle lies where the sea left it, and its letter is open.
        soft(9);p.setShader(null);p.setColor(0x66583412);path.rewind();path.moveTo(262,400);path.lineTo(560,292);path.lineTo(620,318);path.lineTo(420,420);path.close();c.drawPath(path,p);soft(0);
        soft(7);p.setColor(0x4470e0c0);box.set(360,372,560,404);c.drawOval(box,p);soft(0);
        c.save();c.translate(292,366);c.rotate(64);c.scale(3,3);bold=.8f;glass(c,.8f,false);bold=1;c.restore();
        drift(c,256,398,84,38);drift(c,318,424,104,46);drift(c,420,426,60,14);
        letterOpen(c,722,372);
        // The cork beside it.
        soft(3);p.setColor(0x55583412);box.set(556,398,606,414);c.drawOval(box,p);soft(0);
        c.save();c.translate(580,398);c.rotate(24);path.rewind();path.moveTo(-17,-9);path.lineTo(17,-11);path.quadTo(22,0,17,11);path.lineTo(-17,9);path.quadTo(-21,0,-17,-9);path.close();edge=path;form(c,0xffc08c54,4,1.3f);for(int i=0;i<9;i++){p.setColor(0x99603a18);c.drawCircle(-12+i*29%26,-5+i*7%11,1.2f,p);}c.restore();
        seashell(c,142,404,14);star(c,914,404,18,0xffe07040);seashell(c,470,428,9);crab(c,898,340);
        frame(c,.28f,0xff3a2410);
    }
    /** The parchment: a drawn island, a dotted way and a cross, and lines too small to read. */
    private void letterOpen(Canvas c,float x,float y){
        c.save();c.translate(x,y);c.rotate(-7);c.skew(-.22f,0);
        soft(6);p.setShader(null);p.setColor(0x66583412);path.rewind();path.moveTo(-108,-40);path.lineTo(116,-44);path.lineTo(122,50);path.lineTo(-104,52);path.close();c.drawPath(path,p);soft(0);
        path.rewind();path.moveTo(-108,-50);path.quadTo(-40,-58,0,-52);path.quadTo(60,-46,110,-54);path.quadTo(104,-20,111,4);path.quadTo(106,26,112,44);path.quadTo(40,36,0,44);path.quadTo(-60,50,-110,42);path.quadTo(-103,18,-110,-4);path.quadTo(-104,-28,-108,-50);path.close();
        Path sheet=new Path(path);edge=path;form(c,0xfff4e0b0,9,1.5f);
        c.save();c.clipPath(sheet);soft(8);for(int i=0;i<6;i++){p.setColor(0x33a06a28);c.drawCircle(-100+i*43,i%2==0?-48:42,16+i%3*8,p);}soft(0);
        for(int i=0;i<6;i++){float w=62+i*29%26;path.rewind();path.moveTo(-92,-34+i*12);for(int k=0;k<(int)(w/7);k++)path.quadTo(-90+k*7,-38+i*12-k%3*1.4f,-85+k*7,-34+i*12);stroke(c,path,0xbb6a4426,1.5f);}
        shape(16,-6,24,-26,48,-34,76,-28,92,-10,84,14,62,24,34,18);p.setShader(null);p.setColor(0x44b98a44);c.drawPath(path,p);stroke(c,path,0xdd6a4426,2);
        p.setPathEffect(new android.graphics.DashPathEffect(new float[]{4,5},0));curve(c,30,8,44,-18,70,-4,0xdd8a2a1a,2.2f);p.setPathEffect(null);
        line(c,66,-10,76,2,0xffb8301c,3);line(c,76,-10,66,2,0xffb8301c,3);
        curve(c,44,-14,46,-22,45,-27,0xdd6a4426,1.8f);for(int i=0;i<5;i++)curve(c,45,-27,45+(i-2)*4,-32,45+(i-2)*6,-25+Math.abs(i-2),0xdd6a4426,1.4f);
        curve(c,-20,-52,-16,0,-20,46,0x44805020,2);curve(c,12,-52,9,0,13,44,0x55fff8e0,2.4f);c.restore();
        // Its end still curls, and a stone keeps it down.
        path.rewind();path.moveTo(104,-56);path.quadTo(120,-60,122,-46);path.lineTo(125,40);path.quadTo(122,52,108,46);path.quadTo(112,20,106,0);path.quadTo(110,-30,104,-56);path.close();edge=path;form(c,0xffe6c88c,6,1.4f);
        c.restore();stone(c,x-92,y+44,17,12,0xffa39a88);
    }

    private void night(Canvas c){
        sky(c,186,0xff0a1536,0xff1c3264,0xff3e5c86);
        stars(c,130,170);moon(c,640,70,32);
        for(int i=0;i<3;i++)cloud(c,240+i*330,128-i%2*50,190,0x446a86b8);
        hill(c,190,187,280,42,0xff1c305a);
        sea(c,185,300,0xff24406e,0xff2c4c7c,0xff3c6292,0x66c8dcff);
        for(int i=0;i<90;i++){float t=random.nextFloat(),y=188+t*92,w=(4+t*17)*(.5f+random.nextFloat()),x=640+(random.nextFloat()-.5f)*(26+t*130);line(c,x-w,y,x+w,y,0xbbe8f0ff,1.2f+t*1.4f);}
        path.rewind();path.moveTo(left-10,262);path.cubicTo(240,246,420,276,620,272);path.cubicTo(780,270,900,250,right+10,256);path.lineTo(right+10,bottom+10);path.lineTo(left-10,bottom+10);path.close();
        day=0xff6a7cb4;beach(c,250,450);
        glow(c,560,350,330,0x3ab8ccff);
        sun(.45f,-.9f,.5f,0xffc4d8ff,0xff8c9cc4);
        palm(c,82,316,250,-24,1.05f);thicket(c,left-20,184,334,92,0xff2c5a50,0xff55907a,12);
        // Her way up from the water.
        for(int i=0;i<15;i++){float t=i/14f,x=690-150*t+36*(float)Math.sin(t*3),y=276+t*70,s=.35f+t*.65f;for(int side=-1;side<2;side+=2){curve(c,x+side*30*s,y,x+side*46*s,y+5*s,x+side*34*s,y+11*s,0x88203050,5*s);curve(c,x+side*30*s,y+3*s,x+side*46*s,y+8*s,x+side*34*s,y+14*s,0x55dce8ff,2*s);}}
        // The hollow with the eggs.
        soft(5);p.setShader(null);p.setColor(0x99202a48);box.set(596,336,762,398);c.drawOval(box,p);soft(0);
        box.set(612,342,748,390);shader(new RadialGradient(680,378,80,0xff55526a,0xff24283f,Shader.TileMode.CLAMP));c.drawOval(box,p);p.setShader(null);
        float[] eggs={646,366,672,362,700,364,722,368,658,378,686,376,710,378,672,352,696,352};
        for(int i=0;i<eggs.length;i+=2){float x=eggs[i],y=eggs[i+1];shape(x-13,y,x-9,y-11,x,y-14,x+9,y-11,x+13,y,x+9,y+9,x,y+12,x-9,y+9);form(c,0xfffaf2e0,4,1.1f);}
        day=0xff7486bc;drift(c,640,396,60,15);drift(c,724,396,56,14);drift(c,756,372,30,12);day=0xff98a8d0;
        c.save();c.translate(430,356);soft(8);p.setColor(0x80101830);box.set(-150,-22,140,52);c.drawOval(box,p);soft(0);c.scale(5.3f,5.3f);dots=size*5.3f;bold=.42f;turtle(c,158,.46f,0,false);bold=1;dots=0;c.restore();
        day=0xff7486bc;for(int i=0;i<5;i++)drift(c,300+i*52,430+i%2*5,40,8);sun(-.75f,-.7f,.62f,0xffd4e0ff,0xffa4b0d0);
        // Robinson keeps still behind the grass.
        soft(6);p.setColor(0x80101830);box.set(846,380,960,410);c.drawOval(box,p);soft(0);
        man(c,ROBINSON,WATCHING,SMILE,LOOSE+LOOSE*16,true,892,398,1.2f,true);
        sun(.45f,-.9f,.5f,0xffc4d8ff,0xff8c9cc4);for(int i=0;i<13;i++)grass(c,826+i*15,412+i%3*5,28+i*7%13,i%2==0?0xff4f8d5a:0xff3d7a4e);
        thicket(c,962,right+20,424,104,0xff2c5a50,0xff55907a,12);
        frame(c,.38f,0xff040a1c);
    }
    /** Crouching, both arms round his knees. */
    private static final float[] WATCHING={14,-74,5, 7,-65, 22,-59,38,-40,34,-26, -11,-60,-10,-36,20,-28, 0,-13, 30,-37,38,-10, 22,-33,27,-8, 0,14};

    private void found(Canvas c){
        sun(-.6f,-.75f,.44f,0xffffe6b4,0xfffff4e6);
        sky(c,196,0xff5aa6cc,0xffb4dcd8,0xffffe6b8);glow(c,150,120,240,0x99fff0c0);
        cloud(c,330,54,230,0xfffff4e4);cloud(c,640,96,190,0xffffeeda);cloud(c,110,92,120,0xfffff4e4);
        hill(c,300,197,260,40,0xff8ab0ac);
        sea(c,195,320,0xff3a98b4,0xff5abcc2,0xffa4e2d2,0x99fffbe8);
        path.rewind();path.moveTo(right+10,226);path.cubicTo(800,226,640,246,480,262);path.cubicTo(300,280,130,284,left-10,312);path.lineTo(left-10,bottom+10);path.lineTo(right+10,bottom+10);path.close();
        beach(c,226,450);
        palm(c,936,286,256,-30,1.1f);palm(c,820,258,168,16,.66f);thicket(c,846,right+20,290,104,0xff3b7a3a,0xff7cb548,14);thicket(c,760,860,262,56,0xff3b7a3a,0xff7cb548,11);
        for(int i=0;i<9;i++)grass(c,770+i*30,270+i*3,18+i%3*5,0xff5b9a3c);
        for(int[] s:new int[][]{{66,330,46,32},{128,346,32,22},{30,372,40,24}})stone(c,s[0],s[1],s[2],s[3],0xff9a9284);weed(c,72,312,4);
        // Friday knows the red bands: it is his own.
        cast(c,392,418,90,120,120);cast(c,646,420,90,300,120);
        man(c,FRIDAY,CARRYING,CALM,GRIP+GRIP*16,false,388,420,1.42f,false);
        man(c,ROBINSON,ASKING,CALM,LOOSE+OPEN*16,false,650,422,1.42f,true);
        c.save();c.translate(388+1.42f*-26,420-1.42f*84);c.rotate(-19);c.scale(2.05f,2.3f);c.translate(-42,0);bold=.55f;oar(c,2);bold=1;c.restore();
        grip(c,FRIDAY,CARRYING,FAR_ARM,GRIP,388,420,1.42f,false);grip(c,FRIDAY,CARRYING,NEAR_ARM,GRIP,388,420,1.42f,false);
        // The other half still sticks in the sand.
        soft(5);p.setShader(null);p.setColor(0x66583412);path.rewind();path.moveTo(520,424);path.lineTo(616,400);path.lineTo(622,410);path.lineTo(540,434);path.close();c.drawPath(path,p);soft(0);
        c.save();c.translate(506,352);c.rotate(68);c.scale(1.9f,2.2f);bold=.6f;oar(c,1);bold=1;c.restore();drift(c,541,432,44,20);
        rope(c,7,150,404,196,384,262,396,268,420,226,430,204,410,250,392,318,402);
        seashell(c,776,414,13);seashell(c,94,424,10);star(c,868,392,16,0xffe07040);
        frame(c,.32f,0xff3a2410);
    }
    /** Friday holds the blade before him; Robinson opens his hand toward it. */
    private static final float[] CARRYING={11,-148,7, 5,-140, 21,-135,38,-112,56,-110, -16,-134,-30,-108,-4,-93, 0,-94, 15,-51,22,-10, -9,-50,-17,-11, -10,-6};
    private static final float[] ASKING={11,-149,3, 5,-140, 20,-135,28,-108,18,-88, -17,-134,-4,-108,34,-112, 0,-94, 15,-51,23,-10, -9,-50,-19,-11, 0,-8};

    private void wreck(Canvas c){
        sun(-.55f,-.8f,.44f,0xfffff0cc,0xfff0f0ea);
        sky(c,186,0xff4a6a86,0xff93b0b8,0xffe8dcbc);
        for(int i=0;i<9;i++)cloud(c,30+i*125,44+i*41%60,250,i%3==0?0xdd6f8496:i%3==1?0xcc8fa2ac:0xccbcc6c4);
        glow(c,260,150,230,0xaafff2cc);beam(c,240,20,330,240,60);beam(c,330,10,520,280,80);
        hill(c,760,187,260,48,0xff6a8a92);
        sea(c,185,320,0xff3c7f94,0xff5aa4a8,0xffa0d4c4,0x99ffffff);
        for(int i=0;i<5;i++){float y=206+i*13;path.rewind();path.moveTo(left-10,y);for(int k=0;k<14;k++)path.quadTo(left+k*80+20,y-7-i*1.6f,left+70+k*80,y+(k%3-1)*2);soft(1.2f);stroke(c,path,0x4cf4fffa,2+i*.7f);soft(0);}
        path.rewind();path.moveTo(left-10,270);path.cubicTo(200,262,420,288,600,280);path.cubicTo(760,272,900,250,right+10,252);path.lineTo(right+10,bottom+10);path.lineTo(left-10,bottom+10);path.close();
        beach(c,252,450);
        for(int[] s:new int[][]{{905,290,60,44},{972,310,50,36},{838,306,34,24},{26,316,54,38},{88,332,30,20}})stone(c,s[0],s[1],s[2],s[3],0xff8a857c);
        weed(c,896,262,5);weed(c,20,296,4);
        soft(9);p.setShader(null);p.setColor(0x77402a14);box.set(220,350,800,424);c.drawOval(box,p);soft(0);
        c.save();c.translate(496,372);c.rotate(3);c.scale(5.5f,5.5f);bold=.45f;dots=size*5.5f;canoe(c,-9,.33f,true,false);canoe(c,-9,.33f,true,true);bold=1;dots=0;c.restore();
        for(int i=0;i<6;i++)drift(c,250+i*88,388+i%2*9+Math.max(0,2-i)*3,74,17+i%3*4);
        weed(c,270,302,4.4f);weed(c,560,330,3.6f);
        // Planks of it, and the cord that held the bow.
        for(int i=0;i<3;i++){float x=782+i*46,y=386+i%2*22;soft(4);p.setColor(0x66402a14);box.set(x-44,y+2,x+48,y+16);c.drawOval(box,p);soft(0);wood(c,x-42,y+8-i*4,x+42,y-9+i*7,14,0xffa08e74);}
        rope(c,7,96,412,150,384,214,400,226,428,176,440,150,416,204,396,240,420);
        gullStanding(c,286,275);crab(c,690,428);seashell(c,424,434,11);
        frame(c,.42f,0xff1c2026);
    }

    private void repair(Canvas c){
        sun(-.55f,-.85f,.42f,0xffffeec4,0xffffffff);
        sky(c,200,0xff58b0de,0xffaee0ea,0xfffff2d0);
        cloud(c,220,58,200,0xfffffaf2);cloud(c,700,46,240,0xfffffaf2);cloud(c,470,104,150,0xfffff6ea);
        hill(c,590,201,240,34,0xff94bcb8);
        sea(c,199,310,0xff2f9cc0,0xff4fc4cf,0xff9ae6d8,0x99ffffff);
        path.rewind();path.moveTo(left-10,256);path.cubicTo(240,244,420,264,600,262);path.cubicTo(760,260,900,248,right+10,250);path.lineTo(right+10,bottom+10);path.lineTo(left-10,bottom+10);path.close();
        beach(c,248,450);
        palm(c,62,300,270,20,1.1f);palm(c,944,300,262,-26,1.08f);palm(c,866,274,170,-10,.66f);
        thicket(c,left-20,120,304,86,0xff3f7f3c,0xff84b84a,14);thicket(c,884,right+20,302,86,0xff3f7f3c,0xff84b84a,14);
        soft(9);p.setShader(null);p.setColor(0x66402a14);box.set(220,372,790,428);c.drawOval(box,p);soft(0);
        // They work on the far side, and the boat lies on two logs.
        man(c,FRIDAY,SEWING,SMILE,GRIP+GRIP*16,false,398,398,1.36f,false);
        man(c,ROBINSON,STRIKING,LAUGH,GRIP+FLAT*16,false,650,398,1.36f,true);
        for(int i=0;i<2;i++){float x=360+i*280;wood(c,x-34,418,x+30,396,27,0xff8a5f3a);box.set(x-47,405,x-23,431);p.setColor(mix(0xff8a5f3a,INK,.75f));c.drawOval(box,p);box.inset(1.8f,1.8f);p.setColor(0xffd2a972);c.drawOval(box,p);box.inset(5,5);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);p.setColor(0x99643c1c);c.drawOval(box,p);p.setStyle(Paint.Style.FILL);}
        c.save();c.translate(500,400);c.scale(5.2f,4.9f);bold=.45f;dots=size*5.2f;canoe(c,3,.3f,false,false);canoe(c,3,.3f,false,true);bold=1;dots=0;c.restore();
        mallet(c);grip(c,ROBINSON,STRIKING,FAR_ARM,GRIP,650,398,1.36f,true);
        // The cord goes from his hands to the new planks.
        float hx=398+1.36f*SEWING[NEAR_ARM+4],hy=398+1.36f*SEWING[NEAR_ARM+5],fx=398+1.36f*SEWING[FAR_ARM+4],fy=398+1.36f*SEWING[FAR_ARM+5];
        rope(c,4.4f,hx+4,hy+4,(hx+fx)/2,hy+26,fx,fy);rope(c,4.4f,fx,fy,fx+20,fy+20,fx+8,346);
        grip(c,FRIDAY,SEWING,NEAR_ARM,GRIP,398,398,1.36f,false);grip(c,FRIDAY,SEWING,FAR_ARM,GRIP,398,398,1.36f,false);
        // Pitch in a pot over a small fire, planks and a coil of cord.
        c.save();c.translate(874,414);c.scale(2,2);bold=.5f;hearth(c,false);c.restore();fire(c,874,400,40,50,1.2f);c.save();c.translate(874,414);c.scale(2,2);hearth(c,true);c.restore();
        for(int side=-1;side<2;side+=2)wood(c,874+side*46,420,874-side*5,318,6,0xff7a5338);line(c,874,326,874,350,0xff3a2a1a,3);
        bold=1;c.save();c.translate(874,386);c.scale(.95f,.8f);jar(c,0xff4a4440);c.restore();
        for(int i=0;i<3;i++)wood(c,96+i*10,424-i*13,270-i*8,414-i*12,13,i%2==0?0xffcf9450:0xffdcae6c);
        for(int i=0;i<4;i++){box.set(716+i*7,410+i*3,780-i*7,433-i*3);Path coil=new Path();coil.addOval(box,Path.Direction.CW);rope(c,coil,5);}
        frame(c,.30f,0xff2a2010);
    }
    private static final float[] SEWING={12,-146,11, 5,-138, 20,-133,36,-112,52,-96, -16,-132,-22,-106,12,-92, 0,-92, 15,-50,20,-10, -11,-49,-21,-11, 0,0};
    private static final float[] STRIKING={8,-147,-4, 3,-139, 20,-135,46,-142,52,-170, -17,-134,-14,-106,22,-90, 0,-94, 15,-50,22,-10, -9,-50,-17,-11, 0,4};
    private void mallet(Canvas c){
        float x=650-1.36f*STRIKING[FAR_ARM+4],y=398+1.36f*STRIKING[FAR_ARM+5];
        c.save();c.translate(x,y);c.rotate(-34);wood(c,0,26,0,-52,7,0xffb97a40);wood(c,-22,-54,22,-54,24,0xff8a5a30);for(int side=-1;side<2;side+=2)line(c,side*15,-65,side*15,-43,0xffd8b46c,3);c.restore();
    }

    private void outing(Canvas c){
        sun(-.7f,-.7f,.5f,0xffffe8b0,0xfffff8ea);
        sky(c,192,0xff3f9ad0,0xff9adbe6,0xffffe9b8);glow(c,176,110,260,0xccfff2c0);p.setColor(0xfffffbe0);c.drawCircle(176,104,27,p);
        cloud(c,440,50,220,0xfffffaf0);cloud(c,760,82,190,0xfffff4e2);cloud(c,950,44,160,0xfffffaf0);
        hill(c,812,193,300,62,0xff5f9a8c);hill(c,640,193,150,28,0xff84b4a8);
        for(int i=0;i<6;i++){float x=758+i*17,y=136+Math.abs(i-2.4f)*3.4f,h=13+i*5%7;curve(c,x,y+3,x+1,y-h*.5f,x+3,y-h,0xff4a7a70,1.6f);for(int k=0;k<5;k++)curve(c,x+3,y-h,x+3+(k-2)*4,y-h-5,x+3+(k-2)*5.4f,y-h+1+Math.abs(k-2),0xff3f806a,1.5f);}
        sea(c,191,450,0xff2f94c4,0xff2aa6c4,0xff1f7fae,0x99ffffff);
        for(int i=0;i<70;i++){float t=random.nextFloat(),y=194+t*130,w=(3+t*16)*(.5f+random.nextFloat()),x=176+(random.nextFloat()-.5f)*(40+t*190);line(c,x-w,y,x+w,y,0xccfff3c4,1.2f+t*1.6f);}
        swell(c,0);
        gull(c,560,84,1.1f);gull(c,626,112,.8f);gull(c,346,70,.8f);
        // The first of them is far, the last one near.
        leaping(c,930,246,.72f,-14,true);
        leaping(c,48,312,.95f,-20,false);
        c.save();c.translate(478,372);c.scale(4.8f,5);bold=.45f;dots=size*4.8f;canoe(c,-5,.27f,false,false);bold=1;c.restore();
        man(c,ROBINSON,ROWING,LAUGH,GRIP+GRIP*16,true,346,384,1.26f,false);man(c,FRIDAY,ROWING,LAUGH,GRIP+GRIP*16,true,524,376,1.26f,false);
        c.save();c.translate(478,372);c.scale(4.8f,5);bold=.45f;canoe(c,-5,.27f,false,true);bold=1;dots=0;c.restore();
        for(int i=0;i<2;i++){
            float x=i==0?346:524,y=i==0?384:376;c.save();c.translate(x+1.26f*56,y-1.26f*102);c.rotate(117);c.scale(1.86f,1.9f);bold=.6f;oar(c,0);bold=1;c.restore();
            grip(c,i==0?ROBINSON:FRIDAY,ROWING,NEAR_ARM,GRIP,x,y,1.26f,false);grip(c,i==0?ROBINSON:FRIDAY,ROWING,FAR_ARM,GRIP,x,y,1.26f,false);
        }
        // The water hides the foot of the boat and the blades.
        path.rewind();path.moveTo(left-10,398);path.cubicTo(140,388,220,380,300,384);path.cubicTo(420,390,560,382,700,366);path.cubicTo(800,360,900,380,right+10,374);path.lineTo(right+10,460);path.lineTo(left-10,460);path.close();
        shader(new LinearGradient(0,362,0,450,new int[]{0xd02aa2c4,0xf02390ba,0xff1a6f9e},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
        soft(1.6f);path.rewind();path.moveTo(196,390);path.cubicTo(260,380,330,388,420,388);path.cubicTo(560,386,660,372,768,360);stroke(c,path,0xddf4ffff,5);path.offset(-14,11);stroke(c,path,0x88d8fbff,4);path.offset(-22,13);stroke(c,path,0x55d8fbff,4);soft(0);
        for(int i=0;i<2;i++){c.save();c.translate(i==0?316:494,i==0?392:386);c.scale(.62f,.5f);spray(c,4+i);c.restore();}
        c.save();c.translate(752,366);c.scale(.8f,.55f);spray(c,9);c.restore();
        for(int i=0;i<60;i++){float t=random.nextFloat(),y=396+t*50,w=(10+t*22)*(.5f+random.nextFloat()),x=left+random.nextFloat()*(right-left);line(c,x-w,y,x+w,y,i%3==0?0x330a3a5a:0x77e8fbff,1.4f+t*1.6f);}
        leaping(c,922,408,1.45f,-24,true);
        frame(c,.26f,0xff0a2438);
    }
    /** Both hands on the paddle. */
    private static final float[] ROWING={14,-104,3, 8,-95, 24,-89,42,-82,53,-96, -10,-90,2,-64,36,-62, 0,-44, 40,-47,46,-9, 34,-42,33,-9, 0,0};
    /** A dolphin over its splash; x, y is where it left the water. */
    private void leaping(Canvas c,float x,float y,float size,float turn,boolean toLeft){
        c.save();c.translate(x,y);c.scale(toLeft?-size:size,size);if(toLeft)lightX=-lightX;
        soft(3);p.setShader(null);p.setColor(0x66105a80);box.set(-30,-6,90,10);c.drawOval(box,p);soft(0);
        c.save();c.translate(38,-52);c.rotate(turn);dolphin(c);c.restore();
        for(int i=0;i<9;i++){p.setColor(0xddffffff);c.drawCircle(-14+i*3.2f,-34+i*4.6f,2.2f-i%3*.5f,p);}
        c.save();c.translate(-26,2);c.scale(.62f,.62f);spray(c,(int)x);c.restore();
        if(toLeft)lightX=-lightX;c.restore();
    }
    /** Long waves with a light back. */
    private void swell(Canvas c,int more){
        for(int i=0;i<7+more;i++){
            float y=222+i*i*4.4f+i*8;path.rewind();path.moveTo(left-20,y);
            for(int k=0;k<9;k++){float w=(right-left+40)/9,x=left-20+k*w;path.quadTo(x+w*.4f,y-(4+i*2.2f)*(.6f+noise(i*9+k)*.8f),x+w,y+(noise(i+k*5)-.5f)*6);}
            soft(1+i*.3f);stroke(c,path,0x55e8fbff,1.6f+i*.8f);c.save();c.translate(0,4+i*1.6f);stroke(c,path,0x33083a5c,3+i*1.4f);c.restore();soft(0);
        }
    }
    /** The sand inside the last path, with the foam before it. */
    private void beach(Canvas c,float from,float to){
        Path sand=new Path(path);boolean dark=(day&255)<200;
        for(int i=0;i<3;i++){c.save();c.translate(0,-15+i*7);soft(2);stroke(c,sand,tone(i==1?0x88bdf0e4:0xddffffff),i==1?9:5);soft(0);c.restore();}
        shader(new LinearGradient(0,from,0,to,tone(0xfff3dda6),tone(0xffe2b974),Shader.TileMode.CLAMP));c.drawPath(sand,p);p.setShader(null);
        c.save();c.clipPath(sand);soft(9);stroke(c,sand,tone(0x99b58a50),36);soft(0);ripples(c,from+24,450,dark?0x33101c38:0x33a87838,dark?0x33c8dcff:0x55fff3cc);c.restore();
    }
    void gull(Canvas c,float x,float y,float size){
        for(int coat=0;coat<2;coat++){int color=coat==0?0xff4a5a66:0xfffdfdfa;float w=(coat==0?5:3)*size;curve(c,x,y,x-9*size,y-12*size,x-26*size,y-6*size,color,w);curve(c,x,y,x+9*size,y-13*size,x+25*size,y-9*size,color,w);}
        line(c,x-24*size,y-6.6f*size,x-28*size,y-5*size,0xff2a3038,2.4f*size);line(c,x+23*size,y-9.4f*size,x+27*size,y-8.4f*size,0xff2a3038,2.4f*size);
    }
    /** A gull that rests; x, y is where it stands. */
    private void gullStanding(Canvas c,float x,float y){
        c.save();c.translate(x,y);for(int i=0;i<2;i++)line(c,-3+i*7,0,-2+i*6,-12,0xffd8862a,2.4f);
        shape(-34,-16,-20,-28,-2,-34,8,-44,18,-46,24,-39,20,-30,18,-18,6,-10,-10,-10);form(c,0xfffbfaf4,5,1.3f);
        shape(-38,-17,-22,-29,-4,-31,6,-24,-4,-16,-20,-14);form(c,0xffa4b0b8,4,1.1f);line(c,-38,-17,-24,-18,0xff2a3038,3);
        shape(23,-41,34,-38,33,-35,23,-36);form(c,0xffe8a030,1.4f,1);p.setShader(null);p.setColor(0xff17100b);c.drawCircle(17,-40,1.9f,p);c.restore();
    }

    // ---- small things of the household, for the picture of the hut and for the room

    /** An open journal with a feather: 76 wide, its middle at 0,0. */
    void journal(Canvas c){
        path.rewind();path.moveTo(-30,-9);path.quadTo(-14,-14,0,-8);path.quadTo(14,-14,30,-9);path.lineTo(38,8);path.quadTo(18,3,0,9);path.quadTo(-18,3,-38,8);path.close();edge=path;form(c,0xfff6e6bc,3,1.4f);line(c,0,-8,0,8,tone(0xaa7a5428),1.6f);
        for(int side=-1;side<2;side+=2)for(int i=0;i<4;i++)curve(c,side*6,-5+i*3.2f,side*16,-8+i*3.4f,side*(26+i),-5.4f+i*3.2f,tone(0x99785430),1);
        curve(c,8,2,26,-14,34,-40,tone(0xff6a4a28),1.6f);shape(18,-8,20,-24,32,-46,40,-52,38,-34,28,-14);form(c,0xfff4f0e6,3,1.1f);curve(c,10,1,24,-14,38,-48,tone(0x99806a50),1.2f);
    }
    void thing(Canvas c,float x,float y,float size,int color){c.save();c.translate(x,y);c.scale(size,size);jar(c,new int[]{0xffb8623a,0xff4f8a86,0xffd0a050,0xff8a4a34}[color]);c.restore();}
    /** Its back toward us, 11 wide. */
    void book(Canvas c,float x,float y,float high,int color){
        path.rewind();path.addRect(x,y-high,x+11,y,Path.Direction.CW);edge=path;form(c,new int[]{0xff8a3426,0xff2f5a6a,0xffb88a3a,0xff4a6a3a}[color&3],2.4f,1.2f);
        line(c,x+2.6f,y-high*.78f,x+8.4f,y-high*.78f,tone(0xffe8c870),1.6f);line(c,x+2.6f,y-high*.3f,x+8.4f,y-high*.3f,tone(0xffe8c870),1.6f);
    }
    /** The end of a rolled letter. */
    void scroll(Canvas c,float x,float y){
        path.rewind();path.addCircle(x,y,9.6f,Path.Direction.CW);edge=path;form(c,0xfff0dcae,3,1.3f);curve(c,x-4,y+1,x-1,y-6,x+4,y-1,tone(0xffa07a44),1.5f);curve(c,x+4,y-1,x+3,y+5,x-2,y+3,tone(0xffa07a44),1.5f);
    }
    void conch(Canvas c){
        shape(-20,4,-16,-10,-4,-18,8,-14,20,-16,15,-4,18,5,0,6);form(c,0xfff2c8a4,5,1.3f);shape(-12,3,-6,-6,6,-6,10,2,0,5);form(c,0xffe88a78,3,.9f);for(int i=0;i<3;i++)curve(c,6+i*4,-14,9+i*3,-9,7+i*4,-4,tone(0x99a06040),1.3f);
    }
    /** The jaw of a shark, 90 high, with two spears behind it. */
    void jaw(Canvas c,boolean spears){
        if(spears)for(int side=-1;side<2;side+=2){c.save();c.rotate(side*58);wood(c,0,84,0,-74,6,0xffa5713e);shape(-6,-74,-8,-84,0,-102,8,-84,6,-74);form(c,0xffb8c0c0,2.6f,1.3f);for(int i=0;i<3;i++)line(c,-4,-68+i*4,4,-70+i*4,tone(ROPE),2.6f);c.restore();}
        path.rewind();path.setFillType(Path.FillType.EVEN_ODD);path.addOval(-44,-46,44,46,Path.Direction.CW);path.addOval(-31,-30,31,33,Path.Direction.CW);edge=path;form(c,0xfff0e6d0,5,1.5f);path.setFillType(Path.FillType.WINDING);
        for(int i=0;i<22;i++){float a=i*360/22f+8;if(Math.abs(Math.sin(Math.toRadians(a)))<.22)continue;c.save();c.translate(round(0,32,a,true),round(1,32.5f,a,false));c.rotate(a+90);path.rewind();path.moveTo(-4.6f,-1);path.lineTo(0,11);path.lineTo(4.6f,-1);path.close();edge=path;form(c,0xfffffcf4,1.6f,1);c.restore();}
    }
    /** A round rug, plaited of strips of cloth: 326 wide, seen from right above. */
    void plait(Canvas c){
        int[] rings={0xffb8402c,0xffedd5a0,0xff3f6f82,0xffe0a03c,0xffb8402c,0xffedd5a0,0xff7c2a1a};
        for(int coat=0;coat<2;coat++)for(int i=0;i<36;i++){float a=i*10,r=coat==0?163:161;line(c,round(0,146,a,true),round(0,146,a,false),round(0,r,a+1.5f,true),round(0,r,a+1.5f,false),tone(coat==0?0xff8a6430:0xffedd5a0),coat==0?5:3);}
        for(int i=0;i<rings.length;i++){float r=150-i*21;p.setShader(null);p.setColor(mix(tone(rings[i]),INK,.7f));c.drawCircle(0,0,r,p);p.setColor(tone(rings[i]));c.drawCircle(0,0,r-2,p);
            for(int k=0;k<44-i*5;k++){float a=k*360f/(44-i*5);line(c,round(0,r-4,a,true),round(0,r-4,a,false),round(0,r-18,a+5,true),round(0,r-18,a+5,false),mix(tone(rings[i]),INK,.32f)&0xffffff|0x99000000,2.6f);}}
        shader(new LinearGradient(-150,-150,150,150,0x33ffe8b0,0x44200c08,Shader.TileMode.CLAMP));c.drawCircle(0,0,150,p);p.setShader(null);
    }

    // ---- sky, sea and plants, as in FridayScenes

    void sky(Canvas c,float horizon,int high,int middle,int low){
        shader(new LinearGradient(0,Math.min(top,0),0,horizon,new int[]{high,middle,low},new float[]{0,.62f,1},Shader.TileMode.CLAMP));c.drawRect(left-10,top-10,right+10,460,p);p.setShader(null);
    }
    void stars(Canvas c,int n,float low){
        for(int i=0;i<n;i++){
            float x=left+random.nextFloat()*(right-left),y=top+random.nextFloat()*(low-top);
            p.setShader(null);p.setColor((int)((1-Math.max(0,y)/low*.7f)*(120+random.nextInt(135)))<<24|(i%5==0?0xffe2b8:i%5==1?0xbcd4ff:0xffffff));c.drawCircle(x,y,.6f+random.nextFloat()*1.1f,p);
            if(i%19==0)twinkle(c,x,y,2.2f);
        }
    }
    void twinkle(Canvas c,float x,float y,float r){
        glow(c,x,y,r*4,0x66c8dcff);p.setColor(0xffffffff);c.drawCircle(x,y,r*.7f,p);line(c,x-r*2,y,x+r*2,y,0x99ffffff,.8f);line(c,x,y-r*2,x,y+r*2,0x99ffffff,.8f);
    }
    void moon(Canvas c,float x,float y,float r){
        glow(c,x,y,r*5,0x55b8ccff);glow(c,x,y,r*2.2f,0x88dce8ff);shader(new RadialGradient(x-r*.3f,y-r*.3f,r*1.5f,0xfffffbea,0xffc8d0e0,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);p.setShader(null);
        p.setColor(0x338090a8);c.drawCircle(x-r*.3f,y-r*.1f,r*.22f,p);c.drawCircle(x+r*.35f,y+r*.3f,r*.16f,p);c.drawCircle(x+r*.1f,y-r*.5f,r*.13f,p);
    }
    void cloud(Canvas c,float x,float y,float wide,int color){
        soft(wide*.045f);
        for(int i=0;i<9;i++){float t=i/8f*2-1,h=wide*.13f*(1.15f-t*t)*(1+.3f*(i*5%3-1)),w=wide*.15f;
            p.setShader(null);p.setColor(mix(color,color&0xff000000|0x9ab4c8,.18f)&0xffffff|(color>>>25)<<24);box.set(x+t*wide*.5f-w,y-h*.5f,x+t*wide*.5f+w,y+h*.6f);c.drawOval(box,p);
            p.setColor(color&0xffffff|(color>>>24)*7/10<<24);box.offset(-wide*.01f,-h*.24f);c.drawOval(box,p);
        }
        soft(0);
    }
    void hill(Canvas c,float x,float y,float wide,float high,int color){
        path.rewind();path.moveTo(x-wide*.6f,y+1);path.cubicTo(x-wide*.4f,y-high*.4f,x-wide*.25f,y-high,x-wide*.05f,y-high);path.cubicTo(x+wide*.12f,y-high,x+wide*.16f,y-high*.55f,x+wide*.3f,y-high*.5f);path.cubicTo(x+wide*.42f,y-high*.46f,x+wide*.5f,y-high*.1f,x+wide*.62f,y+1);path.close();
        path.computeBounds(box,true);shader(new LinearGradient(0,box.top,0,box.bottom,mix(color,0xffffffff,.10f),color,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
    }
    void sea(Canvas c,float from,float to,int far,int middle,int near,int glint){
        shader(new LinearGradient(0,from,0,to,new int[]{far,middle,near},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawRect(left-10,from,right+10,460,p);p.setShader(null);
        for(int i=0;i<150;i++){float t=random.nextFloat();t*=t;float y=from+2+t*(to-from),w=(3+t*26)*(.5f+random.nextFloat()),x=left+random.nextFloat()*(right-left);line(c,x-w,y,x+w,y,i%3==0?0x2a0a3a5a:glint&0xffffff|(int)((glint>>>24)*(.3f+.6f*random.nextFloat()))<<24,.8f+t*2);}
    }
    void ripples(Canvas c,float from,float to,int dark,int bright){
        for(int i=0;i<90;i++){
            float t=random.nextFloat(),y=from+t*(to-from),x=left+random.nextFloat()*(right-left),w=(6+t*22)*(.5f+random.nextFloat());
            curve(c,x-w,y,x,y-2-t*2,x+w,y+1,i%2==0?dark:bright,1+t*1.4f);
            if(i%2==0){p.setColor(dark);c.drawCircle(x+w,y+4,.8f+t*1.4f,p);}
        }
    }
    /** What a man by the fire throws away from it. */
    void cast(Canvas c,float x,float y,float long_,float fx,float fy){
        float d=Math.signum(x-fx);
        soft(6);p.setShader(null);p.setColor(0x70100a10);path.rewind();path.moveTo(x-26*d,y-5);path.quadTo(x+long_*.5f*d,y-16,x+long_*d,y+(y-fy)*.2f-8);path.quadTo(x+long_*.6f*d,y+13,x-26*d,y+9);path.close();c.drawPath(path,p);soft(0);
    }
    void frame(Canvas c,float strength,int color){
        float w=right-left,h=bottom-top;
        c.save();c.translate(500,(top+bottom)/2);c.scale(w*.62f,h*.66f);shader(new RadialGradient(0,0,1,new int[]{color&0xffffff,color&0xffffff,color&0xffffff|(int)(strength*255)<<24},new float[]{0,.62f,1},Shader.TileMode.CLAMP));c.drawRect(-2,-2,2,2,p);p.setShader(null);c.restore();
    }
    /** A flat pointed leaf with its rib, for the many. */
    void blade(Canvas c,float x,float y,float angle,float length,float wide,int color){
        c.save();c.translate(x,y);c.rotate(angle);path.rewind();path.moveTo(0,0);path.quadTo(length*.45f,-wide*.8f,length,0);path.quadTo(length*.45f,wide*.8f,0,0);path.close();
        color=tone(color);p.setShader(null);p.setColor(color);c.drawPath(path,p);
        path.rewind();path.moveTo(0,0);path.quadTo(length*.45f,wide*.8f,length,0);path.close();p.setColor(mix(color,0xff0a1c14,.26f));c.drawPath(path,p);
        line(c,length*.06f,0,length*.86f,0,lit(color,.5f)&0xffffff|0x99000000,Math.max(.6f,wide*.05f));c.restore();
    }
    /** Bushes of broad leaves side by side, dark at the foot and light at the top. */
    void thicket(Canvas c,float from,float to,float y,float high,int dark,int bright,float step){
        soft(high*.05f);p.setShader(null);path.rewind();path.moveTo(from,y+high*.04f);
        float wide=high*.5f;
        for(float x=from;x<to;x+=wide)path.quadTo(x+wide*.25f,y-high*(.6f+random.nextFloat()*.3f),Math.min(to,x+wide),y-high*(.44f+random.nextFloat()*.16f));
        path.lineTo(to,y+high*.04f);path.close();p.setColor(tone(mix(dark,0xff10261c,.25f)));c.drawPath(path,p);soft(0);
        for(int row=2;row>=0;row--)for(float x=from;x<=to;x+=step*2.2f){
            // One plant: its leaves come from one place, the longest in the middle.
            float t=row/2f,at=x+random.nextFloat()*step*2,h=y-high*(t*.5f+random.nextFloat()*.08f),l=high*(.34f+random.nextFloat()*.16f);
            int n=6+random.nextInt(3);
            for(int i=0;i<n;i++){
                float side=(i/2+.6f)/(n/2f)*(i%2==0?-1:1),turn=(random.nextFloat()-.5f)*14;
                blade(c,at,h,-90+side*84+turn,l*(1.12f-Math.abs(side)*.4f),l*.27f,mix(dark,bright,Math.min(1,t*.5f+.1f+(1-Math.abs(side))*.3f+random.nextFloat()*.2f)));
            }
        }
    }
    void grass(Canvas c,float x,float y,float high,int color){
        for(int i=-3;i<4;i++)curve(c,x+i*2.4f,y,x+i*3.4f,y-high*.6f,x+i*high*.22f,y-high+Math.abs(i)*high*.16f,tone(i%2==0?color:lit(color,.5f)),2);
    }
    void beam(Canvas c,float x0,float y0,float x1,float y1,float wide){
        soft(10);path.rewind();path.moveTo(x0-wide*.3f,y0);path.lineTo(x0+wide*.3f,y0);path.lineTo(x1+wide,y1);path.lineTo(x1-wide*.6f,y1);path.close();
        shader(new LinearGradient(0,y0,0,y1,0x60fffbd0,0x00fffbd0,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);soft(0);
    }
    /** A coconut palm; bend is how far its crown is to the side. */
    void palm(Canvas c,float x,float y,float high,float bend,float size){
        float tx=x+bend*1.6f,ty=y-high;
        tube(x,y,20*size,x+bend*.1f,y-high*.3f,13*size,x+bend*.7f,y-high*.68f,10.5f*size,tx,ty,9*size);form(c,0xff9a7450,3.6f*size,1.1f*size);
        c.save();c.clipPath(path);for(int i=1;i<22;i++){float t=i/22f,px=x+bend*1.6f*t*t,py=y-high*t;curve(c,px-12*size,py-2*size,px,py+3*size,px+12*size,py-2*size,tone(0x88442c18),1.6f*size);}c.restore();
        for(int i=0;i<11;i++){float a=new float[]{-172,-8,-150,-30,-128,-52,-108,-74,-164,-18,-91}[i];frond(c,tx,ty,a+(i%3-1)*4,(96+i%3*10)*size,(54-Math.abs(a+90)*.28f+i%2*10)*size,i<4?0xff3f7a34:i<8?0xff559a3c:0xff74b548,size);}
        grass(c,x-5*size,y+4*size,20*size,0xff4f8d3a);grass(c,x+6*size,y+5*size,15*size,0xff5b9a3c);
        for(int i=0;i<4;i++){shape(tx-12*size+i*7*size,ty+4*size,tx-7*size+i*7*size,ty-1*size,tx-1.5f*size+i*7*size,ty+4*size,tx-3*size+i*7*size,ty+11*size,tx-9*size+i*7*size,ty+11*size);form(c,0xff8a5a30,2.4f*size,1.1f*size);}
    }
    void frond(Canvas c,float x,float y,float angle,float length,float drop,int color,float size){
        double a=Math.toRadians(angle);float mx=x+(float)Math.cos(a)*length*.62f,my=y+(float)Math.sin(a)*length*.62f-length*.12f,ex=x+(float)Math.cos(a)*length*1.08f,ey=y+(float)Math.sin(a)*length*.7f+drop;
        color=tone(color);
        for(int side=-1;side<2;side+=2){
            leaves.rewind();
            for(int i=1;i<17;i++){
                float t=i/17f,u=1-t,px=u*u*x+2*u*t*mx+t*t*ex,py=u*u*y+2*u*t*my+t*t*ey,dx=2*u*(mx-x)+2*t*(ex-mx),dy=2*u*(my-y)+2*t*(ey-my),l=(float)Math.hypot(dx,dy);dx/=l;dy/=l;
                float far=length*.31f*(float)Math.sin(Math.PI*(.16f+t*.76f)),nx=-dy*side,ny=dx*side,w=length*.026f;
                float qx=px+dx*far*.7f+nx*far*.66f,qy=py+dy*far*.7f+ny*far*.66f+far*.34f;
                leaves.moveTo(px-dx*w,py-dy*w);leaves.quadTo((px+qx)/2+dx*w,(py+qy)/2+dy*w-far*.06f,qx,qy);leaves.quadTo((px+qx)/2-dx*w*2,(py+qy)/2-dy*w*2,px+dx*w,py+dy*w);leaves.close();
            }
            boolean upper=(side<0)==(ex>x);
            stroke(c,leaves,mix(color,0xff0c1a10,.66f),1.3f*size);p.setShader(null);p.setColor(upper?lit(color,strong):mix(color,0xff0c2016,.22f));c.drawPath(leaves,p);
        }
        curve(c,x,y,mx,my,ex,ey,lit(color,.6f),2*size);
    }
    void seashell(Canvas c,float x,float y,float r){
        c.save();c.translate(x,y);c.rotate(-20);soft(2);p.setShader(null);p.setColor(0x55704a20);box.set(-r,-r*.2f,r*1.2f,r*.7f);c.drawOval(box,p);soft(0);
        shape(-r*.2f,r*.3f,-r,-r*.2f,-r*.7f,-r*.85f,0,-r*1.05f,r*.7f,-r*.85f,r,-r*.2f,r*.2f,r*.3f);form(c,0xfff6d9c4,r*.25f,1);for(int i=-2;i<3;i++)line(c,0,r*.2f,i*r*.36f,-r*.8f+Math.abs(i)*r*.1f,0x99b87858,1);c.restore();
    }
    void star(Canvas c,float x,float y,float r,int color){
        c.save();c.translate(x,y);c.scale(1,.6f);path.rewind();edge=path;
        for(int i=0;i<10;i++){float q=i%2==0?r:r*.42f,a=-90+i*36,px=round(0,q,a,true),py=round(0,q,a,false);if(i==0)path.moveTo(px,py);else path.lineTo(px,py);}
        path.close();form(c,color,r*.2f,1.4f);for(int i=0;i<5;i++)for(int k=1;k<4;k++){p.setColor(0xccffd8b0);c.drawCircle(round(0,r*.22f*k,-90+i*72,true),round(0,r*.22f*k,-90+i*72,false),1,p);}c.restore();
    }
    void crab(Canvas c,float x,float y){
        c.save();c.translate(x,y);soft(2.4f);p.setShader(null);p.setColor(0x55704a20);box.set(-24,0,26,12);c.drawOval(box,p);soft(0);
        for(int side=-1;side<2;side+=2){
            for(int i=0;i<3;i++){curve(c,side*9,1+i*2,side*(20+i),-5+i*4,side*(22+i*1.4f),7+i*2.4f,0xff6e2412,4.6f);curve(c,side*9,1+i*2,side*(20+i),-5+i*4,side*(22+i*1.4f),7+i*2.4f,0xffe0603a,2.6f);}
            curve(c,side*9,-3,side*20,-6,side*17,-14,0xff6e2412,5.4f);curve(c,side*9,-3,side*20,-6,side*17,-14,0xffe0603a,3.2f);
            shape(side*13,-15,side*13,-23,side*17,-20,side*21,-24,side*22,-15,side*17,-11);form(c,0xffe8683c,2,1);
            line(c,side*4,-7,side*4.6f,-13,0xff6e2412,2);p.setColor(0xff1a0c08);c.drawCircle(side*4.6f,-13.4f,2,p);
        }
        shape(-14,0,-10,-8,0,-10,10,-8,14,0,8,6,-8,6);form(c,0xffe8683c,4,1.2f);c.restore();
    }
}
