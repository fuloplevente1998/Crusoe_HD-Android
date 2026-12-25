package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/**
 * The parrot, the goat pen, the garden and the medals of the 2D view and the windows.
 * Every picture is painted once, when it is first needed, and then only drawn.
 */
final class HomesteadArt {
    static final int PERCH=1,PEN=2,BED=3,MILK=4;
    private static final int INK=0xff2b1c11,ROPE=0xffd8b46c,ROPE_DARK=0xff8a6430,DRIFT=0xffa98c68,WOOD=0xffa8692f,OAK=0xffc98d49;
    private static final int LEAF=0xff4f9a2f,LEAF_LIGHT=0xff8fcb48,LEAF_DARK=0xff2c6a26;
    private static final int SIT=0,PREEN=1,FLY=2,MEDAL=208;
    /** Up, half up, level, down, and back: the pictures of one beat of the wings. */
    private static final int[] BEAT={2,3,4,5,4,3};
    private static final float[] WING={1,.62f,-.12f,-.72f};
    /** Where the goats go to and fro, from the middle of the south side. */
    private static final float[][] PATHS={{-40,-6,30,8},{34,-16,-36,12},{-24,38,4,-44}};
    private static final float[] LANES={-60,-43,-28};

    private final Bitmap[] perches=new Bitmap[2],pens=new Bitmap[2],soils=new Bitmap[2],crops=new Bitmap[20],goats=new Bitmap[12],
        birds=new Bitmap[6],icons=new Bitmap[10],medals=new Bitmap[32];
    private Bitmap pail;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),print=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF box=new RectF(),bounds=new RectF();
    private final Path path=new Path();
    /** How dark the edges are: 1 in the windows, finer on the map, where the other pictures have thin ones. */
    private float bold=1;

    // ---- drawn every frame: nothing is made here once the pictures are there

    /** x is the middle and y the foot of the tile; of the pen, the middle of its south side. */
    void place(Canvas c,int kind,int a,int b,float x,float y,float clock){
        if(kind==PERCH)perch(c,Math.max(0,Math.min(2,a)),x,y,clock);
        else if(kind==PEN)pen(c,Math.max(0,Math.min(3,a)),b==1,x,y,clock);
        else if(kind==BED)bed(c,Math.max(0,Math.min(4,a)),b&3,b>>2&1,x,y,clock);
    }
    private void perch(Canvas c,int trust,float x,float y,float clock){
        int fed=trust>0?1:0;
        if(perches[fed]==null)perches[fed]=paintPerch(fed==1);
        put(c,perches[fed],x-40,y-101,80,104);
        float bob=(float)Math.sin(clock*2.1f)*.5f;
        int turn=(int)(clock/3.7f);
        boolean preens=turn%5==3;
        // Twice fed he sits on the lower branch, nearer to the hand.
        if(trust==2)bird(c,preens?PREEN:SIT,x-22,y-47.5f,42,turn%2==0,bob*3);
        else bird(c,preens?PREEN:SIT,x+22,y-83,42,turn%3!=0,bob*3);
    }
    private void pen(Canvas c,int count,boolean milked,float x,float y,float clock){
        for(int i=0;i<2;i++)if(pens[i]==null)pens[i]=paintPen(i==1);
        put(c,pens[0],x-88,y-130,176,140);
        for(int i=0;i<count;i++)goat(c,i,x,y,clock);
        put(c,pens[1],x-88,y-130,176,140);
        if(milked)return;
        if(pail==null)pail=half(paintPail());
        put(c,pail,x+18,y-19,20,24);
    }
    /** Graze, look up, walk on: one stretch of the path takes eleven seconds. */
    private void goat(Canvas c,int i,float x,float y,float clock){
        float t=clock+i*4.3f+60;
        int stretch=(int)(t/11);
        float inside=t-stretch*11;
        float[] path=PATHS[i];
        float from=path[stretch&3],to=path[stretch+1&3],at=from;
        boolean right=to>from;
        int pose=0;
        if(inside>8){
            float way=(inside-8)/3;
            at=from+(to-from)*way*way*(3-2*way);pose=2+((int)(clock*5)&1);
        }else if(inside<5.4f)pose=1;
        if(pose<2){right=from>path[stretch+3&3];if(inside>6.8f)right=to>from;}
        int cell=i*4+pose;
        if(goats[cell]==null)goats[cell]=half(paintGoat(i,pose));
        float dip=pose==1?(float)Math.sin(clock*5+i)*.5f:pose>1?(float)Math.abs(Math.sin(clock*5*Math.PI/2))*-1.1f:0;
        c.save();c.translate(x+at,y+LANES[i]);
        if(!right)c.scale(-1,1);
        put(c,goats[cell],-27,-43.5f+dip,54,45.9f);c.restore();
    }
    private void bed(Canvas c,int crop,int stage,int wet,float x,float y,float clock){
        if(soils[wet]==null)soils[wet]=half(paintSoil(wet==1));
        put(c,soils[wet],x-28,y-66,56,70);
        if(crop==0)return;
        int cell=crop*4+stage;
        if(crops[cell]==null)crops[cell]=half(paintCrop(crop,stage));
        c.save();c.translate(x,y-8);
        // The wind bends what has grown.
        if(stage>0)c.skew((float)Math.sin(clock*1.4f+x*.02f)*.012f*stage,0);
        put(c,crops[cell],-28,-58,56,70);c.restore();
    }

    /** x and y are Robinson's feet. The angle leads to the danger, as in the 3D view: 0 is east, a right angle south. */
    void parrot(Canvas c,float x,float y,float clock,boolean alarmed,float angle){
        if(alarmed){
            float dx=(float)Math.cos(angle),dy=(float)Math.sin(angle),shake=(float)Math.sin(clock*17);
            float bx=x+dx*11,by=y-107+dy*5+shake*1.6f;
            boolean right=dx>=0;
            c.save();c.translate(bx,by);
            if(!right)c.scale(-1,1);
            c.rotate((float)Math.toDegrees(Math.atan2(dy,Math.abs(dx)+.45f))*.8f);fly(c,(int)(clock*22)%6,54);c.restore();
            // His cry goes the way of the danger.
            print.setStyle(Paint.Style.STROKE);print.setStrokeCap(Paint.Cap.ROUND);
            float beat=clock*2.2f-(float)Math.floor(clock*2.2f);
            for(int i=0;i<2;i++){
                // Toward the viewer it is clear of his body.
                float far=30+i*8+beat*5+Math.max(0,dy)*92,degrees=(float)Math.toDegrees(angle),half=560/far;
                box.set(bx-far,by-far,bx+far,by+far);
                print.setStrokeWidth(5.4f);print.setColor(0x9c2b1c11);c.drawArc(box,degrees-half,half*2,false,print);
                print.setStrokeWidth(2.8f);print.setColor(i==0?0xffffc64a:0xffff7a3c);c.drawArc(box,degrees-half,half*2,false,print);
            }
            print.setStyle(Paint.Style.FILL);print.setStrokeCap(Paint.Cap.BUTT);print.setColor(0xff000000);
            return;
        }
        float round=clock%31;
        if(round>25){
            // Now and then a round in the air, behind him first and then before him.
            float t=(round-25)/6,a=(float)(t*Math.PI*4),wide=(float)Math.sin(t*Math.PI)*46;
            float bx=x+15*(1-(float)Math.sin(t*Math.PI))+(float)Math.sin(a)*wide,by=y-70-(float)Math.sin(t*Math.PI)*34-(float)Math.cos(a)*wide*.25f+wide*.25f;
            c.save();c.translate(bx,by-14);
            if(Math.cos(a)<0)c.scale(-1,1);
            fly(c,(int)(clock*13)%6,46);c.restore();
            return;
        }
        int turn=(int)(clock/4.3f);
        bird(c,turn%4==2?PREEN:SIT,x+14,y-60,36,turn%3!=1,(float)Math.sin(clock*2.3f)*1.6f);
    }
    /** Sitting: x and y are his claws. */
    private void bird(Canvas c,int pose,float x,float y,float high,boolean right,float lean){
        if(birds[pose]==null)birds[pose]=half(paintBird(pose));
        c.save();c.translate(x,y);
        if(!right)c.scale(-1,1);
        c.rotate(lean);put(c,birds[pose],-.40f*high,-.83f*high,.8f*high,high);c.restore();
    }
    private void fly(Canvas c,int beat,float wide){
        int cell=BEAT[beat];
        if(birds[cell]==null)birds[cell]=half(paintFlight(WING[cell-FLY]));
        put(c,birds[cell],-wide/2,-wide*.5f,wide,wide);
    }

    /** For the windows: x is the middle, y the lower edge. */
    void icon(Canvas c,int kind,int a,float x,float y,float size){
        int cell=kind==PERCH?0:kind==PEN?1:kind==MILK?2:3+Math.max(0,Math.min(4,a));
        if(icons[cell]==null)icons[cell]=paintIcon(cell);
        put(c,icons[cell],x-size/2,y-size,size,size);
    }
    /** A medal, x and y are its centre. */
    void badge(Canvas c,int index,boolean earned,float x,float y,float size){
        if(index<0||index>15)return;
        int cell=index*2+(earned?1:0);
        if(medals[cell]==null)medals[cell]=paintMedal(index,earned);
        put(c,medals[cell],x-size/2,y-size/2,size,size);
    }
    private void put(Canvas c,Bitmap picture,float left,float top,float wide,float high){
        box.set(left,top,left+wide,top+high);c.drawBitmap(picture,null,box,print);
    }

    // ---- the parrot: 160 x 200, his claws at 64,166, looking to the right

    private Bitmap paintBird(int pose){
        Bitmap picture=blank(160,200);Canvas c=new Canvas(picture);bold=.7f;sitting(c,pose);return picture;
    }
    private void sitting(Canvas c,int pose){
        // Tail.
        blob(54,126,30,166,20,197,34,198,62,176,76,146);fill(c,0xffd8392b,0xff8e1d22,3.4f);
        blob(52,132,38,166,33,195,42,194,58,168,66,146);fill(c,0xff2f7fd0,0xff1c4d96,0);line(c,58,146,38,186,0xff9fd0f4,2);
        // Claws.
        for(int i=0;i<2;i++){float x=62+i*18;line(c,x,150,x,164,INK,9);line(c,x,150,x,164,0xffd88f45,5);
            for(int k=-1;k<2;k++){line(c,x,164,x+k*6,170,INK,7);line(c,x,164,x+k*6,170,0xffe0a058,4);}}
        // Body: lime in front, deep green behind.
        blob(78,56,108,74,114,108,104,142,80,158,56,146,46,112,54,76);fill(c,0xff8fd63f,0xff2f8f34,3.4f);clip(c);
        glow(c,98,100,40,0xccd6f268);glow(c,46,120,34,0x90125c34);
        for(int row=0;row<5;row++)for(int k=0;k<4;k++)arc(c,72+k*11+row%2*5,84+row*14,6,0x66306f22,2);
        c.restore();
        // Wing: red shoulder, green, then blue quills.
        blob(54,78,76,82,86,104,80,132,58,164,42,176,40,146,42,104);fill(c,0xff3bab3d,0xff1c4ea8,3.2f);clip(c);
        for(int i=0;i<5;i++){line(c,50+i*8,116+i*3,40+i*9,176-i*7,0xff17408c,3.4f);line(c,53+i*8,116+i*3,43+i*9,174-i*7,0xff5db4ea,1.6f);}
        for(int row=0;row<3;row++)for(int k=0;k<5;k++)arc(c,46+k*10+row%2*5,92+row*10,6,0xaa145c2b,2);
        glow(c,56,82,17,0xffef4a33);c.restore();
        if(pose==PREEN){
            // The head is under the wing, the beak among the feathers.
            c.save();c.translate(92,74);c.scale(-1,1);c.rotate(34);head(c);c.restore();
        }else{c.save();c.translate(90,46);head(c);c.restore();}
    }
    /** Round its own middle, looking to the right. */
    private void head(Canvas c){
        for(int i=0;i<4;i++){c.save();c.rotate(-36+i*17);blob(-7,-20,-6,-42+i*2,1,-47+i*3,7,-38,8,-20);fill(c,i%2==0?0xfff2512f:0xffd22e24,0xffb8221e,2.6f);c.restore();}
        blob(-22,-17,0,-29,21,-19,27,2,17,22,-6,29,-25,18,-30,0);fill(c,0xff5fbf3a,0xff3a9a36,3.4f);clip(c);
        glow(c,-24,4,22,0xfff8d338);glow(c,6,-30,22,0xffee3f2b);c.restore();blob(4,-12,20,-12,24,4,15,15,1,9,-2,-3);fill(c,0xfffffaee,0xffe4d8c4,1.6f);
        for(int i=0;i<3;i++)line(c,5+i,3+i*4,14+i,4+i*4,0x99655548,1.4f);
        // The hooked beak.
        blob(19,-13,34,-12,44,2,42,20,36,24,33,12,21,9);fill(c,0xff4a4a50,0xff131318,2.6f);
        blob(20,10,32,13,31,22,20,19);fill(c,0xff3a3a40,0xff17171b,2);line(c,27,-8,37,1,0xaaffffff,2.6f);
        p.setColor(0xffffc83a);c.drawCircle(11,-5,6.4f,p);p.setColor(0xff14110f);c.drawCircle(11.6f,-5,4.3f,p);p.setColor(0xffffffff);c.drawCircle(13,-6.8f,1.6f,p);
    }
    /** 240 x 240, flying to the right; up is 1 with the wings high and below 0 with the wings down. */
    private Bitmap paintFlight(float up){
        Bitmap picture=blank(240,240);Canvas c=new Canvas(picture);bold=.7f;c.translate(0,10);
        c.save();c.translate(136,106);c.rotate(10);c.scale(1,up);wing(c,true);c.restore();
        // Tail feathers, spread a little.
        for(int i=0;i<4;i++){
            blob(74,112+i*2,34,110+i*9,4+i*4,112+i*12,10+i*4,122+i*12,44,128+i*6,82,126);fill(c,i%2==0?0xffe0402c:0xff2f7fd0,i%2==0?0xff97201f:0xff1c4d96,2.8f);
        }
        blob(66,112,96,96,136,92,168,98,174,116,150,134,112,140,78,130);fill(c,0xff59b53a,0xffa6dc48,3.4f);clip(c);
        for(int row=0;row<3;row++)for(int k=0;k<8;k++)arc(c,78+k*11+row%2*5,102+row*10,6,0x55306f22,2);
        c.restore();blob(96,132,92,142,102,146,112,138);fill(c,0xffe0a058,0xffb8742c,2);
        c.save();c.translate(178,98);c.rotate(6);c.scale(.92f,.92f);head(c);c.restore();
        c.save();c.translate(122,104);c.rotate(-8);c.scale(1,up);wing(c,false);c.restore();
        return picture;
    }
    /** One wing from its root upward. */
    private void wing(Canvas c,boolean far){
        for(int i=0;i<8;i++){
            c.save();c.rotate(-52+i*11);
            float length=88-Math.abs(i-4.5f)*5;
            blob(-6,-28,-8,-length+10,-2,-length,6,-length+8,8,-28);fill(c,far?0xff1b4c98:i%2==0?0xff2f86d8:0xff2470c2,far?0xff143a78:0xff1a4a9a,2.6f);
            line(c,0,-34,-1,-length+8,far?0x555db4ea:0xaa9bdcff,1.6f);c.restore();
        }
        blob(-22,-2,-40,-28,-32,-52,-6,-62,20,-54,28,-24,18,0);fill(c,far?0xff2a7d33:0xff48b53e,far?0xff1d6236:0xff238a3c,2.8f);clip(c);
        for(int row=0;row<3;row++)for(int k=0;k<6;k++)arc(c,-30+k*11+row%2*5,-48+row*12,6,0x88145c2b,2);
        glow(c,6,-14,20,far?0xffb52c24:0xfff04a32);c.restore();
    }

    // ---- the perch: 200 x 260 for 80 x 104, the foot at 100,252

    private Bitmap paintPerch(boolean fed){
        Bitmap picture=blank(200,260);Canvas c=new Canvas(picture);bold=.62f;shade(c,96,248,56,9);
        // Lower branch to the left, with a stub.
        limb(c,14,17,92,150,62,138,22,146);limb(c,10,6,34,143,22,128,18,112);
        // The leaning trunk, broken off at the top.
        blob(66,250,76,226,86,170,100,110,112,60,116,36,122,56,127,30,133,56,142,42,138,72,134,128,128,184,128,222,146,248,122,250,112,240,96,254,86,242);
        fill(c,0xffc2a782,0xff80664a,4);clip(c);
        for(int i=0;i<9;i++){
            path.rewind();path.moveTo(76+i*7,252);path.cubicTo(88+i*5,190,98+i*4,120,112+i*3.4f,44);
            stroke(c,i%3==0?0x99523b27:i%3==1?0x66ecd6b0:0x55402d1e,i%3==0?3:2);
        }
        glow(c,152,170,40,0x77402d1e);
        p.setColor(0xff4a3422);box.set(104,150,118,170);c.drawOval(box,p);p.setColor(0xff22150c);box.set(107,154,116,167);c.drawOval(box,p);c.restore();
        // Upper branch to the right.
        limb(c,15,18,130,86,150,72,182,58);limb(c,9,6,162,68,176,76,190,76);
        // Shelf fungi, moss and a creeper.
        for(int i=0;i<3;i++){float x=128-i*3,y=186+i*17;blob(x-6,y-4,x+8,y-8,x+20,y-1,x+14,y+5,x-4,y+4);fill(c,0xffffd9a0,0xffc9803c,2.6f);}
        for(int i=0;i<6;i++)leaf(c,97+7*(float)Math.sin(i*1.9f),232-i*24,i%2==0?205:-20,17,10,i%2==0?LEAF:LEAF_LIGHT);
        stone(c,60,244,15,10);stone(c,146,248,11,7);
        for(int i=0;i<4;i++){tuft(c,44+i*5,252,16);tuft(c,138+i*6,254,14);}
        if(fed){
            leaf(c,150,250,8,44,22,LEAF_DARK);blob(150,236,166,230,180,236,176,246,158,248);fill(c,0xffffb63e,0xffe06a1e,2.8f);
            blob(166,232,176,232,176,240,166,241);fill(c,0xffffe08a,0xffffb63e,1.6f);blob(176,244,188,240,194,248,184,254);fill(c,0xffffa83a,0xffd45a1c,2.6f);
            for(int i=0;i<4;i++){p.setColor(INK);c.drawCircle(146+i*9,252+i%2*3,4.4f,p);p.setColor(0xffc32a4c);c.drawCircle(146+i*9,252+i%2*3,3,p);}
        }
        return picture;
    }
    /** A bent branch, thick where it leaves the trunk. */
    private void limb(Canvas c,float wide,float tip,float x0,float y0,float x1,float y1,float x2,float y2){
        for(int layer=0;layer<3;layer++){
            float px=x0,py=y0;
            for(int i=1;i<=14;i++){
                float t=i/14f,x=(1-t)*(1-t)*x0+2*t*(1-t)*x1+t*t*x2,y=(1-t)*(1-t)*y0+2*t*(1-t)*y1+t*t*y2,w=wide+(tip-wide)*t;
                if(layer==0)line(c,px,py,x,y,INK,w+7*bold);
                else if(layer==1)line(c,px,py,x,y,0xff93775a,w);
                else line(c,px,py-w*.22f,x,y-w*.22f,0xffd2ba94,w*.36f);
                px=x;py=y;
            }
        }
    }

    // ---- the pen, in the measures of the map, 2.5 dots each: 0,0 is the middle of its south side

    private Bitmap paintPen(boolean front){
        Bitmap picture=blank(440,350);Canvas c=new Canvas(picture);c.translate(220,325);c.scale(2.5f,2.5f);bold=.55f;
        if(front){
            for(int side=-1;side<2;side+=2){
                rails(c,side*69,-4,side*17,-4);post(c,side*69,-3,26);post(c,side*43,-3,24);
            }
            gate(c);stone(c,-62,-1,5,3.4f);stone(c,58,0,4,2.8f);tuft(c,-50,1,6);tuft(c,48,1,6);tuft(c,72,1,6);
            return picture;
        }
        // Trodden earth with some grass left.
        shader(new RadialGradient(0,-46,84,new int[]{0xd8b79461,0xc8ad8a58,0x00a08050},new float[]{0,.72f,1},Shader.TileMode.CLAMP));
        box.set(-72,-93,72,1);c.drawRoundRect(box,10,10,p);p.setShader(null);
        for(int i=0;i<34;i++){float x=-62+i*37%124,y=-84+i*53%78;line(c,x,y,x+2.4f,y+.6f,i%3==0?0x66694b2b:0x55f0d79f,1);}
        for(int i=0;i<9;i++){float x=-60+i*47%121,y=-58+i*31%50;tuft(c,x,y,4.6f);}
        // North side, then the two sides toward the viewer.
        rails(c,-69,-90,69,-90);
        for(int i=0;i<=6;i++)post(c,-69+i*23,-89,i%2==0?25:22);
        for(int side=-1;side<2;side+=2){
            line(c,side*69+1.5f,-90,side*69+1.5f,-4,0x40281a10,5);
            for(int h=0;h<2;h++){float x=side*(69+(h==0?-1.6f:1.4f)),y=-9-h*10;log(c,x,-91+9+y+4,x,-4+y+3,3.4f,h==0?0xff97795a:DRIFT);}
            for(int i=1;i<4;i++)post(c,side*69,-89+i*21.5f,23);
        }
        trough(c);hay(c);
        return picture;
    }
    private void rails(Canvas c,float x0,float y0,float x1,float y1){
        line(c,x0,y0+1,x1,y1+1,0x40281a10,4);
        for(int h=0;h<3;h++){
            float y=y0-5-h*6.6f,sag=h%2==0?.8f:-.7f;
            log(c,x0-Math.signum(x1-x0)*3,y+sag,(x0+x1)/2+1,y-sag,3.3f,h==1?0xffb89c76:DRIFT);
            log(c,(x0+x1)/2-1,y-sag,x1+Math.signum(x1-x0)*2,y+sag*.6f,3.1f,h==1?DRIFT:0xffb89c76);
        }
    }
    private void post(Canvas c,float x,float y,float high){
        shade(c,x+1.5f,y,5,1.6f);log(c,x,y,x+(float)Math.sin(x)*.7f,y-high,5.2f,0xff9a7d5b);
        p.setColor(INK);box.set(x-3.2f,y-high-2.8f,x+3.8f,y-high+1.2f);c.drawOval(box,p);
        p.setColor(0xffdcc49c);box.set(x-2.2f,y-high-2,x+2.8f,y-high+.4f);c.drawOval(box,p);lash(c,x,y-high+5,3.4f);lash(c,x,y-high+11.6f,3.4f);
    }
    private void lash(Canvas c,float x,float y,float half){
        for(int i=-1;i<2;i++){line(c,x-half,y+i*1.5f+.9f,x+half,y+i*1.5f-.5f,ROPE_DARK,2);line(c,x-half+.3f,y+i*1.5f+.5f,x+half-.3f,y+i*1.5f-.8f,ROPE,1);}
    }
    private void gate(Canvas c){
        line(c,-13,-3,13,-3,0x50281a10,4);
        for(int i=0;i<2;i++)log(c,-14,-7-i*11,14,-7-i*11,3,WOOD);
        for(int i=0;i<6;i++){
            float x=-12.6f+i*5,top=-21-(i*7%3);
            path.rewind();path.moveTo(x-2,-2.6f);path.lineTo(x-2,top+1);path.lineTo(x,top-1);path.lineTo(x+2,top+1);path.lineTo(x+2,-2.6f);path.close();
            fill(c,i%2==0?0xffe0a558:0xffcf9147,0xff9c6228,1.1f);line(c,x-.7f,-5,x-.7f,top+3,0x66fff0c8,.7f);
        }
        log(c,-13,-6,13,-18,2.6f,WOOD);
        for(int side=-1;side<2;side+=2){post(c,side*17,-3,36);}
        log(c,-22,-37,22,-38,4.6f,DRIFT);lash(c,-17,-37,3.6f);lash(c,17,-37.4f,3.6f);
        // A rag and a shell on strings, so the wind has something to do.
        line(c,-7,-36,-7,-32,ROPE,.9f);blob(-10,-33,-4,-33,-3.6f,-26,-6,-24,-9.6f,-26);fill(c,0xffd8432f,0xff8f221c,1);
        line(c,7,-36,7,-31,ROPE,.9f);blob(4.4f,-28,7,-31.4f,9.8f,-28,7,-26);fill(c,0xfffdf0dc,0xffd9b396,1);
        for(int i=0;i<2;i++)lash(c,-15,-7.4f-i*11,2.4f);
    }
    private void trough(Canvas c){
        shade(c,-34,-70,19,3);
        for(int side=-1;side<2;side+=2){log(c,-34+side*12,-69,-34+side*12,-74,3.4f,WOOD);}
        path.rewind();path.moveTo(-52,-83);path.lineTo(-16,-83);path.lineTo(-18,-73);path.lineTo(-50,-73);path.close();fill(c,0xffb67a3d,0xff6e411d,1.3f);
        for(int i=0;i<2;i++)line(c,-49,-80+i*3.4f,-19,-80+i*3.4f,0x66482a12,.8f);
        box.set(-52,-87,-16,-80);p.setColor(INK);c.drawRoundRect(box,3,3,p);box.set(-51,-86.2f,-17,-80.8f);p.setColor(0xffd19a5a);c.drawRoundRect(box,2.6f,2.6f,p);
        box.set(-48.6f,-85,-19.4f,-81.8f);shader(new LinearGradient(-48,-85,-20,-82,0xff8ed8ea,0xff2c86a8,Shader.TileMode.CLAMP));c.drawRoundRect(box,1.8f,1.8f,p);p.setShader(null);
        line(c,-44,-84,-34,-84.2f,0xccffffff,.8f);line(c,-29,-82.8f,-24,-82.9f,0x99ffffff,.7f);
    }
    private void hay(Canvas c){
        shade(c,46,-66,20,3.6f);
        for(int i=0;i<22;i++){
            double a=Math.PI*(1.02+i*.0467),b=a+Math.sin(i*5.1)*.7;float x=46+15*(float)Math.cos(a),y=-68+15*(float)Math.sin(a),l=3+i*7%5*.8f,dx=l*(float)Math.cos(b),dy=l*(float)Math.sin(b);
            line(c,x,y,x+dx,y+dy,0xff6e4c1a,1.7f);line(c,x,y,x+dx,y+dy,i%2==0?0xfff1cf62:0xffd0a03a,1);
        }
        blob(27,-67,31,-78,40,-86,53,-85,61,-77,65,-67,46,-64);fill(c,0xfff9dc74,0xffc2902e,1.5f);clip(c);
        for(int i=0;i<60;i++){float x=29+i*29%35,y=-85+i*17%20;line(c,x,y,x+(i%5-2)*2,y+4,i%3==0?0xffa3752a:i%3==1?0xfffff0a6:0xffe0ae42,.9f);}
        c.restore();
        for(int i=0;i<9;i++)line(c,25+i*5,-63.6f+i%3,30+i*5,-63+i%2,i%2==0?0xffe9c04e:0xff9a6c20,.9f);
    }
    /** 100 x 120 for 20 x 24. */
    private Bitmap paintPail(){
        Bitmap picture=blank(100,120);Canvas c=new Canvas(picture);bold=.6f;shade(c,50,106,38,8);
        path.rewind();path.moveTo(18,46);path.cubicTo(20,-2,80,-2,82,46);stroke(c,INK,9);stroke(c,ROPE,4.6f);
        path.rewind();path.moveTo(14,46);path.lineTo(86,46);path.lineTo(77,106);path.quadTo(50,114,23,106);path.close();fill(c,0xffd29a56,0xff83501f,4.4f);
        for(int i=0;i<5;i++)line(c,26+i*12,52,30+i*10,104,0x88492a12,2.4f);
        for(int i=0;i<2;i++){path.rewind();path.moveTo(17+i*4,60+i*32);path.quadTo(50,70+i*32,83-i*4,60+i*32);stroke(c,ROPE_DARK,8);stroke(c,ROPE,4);}
        box.set(12,36,88,58);p.setColor(INK);c.drawOval(box,p);box.set(16,39,84,55);p.setColor(0xffe6bb7c);c.drawOval(box,p);box.set(22,42,78,53);p.setColor(0xff4a2c14);c.drawOval(box,p);
        return picture;
    }

    // ---- a goat: 200 x 170, the hooves at 160, looking to the right; 0 stands, 1 grazes, 2 and 3 walk

    private Bitmap paintGoat(int coat,int pose){
        Bitmap picture=blank(200,170);bold=.55f;goat(new Canvas(picture),coat,pose,true);return picture;
    }
    private void goat(Canvas c,int coat,int pose,boolean shadow){
        int light=new int[]{0xfff1e2c6,0xffd9aa74,0xffb98a5e}[coat],dark=new int[]{0xffb79a72,0xff96633a,0xff6e4628}[coat];
        if(shadow)shade(c,100,159,66,8);
        float step=pose==2?10:pose==3?-10:0;
        leg(c,132,104,132-step,158,mix(dark,0xff3a2818,.35f));leg(c,70,102,66+step,158,mix(dark,0xff3a2818,.35f));
        leg(c,122,108,124+step,160,mix(light,dark,.45f));leg(c,58,104,58-step,160,mix(light,dark,.45f));blob(48,72,38,58,32,60,36,72,46,84);fill(c,light,dark,3.4f);
        blob(46,76,78,66,114,68,142,70,152,86,146,108,122,120,82,120,56,114,42,96);fill(c,light,dark,3.8f);clip(c);
        glow(c,96,124,42,mix(dark,0xbb3a2818,.5f)&0xaaffffff);glow(c,142,84,30,mix(dark,0x883a2818,.35f)&0xaaffffff);glow(c,46,92,20,dark&0x99ffffff);
        for(int i=0;i<150;i++){float x=44+i*37.3f%106,y=68+i*23.7f%50;line(c,x,y,x-3.4f,y+6+i%3,i%3==0?mix(light,0xffffffff,.5f)&0x99ffffff:i%3==1?0x44402a18:dark&0x88ffffff,1.5f);}
        line(c,50,73,140,70,mix(dark,INK,.35f),4.4f);c.restore();c.save();
        if(pose==1){c.translate(140,88);c.rotate(74);}
        else{c.translate(138,84);if(pose>1)c.rotate(8);}
        // Neck, rope collar and head, from where the neck leaves the shoulders.
        blob(-14,14,-8,-14,6,-40,24,-42,26,-24,18,2,8,24);fill(c,light,dark,3.6f);clip(c);
        glow(c,2,8,20,dark&0x99ffffff);for(int i=0;i<44;i++){float x=-10+i*7.3f%34,y=-38+i*13.7f%50;line(c,x,y,x-2,y+7,i%3==0?mix(light,0xffffffff,.5f)&0x99ffffff:0x44402a18,1.5f);}
        c.restore();
        line(c,-3,-17,23,-7,INK,10);line(c,-3,-17,23,-7,ROPE_DARK,7);for(int i=0;i<6;i++)line(c,-2+i*4.6f,-19+i*1.9f,0+i*4.6f,-13+i*1.8f,ROPE,2.8f);
        // Far horn, head, ear, near horn.
        horn(c,14,-44,0xff57462f);blob(4,-46,18,-56,32,-50,46,-34,48,-24,40,-19,26,-22,10,-28);fill(c,mix(light,0xffffffff,.12f),dark,3.6f);
        clip(c);glow(c,46,-24,12,mix(dark,INK,.35f));line(c,22,-46,42,-29,mix(dark,INK,.15f),4);c.restore();
        blob(24,-22,34,-20,30,-2,26,-6);fill(c,mix(light,0xffffffff,.3f),light,2.4f);
        p.setColor(0xff1b120b);c.drawCircle(25,-40,3.8f,p);p.setColor(0xffffffff);c.drawCircle(26.2f,-41.2f,1.3f,p);
        line(c,41,-26,45,-27,INK,2.4f);blob(10,-46,-8,-44,-16,-36,-6,-34,8,-38);fill(c,light,dark,2.8f);horn(c,18,-50,0xff77603f);c.restore();
    }
    private void leg(Canvas c,float x0,float y0,float x1,float y1,int color){
        float kx=(x0+x1)/2+2,ky=(y0+y1)/2;
        line(c,x0,y0,kx,ky,INK,12+6*bold);line(c,kx,ky,x1,y1-6,INK,8+5.5f*bold);line(c,x0,y0,kx,ky,color,12);line(c,kx,ky,x1,y1-6,color,8);
        line(c,x1-1,y1-4,x1+3,y1-3,INK,11);line(c,x1,y1-5,x1+2,y1-4,0xff4d3b2c,5);
    }
    private void horn(Canvas c,float x,float y,int color){
        path.rewind();path.moveTo(x,y);path.cubicTo(x-2,y-22,x-22,y-34,x-42,y-18);stroke(c,INK,8+4*bold);stroke(c,color,7.8f);
        for(int i=1;i<7;i++){float t=i/7f,u=1-t,px=u*u*u*x+3*u*u*t*(x-2)+3*u*t*t*(x-22)+t*t*t*(x-42),py=u*u*u*y+3*u*u*t*(y-22)+3*u*t*t*(y-34)+t*t*t*(y-18);
            double a=-Math.PI/2-t*1.9;line(c,px-3.4f*(float)Math.sin(a),py+3.4f*(float)Math.cos(a),px+3.4f*(float)Math.sin(a),py-3.4f*(float)Math.cos(a),0xff352716,1.8f);}
    }

    // ---- a bed: 56 x 70 in the measures of the map, 4 dots each: 0,0 is the foot of the tile

    private Canvas garden(Bitmap picture,float foot){
        Canvas c=new Canvas(picture);c.scale(4,4);c.translate(28,foot);bold=.6f;
        return c;
    }
    private Bitmap paintSoil(boolean wet){
        Bitmap picture=blank(224,280);soil(garden(picture,66),wet);return picture;
    }
    private void soil(Canvas c,boolean wet){
        int light=wet?0xff6b4327:0xffb27c49,dark=wet?0xff2c180d:0xff6c4425,mid=mix(light,dark,.5f);
        p.setShader(null);p.setColor(mid);c.drawRect(-24,-43,24,-3,p);
        // Three ridges with loose earth on them.
        for(int row=0;row<3;row++){
            float y=-42+row*13;
            shader(new LinearGradient(0,y,0,y+13,new int[]{dark,light,mix(light,dark,.25f),dark},new float[]{0,.36f,.62f,1},Shader.TileMode.CLAMP));
            c.drawRect(-24,y,24,y+13.2f,p);
        }
        p.setShader(null);
        for(int i=0;i<70;i++){
            float x=-22.6f+i*31.7f%45.4f,y=-41+i*17.3f%36,r=.5f+i*7%5*.2f;
            p.setColor(mix(dark,INK,.4f));c.drawCircle(x+.3f,y+.4f,r,p);p.setColor(i%3==0?mix(light,0xffffe2b8,.25f):mid);c.drawCircle(x,y,r*.8f,p);
        }
        if(wet)for(int row=0;row<2;row++)for(int k=0;k<3;k++){float x=-15+k*14+row*4,y=-29.6f+row*13;p.setColor(0xaa7fb2c4);box.set(x-3.6f,y-.8f,x+3.6f,y+.8f);c.drawOval(box,p);line(c,x-1.6f,y-.3f,x+1,y-.3f,0xccdff4fa,.5f);}
        // The low woven edging; the sides are shared with the next bed.
        for(int side=-1;side<2;side+=2){line(c,side*23.4f,-42,side*23.4f,-4,INK,3);for(int i=0;i<13;i++)line(c,side*23.4f-1,-41+i*3,side*23.4f+1,-39.4f+i*3,i%2==0?0xffc08c4e:0xff8a5b2c,1.7f);}
        weave(c,-41,4);weave(c,-1,6);
    }
    private void weave(Canvas c,float foot,float high){
        line(c,-24,foot+.6f,24,foot+.6f,0x55281a10,2.4f);p.setColor(INK);c.drawRect(-24.4f,foot-high-.6f,24.4f,foot+.6f,p);
        int rows=Math.round(high/2);
        for(int row=0;row<rows;row++)for(int k=0;k<8;k++){
            float x=-24+k*6,y=foot-1.1f-row*2;boolean over=(k+row)%2==0;
            line(c,x+.6f,y+(over?.2f:0),x+5.4f,y+(over?-.2f:0),over?0xffb98a50:0xff8a6036,1.8f);
            if(over)line(c,x+1.4f,y-.5f,x+4.4f,y-.6f,0xffd9b176,.5f);
        }
        for(int k=0;k<5;k++){float x=-24+k*12;line(c,x,foot,x,foot-high-1.6f,INK,2.4f);line(c,x,foot-.4f,x,foot-high-1.4f,0xff9c6d3b,1.6f);line(c,x-.3f,foot-1,x-.3f,foot-high-1.2f,0xffd6a869,.5f);}
    }
    private Bitmap paintCrop(int crop,int stage){
        Bitmap picture=blank(224,280);crops(garden(picture,66),crop,stage);return picture;
    }
    private void crops(Canvas c,int crop,int stage){
        for(int i=0;i<5;i++){
            float x=i<3?-15.4f+i*15.4f:-7.8f+(i-3)*15.6f,y=i<3?-25:-11.6f;
            c.save();c.translate(x,y);
            if(i%2==1)c.scale(-1,1);
            if(stage>0){p.setShader(null);p.setColor(0x44180d06);box.set(-6,-1.6f,6.6f,2);c.drawOval(box,p);}
            plant(c,crop,stage,i);c.restore();
        }
        if(stage==0){
            // A stake tells what sleeps there.
            line(c,19,-9,19,-20,INK,2.6f);line(c,19,-9,19,-20,OAK,1.4f);
            path.rewind();path.moveTo(13,-24);path.lineTo(24,-25);path.lineTo(24.4f,-18.6f);path.lineTo(13.4f,-17.8f);path.close();fill(c,0xffe8bd7c,0xffb77c3d,1);
            int ink=crop==1?0xff8a5a2c:crop==2?0xffd98a1c:crop==3?0xffffffff:0xff3c7a2a;
            p.setColor(ink);box.set(17,-23.4f,20.8f,-19.6f);c.drawOval(box,p);
        }
    }
    private void plant(Canvas c,int crop,int stage,int i){
        if(stage==0){
            blob(-5,1,-3.6f,-2.6f,0,-3.8f,3.8f,-2.4f,5,1,0,2);fill(c,0xff9a6a3e,0xff5b371d,.9f);
            if(crop==1){blob(-2.6f,-2,-1,-4.6f,2,-4.4f,3,-2,0,-1);fill(c,0xffe9c17c,0xffb8843f,.8f);}
            else if(crop==2)for(int k=-1;k<2;k++)leaf(c,0,-2.4f,-90+k*32,6,2,0xff5a9a5a);
            else if(crop==3)for(int k=0;k<3;k++){p.setColor(INK);c.drawCircle(-2+k*2,-3-k%2,1.5f,p);p.setColor(0xfffffaf0);c.drawCircle(-2+k*2,-3-k%2,1.05f,p);}
            else for(int k=0;k<2;k++)leaf(c,0,-2.6f,-90+(k*2-1)*38,4,2,LEAF_LIGHT);
            return;
        }
        if(crop==1)potato(c,stage,i);else if(crop==2)pineapple(c,stage);else if(crop==3)cotton(c,stage,i);else herb(c,stage,i);
    }
    private void potato(Canvas c,int stage,int i){
        int n=stage==1?5:stage==2?11:12;
        float size=stage==1?5.4f:7.6f;
        for(int k=0;k<n;k++){
            float t=k/(float)(n-1),a=-90+(t-.5f)*(k%2==0?190:120),up=stage==1?0:k%3*2.6f;
            leaf(c,(t-.5f)*4,-1-up,a,size+k%2*1.4f,size*.56f,stage==3&&k%4==1?0xffc3b842:k%3==0?LEAF_DARK:k%3==1?LEAF:0xff6db53a);
        }
        if(stage<3)return;
        for(int k=0;k<3;k++)flower(c,-4+k*4,-11-(k==1?2.4f:0),1.9f,k==1?0xffd9c2f2:0xfff7f0ff);
        blob(-6.4f,1.4f,-5,-1.8f,-1.6f,-1.8f,-1,1.2f,-3.6f,2.8f);fill(c,0xfff0c988,0xffb8843f,.9f);
        blob(1.4f,2,2.4f,-1,5.4f,-1,6.4f,1.4f,4,3);fill(c,0xffe9bd78,0xffa8733a,.9f);
    }
    private void pineapple(Canvas c,int stage){
        int n=stage==1?7:11;
        float size=stage==1?6.4f:stage==2?11:10;
        for(int side=0;side<2;side++){
            // The hind leaves, the fruit, then the leaves before it.
            for(int k=side;k<n;k+=2){float t=k/(float)(n-1);leaf(c,0,-1,-90+(t-.5f)*(side==0?150:196),size*(side==0?1:.8f),size*.2f,k%3==0?0xff2f7f5e:k%3==1?0xff4da077:0xff7cc28e);}
            if(side==1||stage<3)continue;
            for(int k=-2;k<3;k++)leaf(c,0,-16,-90+k*26,6-Math.abs(k)*.7f,2,k%2==0?0xff4f9a4a:0xff7cc25c);
            blob(-4.2f,-9,-3.4f,-14.6f,0,-16.8f,3.4f,-14.6f,4.2f,-9,2.6f,-4,-2.6f,-4);fill(c,0xffffcf45,0xffd97a1a,1.1f);clip(c);
            for(int k=-4;k<6;k++){line(c,-5+k*2.4f,-18,3+k*2.4f,-3,0xaa8f4a10,.6f);line(c,5-k*2.4f,-18,-3-k*2.4f,-3,0xaa8f4a10,.6f);}
            glow(c,-1.6f,-12.6f,2.6f,0x88fff6bc);c.restore();
        }
    }
    private void cotton(Canvas c,int stage,int i){
        if(stage==1){
            line(c,0,0,0,-5,LEAF_DARK,1.2f);
            for(int k=0;k<4;k++)lobed(c,k%2==0?-2.8f:2.8f,-3.4f-k,2.8f,k<2?LEAF:LEAF_LIGHT);
            return;
        }
        float high=stage==2?14:15.5f;
        for(int k=-1;k<2;k++){line(c,0,0,k*4.4f,-high*.72f,INK,1.9f);line(c,0,0,k*4.4f,-high*.72f,stage==3?0xff8a5c34:0xff6b7a32,1);}
        for(int k=0;k<9;k++)lobed(c,-6+k*5%13,-3-k*1.35f,3.1f,k%3==0?LEAF_DARK:k%3==1?LEAF:stage==3&&k%4==2?0xffb7a03c:0xff74b63c);
        for(int k=0;k<(stage==2?4:5);k++){
            float x=k==4?0:-5+k*3.3f,y=-high+(k%2)*4.4f+(k==4?-1:1.2f);
            if(stage==2){if((k+i)%2==0)flower(c,x,y,2.1f,k%3==0?0xffffe9a0:0xfff7b7c4);else{blob(x-1.6f,y,x,y-2.4f,x+1.6f,y,x,y+1.6f);fill(c,0xffa6d25c,0xff5a8f30,.8f);}continue;}
            p.setShader(null);p.setColor(INK);
            for(int q=0;q<4;q++)c.drawCircle(x+(q%2*2-1)*1.4f,y+(q/2*2-1)*1.2f,2.3f,p);
            for(int q=0;q<4;q++){p.setColor(q>1?0xffe3dccd:0xfffffdf6);c.drawCircle(x+(q%2*2-1)*1.3f,y+(q/2*2-1)*1.1f,1.75f,p);}
            p.setColor(0xffffffff);c.drawCircle(x-.4f,y-.7f,1.6f,p);
        }
    }
    private void herb(Canvas c,int stage,int i){
        int n=stage==1?5:9;
        float size=stage==1?5.4f:8.4f;
        for(int k=0;k<n;k++){float t=k/(float)(n-1);leaf(c,0,-.6f,-90+(t-.5f)*(k%2==0?186:120),size,size*.36f,k%3==0?LEAF_DARK:k%3==1?0xff5fae3c:LEAF_LIGHT);}
        if(stage==1)return;
        for(int k=-1;k<2;k++){
            float x=k*(stage==2?2.6f:4.6f),y=stage==2?-10-(k==0?1.6f:0):-13.6f-(k==0?2.6f:0);
            line(c,0,-2,x,y,INK,1.6f);line(c,0,-2,x,y,0xff7fae4a,.9f);
            if(stage==2){blob(x-1.2f,y+.8f,x-1,y-1.6f,x,y-2.8f,x+1,y-1.6f,x+1.2f,y+.8f);fill(c,0xfffbfff0,0xffb9d68a,.8f);}
            else flower(c,x,y,3,0xffffffff);
        }
        if(stage==3)for(int k=0;k<2;k++)flower(c,-2.4f+k*5,-9.6f,2.3f,0xfffdf6f8);
    }

    // ---- pictures for the windows: 240 x 240, and the medals

    private Bitmap paintIcon(int cell){
        Bitmap picture=blank(240,240);Canvas c=new Canvas(picture);bold=.85f;
        if(cell==0){
            limb(c,24,15,8,214,110,190,232,206);limb(c,12,7,176,202,204,176,222,176);
            leaf(c,40,204,-130,44,20,LEAF);leaf(c,52,204,-70,36,17,LEAF_LIGHT);leaf(c,214,206,40,30,14,LEAF);c.translate(26,-4);c.scale(1.2f,1.2f);sitting(c,SIT);
        }else if(cell==1){
            shade(c,120,222,104,12);
            c.save();c.translate(2,4);c.scale(1.16f,1.16f);goat(c,0,0,false);c.restore();c.translate(120,226);c.scale(3.5f,3.5f);
            for(int h=0;h<2;h++)log(c,-33,-7-h*9,33,-8-h*9+(h==0?1:-1),4,h==0?0xffb89c76:DRIFT);
            post(c,-25,-1,29);post(c,25,-1,27);tuft(c,-14,1,7);tuft(c,10,1,6);
        }else if(cell==2)cup(c);
        else{
            c.translate(120,226);c.scale(4.25f,4.25f);soil(c,cell==3);
            if(cell>3)crops(c,cell-3,3);
        }
        return picture;
    }
    private void cup(Canvas c){
        shade(c,116,216,84,13);
        // Handle, staves, two bands of rope, and milk to the brim.
        path.rewind();path.moveTo(170,96);path.cubicTo(232,86,232,176,164,172);stroke(c,INK,28);stroke(c,0xffa8692f,18);stroke(c,0xffdfa45e,5);
        path.rewind();path.moveTo(38,70);path.lineTo(188,70);path.lineTo(174,204);path.quadTo(113,222,52,204);path.close();fill(c,0xffdba25d,0xff87511f,7);clip(c);
        for(int i=0;i<6;i++){line(c,58+i*22,74,64+i*19.6f,214,0xaa52300f,4);line(c,63+i*22,78,69+i*19.6f,210,0x55ffe5b4,3);}
        shader(new LinearGradient(38,0,188,0,new int[]{0x55fff0c8,0x00ffffff,0x773a1f0a},new float[]{0,.4f,1},Shader.TileMode.CLAMP));c.drawRect(30,60,196,224,p);p.setShader(null);
        c.restore();
        for(int i=0;i<2;i++){path.rewind();path.moveTo(42+i*9,112+i*62);path.quadTo(113,132+i*62,184-i*9,112+i*62);stroke(c,INK,17);stroke(c,ROPE_DARK,12);
            for(int k=0;k<11;k++){float t=k/10f,x=46+i*9+(134-i*18)*t,y=112+i*62+20*2*t*(1-t);line(c,x-3,y+4,x+4,y-4,ROPE,5);}}
        box.set(32,44,194,98);p.setColor(INK);c.drawOval(box,p);box.set(37,48,189,93);p.setColor(0xffe9bd7e);c.drawOval(box,p);
        box.set(48,54,178,90);p.setColor(0xffb9a58a);c.drawOval(box,p);
        box.set(49,58,177,90);shader(new RadialGradient(98,68,88,0xffffffff,0xffe6e2d6,Shader.TileMode.CLAMP));c.drawOval(box,p);p.setShader(null);
        for(int i=0;i<3;i++){p.setColor(0xffcfcabb);c.drawCircle(136+i*10,78-i*4,4.4f-i*.7f,p);p.setColor(0xffffffff);c.drawCircle(135+i*10,77-i*4,3.2f-i*.6f,p);}
        // A drop has run over.
        blob(56,80,86,86,82,104,79,134,70,142,63,130,62,104);fill(c,0xffffffff,0xffe6e2d6,3);box.set(50,60,120,88);p.setColor(0xfffdfcf8);c.drawOval(box,p);
    }
    private Bitmap paintMedal(int index,boolean earned){
        Bitmap picture=blank(MEDAL,MEDAL);Canvas c=new Canvas(picture);bold=1;medal(c,index);
        if(earned)return picture;
        // Not yet: the same thing, grey and faint.
        Bitmap faint=blank(MEDAL,MEDAL);ColorMatrix grey=new ColorMatrix();grey.setSaturation(.06f);
        Paint pale=new Paint(Paint.FILTER_BITMAP_FLAG);pale.setColorFilter(new ColorMatrixColorFilter(grey));pale.setAlpha(120);
        new Canvas(faint).drawBitmap(picture,0,0,pale);picture.recycle();
        return faint;
    }
    private void medal(Canvas c,int index){
        c.translate(MEDAL/2f,MEDAL/2f);p.setShader(null);p.setColor(0x55140c06);c.drawCircle(1,5,97,p);p.setColor(INK);c.drawCircle(0,0,98,p);
        shader(new LinearGradient(-60,-90,60,90,new int[]{0xfffff0b4,0xffd79a3c,0xff8a531d,0xffe2ad56},new float[]{0,.38f,.78f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,95,p);p.setShader(null);
        // Notches round the bronze rim.
        for(int i=0;i<36;i++){c.save();c.rotate(i*10);line(c,0,-93,0,-85,0x996a3c12,3);line(c,2,-93,2,-85,0x77fff0c0,1.6f);c.restore();}
        p.setColor(INK);c.drawCircle(0,0,82,p);
        shader(new RadialGradient(-22,-30,120,new int[]{0xffc58a4e,0xff93592b,0xff54301a},new float[]{0,.55f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,79,p);p.setShader(null);
        path.rewind();path.addCircle(0,0,79,Path.Direction.CW);c.save();c.clipPath(path);
        for(int i=0;i<9;i++){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(i%2==0?2.4f:1.4f);p.setColor(0x443a1d0c);box.set(-30-i*15,-150-i*11,54+i*16,-10+i*17);c.drawOval(box,p);}
        p.setStrokeWidth(9);p.setColor(0x55200f06);c.drawCircle(0,3,78,p);p.setStyle(Paint.Style.FILL);sign(c,index);c.restore();
    }
    private void sign(Canvas c,int index){
        switch(index){
            case 0->{ // Tent.
                shade(c,0,44,58,8);
                path.rewind();path.moveTo(-8,-40);path.lineTo(34,-34);path.lineTo(60,42);path.lineTo(16,46);path.close();fill(c,0xffd9c496,0xff9c8054,4);
                path.rewind();path.moveTo(-8,-40);path.lineTo(18,46);path.lineTo(-54,44);path.close();fill(c,0xfffff2cf,0xffd8bd87,4);
                path.rewind();path.moveTo(-10,-14);path.lineTo(4,45);path.lineTo(-34,44);path.close();fill(c,0xff24140b,0xff5c3a1e,2);
                line(c,-14,-54,22,47,0xff6a4220,5);line(c,-2,-54,-56,46,0xff6a4220,5);blob(28,2,42,0,44,16,30,18);fill(c,0xffd8432f,0xff8f221c,2.4f);
            }
            case 1->{ // Campfire.
                for(int i=0;i<7;i++)stone(c,-48+i*16,43+(i%2==0?0:5),11,8);
                c.save();c.translate(0,30);log(c,-40,8,34,-8,13,WOOD);log(c,40,8,-34,-8,13,OAK);c.restore();glow(c,0,0,66,0x88ffb03a);
                blob(-30,30,-36,4,-20,-14,-18,-34,-2,-60,4,-34,20,-28,22,-10,36,2,30,30,0,38);fill(c,0xffff9a2a,0xffdf3a1c,4);
                blob(-16,32,-18,10,-4,-6,0,-26,10,-4,18,12,14,32,0,37);fill(c,0xfffff3a0,0xffffb52c,0);
            }
            case 2->{ // Fish.
                c.rotate(-14);blob(30,-2,58,-30,62,-26,54,0,62,28,58,32);fill(c,0xff5fb3c9,0xff27637f,4);
                blob(-8,-22,8,-44,28,-32,18,-14);fill(c,0xff5fb3c9,0xff27637f,3.4f);
                blob(-60,2,-40,-22,-4,-30,28,-14,40,0,28,14,-4,28,-42,22);fill(c,0xffa9e2ea,0xff2f7f9e,4);clip(c);glow(c,-14,30,46,0xccf4fbf2);
                for(int row=0;row<4;row++)for(int k=0;k<6;k++)arc(c,-24+k*11+row%2*5,-18+row*11,6,0x77235a74,2.2f);
                line(c,-34,-24,-30,22,0xaa235a74,3.4f);c.restore();blob(-14,10,8,14,4,28,-10,24);fill(c,0xff7cc8d8,0xff2f7f9e,3);
                p.setColor(0xffffe9a8);c.drawCircle(-44,-4,6.6f,p);p.setColor(0xff14100c);c.drawCircle(-44,-4,4,p);p.setColor(0xffffffff);c.drawCircle(-45.4f,-5.6f,1.5f,p);
                line(c,-58,8,-48,9,INK,2.6f);
            }
            case 3->raft(c,0,1);
            case 4->{ // The raft with its sail set.
                raft(c,26,.82f);line(c,-6,30,-2,-64,INK,10);line(c,-6,30,-2,-64,0xffb87a3c,6);
                path.rewind();path.moveTo(2,-56);path.cubicTo(48,-46,52,-6,42,16);path.quadTo(22,8,-1,14);path.close();fill(c,0xfffff4d4,0xffd9bd86,4);
                clip(c);for(int i=0;i<3;i++)line(c,0,-34+i*18,52,-28+i*18,0x778a6430,2);glow(c,40,-10,22,0x66a07a44);c.restore();
                path.rewind();path.moveTo(-8,-50);path.quadTo(-38,-14,-42,12);path.quadTo(-24,6,-8,12);path.close();fill(c,0xffe8512f,0xff9c281c,3.6f);
                blob(-2,-64,22,-70,20,-58);fill(c,0xffe8512f,0xff9c281c,2.4f);
            }
            case 5->{ // Cave.
                for(float[] s:new float[][]{{-30,-34,24,18},{4,-44,28,18},{36,-28,22,20}})stone(c,s[0],s[1],s[2],s[3]);
                path.rewind();path.moveTo(-32,48);path.lineTo(-32,4);path.cubicTo(-30,-40,30,-40,32,4);path.lineTo(32,48);path.close();
                shader(new RadialGradient(4,18,56,new int[]{0xffffb23e,0xff5a2c12,0xff0b0706},new float[]{0,.34f,.9f},Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
                for(float[] s:new float[][]{{-44,32,19,20},{44,34,19,19},{-44,0,17,17},{45,2,17,18}})stone(c,s[0],s[1],s[2],s[3]);
                for(int i=0;i<3;i++){blob(-18+i*17,-22-i%2*5,-10+i*17,-24-i%2*5,-13+i*17,-4-i%2*6);fill(c,0xffa9a08e,0xff57524a,2);}
                // The lantern that is needed there.
                line(c,-2,8,10,8,INK,3);blob(-4,14,4,9,12,14,12,32,-4,32);fill(c,0xfffff2a8,0xffffa52a,3);line(c,-6,33,14,33,INK,5);
            }
            case 6->{ // Chest.
                shade(c,0,44,58,8);glow(c,0,-10,58,0x99ffd75a);
                path.rewind();path.moveTo(-50,-14);path.cubicTo(-50,-56,50,-56,50,-14);path.close();fill(c,0xffb5702f,0xff6e3f18,4);
                p.setColor(0xff2a1408);c.drawRect(-48,-14,48,0,p);
                for(int i=0;i<9;i++){float x=-40+i*10,y=-4-(i*5%3)*4;p.setColor(INK);c.drawCircle(x,y,8,p);p.setColor(i%3==0?0xffffe58a:0xfff2b632);c.drawCircle(x,y,6,p);line(c,x-2,y-3,x+1,y-4,0xccffffff,2);}
                path.rewind();path.moveTo(-52,0);path.lineTo(52,0);path.lineTo(48,44);path.lineTo(-48,44);path.close();fill(c,0xffc67f38,0xff7a461b,4);
                line(c,-48,16,48,16,0x774a270d,3);line(c,-47,30,47,30,0x774a270d,3);
                for(int side=-1;side<2;side+=2){line(c,side*34,2,side*32,42,INK,12);line(c,side*34,2,side*32,42,0xffe8b84c,7);line(c,side*36,-20,side*26,-40,INK,11);line(c,side*36,-20,side*26,-40,0xffe8b84c,6.4f);}
                blob(-10,2,10,2,9,22,0,27,-9,22);fill(c,0xffffdf7c,0xffc18428,3);p.setColor(INK);c.drawCircle(0,11,3.6f,p);line(c,0,12,0,19,INK,3);
            }
            case 7->{ // Lighthouse.
                for(int side=-1;side<2;side+=2){path.rewind();path.moveTo(0,-38);path.lineTo(side*84,-62);path.lineTo(side*84,-14);path.close();
                    shader(new LinearGradient(0,0,side*80,0,0xddfff0a0,0x00fff0a0,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);}
                for(float[] s:new float[][]{{-26,46,22,13},{22,48,24,13},{0,44,18,11}})stone(c,s[0],s[1],s[2],s[3]);
                path.rewind();path.moveTo(-13,-26);path.lineTo(13,-26);path.lineTo(20,42);path.lineTo(-20,42);path.close();fill(c,0xfffff6e2,0xffd6c6a6,4);
                clip(c);for(int i=0;i<2;i++){p.setColor(0xffcf3b2a);c.drawRect(-24,-16+i*26,24,-3+i*26,p);}
                shader(new LinearGradient(-18,0,20,0,0x00000000,0x66301a10,Shader.TileMode.CLAMP));c.drawRect(-24,-30,24,46,p);p.setShader(null);c.restore();
                box.set(-10,-48,10,-28);p.setColor(INK);c.drawRect(-13,-50,13,-26,p);p.setColor(0xffffe06a);c.drawRect(box,p);p.setColor(0xffffffff);c.drawCircle(0,-38,5,p);
                line(c,-19,-26,19,-26,INK,6);blob(-17,-49,0,-68,17,-49);fill(c,0xffd8432f,0xff8f221c,3.4f);
                blob(-6,42,-6,26,0,20,6,26,6,42);fill(c,0xff5b3a20,0xff24140b,2);
            }
            case 8->sun(c,"10");
            case 9->sun(c,"30");
            case 10->{ // Footsteps in the sand.
                foot(c,-22,18,1,-10);foot(c,24,-16,-1,8);
            }
            case 11->{ // Hammer and axe.
                c.save();c.rotate(42);log(c,0,54,0,-38,10,OAK);
                blob(-28,-50,-14,-54,16,-54,26,-46,26,-34,14,-30,-26,-32);fill(c,0xffd3d7d6,0xff6f7678,4);line(c,-20,-48,16,-49,0xaaffffff,3);lash(c,0,-26,7);c.restore();
                c.save();c.rotate(-42);log(c,0,54,0,-44,10,WOOD);
                path.rewind();path.moveTo(-6,-50);path.lineTo(10,-50);path.lineTo(10,-26);path.lineTo(-6,-28);path.quadTo(-22,-22,-34,-12);path.quadTo(-42,-38,-32,-62);path.quadTo(-20,-52,-6,-50);path.close();fill(c,0xffe2e6e4,0xff7d8588,4);
                path.rewind();path.moveTo(-34,-13);path.quadTo(-42,-38,-32,-61);stroke(c,0xddffffff,3);lash(c,0,-38,8);c.restore();
            }
            case 12->{c.save();c.translate(-72,-76);c.scale(.80f,.80f);line(c,30,172,172,168,INK,18);line(c,30,172,172,168,0xffc99a5e,11);line(c,34,169,168,165,0xffe9c58c,3);sitting(c,SIT);c.restore();}
            case 13->{c.save();c.translate(-66,-52);c.scale(.66f,.66f);goat(c,0,0,true);c.restore();tuft(c,-46,56,18);tuft(c,44,55,16);tuft(c,8,56,12);}
            case 14->{ // Sprout.
                blob(-52,40,-34,20,0,14,34,20,52,40,30,52,-30,52);fill(c,0xff9a663a,0xff4f2f18,4);
                clip(c);for(int i=0;i<16;i++){p.setColor(i%2==0?0xffc08a56:0xff3e2412);c.drawCircle(-42+i*23%88,24+i*11%24,2.6f,p);}c.restore();
                line(c,0,22,2,-22,INK,11);line(c,0,22,2,-22,0xff6fae3a,6);
                leaf(c,2,-8,-158,52,30,LEAF);leaf(c,2,-14,-28,54,32,LEAF_LIGHT);leaf(c,2,-20,-94,38,18,0xffb7e05f);
            }
            default->{ // The four isles.
                path.rewind();path.moveTo(-54,-40);path.lineTo(-20,-48);path.lineTo(18,-38);path.lineTo(54,-46);path.lineTo(52,40);path.lineTo(18,48);path.lineTo(-20,38);path.lineTo(-54,46);path.close();
                fill(c,0xfff9e4b2,0xffd6ab66,4);clip(c);
                c.save();c.scale(.88f,.84f);p.setShader(null);p.setColor(0xff8fcfd6);c.drawPath(path,p);c.restore();
                for(int i=0;i<12;i++){float x=-46+i*31%92,y=-34+i*19%70;arc(c,x,y,4,0x88ffffff,2);}
                line(c,-20,-60,-20,60,0x55472a10,3);line(c,18,-60,18,60,0x55472a10,3);c.restore();
                for(float[] s:new float[][]{{-32,-20,15,12},{34,-22,11,8},{-32,24,10,9},{30,24,14,10}}){
                    blob(s[0]-s[2],s[1],s[0]-s[2]*.4f,s[1]-s[3],s[0]+s[2]*.7f,s[1]-s[3]*.8f,s[0]+s[2],s[1]+s[3]*.3f,s[0]+s[2]*.2f,s[1]+s[3],s[0]-s[2]*.7f,s[1]+s[3]*.8f);fill(c,0xfff0d694,0xffd2aa62,3);
                    glow(c,s[0],s[1],s[2]*.8f,0xff4d9433);glow(c,s[0]-2,s[1]-2,s[2]*.5f,0xff7cc24a);
                }
                // The compass in the middle.
                p.setColor(INK);c.drawCircle(0,0,21,p);p.setColor(0xffe8b84c);c.drawCircle(0,0,18.6f,p);p.setColor(0xff1d4f52);c.drawCircle(0,0,15,p);
                for(int i=0;i<4;i++){c.save();c.rotate(i*90);path.rewind();path.moveTo(0,-22);path.lineTo(5,-4);path.lineTo(0,0);path.close();p.setColor(i==0?0xffd8432f:0xffcda24e);c.drawPath(path,p);
                    path.rewind();path.moveTo(0,-22);path.lineTo(-5,-4);path.lineTo(0,0);path.close();p.setColor(i==0?0xffff8a6a:0xfffff2cf);c.drawPath(path,p);c.restore();}
            }
        }
    }
    private void raft(Canvas c,float down,float size){
        c.save();c.translate(0,down);c.scale(size,size);
        for(int i=0;i<3;i++){path.rewind();path.moveTo(-70,24+i*13);for(int k=0;k<6;k++)path.quadTo(-58+k*24+i*6,14+i*13,-46+k*24+i*6,24+i*13);stroke(c,i==0?0xff9fe0ea:i==1?0xff4fa6bd:0xff2c7a94,6);}
        for(int i=0;i<5;i++){float y=-22+i*9.5f,x=-44-i*2.6f;line(c,x,y,-x,y,INK,13);line(c,x,y,-x,y,i%2==0?0xffb97c3e:0xffcf9450,8.6f);line(c,x+4,y-2,-x-6,y-2,0x88ffe2ae,2);
            p.setColor(0xfff0cd92);c.drawCircle(-x,y,4.4f,p);p.setColor(0xff9a6530);c.drawCircle(-x,y,1.8f,p);}
        for(int side=-1;side<2;side+=2)for(int i=0;i<3;i++){float x=side*26+i*4.6f-4.6f;line(c,x-side*2,-28,x+side*2,22,ROPE_DARK,5);line(c,x-side*2,-28,x+side*2,22,ROPE,2.6f);}
        if(size==1){line(c,-30,-34,40,12,INK,9);line(c,-30,-34,40,12,0xffe0ad68,5);blob(34,2,54,14,52,24,38,18);fill(c,0xffe0ad68,0xffa8692f,3.4f);}
        c.restore();
    }
    private void sun(Canvas c,String days){
        for(int i=0;i<16;i++){c.save();c.rotate(i*22.5f);blob(-7,-40,-5,i%2==0?-58:-50,0,i%2==0?-70:-58,5,i%2==0?-58:-50,7,-40);fill(c,i%2==0?0xffffd64a:0xffff9a2e,i%2==0?0xffff9a2e:0xffd8541c,3);c.restore();}
        p.setColor(INK);c.drawCircle(0,0,44,p);
        shader(new RadialGradient(-12,-16,58,new int[]{0xfffff4b0,0xffffcf45,0xfff08a22},new float[]{0,.5f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,41,p);p.setShader(null);
        p.setTypeface(Typeface.create(Typeface.SERIF,Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(52);
        p.setColor(0xbbfff6cc);c.drawText(days,0,19.6f,p);p.setColor(0xff5a2a0e);c.drawText(days,0,17.6f,p);p.setTypeface(null);
    }
    private void foot(Canvas c,float x,float y,float side,float turn){
        c.save();c.translate(x,y);c.rotate(turn);c.scale(side,1);
        for(int layer=0;layer<2;layer++){
            int top=layer==0?0xff2b170b:0xfff4d9a2,low=layer==0?0xff2b170b:0xffc79a5a;
            c.save();if(layer==0)c.translate(0,3);blob(-15,-10,-4,-20,10,-14,12,2,7,14,9,28,2,38,-9,36,-12,24,-10,10);fill(c,top,low,layer==0?4:0);
            for(int i=0;i<5;i++){float r=6.4f-i*.8f;p.setShader(null);p.setColor(top);c.drawCircle(-13+i*6.6f,-29+i*i*.62f+(i==0?1:0),r+(layer==0?2:0),p);}
            c.restore();
        }
        c.restore();
    }

    // ---- brushes

    /** Drawn smaller than painted, so it gets the smaller sizes as well. */
    private static Bitmap blank(int wide,int high){
        Bitmap picture=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);
        picture.setHasMipMap(true);return picture;
    }
    /** Painted large for its fine lines, kept at half the size: about two dots for one of the map. */
    private static Bitmap half(Bitmap large){
        Bitmap small=Bitmap.createScaledBitmap(large,large.getWidth()/2,large.getHeight()/2,true);small.setHasMipMap(true);large.recycle();
        return small;
    }
    /** A closed soft shape through the middles between the given corners. */
    private void blob(float... at){
        int n=at.length;
        path.rewind();path.moveTo((at[n-2]+at[0])/2,(at[n-1]+at[1])/2);
        for(int i=0;i<n;i+=2)path.quadTo(at[i],at[i+1],(at[i]+at[(i+2)%n])/2,(at[i+1]+at[(i+3)%n])/2);
        path.close();
    }
    /** The last shape, lighter above and darker below, with a dark edge. */
    private void fill(Canvas c,int top,int low,float edge){
        path.computeBounds(bounds,true);p.setStyle(Paint.Style.FILL);
        shader(new LinearGradient(bounds.left+bounds.width()*.3f,bounds.top,bounds.left+bounds.width()*.7f,bounds.bottom,top,low,Shader.TileMode.CLAMP));
        c.drawPath(path,p);p.setShader(null);
        if(edge>0)stroke(c,INK,edge*bold);
    }
    /** The paint's own colour would thin the shader out. */
    private void shader(Shader shader){p.setStyle(Paint.Style.FILL);p.setColor(0xff000000);p.setShader(shader);}
    private void stroke(Canvas c,int color,float wide){
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(wide);p.setColor(color);
        c.drawPath(path,p);p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.BUTT);
    }
    /** What follows stays inside the last shape, until restore. */
    private void clip(Canvas c){c.save();c.clipPath(path);}
    private void glow(Canvas c,float x,float y,float r,int color){
        p.setStyle(Paint.Style.FILL);shader(new RadialGradient(x,y,r,new int[]{color,color,color&0xffffff},new float[]{0,.35f,1},Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);p.setShader(null);
    }
    private void line(Canvas c,float x0,float y0,float x1,float y1,int color,float wide){
        p.setShader(null);p.setColor(color);p.setStrokeWidth(wide);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
        c.drawLine(x0,y0,x1,y1,p);p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.BUTT);
    }
    private void arc(Canvas c,float x,float y,float r,int color,float wide){
        p.setShader(null);p.setColor(color);p.setStrokeWidth(wide);p.setStyle(Paint.Style.STROKE);
        box.set(x-r,y-r,x+r,y+r);c.drawArc(box,20,140,false,p);p.setStyle(Paint.Style.FILL);
    }
    private void log(Canvas c,float x0,float y0,float x1,float y1,float wide,int color){
        float dx=x1-x0,dy=y1-y0,l=Math.max(.01f,(float)Math.hypot(dx,dy)),nx=dy/l,ny=-dx/l;
        if(ny>0||ny==0&&nx>0){nx=-nx;ny=-ny;}
        line(c,x0,y0,x1,y1,INK,wide*(.94f+.44f*bold));line(c,x0,y0,x1,y1,color,wide*.92f);
        float o=wide*.24f;
        line(c,x0+nx*o,y0+ny*o,x1+nx*o,y1+ny*o,mix(color,0xffffecc8,.5f),wide*.24f);line(c,x0-nx*o,y0-ny*o,x1-nx*o,y1-ny*o,mix(color,INK,.38f),wide*.26f);
    }
    /** From its stalk, in degrees: 0 points to the right, -90 up. */
    private void leaf(Canvas c,float x,float y,float angle,float length,float wide,int color){
        c.save();c.translate(x,y);c.rotate(angle);
        path.rewind();path.moveTo(0,0);path.cubicTo(length*.25f,-wide*.62f,length*.7f,-wide*.5f,length,0);path.cubicTo(length*.7f,wide*.5f,length*.25f,wide*.62f,0,0);path.close();
        float edge=Math.max(.7f,wide*.16f);
        shader(new LinearGradient(0,-wide*.4f,0,wide*.4f,mix(color,0xfff4ffb0,.22f),mix(color,0xff12381a,.32f),Shader.TileMode.CLAMP));c.drawPath(path,p);
        stroke(c,0xff17301a,edge*bold);line(c,length*.1f,0,length*.8f,0,mix(color,0xfff4ffb0,.5f),edge*.55f);c.restore();
    }
    /** A cotton leaf with three points. */
    private void lobed(Canvas c,float x,float y,float r,int color){
        for(int k=-1;k<2;k++)leaf(c,x,y+r*.4f,-90+k*52,r*1.35f,r*.9f,color);
    }
    private void flower(Canvas c,float x,float y,float r,int color){
        p.setShader(null);p.setColor(INK);
        for(int k=0;k<5;k++){double a=k*Math.PI*.4-1.57;c.drawCircle(x+r*.62f*(float)Math.cos(a),y+r*.62f*(float)Math.sin(a),r*.66f,p);}
        for(int k=0;k<5;k++){double a=k*Math.PI*.4-1.57;p.setColor(k==2||k==3?mix(color,0xffb79aa8,.25f):color);c.drawCircle(x+r*.6f*(float)Math.cos(a),y+r*.6f*(float)Math.sin(a),r*.48f,p);}
        p.setColor(0xffc97a14);c.drawCircle(x,y,r*.42f,p);p.setColor(0xffffcf3e);c.drawCircle(x-.1f*r,y-.1f*r,r*.3f,p);
    }
    private void tuft(Canvas c,float x,float y,float high){
        for(int i=-2;i<3;i++)line(c,x+i*high*.14f,y,x+i*high*.34f,y-high+Math.abs(i)*high*.2f,i%2==0?0xff4c8a2b:0xff8cc24a,Math.max(.8f,high*.13f));
    }
    private void shade(Canvas c,float x,float y,float wide,float high){
        p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(0x4d1d1a10);box.set(x-wide,y-high,x+wide,y+high);c.drawOval(box,p);
    }
    private void stone(Canvas c,float x,float y,float wide,float high){
        blob(x-wide,y+high*.4f,x-wide*.8f,y-high*.7f,x-wide*.1f,y-high*1.2f,x+wide*.8f,y-high*.8f,x+wide*1.05f,y+high*.3f,x+wide*.4f,y+high*1.05f,x-wide*.5f,y+high);
        fill(c,0xffd3ccba,0xff66625a,Math.max(.9f,Math.min(3.4f,wide*.16f)));
        line(c,x-wide*.45f,y-high*.45f,x+wide*.05f,y-high*.75f,0x99fffbec,Math.max(.6f,wide*.1f));
        line(c,x+wide*.1f,y-high*.1f,x+wide*.45f,y+high*.3f,0x55302e2a,Math.max(.6f,wide*.09f));
    }
    private static int mix(int a,int b,float t){
        int out=0;
        for(int shift=0;shift<32;shift+=8){int from=a>>>shift&255,to=b>>>shift&255;out|=Math.round(from+(to-from)*t)<<shift;}
        return out;
    }
}
