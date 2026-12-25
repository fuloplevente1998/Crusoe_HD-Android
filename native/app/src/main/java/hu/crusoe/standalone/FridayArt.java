package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Friday, his camp and the great fire on the 2D island, and the brushes for the pictures of his story.
 * As in HomesteadArt, every picture is painted once, when it is first needed, and then only drawn.
 */
class FridayArt {
    static final int TRAIL=4,CAMP=5,MAN=6,PYRE=7;
    static final int FRIDAY=0,ROBINSON=1;
    /** Faces. */
    static final int CALM=0,SMILE=1,LAUGH=2,WARY=3,BLINK=8;
    /** Hands. */
    static final int LOOSE=0,OPEN=1,GRIP=2,POINT=3,FLAT=4;
    static final int INK=0xff23140c;
    private static final int[] SKIN={0xff8f5836,0xffc27f4a},HAIR={0xff241711,0xff3a2416},HAIR_LIGHT={0xff5a4030,0xff6e4828};

    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final Path path=new Path();
    private final Path rim=new Path();
    /** What gets the dark edge of the next form; null for none. */
    Path edge=path;
    final RectF box=new RectF();
    /** The dark edges are thinner where a thing of the map is painted large. */
    float bold=1;
    /** Where the light comes from, its colour and strength, and what it leaves of the colours of the day. */
    float lightX=-.6f,lightY=-.8f,strong=.42f;
    int light=0xffffecc0,day=0xffffffff;

    private final Bitmap[] men=new Bitmap[10],hearths=new Bitmap[5],piles=new Bitmap[3],tongues=new Bitmap[3];
    private Bitmap prints;
    private final Shader warmth=new RadialGradient(0,0,1,new int[]{0x99ffb04a,0x4dff8a2a,0x00ff7418},new float[]{0,.45f,1},Shader.TileMode.CLAMP),
        shadow=new RadialGradient(0,0,1,new int[]{0x801a140c,0x661a140c,0x001a140c},new float[]{0,.5f,1},Shader.TileMode.CLAMP);

    // ---- on the map, drawn every frame: nothing is made here once the pictures are there

    /** kind, a, b as in Friday.places; x is the middle of the tile, y the ground he stands on. */
    void place(Canvas c,int kind,int a,int b,float x,float y,float clock){
        if(kind==TRAIL)trail(c,a&7,x,y);
        else if(kind==CAMP)camp(c,Math.max(0,Math.min(3,a)),x,y,clock);
        else if(kind==MAN)friday(c,a==1,b==1,x,y,clock);
        else if(kind==PYRE)pyre(c,a==1,x,y,clock);
    }
    private void trail(Canvas c,int way,float x,float y){
        if(prints==null)prints=half(paintPrints());
        c.save();c.translate(x,y-24);c.scale(1,.8f);c.rotate(way*45);put(c,prints,-42,-12,84,24);c.restore();
    }
    private void camp(Canvas c,int stage,float x,float y,float clock){
        if(stage==3){if(hearths[4]==null)hearths[4]=half(paintHut());put(c,hearths[4],x-42,y-150,84,108);}
        if(stage>1){if(hearths[3]==null)hearths[3]=half(paintMat());put(c,hearths[3],x-68,y-14,56,28);}
        for(int i=0;i<2;i++)if(hearths[i]==null)hearths[i]=half(paintHearth(i==1));
        if(stage>1)shine(c,x,y-18,44,clock);
        put(c,hearths[0],x-28,y-36,56,42);
        if(stage>1)fire(c,x,y-9,26,44,clock);
        put(c,hearths[1],x-28,y-36,56,42);
        if(stage==1){if(hearths[2]==null)hearths[2]=half(paintGift());put(c,hearths[2],x-22,y-12,44,24);}
    }
    private void pyre(Canvas c,boolean burning,float x,float y,float clock){
        int cell=burning?0:2;
        if(piles[cell]==null)piles[cell]=half(paintPile(burning,false));
        if(!burning){put(c,piles[2],x-40,y-68,80,80);return;}
        if(piles[1]==null)piles[1]=half(paintPile(true,true));
        shine(c,x,y-44,104,clock);
        put(c,piles[0],x-40,y-68,80,80);
        fire(c,x,y-14,54,112,clock);
        put(c,piles[1],x-40,y-68,80,80);
        fire(c,x+2,y-6,30,34,clock+2.3f);
        sparks(c,x,y-60,24,84,9,clock);
    }
    /** He looks toward his fire, breathes, blinks, and now and then lifts his hand; only a friend waves it. */
    private void friday(Canvas c,boolean friend,boolean waves,float x,float y,float clock){
        float turn=clock%6.4f;
        int pose=(clock+.9f)%3.9f<.13f?1:0;
        if(waves&&turn<2.3f)pose=turn<.12f||turn>2.18f?2:3+(friend?WAVE[(int)(turn*7)&3]:0);
        int cell=friend?pose+4:pose;
        if(men[cell]==null)men[cell]=half(paintFriday(friend,!friend&&pose==3?4:pose));
        c.save();c.translate(x,y-4);c.scale(20,6.4f);p.setColor(0xff000000);p.setShader(shadow);c.drawCircle(0,0,1,p);p.setShader(null);c.restore();
        c.save();c.translate(x,y-2);
        c.scale(1,1+.007f*(float)Math.sin(clock*1.9f));c.skew(.012f*(float)Math.sin(clock*.8f),0);
        put(c,men[cell],-36,-104,72,108);c.restore();
    }
    private static final int[] WAVE={0,1,2,1};
    private void put(Canvas c,Bitmap picture,float left,float top,float wide,float high){
        box.set(left,top,left+wide,top+high);p.setShader(null);p.setColor(0xff000000);c.drawBitmap(picture,null,box,p);
    }

    // ---- fire: the same tongues on the map and in the pictures

    /** x and y are the middle of its foot. */
    void fire(Canvas c,float x,float y,float wide,float high,float clock){
        for(int coat=0;coat<3;coat++){
            if(tongues[coat]==null)tongues[coat]=paintTongue(coat);
            float size=coat==0?1:coat==1?.74f:.46f;
            for(int i=0;i<TONGUES.length;i++){
                float[] t=TONGUES[i];
                float beat=clock*(5.1f+i*.7f)+i*2.1f,tall=high*t[1]*size*(1+.13f*(float)Math.sin(beat)+.07f*(float)Math.sin(beat*1.7f)),broad=wide*t[2]*(coat==0?1:coat==1?.76f:.5f);
                c.save();c.translate(x+t[0]*wide,y+(coat==0?0:-high*.012f*coat));c.skew(-t[0]*.34f+.13f*(float)Math.sin(beat*.8f+1),0);
                if((i&1)==1)c.scale(-1,1);
                put(c,tongues[coat],-broad/2,-tall,broad,tall*1.08f);c.restore();
            }
        }
        sparks(c,x,y-high*.5f,wide*.3f,high*.8f,5,clock);
    }
    /** Where each tongue stands, how tall and how broad it is. */
    private static final float[][] TONGUES={{-.30f,.56f,.44f},{.31f,.52f,.42f},{-.13f,.84f,.52f},{.16f,.78f,.5f},{0,1,.6f},{-.42f,.32f,.32f},{.43f,.3f,.3f}};
    void sparks(Canvas c,float x,float y,float wide,float high,int n,float clock){
        p.setShader(null);
        for(int i=0;i<n;i++){
            float t=clock*(.41f+.05f*(i%4))+.37f*i;t-=(float)Math.floor(t);
            p.setColor((int)(230*(1-t))<<24|(i%2==0?0xffd070:0xff9a3c));
            c.drawCircle(x+wide*((float)Math.sin(i*7+t*4)*.8f+t*.5f),y-high*t,(1.7f-t)*Math.max(1,Math.min(1.7f,wide*.05f)),p);
        }
    }
    private void shine(Canvas c,float x,float y,float r,float clock){
        float pulse=1+.04f*(float)Math.sin(clock*8)+.025f*(float)Math.sin(clock*13);
        c.save();c.translate(x,y);c.scale(r*pulse,r*.72f*pulse);p.setColor(0xffffffff);p.setShader(warmth);c.drawCircle(0,0,1,p);p.setShader(null);c.restore();
    }
    private Bitmap paintTongue(int coat){
        Bitmap picture=blank(96,216);Canvas c=new Canvas(picture);
        path.rewind();path.moveTo(48,196);path.cubicTo(4,196,8,140,24,108);path.cubicTo(38,80,50,56,42,14);path.cubicTo(76,48,72,84,80,112);path.cubicTo(94,152,84,196,48,196);path.close();
        int[] low={0xffffa42a,0xffffd048,0xfffff6c8},top={0xffe2401a,0xffff8a22,0xffffd45a};
        shader(new LinearGradient(0,196,0,20,new int[]{low[coat],mix(low[coat],top[coat],.55f),top[coat]&0xffffff|0xd0000000},new float[]{0,.55f,1},Shader.TileMode.CLAMP));
        soft(coat==0?3.4f:5);c.drawPath(path,p);soft(0);p.setShader(null);
        return picture;
    }

    // ---- painting the pieces of the map, 4 dots for one of the map; 0,0 is the foot of the tile

    private Canvas on(Bitmap picture,float left,float top){
        Canvas c=new Canvas(picture);c.scale(4,4);c.translate(-left,-top);lightX=-.6f;lightY=-.8f;strong=.42f;light=0xffffecc0;day=0xffffffff;return c;
    }
    private static final float[] FRIEND={4,-127,1, 0,-122, 18,-115,27,-92,24,-69, -19,-115,-28,-92,-25,-68, 0,-79, 9,-42,11,-10, -7,-41,-9,-9, 6,-8};
    private static final float[] STRANGER={0,-127,-3, -1,-122, 17,-115,25,-91,22,-68, -19,-115,-29,-96,-10,-102, -1,-79, 7,-42,10,-10, -8,-41,-11,-9, 6,-14};
    private Bitmap paintFriday(boolean friend,int pose){
        Bitmap picture=blank(288,432);Canvas c=on(picture,-36,-104);
        float[] j=(friend?FRIEND:STRANGER).clone();int hands=LOOSE;
        if(pose>1){
            // The arm on the way up, then the open hand from side to side.
            j[NEAR_ARM+2]=pose==2?-35:-37;j[NEAR_ARM+3]=pose==2?-101:-108;
            j[NEAR_ARM+4]=pose==2?-43:-47+(pose-3)*7;j[NEAR_ARM+5]=pose==2?-122:-133-(pose==4?1:0);j[NEAR_BEND]=(pose-4)*9;hands=OPEN*16;
        }
        man(c,FRIDAY,j,(friend?SMILE:WARY)+(pose==1?BLINK:0),hands,false,0,0,.532f,true);
        return picture;
    }
    private Bitmap paintPrints(){
        Bitmap picture=blank(336,96);Canvas c=on(picture,-42,-12);
        for(int i=0;i<6;i++){
            float side=i%2==0?1:-1;
            c.save();c.translate(-33+i*13,side*-4.6f);c.rotate(side*-6);c.scale(1,side);print(c,.3f,0x6b553a1c);c.restore();
        }
        return picture;
    }
    /** One bare foot in the sand, going to the right. */
    void print(Canvas c,float blur,int dark){
        // Heel, the outer edge, the ball and the five toes.
        shape(-5.4f,-1.4f,-5.6f,1,-3.4f,2,.4f,1.4f,3.4f,2.6f,5,1,4.8f,-2,2.6f,-2.9f,-.6f,-2.2f,-3.6f,-2);
        path.addCircle(7,1.8f,1.25f,Path.Direction.CW);for(int k=0;k<4;k++)path.addCircle(7-k*k*.17f,-.2f-k*1.3f,.85f-k*.07f,Path.Direction.CW);
        soft(blur);p.setShader(null);p.setColor(dark);c.drawPath(path,p);soft(0);
    }
    void stone(Canvas c,float x,float y,float w,float h,int color){
        shape(x-w,y+h*.3f,x-w*.8f,y-h*.6f,x-w*.1f,y-h,x+w*.7f,y-h*.75f,x+w,y+h*.1f,x+w*.6f,y+h*.8f,x-w*.4f,y+h*.85f);form(c,color,Math.min(w,h)*.5f,.8f);
        line(c,x-w*.4f,y-h*.5f,x+w*.1f,y-h*.65f,tone(0x66fffbe8),h*.16f);
    }
    /** The ring of stones with the ash; near holds the stones before the fire. */
    private Bitmap paintHearth(boolean near){
        Bitmap picture=blank(224,168);hearth(on(picture,-28,-36),near);return picture;
    }
    void hearth(Canvas c,boolean near){
        if(!near){
            p.setColor(0x44201810);soft(1.6f);box.set(-24,-24,25,0);c.drawOval(box,p);soft(0);
            p.setColor(0xff2e2620);box.set(-17,-22,17,-6);c.drawOval(box,p);
            glow(c,-2,-14,15,0xffaaa298);glow(c,5,-12,8,0xffd5cec2);
            for(int i=0;i<14;i++){p.setColor(i%3==0?0xffe6e0d6:i%3==1?0xff5a5048:0xff1c1613);c.drawCircle(-13+i*37%27,-20+i*17%12,.5f+i%3*.3f,p);}
            wood(c,-13,-9,4,-19,3,0xff3a2c24);wood(c,12,-9,-6,-18,3.2f,0xff2c211c);wood(c,-3,-7,3,-22,2.6f,0xff453329);
        }
        for(int i=0;i<11;i++){
            double a=Math.PI*2*i/11+.1;float x=20*(float)Math.cos(a),y=-14+9.6f*(float)Math.sin(a);
            if(near==(y>-13.2f))stone(c,x,y,4.9f+i%3*.7f,3.9f+i%2*.6f,i%3==0?0xffa39a88:i%3==1?0xffb9ae98:0xff8d877c);
        }
    }
    void wood(Canvas c,float x0,float y0,float x1,float y1,float w,int color){
        tube(x0,y0,w,(x0+x1)/2+w*.1f,(y0+y1)/2-w*.12f,w*.94f,x1,y1,w*.82f);edge=path;form(c,color,w*.3f,.7f);
        c.save();c.clipPath(path);for(int i=0;i<2;i++)line(c,x0,y0+(i-.5f)*w*.4f,x1,y1+(i-.5f)*w*.36f,mix(color,INK,.4f),w*.07f);c.restore();
    }
    void leaf(Canvas c,float x,float y,float angle,float length,float wide,int color,float line){
        c.save();c.translate(x,y);c.rotate(angle);path.rewind();path.moveTo(0,0);path.cubicTo(length*.25f,-wide*.62f,length*.7f,-wide*.5f,length,0);path.cubicTo(length*.7f,wide*.5f,length*.25f,wide*.62f,0,0);path.close();
        edge=path;form(c,color,wide*.2f,line);curve(c,length*.05f,0,length*.4f,-wide*.04f,length*.86f,0,lit(tone(color),.5f),Math.max(.4f,wide*.06f));c.restore();
    }
    /** What Robinson left: bananas, a mango and half a coconut on a leaf. */
    private Bitmap paintGift(){
        Bitmap picture=blank(176,96);Canvas c=on(picture,-22,-12);gift(c,1);return picture;
    }
    void gift(Canvas c,float line){
        p.setColor(0x44201810);soft(1.2f);box.set(-18,-1,19,7);c.drawOval(box,p);soft(0);
        leaf(c,-20,3,-4,40,15,0xff4f9a34,line*.8f);
        for(int i=-3;i<4;i++)if(i!=0)line(c,i*4.6f,2.4f,i*4.6f+3.6f,2+Math.signum(i%2==0?1:-1)*4,0x66d8f0a0,.4f);
        shape(4,-5.4f,9.5f,-6.4f,13,-2.6f,11.4f,2,6.4f,3,3,-.6f);form(c,0xffe8842e,2,line*.8f);glow(c,6.6f,-3.4f,3,0x99ffd860);
        for(int i=0;i<3;i++){path.rewind();path.moveTo(-14+i*1.4f,-5+i*2.6f);path.quadTo(-8,2+i*2.2f,1+i*.6f,-1.6f+i*2);path.quadTo(-6,-1.6f+i*2.3f,-11.6f+i*1.3f,-6+i*2.6f);path.close();edge=path;form(c,0xfff2c437,1.1f,line*.8f);}
        p.setColor(0xff3a2212);c.drawCircle(14.4f,3.4f,4.2f,p);p.setColor(0xff8a5a30);c.drawCircle(14.4f,3.4f,3.6f,p);p.setColor(0xfffffaf0);c.drawCircle(14.4f,3.2f,2.8f,p);p.setColor(0xffe6dfd0);c.drawCircle(14.7f,3.6f,1.7f,p);
    }
    private Bitmap paintMat(){
        Bitmap picture=blank(224,112);Canvas c=on(picture,-68,-14);
        p.setColor(0x44201810);soft(1.4f);path.rewind();path.moveTo(-56,-7);path.lineTo(-17,-7);path.lineTo(-20,10);path.lineTo(-64,10);path.close();c.drawPath(path,p);soft(0);
        mat(c,-56,-19,-8,-63,-22,7.4f,.7f);return picture;
    }
    /** A woven mat on the ground, from its far edge to the near one. */
    void mat(Canvas c,float l0,float r0,float y0,float l1,float r1,float y1,float line){
        path.rewind();path.moveTo(l0,y0);path.lineTo(r0,y0);path.lineTo(r1,y1);path.lineTo(l1,y1);path.close();edge=path;form(c,0xffd9b06a,(y1-y0)*.12f,line);
        c.save();c.clipPath(path);
        for(int i=0;i<=24;i++){float t=i/24f;boolean red=i%6==1||i%6==2;line(c,l0+(r0-l0)*t,y0,l1+(r1-l1)*t,y1,tone(red?0xffa8402a:0x66855a26),red?(r1-l1)*.038f:(r1-l1)*.008f);}
        for(int i=1;i<9;i++){float y=y0+(y1-y0)*i/9;line(c,l1,y,r0+4,y,tone(0x55573a18),(y1-y0)*.024f);}
        c.restore();
        for(int i=0;i<=16;i++){float t=i/16f;line(c,l1+(r1-l1)*t,y1,l1+(r1-l1)*t-line*.6f,y1+line*3,tone(0xffc79a52),line*.9f);}
    }
    private Bitmap paintHut(){
        Bitmap picture=blank(336,432);Canvas c=on(picture,-42,-150);c.translate(0,-51);
        p.setColor(0x4d1d1a10);soft(2);box.set(-34,-7,37,5);c.drawOval(box,p);soft(0);hut(c);return picture;
    }
    /** Friday's own hut: bamboo, a steep roof of leaves, and no wall toward the fire. 0,0 is the middle of its threshold. */
    private void hut(Canvas c){
        // Inside: the back wall of split bamboo, the dark, and his bed.
        path.rewind();path.moveTo(-24,0);path.lineTo(-24,-44);path.lineTo(24,-44);path.lineTo(24,0);path.close();edge=path;form(c,0xff6a4a26,0,0);
        for(int i=0;i<13;i++)line(c,-24+i*4,-44,-24+i*4,-6,tone(i%2==0?0xff86602f:0xff4a3218),1.3f);
        shader(new LinearGradient(0,-46,0,2,tone(0xf01a100a),tone(0x661a100a),Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
        mat(c,-17,17,-7.6f,-21,21,-.6f,.6f);
        shape(-14,-10.6f,-8,-12,-4,-9.4f,-8,-6.8f,-14,-7);form(c,0xffb8482c,1.4f,.6f);
        for(int side=-1;side<2;side+=2){
            // The narrow side walls and the corner posts.
            for(int i=0;i<3;i++)cane(c,side*(25-i*3.1f),.6f-i*.2f,side*(25-i*3.1f),-46,2.9f,i==1?0xffb99a4c:0xffcdb062,.7f);
            for(int i=0;i<3;i++)line(c,side*17.6f,-10-i*13,side*27,-10.4f-i*13,tone(0xff6e4a20),1.3f);
            cane(c,side*28,1.6f,side*27,-48,4.4f,0xffd8bd6e,1);
        }
        cane(c,-32,-46,32,-46.6f,3.6f,0xffc8a858,1);
        // The roof: rows of leaves from the eaves up.
        for(int row=0;row<5;row++){
            float t=row/5f,y=-41-t*45,half=37*(1-t*.86f);int n=Math.max(3,Math.round(12*(1-t*.72f)));
            path.rewind();path.moveTo(-half,y-1);path.lineTo(half,y-1);path.lineTo(half*.72f-1,y-14);path.lineTo(-half*.72f+1,y-14);path.close();edge=path;form(c,0xff4a6428,0,0);
            for(int k=0;k<2;k++)for(int i=0;i<n;i++){
                float at=(i+(k==0?.5f:0))/(n-1f)*2-1;if(at>1.02f)continue;
                leaf(c,at*half*.74f,y-15,90-at*22,16.5f+(i*5+row*3)%4*.8f,half*2/n*1.35f,mix((i+row)%3==0?0xffa9a24a:(i+k)%2==0?0xff6f9a3a:0xff58842e,0xffcdb35c,t*.25f+(k==0?.1f:0)),.6f);
            }
        }
        cane(c,-5,-80,4,-95,2.6f,0xffd8bd6e,.8f);cane(c,5,-80,-4,-95,2.6f,0xffc8a858,.8f);
        for(int i=-2;i<3;i++)leaf(c,i*.8f,-88,90-i*30,11,4.6f,i%2==0?0xffa9a24a:0xff6f9a3a,.6f);
        // Shells on strings, for the wind.
        for(int i=0;i<4;i++){float x=-12+i*8,low=-34+i%2*3;line(c,x,-44,x,low,tone(0xffd8b46c),.6f);p.setColor(tone(0xff4a2d1a));c.drawCircle(x,low,1.9f,p);p.setColor(tone(0xfffff2e0));c.drawCircle(x,low,1.4f,p);}
    }
    /** A cane of bamboo with its knots. */
    void cane(Canvas c,float x0,float y0,float x1,float y1,float w,int color,float line){
        tube(x0,y0,w,(x0+x1)/2,(y0+y1)/2,w,x1,y1,w*.94f);edge=path;form(c,color,w*.32f,line*.8f);
        float l=(float)Math.hypot(x1-x0,y1-y0),nx=(y1-y0)/l*w*.5f,ny=-(x1-x0)/l*w*.5f;int n=Math.max(1,Math.round(l/(w*4)));
        for(int i=1;i<=n;i++){float t=(i-.4f)/n,x=x0+(x1-x0)*t,y=y0+(y1-y0)*t;line(c,x-nx,y-ny,x+nx,y+ny,mix(tone(color),INK,.5f),w*.16f);}
    }
    /** The driftwood of the great fire: standing in flames, or what is left of it by day. */
    private Bitmap paintPile(boolean burning,boolean near){
        Bitmap picture=blank(320,320);Canvas c=on(picture,-40,-68);
        if(burning)pile(c,near);
        else{
            p.setColor(0x55201810);soft(2.4f);box.set(-36,-14,36,5);c.drawOval(box,p);soft(0);
            p.setColor(0xff3a322c);shape(-31,-4,-20,-11,0,-14,20,-11,31,-4,18,2,-16,2.4f);form(c,0xff4a423c,4,0);glow(c,-6,-6,18,0xffb5ada2);glow(c,14,-4,10,0xffcfc8bc);
            wood(c,-30,-1,-2,-19,6.4f,0xff3a2c25);wood(c,29,0,2,-22,7,0xff30241f);wood(c,-14,1,8,-26,6,0xff443229);wood(c,15,2,-9,-16,6.2f,0xff2b201b);wood(c,-25,2,18,-3,5.6f,0xff3a2c25);
            for(int i=0;i<26;i++){p.setColor(i%3==0?0xffe4ddd2:i%3==1?0xff8a8178:0xff15100d);c.drawCircle(-27+i*37%55,-12+i*17%14,.5f+i%4*.3f,p);}
            for(int i=0;i<5;i++)stone(c,-32+i*16,3+i%2,4,3,i%2==0?0xffa39a88:0xff8d877c);
        }
        return picture;
    }
    void pile(Canvas c,boolean near){
        if(!near){
            p.setColor(0x55201810);soft(2.4f);box.set(-36,-12,36,6);c.drawOval(box,p);soft(0);
            c.save();c.scale(1,.34f);glow(c,0,-14,30,0xffff8a2a);c.restore();
            wood(c,-18,-4,7,-62,5,0xff4a3022);wood(c,19,-4,-6,-60,5.4f,0xff553826);wood(c,0,-3,1,-64,5,0xff3d291d);
        }else{
            wood(c,-30,1,-1,-41,5.4f,0xff6a4630);wood(c,31,0,2,-37,5.6f,0xff5a3a28);wood(c,-19,3,8,-55,5.2f,0xff7a5338);wood(c,21,3,-8,-52,5.4f,0xff6a4630);
            wood(c,-5,3,-13,-37,4.6f,0xff553826);wood(c,9,4,14,-31,4.6f,0xff7a5338);wood(c,-32,-3,2,3,4.8f,0xff5a3a28);wood(c,-6,4,33,-2,5,0xff6a4630);
            // Embers along the edges of the wood.
            soft(.8f);for(int i=0;i<16;i++){float x=-22+i*29%45,y=-3-i*17%36*(1-Math.abs(x)/40);line(c,x,y,x+2.4f,y-3.4f,i%2==0?0xffffa030:0xffff5a1c,1.5f);}soft(0);
        }
    }

    // ---- the pictures of the story

    /** The last two that were shown, the newest first. */
    private final Bitmap[] shown=new Bitmap[2];
    private final int[] shownIs={-1,-1};
    /** One of the story pictures of FridayPanel, filling width by height. */
    void scene(Canvas c,int scene,float width,float height){
        int wide=Math.round(width),high=Math.round(height);
        if(wide<8||high<8||scene<0||scene>=FridayScenes.COUNT)return;
        // Larger than this they gain nothing.
        float less=Math.min(1,1200f/wide);
        int w=Math.round(wide*less),h=Math.round(high*less);
        if(!shows(0,scene,w,h)){
            boolean second=shows(1,scene,w,h);
            Bitmap picture=second?shown[1]:new FridayScenes().paint(scene,w,h);
            shown[1]=shown[0];shownIs[1]=shownIs[0];shown[0]=picture;shownIs[0]=scene;
        }
        put(c,shown[0],0,0,width,height);
    }
    private boolean shows(int place,int scene,int w,int h){return shownIs[place]==scene&&shown[place]!=null&&shown[place].getWidth()==w&&shown[place].getHeight()==h;}

    // ---- people: 0,0 is the ground under them, a head is 40 high, and they look to the right

    /** Where the joints are in a pose: the chin with the tilt, the neck, the arms, the hip and the legs. */
    static final int CHIN=0,NECK=3,FAR_ARM=5,NEAR_ARM=11,HIP=17,FAR_LEG=19,NEAR_LEG=23,FAR_BEND=27,NEAR_BEND=28;

    /** hands is that of the far arm and 16 times that of the near one; sits: the cloth goes along the thighs. */
    void man(Canvas c,int who,float[] j,int look,int hands,boolean sits,float x,float y,float size,boolean left){
        c.save();c.translate(x,y);c.scale(left?-size:size,size);
        if(left)lightX=-lightX;
        float arm=who==FRIDAY?11.6f:14.4f,leg=who==FRIDAY?17.4f:18.8f;
        arm(c,who,j,FAR_ARM,arm*.95f,j[FAR_BEND],hands&15);
        leg(c,who,j,FAR_LEG,2.6f,leg*.95f,sits);
        torso(c,who,j);
        if(sits)hips(c,who,j,true);
        leg(c,who,j,NEAR_LEG,-3.4f,leg,sits);
        if(!sits)hips(c,who,j,false);
        belt(c,who,j);
        head(c,who,look,j[CHIN],j[CHIN+1],j[CHIN+2]);
        arm(c,who,j,NEAR_ARM,arm,j[NEAR_BEND],hands>>4);
        if(left)lightX=-lightX;
        c.restore();
    }
    private void arm(Canvas c,int who,float[] j,int o,float w,float bend,int hand){
        float sx=j[o],sy=j[o+1],ex=j[o+2],ey=j[o+3],wx=j[o+4],wy=j[o+5];
        hand(c,who,wx,wy,(float)Math.toDegrees(Math.atan2(wy-ey,wx-ex))+bend,hand);
        shoulder=o==FAR_ARM?1:-1;joined=true;
        tube(sx,sy,w,sx+(ex-sx)*.45f,sy+(ey-sy)*.45f,w*.96f,ex,ey,w*.72f,ex+(wx-ex)*.34f,ey+(wy-ey)*.34f,w*.76f,wx,wy,w*.5f);
        form(c,SKIN[who],w*.34f,1);
    }
    /** The hand of a pose once more, over what it holds. */
    void grip(Canvas c,int who,float[] j,int o,int hand,float x,float y,float size,boolean left){
        c.save();c.translate(x,y);c.scale(left?-size:size,size);
        hand(c,who,j[o+4],j[o+5],(float)Math.toDegrees(Math.atan2(j[o+5]-j[o+3],j[o+4]-j[o+2]))+j[o==FAR_ARM?FAR_BEND:NEAR_BEND],hand);c.restore();
    }
    private void leg(Canvas c,int who,float[] j,int o,float side,float w,boolean sits){
        float hx=j[HIP]+side*(sits?.4f:1),hy=j[HIP+1],kx=j[o],ky=j[o+1],ax=j[o+2],ay=j[o+3];
        foot(c,who,ax,ay,sits||Math.abs(ax-kx)>6);
        joined=true;
        tube(hx,hy,w,hx+(kx-hx)*.5f,hy+(ky-hy)*.5f,w*.92f,kx,ky,w*.68f,kx+(ax-kx)*.34f-w*.05f,ky+(ay-ky)*.34f,w*.76f,ax,ay-1,w*.42f);
        form(c,SKIN[who],w*.3f,1);
        // The kneecap.
        glow(c,kx+1,ky-1,w*.3f,lit(tone(SKIN[who]),.3f));
        if(sits)thigh(c,who,hx,hy,kx,ky,w*1.2f,sits);
    }
    /** The wrap or the ragged trousers round one thigh. */
    private void thigh(Canvas c,int who,float hx,float hy,float kx,float ky,float w,boolean sits){
        float t=who==FRIDAY?.9f:.82f,ex=hx+(kx-hx)*t,ey=hy+(ky-hy)*t,mx=(hx+ex)/2,my=(hy+ey)/2;
        float a=(float)Math.toDegrees(Math.atan2(ky-hy,kx-hx)),l=(float)Math.hypot(ex-hx,ey-hy);
        if(who==ROBINSON){
            c.save();c.translate(hx,hy);c.rotate(a);path.rewind();path.moveTo(l,-w*.47f);
            for(int i=0;i<5;i++){float y=-w*.47f+i*w*.188f;path.lineTo(l+w*(.66f+i%2*.16f),y+w*.08f);path.lineTo(l+w*.42f,y+w*.188f);}
            path.close();edge=path;form(c,0xff3a5074,0,1);c.restore();
        }
        tube(hx,hy,w,mx,my,w*1.02f,ex,ey,w*.95f);if(who==ROBINSON)edge=null;
        cloth(c,who,0xffc9822e,0,0);
        tube(hx,hy,w,mx,my,w*1.02f,ex,ey,w*.95f);cloth(c,who,0xffc9822e,w*.28f,who==FRIDAY?1:0);
        c.save();c.clipPath(path);c.translate(hx,hy);c.rotate(a);
        if(who==FRIDAY)weave(c,-l*.1f,l+w,-w*.7f,w*.7f,true);
        else for(int i=0;i<4;i++)line(c,l*(.2f+i*.2f),-w*.3f+i%2*w*.4f,l*(.34f+i*.2f),-w*.1f+i%2*w*.3f,tone(0x66202f4c),1.2f);
        c.restore();
    }
    /** The wrap in its own colour, or the faded blue of the trousers, which takes less of the light. */
    private void cloth(Canvas c,int who,int wrap,float soft,float line){
        float before=strong;if(who==ROBINSON)strong*=.4f;
        form(c,who==FRIDAY?wrap:0xff41597f,soft,line);strong=before;
    }
    /** Bands across the cloth, from x0 to x1: madder red, cream points and dark threads. */
    private void weave(Canvas c,float x0,float x1,float y0,float y1,boolean along){
        c.save();if(!along)c.rotate(90);
        for(float x=x0;x<x1;x+=11){
            line(c,x,y0,x,y1,tone(0xd9a23420),3.6f);line(c,x+2.7f,y0,x+2.7f,y1,tone(0xcc4a2413),.9f);line(c,x-2.7f,y0,x-2.7f,y1,tone(0xcc4a2413),.9f);
            for(float y=y0;y<y1;y+=4){line(c,x+5,y,x+6.8f,y+2,tone(0xe6f6dfa8),1);line(c,x+6.8f,y+2,x+5,y+4,tone(0xe6f6dfa8),1);}
        }
        c.restore();
    }
    private void torso(Canvas c,int who,float[] j){
        float nx=j[NECK],ny=j[NECK+1],lx=j[NEAR_ARM],ly=j[NEAR_ARM+1],rx=j[FAR_ARM],ry=j[FAR_ARM+1],hx=j[HIP],hy=j[HIP+1];
        float w=who==FRIDAY?12.5f:14.5f,out=who==FRIDAY?3.4f:4.6f;
        float ax=lx+(hx-lx)*.3f,ay=ly+(hy-ly)*.4f,bx=rx+(hx-rx)*.2f,by=ry+(hy-ry)*.36f;
        shape(nx-6,ny-3,lx+2,ly-out-1.6f,lx-out,ly,lx-out+2,ly+8,ax,ay,hx-w+(lx-hx)*.1f,ly+(hy-ly)*.72f,hx-w-1,hy+3,hx,hy+7,hx+w+1,hy+3,hx+w+(rx-hx)*.1f,ry+(hy-ry)*.72f,bx,by,rx+out-1.4f,ry+8,rx+out,ry,rx-1,ry-out-1.4f,nx+6,ny-3);
        form(c,SKIN[who],6,1);c.save();c.clipPath(path);
        int dark=mix(tone(SKIN[who]),INK,.5f)&0xffffff|0x99000000,bright=lit(tone(SKIN[who]),.36f);
        float mx=nx+(rx-lx)*.08f,cy=ny+(hy-ny)*.36f,s=(rx-lx)/40;
        glow(c,mx-9*s,cy-6,9,bright&0xffffff|0x99000000);glow(c,mx+8*s,cy-6,7,bright&0xffffff|0x66000000);
        // Collarbones, chest, the line down the middle, the ribs and the navel.
        soft(1.1f);
        curve(c,nx-3,ny+4,nx-9*s,ny+3,lx+4,ly-1,dark,1.4f);curve(c,nx+4,ny+4,nx+9*s,ny+3,rx-3,ry-1,dark,1.3f);
        curve(c,lx+5,cy-3,mx-9*s,cy+5,mx,cy,dark,1.9f);curve(c,mx,cy,mx+8*s,cy+5,rx-2,cy-3,dark,1.8f);
        curve(c,mx,cy-8,mx+.6f,cy+8,hx+1,hy-10,dark,1.4f);
        for(int i=0;i<(who==FRIDAY?1:2);i++){float y=cy+(hy-cy)*(.36f+i*.24f);curve(c,mx-7,y-1,mx,y+2,mx+7,y-1,dark,1.1f);}
        soft(0);
        p.setColor(dark|0xff000000);c.drawCircle(hx+1.4f,hy-9,1.1f,p);c.restore();
        // The neck, with the shadow of the chin on it.
        float cx=j[CHIN]-5,cw=who==FRIDAY?13.6f:16.5f;
        tube(nx-.5f,ny-5,cw*1.06f,(nx+cx)/2,(ny+j[CHIN+1]-6)/2,cw,cx,j[CHIN+1]-12,cw);
        edge=null;form(c,SKIN[who],0,0);c.save();c.clipPath(path);glow(c,cx+3,j[CHIN+1]-2,12,mix(tone(SKIN[who]),INK,.62f));c.restore();
        if(who==FRIDAY)necklace(c,nx,ny,s);
    }
    private void necklace(Canvas c,float nx,float ny,float s){
        float x0=nx-9*s,x1=nx+10*s,low=ny+21;
        curve(c,x0,ny-1,nx+1,low,x1,ny-1,tone(0xff3c2414),1.7f);
        for(int i=1;i<10;i++){
            float t=i/10f,x=(1-t)*(1-t)*x0+2*t*(1-t)*(nx+1)+t*t*x1,y=(1-t)*(1-t)*(ny-1)+2*t*(1-t)*low+t*t*(ny-1),r=i==5?2.9f:1.9f;
            p.setColor(tone(0xff4a2d1a));c.drawCircle(x,y+(i==5?1.4f:.4f),r+.8f,p);
            p.setColor(tone(i%2==0?0xffffe9d2:0xfffffaf0));c.drawCircle(x,y+(i==5?1.4f:.4f),r,p);
            if(i==5)line(c,x,y-.4f,x,y+3.2f,tone(0xffc08a6a),.8f);
        }
    }
    /** The woven wrap, or the ragged trousers; when he sits, only the seat of them. */
    private void hips(Canvas c,int who,float[] j,boolean sits){
        float hx=j[HIP],hy=j[HIP+1],w=who==FRIDAY?14.5f:17,nk=j[NEAR_LEG],fk=j[FAR_LEG],low=Math.min(j[NEAR_LEG+1],j[FAR_LEG+1])-2;
        if(sits)shape(hx-w,hy-9,hx-w-2.4f,hy+2,hx-w+3,hy+10,hx+3,hy+10.6f,hx+w,hy+6,hx+w-1,hy-8,hx,hy-6.6f);
        else if(who==FRIDAY){
            float l=Math.min(nk,hx)-10.5f,r=Math.max(fk,hx)+10;
            shape(hx-w,hy-9,hx-w-2.5f,hy+4,l-1.5f,(hy+low)/2,l-1,low,l+2,low+2.4f,(l+r)/2-2,low+4,r-2,low+2,r+1,low-.6f,r+1.5f,(hy+low)/2,hx+w+2.5f,hy+4,hx+w,hy-9,hx,hy-7);
        }else{
            low-=3;path.rewind();edge=path;path.moveTo(hx-w,hy-9);path.cubicTo(hx-w-3,hy+4,nk-12,hy+18,nk-11,low);
            for(int i=0;i<5;i++){path.lineTo(nk-9+i*3.9f,low+4.6f-i%2*2);path.lineTo(nk-7.2f+i*3.9f,low+.4f);}
            path.lineTo((nk+fk)/2,Math.min(hy+19,low-6));
            for(int i=0;i<5;i++){path.lineTo(fk-8.4f+i*3.7f,low+.4f);path.lineTo(fk-6.8f+i*3.7f,low+4-i%2*2);}
            path.lineTo(fk+10.4f,low-.6f);path.cubicTo(fk+11,hy+18,hx+w+3,hy+4,hx+w,hy-9);path.close();
        }
        cloth(c,who,0xffcf8a33,5,1);c.save();c.clipPath(path);
        if(who==FRIDAY){c.save();c.translate(0,hy+5);c.scale(-1,1);weave(c,0,low-hy+6,-60,60,false);c.restore();}
        if(!sits){
            // Folds, and where the end of the cloth lies over it.
            soft(1.4f);int fold=tone(who==FRIDAY?0x99512510:0x99182236);
            for(int i=0;i<4;i++)curve(c,hx-9+i*7,hy-2,hx-10+i*7.6f,(hy+low)/2,nk-6+i*(fk-nk+12)/3,low+4,fold,1.7f);
            soft(0);if(who==FRIDAY)curve(c,hx+7,hy-8,hx+12,(hy+low)/2,hx+5,low+5,tone(0xff5a2c14),1.5f);
        }
        c.restore();
    }
    private void belt(Canvas c,int who,float[] j){
        float hx=j[HIP],hy=j[HIP+1],w=who==FRIDAY?14.5f:17;
        int belt=who==FRIDAY?0xff9c3320:0xffc22a22;
        shape(hx-w-.6f,hy-13,hx-w-.8f,hy-6,hx,hy-3.4f,hx+w+.8f,hy-6,hx+w+.6f,hy-13,hx,hy-10.4f);form(c,belt,2.4f,1);
        curve(c,hx-w+1,hy-9,hx,hy-6,hx+w-1,hy-9,mix(tone(belt),INK,.35f),.9f);
        if(who==FRIDAY){
            tube(hx+9,hy-7,5,hx+12,hy+1,5.6f,hx+10.5f,hy+11,5);form(c,0xffb8432a,1.6f,.8f);
            for(int i=0;i<4;i++)line(c,hx+8.6f+i*1.5f,hy+12,hx+8.2f+i*1.7f,hy+15.6f,tone(0xfff0d090),.9f);
            shape(hx+5.5f,hy-11,hx+12,hy-11.6f,hx+13.4f,hy-6,hx+7,hy-4.6f);form(c,0xffb8432a,1.6f,.8f);
        }
    }

    /** The wrist is at x,y; the angle leads to the fingers. */
    void hand(Canvas c,int who,float x,float y,float angle,int kind){
        int skin=tone(SKIN[who]),ink=mix(skin,INK,.72f),inside=mix(skin,0xffe8a878,.34f);
        c.save();c.translate(x,y);c.rotate(angle);
        float big=who==FRIDAY?1:1.12f;c.scale(big,big);
        for(int coat=0;coat<2;coat++){
            boolean under=coat==0;float more=under?1.9f:0;int color=under?ink:skin;
            if(kind==OPEN){
                // The palm is lighter than the back of the hand.
                if(!under)color=inside;
                line(c,3,0,7.4f,0,color,8.4f+more);
                for(int i=0;i<4;i++){
                    float a=(float)Math.toRadians(-15+i*10.5f),l=i==0?7:i==3?5.8f:8.3f,fy=-3.5f+i*2.35f;
                    line(c,9,fy,9+l*(float)Math.cos(a),fy+l*(float)Math.sin(a),color,2.5f+more);
                }
                line(c,4,-3,8,-8.6f,color,2.9f+more);
                if(!under){line(c,-1,0,3,0,skin,5.6f);curve(c,4,-1,8,1,10,-2,mix(skin,INK,.25f),.7f);}
            }else if(kind==FLAT){
                line(c,2,0,8,.6f,color,5.4f+more);line(c,8,.4f,16.4f,-1.4f,color,3+more);line(c,8,1.6f,15,1,color,2.8f+more);line(c,4,-1.6f,9.4f,-5.4f,color,2.8f+more);
                if(!under)line(c,3,-1,14.6f,-1.8f,inside,1.3f);
            }else if(kind==LOOSE){
                line(c,3,0,7,.4f,color,7.4f+more);
                for(int i=0;i<4;i++)line(c,8,-2.7f+i*1.9f,13.4f-i*.8f,-.8f+i*1.7f,color,2.4f+more*.8f);
                if(!under)for(int i=1;i<4;i++)line(c,9.4f,-2.8f+i*1.8f,12.8f-i*.7f,-1.7f+i*1.7f,ink&0xffffff|0x88000000,.7f);
                line(c,3.6f,-2.6f,9,-4.4f,color,2.7f+more);
            }else{
                line(c,3.4f,0,6.6f,0,color,9.4f+more);
                if(kind==POINT)line(c,7,-3,17.4f,-3.6f,color,2.7f+more);
                if(!under){for(int i=0;i<3;i++)line(c,5.6f+(kind==POINT?0:.4f),-2.6f+i*2.6f,10,-2.4f+i*2.5f,ink&0xffffff|0xaa000000,.8f);line(c,3,-3.4f,8.4f,-1.4f,lit(skin,.2f),2.7f);}
                else line(c,3,-3.4f,8.4f,-1.4f,color,2.7f+more);
            }
        }
        if(kind!=OPEN)glow(c,5,-2.4f,4,lit(skin,strong*.8f)&0xffffff|0x99000000);
        c.restore();
    }
    /** Bare feet, from the side or toward the viewer. */
    private void foot(Canvas c,int who,float x,float y,boolean aside){
        c.save();c.translate(x,y);if(who==ROBINSON)c.scale(1.1f,1.05f);
        if(aside)shape(-3.6f,-3,-5.6f,4,-5,8,2,8.2f,10,8.4f,17,8.2f,18.4f,5.6f,14,3.2f,8,.4f,3.6f,-4);
        else shape(-3.4f,-3,-4.6f,4,-6,9.6f,-3,12,3,12.6f,9.4f,11,9,7,5,2,3.4f,-3);
        form(c,SKIN[who],2.6f,1);
        int ink=mix(tone(SKIN[who]),INK,.6f);
        for(int i=0;i<4;i++)if(aside)line(c,13.4f+i*1.3f,4.6f+i*.7f,14.6f+i*1.1f,7.6f,ink,.6f);else line(c,-2.6f+i*2.9f,9,-2.9f+i*2.9f,11.6f,ink,.7f);
        c.restore();
    }

    /** Three quarters to the right: the chin is at x,y, and the head is a hundred high in its own measures. */
    void head(Canvas c,int who,int look,float x,float y,float tilt){
        c.save();c.translate(x,y);c.rotate(tilt);c.scale(.4f,.4f);
        boolean blink=(look&BLINK)!=0;look&=7;
        int skin=tone(SKIN[who]),dark=mix(skin,INK,.55f),bright=lit(skin,strong);
        if(who==ROBINSON)mane(c,true);
        else{shape(26,-94,8,-110,-20,-106,-38,-86,-41,-60,-33,-36,-22,-34,-14,-70);form(c,HAIR[0],6,2.4f);}
        float jaw=look==LAUGH?5:0;
        shape(29,-84,34,-68,31,-56,34,-45,31,-27,23,-8+jaw,11,jaw,-3,-3+jaw,-18,-19,-25,-44,-26,-70,-8,-94,14,-96);{float before=strong;strong*=.45f;form(c,SKIN[who],13,2.4f);strong=before;}
        c.save();c.clipPath(path);
        glow(c,2,-34,17,mix(skin,0xffd8603a,.4f)&0xffffff|0x70000000);glow(c,8,-74,22,bright&0xffffff|0x90000000);glow(c,-4,-44,20,bright&0xffffff|0x66000000);
        c.restore();
        // The ear.
        shape(-22,-56,-30,-55,-32,-44,-27,-34,-20,-36);form(c,SKIN[who],4,2.2f);curve(c,-23,-50,-30,-48,-25,-39,dark,2.2f);
        eyes(c,who,look,blink,skin,dark);
        // The nose: its shadow side, the tip and the nostrils.
        soft(1.6f);curve(c,19,-54,24,-42,25,-35,dark&0xffffff|0x99000000,3);soft(0);
        glow(c,18.6f,-35,6,bright&0xffffff|0xcc000000);line(c,17,-46,18.6f,-38,bright&0xffffff|0x55000000,3);
        curve(c,25,-37,29,-29,19,-27,dark,2.4f);curve(c,12,-32,9,-27,15,-27,dark,2.2f);line(c,17,-28,18,-28,mix(skin,INK,.8f),2);
        if(who==ROBINSON)mane(c,false);else curls(c);
        mouth(c,who,look,skin,dark);
        c.restore();
    }
    private void eyes(Canvas c,int who,int look,boolean blink,int skin,int dark){
        int brow=mix(tone(HAIR[who]),INK,.3f);
        for(int i=0;i<2;i++){
            float x=i==0?3:24,w=i==0?8.4f:6.4f,y=-50;
            glow(c,x,y-1,w*1.2f,mix(skin,INK,.34f)&0xffffff|0x66000000);
            if(blink||look==LAUGH)curve(c,x-w,y+(blink?0:2),x,y+(blink?4:-8),x+w,y+(blink?0:2),mix(skin,INK,.88f),3);
            else{
                float open=look==WARY?7.4f:look==SMILE?6.6f:6.8f;
                path.rewind();path.moveTo(x-w,y+1);path.quadTo(x-w*.1f,y-open*1.35f,x+w,y);path.quadTo(x+w*.1f,y+open*.95f,x-w,y+1);path.close();
                p.setShader(null);p.setColor(tone(0xfffbf4e8));c.drawPath(path,p);c.save();c.clipPath(path);
                float ix=x+(look==WARY?-w*.3f:w*.16f);
                p.setColor(tone(0xff4a2812));c.drawCircle(ix,y-.6f,4.7f,p);p.setColor(0xff120a06);c.drawCircle(ix,y-.6f,2.7f,p);
                p.setColor(0xffffffff);c.drawCircle(ix-1.6f,y-2.6f,1.5f,p);c.restore();
                curve(c,x-w-1,y+1.6f,x-w*.1f,y-open*1.45f,x+w+.6f,y-.4f,mix(skin,INK,.9f),2.7f);
                curve(c,x-w*.7f,y+3.6f,x,y+open*1.05f,x+w*.8f,y+2.4f,dark&0xffffff|0x88000000,1.3f);
            }
            float up=look==LAUGH?4:look==WARY?1:2,in=look==WARY?-3.4f:0;
            if(i==0)curve(c,x-w-2,y-10.6f-up,x-3,y-17-up,x+w-1.4f,y-13-up-in,brow,who==FRIDAY?3.5f:4.8f);
            else curve(c,x-w+2,y-13-up-in,x+1,y-16.6f-up,x+w+1.6f,y-10.6f-up,brow,who==FRIDAY?3.2f:4.4f);
        }
    }
    private void mouth(Canvas c,int who,int look,int skin,int dark){
        int lip=mix(skin,0xff8e3426,who==FRIDAY?.5f:.3f);boolean bearded=who==ROBINSON;
        if(look==LAUGH){
            path.rewind();path.moveTo(2,-20);path.quadTo(14,-16.4f,26,-21.4f);path.quadTo(25,-4.6f,14,-3.4f);path.quadTo(5,-5,2,-20);path.close();edge=path;
            stroke(c,path,mix(lip,INK,.25f),3.8f);p.setColor(tone(0xff5a1a16));c.drawPath(path,p);
            c.save();c.clipPath(path);
            path.rewind();path.moveTo(0,-23);path.lineTo(28,-24);path.lineTo(26,-15.6f);path.quadTo(14,-11.4f,2,-14.6f);path.close();p.setColor(tone(0xfff6ece0));c.drawPath(path,p);
            glow(c,14,-2,7,tone(0xffd0605a));c.restore();
            if(!bearded)curve(c,-2,-25,-4.6f,-20,-2,-15,dark&0xffffff|0xaa000000,1.8f);
        }else if(look==SMILE){
            curve(c,3.4f,-19.4f,10,-19,15,-17.4f,lip,3.4f);curve(c,15,-17.4f,20,-18.8f,26,-20.6f,lip,3.2f);
            curve(c,6,-16.4f,15,-7.4f,24,-17,lit(lip,.3f),4.2f);curve(c,2,-20.6f,14,-9.4f,27,-21.6f,mix(skin,INK,.75f),1.9f);
            if(!bearded)curve(c,-1,-24,-3,-20,0,-17,dark&0xffffff|0x99000000,1.7f);
        }else{
            curve(c,4,-17,11,-21,15,-18.6f,lip,3.4f);curve(c,15,-18.6f,19,-20.6f,25,-17.6f,lip,3.2f);
            curve(c,6,-15.4f,15,-9.6f,24,-15.8f,lit(lip,.3f),3.8f);curve(c,3,-17,14,-14.4f,26,-17.6f,mix(skin,INK,.75f),1.8f);
        }
    }
    /** Friday's short curls: small rings, the outer ones over the edge. */
    private void curls(Canvas c){
        shape(29,-84,26,-97,8,-108,-18,-104,-36,-86,-40,-62,-32,-36,-26,-38,-24,-56,-19,-66,-16,-77,-2,-83,14,-84);form(c,HAIR[0],7,0);
        int base=tone(HAIR[0]),shine=lit(tone(HAIR_LIGHT[0]),strong*.6f);
        for(int coat=0;coat<2;coat++)for(int i=0;i<15;i++){
            float a=(float)Math.toRadians(150+i*11.4f);
            float x=-5+37*(float)Math.cos(a),y=-70+37*(float)Math.sin(a),r=7.6f;
            p.setShader(null);p.setColor(coat==0?mix(base,INK,.6f):base);c.drawCircle(x,y,coat==0?r+2:r,p);
        }
        for(int row=0;row<4;row++)for(int i=0;i<11-row*2;i++){
            float t=(i+.5f)/(11-row*2),a=(float)Math.toRadians(168+t*150-row*3),r=38-row*8.4f;
            float x=-5+r*(float)Math.cos(a),y=-71+r*1.02f*(float)Math.sin(a);
            if(y>-84+row*2&&x>-14)continue;
            ring(c,x,y,4.6f,shine);
        }
        for(int i=0;i<5;i++)ring(c,-12+i*8.6f,-86-i%2*3+(i==0?4:0),4.8f,shine);
        for(int i=0;i<4;i++)ring(c,-31+i%2*5,-60+i*7,3.8f,shine);
    }
    private void ring(Canvas c,float x,float y,float r,int shine){
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);box.set(x-r,y-r,x+r,y+r);
        p.setStrokeWidth(1.8f);p.setColor(0xaa0d0705);c.drawArc(box,10,150,false,p);
        p.setColor(shine&0xffffff|0xcc000000);p.setStrokeWidth(1.7f);c.drawArc(box,185,130,false,p);p.setStyle(Paint.Style.FILL);
    }
    /** Robinson's wild hair behind the face, then his beard, the hair over the brow and the red band. */
    private void mane(Canvas c,boolean behind){
        if(behind){
            shag(c,-6,-60,-60,-236,15,50,72);
            // The tails of the band.
            for(int i=0;i<2;i++){tube(-34,-67,9,-50,-62+i*4,11,-64,-50+i*15,11,-78,-50+i*20,4);form(c,0xffc22a22,3,2);}
            return;
        }
        // Beard and moustache.
        shape(-23,-44,-24,-20,-14,2,1,11,14,12,25,3,32,-14,32,-28,26,-24.6f,15,-25.4f,4,-24.6f,-8,-26,-16,-40);
        form(c,HAIR[1],8,2);c.save();c.clipPath(path);
        for(int i=0;i<15;i++){float x=-21+i*3.8f;curve(c,x,-36+i%3*4,x+2,-14,x+(6-i)*.6f+2,16,tone(i%2==0?HAIR_LIGHT[1]:0xff24140b)&0xffffff|0x99000000,1.5f);}
        c.restore();
        // The hair over the brow, and the band.
        shag(c,0,-70,-20,-172,9,34,45);
        path.rewind();path.moveTo(-32,-76);path.quadTo(4,-73,34,-80);path.lineTo(35,-68);path.quadTo(6,-60,-33,-64);path.close();edge=path;form(c,0xffc22a22,5,2.2f);
        curve(c,-30,-69,4,-65,33,-73,mix(tone(0xffc22a22),INK,.4f),1.3f);
        shape(-36,-76,-27,-77,-26,-63,-36,-62);form(c,0xffc22a22,4,2);
    }
    /** Wavy locks round x,y, swept the way they are counted, over a dark ground. */
    private void shag(Canvas c,float x,float y,float from,float to,int n,float in,float out){
        float step=(to-from)/n,way=Math.signum(step);
        for(int coat=0;coat<2;coat++){
            if(coat==1){p.setShader(null);p.setColor(mix(tone(HAIR[1]),INK,.5f));path.rewind();path.moveTo(x,y);for(int i=0;i<=n;i++)path.lineTo(round(x,in,from+step*i,true),round(y,in,from+step*i,false));path.close();c.drawPath(path,p);}
            for(int row=0;row<2;row++)for(int i=0;i<=n;i++){
                float a=from+step*(i+row*.5f),far=(row==0?out:out*.8f)+i*7%5*2.6f-5,near=in*(row==0?.7f:.3f),bend=(i%2==0?13:-3)*way;
                tube(round(x,near,a,true),round(y,near,a,false),9,round(x,(near+far)*.5f,a+bend*.4f,true),round(y,(near+far)*.5f,a+bend*.4f,false),11,
                    round(x,far*.86f,a+8*way-bend*.3f,true),round(y,far*.86f,a+8*way-bend*.3f,false),7,round(x,far,a+18*way+bend*.4f,true),round(y,far,a+18*way+bend*.4f,false),1.6f);
                int color=mix(HAIR[1],HAIR_LIGHT[1],(i*5+row*2)%7*.11f);
                if(coat==0)stroke(c,path,mix(tone(HAIR[1]),INK,.75f),4);else{edge=path;form(c,color,3.4f,0);}
            }
        }
    }
    /** The point at that angle on a circle. */
    static float round(float middle,float r,float degrees,boolean across){double a=Math.toRadians(degrees);return middle+r*(float)(across?Math.cos(a):Math.sin(a));}

    // ---- brushes

    /** Painted large for its fine lines, kept at half the size: about two dots for one of the map. */
    private static Bitmap half(Bitmap large){
        Bitmap small=Bitmap.createScaledBitmap(large,large.getWidth()/2,large.getHeight()/2,true);small.setHasMipMap(true);large.recycle();
        return small;
    }
    static Bitmap blank(int wide,int high){
        Bitmap picture=Bitmap.createBitmap(wide,high,Bitmap.Config.ARGB_8888);picture.setHasMipMap(true);return picture;
    }
    /** A closed soft shape through the given points. */
    void shape(float... at){
        int n=at.length/2;edge=path;
        path.rewind();path.moveTo(at[0],at[1]);
        for(int i=0;i<n;i++){
            int a=(i+n-1)%n*2,b=i*2,d=(i+1)%n*2,e=(i+2)%n*2;
            path.cubicTo(at[b]+(at[d]-at[a])/6,at[b+1]+(at[d+1]-at[a+1])/6,at[d]-(at[e]-at[b])/6,at[d+1]-(at[e+1]-at[b+1])/6,at[d],at[d+1]);
        }
        path.close();
    }
    private final float[] shoulderArc=new float[16];
    /** For the next limb: 1 or -1 for the outer side of a shoulder, and whether its end grows into a hand or a foot. */
    private int shoulder;
    private boolean joined;
    /** A rounded limb through x, y, width triples. It has no edge at its start, so it grows out of what is there. */
    void tube(float... at){
        int n=at.length/3,m=(n-1)*8;
        float[] x=new float[m+1],y=new float[m+1],w=new float[m+1];
        for(int i=0;i<=m;i++){
            int k=Math.min(n-2,i/8);float t=i/8f-k;
            x[i]=along(at,k,0,t);y[i]=along(at,k,1,t);w[i]=along(at,k,2,t)/2;
        }
        path.rewind();rim.rewind();edge=rim;
        // The shoulder: over the outer side of the start, and from the armpit on the inner one.
        int outer=shoulder,skip=outer==0?0:4;shoulder=0;
        if(outer!=0){
            float dx=x[1]-x[0],dy=y[1]-y[0],l=Math.max(.001f,(float)Math.hypot(dx,dy))/w[0];
            for(int q=0;q<8;q++){
                double r=Math.toRadians(80-q*10);float cos=(float)Math.cos(r)*outer,sin=(float)Math.sin(r),px=x[0]+dy/l*cos-dx/l*sin,py=y[0]-dx/l*cos-dy/l*sin;
                shoulderArc[q*2]=px;shoulderArc[q*2+1]=py;
            }
        }
        for(int side=1;side>-2;side-=2)for(int k=0;k<=m;k++){
            int i=side>0?k:m-k,a=Math.max(0,i-1),b=Math.min(m,i+1);
            float dx=x[b]-x[a],dy=y[b]-y[a],l=Math.max(.001f,(float)Math.hypot(dx,dy)),ox=dy/l*w[i]*side,oy=-dx/l*w[i]*side;
            if(side>0&&k==0){
                path.moveTo(x[i]+ox,y[i]+oy);
                if(outer>0){rim.moveTo(shoulderArc[0],shoulderArc[1]);for(int q=1;q<8;q++)rim.lineTo(shoulderArc[q*2],shoulderArc[q*2+1]);rim.lineTo(x[i]+ox,y[i]+oy);}
                else rim.moveTo(x[i]+ox,y[i]+oy);
            }else{
                path.lineTo(x[i]+ox,y[i]+oy);
                if(side>0&&outer<0&&i<=skip||side<0&&k==0&&joined)rim.moveTo(x[i]+ox,y[i]+oy);
                else if(!(side<0&&outer>0&&i<skip))rim.lineTo(x[i]+ox,y[i]+oy);
                if(side<0&&k==m&&outer<0)for(int q=7;q>=0;q--)rim.lineTo(shoulderArc[q*2],shoulderArc[q*2+1]);
            }
            if(k==m)for(int q=1;q<8;q++){
                double r=Math.PI*q/8;float cos=(float)Math.cos(r),sin=(float)Math.sin(r)*side;
                float cx=x[i]+ox*cos+(side>0?dx:-dx)/l*w[i]*Math.abs(sin),cy=y[i]+oy*cos+(side>0?dy:-dy)/l*w[i]*Math.abs(sin);
                path.lineTo(cx,cy);if(side>0&&!joined)rim.lineTo(cx,cy);
            }
        }
        path.close();joined=false;
    }
    private static float along(float[] at,int k,int o,float t){
        int n=at.length/3;float a=at[Math.max(0,k-1)*3+o],b=at[k*3+o],d=at[(k+1)*3+o],e=at[Math.min(n-1,k+2)*3+o];
        return .5f*(2*b+(d-a)*t+(2*a-5*b+4*d-e)*t*t+(3*b-a-3*d+e)*t*t*t);
    }
    /** The last shape in the round: lit from the side of the light, in shadow on the other, with a dark edge. */
    void form(Canvas c,int color,float soft,float line){
        int base=tone(color);
        if(line>0&&edge!=null)stroke(c,edge,mix(base,INK,.78f),line*bold*2);
        p.setShader(null);p.setColor(base);c.drawPath(path,p);
        if(soft>0&&edge!=null){
            c.save();c.clipPath(path);
            c.save();c.translate(lightX*soft*.45f,lightY*soft*.45f);soft(soft*.5f);stroke(c,edge,mix(base,INK,.52f)&0xffffff|0xd0000000,soft*1.9f);c.restore();
            c.save();c.translate(-lightX*soft*.6f,-lightY*soft*.6f);soft(soft*.36f);stroke(c,edge,lit(base,strong),soft*1.1f);c.restore();
            soft(0);c.restore();
        }
        edge=path;
    }
    void soft(float blur){p.setMaskFilter(blur>0?new BlurMaskFilter(blur,BlurMaskFilter.Blur.NORMAL):null);}
    void stroke(Canvas c,Path what,int color,float wide){
        p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(wide);p.setColor(color);
        c.drawPath(what,p);p.setStyle(Paint.Style.FILL);
    }
    void line(Canvas c,float x0,float y0,float x1,float y1,int color,float wide){
        p.setShader(null);p.setColor(color);p.setStrokeWidth(wide);p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
        c.drawLine(x0,y0,x1,y1,p);p.setStyle(Paint.Style.FILL);
    }
    private final Path bow=new Path();
    void curve(Canvas c,float x0,float y0,float x1,float y1,float x2,float y2,int color,float wide){
        bow.rewind();bow.moveTo(x0,y0);bow.quadTo(x1,y1,x2,y2);stroke(c,bow,color,wide);
    }
    void glow(Canvas c,float x,float y,float r,int color){
        shader(new RadialGradient(x,y,r,new int[]{color,color&0xffffff|(color>>>24)*5/8<<24,color&0xffffff},new float[]{0,.4f,1},Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);p.setShader(null);
    }
    /** The paint's own colour would thin the shader out. */
    void shader(Shader shader){p.setStyle(Paint.Style.FILL);p.setColor(0xff000000);p.setShader(shader);}
    /** A colour of the day under the light of the picture. */
    int tone(int color){
        int out=color&0xff000000;
        for(int shift=0;shift<24;shift+=8)out|=(color>>shift&255)*(day>>shift&255)/255<<shift;
        return out;
    }
    /** The same colour where the light falls on it: brighter first, then a little of the light's own. */
    int lit(int color,float t){
        int out=color&0xff000000,most=Math.max(color>>16&255,Math.max(color>>8&255,color&255));
        float more=Math.min(1+t,Math.max(1,215f/Math.max(1,most)));
        for(int shift=0;shift<24;shift+=8)out|=Math.min(255,Math.round((color>>shift&255)*(1+(more-1)*(light>>shift&255)/255f)*(1-t*.2f)+(light>>shift&255)*t*.2f))<<shift;
        return out;
    }
    static int mix(int a,int b,float t){
        int out=0;
        for(int shift=0;shift<32;shift+=8){int from=a>>>shift&255,to=b>>>shift&255;out|=Math.round(from+(to-from)*t)<<shift;}
        return out;
    }
}
