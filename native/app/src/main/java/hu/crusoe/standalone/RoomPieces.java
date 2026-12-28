package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LightingColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import java.util.Random;

/**
 * Paints the pieces of the room for RoomArt: the hut without its roof, and every piece of furniture in its four turns.
 * A cell is 100 wide and 82 deep on the picture, and what is high goes straight up. 0,0 is the north-west corner of the
 * room, or of the cell a thing is in.
 */
class RoomPieces extends SeaScenes {
    static final float WIDE=100,DEEP=82,WALL=190,FAR=700,NEAR=410,LEAN=56;
    /** Dots for one of these measures. */
    static final float FINE=1.4f;
    /** Where the glass of a window would be: in the north wall. */
    static final float VIEW_L=215,VIEW_T=-150,VIEW_W=70,VIEW_H=74;

    /** The ground, plants and things of the island. The picture of a window does without. */
    final RoomWorld world;
    RoomPieces(RoomWorld world){this.world=world;}

    /** A picture and where it goes. */
    static final class Piece {
        final Bitmap picture;final float left,top,wide,high;
        Piece(Bitmap picture,float left,float top,float wide,float high){this.picture=picture;this.left=left;this.top=top;this.wide=wide;this.high=high;}
    }
    interface Painter {void on(Canvas c);}
    /** With the roughness of the painted things of the map. */
    Piece piece(float left,float top,float wide,float high,Painter painter){
        return smooth(left,top,wide,high,c->{painter.on(c);box.set(left,top,left+wide,top+high);world.roughen(c,box,wooden());});
    }
    boolean wooden(){return true;}
    Piece smooth(float left,float top,float wide,float high,Painter painter){
        Bitmap picture=blank(Math.round(wide*FINE),Math.round(high*FINE));Canvas c=new Canvas(picture);c.scale(FINE,FINE);c.translate(-left,-top);
        plain();sun(-.5f,-.85f,.4f,0xffffecc4,0xffffffff);painter.on(c);return new Piece(picture,left,top,wide,high);
    }
    void shadow(Canvas c,float l,float t,float r,float b){soft(6);p.setShader(null);p.setColor(0x80140a06);box.set(l,t,r,b);c.drawRoundRect(box,14,12,p);soft(0);}
    /** Lashed with a few turns of cord, across a log that goes up or, flat, across one that lies. */
    void lash(Canvas c,float x,float y,float half,boolean flat){
        for(int i=0;i<4;i++){float o=(i-1.5f)*4.4f;for(int coat=0;coat<2;coat++){int color=coat==0?mix(ROPE,INK,.75f):i%2==0?ROPE:0xffb8904c;float w=coat==0?5.4f:3.4f;
            if(flat)line(c,x+o-1.6f,y-half,x+o+1.6f,y+half,tone(color),w);else line(c,x-half,y+o+1.6f,x+half,y+o-1.6f,tone(color),w);}}
    }
    void plank(Canvas c,float l,float t,float r,float b,int color,int seed){
        path.rewind();float w=r-l;path.moveTo(l+noise(seed)*4,t);path.quadTo(l+w*.4f,t+(noise(seed+1)-.5f)*4,r-noise(seed+2)*4,t+(noise(seed+3)-.5f)*2);path.lineTo(r-noise(seed+4)*3,b);path.quadTo(l+w*.6f,b+(noise(seed+5)-.5f)*4,l+noise(seed+6)*3,b+(noise(seed+7)-.5f)*2);path.close();
        edge=path;form(c,color,3,1.1f);c.save();c.clipPath(path);
        for(int i=0;i<4;i++){float y=t+(b-t)*(.15f+.7f*noise(seed+i*3+8)),x=l+w*noise(seed+i*5+9)*.7f,d=30+noise(seed+i+20)*60;curve(c,x,y,x+d*.5f,y+(noise(seed+i)-.5f)*5,x+d,y,tone(i%3==0?0x55ffe0a8:0x663a1e0c),1.1f);}
        c.restore();
    }

    // ---- the hut without its roof

    Piece shell(){return piece(-150,-262,1000,694,c->{
        random=new Random(31);
        // The thatch is left along the tops of the walls, where the roof was.
        for(int side=-1;side<2;side+=2)for(int row=0;row<3;row++)for(int i=0;i<30;i++){float t=(i+row*.33f)/29f,z=high(t*NEAR),x=(side<0?-LEAN*z/WALL:FAR+LEAN*z/WALL)-side*row*5;
            thatch(c,x,t*NEAR-z+4,(side<0?180:0)+side*(-34+t*52)+(noise(i+side*9+row*40)-.5f)*40,50-row*9+noise(i*5+row)*16,row,i+side*50);}
        path.rewind();path.moveTo(-68,-178);path.lineTo(-58,-196);path.lineTo(758,-196);path.lineTo(768,-178);path.close();p.setShader(null);p.setColor(0xff4a2e16);c.drawPath(path,p);
        for(int row=0;row<4;row++)for(int i=0;i<52;i++){float x=-68+i*16.4f+row*5;thatch(c,x,-178+row*4,-90+(x-350)*.085f+(noise(i+row*50)-.5f)*50,64-row*11+noise(i*3+row)*16,row,i+row*70);}
        floor(c);back(c);side(c,-1);side(c,1);
        for(int side=-1;side<2;side+=2){float x=side<0?0:FAR;wood(c,x,3,x+side*LEAN,-WALL-8,16,0xffa5713e);for(int i=0;i<3;i++)lash(c,x+side*(8+i*20),-34-i*66,10,false);}
        wood(c,-66,-WALL-2,766,-WALL+1,17,0xffb67c44);for(int i=0;i<6;i++)lash(c,38+i*126,-WALL,10,true);
    });}
    /** How high the side walls are left at that depth. */
    private static float high(float y){return WALL-y*76/NEAR;}
    /** One leaf of the roof, split at its end as those outside. */
    private void thatch(Canvas c,float x,float y,float angle,float length,int row,int seed){
        int color=mix(mix(0xff8a5f2e,0xffc4934a,row/3f),0xfff0c880,noise(seed*7+row)*.62f);
        for(int k=-1;k<2;k++){
            float l=length*(k==0?1:.84f);int tint=k==0?color:mix(color,INK,.16f);
            c.save();c.translate(x,y);c.rotate(angle+k*(9+noise(seed+k)*6));path.rewind();path.moveTo(0,-2);path.quadTo(l*.45f,-7.4f,l,0);path.quadTo(l*.45f,7.4f,0,2);path.close();
            stroke(c,path,mix(tint,INK,.8f),2);p.setColor(tint);c.drawPath(path,p);line(c,l*.12f,2.4f,l*.72f,2,mix(tint,INK,.34f),2);line(c,l*.1f,-1.6f,l*.84f,-.4f,mix(tint,0xfffff0c0,.42f),1.1f);c.restore();
        }
    }
    private void floor(Canvas c){
        p.setShader(null);p.setColor(0xff28180d);c.drawRect(-6,-6,FAR+6,NEAR+10,p);
        for(int row=0;row<10;row++){
            float y=row*41.6f+1,x=-6-noise(row+3)*90;int k=0;
            while(x<FAR+4){
                float to=x+150+noise(row*9+k)*120;if(FAR-to<70)to=FAR+6;
                float l=Math.max(-6,x);int seed=row*13+k*5;
                if(to-l>12){plank(c,l+1.2f,y,to-1.2f,y+39.4f,mix(0xffa87844,noise(seed+2)<.5f?0xff8a5c34:0xffc59a60,noise(seed)*.75f),seed);
                    for(int e=0;e<2;e++)for(int i=0;i<2;i++){float px=e==0?l+9:to-9,py=y+10+i*20;p.setShader(null);p.setColor(0xff3a200f);c.drawCircle(px,py,2.7f,p);p.setColor(0xffd2a870);c.drawCircle(px-.4f,py-.4f,1.8f,p);}
                    if(noise(seed+31)<.3f){float px=l+40+noise(seed+7)*(to-l-80);box.set(px-10,y+13,px+10,y+25);p.setColor(0x77502c12);c.drawOval(box,p);box.inset(5,3);p.setColor(0xcc3a1e0c);c.drawOval(box,p);}}
                x=to;k++;
            }
        }
        // Sand he has brought in, and the shade along the walls.
        soft(5);for(int i=0;i<3;i++){p.setColor(0x55f0d494);box.set(300+i*8,NEAR-34-i*22,400-i*10,NEAR+4-i*20);c.drawOval(box,p);}soft(0);
        for(int i=0;i<40;i++){p.setColor(i%3==0?0x99fff0c0:0x88d8b070);c.drawCircle(300+noise(i)*110,NEAR-70*noise(i+50),.8f+noise(i+9),p);}
        shader(new LinearGradient(0,0,0,58,0xa0180c06,0x00180c06,Shader.TileMode.CLAMP));c.drawRect(-6,-2,FAR+6,60,p);
        shader(new LinearGradient(0,0,34,0,0x88180c06,0x00180c06,Shader.TileMode.CLAMP));c.drawRect(-6,-2,34,NEAR,p);
        shader(new LinearGradient(FAR,0,FAR-34,0,0x88180c06,0x00180c06,Shader.TileMode.CLAMP));c.drawRect(FAR-34,-2,FAR+6,NEAR,p);p.setShader(null);
        wood(c,302,NEAR+6,398,NEAR+5,13,0xffb99a68);
    }
    private void back(Canvas c){
        path.rewind();path.moveTo(0,0);path.lineTo(-LEAN,-WALL);path.lineTo(FAR+LEAN,-WALL);path.lineTo(FAR,0);path.close();p.setShader(null);p.setColor(0xff3a2010);c.drawPath(path,p);
        for(int i=7;i>=0;i--){float y=-12-i*24;wood(c,-LEAN*(-y)/WALL-(i%2==0?14:6),y+(noise(i)-.5f)*3,FAR+LEAN*(-y)/WALL+(i%2==0?6:14),y+(noise(i+9)-.5f)*3,25,mix(0xffa5713e,i%3==0?0xff865430:0xffbf8c52,noise(i+4)*.8f));
            for(int k=0;k<9;k++){float x=20+noise(i*9+k)*620,w=30+noise(i+k*7)*60;curve(c,x,y+(noise(k+i)-.5f)*12,x+w*.5f,y+(noise(k*3+i)-.5f)*14,x+w,y+(noise(k+i)-.5f)*12,tone(k%3==0?0x55ffdca0:0x553a1e0c),1.2f);}
            if(noise(i+70)<.7f){float x=330+noise(i+2)*320;box.set(x-7,y-5,x+7,y+4);p.setShader(null);p.setColor(0x99502c12);c.drawOval(box,p);box.inset(3.4f,2.4f);p.setColor(0xcc3a1e0c);c.drawOval(box,p);}}
        for(float x:new float[]{100,400,600}){soft(3);p.setColor(0x55140a06);c.drawRect(x+6,-WALL,x+15,0,p);soft(0);wood(c,x,2,x-1,-WALL,16,0xffb07840);lash(c,x,-160,10,false);lash(c,x,-28,10,false);}
        // The window: a frame of thinner logs, tied at its corners, with a shutter of cane beside it.
        p.setShader(null);p.setColor(0xff1a2a30);c.drawRect(VIEW_L-4,VIEW_T-4,VIEW_L+VIEW_W+4,VIEW_T+VIEW_H+4,p);
        for(int i=0;i<2;i++)wood(c,VIEW_L-5+i*(VIEW_W+10),VIEW_T+VIEW_H+12,VIEW_L-5+i*(VIEW_W+10),VIEW_T-12,11,0xffc08a4c);
        wood(c,VIEW_L-16,VIEW_T-5,VIEW_L+VIEW_W+16,VIEW_T-6,12,0xffcc9858);wood(c,VIEW_L-18,VIEW_T+VIEW_H+6,VIEW_L+VIEW_W+18,VIEW_T+VIEW_H+5,14,0xffcc9858);
        for(int i=0;i<4;i++)lash(c,VIEW_L-5+i%2*(VIEW_W+10),i<2?VIEW_T-5:VIEW_T+VIEW_H+5,8,i%2==0);
        path.rewind();path.moveTo(302,-154);path.lineTo(334,-146);path.lineTo(334,-58);path.lineTo(302,-70);path.close();edge=path;form(c,0xffc8a858,3,1.2f);for(int i=0;i<10;i++)line(c,303,-146+i*8,333,-138+i*8.4f,0x99604018,1.6f);lash(c,303,-140,5,false);lash(c,303,-84,5,false);
        shader(new LinearGradient(0,-60,0,2,0x00180c06,0x88180c06,Shader.TileMode.CLAMP));c.drawRect(-20,-60,FAR+20,2,p);p.setShader(null);
        wood(c,2,-1,FAR-2,0,9,0xff8a5a30);
    }
    /** A wall that runs toward us: its thin logs are cut off lower and lower. */
    private void side(Canvas c,int side){
        float at=side<0?0:FAR;
        for(int i=14;i>=0;i--){
            float z=6+i*12.8f,x=at+side*LEAN*z/WALL,end=z<=WALL-76?NEAR:NEAR*(WALL-z)/76;
            wood(c,x,-z+2,x+(noise(i)-.5f)*2,end-z,11,mix(side<0?0xff8a5a32:0xff9c6a3a,0xffb98650,noise(i*3+side)*.7f));
            box.set(x-5,end-z-3,x+5,end-z+6);p.setShader(null);p.setColor(mix(0xff8a5a32,INK,.7f));c.drawOval(box,p);box.inset(1.2f,1.2f);p.setColor(0xffdcb37c);c.drawOval(box,p);box.inset(2.2f,2.4f);p.setColor(0xffa87848);c.drawOval(box,p);
        }
        for(int k=0;k<2;k++){float y=k==0?120:320,z=high(y);wood(c,at,y,at+side*LEAN*z/WALL,y-z,11,0xffb07840);lash(c,at+side*LEAN*(z-24)/WALL,y-z+24,7,false);}
        wall(side);p.setShader(null);p.setColor(0xff1a2a30);c.drawPath(path,p);
        float[] q=hole(side);for(int i=0;i<4;i++){int n=(i+1)%4;wood(c,q[i*2],q[i*2+1],q[n*2],q[n*2+1],7,0xffcc9858);}
    }
    /** The corners of the window in a side wall. */
    static float[] hole(int side){
        float at=side<0?0:FAR,a=at+side*LEAN*52/WALL,b=at+side*LEAN*128/WALL;return new float[]{a,166-52,b,166-128,b,244-128,a,244-52};
    }
    private void wall(int side){float[] q=hole(side);path.rewind();path.moveTo(q[0],q[1]);for(int i=1;i<4;i++)path.lineTo(q[i*2],q[i*2+1]);path.close();}
    /** What is left of the south wall, before everything in the room. */
    Piece front(){return smooth(-130,340,960,170,c->{
        for(int half=0;half<2;half++){
            float l=half==0?-72:398,r=half==0?302:772,wl=half==0?106:506,wr=wl+88;
            soft(6);p.setShader(null);p.setColor(0x88140a06);c.drawRect(l+4,446,r-2,462,p);soft(0);
            for(int i=2;i>=0;i--){float y=404+i*18;int color=mix(0xff9a6636,0xffb98650,noise(i+half*5)*.8f);
                if(i>0)end(c,l-(i%2)*8,r+(i%2==0?-2:0),y,color,half);else{end(c,l,wl,y,color,half);end(c,wr,r,y,color,half);}}
            // A window: the board of its sill between two pegs.
            path.rewind();path.moveTo(wl-8,405);path.lineTo(wr+8,404);path.lineTo(wr+10,415);path.lineTo(wl-10,416);path.close();edge=path;form(c,0xffdcae6c,2.4f,1.3f);line(c,wl,409,wr-6,408,0x88fff0c8,1.4f);
            for(int i=0;i<2;i++){float x=i==0?wl-2:wr+2;wood(c,x,420,x,384,10,0xffc08a4c);lash(c,x,406,7,false);}
            wood(c,half==0?-70:770,452,half==0?-70:770,370,17,0xffa5713e);lash(c,half==0?-70:770,398,11,false);
        }
        for(int i=0;i<2;i++){float x=i==0?300:400;wood(c,x,456,x,356,18,0xffb67c44);lash(c,x,386,11,false);lash(c,x,430,11,false);}
        box.set(-130,340,830,510);world.roughen(c,box,true);
        // Ferns and stones lie against it, as outside.
        for(int i=0;i<8;i++){float x=i<4?-58+i*84+noise(i)*30:446+(i-4)*92+noise(i)*30;world.sprite(c,i%4==2?RoomWorld.STONES:RoomWorld.FERN,x,482+i%3*3,44+noise(i+8)*16,40+noise(i+8)*14,null);}
    });}
    private void end(Canvas c,float l,float r,float y,int color,int half){
        wood(c,l,y,r,y+(noise((int)l+(int)y)-.5f)*3,19,color);for(int k=0;k<3;k++){float x=l+18+noise((int)y+k*3+half)*(r-l-70);curve(c,x,y-3+k*3,x+16,y-5+k*4,x+34,y-3+k*3,0x553a1e0c,1.2f);}
        float x=half==0?l:r;box.set(x-8,y-9,x+8,y+9);p.setShader(null);p.setColor(mix(color,INK,.75f));c.drawOval(box,p);box.inset(1.6f,1.6f);p.setColor(0xffdcb37c);c.drawOval(box,p);box.inset(3.6f,4);p.setColor(0xffb08050);c.drawOval(box,p);
    }

    // ---- the furniture

    Piece thing(int thing,int turn,int letters,int medals,int keeps){
        return switch(thing){
            case HutRoom.BED->turn==0?piece(-10,-74,120,254,c->bedDown(c,true)):turn==2?piece(-10,-150,120,254,c->{c.translate(0,-DEEP);bedDown(c,false);})
                :piece(turn==3?-14:-114,-90,228,192,c->{if(turn==1)mirror(c);bedAcross(c);});
            case HutRoom.TABLE->piece(-14,-80,128,176,c->{if(turn==1)mirror(c);table(c,turn);});
            case HutRoom.SHELF->piece(-14,-160,128,256,c->{if(turn==1)mirror(c);
                if(turn==0){shelfFront(c,letters,keeps);treasures(c,keeps,18,-121,22);}
                else if(turn==2){shelfBack(c,letters);treasures(c,keeps,20,-76,20);}
                else{shelfSide(c,letters);treasures(c,keeps,20,-88,9);}});
            case HutRoom.LAMP->smooth(-40,-10,80,200,c->{for(int i=0;i<3;i++)line(c,-6+i*6,4,0,16,INK,2.6f);rope(c,4,0,0,.6f,40,0,86);lantern(c,82,108,turn==1);});
            case HutRoom.TROPHIES->piece(-30,-210,160,270,c->{if(turn==0)slungOar(c,keeps);trophies(c,turn,medals);catches(c,turn,keeps);});
            default->piece(-14,-14,228,196,c->mat(c,turn));
        };
    }
    /** The other way round, about the middle of the cell. */
    private void mirror(Canvas c){c.translate(100,0);c.scale(-1,1);lightX=-lightX;}
    /** The large chest of the map. */
    Piece chest(){return smooth(-18,-56,156,152,c->{shadow(c,0,30,104,78);world.items.draw(c,ExpansionCatalog.BIG_CHEST,58,DEEP+9,136,136);});}
    /** His lantern, as he carries it: its handle is at 0,y. Without fire its glass is grey. */
    void lantern(Canvas c,float y,float size,boolean lit){
        float x=.165f*size;c.save();c.clipRect(-.2f*size,y-.06f*size,.2f*size,y+size*.95f);
        world.items.draw(c,ExpansionCatalog.LANTERN,x,y+size*.96f,size,size);
        path.rewind();path.moveTo(-.13f*size,y+.3f*size);path.cubicTo(-.15f*size,y+.1f*size,-.07f*size,y+.03f*size,0,y+.03f*size);path.cubicTo(.07f*size,y+.03f*size,.15f*size,y+.1f*size,.13f*size,y+.3f*size);stroke(c,path,0xff2a221c,3);stroke(c,path,0xff9a9184,1.2f);
        if(!lit){
            path.rewind();path.moveTo(-.075f*size,y+.41f*size);path.quadTo(-.15f*size,y+.58f*size,-.085f*size,y+.71f*size);path.lineTo(.085f*size,y+.71f*size);path.quadTo(.15f*size,y+.58f*size,.075f*size,y+.41f*size);path.close();c.clipPath(path);
            Paint cold=new Paint();ColorMatrix grey=new ColorMatrix();grey.setSaturation(.12f);grey.postConcat(new ColorMatrix(new float[]{.62f,0,0,0,18,0,.70f,0,0,22,0,0,.74f,0,28,0,0,0,1,0}));cold.setColorFilter(new ColorMatrixColorFilter(grey));
            c.saveLayer(null,cold);world.items.draw(c,ExpansionCatalog.LANTERN,x,y+size*.96f,size,size);c.restore();
        }
        c.restore();
    }
    private void post(Canvas c,float x,float y,float high,float wide){wood(c,x,y,x+(noise((int)(x+y))-.5f)*2,y-high,wide,0xffb67c44);}

    /** Along the depth: the head at the back, or toward us. */
    private void bedDown(Canvas c,boolean away){
        shadow(c,0,20,102,166);
        for(int i=0;i<2;i++)post(c,10+i*80,16,away?74:46,11);
        if(away)for(int i=0;i<3;i++)wood(c,8,-14-i*15,92,-15-i*15,12,mix(0xffa5713e,0xffc8955a,noise(i)*.8f));else wood(c,8,-22,92,-22,11,0xffa5713e);
        // The mattress of grass, with its front below.
        path.rewind();path.moveTo(12,-22);path.lineTo(88,-22);path.lineTo(90,122);path.lineTo(90,146);path.lineTo(10,146);path.lineTo(10,122);path.close();edge=path;form(c,0xffdcc080,6,1.4f);
        for(int i=0;i<26;i++){float x=12+noise(i)*70,y=away?-18+noise(i+9)*40:80+noise(i+9)*40;line(c,x,y,x+5+noise(i+4)*8,y+(noise(i+2)-.5f)*8,0x88907030,1.2f);}
        float p0=away?-16:88;
        shape(18,p0+4,28,p0-3,50,p0-5,72,p0-3,83,p0+4,85,p0+18,76,p0+28,50,p0+30,24,p0+28,15,p0+18);form(c,0xfff2e6cc,7,1.4f);curve(c,30,p0+4,40,p0+12,34,p0+22,0x88a08860,1.8f);curve(c,70,p0+2,64,p0+12,70,p0+24,0x88a08860,1.8f);
        float top=away?26:-24,low=away?122:74;
        path.rewind();path.moveTo(6,top);path.quadTo(50,top-5,94,top);path.lineTo(96,low);
        if(away){path.lineTo(95,150);path.cubicTo(76,158,62,148,48,154);path.cubicTo(34,159,20,149,5,152);}else path.quadTo(50,low+6,4,low);
        path.lineTo(4,low);path.close();Path blanket=new Path(path);edge=path;form(c,0xffb8402c,9,1.5f);c.save();c.clipPath(blanket);
        for(int i=0;i<5;i++){float y=top+18+i*22;int color=i%2==0?0xffedd5a0:0xffe0a03c;path.rewind();path.moveTo(0,y);path.quadTo(50,y-4,100,y);stroke(c,path,color,7);path.offset(0,6.6f);stroke(c,path,0xff5a1e18,2.2f);path.offset(0,-13.2f);stroke(c,path,0xff5a1e18,2.2f);}
        soft(5);curve(c,28,top,24,(top+low)/2,30,low,0x44300c08,7);curve(c,70,top,76,(top+low)/2,70,low,0x44300c08,7);if(away)curve(c,0,low+4,50,low+1,100,low+4,0x66300c08,6);soft(0);c.restore();
        // Its light side, turned back by the pillow.
        float f=away?top:low;path.rewind();path.moveTo(5,f-8);path.quadTo(50,f-13,95,f-8);path.lineTo(95,f+8);path.quadTo(50,f+4,5,f+8);path.close();edge=path;form(c,0xfff0dcb0,4,1.3f);
        for(int i=0;i<2;i++)post(c,8+i*84,160,away?50:70,12);
        if(!away)for(int i=0;i<3;i++)wood(c,6,148-i*14,94,147-i*14,12,mix(0xffa5713e,0xffc8955a,noise(i+5)*.8f));else wood(c,8,152,92,152,9,0xffb67c44);
        for(int i=0;i<2;i++)lash(c,8+i*84,away?150:128,8,false);
    }
    /** Along the wall, with its head to the left. */
    private void bedAcross(Canvas c){
        shadow(c,2,24,198,82);
        post(c,192,26,50,11);
        path.rewind();path.moveTo(2,-58);path.quadTo(8,-66,16,-62);path.lineTo(16,20);path.lineTo(2,66);path.close();edge=path;form(c,0xffa5713e,4,1.3f);for(int i=1;i<4;i++)line(c,3,-58+i*30,15,-62+i*24,0x88482410,1.8f);
        path.rewind();path.moveTo(14,-22);path.lineTo(188,-22);path.lineTo(192,36);path.lineTo(192,60);path.lineTo(10,60);path.lineTo(10,36);path.close();edge=path;form(c,0xffdcc080,6,1.4f);
        for(int i=0;i<22;i++)line(c,12+i*8,42+i%3*4,15+i*8,57,0x88906a30,1.3f);
        shape(17,-6,22,-18,38,-22,56,-18,62,-2,58,20,46,28,26,27,16,14);form(c,0xfff2e6cc,7,1.4f);curve(c,28,-14,36,0,28,18,0x88a08860,1.8f);curve(c,54,-12,46,2,53,18,0x88a08860,1.8f);
        path.rewind();path.moveTo(74,-26);path.quadTo(130,-30,192,-26);path.lineTo(196,36);path.cubicTo(197,52,195,62,193,70);path.cubicTo(170,64,150,74,128,69);path.cubicTo(108,65,90,74,70,69);path.cubicTo(73,56,70,46,72,34);path.close();
        Path blanket=new Path(path);edge=path;form(c,0xffb8402c,9,1.5f);c.save();c.clipPath(blanket);
        for(int i=0;i<4;i++){float x=94+i*28;int color=i%2==0?0xffedd5a0:0xffe0a03c;path.rewind();path.moveTo(x,-30);path.lineTo(x+1,36);path.lineTo(x,76);stroke(c,path,color,7);path.offset(6.6f,0);stroke(c,path,0xff5a1e18,2.2f);path.offset(-13.2f,0);stroke(c,path,0xff5a1e18,2.2f);}
        soft(4);curve(c,60,40,130,36,200,40,0x55300c08,8);curve(c,60,31,130,27,200,31,0x44fff0c0,5);soft(0);c.restore();
        path.rewind();path.moveTo(70,-25);path.lineTo(86,-28);path.lineTo(84,35);path.lineTo(83,69);path.lineTo(68,70);path.quadTo(70,54,68,36);path.close();edge=path;form(c,0xfff0dcb0,4,1.3f);
        wood(c,8,62,68,62,9,0xffb67c44);post(c,6,78,96,12);post(c,194,78,58,12);lash(c,6,62,8,false);lash(c,194,62,8,false);
    }
    private void stool(Canvas c,float x,float y){
        shadow(c,x-18,y-8,x+20,y+10);for(int i=-1;i<2;i++)wood(c,x+i*10,y-18,x+i*13,y+(i==0?6:3),6,0xff8a5a30);
        path.rewind();path.addOval(x-19,y-33,x+19,y-13,Path.Direction.CW);edge=path;form(c,0xffc89456,3,1.4f);for(int i=0;i<2;i++){path.rewind();path.addOval(x-12+i*6,y-29+i*3,x+12-i*6,y-17-i*3,Path.Direction.CW);stroke(c,path,0x88643c1c,1.1f);}
    }
    private void table(Canvas c,int turn){
        boolean aside=(turn&1)==1;float l=aside?-2:2,r=aside?68:98,t=aside?6:turn==0?4:26,b=aside?74:turn==0?48:72,z=50;
        shadow(c,l,t+16,r+4,b+8);
        if(turn==2)stool(c,50,14);if(aside)stool(c,84,50);
        for(int i=0;i<2;i++)wood(c,l+10+i*(r-l-20),t+4,l+10+i*(r-l-20),t+4-z,8,0xff6e4422);
        for(int i=0;i<2;i++)wood(c,l+8+i*(r-l-16),b,l+9+i*(r-l-18),b-z+6,11,0xffa06a38);wood(c,l+8,b-14,r-8,b-15,7,0xff8a5a30);
        int n=aside?5:3;for(int i=0;i<n;i++){float h=(b-t)/n;plank(c,l-3,t-z+i*h,r+3,t-z+(i+1)*h-.8f,mix(0xffc48a4c,0xffdcae70,noise(i+2)*.8f),i*9+40);}
        path.rewind();path.addRect(l-3,b-z,r+3,b-z+8,Path.Direction.CW);edge=path;form(c,0xff9a6636,2.4f,1.3f);for(int i=0;i<2;i++)lash(c,l+9+i*(r-l-18),b-z+6,7,false);
        float y=t-z+(b-t)*(aside?.36f:.62f);
        c.save();c.translate(aside?l+32:l+30,y);c.scale(.62f,.62f);bold=1.3f;shadow(c,-30,-6,36,6);bowl(c);c.restore();
        c.save();if(aside){c.translate(l+36,b-z-10);}else c.translate(l+72,y);c.scale(.62f,.7f);journal(c);bold=1;c.restore();
        if(turn==0)stool(c,58,70);
    }
    /** Jars, letters and what he found, on a board that is 88 wide. */
    private void goods(Canvas c,int row,float y,int letters){
        if(row==0){thing(c,22,y,.62f,0);thing(c,50,y,.5f,1);thing(c,78,y,.62f,2);}
        else if(row==1){
            for(int i=0;i<letters;i++){int low=letters>6?6:letters;boolean on=i>=low;c.save();c.translate(on?22+(i-low)*13.4f:15+i*13.4f,on?y-17.6f:y-6.6f);c.scale(.68f,.68f);scroll(c,0,0);p.setShader(null);p.setColor(0xffc22a22);c.drawCircle(0,0,2.4f,p);c.restore();}
            if(letters<5){c.save();c.translate(78,y-4);c.scale(.8f,.8f);conch(c);c.restore();}
        }else{for(int i=0;i<4;i++)book(c,10+i*11,y,28+i*7%3*4,i+row);thing(c,76,y,.55f,3);}
    }
    private void shelfFront(Canvas c,int letters,int keeps){
        shadow(c,0,14,102,46);
        path.rewind();path.addRect(8,-116,92,32,Path.Direction.CW);p.setShader(null);p.setColor(0xff4a2c16);c.drawPath(path,p);
        for(int i=0;i<6;i++)line(c,8+i*14,-116,8+i*14,32,0x66201008,1.6f);
        for(int row=0;row<3;row++){
            float y=-74+row*42+(row==2?18:0);if(row==2)y=26;
            soft(3);p.setColor(0x77140a06);c.drawRect(8,y-34,92,y-26,p);soft(0);goods(c,row,y,letters);
            path.rewind();path.moveTo(4,y);path.lineTo(96,y-(row==1?1:0));path.lineTo(96,y+7);path.lineTo(4,y+8);path.close();edge=path;form(c,0xffc8955a,2,1.3f);
        }
        path.rewind();path.moveTo(8,-132);path.lineTo(92,-132);path.lineTo(98,-112);path.lineTo(2,-112);path.close();edge=path;form(c,0xffc48a4c,3,1.4f);
        // The shell and the flask make room for what he brings home.
        if((keeps&(Keepsakes.CHEST|Keepsakes.LENS))==0){c.save();c.translate(30,-118);c.scale(.8f,.8f);conch(c);c.restore();}
        if((keeps&(Keepsakes.CRYSTAL|Keepsakes.SHELL))==0){c.save();c.translate(70,-117);c.scale(.42f,.42f);bold=1.5f;glass(c,1.6f,true);bold=1;c.restore();}
        for(int i=0;i<2;i++){post(c,6+i*88,40,154,10);lash(c,6+i*88,-106,7,false);lash(c,6+i*88,-30,7,false);}
    }
    /** From behind: only what stands on its top shows over it. */
    private void shelfBack(Canvas c,int letters){
        shadow(c,0,50,102,82);
        path.rewind();path.moveTo(8,-92);path.lineTo(92,-92);path.lineTo(96,-64);path.lineTo(4,-64);path.close();edge=path;form(c,0xffc48a4c,3,1.4f);
        c.save();c.translate(0,-74);goods(c,0,0,letters);c.restore();
        for(int i=0;i<5;i++){float x=6+i*18;path.rewind();path.moveTo(x,-66+noise(i)*3);path.lineTo(x+17,-66+noise(i+1)*3);path.lineTo(x+17,72);path.lineTo(x,72);path.close();edge=path;form(c,mix(0xff9a6636,0xffb98650,noise(i+6)*.9f),2.6f,1.2f);curve(c,x+6,-50,x+9,0,x+5,60,0x553a1e0c,1.2f);}
        wood(c,4,-44,96,-45,10,0xffb67c44);wood(c,4,46,96,45,10,0xffb67c44);wood(c,8,40,92,-38,8,0xffa5713e);for(int i=0;i<4;i++)lash(c,8+i%2*84,i<2?-44:46,8,false);
    }
    /** Its back to the left wall: one sees its end and its top, and past the edge what stands in it. */
    private void shelfSide(Canvas c,int letters){
        shadow(c,0,10,62,82);
        // The open side runs back from us: 0 is the near end, 1 the far one.
        path.rewind();path.moveTo(38,74);path.lineTo(38,-54);path.lineTo(54,-114);path.lineTo(54,14);path.close();p.setShader(null);p.setColor(0xff3a2010);c.drawPath(path,p);stroke(c,path,INK,2.4f);
        for(int row=0;row<3;row++){
            float y=row==0?-14:row==1?28:68;
            for(int i=2;i>=0;i--){float t=.14f+i*.36f,x=44+16*t,h=y-60*t;if(row==0)thing(c,x+3,h,.52f,(i+2)%4);else if(row==1){if(i*2<letters){c.save();c.translate(x+4,h-7);c.scale(.72f,.72f);scroll(c,0,0);c.restore();}}else book(c,x-3,h,25-i*2,i);}
            line(c,40,y,55,y-59,INK,6);line(c,40,y,55,y-59,0xffc8955a,3.8f);
        }
        path.rewind();path.moveTo(3,-54);path.lineTo(41,-54);path.lineTo(57,-116);path.lineTo(15,-116);path.close();edge=path;form(c,0xffc48a4c,3,1.4f);
        thing(c,36,-88,.6f,0);thing(c,24,-60,.6f,1);
        for(int i=0;i<2;i++){float x=4+i*18;path.rewind();path.addRect(x,-54,x+18,72,Path.Direction.CW);edge=path;form(c,i==0?0xff9a6636:0xffaa7440,2.6f,1.3f);curve(c,x+7,-40,x+11,10,x+6,62,0x553a1e0c,1.2f);}
        wood(c,5,-40,39,-41,8,0xffb67c44);wood(c,5,54,39,53,8,0xffb67c44);
        post(c,4,76,136,9);post(c,40,76,136,9);lash(c,4,-40,7,false);lash(c,40,-40,7,false);lash(c,4,53,7,false);lash(c,40,53,7,false);
    }
    private void trophies(Canvas c,int turn,int medals){
        if(turn==0){
            soft(5);p.setShader(null);p.setColor(0x55140a06);box.set(2,-172,100,-52);c.drawOval(box,p);soft(0);
            c.save();c.translate(50,-104);c.scale(.62f,.62f);bold=1.3f;jaw(c,true);c.restore();c.save();c.translate(50,-154);c.scale(.94f,.94f);horns(c);bold=1;c.restore();
            medals(c,50,-66,medals,10);
        }else if(turn==2){
            // On the low wall before us we see it from behind, over the logs.
            c.save();c.translate(50,46);c.scale(.8f,.8f);horns(c);for(int i=0;i<3;i++)line(c,-14+i*4,-8+i*7,14-i*4,-9+i*7,0x99482410,2);c.restore();medals(c,50,58,medals,10);
        }else{
            // On a side wall they are seen from the side: the skull looks into the room.
            int side=turn==1?1:-1;c.save();c.translate(turn==1?WIDE:0,DEEP/2);c.skew(-side*LEAN/WALL,0);
            soft(5);p.setShader(null);p.setColor(0x66140a06);box.set(-20,-122,18,-22);c.drawOval(box,p);soft(0);
            c.save();c.translate(-side*3,-52);c.scale(.46f,.60f);bold=1.6f;jaw(c,false);bold=1;c.restore();
            c.save();c.scale(-side,1);buck(c);c.restore();
            medals(c,-side*8,-18,medals,3);c.restore();
        }
    }
    /** The skull of the old buck from the side, looking to the right from its board on the wall at 0. */
    private void buck(Canvas c){
        tube(8,-104,9,16,-124,8,2,-130,6.4f,-6,-116,4,-1,-108,1.6f);form(c,0xffa08a68,2.4f,1.3f);
        path.rewind();path.moveTo(-5,-112);path.lineTo(6,-114);path.lineTo(6,-78);path.lineTo(-5,-74);path.close();edge=path;form(c,0xff8a5630,3,1.4f);
        shape(4,-108,16,-110,24,-100,38,-88,40,-81,33,-78,20,-82,6,-88);form(c,0xfff0e4c8,3,1.4f);
        p.setShader(null);p.setColor(0xff4a3020);c.drawCircle(19,-98,2.7f,p);line(c,34,-84,37,-82,0xff6a4a30,1.8f);line(c,22,-85,33,-81,0x886a4a30,1.3f);
        tube(12,-106,10,24,-130,9,10,-140,7,-2,-126,4.4f,4,-114,1.6f);Path horn=new Path(path);form(c,0xffcbb591,3,1.4f);
        c.save();c.clipPath(horn);for(int i=0;i<8;i++){double a=Math.toRadians(20-i*32);float x=11+13*(float)Math.cos(a),y=-124+14*(float)Math.sin(a);line(c,11,-124,x+(x-11)*.4f,y+(y+124)*.4f,0x88604428,1.5f);}c.restore();
    }
    /** The finds that stand on top of the shelf, side by side from x, y. */
    private void treasures(Canvas c,int keeps,float x,float y,float apart){
        soft(2.4f);p.setShader(null);p.setColor(0x66140a06);
        for(int i=0;i<4;i++)if((keeps>>i&1)!=0){box.set(x+i*apart-9,y-3,x+i*apart+12,y+3);c.drawOval(box,p);}
        soft(0);
        if((keeps&Keepsakes.CHEST)!=0){
            // The lid stands open behind the gold.
            path.rewind();path.moveTo(x-9,y-12);path.lineTo(x-8,y-20);path.quadTo(x,y-25,x+8,y-20);path.lineTo(x+9,y-12);path.close();edge=path;form(c,0xff7a4826,2,1.2f);
            for(int i=0;i<7;i++){float gx=x-6+i*2,gy=y-12.5f-(i%2)*2.4f;p.setShader(null);p.setColor(0xff8a5a10);c.drawCircle(gx,gy,2.9f,p);p.setColor(0xfff2c23c);c.drawCircle(gx-.3f,gy-.4f,2.2f,p);p.setColor(0xfffff2b0);c.drawCircle(gx-.9f,gy-1.1f,.8f,p);}
            path.rewind();path.moveTo(x-10,y-12);path.lineTo(x+10,y-12);path.lineTo(x+9,y);path.lineTo(x-9,y);path.close();edge=path;form(c,0xffa0622e,2.4f,1.3f);
            for(int i=-1;i<2;i+=2){line(c,x+i*6,y-12,x+i*5.6f,y,INK,3.2f);line(c,x+i*6,y-11.4f,x+i*5.6f,y-.6f,0xffd9b04a,1.9f);}
            box.set(x-2.2f,y-10.5f,x+2.2f,y-5.4f);p.setShader(null);p.setColor(INK);c.drawRect(box,p);box.inset(.8f,.8f);p.setColor(0xfff0cc68);c.drawRect(box,p);
        }
        x+=apart;
        if((keeps&Keepsakes.LENS)!=0){
            path.rewind();path.moveTo(x-6,y);path.lineTo(x+6,y);path.quadTo(x+1.6f,y-2,x+1.4f,y-6);path.lineTo(x-1.4f,y-6);path.quadTo(x-1.6f,y-2,x-6,y);path.close();edge=path;form(c,0xffc8983c,1.6f,1.1f);
            path.rewind();path.addCircle(x,y-14,9.4f,Path.Direction.CW);edge=path;form(c,0xffd9a83e,2,1.3f);
            shader(new RadialGradient(x-2.4f,y-17,9,new int[]{0xfff4ffff,0xff9adcec,0xff3a88a8},null,Shader.TileMode.CLAMP));c.drawCircle(x,y-14,6.8f,p);p.setShader(null);
            // The rings that were ground into it.
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f);p.setColor(0x66ffffff);c.drawCircle(x,y-14,4.8f,p);c.drawCircle(x,y-14,2.8f,p);p.setStyle(Paint.Style.FILL);
        }
        x+=apart;
        if((keeps&Keepsakes.CRYSTAL)!=0)for(int i:new int[]{0,2,1}){
            float tall=i==1?23:i==0?14:11,wide=i==1?4.2f:3.4f;
            c.save();c.translate(x+(i-1)*5.4f,y);c.rotate((i-1)*15);
            path.rewind();path.moveTo(-wide,1);path.lineTo(-wide,-tall*.68f);path.lineTo(-wide*.1f,-tall);path.lineTo(wide,-tall*.70f);path.lineTo(wide,1);path.close();edge=path;form(c,i==1?0xffb79af2:0xff9478dc,1.8f,1.2f);
            // One face takes the light, the next one lies in the shade.
            path.rewind();path.moveTo(-wide*.75f,0);path.lineTo(-wide*.75f,-tall*.66f);path.lineTo(-wide*.1f,-tall*.94f);path.lineTo(-wide*.1f,0);path.close();p.setShader(null);p.setColor(0x88f4ecff);c.drawPath(path,p);
            c.restore();
        }
        x+=apart;
        if((keeps&Keepsakes.SHELL)!=0){
            path.rewind();path.moveTo(x-12,y);path.cubicTo(x-11,y-16,x+11,y-16,x+12,y);path.quadTo(x,y+3,x-12,y);path.close();edge=path;Path dome=new Path(path);form(c,0xff7a8c42,2.6f,1.4f);
            c.save();c.clipPath(dome);
            for(int i=-1;i<2;i++){path.rewind();path.moveTo(x+i*8-3.6f,y-6);path.lineTo(x+i*7-2,y-10.4f);path.lineTo(x+i*7+2,y-10.4f);path.lineTo(x+i*8+3.6f,y-6);path.lineTo(x+i*8+2,y-2.4f);path.lineTo(x+i*8-2,y-2.4f);path.close();p.setShader(null);p.setColor(0x66d8d880);c.drawPath(path,p);stroke(c,path,0xaa3c4a1e,1.1f);}
            c.restore();line(c,x-11,y-.6f,x+11,y-.6f,0xffc8b87a,2);
        }
    }
    /** The oar of the canoe, slung behind the trophies: its blade and its grip show. */
    private void slungOar(Canvas c,int keeps){
        if((keeps&Keepsakes.OAR)==0)return;
        c.save();c.translate(50,-116);c.rotate(-47);
        soft(3);line(c,-74,5,70,5,0x66140a06,7);soft(0);
        wood(c,-78,0,56,0,6,0xffc08c50);
        path.rewind();path.moveTo(46,-2.6f);path.cubicTo(56,-11,76,-11,86,-5);path.quadTo(89,0,86,5);path.cubicTo(76,11,56,11,46,2.6f);path.close();edge=path;form(c,0xffcf9e62,3,1.5f);
        line(c,50,0,80,0,0x885a3416,1.3f);line(c,66,-7.4f,78,-6.6f,0x66fff0c0,1.6f);
        c.restore();
    }
    /** The catches that hang by the board of trophies. */
    private void catches(Canvas c,int turn,int keeps){
        if(turn==2)return;
        c.save();
        if(turn!=0){c.translate(turn==1?WIDE:0,DEEP/2);c.skew(-(turn==1?1:-1)*LEAN/WALL,0);c.translate(-50,26);}
        if((keeps&Keepsakes.FISH)!=0){
            // Dried whole, on two cords from a stick.
            soft(3);p.setShader(null);p.setColor(0x55140a06);box.set(16,-26,86,-2);c.drawOval(box,p);soft(0);
            for(int i=0;i<2;i++){float at=34+i*28;line(c,at,-42,at,-20,0xff3c2412,2.6f);line(c,at,-42,at,-20,0xffc8a060,1.4f);}
            wood(c,20,-42,80,-43,4.4f,0xffa87440);
            path.rewind();path.moveTo(66,-18);path.quadTo(76,-22,86,-32);path.quadTo(81,-18,86,-5);path.quadTo(76,-14,66,-15);path.close();edge=path;form(c,0xff6e7f78,2,1.3f);
            path.rewind();path.moveTo(38,-27);path.quadTo(46,-37,60,-24);path.close();edge=path;form(c,0xff66766e,1.6f,1.1f);
            path.rewind();path.moveTo(14,-15);path.cubicTo(24,-33,54,-31,71,-17);path.cubicTo(54,-3,26,-2,14,-15);path.close();edge=path;Path body=new Path(path);form(c,0xff9fb0a2,4,1.6f);
            c.save();c.clipPath(body);
            shader(new LinearGradient(0,-30,0,-3,new int[]{0xcc3f5a62,0x223f5a62,0x99f0dcb0},null,Shader.TileMode.CLAMP));c.drawRect(12,-34,74,0,p);p.setShader(null);
            for(int row=0;row<3;row++)for(int i=0;i<7;i++){float sx=32+i*5.4f+row%2*2.7f,sy=-21+row*4.6f;curve(c,sx,sy-2,sx+2.6f,sy,sx,sy+2,0x66324a4a,1);}
            curve(c,28,-27,32,-16,28,-6,0xaa324038,1.6f);c.restore();
            p.setShader(null);p.setColor(INK);c.drawCircle(21.6f,-17.4f,2.5f,p);p.setColor(0xfff4e8c0);c.drawCircle(21,-18,.9f,p);
            for(int i=0;i<2;i++){float at=34+i*28;line(c,at-1,-28,at+1,-5,0xff3c2412,3);line(c,at-1,-28,at+1,-5,0xffd0aa68,1.7f);}
        }
        if(turn==0&&(keeps&Keepsakes.FEATHER)!=0){
            c.save();c.translate(96,-88);c.rotate(9);
            path.rewind();path.moveTo(0,-4);path.cubicTo(-9,-24,-8,-48,1,-68);path.cubicTo(9,-48,8,-22,0,-4);path.close();edge=path;Path vane=new Path(path);form(c,0xffd2382a,3,1.4f);
            c.save();c.clipPath(vane);
            for(int i=0;i<9;i++){float at=-10-i*6.4f;line(c,0,at,-8,at-7,0x66701410,1);line(c,0,at,8,at-7,0x66ffb070,1);}
            p.setShader(null);p.setColor(0x99f0b83a);c.drawRect(-10,-24,10,-17,p);c.restore();
            line(c,0,4,1,-64,0xfff6ecd0,1.6f);c.restore();
        }
        c.restore();
    }
    /** The medals he has earned, on a cord. */
    private void medals(Canvas c,float x,float y,int count,int across){
        if(count<=0)return;
        for(int i=0;i<count;i++){int row=i/across;if(row>2)return;int in=Math.min(across,count-row*across);float at=x+(i%across-(in-1)/2f)*(across==10?9.4f:7.6f),h=y+row*13+Math.abs(i%across-(in-1)/2f)*-.7f;
            line(c,at,h-6,at,h,0xffb8301c,2.6f);p.setShader(null);p.setColor(INK);c.drawCircle(at,h+3,4.7f,p);p.setColor(0xffd79a3c);c.drawCircle(at,h+3,3.8f,p);p.setColor(0xfffff0b4);c.drawCircle(at-1,h+2,1.6f,p);}
    }
    /** The mat of reed over two by two cells; each quarter turn lays its bands another way. */
    private void mat(Canvas c,int turn){
        c.translate(100,82);boolean along=(turn&1)==1;c.scale(1,.82f);c.rotate(turn*90);
        float w=along?82:88,h=along?88:82;w=86;h=86;
        soft(5);p.setShader(null);p.setColor(0x88140a06);c.drawRect(-w+1,-h+3,w+5,h+6,p);soft(0);
        for(int side=-1;side<2;side+=2)for(int i=0;i<29;i++){float y=-h+3+i*(h*2-6)/28;line(c,side*w,y,side*(w+9),y+noise(i)*3-1.5f,0xff8a6430,4);line(c,side*w,y,side*(w+8),y+noise(i)*3-1.5f,0xffe0c078,2.4f);}
        path.rewind();path.moveTo(-w,-h);path.lineTo(w,-h+1.5f);path.lineTo(w-1,h);path.lineTo(-w+1,h-1);path.close();Path all=new Path(path);edge=path;form(c,0xffd9b870,6,1.5f);c.save();c.clipPath(all);
        // Woven: short strokes, every second row beside the gaps of the one before.
        for(int row=0;row<34;row++)for(int k=-1;k<16;k++){float y=-h+row*5.1f+2.5f,x=-w+k*11.4f+row%2*5.7f;line(c,x,y,x+8,y,mix(0xffc09a50,0xfff0d898,noise(row*17+k)),3.6f);}
        for(float x:new float[]{-68,-52,52,68}){line(c,x,-h,x,h,0xcca8402a,8);line(c,x,-h,x,h,0x66ffb080,1.4f);}
        line(c,-60,-h,-60,h,0xcc3f6f82,3);line(c,60,-h,60,h,0xcc3f6f82,3);
        for(int i=0;i<3;i++){float y=(i-1)*48;for(int coat=0;coat<3;coat++){float s=22-coat*7;path.rewind();path.moveTo(0,y-s);path.lineTo(s,y);path.lineTo(0,y+s);path.lineTo(-s,y);path.close();p.setShader(null);p.setColor(coat==0?0xcca8402a:coat==1?0xddf0d898:0xcc3f6f82);c.drawPath(path,p);}}
        for(int row=0;row<34;row++)line(c,-w,-h+row*5.1f,w,-h+row*5.1f,0x44604018,1);
        c.restore();
        // One corner has curled up.
        path.rewind();path.moveTo(w-20,h);path.quadTo(w-12,h-14,w,h-18);path.lineTo(w-15,h-15);path.close();edge=path;form(c,0xffb8904c,2,1.2f);
    }
    Piece friday(boolean blink,boolean left){return piece(-40,-110,100,130,c->{
        shade(c,4,0,26,8);man(c,FRIDAY,SQUATTING,SMILE+(blink?BLINK:0),LOOSE+LOOSE*16,true,0,0,.777f,left);
    });}

    // ---- what the window shows

    /** The hour and the weather make the sky; the picture is brightened for the light that is laid over the room. */
    void view(Bitmap into,float at,int weather){
        Canvas c=new Canvas(into);into.eraseColor(0);c.scale(into.getWidth()/VIEW_W,into.getHeight()/VIEW_H);plain();
        boolean grey=weather==WeatherSystem.RAIN||weather==WeatherSystem.STORM||weather==WeatherSystem.FOG;float night=Exposure.darkness(at),gold=gold(at)*(grey?.2f:1);
        int high=mix(mix(grey?0xff7c8e9a:0xff56b0e2,0xff6a62a8,gold),0xff33508e,night),low=mix(mix(grey?0xffb4c0c4:0xffd6f0ee,0xffffc070,gold),0xff6a86c0,night);
        shader(new LinearGradient(0,0,0,48,high,low,Shader.TileMode.CLAMP));c.drawRect(0,0,VIEW_W,50,p);p.setShader(null);
        if(night>.4f&&!grey){for(int i=0;i<16;i++){p.setColor(0xffffffff);c.drawCircle(noise(i)*VIEW_W,noise(i+20)*34,.5f+noise(i+5)*.6f,p);}glow(c,20,14,16,0xaae0ecff);p.setColor(0xfffbf8e8);c.drawCircle(20,14,5.4f,p);}
        else if(!grey){float x=8+54*Math.max(0,Math.min(1,(at-6)/12.5f)),y=36-26*(float)Math.sin(Math.max(0,Math.min(1,(at-5.5f)/13.5f))*Math.PI);glow(c,x,y,22,0xccfff0b8);p.setColor(0xfffffbe0);c.drawCircle(x,y,5,p);soft(2);p.setColor(mix(0xddffffff,0xddffb890,gold));box.set(38,15,62,20);c.drawOval(box,p);box.set(44,11,58,18);c.drawOval(box,p);soft(0);}
        else{soft(3);for(int i=0;i<5;i++){p.setColor(mix(0xaa5a6a76,0xaa1c2a4a,night));box.set(-10+i*17,4+i%2*7,16+i*17,15+i%2*8);c.drawOval(box,p);}soft(0);}
        shader(new LinearGradient(0,47,0,66,mix(mix(grey?0xff70909a:0xff36a6cc,0xffd88a78,gold),0xff3a5a96,night),mix(mix(grey?0xff8aa8a8:0xff86dcd4,0xffb0809a,gold),0xff4a6aa8,night),Shader.TileMode.CLAMP));c.drawRect(0,47,VIEW_W,66,p);p.setShader(null);
        for(int i=0;i<10;i++){float y=49+i*1.6f,x=noise(i)*VIEW_W;line(c,x-3-i*.4f,y,x+3+i*.4f,y,0x88ffffff,.7f);}
        path.rewind();path.moveTo(0,64);path.quadTo(36,60,VIEW_W,65);path.lineTo(VIEW_W,VIEW_H);path.lineTo(0,VIEW_H);path.close();p.setColor(mix(mix(grey?0xffc8b88e:0xfff2d898,0xffe8a878,gold),0xff6a7eb0,night));c.drawPath(path,p);
        ColorFilter hour=new LightingColorFilter(mix(mix(grey?0xffb8c4c0:0xffffffff,0xffe0a090,gold),0xff6a80b0,night),0);world.sprite(c,RoomWorld.PALM,52,73,46,56,hour);world.sprite(c,RoomWorld.FERN,12,75,20,17,hour);
        // A stick in the middle keeps the goats out.
        line(c,VIEW_W/2,0,VIEW_W/2,VIEW_H,INK,5.6f);line(c,VIEW_W/2,0,VIEW_W/2,VIEW_H,0xffb07840,3.8f);line(c,VIEW_W/2-.8f,0,VIEW_W/2-.8f,VIEW_H,0x88ffdca0,1);
        shader(new LinearGradient(0,0,0,9,0x77140a06,0x00140a06,Shader.TileMode.CLAMP));c.drawRect(0,0,VIEW_W,9,p);p.setShader(null);
    }
    /** How golden the light is: morning and evening. */
    static float gold(float hour){
        float evening=1-Math.abs(hour-18.2f)/2.2f,morning=(1-Math.abs(hour-6)/1.6f)*.8f;return Math.max(0,Math.min(1,Math.max(evening,morning)*1.3f));
    }
}
