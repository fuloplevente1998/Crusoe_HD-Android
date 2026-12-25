package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.util.Random;

/**
 * Paints the tent from the inside for TentArt: sailcloth over a ridge pole, its sides rolled down so that one can see in,
 * and the three things that belong to it. The measures are those of RoomPieces: a cell is 100 wide and 82 deep.
 */
class TentPieces extends RoomPieces {
    static final int CLOTH=0xffe8d9b6;
    /** The floor; where the cloth meets the ground on the left; the ridge pole and how high it is. */
    static final float BROAD=300,LONG=328,FOOT=-46,MID=150,PEAK=290;

    /** How high the cloth of the sides is left at that depth, and where it is then, on the left. */
    private static float rim(float y){return y>=62?58-(y-62)*.03f:58+(PEAK-58)*(float)Math.pow(1-y/62,1.6);}
    private static float slope(float z){return FOOT+(MID-FOOT)*z/PEAK;}
    private static float at(int side,float x){return side<0?x:BROAD-x;}
    private void fold(Canvas c,float x0,float y0,float x1,float y1,float x2,float y2,float w){
        soft(w*.55f);curve(c,x0,y0,x1,y1,x2,y2,0x44604020,w);curve(c,x0+w*.8f,y0,x1+w*.9f,y1,x2+w,y2,0x66fffbe8,w*.7f);soft(0);
    }
    void stitches(Canvas c,float x0,float y0,float x1,float y1,float every){
        float dx=x1-x0,dy=y1-y0,l=(float)Math.hypot(dx,dy);dx/=l;dy/=l;
        line(c,x0,y0,x1,y1,tone(0x88866a40),1.6f);for(float t=2;t<l-2;t+=every)line(c,x0+dx*t-dy*2.6f,y0+dy*t+dx*2.6f,x0+dx*(t+2.4f)+dy*2.6f,y0+dy*(t+2.4f)-dx*2.6f,tone(0xcc7a5a30),1.2f);
    }
    void patch(Canvas c,float x,float y,float w,float h,float turn,int color){
        c.save();c.translate(x,y);c.rotate(turn);path.rewind();path.moveTo(-w,-h);path.lineTo(w,-h+1.6f);path.lineTo(w-1.4f,h);path.lineTo(-w+1,h-1.4f);path.close();edge=path;form(c,color,2.4f,.9f);
        stitches(c,-w,-h,w,-h+1.6f,6);stitches(c,w,-h,w-1,h,6);stitches(c,w,h,-w,h-1,6);stitches(c,-w,h,-w,-h,6);c.restore();
    }
    void peg(Canvas c,float x,float y,int side){
        soft(2);p.setShader(null);p.setColor(0x66201408);box.set(x-10,y-3,x+10,y+5);c.drawOval(box,p);soft(0);wood(c,x,y,x+side*7,y-20,7,0xffb07840);
        line(c,x-4+side*4,y-11,x+4+side*4,y-14,INK,4.4f);line(c,x-4+side*4,y-11,x+4+side*4,y-14,ROPE,2.8f);
    }
    private void cord(Canvas c,float x0,float y0,float x1,float y1){curve(c,x0,y0,(x0+x1)/2,(y0+y1)/2+9,x1,y1,mix(ROPE,INK,.75f),5);curve(c,x0,y0,(x0+x1)/2,(y0+y1)/2+9,x1,y1,ROPE,3.2f);}
    /** Cloth that is rolled up along the path, tied here and there. */
    private void roll(Canvas c,Path along,float w){
        Path way=new Path(along);stroke(c,way,INK,w+2.6f);stroke(c,way,mix(CLOTH,INK,.28f),w);
        way.offset(-1,-w*.16f);stroke(c,way,CLOTH,w*.62f);way.offset(-.6f,-w*.12f);stroke(c,way,0xfffaf2dc,w*.2f);
    }
    private void tie(Canvas c,float x,float y,float half,boolean flat){for(int i=0;i<2;i++){float o=(i-.5f)*4.6f;for(int k=0;k<2;k++){int color=k==0?mix(ROPE,INK,.8f):ROPE;float w=k==0?5:3.2f;if(flat)line(c,x+o,y-half,x+o,y+half,color,w);else line(c,x-half,y+o,x+half,y+o,color,w);}}}

    // ---- the tent

    Piece shell(){return piece(-250,-350,800,830,c->{
        random=new Random(19);sun(-.4f,-.85f,.3f,0xfffff4d8,0xffffffff);
        ground(c);
        for(int side=-1;side<2;side+=2){float x=at(side,-196);cord(c,MID,-PEAK-6,x,-32);peg(c,x,-22,side);}
        floor(c);gable(c);sheet(c,-1);sheet(c,1);
        // The crossed poles at the back, and the ridge pole that comes toward us, cut off.
        wood(c,at(1,FOOT-6),12,MID-24,-PEAK-38,15,0xff94602f);wood(c,FOOT-6,12,MID+24,-PEAK-38,15,0xffb0743a);
        soft(5);p.setShader(null);p.setColor(0x55301c0c);c.drawRect(MID+4,-PEAK+18,MID+17,-PEAK+76,p);soft(0);
        wood(c,MID,-PEAK-14,MID,-PEAK+62,18,0xffa5703a);box.set(MID-9.6f,-PEAK+53,MID+9.6f,-PEAK+72);p.setShader(null);p.setColor(INK);c.drawOval(box,p);box.inset(1.6f,1.6f);p.setColor(0xffe0b880);c.drawOval(box,p);box.inset(3.4f,3.4f);p.setColor(0xffb98a54);c.drawOval(box,p);
        for(int i=0;i<4;i++){float y=-PEAK-13+i*6;for(int k=0;k<2;k++){line(c,MID-15+i,y+(i%2==0?5:-3),MID+15-i,y+(i%2==0?-3:5),k==0?mix(ROPE,INK,.8f):i%2==0?ROPE:0xffba9250,k==0?7:4.8f);}}
        for(int side=-1;side<2;side+=2){float x=at(side,FOOT+6);for(int i=0;i<3;i++)lash(c,x-side*i*47,-10-i*70,9,false);}
        for(int i=0;i<16;i++){int side=i%2==0?-1:1;grass(c,at(side,FOOT-12-noise(i)*16),20+i/2*44+noise(i+5)*18,17+i%3*5,i%3==0?0xff6f9c3c:0xff55883a);}
        for(int i=0;i<8;i++){int side=i%2==0?-1:1;peg(c,at(side,FOOT-13),52+i/2*84,side);line(c,at(side,FOOT-10),40+i/2*84,at(side,FOOT+4),36+i/2*84,mix(ROPE,INK,.8f),4.6f);line(c,at(side,FOOT-10),40+i/2*84,at(side,FOOT+4),36+i/2*84,ROPE,2.8f);}
        stone(c,-86,150,17,11,0xffa39a88);stone(c,-70,164,10,7,0xffb9ae98);stone(c,388,262,16,11,0xff9a9484);stone(c,382,70,11,8,0xffb0a690);
    });}
    /** Sand of a clearing with the grass and the palm leaves about it. */
    private void ground(Canvas c){
        soft(34);p.setShader(null);p.setColor(0xffd8b878);box.set(-190,-120,490,420);c.drawRoundRect(box,170,170,p);p.setColor(0xffe6c98c);box.set(-120,40,420,430);c.drawOval(box,p);soft(0);
        for(int i=0;i<60;i++){float a=noise(i)*6.28f,r=.72f+noise(i+9)*.28f,x=150+300*r*(float)Math.cos(a),y=160+235*r*(float)Math.sin(a),w=9+noise(i+3)*16;curve(c,x-w,y,x,y-3.4f,x+w,y+1,i%2==0?0x669a7440:0x88fff2cc,1.4f);}
        for(int i=0;i<26;i++){float a=-3.5f+i*.17f,x=150+(330+noise(i)*30)*(float)Math.cos(a),y=110+(235+noise(i+7)*30)*(float)Math.sin(a);if(y<-120)y=-120+noise(i)*20;grass(c,x,y,24+i%4*7,i%3==0?0xff4c8238:0xff62993c);}
        thicket(c,-60,360,-128,80,0xff2c5a30,0xff5f9440,12);
        for(int i=0;i<34;i++){float x=-66+i*13;grass(c,x,-122+noise(i+20)*14+(x-MID)*(x-MID)*.0005f,20+noise(i)*16,i%3==0?0xff4c8238:i%3==1?0xff3f7438:0xff62993c);}
        for(int i=0;i<5;i++)grass(c,-30+i*95+(i>1?40:0),404+i%2*12,18+i%3*4,0xff6f9c3c);
    }
    private void floor(Canvas c){
        path.rewind();path.moveTo(FOOT,-4);path.lineTo(at(1,FOOT),-4);path.lineTo(at(1,FOOT),LONG+8);path.lineTo(FOOT,LONG+8);path.close();p.setShader(null);p.setColor(0xffb98f58);c.drawPath(path,p);c.save();c.clipPath(path);
        for(int i=0;i<46;i++){float x=FOOT+noise(i)*392,y=noise(i+60)*LONG,w=8+noise(i+31)*20;soft(3);curve(c,x-w,y,x,y-3,x+w,y+2,i%2==0?0x55704a24:0x66ecca90,3);soft(0);}
        for(int i=0;i<150;i++){p.setShader(null);p.setColor(i%3==0?0x99f2d8a4:0x777a5428);c.drawCircle(FOOT+noise(i*3)*392,noise(i*3+1)*(LONG+6),.8f+noise(i)*1.3f,p);}
        shader(new LinearGradient(0,-4,0,58,0xa03a2410,0x003a2410,Shader.TileMode.CLAMP));c.drawRect(FOOT,-4,at(1,FOOT),60,p);
        for(int side=-1;side<2;side+=2){shader(new LinearGradient(at(side,FOOT),0,at(side,22),0,0x903a2410,0x003a2410,Shader.TileMode.CLAMP));c.drawRect(Math.min(at(side,FOOT),at(side,22)),-4,Math.max(at(side,FOOT),at(side,22)),LONG+8,p);}
        p.setShader(null);c.restore();
        straw(c);
        // What the wind and his feet have brought over it.
        soft(5);p.setColor(0xb0d8b478);box.set(108,LONG-28,196,LONG+14);c.drawOval(box,p);p.setColor(0x80d8b478);box.set(-6,250,34,312);c.drawOval(box,p);box.set(262,20,300,70);c.drawOval(box,p);soft(0);
        for(int i=0;i<34;i++){p.setColor(i%3==0?0xbbfff0c4:0x99a87c44);c.drawCircle(100+noise(i)*104,LONG-54*noise(i+50),.9f+noise(i+9),p);}
        // Leaves of the forest that lie in the corners.
        for(int i=0;i<6;i++)leaf(c,i<3?-16+i*9:290+(i-3)*8,i<3?28+i*17:290-(i-3)*19,noise(i)*360,24,9,i%2==0?0xff8f8a3e:0xffb08a40,.9f);
    }
    /** His mat, plaited of green and dry grass. */
    private void straw(Canvas c){
        float l=16,t=24,r=284,b=304;soft(4);p.setShader(null);p.setColor(0x77301c0c);c.drawRect(l+1,t+3,r+4,b+5,p);soft(0);
        for(int i=0;i<54;i++){float x=l+3+i*4.95f;for(int e=0;e<2;e++){float y=e==0?t:b,o=e==0?-1:1;line(c,x,y,x+noise(i+e*60)*5-2.5f,y+o*(8+noise(i+e*30)*6),0xff7c7034,3.6f);line(c,x,y,x+noise(i+e*60)*5-2.5f,y+o*(7+noise(i+e*30)*6),i%4==0?0xff9fae58:0xffd9c67c,2.1f);}}
        path.rewind();path.moveTo(l,t);path.quadTo(150,t-2,r,t+1);path.quadTo(r+2,165,r-1,b);path.quadTo(150,b+2,l+1,b-1);path.quadTo(l-2,160,l,t);path.close();Path all=new Path(path);edge=path;form(c,0xffb7a75c,5,1.4f);c.save();c.clipPath(all);
        for(int row=-1;row<36;row++)for(int k=0;k<21;k++){
            float x=l+k*13,y=t+row*8;boolean up=k%2==0;int band=row>2&&row<6||row>28&&row<32?1:0;
            int color=band==1?mix(0xff6f8a3c,0xff94a850,noise(row*31+k)):mix(0xffc2ae62,0xffe6d694,noise(row*31+k));
            line(c,x,y+(up?8:0),x+13,y+(up?0:8),0x885a4a20,7.4f);line(c,x+.4f,y+(up?7.6f:.4f),x+12.6f,y+(up?.4f:7.6f),color,5.4f);
        }
        for(int i=0;i<5;i++){float x=60+noise(i)*190,y=60+noise(i+8)*200;soft(8);p.setShader(null);p.setColor(0x33604a18);box.set(x-26,y-12,x+26,y+12);c.drawOval(box,p);soft(0);}
        c.restore();
    }
    /** The back of the tent: sailcloth sewn of three lengths, mended twice. */
    private void gable(Canvas c){
        path.rewind();path.moveTo(FOOT,4);path.lineTo(MID,-PEAK);path.lineTo(at(1,FOOT),4);path.quadTo(MID,-3,FOOT,4);path.close();Path all=new Path(path);edge=path;form(c,CLOTH,10,1.6f);c.save();c.clipPath(all);
        shader(new RadialGradient(MID,-96,210,new int[]{0x66fff8e0,0x22fff4d0,0x55987448},new float[]{0,.5f,1},Shader.TileMode.CLAMP));c.drawPath(all,p);p.setShader(null);
        for(int i=0;i<11;i++){float x=FOOT+18+i*36+noise(i)*12;fold(c,MID+(x-MID)*.10f,-PEAK*.93f,MID+(x-MID)*(.5f+noise(i+3)*.14f),-PEAK*.45f,x,2,5+noise(i+7)*7);}
        for(int side=-1;side<2;side+=2){float x=MID+side*62;stitches(c,x,2,x-side*3,-PEAK*(1-62f/196)+2,7);}
        for(int i=0;i<26;i++){float x=-20+noise(i)*340,y=-noise(i+40)*200;p.setColor(i%3==0?0x44806030:0x33a07c44);c.drawCircle(x,y,1+noise(i+4)*2.4f,p);}
        soft(7);curve(c,-30,-4,MID,-26,330,-4,0x55805c30,16);soft(0);
        patch(c,72,-66,21,17,-7,0xffc6a26c);patch(c,206,-128,15,19,6,0xffa9b4a2);
        // Dark where it goes up under the ridge.
        shader(new LinearGradient(0,-PEAK,0,-PEAK+120,0x774a3018,0x004a3018,Shader.TileMode.CLAMP));c.drawRect(FOOT,-PEAK,346,-PEAK+120,p);p.setShader(null);c.restore();
        for(int i=0;i<9;i++){float x=-18+i*42;p.setColor(INK);c.drawCircle(x,-7,3.6f,p);p.setColor(0xffa87f3e);c.drawCircle(x,-7,2.5f,p);p.setColor(0xff3a2410);c.drawCircle(x,-7,1.1f,p);line(c,x,-5,x+3,4,ROPE,2.4f);}
    }
    /** One of the long sides, from the ground up to where it is rolled together. */
    private void sheet(Canvas c,int side){
        Path roll=new Path();path.rewind();path.moveTo(at(side,FOOT),-1);path.lineTo(at(side,FOOT-2),LONG+4);
        for(float y=LONG+2;y>=0;y-=y>66?22:4){float h=rim(y),x=at(side,slope(h));path.lineTo(x,y-h);if(roll.isEmpty())roll.moveTo(x,y-h);else roll.lineTo(x,y-h);}
        roll.lineTo(MID,-PEAK);path.lineTo(MID,-PEAK);path.close();Path all=new Path(path);edge=path;form(c,side<0?0xffd9c69c:0xfff0e4c6,9,1.5f);c.save();c.clipPath(all);
        for(int i=0;i<13;i++){float y=8+i*26+noise(i)*8,h=rim(y),x=slope(h);fold(c,at(side,FOOT),y,at(side,(FOOT+x)/2),y-h*.42f,at(side,x),y-h,4+noise(i+side)*4);}
        for(int i=0;i<2;i++){float y=112+i*112,h=rim(y);stitches(c,at(side,FOOT),y,at(side,slope(h)),y-h,7);}
        shader(new LinearGradient(at(side,FOOT),0,at(side,FOOT+22),0,0x66604020,0x00604020,Shader.TileMode.CLAMP));c.drawRect(Math.min(at(side,FOOT),at(side,30)),-60,Math.max(at(side,FOOT),at(side,30)),LONG+4,p);p.setShader(null);c.restore();
        soft(4);c.save();c.translate(-side*5,5);stroke(c,roll,0x55301c0c,11);c.restore();soft(0);
        roll(c,roll,13);
        for(int i=0;i<5;i++){float y=74+i*60,h=rim(y);tie(c,at(side,slope(h)),y-h,8,false);}
        for(int i=0;i<3;i++){float y=8+i*15,h=rim(y);tie(c,at(side,slope(h)),y-h,8,false);}
    }
    /** What is left of its south end: the two flaps, drawn aside. */
    Piece front(){return piece(-190,270,680,160,c->{
        sun(-.4f,-.85f,.3f,0xfffff4d8,0xffffffff);
        for(int side=-1;side<2;side+=2){
            cord(c,at(side,FOOT+10),300,at(side,-150),386);peg(c,at(side,-152),398,side);
            soft(6);p.setShader(null);p.setColor(0x77301c0c);c.drawRect(Math.min(at(side,FOOT),at(side,94)),336,Math.max(at(side,FOOT),at(side,94)),350,p);soft(0);
            path.rewind();path.moveTo(at(side,FOOT-2),342);path.lineTo(at(side,-20),300);path.lineTo(at(side,80),298);path.cubicTo(at(side,104),304,at(side,82),318,at(side,96),332);path.quadTo(at(side,102),342,at(side,90),344);path.quadTo(at(side,20),338,at(side,FOOT-2),342);path.close();
            Path all=new Path(path);edge=path;form(c,side<0?0xfff0e4c6:0xffe2d2aa,7,1.6f);c.save();c.clipPath(all);
            for(int i=0;i<8;i++){float x=-28+i*16;fold(c,at(side,x+4),298,at(side,x-2),320,at(side,x-4+noise(i)*8),344,4+noise(i+2)*3);}stitches(c,at(side,34),298,at(side,32),344,7);c.restore();
            Path roll=new Path();roll.moveTo(at(side,-22),300);roll.quadTo(at(side,30),294,at(side,88),299);roll(c,roll,12);tie(c,at(side,4),297,8,true);tie(c,at(side,70),297,8,true);
            // The flap is held by a cord with a loose end.
            for(int k=0;k<2;k++){curve(c,at(side,78),318,at(side,90),324,at(side,100),317,k==0?mix(ROPE,INK,.8f):ROPE,k==0?5.4f:3.4f);curve(c,at(side,98),318,at(side,106),328,at(side,101),340,k==0?mix(ROPE,INK,.8f):ROPE,k==0?4.4f:2.6f);}
            wood(c,at(side,95),352,at(side,92),330,7,0xffb07840);
        }
        random=new Random(5);for(int i=0;i<10;i++){float x=i<5?-44+i*30:200+(i-5)*34;grass(c,x,352+i%3*4,13+i%4*4,i%3==0?0xff6f9c3c:0xff55883a);}
        stone(c,-62,362,14,9,0xffa39a88);stone(c,340,366,17,11,0xff9a9484);stone(c,322,374,9,6,0xffb9ae98);
    });}
    /** The front poles stand before it all, so higher up they fade away. */
    Piece poles(){return piece(-80,130,460,250,c->{
        for(int side=1;side>-2;side-=2){float x=at(side,FOOT-10);wood(c,x,352,x-side*132,352-195,16,side<0?0xffb0743a:0xffa0682f);lash(c,x-side*32,302,11,false);wood(c,x-side*2-12,356,x-side*2+12,334,9,0xff94602f);for(int i=0;i<3;i++)line(c,x-side*8-9,338+i*5,x-side*8+9,335+i*5,i%2==0?ROPE:0xffba9250,3.6f);}
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));shader(new LinearGradient(0,205,0,285,0x00000000,0xff000000,Shader.TileMode.CLAMP));c.drawRect(-80,130,380,380,p);p.setXfermode(null);p.setShader(null);
    });}

    // ---- his things

    Piece tentThing(int thing,int turn){
        return switch(thing){
            case HutRoom.BED->turn==0?piece(-16,-34,132,226,c->bag(c,50,82,0)):turn==2?piece(-16,-116,132,226,c->bag(c,50,0,2)):turn==1?piece(-116,-30,232,136,c->bag(c,0,41,1)):piece(-16,-30,232,136,c->bag(c,100,41,3));
            case HutRoom.SHELF->piece(-14,-54,128,156,c->basket(c,turn));
            default->piece(-40,-6,80,110,c->{c.save();c.scale(1.2f,1.2f);lamp(c,turn==1);c.restore();});
        };
    }
    /** His bed roll about its middle, seen from above; its head shows the way of the turn. */
    private void bag(Canvas c,float x,float y,int turn){
        soft(6);p.setShader(null);p.setColor(0x77241408);boolean along=(turn&1)==0;if(along)box.set(x-44,y-70,x+50,y+84);else box.set(x-92,y-26,x+98,y+42);c.drawRoundRect(box,26,22,p);soft(0);
        for(int coat=0;coat<2;coat++){
            c.save();c.translate(x,y+(coat==0?6:-4));c.scale(1,DEEP/WIDE);c.rotate(turn*90);
            double a=Math.toRadians(-turn*90);float lx=-.5f,ly=-.85f;lightX=(float)(lx*Math.cos(a)-ly*Math.sin(a));lightY=(float)(lx*Math.sin(a)+ly*Math.cos(a));
            // From the head, at the top, to the feet.
            shape(-40,-84,-20,-94,20,-94,40,-84,44,-30,42,40,36,80,18,95,-18,95,-36,80,-42,40,-44,-30);Path all=new Path(path);
            if(coat==0){form(c,0xff2f4656,0,1.6f);c.restore();continue;}
            form(c,0xff4f7488,12,1.6f);c.save();c.clipPath(all);
            // Quilted, with a red band and a patch.
            for(int i=0;i<7;i++){float at=-34+i*21;soft(2);curve(c,-46,at,0,at+4,46,at,0x66182c3a,4);curve(c,-46,at+4,0,at+8,46,at+4,0x55b8dcec,3);soft(0);for(int k=0;k<10;k++)line(c,-42+k*9,at+(k<5?k*.6f:(9-k)*.6f),-38+k*9,at+(k<5?k*.6f:(9-k)*.6f),0xaae8dcc0,1.3f);}
            line(c,-46,52,46,52,0xff3a1c14,15);line(c,-46,52,46,52,0xffb8432e,12);line(c,-46,52,46,52,0xffe8c884,3);
            patch(c,18,18,11,10,-9,0xffb99a64);
            // The lining, turned back from the pillow.
            shape(-46,-52,-20,-46,20,-46,46,-52,46,-26,18,-14,-6,-20,-46,-24);form(c,0xfff0e2c2,6,1.4f);for(int i=0;i<9;i++)line(c,-38+i*9,-44,-39+i*9,-24,0x55b08850,1.6f);
            path.rewind();path.addRect(-46,-100,46,-49,Path.Direction.CW);p.setShader(null);p.setColor(0xffcbb68a);c.save();c.clipPath(path);c.drawPath(all,p);stroke(c,all,0x55604020,7);c.restore();c.restore();stroke(c,all,INK,1.6f);
            // A rolled shirt for a pillow.
            shape(-30,-82,-14,-88,14,-88,30,-82,33,-70,28,-59,10,-56,-12,-56,-29,-60,-33,-71);form(c,0xfffaf2de,8,1.5f);
            for(int i=0;i<3;i++)curve(c,-24+i*17,-82,-18+i*17,-72,-23+i*17,-61,0x88a48c60,1.8f);line(c,-32,-71,-25,-71,0xffb8432e,3);line(c,25,-71,32,-71,0xffb8432e,3);
            // The cords it is rolled up with lie beside its feet.
            for(int side=-1;side<2;side+=2)for(int k=0;k<2;k++)curve(c,side*24,88,side*38,98,side*45,84,k==0?mix(ROPE,INK,.8f):ROPE,k==0?5:3);
            c.restore();
        }
        lightX=-.5f;lightY=-.85f;
    }
    /** Willow over a frame of sticks. */
    private void weave(Canvas c,float l,float t,float r,float b,int color,int seed){
        path.rewind();path.addRect(l,t,r,b,Path.Direction.CW);p.setShader(null);p.setColor(mix(color,INK,.6f));c.drawPath(path,p);c.save();c.clipPath(path);
        int row=0;for(float y=t+2.6f;y<b+2;y+=5.2f,row++)for(float x=l-8+row%2*8;x<r;x+=16){int shade=mix(color,0xfff0c884,noise(seed+row*13+(int)x)*.55f);curve(c,x,y+1.4f,x+8,y-2.4f,x+16,y+1.4f,mix(shade,INK,.45f),5.4f);curve(c,x+1,y+1,x+8,y-2.6f,x+15,y+1,shade,3.8f);}
        for(float x=l+8;x<r;x+=16)line(c,x,t,x,b,0x44301808,1.6f);c.restore();
    }
    private void basket(Canvas c,int turn){
        boolean aside=(turn&1)==1;float l=aside?17:5,r=aside?83:95,back=aside?4:14,b=aside?74:68,high=40;
        soft(6);p.setShader(null);p.setColor(0x88241408);box.set(l-4,back+10,r+9,b+9);c.drawRoundRect(box,14,12,p);soft(0);
        if(aside)handle(c,50,back-high-4,false);
        weave(c,l+2,b-high,r-2,b,0xffb07c3c,turn*7+3);
        shader(new LinearGradient(0,b-high,0,b,0x66241408,0x22241408,Shader.TileMode.CLAMP));c.drawRect(l+2,b-high,r-2,b-high+14,p);p.setShader(null);
        for(int i=0;i<2;i++)wood(c,l+3+i*(r-l-6),b+1,l+3+i*(r-l-6),b-high,7,0xff9a6630);wood(c,l,b,r,b,7,0xffa87038);
        // The lid stands out over it on every side.
        path.rewind();path.addRoundRect(l-3,back-high-6,r+3,b-high+2,9,9,Path.Direction.CW);Path lid=new Path(path);c.save();c.clipPath(lid);weave(c,l-4,back-high-8,r+4,b-high+3,0xffc8934a,turn*5+40);
        shader(new RadialGradient(42,back-high+6,72,0x66fff0c0,0x33301808,Shader.TileMode.CLAMP));c.drawPath(lid,p);p.setShader(null);c.restore();stroke(c,lid,INK,7);stroke(c,lid,0xffb88240,4.6f);
        path.rewind();path.addRoundRect(l-4,b-high-1,r+4,b-high+8,3,3,Path.Direction.CW);edge=path;form(c,0xffc08a46,2.4f,1.4f);for(float x=l+4;x<r;x+=9)line(c,x,b-high,x+3,b-high+7,0x99603810,1.8f);
        // Two bands of leather, and a peg through a loop where it opens.
        for(int i=0;i<2;i++){
            if(aside){float y=back-high+10+i*(b-back-22);line(c,l-3,y,r+3,y,INK,8);line(c,l-3,y,r+3,y,0xff7a4426,5.6f);}
            else{float x=l+20+i*(r-l-40);line(c,x,back-high-6,x,b-high+(turn==0?18:12),INK,9);line(c,x,back-high-6,x,b-high+(turn==0?17:11),0xff7a4426,6.4f);p.setColor(0xffe0b050);if(turn==0)c.drawCircle(x,b-high+13,2.3f,p);}
        }
        if(turn==0){for(int k=0;k<2;k++)curve(c,43,b-high+4,50,b-high+26,57,b-high+4,k==0?INK:ROPE,k==0?5.6f:3.4f);wood(c,41,b-high+15,59,b-high+13,6,0xffe0c088);}
        else if(aside){float x=turn==1?l-4:r+4,s=turn==1?-1:1;for(int k=0;k<2;k++)curve(c,x,b-high-26,x+s*11,b-high-14,x,b-high-8,k==0?INK:ROPE,k==0?5.4f:3.2f);wood(c,x+s*5,b-high-22,x+s*5,b-high-9,5.4f,0xffe0c088);}
        if(aside)handle(c,50,b-high+19,true);else{for(int side=-1;side<2;side+=2)for(int k=0;k<2;k++)curve(c,50+side*46,b-high+12,50+side*60,b-high+24,50+side*46,b-high+30,k==0?mix(ROPE,INK,.8f):ROPE,k==0?6.6f:4.4f);}
    }
    private void handle(Canvas c,float x,float y,boolean down){for(int k=0;k<2;k++)curve(c,x-12,y,x,y+(down?19:-13),x+12,y,k==0?mix(ROPE,INK,.8f):ROPE,k==0?6.6f:4.4f);}

    // ---- what the sun does to the cloth

    /** The shadow of a palm behind the tent, for its back wall. */
    Piece fronds(){return piece(-60,-310,420,330,c->{
        soft(2.6f);int dark=0xb8503818;
        for(int f=0;f<7;f++){
            float a=-150+f*38,x0=232,y0=-158,reach=f%2==0?150:118,ex=x0+reach*(float)Math.cos(Math.toRadians(a)),ey=y0+reach*.72f*(float)Math.sin(Math.toRadians(a))+34;
            float mx=(x0+ex)/2,my=Math.min(y0,ey)-22;curve(c,x0,y0,mx,my,ex,ey,dark,3);
            for(int i=1;i<13;i++){float t=i/13f,u=1-t,x=u*u*x0+2*u*t*mx+t*t*ex,y=u*u*y0+2*u*t*my+t*t*ey,w=30*(1-t*.55f);for(int s=-1;s<2;s+=2)line(c,x,y,x+(ex-x0)*.10f+s*w*.35f,y+w*(s<0?.9f:.62f),dark,3.6f);}
        }
        curve(c,232,-158,222,-80,238,14,dark,11);
        for(int i=0;i<9;i++)curve(c,-30+i*9,10,-34+i*10,-20,-46+i*15,-34-i%3*14,dark,3.4f);soft(0);
    });}
    /** The light that falls in through the door. */
    Piece patch(){return piece(60,150,180,200,c->{
        soft(7);shader(new LinearGradient(0,190,0,340,0x10fff0c0,0xc8fff2c8,Shader.TileMode.CLAMP));path.rewind();path.moveTo(112,186);path.lineTo(188,186);path.lineTo(202,340);path.lineTo(98,340);path.close();c.drawPath(path,p);soft(0);p.setShader(null);
    });}
}
