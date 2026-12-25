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
 * The painter of Friday's story, with the brushes and the people of FridayArt.
 * A picture is 1000 by 450; a wider window sees more at the sides, so sky, sea and ground go on there.
 */
final class FridayScenes extends FridayArt {
    static final int COUNT=7;
    private static final int EMBER=0xffffa64a;
    /** What the window shows of it. */
    private float left,right,top,bottom;
    private Random random;
    private final Path leaves=new Path();

    Bitmap paint(int scene,int wide,int high){
        Bitmap picture=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(picture);
        float size=Math.max(high/450f,Math.min(wide/1000f,high/412f));
        left=500-wide/2f/size;right=500+wide/2f/size;top=(450-high/size)*.5f;bottom=top+high/size;
        random=new Random(17+scene);
        c.save();c.scale(size,size);c.translate(-left,-top);
        switch(scene){
            case 0->footprints(c);
            case 1->hearthAlone(c);
            case 2->meeting(c);
            case 3->raising(c);
            case 4->meal(c);
            case 5->bonfire(c);
            default->friends(c);
        }
        c.restore();
        // Round corners, as those of the panels.
        float r=Math.min(wide*.03f,high*.067f);
        Path corners=new Path();corners.setFillType(Path.FillType.EVEN_ODD);corners.addRect(-2,-2,wide+2,high+2,Path.Direction.CW);corners.addRoundRect(new RectF(0,0,wide,high),r,r,Path.Direction.CW);
        Paint cut=new Paint(Paint.ANTI_ALIAS_FLAG);cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));c.drawPath(corners,cut);
        return picture;
    }
    private void sun(float x,float y,float strength,int color,int ambient){
        float l=(float)Math.hypot(x,y);lightX=x/l;lightY=y/l;strong=strength;light=color;day=ambient;
    }

    // ---- the seven pictures

    private void footprints(Canvas c){
        sun(-.6f,-.8f,.42f,0xffffefc8,0xffffffff);
        sky(c,158,0xff4aa3d8,0xffa6dcea,0xfffff0cf);
        glow(c,210,120,190,0x99fff6d8);
        cloud(c,130,70,150,0xfffffaf0);cloud(c,430,46,210,0xfffdf6ee);cloud(c,700,84,150,0xfffff4e6);
        hill(c,90,158,230,46,0xff86b4b4);hill(c,250,158,150,26,0xff9cc4bf);
        sea(c,156,460,0xff2f9cc0,0xff4fc4cf,0xff9ae6d8,0x99ffffff);
        // The beach comes out of the right corner of the bay.
        path.rewind();path.moveTo(right+10,196);path.cubicTo(760,200,560,214,430,250);path.cubicTo(300,286,170,350,left-10,404);path.lineTo(left-10,bottom+10);path.lineTo(right+10,bottom+10);path.close();
        Path beach=new Path(path);
        for(int i=0;i<3;i++){c.save();c.translate(-10+i*9,-13+i*7);soft(2);stroke(c,beach,i==1?0x88bdf0e4:0xddffffff,i==1?9:5);soft(0);c.restore();}
        shader(new LinearGradient(0,200,0,450,0xfff3dda6,0xffe2b974,Shader.TileMode.CLAMP));c.drawPath(beach,p);p.setShader(null);
        c.save();c.clipPath(beach);
        soft(9);stroke(c,beach,0x99b58a50,34);soft(0);
        ripples(c,230,450,0x33a87838,0x55fff3cc);
        c.restore();
        // The edge of the forest, with a dark way in.
        thicket(c,590,right+20,236,120,0xff3f7f46,0xff7fb04a,16);
        soft(6);p.setColor(0xd0142618);box.set(708,160,800,254);c.drawOval(box,p);soft(0);
        thicket(c,684,716,248,92,0xff2f6b34,0xff69a53c,8);thicket(c,794,830,250,96,0xff2f6b34,0xff69a53c,8);
        palm(c,650,240,150,-26,.62f);palm(c,872,250,206,34,.86f);palm(c,806,240,150,-8,.6f);
        thicket(c,806,right+20,262,74,0xff2f6b34,0xff69a53c,13);thicket(c,596,712,240,44,0xff3b7a3a,0xff7cb548,11);
        for(int i=0;i<24;i++){float x=586+i*19;if(x<706||x>792)grass(c,x,x<710?244+i%2*3:256+Math.min(12,(x-792)*.1f)+i%2*4,14+i%3*4,0xff5b9a3c);}
        // The prints, from the water to the trees.
        for(int i=0;i<15;i++){
            float t=1-(float)Math.pow(1-i/14.5f,1.75f),u=1-t,x=u*u*262+2*u*t*560+t*t*752,y=u*u*420+2*u*t*318+t*t*240,s=7f*(float)Math.pow(u,1.35f)+.75f;
            float dx=2*u*298+2*t*192,dy=2*u*-102+2*t*-78;int side=i%2==0?1:-1;
            c.save();c.translate(x,y);c.scale(s,s*.52f);c.rotate((float)Math.toDegrees(Math.atan2(dy/.52f,dx)));c.translate(0,side*-4.4f);c.rotate(side*-6);c.scale(1,side);
            pressed(c,0xff8a5c2c,0xccfff0c6);c.restore();
        }
        shell(c,120,424,13);shell(c,585,420,9);star(c,486,428,17,0xffe07040);
        crab(c,760,404);
        cast(c,862,436,96,0,430);wood(c,872,432,846,398,7,0xffa98c68);wood(c,820,440,944,414,13,0xffb99c76);wood(c,908,424,934,392,6,0xffa98c68);
        frame(c,.30f,0xff3a2410);
    }

    private void hearthAlone(Canvas c){
        sun(-.5f,-.85f,.4f,0xfffff2c0,0xfff2f6e4);
        shader(new LinearGradient(0,0,0,250,0xffcfe8a8,0xff5c9a58,Shader.TileMode.CLAMP));c.drawRect(left-10,-10,right+10,460,p);p.setShader(null);
        glow(c,470,60,330,0xccfbffd8);
        thicket(c,left-20,right+20,200,170,0xff6fa766,0xffa8cf78,26);
        for(int i=0;i<9;i++){float x=60+i*118+i*37%40;trunk(c,x,250,x+(i%2==0?18:-14),-20,i%3==0?20:13,mix(0xff5a6a44,0xff93b07c,.4f));}
        thicket(c,left-20,330,250,190,0xff3d7a3e,0xff79ad4c,15);thicket(c,690,right+20,250,190,0xff3d7a3e,0xff79ad4c,15);thicket(c,300,720,240,70,0xff4f8d48,0xff8dbb58,18);
        // The floor of the clearing.
        path.rewind();path.moveTo(left-10,262);path.cubicTo(200,226,760,222,right+10,258);path.lineTo(right+10,460);path.lineTo(left-10,460);path.close();
        shader(new LinearGradient(0,230,0,450,0xffb79a62,0xff7a5a34,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
        glow(c,470,320,330,0x77ffe9a8);ripples(c,250,450,0x40583a18,0x40ffe9b0);
        for(int i=0;i<34;i++){float x=left+random.nextFloat()*(right-left),y=250+random.nextFloat()*190;if(Math.abs(x-500)<190&&y>255)continue;blade(c,x,y,random.nextInt(360),12+y*.05f,7,i%3==0?0xffb8873a:i%3==1?0xff8a6a30:0xff8da044);}
        for(int i=0;i<16;i++)grass(c,left+i*(right-left)/15,256+i%3*4,20+i%4*5,0xff4f8d3a);
        beam(c,300,-20,400,300,70);beam(c,470,-20,590,360,96);beam(c,690,-20,740,280,54);
        // A log to sit on, and a gourd: somebody lives here.
        c.save();c.translate(236,316);trunkLying(c,0,0,176,30);c.restore();gourd(c,346,352,1);
        c.save();c.translate(806,330);c.rotate(-4);wood(c,-70,6,66,-6,13,0xff8a6440);wood(c,-52,16,78,12,12,0xff9c7348);wood(c,-30,-4,60,-14,11,0xff7a5636);c.restore();
        c.save();c.translate(545,416);c.scale(6.1f,5.6f);bold=.34f;hearth(c,false);hearth(c,true);bold=1;c.restore();
        for(int i=0;i<4;i++){int side=i%2==0?1:-1;c.save();c.translate(700+i*40,426-i*19);c.scale(3.7f-i*.35f,2f-i*.2f);c.rotate(-38);c.translate(0,side*-4.6f);c.scale(1,side);pressed(c,0xff4a2e16,0x66ffe0a8);c.restore();}
        near(c,0xff1f4a26,0xff3f7a34);
        frame(c,.42f,0xff10200c);
    }

    private void meeting(Canvas c){
        sky(c,250,0xff0b1533,0xff1f3560,0xff2e4a68);
        stars(c,120,210);moon(c,806,74,30);
        day=0xff5a6a92;light=0xff9fc4ff;strong=.2f;
                palm(c,600,262,176,14,.62f);palm(c,120,280,230,-26,.95f);palm(c,900,286,240,30,1);        thicket(c,left-20,right+20,270,140,0xff27465a,0xff3c6470,22);thicket(c,left-20,300,290,110,0xff1f3c3c,0xff33584a,14);thicket(c,730,right+20,290,110,0xff1f3c3c,0xff33584a,14);
        ground(c,268,470,378,0xffb8783c,0xff3a2c2a,0xff131a2c);
        glow(c,470,300,330,0x66ff9a3c);
        sun(.95f,-.2f,.85f,EMBER,0xff9a8fa6);
        stump(c,266,402,84,40);
        cast(c,262,404,110,470,360);cast(c,712,414,120,470,360);
        man(c,ROBINSON,LISTENING,SMILE,LOOSE+LOOSE*16,true,272,408,1.42f,false);
        sun(-.95f,-.15f,.85f,EMBER,0xff9a8fa6);
        man(c,FRIDAY,OFFERING,SMILE,OPEN+GRIP*16,false,716,418,1.4f,true);
        // The empty leaf, folded in his other hand.
        c.save();c.translate(724,280);leaf(c,0,0,28,62,24,0xff6faa3c,1);hand(c,FRIDAY,14,3,150,GRIP);c.restore();
        camp(c,474,414,3.2f,72,140,1.35f);
        near(c,0xff0c1a26,0xff162c34);
        frame(c,.55f,0xff050a18);
    }
    /** Joints as in FridayArt. */
    private static final float[] LISTENING={13,-104,-3, 7,-95, 23,-89,33,-65,54,-56, -11,-90,-19,-63,9,-53, 0,-44, 40,-47,46,-9, 34,-42,33,-9, -6,20};
    private static final float[] OFFERING={9,-149,4, 5,-140, 21,-135,42,-116,68,-122, -16,-134,-26,-107,-3,-96, 0,-94, 16,-52,25,-10, -8,-50,-21,-11, 2,0};
    private static final float[] LIFTING={5,-146,-9, 1,-137, 18,-134,31,-160,24,-190, -18,-135,-27,-163,-14,-191, 0,-92, 15,-50,20,-10, -11,-49,-21,-11, 0,0};
    private static final float[] EATING={11,-104,0, 6,-95, 22,-89,35,-68,44,-90, -11,-90,-18,-64,6,-54, 0,-44, 42,-48,40,-9, 34,-42,27,-9, 0,20};
    private static final float[] SHARING={12,-104,2, 7,-95, 23,-89,38,-70,64,-74, -11,-90,-18,-63,10,-54, 0,-44, 42,-48,42,-9, 34,-42,29,-9, 0,20};

    private void raising(Canvas c){
        sun(-.55f,-.85f,.42f,0xffffeec4,0xffffffff);
        sky(c,250,0xff58b0de,0xffaee0ea,0xfff6f6d8);
        cloud(c,190,56,190,0xfffffaf2);cloud(c,760,72,230,0xfffffaf2);
        thicket(c,left-20,right+20,272,146,0xff6ea76a,0xffa2cf7a,26);
        palm(c,96,280,220,-20,.95f);palm(c,914,276,226,26,.95f);palm(c,250,262,150,14,.6f);palm(c,770,258,146,-16,.58f);
        thicket(c,left-20,240,284,96,0xff3f7f3c,0xff84b84a,15);thicket(c,770,right+20,284,96,0xff3f7f3c,0xff84b84a,15);
        path.rewind();path.moveTo(left-10,286);path.cubicTo(260,252,740,252,right+10,284);path.lineTo(right+10,460);path.lineTo(left-10,460);path.close();
        shader(new LinearGradient(0,260,0,450,0xffc9a968,0xff93703e,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);ripples(c,280,450,0x40684820,0x50ffeebc);
        for(int i=0;i<18;i++)grass(c,left+i*(right-left)/17,280+i%3*5,18+i%4*5,0xff5b9a3c);
        soft(8);p.setColor(0x5a2a1c10);box.set(300,382,720,436);c.drawOval(box,p);soft(0);
        // The back of the hut stands and has its leaves.
        soft(5);p.setColor(0x662a1c10);box.set(418,358,584,384);c.drawOval(box,p);soft(0);
        for(int i=0;i<2;i++)cane(c,438+i*124,372,442+i*116,120,11,0xffb99a4c,1.2f);
        for(int i=0;i<9;i++)cane(c,448+i*13,366,450+i*12.6f,196,7,i%2==0?0xffa98a44:0xffb99a50,1);
        cane(c,428,196,572,195,9,0xffc8a858,1.2f);cane(c,434,280,566,279,7,0xffa98a44,1.2f);
        for(int row=0;row<5;row++){float y=182-row*26,half=104-row*19;for(int i=0;i<10-row;i++){float at=(i+.5f)/(10-row)*2-1;leaf(c,500+at*half,y-22,90-at*16,44+i*5%3*3,26,mix((i+row)%3==0?0xffa9a24a:(i+row)%2==0?0xff6f9a3a:0xff58842e,0xffcdb35c,row*.05f),1.2f);}}
        cane(c,388,190,506,30,9,0xffd0b264,1.2f);cane(c,612,190,494,30,9,0xffd8bd6e,1.2f);
        for(int i=0;i<4;i++)line(c,492+i*4,50-i*2,508-i*2,40+i*5,0xffd8b46c,3);
        for(int i=0;i<2;i++){cane(c,398+i*204,412,398+i*204,168,13,0xffd8bd6e,1.2f);for(int k=-1;k<2;k+=2)cane(c,398+i*204,182,398+i*204+k*9,158,7,0xffc8a858,1.2f);}
        // The beam the two lift into its forks.
        cast(c,322,414,86,260,300);cast(c,678,414,86,940,300);
        man(c,ROBINSON,LIFTING,SMILE,GRIP+GRIP*16,false,326,418,1.3f,false);
        man(c,FRIDAY,LIFTING,SMILE,GRIP+GRIP*16,false,674,418,1.3f,true);
        cane(c,272,163,728,160,13,0xffe2c67a,1.3f);
        for(int arm=FAR_ARM;arm<=NEAR_ARM;arm+=NEAR_ARM-FAR_ARM){grip(c,ROBINSON,LIFTING,arm,GRIP,326,418,1.3f,false);grip(c,FRIDAY,LIFTING,arm,GRIP,674,418,1.3f,true);}
        // Leaves, canes and a rope still to be used.
        for(int i=0;i<3;i++)cane(c,122+i*6,424-i*11,300-i*8,414-i*9,11,i%2==0?0xffc8a858:0xffd8bd6e,1.2f);
        for(int i=0;i<13;i++)leaf(c,800+i*11%70,428-i*3,-170+i*41%160,70,26,i%3==0?0xffa9a24a:i%3==1?0xff6f9a3a:0xff58842e,1.2f);
        soft(3);p.setColor(0x552a1c10);box.set(476,412,548,438);c.drawOval(box,p);soft(0);
        for(int i=0;i<4;i++){box.set(478+i*7,410+i*3,544-i*7,432-i*3);Path coil=new Path();coil.addOval(box,Path.Direction.CW);stroke(c,coil,0xff5a3a18,6.6f);stroke(c,coil,i%2==0?0xffd8b46c:0xffc49a54,4.4f);}
        frame(c,.30f,0xff2a2010);
    }

    private void meal(Canvas c){
        sky(c,216,0xff3b3a78,0xffc65f78,0xffffc06a);
        glow(c,500,214,300,0xccffdf8a);p.setColor(0xfffff0b0);c.drawCircle(500,206,28,p);
        stars(c,34,70);
        for(int i=0;i<7;i++)cloud(c,60+i*150,64+i*37%74,190,i%2==0?0xccf08a78:0xbbffb27a);
        hill(c,820,216,300,50,0xff5a4070);hill(c,130,216,200,30,0xff6e4c78);
        sea(c,214,330,0xff8a5a86,0xffc87a78,0xff6a6a90,0x99ffd890);
        for(int i=0;i<60;i++){float y=218+i*1.35f,w=(6+i*.7f)*(.5f+random.nextFloat());float x=500+(random.nextFloat()-.5f)*(26+i*1.5f);line(c,x-w,y,x+w,y,0xccffe39a,1.6f);}
        ground(c,292,500,392,0xffe09a58,0xff8a5a4c,0xff41304a);
        soft(4);path.rewind();path.moveTo(left-10,294);path.cubicTo(300,284,700,300,right+10,290);stroke(c,path,0x88ffe0c0,5);soft(0);
        day=0xffb890a0;light=0xffffb070;strong=.35f;lightX=.7f;lightY=-.7f;
        palm(c,40,330,290,40,1.25f);lightX=-.7f;palm(c,962,336,280,-36,1.2f);
        ripples(c,320,450,0x33402030,0x33ffd0a0);
        glow(c,500,350,300,0x55ff9a3c);
        sun(.9f,-.25f,.8f,EMBER,0xffc0a0a8);
        stump(c,302,402,84,42);cast(c,300,404,120,500,360);
        man(c,ROBINSON,EATING,LAUGH,GRIP+LOOSE*16,true,308,406,1.42f,false);
        sun(-.9f,-.25f,.8f,EMBER,0xffc0a0a8);
        stump(c,702,402,84,42);cast(c,700,404,120,500,360);
        man(c,FRIDAY,SHARING,SMILE,FLAT+LOOSE*16,true,696,406,1.42f,true);
        fish(c,391,240,-62,1,true);grip(c,ROBINSON,EATING,FAR_ARM,GRIP,308,406,1.42f,false);
        leaf(c,622,302,186,56,24,0xff6faa3c,1.2f);fish(c,594,291,176,.95f,false);
        fishes(c,500,410);camp(c,500,412,3,66,112,2.1f);
        gourd(c,824,424,.9f);
        frame(c,.42f,0xff1a0c24);
    }

    private void bonfire(Canvas c){
        sky(c,300,0xff0a1230,0xff1c2c58,0xff2c3054);
        stars(c,130,200);
        day=0xff5a6690;light=0xffffb066;strong=.3f;lightX=.3f;lightY=.6f;
        glow(c,560,170,420,0x55ff8a3a);
        thicket(c,left-20,right+20,322,130,0xff26424e,0xff4a5a4a,20);
        palm(c,110,326,236,-22,.95f);palm(c,900,322,230,24,.95f);palm(c,780,318,160,-12,.62f);
        thicket(c,left-20,250,334,66,0xff1c3238,0xff3a4a3c,12);thicket(c,820,right+20,334,66,0xff1c3238,0xff3a4a3c,12);
        ground(c,318,570,352,0xffd88c48,0xff5a4038,0xff1c1c30);
        // The sea in front carries the light away.
        path.rewind();path.moveTo(left-10,378);path.cubicTo(240,364,700,372,right+10,380);path.lineTo(right+10,460);path.lineTo(left-10,460);path.close();
        shader(new LinearGradient(0,366,0,450,0xff2a3a62,0xff0c1634,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
        c.save();c.clipPath(path);
        for(int i=0;i<5;i++)glow(c,570+(i-2)*22,390+i*9,96,0x66ff8a34);
        for(int i=0;i<230;i++){
            float t=random.nextFloat(),y=376+t*76,spread=(float)(random.nextGaussian()*(46+t*74)),near=1-Math.min(1,Math.abs(spread)/(70+t*90)),w=(5+t*13)*(.5f+random.nextFloat());
            line(c,570+spread-w,y,570+spread+w,y,mix(0x55c0502a,random.nextInt(3)==0?0xfffff0b0:0xffffa840,near),1.4f+t*1.6f);
        }
        for(int i=0;i<60;i++){float y=380+random.nextFloat()*70,x=left+random.nextFloat()*(right-left);line(c,x-9,y,x+9,y,0x336a86c0,1.4f);}
        c.restore();
        path.rewind();path.moveTo(left-10,378);path.cubicTo(240,364,700,372,right+10,380);soft(1.5f);stroke(c,path,0xaaffd8a8,3.4f);soft(0);
        glow(c,570,210,330,0x88ff8a30);
        cast(c,384,356,90,570,330);cast(c,268,358,90,570,330);
        sun(.95f,-.15f,.9f,EMBER,0xffa08c98);
        c.save();c.translate(570,356);c.scale(3,3);bold=.6f;pile(c,false);c.restore();fire(c,570,330,176,300,1.7f);
        c.save();c.translate(570,356);c.scale(3,3);pile(c,true);c.restore();bold=1;fire(c,574,346,100,96,2.9f);
        sparks(c,570,170,70,170,22,3.3f);
        man(c,ROBINSON,REACHING,SMILE,GRIP+LOOSE*16,false,270,362,1.2f,false);
        man(c,FRIDAY,HOLDING,SMILE,GRIP+GRIP*16,false,386,360,1.2f,false);
        // One torch for two.
        wood(c,322,254,500,220,7.6f,0xff7a5338);fire(c,499,227,38,58,.8f);
        grip(c,ROBINSON,REACHING,FAR_ARM,GRIP,270,362,1.2f,false);grip(c,FRIDAY,HOLDING,FAR_ARM,GRIP,386,360,1.2f,false);grip(c,FRIDAY,HOLDING,NEAR_ARM,GRIP,386,360,1.2f,false);
        frame(c,.5f,0xff040818);
    }
    private static final float[] REACHING={9,-150,0, 5,-141, 20,-136,33,-111,59,-95, -18,-136,-27,-109,-24,-84, 0,-94, 15,-51,22,-10, -9,-50,-17,-11, 0,0};
    private static final float[] HOLDING={10,-150,1, 6,-141, 20,-136,34,-111,58,-112, -15,-135,-21,-108,-4,-100, 1,-94, 15,-51,22,-10, -9,-50,-17,-11, 4,0};

    private void friends(Canvas c){
        sky(c,330,0xff070f2e,0xff1a2a5c,0xff3a4a78);
        // The milky way.
        c.save();c.rotate(-20,500,120);soft(26);for(int i=0;i<16;i++){p.setColor(i%2==0?0x2ca8b8f0:0x26e8c8e8);box.set(-60+i*72,88+i*31%34,90+i*72,150+i*17%40);c.drawOval(box,p);}soft(0);
        for(int i=0;i<230;i++){float x=random.nextFloat()*1200-100,y=122+(float)random.nextGaussian()*30;p.setColor((90+random.nextInt(120))<<24|0xe8ecff);c.drawCircle(x,y,.5f+random.nextFloat()*.8f,p);}
        c.restore();
        stars(c,170,262);
        // The one Friday tells of: a canoe of seven stars.
        float[] canoe={646,64,674,88,714,96,756,87,782,60,714,96,720,46};
        for(int i=0;i<canoe.length-2;i+=2)line(c,canoe[i],canoe[i+1],canoe[i+2],canoe[i+3],0x55bcd4ff,1.3f);
        for(int i=0;i<canoe.length;i+=2)twinkle(c,canoe[i],canoe[i+1],3);
        hill(c,150,300,260,40,0xff1a2a50);
        sea(c,298,360,0xff22366a,0xff1c2c58,0xff18264c,0x55a8c4ff);
        ground(c,340,700,426,0xffb87840,0xff4a3838,0xff161a30);
        day=0xff5a6a92;light=0xff9fc4ff;strong=.22f;
        palm(c,60,372,300,30,1.25f);palm(c,952,368,270,-30,1.15f);
        thicket(c,left-20,120,384,70,0xff1c3438,0xff305048,11);thicket(c,890,right+20,384,70,0xff1c3438,0xff305048,11);
        glow(c,760,400,360,0x66ff9a40);
        soft(9);p.setColor(0x77100c14);box.set(262,400,738,440);c.drawOval(box,p);soft(0);
        sun(.8f,.3f,.75f,EMBER,0xffa898ae);
        trunkLying(c,500,365,440,56);
        man(c,ROBINSON,LEANING,LAUGH,LOOSE+LOOSE*16,true,412,424,1.65f,false);
        man(c,FRIDAY,SHOWING,LAUGH,LOOSE+POINT*16,true,557,424,1.65f,true);
        // His hand on the friend's shoulder.
        grip(c,ROBINSON,LEANING,FAR_ARM,LOOSE,412,424,1.65f,false);
        camp(c,806,432,2.3f,52,96,1.1f);
        frame(c,.5f,0xff040818);
    }
    private static final float[] LEANING={8,-107,-9, 4,-98, 20,-92,40,-84,59,-98, -13,-93,-22,-67,-2,-55, 0,-48, 26,-42,30,-10, 6,-40,4,-9, 46,20};
    private static final float[] SHOWING={8,-106,-5, 4,-97, 19,-92,25,-66,20,-46, -14,-92,-37,-104,-51,-130, 0,-48, 26,-42,28,-10, 6,-40,5,-9, 40,4};

    // ---- sky and sea

    private void sky(Canvas c,float horizon,int high,int middle,int low){
        shader(new LinearGradient(0,Math.min(top,0),0,horizon,new int[]{high,middle,low},new float[]{0,.62f,1},Shader.TileMode.CLAMP));c.drawRect(left-10,top-10,right+10,460,p);p.setShader(null);
    }
    private void stars(Canvas c,int n,float low){
        for(int i=0;i<n;i++){
            float x=left+random.nextFloat()*(right-left),y=top+random.nextFloat()*(low-top);
            p.setShader(null);p.setColor((int)((1-Math.max(0,y)/low*.7f)*(120+random.nextInt(135)))<<24|(i%5==0?0xffe2b8:i%5==1?0xbcd4ff:0xffffff));c.drawCircle(x,y,.6f+random.nextFloat()*1.1f,p);
            if(i%19==0)twinkle(c,x,y,2.2f);
        }
    }
    private void twinkle(Canvas c,float x,float y,float r){
        glow(c,x,y,r*4,0x66c8dcff);p.setColor(0xffffffff);c.drawCircle(x,y,r*.7f,p);line(c,x-r*2,y,x+r*2,y,0x99ffffff,.8f);line(c,x,y-r*2,x,y+r*2,0x99ffffff,.8f);
    }
    private void moon(Canvas c,float x,float y,float r){
        glow(c,x,y,r*5,0x55b8ccff);glow(c,x,y,r*2.2f,0x88dce8ff);shader(new RadialGradient(x-r*.3f,y-r*.3f,r*1.5f,0xfffffbea,0xffc8d0e0,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);p.setShader(null);
        p.setColor(0x338090a8);c.drawCircle(x-r*.3f,y-r*.1f,r*.22f,p);c.drawCircle(x+r*.35f,y+r*.3f,r*.16f,p);c.drawCircle(x+r*.1f,y-r*.5f,r*.13f,p);
    }
    private void cloud(Canvas c,float x,float y,float wide,int color){
        soft(wide*.045f);
        for(int i=0;i<9;i++){float t=i/8f*2-1,h=wide*.13f*(1.15f-t*t)*(1+.3f*(i*5%3-1)),w=wide*.15f;
            p.setShader(null);p.setColor(mix(color,color&0xff000000|0x9ab4c8,.18f)&0xffffff|(color>>>25)<<24);box.set(x+t*wide*.5f-w,y-h*.5f,x+t*wide*.5f+w,y+h*.6f);c.drawOval(box,p);
            p.setColor(color&0xffffff|(color>>>24)*7/10<<24);box.offset(-wide*.01f,-h*.24f);c.drawOval(box,p);
        }
        soft(0);
    }
    private void hill(Canvas c,float x,float y,float wide,float high,int color){
        path.rewind();path.moveTo(x-wide*.6f,y+1);path.cubicTo(x-wide*.4f,y-high*.4f,x-wide*.25f,y-high,x-wide*.05f,y-high);path.cubicTo(x+wide*.12f,y-high,x+wide*.16f,y-high*.55f,x+wide*.3f,y-high*.5f);path.cubicTo(x+wide*.42f,y-high*.46f,x+wide*.5f,y-high*.1f,x+wide*.62f,y+1);path.close();
        path.computeBounds(box,true);shader(new LinearGradient(0,box.top,0,box.bottom,mix(color,0xffffffff,.10f),color,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
    }
    private void sea(Canvas c,float from,float to,int far,int middle,int near,int glint){
        shader(new LinearGradient(0,from,0,to,new int[]{far,middle,near},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawRect(left-10,from,right+10,460,p);p.setShader(null);
        for(int i=0;i<150;i++){float t=random.nextFloat();t*=t;float y=from+2+t*(to-from),w=(3+t*26)*(.5f+random.nextFloat()),x=left+random.nextFloat()*(right-left);line(c,x-w,y,x+w,y,i%3==0?0x2a0a3a5a:glint&0xffffff|(int)((glint>>>24)*(.3f+.6f*random.nextFloat()))<<24,.8f+t*2);}
    }

    // ---- ground and plants

    /** Dark ground with the pool of the firelight on it. */
    private void ground(Canvas c,float from,float x,float y,int lit,int half,int dark){
        path.rewind();path.moveTo(left-10,from+12);path.cubicTo(280,from-4,720,from-4,right+10,from+10);path.lineTo(right+10,460);path.lineTo(left-10,460);path.close();
        c.save();c.clipPath(path);p.setShader(null);p.setColor(dark);c.drawPath(path,p);
        c.translate(x,y);c.scale(1,.32f);shader(new RadialGradient(0,0,430,new int[]{lit,half,half&0xffffff},new float[]{0,.5f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,430,p);p.setShader(null);c.restore();
        ripples(c,from+14,450,0x33180c08,0x22ffd8a0);
    }
    private void ripples(Canvas c,float from,float to,int dark,int bright){
        for(int i=0;i<90;i++){
            float t=random.nextFloat(),y=from+t*(to-from),x=left+random.nextFloat()*(right-left),w=(6+t*22)*(.5f+random.nextFloat());
            curve(c,x-w,y,x,y-2-t*2,x+w,y+1,i%2==0?dark:bright,1+t*1.4f);
            if(i%2==0){p.setColor(dark);c.drawCircle(x+w,y+4,.8f+t*1.4f,p);}
        }
    }
    /** What a man by the fire throws away from it. */
    private void cast(Canvas c,float x,float y,float long_,float fx,float fy){
        float d=Math.signum(x-fx);
        soft(6);p.setShader(null);p.setColor(0x70100a10);path.rewind();path.moveTo(x-26*d,y-5);path.quadTo(x+long_*.5f*d,y-16,x+long_*d,y+(y-fy)*.2f-8);path.quadTo(x+long_*.6f*d,y+13,x-26*d,y+9);path.close();c.drawPath(path,p);soft(0);
    }
    private void frame(Canvas c,float strength,int color){
        float w=right-left,h=bottom-top;
        c.save();c.translate(500,(top+bottom)/2);c.scale(w*.62f,h*.66f);shader(new RadialGradient(0,0,1,new int[]{color&0xffffff,color&0xffffff,color&0xffffff|(int)(strength*255)<<24},new float[]{0,.62f,1},Shader.TileMode.CLAMP));c.drawRect(-2,-2,2,2,p);p.setShader(null);c.restore();
    }
    /** A flat pointed leaf with its rib, for the many. */
    private void blade(Canvas c,float x,float y,float angle,float length,float wide,int color){
        c.save();c.translate(x,y);c.rotate(angle);path.rewind();path.moveTo(0,0);path.quadTo(length*.45f,-wide*.8f,length,0);path.quadTo(length*.45f,wide*.8f,0,0);path.close();
        color=tone(color);p.setShader(null);p.setColor(color);c.drawPath(path,p);
        path.rewind();path.moveTo(0,0);path.quadTo(length*.45f,wide*.8f,length,0);path.close();p.setColor(mix(color,0xff0a1c14,.26f));c.drawPath(path,p);
        line(c,length*.06f,0,length*.86f,0,lit(color,.5f)&0xffffff|0x99000000,Math.max(.6f,wide*.05f));c.restore();
    }
    /** Bushes of broad leaves side by side, dark at the foot and light at the top. */
    private void thicket(Canvas c,float from,float to,float y,float high,int dark,int bright,float step){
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
    private void grass(Canvas c,float x,float y,float high,int color){
        for(int i=-3;i<4;i++)curve(c,x+i*2.4f,y,x+i*3.4f,y-high*.6f,x+i*high*.22f,y-high+Math.abs(i)*high*.16f,tone(i%2==0?color:lit(color,.5f)),2);
    }
    /** A foot pressed into the ground: dark toward the light, a bright rim on the other side. */
    private void pressed(Canvas c,int dark,int rim){
        c.save();c.translate(.4f,.35f);print(c,.3f,rim);c.restore();
        print(c,.14f,dark&0xffffff|0x80000000);
        c.save();c.clipPath(path);c.translate(.55f,.6f);soft(.35f);stroke(c,path,dark&0xffffff|0x90000000,1.3f);soft(0);c.restore();
    }
    /** Big dark leaves in the lower corners, close to the eye. */
    private void near(Canvas c,int dark,int bright){
        for(int side=-1;side<2;side+=2){
            float x=side<0?left:right;
            for(int i=0;i<7;i++){float a=side<0?-78+i*17:-102-i*17;blade(c,x-side*-4+side*i*3,bottom+12,a,150-i*9,40,i%2==0?dark:mix(dark,bright,.5f));}
        }
    }
    private void beam(Canvas c,float x0,float y0,float x1,float y1,float wide){
        soft(10);path.rewind();path.moveTo(x0-wide*.3f,y0);path.lineTo(x0+wide*.3f,y0);path.lineTo(x1+wide,y1);path.lineTo(x1-wide*.6f,y1);path.close();
        shader(new LinearGradient(0,y0,0,y1,0x60fffbd0,0x00fffbd0,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);soft(0);
    }
    private void trunk(Canvas c,float x0,float y0,float x1,float y1,float wide,int color){
        tube(x0,y0,wide*1.3f,(x0+x1)/2+wide*.3f,(y0+y1)/2,wide,x1,y1,wide*.9f);form(c,color,wide*.35f,0);
    }
    /** A coconut palm; bend is how far its crown is to the side. */
    private void palm(Canvas c,float x,float y,float high,float bend,float size){
        float tx=x+bend*1.6f,ty=y-high;
        tube(x,y,20*size,x+bend*.1f,y-high*.3f,13*size,x+bend*.7f,y-high*.68f,10.5f*size,tx,ty,9*size);form(c,0xff9a7450,3.6f*size,1.1f*size);
        c.save();c.clipPath(path);for(int i=1;i<22;i++){float t=i/22f,px=x+bend*1.6f*t*t,py=y-high*t;curve(c,px-12*size,py-2*size,px,py+3*size,px+12*size,py-2*size,tone(0x88442c18),1.6f*size);}c.restore();
        for(int i=0;i<11;i++){float a=new float[]{-172,-8,-150,-30,-128,-52,-108,-74,-164,-18,-91}[i];frond(c,tx,ty,a+(i%3-1)*4,(96+i%3*10)*size,(54-Math.abs(a+90)*.28f+i%2*10)*size,i<4?0xff3f7a34:i<8?0xff559a3c:0xff74b548,size);}
        grass(c,x-5*size,y+4*size,20*size,0xff4f8d3a);grass(c,x+6*size,y+5*size,15*size,0xff5b9a3c);
        for(int i=0;i<4;i++){shape(tx-12*size+i*7*size,ty+4*size,tx-7*size+i*7*size,ty-1*size,tx-1.5f*size+i*7*size,ty+4*size,tx-3*size+i*7*size,ty+11*size,tx-9*size+i*7*size,ty+11*size);form(c,0xff8a5a30,2.4f*size,1.1f*size);}
    }
    private void frond(Canvas c,float x,float y,float angle,float length,float drop,int color,float size){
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

    // ---- things

    /** A fallen trunk to sit on: x is its middle, y its top. */
    private void trunkLying(Canvas c,float x,float y,float wide,float high){
        soft(5);p.setShader(null);p.setColor(0x66100a08);box.set(x-wide*.54f,y+high*.6f,x+wide*.56f,y+high*1.3f);c.drawOval(box,p);soft(0);
        tube(x-wide/2,y+high*.5f,high,x,y+high*.46f,high*.96f,x+wide/2,y+high*.52f,high);Path body=new Path(path);edge=path;form(c,0xff8a6444,high*.26f,1.4f);
        c.save();c.clipPath(body);
        for(int i=0;i<12;i++){float py=y+high*(.1f+i*.075f),px=x-wide*.5f+i*37%60;curve(c,px,py,px+wide*.3f,py+(i%2==0?3:-2),px+wide*(.5f+i%3*.12f),py+1,tone(i%2==0?0x773c2414:0x55e8c49a),1.3f);}
        c.restore();
        box.set(x+wide/2-high*.36f,y+high*.02f,x+wide/2+high*.4f,y+high*1.02f);p.setColor(mix(tone(0xff8a6444),INK,.75f));c.drawOval(box,p);box.inset(1.6f,1.6f);p.setColor(lit(tone(0xffc09a68),strong*.4f));c.drawOval(box,p);
        for(int i=0;i<2;i++){box.inset(high*.09f,high*.12f);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);p.setColor(tone(0x99643c1c));c.drawOval(box,p);p.setStyle(Paint.Style.FILL);}
    }
    /** A cut trunk to sit on: the middle of its foot, and how high it is. */
    private void stump(Canvas c,float x,float y,float wide,float high){
        soft(6);p.setShader(null);p.setColor(0x80100a08);box.set(x-wide*.66f,y-high*.22f,x+wide*.66f,y+high*.24f);c.drawOval(box,p);soft(0);
        float l=x-wide/2,q=x+wide/2,e=wide*.15f;
        path.rewind();edge=path;path.moveTo(l,y-high);path.cubicTo(l+2,y-high*.5f,l,y-high*.3f,l-wide*.1f,y);
        path.quadTo(l+wide*.12f,y+e*.5f,l+wide*.24f,y+e*.3f);path.quadTo(x,y+e*1.3f,q-wide*.22f,y+e*.4f);path.quadTo(q-wide*.08f,y+e*.6f,q+wide*.1f,y);
        path.cubicTo(q,y-high*.3f,q-2,y-high*.5f,q,y-high);path.close();form(c,0xff7a5636,wide*.12f,1.4f);
        c.save();c.clipPath(path);for(int i=0;i<13;i++){float px=l+wide*i/12f;curve(c,px,y-high,px+(i%2==0?3:-2),y-high*.5f,px+(px-x)*.12f,y+e,tone(i%2==0?0x883c2414:0x44e8c49a),1.6f);}c.restore();
        box.set(l,y-high-e,q,y-high+e);p.setColor(mix(tone(0xff7a5636),INK,.75f));c.drawOval(box,p);box.inset(1.8f,1.6f);p.setColor(lit(tone(0xffc09a68),strong*.4f));c.drawOval(box,p);
        for(int i=0;i<3;i++){box.inset(wide*.1f,e*.24f);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f);p.setColor(tone(0x99643c1c));c.drawOval(box,p);p.setStyle(Paint.Style.FILL);}
    }
    private void gourd(Canvas c,float x,float y,float size){
        c.save();c.translate(x,y);c.scale(size,size);soft(3);p.setShader(null);p.setColor(0x55100a08);box.set(-26,-6,30,8);c.drawOval(box,p);soft(0);
        shape(-22,-14,-14,-30,-6,-38,-5,-50,5,-50,6,-38,15,-30,22,-14,14,2,-14,2);form(c,0xffc98a40,8,1.3f);line(c,-6,-43,6,-43,tone(0xff7a4a20),3);line(c,0,-51,0,-56,tone(0xff6a4a20),5);
        for(int i=0;i<6;i++)line(c,-17+i*6,-20,-14+i*6,-14,tone(0xffa8402a),1.8f);c.restore();
    }
    /** A burning camp fire: foot, width of a stone ring dot, and the measures of the flames. */
    private void camp(Canvas c,float x,float y,float size,float wide,float high,float clock){
        bold=.5f;c.save();c.translate(x,y);c.scale(size,size);hearth(c,false);c.restore();
        fire(c,x,y-size*9,wide,high,clock);
        c.save();c.translate(x,y);c.scale(size,size);hearth(c,true);c.restore();bold=1;
    }
    /** A grilled fish: x,y is its middle, on a stick or on a leaf. */
    private void fish(Canvas c,float x,float y,float angle,float size,boolean stick){
        c.save();c.translate(x,y);c.rotate(angle);c.scale(size,size);
        if(stick)wood(c,-34,0,40,0,4,0xff8a6040);
        shape(-20,0,-29,-9,-27,0,-29,9);form(c,0xffb8722e,2,1.2f);
        shape(-21,0,-8,-8.6f,10,-8,24,0,10,7.6f,-8,8);form(c,0xffd08a3c,4.4f,1.2f);
        for(int i=0;i<4;i++)line(c,-11+i*6,-5.4f,-8+i*6,5.4f,tone(0xaa5a2c10),1.8f);
        p.setColor(tone(0xff2a160a));c.drawCircle(17.4f,-1.6f,1.6f,p);curve(c,11.6f,-5.6f,9.4f,0,11.8f,5.4f,tone(0xaa5a2c10),1.2f);c.restore();
    }
    /** Two more on sticks beside the flames. */
    private void fishes(Canvas c,float x,float y){fish(c,x-50,y-86,-64,.95f,true);fish(c,x+52,y-86,-116,.95f,true);}
    private void shell(Canvas c,float x,float y,float r){
        c.save();c.translate(x,y);c.rotate(-20);soft(2);p.setShader(null);p.setColor(0x55704a20);box.set(-r,-r*.2f,r*1.2f,r*.7f);c.drawOval(box,p);soft(0);
        shape(-r*.2f,r*.3f,-r,-r*.2f,-r*.7f,-r*.85f,0,-r*1.05f,r*.7f,-r*.85f,r,-r*.2f,r*.2f,r*.3f);form(c,0xfff6d9c4,r*.25f,1);for(int i=-2;i<3;i++)line(c,0,r*.2f,i*r*.36f,-r*.8f+Math.abs(i)*r*.1f,0x99b87858,1);c.restore();
    }
    private void star(Canvas c,float x,float y,float r,int color){
        c.save();c.translate(x,y);c.scale(1,.6f);path.rewind();edge=path;
        for(int i=0;i<10;i++){float q=i%2==0?r:r*.42f,a=-90+i*36,px=round(0,q,a,true),py=round(0,q,a,false);if(i==0)path.moveTo(px,py);else path.lineTo(px,py);}
        path.close();form(c,color,r*.2f,1.4f);for(int i=0;i<5;i++)for(int k=1;k<4;k++){p.setColor(0xccffd8b0);c.drawCircle(round(0,r*.22f*k,-90+i*72,true),round(0,r*.22f*k,-90+i*72,false),1,p);}c.restore();
    }
    private void crab(Canvas c,float x,float y){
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
