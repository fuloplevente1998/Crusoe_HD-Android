package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.Arrays;

/**
 * The living sea, Friday's canoe and the furnished hut in 2D. See native/planning/LIVING_SEA.md.
 * With the brushes of FridayArt: every picture is painted once, when it is first needed, and then only drawn.
 */
class SeaArt extends FridayArt {
    /** Scenes. */
    static final int BOTTLE=0, TURTLE=1, PADDLE=2, WRECK=3, REPAIR=4, OUTING=5, ROOM=6, TENT=7;
    /** Places and icons. */
    static final int SHE=8,NEST=9,LETTER=10,BROKEN=11,CANOE=12,HOME=13,SUN=14;
    /** Bits of the furniture. */
    static final int BED=1,TABLE=2,SHELF=4,LANTERN=8,TROPHY=16,RUG=32;
    static final int ROPE=0xffd8b46c,SAND=0xfff3d78c,MEDAL=208;

    private final Bitmap[] turtles=new Bitmap[24],hatchlings=new Bitmap[16],nests=new Bitmap[2],canoes=new Bitmap[16],
        sea=new Bitmap[7],mates=new Bitmap[2],icons=new Bitmap[13],medals=new Bitmap[8],shown=new Bitmap[2];
    private Bitmap bottle,paddle,sparkle,home,halo;
    private int homeIs=-1;
    private final int[] shownIs={-1,-1};

    // ---- on the map, drawn every frame: nothing is made here once the pictures are there

    /** kind, a, b as in Homestead.places, 8 to 13; x is the middle of the tile, y its lower edge. */
    @Override void place(Canvas c,int kind,int a,int b,float x,float y,float clock){
        switch(kind){
            case SHE->turtle(c,a&7,x,y,clock);
            case NEST->nest(c,a==1,b&7,x,y,clock);
            case LETTER->{
                if(bottle==null){bottle=blank(256,208);Canvas on=on(bottle,-32,-44);floatingBottle(on);bottle=half(bottle);}
                put(c,bottle,x-32,y-46,64,52,255);
                // The glass flashes now and then.
                float t=clock%3.1f;if(t<.7f)glint(c,x+6,y-31,15*(float)Math.sin(t/.7f*Math.PI),t*50);
            }
            case BROKEN->{
                if(paddle==null){paddle=blank(320,192);Canvas on=on(paddle,-40,-40);paddlePieces(on);paddle=half(paddle);}
                put(c,paddle,x-40,y-42,80,48,255);
            }
            case CANOE->{
                int way=b&7,cell=way+(a==1?8:0);
                if(canoes[cell]==null){canoes[cell]=blank(560,560);Canvas on=on(canoes[cell],-70,-70);beached(on,way*45,a!=1);canoes[cell]=half(canoes[cell]);}
                put(c,canoes[cell],x-70,y-24-70,140,140,255);
            }
            case HOME->home(c,a&63,x,y,clock);
            default->{}
        }
    }
    private void turtle(Canvas c,int way,float x,float y,float clock){
        // Three strokes of the flippers, then she rests.
        float turn=clock%7,beat=turn%1.4f;int pose=turn>4.2f||beat>=1.05f||beat>=.35f&&beat<.7f?1:beat<.35f?0:2;
        int cell=way*3+pose;
        if(turtles[cell]==null){
            turtles[cell]=blank(352,352);Canvas on=on(turtles[cell],-44,-44);
            shade(on,0,2,24,13);on.scale(.98f,.98f);turtle(on,way*45,.68f,pose-1,false);turtles[cell]=half(turtles[cell]);
        }
        put(c,turtles[cell],x-44,y-22-44,88,88,255);
    }
    private void nest(Canvas c,boolean open,int way,float x,float y,float clock){
        int cell=open?1:0;
        if(nests[cell]==null){nests[cell]=blank(288,192);Canvas on=on(nests[cell],-36,-40);mound(on,open);nests[cell]=half(nests[cell]);}
        put(c,nests[cell],x-36,y-42,72,48,255);
        if(!open)return;
        float dx=ACROSS[way],dy=DOWN[way];
        for(int i=0;i<7;i++){
            float t=clock*.055f+i/7f+(i%3)*.03f;t-=(float)Math.floor(t);
            int cellOf=way*2+((int)(clock*5+i*1.7f)&1);
            if(hatchlings[cellOf]==null){hatchlings[cellOf]=blank(112,112);Canvas on=on(hatchlings[cellOf],-14,-14);on.scale(.27f,.27f);turtle(on,way*45,.68f,(cellOf&1)*2-1,true);hatchlings[cellOf]=half(hatchlings[cellOf]);}
            float far=3+t*62,side=(i*5%7-3)*(2+t*6)+(float)Math.sin(t*9+i)*2;
            float px=x+dx*far-dy*side,py=y-18+(dy*far+dx*side)*.8f;
            put(c,hatchlings[cellOf],px-14,py-14,28,28,(int)(255*Math.min(1,Math.min(t*9,(1-t)*6))));
        }
    }
    private static final float R=.7071f;
    private static final float[] ACROSS={1,R,0,-R,-1,-R,0,R},DOWN={0,R,1,R,0,-R,-1,-R};
    private void home(Canvas c,int bits,float x,float y,float clock){
        if(bits==0)return;
        if(home==null)home=blank(400,280);
        if(homeIs!=bits){
            home.eraseColor(0);
            Bitmap large=blank(800,560);outside(on(large,-108,-130),bits);
            Canvas small=new Canvas(home);p.setShader(null);p.setColor(0xff000000);box.set(0,0,400,280);small.drawBitmap(large,null,box,p);large.recycle();homeIs=bits;
        }
        if((bits&LANTERN)!=0){
            if(halo==null){halo=blank(128,128);glow(new Canvas(halo),64,64,64,0xb0ffb84a);}
            float r=27+1.6f*(float)Math.sin(clock*7)+1.1f*(float)Math.sin(clock*11.3f);
            put(c,halo,x+3-r,y-58-r,r*2,r*2,255);
        }
        put(c,home,x-108,y-130,200,140,255);
    }

    /** 1 dolphins, 2 a fin, around the raft at x, y; shown from 0 to 1. */
    void company(Canvas c,int kind,float shown,float x,float y,float clock){
        if(shown<=0||kind<1||kind>2)return;
        shown=Math.min(1,shown);
        if(kind==1)for(int i=0;i<LANES.length;i++)dolphin(c,LANES[i],i,shown,x,y,clock);
        else fin(c,shown,x,y,clock);
    }
    /** Where each dolphin swims to and fro: the middle, the half way, the depth, the height of its leap and its size. */
    private static final float[][] LANES={{-112,44,-34,46,62},{108,50,4,56,74},{-88,56,70,50,80}};
    private void dolphin(Canvas c,float[] lane,int i,float shown,float x,float y,float clock){
        for(int k=0;k<4;k++)if(sea[k]==null)sea[k]=paintWater(k);
        // A leap to one side, some time under the water, and the leap back.
        float turn=(clock+i*1.55f)/4.6f;int round=(int)Math.floor(turn);turn-=round;
        float way=(round&1)==0?1:-1,line=y+lane[2],size=lane[4],from=x+lane[0]-way*lane[1],to=x+lane[0]+way*lane[1];
        int solid=(int)(255*shown);
        if(turn<.34f){
            float t=turn/.34f,px=from+(to-from)*t,high=lane[3]*4*t*(1-t)-6,slope=(float)Math.toDegrees(Math.atan2(-lane[3]*4*(1-2*t),lane[1]*2));
            c.save();c.clipRect(px-size,line-lane[3]-size,px+size,line);
            c.translate(px,line-high);c.scale(way,1);c.rotate(slope*.9f);put(c,sea[0],-size*.6f,-size*.35f,size*1.2f,size*.8f,solid);c.restore();
        }else if(turn>.42f){
            // A dark back under the water comes round to where it leaps next.
            float t=(turn-.42f)/.58f,px=to+way*18*(float)Math.sin(t*Math.PI),fade=(float)Math.sin(t*Math.PI);
            c.save();c.translate(px,line+4);c.scale(t<.5f?way:-way,.6f);put(c,sea[1],-size*.5f,-size*.3f,size,size*.66f,(int)(125*fade*shown));c.restore();
        }
        for(int end=0;end<2;end++){
            float t=(turn-(end==0?-.02f:.25f))/.22f;if(t<=0||t>=1)continue;
            float px=end==0?from+way*size*.1f:to+way*size*.06f,w=size*(.62f+t*.45f),h=size*.8f*(float)Math.sin(Math.min(1,t*1.5f)*Math.PI*.72f);
            put(c,sea[2],px-w*.62f,line-w*.15f,w*1.24f,w*.34f,(int)(solid*(1-t)));
            put(c,sea[3],px-w*.5f,line-h*.9f,w,h,(int)(solid*(1-t*t)));
        }
    }
    private void fin(Canvas c,float shown,float x,float y,float clock){
        for(int k=4;k<7;k++)if(sea[k]==null)sea[k]=paintWater(k);
        float a=clock*.42f,cos=(float)Math.cos(a),sin=(float)Math.sin(a),px=x+118*cos,py=y-4+74*sin,vx=-118*sin,vy=74*cos;
        float along=(float)Math.toDegrees(Math.atan2(vy,vx)),up=2*(float)Math.sin(clock*1.3f)-(1-shown)*22;int solid=(int)(255*shown);
        c.save();c.translate(px,py);c.rotate(along);put(c,sea[5],-58,-15,86,30,(int)(150*shown));put(c,sea[6],-78,-22,88,44,(int)(215*shown));c.restore();
        // Seen from the side it is broad, from behind narrow.
        float broad=Math.max(.42f,Math.abs(vx)/(float)Math.hypot(vx,vy*1.2f));
        c.save();c.clipRect(px-40,py-50,px+40,py+3);c.translate(px,py-up);c.scale(vx<0?-broad:broad,1);put(c,sea[4],-17,-32,38,38,solid);c.restore();
        // The smaller tip of the tail follows.
        float tx=px-vx*.30f,ty=py-vy*.30f;
        c.save();c.clipRect(tx-20,ty-20,tx+20,ty+2);c.translate(tx,ty-up*.6f);c.scale(vx<0?-broad:broad,1);c.skew(.12f*(float)Math.sin(clock*4),0);put(c,sea[4],-7,-12,14,15,solid);c.restore();
    }
    /** Friday on the raft; x, y is where Robinson stands. */
    void mate(Canvas c,float x,float y,float clock){
        int cell=(clock+.4f)%4.3f<.14f?1:0;
        if(mates[cell]==null){
            mates[cell]=blank(256,336);Canvas on=on(mates[cell],-30,-76);
            shade(on,3,-1,16,5);man(on,FRIDAY,SQUATTING,SMILE+(cell==1?BLINK:0),LOOSE+LOOSE*16,true,0,0,.532f,false);mates[cell]=half(mates[cell]);
        }
        c.save();c.translate(x-36,y+5);c.scale(1,1+.008f*(float)Math.sin(clock*1.9f+1));
        put(c,mates[cell],-30,-76,64,84,255);c.restore();
    }
    /** On the ground, with his knees up. */
    static final float[] SQUATTING={12,-73,-3, 6,-65, 21,-60,34,-38,37,-27, -11,-61,-15,-34,14,-27, 0,-13, 29,-37,37,-10, 21,-33,26,-8, 0,14};

    /** For the journal and the windows: size is the height, x the middle, y the lower edge. */
    void icon(Canvas c,int kind,int a,float x,float y,float size){
        if(kind<SHE||kind>SUN)return;
        int cell=kind-SHE+(a==1&&kind==NEST?7:a==1&&kind==CANOE?8:0);
        if(icons[cell]==null){icons[cell]=blank(240,240);Canvas on=new Canvas(icons[cell]);on.translate(120,120);plain();paintIcon(on,kind,a==1);}
        put(c,icons[cell],x-size/2,y-size,size,size,255);
    }
    /** Medals 16 to 19: friend of the sea, all letters, the canoe at sea, the furnished hut; x and y are the centre. */
    void badge(Canvas c,int medal,boolean earned,float x,float y,float size){
        if(medal<16||medal>19)return;
        int cell=(medal-16)*2+(earned?1:0);
        if(medals[cell]==null)medals[cell]=paintMedal(medal,earned);
        put(c,medals[cell],x-size/2,y-size/2,size,size,255);
    }
    /** The picture of a window. a: for ROOM and TENT the bits of the furniture. */
    void scene(Canvas c,int scene,int a,float width,float height){
        int wide=Math.round(width),high=Math.round(height);
        if(wide<8||high<8||scene<BOTTLE||scene>TENT)return;
        // Larger than this they gain nothing.
        float less=Math.min(1,1200f/wide);
        int w=Math.round(wide*less),h=Math.round(high*less),is=scene*64+(scene>=ROOM?a&63:0);
        if(!shows(0,is,w,h)){
            Bitmap picture=shows(1,is,w,h)?shown[1]:scene==ROOM?new HutScene().paint(a&63,w,h):scene==TENT?new TentScene().paint(a&63,w,h):new SeaScenes().paint(scene,w,h);
            shown[1]=shown[0];shownIs[1]=shownIs[0];shown[0]=picture;shownIs[0]=is;
        }
        put(c,shown[0],0,0,width,height,255);
    }
    private boolean shows(int place,int is,int w,int h){return shownIs[place]==is&&shown[place]!=null&&shown[place].getWidth()==w&&shown[place].getHeight()==h;}
    void put(Canvas c,Bitmap picture,float left,float top,float wide,float high,int solid){
        box.set(left,top,left+wide,top+high);p.setShader(null);p.setColor(solid<<24);c.drawBitmap(picture,null,box,p);
    }
    private void glint(Canvas c,float x,float y,float r,float turn){
        if(sparkle==null){sparkle=blank(64,64);Canvas on=new Canvas(sparkle);glow(on,32,32,18,0xccffffff);
            for(int i=0;i<2;i++){path.rewind();path.moveTo(32,2);path.quadTo(33.5f,30.5f,62,32);path.quadTo(33.5f,33.5f,32,62);path.quadTo(30.5f,33.5f,2,32);path.quadTo(30.5f,30.5f,32,2);path.close();p.setShader(null);p.setColor(0xffffffff);on.drawPath(path,p);}}
        c.save();c.translate(x,y);c.rotate(turn);put(c,sparkle,-r,-r,r*2,r*2,255);c.restore();
    }

    // ---- painting, 4 dots for one of the map

    void plain(){lightX=-.6f;lightY=-.8f;strong=.42f;light=0xffffecc0;day=0xffffffff;bold=1;}
    private Canvas on(Bitmap picture,float left,float top){Canvas c=new Canvas(picture);c.scale(4,4);c.translate(-left,-top);plain();return c;}
    /** Painted large for its fine lines, kept at half the size. */
    private static Bitmap half(Bitmap large){
        Bitmap small=Bitmap.createScaledBitmap(large,large.getWidth()/2,large.getHeight()/2,true);small.setHasMipMap(true);large.recycle();return small;
    }
    void shade(Canvas c,float x,float y,float wide,float high){
        p.setShader(null);p.setColor(0x661d1410);soft(high*.4f);box.set(x-wide,y-high,x+wide,y+high);c.drawOval(box,p);soft(0);
    }

    // ---- bodies in the round: a surface of its own measures, turned on the ground and seen from above the south

    interface Skin {/** Sets at to the point; its colour, or 0 where there is a hole. */int at(float s,float t);}
    static final int ALL=0,INSIDE=1,OUTSIDE=2;
    final float[] at=new float[3];
    /** The colour of the other side, and how deep in the dark it is. */
    int inner;float deep;
    float cos=1,sin,flat=.6f,up=.8f;
    /** Dots of the picture for one of its measures, where the edges have to be smooth at once; 0 where all is made smaller later. */
    float dots;
    void turn(float degrees,float flatness){double a=Math.toRadians(degrees);cos=(float)Math.cos(a);sin=(float)Math.sin(a);flat=flatness;up=(float)Math.sqrt(1-flat*flat);}
    float across(float u,float v){return u*cos-v*sin;}
    float down(float u,float v,float z){return (u*sin+v*cos)*flat-z*up;}

    /** The surface from 0 to 1 in n by m pieces, the far ones first; out is 1 or -1 for the side its normal is on. */
    void mesh(Canvas c,int n,int m,Skin skin,int part,int out,float ink){
        if(dots>0){n=n*3/2;m=m*3/2;}
        int all=(n+1)*(m+1);
        float[] q=new float[all*3],xy=new float[all*2];int[] own=new int[all],in=new int[all];float[] dark=new float[all];
        for(int i=0,k=0;i<=n;i++)for(int j=0;j<=m;j++,k++){own[k]=skin.at(i/(float)n,j/(float)m);in[k]=inner;dark[k]=deep;System.arraycopy(at,0,q,k*3,3);xy[k*2]=across(at[0],at[1]);xy[k*2+1]=down(at[0],at[1],at[2]);}
        float lx=lightX,ly=.42f,lz=.25f-lightY,ll=(float)Math.sqrt(lx*lx+ly*ly+lz*lz);
        int[] color=new int[all];float[] face=new float[all];
        for(int i=0,k=0;i<=n;i++)for(int j=0;j<=m;j++,k++){
            int a=Math.max(0,i-1)*(m+1)+j,b=Math.min(n,i+1)*(m+1)+j,d=i*(m+1)+Math.max(0,j-1),e=i*(m+1)+Math.min(m,j+1);
            float ux=q[b*3]-q[a*3],uy=q[b*3+1]-q[a*3+1],uz=q[b*3+2]-q[a*3+2],vx=q[e*3]-q[d*3],vy=q[e*3+1]-q[d*3+1],vz=q[e*3+2]-q[d*3+2];
            float nu=(uy*vz-uz*vy)*out,nv=(uz*vx-ux*vz)*out,nz=(ux*vy-uy*vx)*out,l=(float)Math.sqrt(nu*nu+nv*nv+nz*nz);
            if(l<1e-5f){nu=nv=0;nz=l=1;}
            float wx=(nu*cos-nv*sin)/l,wy=(nu*sin+nv*cos)/l,wz=nz/l,seen=wy*up+wz*flat,lit=(wx*lx+wy*ly+wz*lz)/ll;
            face[k]=seen;
            color[k]=own[k]==0?0:part!=OUTSIDE&&seen<0&&part!=ALL?mix(shaded(in[k],-lit),INK,dark[k]):shaded(own[k],lit);
        }
        long[] order=new long[n*m];int count=0;
        for(int i=0;i<n;i++)for(int j=0;j<m;j++){
            int a=i*(m+1)+j,b=a+1,d=a+m+1,e=d+1;
            if(own[a]==0||own[b]==0||own[d]==0||own[e]==0)continue;
            float seen=face[a]+face[b]+face[d]+face[e];
            if(part==INSIDE&&seen>=0||part==OUTSIDE&&seen<0)continue;
            float far=0;for(int k:new int[]{a,b,d,e})far+=(q[k*3]*sin+q[k*3+1]*cos)*up+q[k*3+2]*flat;
            order[count++]=(long)(far*1000+50_000_000)<<20|a;
        }
        if(count==0)return;
        Arrays.sort(order,0,count);
        short[] corner=new short[count*6];
        for(int i=0;i<count;i++){int a=(int)(order[i]&0xfffff);short s0=(short)a,s1=(short)(a+1),s2=(short)(a+m+1),s3=(short)(a+m+2);corner[i*6]=s0;corner[i*6+1]=s1;corner[i*6+2]=s2;corner[i*6+3]=s1;corner[i*6+4]=s3;corner[i*6+5]=s2;}
        int edge=mix(tone(own[(int)(order[count/2]&0xfffff)]),INK,.8f)|0xff000000;ink*=bold;
        if(dots<=0){triangles(c,xy,color,corner,edge,ink);return;}
        // Triangles have hard edges, so they are painted at twice the size.
        float l=1e9f,t=1e9f,w=-1e9f,h=-1e9f;for(int i=0;i<all;i++)if(own[i]!=0){l=Math.min(l,xy[i*2]);w=Math.max(w,xy[i*2]);t=Math.min(t,xy[i*2+1]);h=Math.max(h,xy[i*2+1]);}
        l-=ink+1;t-=ink+1;w+=ink+1-l;h+=ink+1-t;
        Bitmap large=Bitmap.createBitmap((int)Math.ceil(w*dots*2),(int)Math.ceil(h*dots*2),Bitmap.Config.ARGB_8888);
        Canvas on=new Canvas(large);on.scale(dots*2,dots*2);on.translate(-l,-t);triangles(on,xy,color,corner,edge,ink);
        put(c,large,l,t,large.getWidth()/dots/2,large.getHeight()/dots/2,255);large.recycle();
    }
    private void triangles(Canvas c,float[] xy,int[] color,short[] corner,int edge,float ink){
        p.setShader(null);p.setColor(0xffffffff);p.setStyle(Paint.Style.FILL);
        if(ink>0){
            int[] dark=new int[color.length];Arrays.fill(dark,edge);
            for(int i=0;i<16;i++){c.save();c.translate(round(0,ink,i*22.5f,true),round(0,ink,i*22.5f,false));c.drawVertices(Canvas.VertexMode.TRIANGLES,xy.length,xy,0,null,0,dark,0,corner,0,corner.length,p);c.restore();}
        }
        c.drawVertices(Canvas.VertexMode.TRIANGLES,xy.length,xy,0,null,0,color,0,corner,0,corner.length,p);
    }
    int shaded(int color,float lit){
        color=tone(color);
        return lit>.3f?lit(color,strong*(lit-.3f)*1.5f):mix(color,INK,Math.min(.62f,(.3f-lit)*.6f));
    }
    static float noise(int i){i=i*1103515245+12345;i^=i>>>13;i*=0x5bd1e995;i^=i>>>15;return (i&1023)/1023f;}

    // ---- the turtle

    /** On the ground at 0,0, forty long and looking along the angle; stroke from -1 to 1 is the way of her flippers. */
    void turtle(Canvas c,float angle,float flatness,int stroke,boolean young){
        turn(angle,flatness);
        int skin=young?0xff4e4a48:0xff97935f,shell=young?0xff57504a:0xff75602f;
        for(int side=-1;side<2;side+=2)flipper(c,skin,new float[]{-13,9,-17,15,-24,20,-29,19,-27,14,-21,8,-17,5},side,-15,9,side*stroke*9,.7f);
        flatShape(1.5f,-18,3,-26,1,-28,0,-26,-1,-18,-3);form(c,skin,1,.6f);
        for(int side=-1;side<2;side+=2)flipper(c,skin,new float[]{17,8,19,15,15,25,7,33,1,36,0,33,5,26,8,18,8,10},side,14,11,side*(stroke*15-4),.8f);
        ball(c,21,5,7.5f,5.4f,4.4f,skin,young);ball(c,28.5f,6.4f,7.4f,5.8f,5.2f,skin,young);
        // The eyes, where they can be seen.
        for(int side=-1;side<2;side+=2){
            float u=.42f,v=side*.86f;if((u*sin+v*cos)*up+.34f*flat<.06f)continue;
            float x=across(31.6f,side*4.7f),y=down(31.6f,side*4.7f,8);
            p.setColor(0xff17100b);c.drawCircle(x,y,1.75f,p);p.setColor(tone(0xff7a5a2c));c.drawCircle(x,y,1.1f,p);p.setColor(0xff120a06);c.drawCircle(x,y,.75f,p);p.setColor(0xffffffff);c.drawCircle(x-.5f,y-.6f,.5f,p);
        }
        mesh(c,30,96,(s,t)->{
            float a=s*(float)Math.cos(t*Math.PI*2),b=s*(float)Math.sin(t*Math.PI*2);
            at[0]=21.5f*a;at[1]=17*b*(1+.13f*a);at[2]=3.4f+9.6f*(float)Math.pow(Math.max(0,1-Math.pow(s,2.3f)),.72f);
            // The plates: the nearest of the middles, and how near the next is.
            float best=9,next=9;int is=0;
            for(int i=0;i<13;i++){
                float du,dv;
                if(i<5){du=a+.74f-i*.37f;dv=b*1.12f;}else{int k=(i-5)/2;du=a+.56f-k*.375f;dv=b-(i%2==0?.56f:-.56f);}
                float d=(float)Math.hypot(du,dv);if(d<best){next=best;best=d;is=i;}else if(d<next)next=d;
            }
            boolean border=s>.87f;float seam=border?Math.min(Math.abs(s-.88f)*2.6f,Math.abs((t*24+.5f)%1-.5f)*.26f):Math.min(next-best,Math.abs(s-.87f)*2);
            float ray=.5f+.5f*(float)Math.sin(Math.atan2(b*1.2f,a+.1f*is)*(border?0:11)+is*2.1f);
            int own=mix(border?mix(shell,0xffc9a254,.35f):mix(shell,0xffb8863c,ray*.55f*(1-Math.min(1,best*1.6f))+.12f*noise(is)),0xff3a2a14,best*.45f);
            return mix(own,young?0xff2c2624:0xff33240f,Math.max(0,1-seam*15)*.85f);
        },ALL,1,.62f);
    }
    private void flipper(Canvas c,int skin,float[] points,int side,float u0,float v0,float turned,float line){
        float ca=(float)Math.cos(Math.toRadians(turned)),sa=(float)Math.sin(Math.toRadians(turned));float[] to=new float[points.length];
        for(int i=0;i<points.length;i+=2){float du=points[i]-u0,dv=(points[i+1]-v0)*side;to[i]=u0+du*ca-dv*sa;to[i+1]=v0*side+du*sa+dv*ca;}
        flatShape(2,to);form(c,skin,1.8f,line);
        // Dark plates with light seams between them.
        c.save();c.clipPath(path);int n=points.length/2;
        for(int i=0;i<16;i++){int a=i%(n/2)*2,b=(n-1-i%(n/2))*2;float t=.2f+noise(i+7)*.6f,u=to[a]+(to[b]-to[a])*t,v=to[a+1]+(to[b+1]-to[a+1])*t;float x=across(u,v),y=down(u,v,2);p.setShader(null);p.setColor(mix(tone(skin),0xff2e2a18,.55f)&0xffffff|0xaa000000);c.drawCircle(x,y,1.1f+noise(i)*.7f,p);}
        c.restore();
    }
    private void ball(Canvas c,float u,float z,float a,float b,float h,int skin,boolean young){
        mesh(c,14,22,(s,t)->{
            float q=(float)Math.sin(s*Math.PI),r=t*(float)Math.PI*2;at[0]=u-a*(float)Math.cos(s*Math.PI);at[1]=b*q*(float)Math.cos(r);at[2]=z+h*q*(float)Math.sin(r);
            return young?skin:mix(skin,0xff4a4426,at[2]>z&&((int)(s*9)+(int)(t*14))%2==0?.45f:.08f);
        },ALL,-1,.6f);
    }
    /** A closed shape lying on the ground at that height. */
    void flatShape(float z,float... points){
        float[] to=new float[points.length];
        for(int i=0;i<points.length;i+=2){to[i]=across(points[i],points[i+1]);to[i+1]=down(points[i],points[i+1],z);}
        shape(to);
    }

    // ---- Friday's canoe: a hundred long, with the bow along the angle

    private boolean wrecked;
    private static float rimOf(float t){return 14+7*Math.abs(t*t*t);}
    /** From the rim at -1 round the keel to the other rim; e is how far from the nearer rim. */
    private int hull(float t,float way){
        float w=9.6f*(float)Math.pow(Math.max(0,1-Math.pow(Math.abs(t),2.5)),.62),a=way*(float)Math.PI,rim=rimOf(t),keel=8*(float)Math.pow(Math.abs(t),5);
        at[0]=0;at[2]=rim-(rim-keel)*(float)Math.pow(Math.max(0,Math.sin(a)),.72);at[1]=-w*(float)Math.cos(a);
        at[0]=50*t+Math.signum(t)*6*t*t*t*t*(at[2]/18);
        deep=(wrecked?.34f:.18f)+.34f*(float)Math.sin(a);
        if(wrecked&&gone(t,way))return 0;
        float e=Math.min(way,1-way),grain=noise((int)(way*34)*7+(int)(t*6+way*9))*.5f+.5f*noise((int)(way*60));
        inner=mix(wrecked?0xff8d7a62:0xffb87c42,0xff3a2110,grain*.32f);
        int wood=mix(wrecked?0xff9c8a70:0xffa9652f,wrecked?0xff4c4034:0xff4a2611,grain*.38f+(e>.3f?.14f:0));
        if(!wrecked&&patch(t,way))return mix(0xffdcae6c,0xff8a5a2c,noise((int)(way*44))*.4f+(Math.abs((way*22)%1-.5f)>.42f?.4f:0));
        if(e>.075f&&e<.215f&&Math.abs(t)<.93f){boolean line=e<.093f||e>.197f;wood=mix(line?0xff7c2a1a:0xffedd5a0,wood,wrecked?.62f:.1f+grain*.16f);}
        return wood;
    }
    /** What the storm broke: the side toward the viewer, and the bow. */
    private boolean gone(float t,float way){
        float near=cos>=-.01f?1-way:way,jag=noise((int)(way*15)+3)*.12f-Math.abs((way*15)%1-.4f)*.09f;
        return t>.70f+jag-(near<.5f?.10f:0)||patch(t+(noise((int)(way*19)+40)-.5f)*.16f+Math.abs((way*19)%1-.5f)*.12f*(t<-.2f?-1:1),way+(noise((int)(t*13)+90)-.5f)*.09f);
    }
    private boolean patch(float t,float way){float near=cos>=-.01f?1-way:way;return t>-.42f&&t<.02f&&near>.1f&&near<.46f;}
    private float hx,hy;
    private boolean seen(float t,float way){
        hull(t,way);float u=at[0],v=at[1],z=at[2];hx=across(u,v);hy=down(u,v,z);
        hull(t+.01f,way);float a=at[0]-u,b=at[1]-v,d=at[2]-z;hull(t,way+(way>.5f?-.02f:.02f));float s=way>.5f?1:-1,e=(at[0]-u)*s,f=(at[1]-v)*s,g=(at[2]-z)*s;
        float nu=b*g-d*f,nv=d*e-a*g,nz=a*f-b*e;return (nu*sin+nv*cos)*up+nz*flat>0;
    }
    /** A line on the outer side, where it is seen. */
    private void trace(Canvas c,float t0,float w0,float t1,float w1,int color,float wide){
        float px=0,py=0;boolean before=false;
        for(int i=0;i<=8;i++){
            float t=t0+(t1-t0)*i/8,w=w0+(w1-w0)*i/8;boolean is=seen(t,w)&&!(wrecked&&gone(t,w));
            if(is&&before)line(c,px,py,hx,hy,tone(color),wide);px=hx;py=hy;before=is;
        }
    }
    /** The far part, up to where somebody sits in it; then the near one, which hides his legs. */
    void canoe(Canvas c,float angle,float flatness,boolean broken,boolean near){
        turn(angle,flatness);wrecked=broken;
        Skin skin=(s,t)->hull(s*2-1,t);
        if(!near){
            if(sin<0)stem(c,1);else stem(c,-1);
            mesh(c,84,40,skin,INSIDE,-1,.8f);
            for(int i=0;i<3;i++){
                float t=-.5f+i*.5f;if(broken&&i>0)continue;
                float w=9.4f*(float)Math.pow(1-Math.pow(Math.abs(t),2.5),.62),z=rimOf(t)-2.4f,u=t*50;
                path.rewind();path.moveTo(across(u-2.6f,-w),down(u-2.6f,-w,z));path.lineTo(across(u+2.6f,-w),down(u+2.6f,-w,z));path.lineTo(across(u+2.6f,w),down(u+2.6f,w,z));path.lineTo(across(u-2.6f,w),down(u-2.6f,w,z));path.close();edge=path;
                form(c,broken?0xffa08e74:0xffcf9450,.9f,.7f);
            }
            return;
        }
        mesh(c,84,40,skin,OUTSIDE,-1,.8f);
        for(int half=0;half<2;half++){
            // Red points on the light band, and the cords round both ends.
            for(int i=0;i<32;i++){float t=-.9f+i*.0565f,a=i%2==0?.105f:.185f,b=i%2==0?.185f:.105f;trace(c,t,half==0?a:1-a,t+.0565f,half==0?b:1-b,broken?0x77803a28:0xffa8301c,.95f);}
            for(int end=-1;end<2;end+=2)for(int k=0;k<3;k++){float t=end*(.80f+k*.035f);trace(c,t,half==0?.02f:.98f,t,.5f,INK,1.7f);trace(c,t,half==0?.02f:.98f,t,.5f,broken?0xffa08a62:ROPE,1);}
        }
        float s=cos>=-.01f?-1:1,o=s<0?1:0;
        if(!broken){
            // The new planks are sewn on.
            float t0=-.43f,t1=.03f,a=Math.abs(o-.085f),b=Math.abs(o-.47f);
            trace(c,t0,a,t1,a,0xff4a2a14,.8f);trace(c,t0,b,t1,b,0xff4a2a14,.8f);trace(c,t0,a,t0,b,0xff4a2a14,.8f);trace(c,t1,a,t1,b,0xff4a2a14,.8f);
            for(int i=0;i<9;i++){float t=t0+.03f+i*.05f;for(float at:new float[]{.085f,.47f}){trace(c,t,Math.abs(o-at+.028f),t+.018f,Math.abs(o-at-.028f),INK,1.5f);trace(c,t,Math.abs(o-at+.028f),t+.018f,Math.abs(o-at-.028f),0xfff0d090,.85f);}}
            for(int i=0;i<6;i++){float w=.13f+i*.06f;for(float t:new float[]{t0,t1}){trace(c,t-.018f,Math.abs(o-w),t+.018f,Math.abs(o-w),INK,1.5f);trace(c,t-.018f,Math.abs(o-w),t+.018f,Math.abs(o-w),0xfff0d090,.85f);}}
        }else for(int i=0;i<7;i++){float t=i<4?-.62f-i*.05f:.10f+(i-4)*.13f,w=.2f+noise(i)*.2f;trace(c,t,Math.abs(o-w),t+.16f,Math.abs(o-w-.03f),0xcc241610,.6f);}
        for(int side=0;side<2;side++){
            Path rim=new Path();boolean on=false;
            for(int i=0;i<=80;i++){float t=-1+i/40f;hull(t,side);if(broken&&gone(t,side)){on=false;continue;}float x=across(at[0],at[1]),y=down(at[0],at[1],at[2]);if(on)rim.lineTo(x,y);else rim.moveTo(x,y);on=true;}
            stroke(c,rim,mix(tone(broken?0xff6a5a48:0xff6e3f1c),INK,.75f),3.3f*Math.max(.8f,bold));stroke(c,rim,tone(broken?0xffb3a088:0xffcb8a45),1.9f);
            c.save();c.translate(-.2f,-.35f);stroke(c,rim,lit(tone(broken?0xffc8b89e:0xffe6b06a),strong*.8f),.55f);c.restore();
        }
        if(sin<0)stem(c,-1);else stem(c,1);
    }
    /** The carved end: a high curl at the bow, a low one at the stern. */
    private void stem(Canvas c,int end){
        if(end>0&&wrecked)return;
        float u=end*53,h=end>0?1:.45f;
        tube(across(u,0),down(u,0,9),5,across(u+end*3.4f,0),down(u+end*3.4f,0,16+6*h),4.6f,across(u+end*4.4f*h,0),down(u+end*4.4f*h,0,20+13*h),3.8f,across(u-end*1.6f*h,0),down(u-end*1.6f*h,0,21+15*h),2.6f);
        form(c,wrecked?0xff94826a:0xffb06c33,1.5f,.8f);
        for(int i=0;i<2;i++){float z=17+i*3.4f;line(c,across(u+end*3,-2.2f),down(u+end*3,-2.2f,z),across(u+end*3,2.2f),down(u+end*3,2.2f,z),tone(i==0?0xffa8301c:0xffedd5a0),1.4f);}
    }
    /** On the sand of the map. */
    private void beached(Canvas c,float angle,boolean broken){
        turn(angle,.54f);
        p.setShader(null);p.setColor(0x5c1d1410);soft(3);path.rewind();
        for(int i=0;i<=24;i++){double a=Math.PI*2*i/24;float u=(broken?47:54)*(float)Math.cos(a)-(broken?5:0),v=12*(float)Math.sin(a),x=across(u,v)+3,y=down(u,v,0)+3;if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}
        path.close();c.drawPath(path,p);soft(0);
        c.save();c.translate(0,2);if(broken)c.rotate(cos*3);
        canoe(c,angle,.54f,broken,false);
        if(!broken){
            // His paddle lies ready.
            c.save();float x=across(-26,1),y=down(-26,1,9.6f),a=across(30,-2),b=down(30,-2,10.6f);c.translate(x,y);c.rotate((float)Math.toDegrees(Math.atan2(b-y,a-x)));float s=(float)Math.hypot(a-x,b-y)/100;c.scale(s,.5f);oar(c,0);c.restore();
        }
        canoe(c,angle,.54f,broken,true);c.restore();
        if(broken){
            // Sand has drifted against it, and what came off lies around.
            float side=cos>=-.01f?1:-1;for(int i=0;i<4;i++){float u=-36+i*19;drift(c,across(u,10*side),down(u,10*side,0)+2.4f,12+i%2*3,3.6f);}
            for(int i=0;i<3;i++){float u=42+i*5,v=-9+i*8;c.save();c.translate(across(u,v),down(u,v,0)+2);c.rotate(20+i*50);wood(c,-7,0,7,0,3,0xffa08e74);c.restore();}
            weed(c,across(-37,8*side),down(-37,8*side,15),.8f);
        }
    }
    /** A little heap of sand that covers the foot of a thing. */
    void drift(Canvas c,float x,float y,float wide,float high){
        c.save();c.translate(x,y);
        path.rewind();path.moveTo(-wide,high*.3f);path.cubicTo(-wide*.6f,-high*.3f,-wide*.35f,-high,0,-high);path.cubicTo(wide*.4f,-high,wide*.6f,-high*.2f,wide,high*.3f);path.cubicTo(wide*.5f,high*.75f,-wide*.5f,high*.75f,-wide,high*.3f);path.close();
        soft(high*.12f);shader(new LinearGradient(-wide*.5f,-high,wide*.5f,high*.7f,new int[]{lit(tone(0xfffbe6a8),strong*.4f),tone(SAND),tone(0xffd2a65c)},new float[]{0,.45f,1},Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);soft(0);
        curve(c,-wide*.4f,-high*.2f,0,-high*.5f,wide*.45f,-high*.05f,tone(0x66a87838),high*.08f);curve(c,-wide*.5f,high*.2f,0,-high*.05f,wide*.5f,high*.26f,tone(0x55a87838),high*.07f);c.restore();
    }
    /** Weed the sea has hung there. */
    void weed(Canvas c,float x,float y,float size){
        for(int i=0;i<5;i++){float dx=(i-2)*2.2f*size,l=(6+noise(i+3)*5)*size;curve(c,x+dx*.4f,y,x+dx-1.4f*size,y+l*.5f,x+dx+(i%2==0?1.6f:-1)*size,y+l,mix(tone(0xff4f7a3a),INK,.6f),2.2f*size);curve(c,x+dx*.4f,y,x+dx-1.4f*size,y+l*.5f,x+dx+(i%2==0?1.6f:-1)*size,y+l,tone(i%2==0?0xff5f8f42:0xff7f9f48),1.3f*size);}
    }

    // ---- smaller things

    /** Along x from the grip at 0 to the blade at 100. part: 0 whole, 1 the grip, 2 the blade of the broken one. */
    void oar(Canvas c,int part){
        int wood=part==0?0xffc08444:0xffb08e66;
        if(part!=1){
            shape(62,-3,72,-9,86,-10,98,-4,101,0,98,4,86,10,72,9,62,3);form(c,wood,3,1);
            c.save();c.clipPath(path);for(int i=0;i<2;i++)line(c,80+i*8,-14,80+i*8,14,tone(part==0?0xffa8301c:0xcc8a4030),3.4f);line(c,84,-14,84,14,tone(part==0?0xffedd5a0:0xccd8c8a4),2.6f);
            curve(c,64,1,80,3,97,1,tone(0x77593313),1);c.restore();line(c,66,0,96,0,lit(tone(wood),strong),1);
        }
        if(part!=1){float from=part==0?0:46;path.rewind();path.moveTo(72,-2.6f);if(part==0){path.lineTo(from,-2.6f);path.lineTo(from,2.6f);}else{path.lineTo(50,-2.6f);path.lineTo(42,-1.4f);path.lineTo(47,-.4f);path.lineTo(38,.8f);path.lineTo(48,1.4f);path.lineTo(45,2.6f);}path.lineTo(72,2.6f);path.close();edge=path;form(c,wood,1.5f,.9f);}
        if(part==1){path.rewind();path.moveTo(0,-2.6f);path.lineTo(46,-2.6f);path.lineTo(42,-1.2f);path.lineTo(51,-.2f);path.lineTo(44,1);path.lineTo(48,2.2f);path.lineTo(40,2.6f);path.lineTo(0,2.6f);path.close();edge=path;form(c,wood,1.5f,.9f);for(int i=0;i<3;i++)line(c,42+i*1.4f,-1.6f+i*1.6f,49-i*2,-.4f+i*.8f,tone(0xfff4dcae),.7f);}
        if(part!=2){shape(-4,-6,1,-6.4f,3,0,1,6.4f,-4,6,-5.4f,0);form(c,wood,2,1);}
        else for(int i=0;i<3;i++)line(c,41+i*1.6f,.4f-i*.5f,49,-1+i,tone(0xfff4dcae),.7f);
    }
    private final Path cord=new Path();
    /** A laid rope through the points. */
    void rope(Canvas c,float wide,float... points){
        cord.rewind();cord.moveTo(points[0],points[1]);int n=points.length/2;
        for(int i=1;i<n-1;i++)cord.quadTo(points[i*2],points[i*2+1],i==n-2?points[i*2+2]:(points[i*2]+points[i*2+2])/2,i==n-2?points[i*2+3]:(points[i*2+1]+points[i*2+3])/2);
        rope(c,cord,wide);
    }
    void rope(Canvas c,Path way,float wide){
        stroke(c,way,mix(tone(ROPE),INK,.8f),wide*1.55f);stroke(c,way,tone(ROPE),wide);
        p.setPathEffect(new DashPathEffect(new float[]{wide*.3f,wide*.62f},0));p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(wide*.8f);p.setColor(tone(0xff94682c));c.drawPath(way,p);p.setPathEffect(null);p.setStyle(Paint.Style.FILL);
    }
    private void paddlePieces(Canvas c){
        for(int i=0;i<2;i++){c.save();c.translate(i==0?-15:14,i==0?-13:-15);c.rotate(i==0?22:-26);shade(c,0,0,i==0?16:19,2.6f);c.restore();}
        c.save();c.translate(-32,-22);c.rotate(22);c.scale(.7f,.8f);oar(c,1);c.restore();
        c.save();c.translate(-29,4);c.rotate(-26);c.scale(.68f,.8f);oar(c,2);c.restore();
        drift(c,-29,-18,7,3.4f);drift(c,25,-17,9,4);drift(c,2,-8,7,2.4f);
        rope(c,2.3f,-4,-10,-15,-1,-4,4,6,1,3,-7,-8,-6,-10,1,-20,3,-26,0);
    }
    /** Upright, its foot at 0,0 and the cork at -100. */
    void glass(Canvas c,float line,boolean letter){
        Path body=new Path();body.moveTo(-15,0);body.cubicTo(-18,-1,-19,-4,-19,-8);body.lineTo(-19,-52);body.cubicTo(-19,-66,-7,-68,-7,-80);body.lineTo(-7,-90);body.lineTo(7,-90);body.lineTo(7,-80);body.cubicTo(7,-68,19,-66,19,-52);body.lineTo(19,-8);body.cubicTo(19,-4,18,-1,15,0);body.cubicTo(8,2.4f,-8,2.4f,-15,0);body.close();
        // The cork stands out of the neck.
        if(letter){path.rewind();path.moveTo(-5.4f,-80);path.lineTo(-6.4f,-100);path.quadTo(0,-103,6.4f,-100);path.lineTo(5.4f,-80);path.close();edge=path;form(c,0xffc08c54,2.4f,line);for(int i=0;i<5;i++){p.setColor(tone(0x99603a18));c.drawCircle(-3+i*37%8,-98+i*3,.7f,p);}}
        p.setShader(null);p.setColor(tone(0x7a7fd0b8));c.drawPath(body,p);
        // The letter, rolled up and tied.
        if(letter){c.save();c.rotate(7,0,-32);
        path.rewind();path.moveTo(-10,-58);path.lineTo(10,-58);path.lineTo(10,-7);path.lineTo(-10,-7);path.close();edge=path;form(c,0xfff3dfae,4,line*.8f);
        box.set(-10,-61,10,-55);p.setColor(mix(tone(0xfff3dfae),INK,.7f));c.drawOval(box,p);box.inset(line*.6f,line*.6f);p.setColor(tone(0xffd8b878));c.drawOval(box,p);box.inset(3.4f,1);p.setColor(tone(0xff9a7440));c.drawOval(box,p);
        curve(c,5,-54,6,-30,5,-9,tone(0x88a87c44),1);shape(-11,-36,0,-34,11,-36,11,-30,0,-28,-11,-30);form(c,0xffc22a22,1.6f,line*.7f);c.restore();}
        // The green glass over it, darker at its edges, with the light in it.
        c.save();c.clipPath(body);
        shader(new LinearGradient(-19,0,19,0,new int[]{tone(0xb0307a6c),tone(0x2a8fe0cc),tone(0x1a9ff0dc),tone(0x9a2c7468)},new float[]{0,.3f,.62f,1},Shader.TileMode.CLAMP));c.drawPath(body,p);p.setShader(null);
        soft(1.2f);line(c,-13,-50,-13,-12,0xccffffff,3);line(c,-4.4f,-86,-4.4f,-78,0xccffffff,2);soft(0);line(c,13.6f,-46,13.6f,-20,0x77ffffff,1.4f);line(c,-13,-6,8,-4,tone(0x88d8fff0),2);
        c.restore();
        stroke(c,body,mix(tone(0xff2c6a60),INK,.66f),line*bold*1.7f);
        path.rewind();path.addRoundRect(-8.6f,-92,8.6f,-86,2.6f,2.6f,Path.Direction.CW);edge=path;form(c,0xff6fc0aa,1.6f,line);line(c,-5.6f,-90,1,-90,0xaaffffff,1);
    }
    private void floatingBottle(Canvas c){
        shade(c,1,-6,25,6);c.save();c.translate(-15,-5);c.rotate(52);c.scale(.5f,.5f);glass(c,1.7f,true);c.restore();
        drift(c,-14,-4,15,9);drift(c,2,0,14,4);
    }
    private void mound(Canvas c,boolean open){
        // The sand she has thrown about.
        soft(2);p.setColor(0x66b98a44);box.set(-32,-31,32,0);c.drawOval(box,p);soft(0);
        for(int i=0;i<18;i++){float a=i*20+7*(i%3),r=27+i%3*3;float x=round(0,r,a,true),y=-15+round(0,r*.46f,a,false);curve(c,x,y,x*1.03f,y+1.4f,x*1.1f+2,y+1,i%2==0?0x99a87838:0xaafff3cc,1.1f);}
        if(!open){
            // A low round heap, patted flat by her flippers.
            shade(c,4,-11,22,8);path.rewind();path.moveTo(-23,-9);path.cubicTo(-21,-19,-11,-25,0,-25);path.cubicTo(12,-25,21,-18,23,-9);path.cubicTo(16,-2,-16,-2,-23,-9);path.close();
            soft(.7f);shader(new RadialGradient(-8,-20,32,new int[]{0xfffff0b8,SAND,0xffc99a52},new float[]{0,.45f,1},Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);soft(0);
            for(int i=0;i<9;i++){float x=-16+i*4,y=-10-(1-x*x/330)*9*(i%3)/2f;curve(c,x-3,y,x,y-1.6f,x+3.4f,y+.4f,i%2==0?0x88a87434:0xaafff6d4,1);}
            for(int side=-1;side<2;side+=2)for(int i=0;i<3;i++)curve(c,side*(19+i*3.4f),-20+i*2,side*(25+i*2.6f),-12+i,side*(19+i*3),-3-i*.6f,0x77a87434,1.1f);
        }else{
            drift(c,0,-9,29,17);
            box.set(-17,-23,17,-8);p.setColor(0xffb98c4a);c.drawOval(box,p);box.set(-14.6f,-21,14.6f,-8.6f);shader(new RadialGradient(0,-11,16,0xff8a5e2c,0xff4a2f16,Shader.TileMode.CLAMP));c.drawOval(box,p);p.setShader(null);
            for(int i=0;i<8;i++)shell(c,-11+i*23%23,-18+i*5%8,2.9f,i*67);
            for(int i=0;i<4;i++)shell(c,new float[]{-22,21,25,-15}[i],new float[]{-9,-7,-14,-3}[i],2.5f,i*90+20);
            drift(c,-12,-6,8,3);drift(c,10,-6,9,3.4f);
        }
    }
    /** Half of an empty egg. */
    void shell(Canvas c,float x,float y,float r,float angle){
        c.save();c.translate(x,y);c.rotate(angle);path.rewind();path.moveTo(-r,0);path.cubicTo(-r,r*1.5f,r,r*1.5f,r,0);path.lineTo(r*.5f,-r*.4f);path.lineTo(r*.15f,r*.1f);path.lineTo(-r*.4f,-r*.4f);path.close();edge=path;form(c,0xfffaf4e6,r*.3f,r*.2f);c.restore();
    }

    // ---- the sea

    /** 0 a dolphin in its leap, 1 its dark shape, 2 a ring, 3 the spray, 4 a fin, 5 the shark's shadow, 6 its wake. */
    private Bitmap paintWater(int kind){
        Bitmap picture=kind<2?blank(288,192):kind==2?blank(192,54):kind==3?blank(160,128):kind==4?blank(128,128):blank(256,kind==5?90:128);Canvas c=new Canvas(picture);plain();
        if(kind<2){
            c.translate(144,84);c.scale(2.05f,2.05f);
            if(kind==0)dolphin(c);else{soft(2.6f);p.setShader(null);p.setColor(0xff062c48);shape(54,0,40,-7,18,-11,-10,-8,-40,-2,-58,-14,-54,0,-58,14,-40,2,-10,8,18,11,40,7);c.drawPath(path,p);shape(18,-9,2,-25,-4,-24,6,-8,6,8,-4,24,2,25,18,9);c.drawPath(path,p);soft(0);}
        }else if(kind==2){
            for(int i=0;i<2;i++){p.setStyle(Paint.Style.STROKE);p.setShader(null);p.setStrokeWidth(5-i*2);p.setColor(i==0?0x66ffffff:0x77ffffff);box.set(8+i*22,6+i*7,184-i*22,48-i*7);c.drawOval(box,p);p.setStyle(Paint.Style.FILL);}
        }else if(kind==3){c.translate(80,122);c.scale(1.5f,1.5f);spray(c,3);}
        else if(kind==4){
            c.scale(128/38f,128/38f);c.translate(17,32);
            path.rewind();path.moveTo(15,4);path.cubicTo(10,-10,3,-22,-13,-25);path.cubicTo(-7,-16,-9,-5,-12,4);path.close();edge=path;form(c,0xff62727e,4,1);
            c.save();c.clipPath(path);curve(c,10,-5,3,-18,-8,-22,0x77e8f4ff,1.8f);soft(.8f);curve(c,-7,-18,-5,-8,-8,2,0x77202c38,3);soft(0);c.restore();
            soft(.8f);for(int i=0;i<7;i++){p.setColor(0xe6f4fdff);box.set(-17+i*4.4f,.6f-i%2,-11+i*4.6f,4.6f-i%2);c.drawOval(box,p);}soft(0);
        }else if(kind==5){
            soft(9);p.setColor(0xb0082c44);shape(240,45,205,26,140,20,70,34,20,18,34,45,20,72,70,56,140,70,205,64);c.drawPath(path,p);
            shape(180,30,150,8,140,30,140,60,150,82,180,60);c.drawPath(path,p);soft(0);
        }else{
            soft(2.2f);
            for(int side=-1;side<2;side+=2)for(int i=0;i<3;i++){path.rewind();path.moveTo(224-i*26,64+side*(3+i*2));path.quadTo(150-i*20,64+side*(16+i*3),24+i*16,64+side*(48-i*13));shader(new LinearGradient(224,0,20,0,i==0?0xddffffff:0x88dff6ff,0x00dff6ff,Shader.TileMode.CLAMP));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4.6f-i);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);p.setShader(null);}
            soft(0);for(int i=0;i<16;i++){p.setColor(0xccffffff);c.drawCircle(222-i*9,64+(noise(i)-.5f)*(10+i*3),2.6f-i*.1f,p);}
        }
        return picture;
    }
    private void dolphinShape(){shape(56,11,48,4.6f,42,-4,30,-13,10,-18,-12,-14,-32,-3,-46,12,-50,20,-45,20,-32,11,-14,6.6f,8,7.6f,28,9,42,11.6f,50,14);}
    /** Arched in its leap to the right: about 115 long. */
    void dolphin(Canvas c){
        int back=0xff587fa3;
        shape(-43,14,-52,8,-62,8,-68,12,-59,15,-54,19,-55,27,-52,33,-46,28,-43,20);form(c,back,2.4f,1.1f);
        shape(16,5,12,14,2,23,-2,22,2,14,3,5);form(c,0xff44688a,2,1);
        shape(8,-16,-2,-24,-13,-30,-17,-29,-13,-22,-12,-13);form(c,back,2.4f,1.1f);
        dolphinShape();form(c,back,6,1.2f);
        // The light belly and the paler flank.
        Path body=new Path(path);c.save();c.clipPath(body);
        soft(2.4f);p.setShader(null);p.setColor(tone(0x99a8c8dc));shape(46,5,28,0,4,-3,-20,2,-40,14,-20,16,10,18,40,18);c.drawPath(path,p);
        soft(1.2f);p.setColor(tone(0xfff2f6f4));shape(58,13,44,10,30,5.4f,8,3.6f,-14,4.4f,-34,11,-20,18,10,20,44,20);c.drawPath(path,p);soft(0);
        glow(c,18,-13,13,0x99e8f6ff);glow(c,-6,-11,10,0x66e8f6ff);c.restore();
        shape(27,7,24,17,14,27,10,26,13,17,16,7);form(c,back,2.2f,1);
        // A smile, a bright eye, and the brow of the beak.
        curve(c,55,10.6f,47,11.4f,37.5f,6,mix(tone(back),INK,.75f),1.2f);curve(c,46.4f,3,44,-.4f,42.6f,-2.4f,mix(tone(back),INK,.4f),.9f);
        p.setColor(0xff14202a);c.drawCircle(35.4f,1.2f,2.3f,p);p.setColor(0xffffffff);c.drawCircle(34.7f,.4f,.9f,p);curve(c,31.6f,.6f,34.6f,-2.8f,39,.2f,mix(tone(back),INK,.6f),.8f);
        curve(c,18,-15.4f,8,-17,-6,-14.4f,0xbbffffff,1.4f);
    }
    /** Water thrown up from 0,0: about 100 wide and 75 high. */
    void spray(Canvas c,int seed){
        for(int coat=0;coat<2;coat++)for(int i=0;i<9;i++){
            float a=(float)Math.toRadians(-160+i*17.5f),h=(30+noise(i+seed)*34)*(1-Math.abs(i-4)*.08f),x=(i-4)*4.4f,ex=x+h*(float)Math.cos(a)*.9f,ey=h*(float)Math.sin(a);
            path.rewind();path.moveTo(x-4.6f,2);path.quadTo(x-3+(ex-x)*.3f,ey*.7f,ex,ey);path.quadTo(x+4+(ex-x)*.5f,ey*.5f,x+4.6f,2);path.close();
            p.setShader(null);if(coat==0){soft(1);p.setColor(tone(0xbb9fdcec));}else{c.save();c.scale(.82f,.84f);p.setColor(tone(0xeef8ffff));}c.drawPath(path,p);soft(0);if(coat==1)c.restore();
        }
        for(int i=0;i<22;i++){float a=(float)Math.toRadians(-165+noise(i+seed*3)*150),r=34+noise(i*3+seed)*40;p.setColor(tone(i%3==0?0xffbfe8f2:0xffffffff));c.drawCircle(r*.72f*(float)Math.cos(a),r*(float)Math.sin(a)*.94f,.9f+noise(i+50)*1.7f,p);}
        soft(1.4f);p.setColor(tone(0xddf4fdff));for(int i=0;i<7;i++){box.set(-34+i*9,-5+i%2*2,-20+i*10,4);c.drawOval(box,p);}soft(0);
    }

    // ---- the furnished hut

    /** What of the furniture is seen from outside; the hut itself is the item 10, 195 wide and with its foot at 0. */
    private void outside(Canvas c,int bits){
        if((bits&BED)!=0){
            // The bedding airs on a rail.
            shade(c,-70,-3,17,4);cane(c,-85,-1,-85,-38,2.8f,0xffb99a4c,.8f);cane(c,-55,-3,-55,-40,2.8f,0xffb99a4c,.8f);
            shape(-81,-39,-70,-40,-59,-40,-58,-26,-59.4f,-11,-70,-9.6f,-81,-9,-82,-24);form(c,0xffc9503a,2.4f,.8f);
            c.save();c.clipPath(path);for(int i=0;i<4;i++){line(c,-84,-33+i*7,-56,-34+i*7,i%2==0?0xffedd5a0:0xff7c2a1a,2);}for(int i=0;i<3;i++){soft(.8f);curve(c,-77+i*7,-40,-78+i*7,-24,-76.6f+i*7,-8,0x66401008,1.3f);soft(0);}c.restore();
            cane(c,-88,-38.6f,-52,-40,2.8f,0xffd8bd6e,.8f);
        }
        if((bits&RUG)!=0){
            shade(c,-24,-9.6f,16,3.6f);
            path.rewind();path.moveTo(-34,-15.6f);path.lineTo(-10,-15.6f);path.lineTo(-7,-5);path.lineTo(-39,-5);path.close();edge=path;form(c,0xffb8432a,1.4f,.8f);
            c.save();c.clipPath(path);line(c,-40,-13,-4,-13,0xffedd5a0,1.4f);line(c,-40,-7.6f,-4,-7.6f,0xffedd5a0,1.6f);for(int i=0;i<7;i++)line(c,-37+i*5,-10.4f,-34.4f+i*5,-10.4f,0xffe8b84c,1.7f);c.restore();
            for(int i=0;i<12;i++)line(c,-38+i*2.75f,-4.6f,-38.4f+i*2.8f,-2.8f,0xffd8b46c,.8f);
        }
        if((bits&TROPHY)!=0){
            c.save();c.translate(-22,-83);c.scale(.27f,.27f);bold=2;horns(c);bold=1;c.restore();
            for(int i=0;i<6;i++){float x=-34+i*4.8f,y=-74.6f+(i-2.5f)*(i-2.5f)*-.5f+3;p.setColor(0xff4a2d1a);c.drawCircle(x,y,2,p);p.setColor(i%2==0?0xfffff2e0:0xffe8a080);c.drawCircle(x,y,1.5f,p);}
        }
        if((bits&SHELF)!=0){
            // On the side wall, which runs back to the right.
            c.save();c.translate(31,-42);c.skew(0,-.24f);
            for(int i=0;i<2;i++)line(c,-9+i*17,1,-9+i*17,6,0xff4a2a14,1.8f);
            path.rewind();path.addRect(-13,-1,13,1.8f,Path.Direction.CW);edge=path;form(c,0xffcf9450,.8f,.7f);
            c.save();c.translate(-7,-1);c.scale(.17f,.17f);bold=2.6f;jar(c,0xffb8623a);c.translate(43,0);c.scale(.8f,.8f);jar(c,0xff4f8a86);c.translate(42,0);c.scale(.9f,.8f);jar(c,0xffd0a050);bold=1;c.restore();c.restore();
        }
        if((bits&TABLE)!=0){
            shade(c,69,-2,17,4);
            for(int i=0;i<4;i++)wood(c,58+i%2*20+i/2*3,-15,57+i%2*22+i/2*3,i<2?-4:-1,2.6f,0xff7a4c24);
            path.rewind();path.moveTo(56,-20);path.lineTo(80,-20);path.lineTo(85,-13);path.lineTo(53,-13);path.close();edge=path;form(c,0xffcf9450,1.2f,.8f);line(c,55,-16.6f,83,-16.6f,0x66502c10,.7f);
            c.save();c.translate(64,-15.6f);c.scale(.2f,.2f);bold=2.4f;bowl(c);bold=1;c.restore();
            c.save();c.translate(77,-15.6f);c.scale(.13f,.13f);bold=3;jar(c,0xffb8623a);bold=1;c.restore();
        }
        if((bits&LANTERN)!=0){
            line(c,-3,-76,4,-74.6f,INK,2.6f);line(c,-3,-76,4,-74.6f,0xff8a5a30,1.4f);
            c.save();c.translate(3,-75);c.scale(.36f,.36f);bold=2;lamp(c,true);bold=1;c.restore();
        }
    }
    /** His lantern of the map, hanging from 0,0: dark iron about a round glass, 44 wide and 74 high. */
    void lamp(Canvas c,boolean lit){
        int iron=0xff7c7468,dark=tone(0xff241c16);
        path.rewind();path.moveTo(-15,30);path.cubicTo(-17,10,-10,1,0,1);path.cubicTo(10,1,17,10,15,30);stroke(c,path,dark,3);stroke(c,path,tone(0xffa39a8a),1.2f);
        for(int side=-1;side<2;side+=2){path.rewind();path.moveTo(side*6,24);path.cubicTo(side*17,21,side*18,32,side*17,44);path.quadTo(side*17,60,side*14,66);stroke(c,path,dark,5);stroke(c,path,tone(iron),3);curve(c,side*16-1,30,side*17-1,44,side*15-1,58,tone(0xffb8ae9c),.9f);}
        path.rewind();path.addRoundRect(-6,9,6,16,2,2,Path.Direction.CW);edge=path;form(c,iron,2,1.2f);
        shape(-5,15,5,15,9,21,8,29,-8,29,-9,21);form(c,iron,2.6f,1.2f);line(c,-8,22,8,22,dark,1.4f);
        path.rewind();path.moveTo(-8,29);path.cubicTo(-15,38,-14,48,-9,57);path.lineTo(9,57);path.cubicTo(14,48,15,38,8,29);path.close();Path pane=new Path(path);
        if(lit){shader(new RadialGradient(0,45,22,new int[]{0xfffffbdc,0xffffd56a,0xffd8812a},new float[]{0,.42f,1},Shader.TileMode.CLAMP));c.drawPath(pane,p);p.setShader(null);fire(c,0,55,8,18,1.2f);}
        else{p.setShader(null);p.setColor(tone(0xff8a948e));c.drawPath(pane,p);}
        stroke(c,pane,dark,2*bold);curve(c,-11,34,0,46,11,52,dark,1.3f);curve(c,11,34,0,46,-11,52,dark,1.3f);soft(.8f);line(c,-8,36,-9,46,0xbbffffff,2);soft(0);
        path.rewind();path.addRoundRect(-12,56,12,61,2,2,Path.Direction.CW);edge=path;form(c,iron,2,1.2f);path.rewind();path.moveTo(-14,61);path.lineTo(14,61);path.quadTo(19,66,18,74);path.lineTo(-18,74);path.quadTo(-19,66,-14,61);path.close();edge=path;form(c,0xff6e6659,3,1.2f);line(c,-12,67,12,67,tone(0xffb8ae9c),1);
    }
    /** The horns of the old buck on a board: about 90 wide, 0,0 is the middle. */
    void horns(Canvas c){
        shape(-19,-14,0,-22,19,-14,16,10,0,24,-16,10);form(c,0xff8a5630,4,1.4f);
        for(int side=-1;side<2;side+=2){
            tube(side*7,-6,11,side*22,-22,9.6f,side*41,-20,7,side*46,-3,4,side*39,6,1.6f);Path horn=new Path(path);form(c,0xffcbb591,3,1.4f);
            c.save();c.clipPath(horn);for(int i=0;i<8;i++){float t=i/8f,x=side*(12+t*34),y=-13-14*(float)Math.sin(t*2.6f);line(c,x-side*2,y-8,x+side*2,y+8,tone(0x88604428),1.8f);}c.restore();
        }
        shape(-10,-10,0,-13,10,-10,8,2,0,9,-8,2);form(c,0xfff0e4c8,2.4f,1.3f);
    }
    /** A clay jar: its foot at 0,0, about 40 wide and 52 high. */
    void jar(Canvas c,int color){
        shape(-12,0,-20,-18,-15,-34,-8,-41,-9,-48,9,-48,8,-41,15,-34,20,-18,12,0);Path body=new Path(path);form(c,color,5,1.3f);
        c.save();c.clipPath(body);line(c,-24,-27,24,-27,mix(tone(color),INK,.45f),2);line(c,-24,-15,24,-15,mix(tone(color),INK,.45f),2);for(int i=0;i<7;i++)line(c,-20+i*6.4f,-23,-17+i*6.4f,-19,tone(0xffedd5a0),2);c.restore();
        box.set(-10,-51.6f,10,-45.4f);p.setColor(mix(tone(color),INK,.72f));c.drawOval(box,p);box.inset(2,1.3f);p.setColor(mix(tone(color),INK,.86f));c.drawOval(box,p);curve(c,-8,-50,0,-52.6f,8,-50,lit(tone(color),.6f),1.3f);
    }
    /** A bowl with fruit: about 74 wide and 44 high. */
    void bowl(Canvas c){
        shape(-4,-24,10,-34,25,-28,24,-14,4,-12);form(c,0xffe8842e,4,1.3f);shape(-26,-22,-14,-32,1,-27,2,-14,-22,-12);form(c,0xffcf4a2c,4,1.3f);
        for(int i=0;i<3;i++){path.rewind();path.moveTo(-28+i*5,-36+i*4);path.quadTo(-10+i*2,-20+i*3,16+i*3,-32+i*4);path.quadTo(-6+i*2,-34+i*5,-22+i*5,-40+i*4);path.close();edge=path;form(c,0xfff2c437,2,1.2f);}
        shape(-37,-19,-28,-5,-12,0,12,0,28,-5,37,-19,0,-14);form(c,0xff9a6434,4,1.4f);curve(c,-34,-15,0,-8,34,-15,lit(tone(0xff9a6434),.5f),1.6f);curve(c,-27,-7,0,-2,27,-7,tone(0x66401c08),1.6f);
    }
    /** Robinson's hut from the front, a warm light in its door: 116 wide and 104 high, its foot at 0. */
    private void cabin(Canvas c){
        path.rewind();path.moveTo(-40,0);path.lineTo(-40,-48);path.lineTo(0,-82);path.lineTo(40,-48);path.lineTo(40,0);path.close();edge=path;form(c,0xff9a5d2c,3,1.4f);
        c.save();c.clipPath(path);for(int i=0;i<9;i++){float y=-4-i*9.4f;line(c,-44,y,44,y,0x885a2e10,2);line(c,-44,y-2.4f,44,y-2.4f,0x44ffd9a0,1.2f);}c.restore();
        path.rewind();path.moveTo(-14,0);path.lineTo(-14,-44);path.lineTo(14,-44);path.lineTo(14,0);path.close();shader(new RadialGradient(2,-24,40,new int[]{0xffffd87a,0xffd87a2a,0xff4a2410},new float[]{0,.45f,1},Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);stroke(c,path,INK,1.6f);
        for(int side=-1;side<2;side+=2){wood(c,side*17,1,side*17,-47,6.4f,0xffb97a40);wood(c,side*39,2,side*39,-50,7.4f,0xffa9682f);}
        wood(c,-22,-48,22,-48.6f,6.4f,0xffcf9450);
        for(int row=0;row<5;row++)for(int side=-1;side<2;side+=2)for(int i=0;i<2;i++){
            float t=row/5f+i*.09f,x=side*(50-t*50),y=-38-t*50;leaf(c,x-side*4,y-12,side<0?118-i*16:62+i*16,25,9,mix((row+i)%2==0?0xffd8ab58:0xffb98a3e,0xfff0d08a,noise(row*3+i)*.4f),.9f);
        }
        for(int i=-2;i<3;i++)leaf(c,i*2,-98,90-i*24,22,8,i%2==0?0xffe0b868:0xffc4974a,.9f);
        wood(c,-9,-86,7,-103,4.6f,0xff9a6434);wood(c,9,-86,-7,-103,4.6f,0xffb97a40);
    }

    // ---- icons, 240 by 240 round 0,0, and medals

    private void paintIcon(Canvas c,int kind,boolean second){
        switch(kind){
            case SHE->{c.translate(-6,8);shade(c,4,24,86,36);c.scale(3.15f,3.15f);dots=3.15f;turtle(c,28,.72f,0,false);}
            case NEST->{
                c.translate(0,98);c.scale(3.15f,3.15f);
                if(!second){
                    mound(c,false);c.translate(0,-16);
                    for(int i=0;i<5;i++){float x=new float[]{-9,9,0,-5,6}[i],y=new float[]{-7,-7,-13,0,0}[i];shape(x-6,y,x-4.4f,y-5.4f,x,y-7,x+4.4f,y-5.4f,x+6,y,x+4.4f,y+4.6f,x,y+6,x-4.4f,y+4.6f);form(c,0xfffaf2e0,2,.8f);}
                    drift(c,-11,8,14,6);drift(c,11,9,15,6);
                }else{
                    mound(c,true);dots=2;
                    c.save();c.translate(-1,-23);c.scale(.62f,.62f);turtle(c,55,.72f,1,true);c.restore();c.save();c.translate(19,-7);c.scale(.5f,.5f);turtle(c,30,.72f,-1,true);c.restore();c.save();c.translate(-19,-9);c.scale(.5f,.5f);turtle(c,120,.72f,1,true);c.restore();
                }
            }
            case LETTER->{c.translate(6,84);shade(c,4,4,92,18);c.save();c.translate(-34,0);c.rotate(30);c.scale(1.9f,1.9f);glass(c,1.25f,true);c.restore();drift(c,-32,4,66,30);drift(c,44,12,54,15);glint(c,78,-92,17,0);glint(c,56,-70,9,20);}
            case BROKEN->{
                c.save();c.translate(-98,-52);c.rotate(30);c.scale(2.3f,2.6f);oar(c,1);c.restore();c.save();c.translate(-104,102);c.rotate(-44);c.scale(2.4f,2.6f);oar(c,2);c.restore();
                rope(c,8,-30,66,10,104,66,98,106,70,86,36,48,44,34,72,58,104,96,108);
            }
            case CANOE->{c.translate(0,24);shade(c,0,12,92,20);c.save();c.scale(1.72f,1.72f);dots=1.72f;canoe(c,-26,.34f,!second,false);canoe(c,-26,.34f,!second,true);c.restore();if(!second){c.scale(2,2);weed(c,-6,4,1.4f);}}
            case HOME->{c.translate(0,96);shade(c,0,0,84,14);c.scale(1.78f,1.78f);cabin(c);c.translate(31,-50);c.scale(.52f,.52f);glow(c,0,44,56,0x99ffc050);bold=1.5f;lamp(c,true);}
            default->emblem(c);
        }
        bold=1;dots=0;
    }
    /** The task of the day: the morning sun behind a red pennant. */
    private void emblem(Canvas c){
        for(int i=0;i<16;i++){c.save();c.translate(0,4);c.rotate(i*22.5f);float far=i%2==0?-112:-94;shape(-13,-62,-8,-80,0,far,8,-80,13,-62,0,-54);form(c,i%2==0?0xffffc83a:0xfff08a2a,4,2.4f);c.restore();}
        path.rewind();path.addCircle(0,4,68,Path.Direction.CW);edge=path;form(c,0xffffcf45,16,2.6f);glow(c,-22,-22,50,0xccfff8d0);
        cane(c,-30,112,-30,-66,11,0xffd8bd6e,2);
        path.rewind();path.moveTo(-26,-60);path.cubicTo(4,-76,22,-44,78,-40);path.cubicTo(44,-24,26,2,-26,2);path.close();edge=path;form(c,0xffd8432f,10,2.6f);
        c.save();c.clipPath(path);soft(3);curve(c,2,-70,14,-34,0,6,0x66701a10,8);curve(c,22,-60,34,-34,24,0,0x55ffd0a0,7);soft(0);c.restore();
        // A star for what was done.
        path.rewind();for(int i=0;i<10;i++){float r=i%2==0?15:6.6f,a=-96+i*36,x=round(-1,r,a,true),y=round(-30,r,a,false);if(i==0)path.moveTo(x,y);else path.lineTo(x,y);}path.close();edge=path;form(c,0xffffe9a0,3,1.6f);
        path.rewind();path.addCircle(-30,-70,8,Path.Direction.CW);edge=path;form(c,0xffe8b84c,4,2);
        rope(c,5,-37,-52,-30,-48,-23,-52);rope(c,5,-37,-4,-30,0,-23,-4);
    }
    private Bitmap paintMedal(int medal,boolean earned){
        Bitmap picture=blank(MEDAL,MEDAL);medal(new Canvas(picture),medal);
        if(earned)return picture;
        // Not yet: the same thing, grey and faint.
        Bitmap faint=blank(MEDAL,MEDAL);ColorMatrix grey=new ColorMatrix();grey.setSaturation(.06f);
        Paint pale=new Paint(Paint.FILTER_BITMAP_FLAG);pale.setColorFilter(new ColorMatrixColorFilter(grey));pale.setAlpha(120);
        new Canvas(faint).drawBitmap(picture,0,0,pale);picture.recycle();return faint;
    }
    /** The bronze and the wood are those of HomesteadArt. */
    private void medal(Canvas c,int medal){
        int ink=0xff2b1c11;plain();
        c.translate(MEDAL/2f,MEDAL/2f);p.setShader(null);p.setColor(0x55140c06);c.drawCircle(1,5,97,p);p.setColor(ink);c.drawCircle(0,0,98,p);
        shader(new LinearGradient(-60,-90,60,90,new int[]{0xfffff0b4,0xffd79a3c,0xff8a531d,0xffe2ad56},new float[]{0,.38f,.78f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,95,p);p.setShader(null);
        for(int i=0;i<36;i++){c.save();c.rotate(i*10);line(c,0,-93,0,-85,0x996a3c12,3);line(c,2,-93,2,-85,0x77fff0c0,1.6f);c.restore();}
        p.setColor(ink);c.drawCircle(0,0,82,p);
        shader(new RadialGradient(-22,-30,120,new int[]{0xffc58a4e,0xff93592b,0xff54301a},new float[]{0,.55f,1},Shader.TileMode.CLAMP));c.drawCircle(0,0,79,p);p.setShader(null);
        path.rewind();path.addCircle(0,0,79,Path.Direction.CW);c.save();c.clipPath(path);
        for(int i=0;i<9;i++){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(i%2==0?2.4f:1.4f);p.setColor(0x443a1d0c);box.set(-30-i*15,-150-i*11,54+i*16,-10+i*17);c.drawOval(box,p);}
        p.setStrokeWidth(9);p.setColor(0x55200f06);c.drawCircle(0,3,78,p);p.setStyle(Paint.Style.FILL);
        bold=2.2f;
        switch(medal){
            case 16->{waves(c,28,0);c.save();c.translate(4,-10);c.scale(1.02f,1.02f);c.rotate(-8);dolphin(c);c.restore();waves(c,36,1);}
            case 17->{c.save();c.translate(-30,43);c.rotate(33);c.scale(1.08f,1.08f);glass(c,1.4f,true);c.restore();waves(c,34,1);}
            case 18->{waves(c,14,0);c.save();c.translate(0,20);c.scale(1.06f,1.06f);bold=1.8f;dots=1.06f;canoe(c,-14,.3f,false,false);canoe(c,-14,.3f,false,true);c.restore();waves(c,36,1);}
            default->{shade(c,0,45,56,8);c.translate(0,46);glow(c,0,-40,66,0x66ffb84a);c.scale(1.0f,1.0f);bold=1.8f;cabin(c);c.translate(27,-42);c.scale(.44f,.44f);bold=2.6f;lamp(c,true);}
        }
        c.restore();bold=1;dots=0;
    }
    /** Two or three rows of waves, as under the rafts of the other medals. */
    private void waves(Canvas c,float y,int more){
        for(int i=0;i<2+more;i++){Path wave=new Path();wave.moveTo(-70,y+i*12);for(int k=0;k<6;k++)wave.quadTo(-58+k*24+i*6,y-10+i*12,-46+k*24+i*6,y+i*12);stroke(c,wave,0xff2b1c11,8.6f);stroke(c,wave,i==0?0xff9fe0ea:i==1?0xff4fa6bd:0xff2c7a94,5.6f);}
    }
}
