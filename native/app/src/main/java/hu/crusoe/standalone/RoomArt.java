package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;

/**
 * The hut from the inside in 2D. See native/planning/LIVING_SEA.md.
 * The pieces are painted once by RoomPieces. A frame puts them down in the order of their depth and lays one small
 * picture of the light over all of it, so nothing is made while he walks about.
 */
class RoomArt extends RoomPieces {
    /** Measures of the room for one dot of the light. */
    private static final float SPOT=20;
    private static final int CHEST=6,GUEST=7,HERO=8;
    /** Middle of what a window or the door lights on the floor, and which way it looks out. North, east, south, south, west, the door. */
    private static final float[][] LIGHTS={{250,20,0,-1,70},{690,205,1,0,78},{150,400,0,1,80},{550,400,0,1,80},{10,205,-1,0,78},{350,405,0,1,92}};

    private Piece shell,front,chest;
    private final Piece[] things=new Piece[HutRoom.TROPHIES*4+8],guests=new Piece[4];
    private int letters=-1,medals=-1,keeps=-1;
    private Bitmap view,patches,beams,light,halo,around;
    private int step=-1,stage,wide,high,here=-1;
    /** What lets nothing in: 1 the shutters, 2 the door. */
    private int closed;
    private float[] base;
    private int[] dots;
    private float litX=-1e9f,litY;
    private int lamps=-1;
    private final Paint print=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),over=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final PorterDuffColorFilter good=new PorterDuffColorFilter(0x5a58e070,PorterDuff.Mode.SRC_ATOP),bad=new PorterDuffColorFilter(0x70f04a34,PorterDuff.Mode.SRC_ATOP);
    private final Path west=new Path(),east=new Path(),shores=new Path(),sands=new Path();
    private final int[] order=new int[9];
    private final float[] depth=new float[9];
    private int guest=-1,looked=-1;
    private boolean shining;

    RoomArt(RoomWorld world){
        super(world);
        over.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));
        for(int side=-1;side<2;side+=2){float[] q=hole(side);Path to=side<0?west:east;to.moveTo(q[0],q[1]-3);to.lineTo(q[2],q[3]+4);to.lineTo(q[4],q[5]-3);to.lineTo(q[6],q[7]-4);to.close();
            band(shores,side,50,86);band(sands,side,50,64);}
    }

    /** A strip of what a side window shows, from low to high. */
    private static void band(Path to,int side,float low,float high){
        float at=side<0?0:FAR,a=at+side*LEAN*low/WALL,b=at+side*LEAN*high/WALL;to.moveTo(a,166-low);to.lineTo(b,166-high);to.lineTo(b,244-high);to.lineTo(a,244-low);to.close();
    }
    /** Units of the screen for one measure of the room, and where its north wall stands. */
    static float size(float width,float height){return Math.min(width/8.7f,height/7.3f)/100;}
    static float top(float height,float width){return height*(height>width?.455f:.5f)-104*size(width,height);}

    void draw(Canvas c,HutRoom room,GameEngine game,float width,float height,float clock,Runnable hero){
        float s=size(width,height),left=width/2-FAR/2*s,top=top(height,width);
        prepare(game,width,height,s,left,top);
        print.setAlpha(255);box.set(0,0,width,height);c.drawBitmap(around,null,box,print);
        int turn=(int)(clock*2);if(turn!=looked){looked=turn;guest=room.guest();}
        boolean lit=room.lit();shining=lit;int lamp=game.exposure.lamp(),held=room.held();
        c.save();c.translate(left,top);c.scale(s,s);
        put(c,shell,0,0);
        views(c,game,clock);
        print.setAlpha(255);box.set(0,0,FAR,NEAR);c.drawBitmap(patches,null,box,print);
        // What lies on the floor and hangs on the walls behind him.
        if(shown(game,HutRoom.RUG,held))thing(c,room,HutRoom.RUG);
        int trophies=shown(game,HutRoom.TROPHIES,held)?room.place(HutRoom.TROPHIES)&3:-1;
        if(trophies>=0&&trophies!=2)thing(c,room,HutRoom.TROPHIES);
        boolean fits=held>=0&&room.fits();
        if(held==HutRoom.RUG||held==HutRoom.TROPHIES&&(room.place(held)&3)!=2)ghost(c,room,held,fits,clock);
        sort(c,room,game,held,fits,clock,hero);
        if(trophies==2){put(c,front,0,0);thing(c,room,HutRoom.TROPHIES);}
        else{put(c,front,0,0);if(held==HutRoom.TROPHIES&&(room.place(held)&3)==2)ghost(c,room,held,fits,clock);}
        c.restore();
        light(c,room,game,width,height,s,left,top,lit,lamp);
        c.save();c.translate(left,top);c.scale(s,s);
        glows(c,room,game,clock,lit,lamp);
        c.restore();
    }
    private static boolean shown(GameEngine game,int thing,int held){return game.homestead.hut.has(thing)&&thing!=held;}
    private void put(Canvas c,Piece piece,float x,float y){box.set(piece.left+x,piece.top+y,piece.left+x+piece.wide,piece.top+y+piece.high);c.drawBitmap(piece.picture,null,box,print);}

    // ---- made only when something has changed

    private void prepare(GameEngine game,float width,float height,float s,float left,float top){
        if(shell==null){shell=shell();front=front();chest=chest();
            halo=blank(128,128);glow(new Canvas(halo),64,64,64,0xb4ffb44a);
            view=blank(Math.round(VIEW_W*2.4f),Math.round(VIEW_H*2.4f));patches=blank(350,205);beams=blank(350,300);}
        int mail=Math.min(10,game.homestead.sea.letters()),won=game.homestead.medals.count();
        if(mail!=letters){letters=mail;for(int i=0;i<4;i++)things[HutRoom.SHELF*4+i]=null;}
        if(won!=medals){medals=won;for(int i=0;i<4;i++)things[HutRoom.TROPHIES*4+i]=null;}
        int kept=Keepsakes.of(game.homestead.medals);
        if(kept!=keeps){keeps=kept;for(int i=0;i<4;i++)things[HutRoom.SHELF*4+i]=things[HutRoom.TROPHIES*4+i]=null;}
        HutRoom room=game.homestead.room;closed=(room.shutters()?1:0)+(room.shut()?2:0);
        int now=closed*8192+(int)(game.hour*12)*8+game.weather(),w=(int)Math.ceil(width/s/SPOT)+1,h=(int)Math.ceil(height/s/SPOT)+1;
        boolean sized=w!=wide||h!=high||light==null;
        int tile=home(game,game.homestead.hut);
        if(sized||tile!=here){here=tile;around=world.around(game,tile,width,height,s,left,top,-72,-WALL,FAR+72,NEAR+62);}
        if(sized){
            wide=w;high=h;light=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);base=new float[w*h*3];dots=new int[w*h];
        }
        // As the day goes on, a frame repaints only one of the three.
        boolean all=sized||now!=step&&now!=step+8;
        if(now!=step){step=now;stage=3;}
        if(all||stage==3)view(view,game.hour,game.weather());
        if(all||stage==2)shafts(game.hour,game.weather());
        if(all||stage==1){day(game.hour,game.weather(),left/s,top/s);lamps=-1;}
        stage=all?0:Math.max(0,stage-1);
    }
    /** Its tile, or his own while the map does not know of it. */
    static int home(GameEngine game,Hut hut){return hut.tile()>=0?hut.tile():(int)game.y*180+(int)game.x;}
    private Piece piece(int thing,int turn){
        int cell=thing*4+turn;
        if(things[cell]==null)things[cell]=thing(thing,turn,letters,medals,keeps);
        return things[cell];
    }
    private static boolean wet(int weather){return weather==WeatherSystem.RAIN||weather==WeatherSystem.STORM;}
    private static boolean grey(int weather){return wet(weather)||weather==WeatherSystem.FOG;}
    /** Where the sun or the moon sends the light of that window, and how strong it is. */
    private final float[] shaft=new float[4],falls=new float[LIGHTS.length*4];
    private void shaft(float[] window,float hour,int weather){
        float night=Exposure.darkness(hour),h=night>.5f?(hour+12)%24:hour;double way=Math.PI*Math.max(0,Math.min(1,(h-6)/12));
        float sx=(float)Math.cos(way),sy=.35f+.65f*(float)Math.sin(way),facing=sx*window[2]+sy*window[3];
        float clear=grey(weather)?0:weather==WeatherSystem.CLOUDY?.45f:1,strong=Math.max(0,Math.min(1,facing*1.5f))*clear;
        // Without the sun in it a window still gives the light of the sky.
        shaft[0]=window[0]-(window[2]*.4f+sx*strong)*140;shaft[1]=window[1]-(window[3]*.45f+sy*strong)*118;shaft[2]=.20f+.80f*strong;shaft[3]=strong;
        shaft[2]*=1-.55f*night;
    }
    private boolean open(int window){return (closed&(window==5?2:1))==0;}
    private static int sunlight(float hour,int weather){
        return mix(mix(grey(weather)?0xffc8d8e0:0xfffff0c4,0xffffc684,gold(hour)*(grey(weather)?.2f:1)),0xff9cbcff,Exposure.darkness(hour));
    }
    /** The bright places on the floor, and faint beams in the air above them. */
    private void shafts(float hour,int weather){
        Canvas floor=new Canvas(patches),air=new Canvas(beams);patches.eraseColor(0);beams.eraseColor(0);
        floor.scale(.5f,.5f);air.scale(.5f,.5f);air.translate(0,190);plain();int color=sunlight(hour,weather)&0xffffff;
        for(int i=0;i<LIGHTS.length;i++){
            if(!open(i))continue;
            float[] w=LIGHTS[i];shaft(w,hour,weather);
            float x=shaft[0],y=shaft[1],half=w[4]/2,deep=i==5?70:44+18*shaft[3];boolean side=w[2]!=0;
            float tilt=side?(y-w[1])*.4f:(x-w[0])*.42f;
            path.rewind();
            if(side){path.moveTo(x-deep,y-half*.82f+tilt);path.lineTo(x+deep,y-half*.82f-tilt);path.lineTo(x+deep,y+half*.82f-tilt);path.lineTo(x-deep,y+half*.82f+tilt);}
            else{float d=w[3]<0?1:-1;path.moveTo(x-half-tilt,y-d*deep*.7f);path.lineTo(x+half-tilt,y-d*deep*.7f);path.lineTo(x+half+tilt,y+d*deep*.7f);path.lineTo(x-half+tilt,y+d*deep*.7f);}
            path.close();soft(10-6*shaft[3]);p.setShader(null);p.setColor((int)(190*shaft[2])<<24|color);floor.drawPath(path,p);soft(0);
            if(shaft[3]<.25f||w[3]>0)continue;
            // Only the far windows have their beam before us.
            float wx=i==0?250:side&&w[2]>0?726:-26,wy=i==0?-113:115,wh=30;
            path.rewind();path.moveTo(wx-(side?4:30),wy-wh);path.lineTo(wx+(side?4:30),wy-wh);path.lineTo(x+half,y);path.lineTo(x-half,y+20);path.close();
            soft(7);p.setColor((int)(54*shaft[3])<<24|color);air.drawPath(path,p);soft(0);
        }
    }
    /** The light of the day in and around the hut, without any lamp. */
    private void day(float hour,int weather,float left,float top){
        float night=Exposure.darkness(hour),gold=gold(hour)*(grey(weather)?.2f:1),grey=weather==WeatherSystem.STORM?.8f:grey(weather)?.62f:weather==WeatherSystem.CLOUDY?.22f:0;
        float r=blend(blend(.80f,.56f,grey),.76f,gold),g=blend(blend(.76f,.60f,grey),.63f,gold),b=blend(blend(.70f,.66f,grey),.52f,gold);
        r=blend(r,.25f,night);g=blend(g,.30f,night);b=blend(b,.50f,night);
        int sky=sunlight(hour,weather);float sr=(sky>>16&255)/255f,sg=(sky>>8&255)/255f,sb=(sky&255)/255f,power=(1-.62f*grey)*(1-.45f*night)*.62f;
        for(int i=0;i<LIGHTS.length;i++){shaft(LIGHTS[i],hour,weather);System.arraycopy(shaft,0,falls,i*4,3);if(!open(i))falls[i*4+2]=0;}
        float shaded=1-((closed&1)!=0?.34f:0)-((closed&2)!=0?.08f:0);
        for(int j=0,k=0;j<high;j++)for(int i=0;i<wide;i++,k+=3){
            float x=(i+.5f)*SPOT-left,y=(j+.5f)*SPOT-top,add=0;
            for(int l=0;l<falls.length;l+=4){float dx=(x-falls[l])/150,dy=(y-falls[l+1])/115,away=dx*dx+dy*dy;if(away<7)add+=falls[l+2]*(float)Math.exp(-away);}
            // Outside the walls it is the open sky; further off it is a little darker, for the eye to stay in the room.
            float out=Math.max(Math.max(-60-x,x-FAR-60),Math.max(-196-y,y-NEAR-44)),far=out<=0?1:1.16f*Math.max(.72f,1-out/1300),in=out<=0?1:.4f,pale=out<=0?0:night;
            add*=power*in;
            if(out<=0)far=shaded;
            base[k]=(r+add*sr)*far*(1+.36f*pale);base[k+1]=(g+add*sg)*far*(1+.14f*pale);base[k+2]=(b+add*sb)*far*(1-.10f*pale);
        }
    }
    private static float blend(float a,float b,float t){return a+(b-a)*t;}

    // ---- every frame

    /** Sky, sea and rain where the walls are open. */
    private void views(Canvas c,GameEngine game,float clock){
        print.setAlpha(255);box.set(VIEW_L,VIEW_T,VIEW_L+VIEW_W,VIEW_T+VIEW_H);c.drawBitmap(view,null,box,print);
        int weather=game.weather();float night=Exposure.darkness(game.hour),gold=gold(game.hour)*(grey(weather)?.2f:1);
        p.setShader(null);p.setColor(mix(mix(grey(weather)?0xffa8b6bc:0xffb8e6f0,0xffffb878,gold),0xff5a78b8,night));c.drawPath(west,p);c.drawPath(east,p);
        p.setColor(mix(mix(grey(weather)?0xff7c9aa2:0xff48b4cc,0xffc88a80,gold),0xff3a5a96,night));c.drawPath(shores,p);
        p.setColor(mix(mix(grey(weather)?0xffc0b28c:0xffeed49a,0xffe0a070,gold),0xff6274a4,night));c.drawPath(sands,p);
        for(int side=-1;side<2;side+=2){
            c.save();c.clipPath(side<0?west:east);world.sprite(c,RoomWorld.PALM,side<0?-27:FAR+27,196,62,96,null);c.restore();
        }
        if((closed&1)!=0)shutters(c);
        if(!wet(weather))return;
        int color=weather==WeatherSystem.STORM?0xccdcecf4:0x99dcecf4;
        c.save();c.clipRect(VIEW_L,VIEW_T,VIEW_L+VIEW_W,VIEW_T+VIEW_H);
        if((closed&1)==0)for(int i=0;i<14;i++){float t=clock*(1.5f+i%3*.2f)+i*.37f;t-=(float)Math.floor(t);float x=VIEW_L+6+i*31%80-t*14,y=VIEW_T-14+t*100;line(c,x,y,x-3,y+15,color,1.3f);}
        c.restore();
        for(int i=0;i<18;i++){
            float t=clock*(1.3f+i%4*.17f)+i*.29f;int drop=(int)Math.floor(t);t-=drop;float x=190+(i*53+drop*37)%330,y=470+(i*29+drop*17)%46;
            if(t<.7f)line(c,x+(.7f-t)*24,y-(.7f-t)*120,x+(.7f-t)*24+3,y-(.7f-t)*120-17,color,1.6f);
            else{p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.3f);p.setColor((int)((1-t)*500)<<24|0xe6f4fa);float r=(t-.7f)*26;box.set(x-r,y-r*.45f,x+r,y+r*.45f);c.drawOval(box,p);p.setStyle(Paint.Style.FILL);}
        }
    }
    /** The shutters over the three windows he sees from here. */
    private void shutters(Canvas c){
        final int teal=0xff2a8a80,dark=0xff124a45,bar=0xffb98046;
        float l=VIEW_L,t=VIEW_T,r=VIEW_L+VIEW_W,b=VIEW_T+VIEW_H,plank=VIEW_W/6f;
        p.setShader(null);p.setColor(teal);c.drawRect(l,t,r,b,p);
        for(int i=1;i<6;i++)line(c,l+i*plank,t,l+i*plank,b,dark,i==3?3.4f:1.8f);
        for(int i=0;i<2;i++){float y=t+VIEW_H*(.2f+.6f*i);line(c,l+3,y,r-3,y,0xff1d6a62,7);}
        line(c,l-2,(t+b)/2,r+2,(t+b)/2,INK,10);line(c,l-1,(t+b)/2,r+1,(t+b)/2,bar,7);
        p.setShader(null);p.setColor(teal);c.drawPath(west,p);c.drawPath(east,p);
        for(int side=-1;side<2;side+=2){
            float at=side<0?0:FAR,x=at+side*LEAN*52/WALL,far=side*LEAN*76/WALL;
            c.save();c.clipPath(side<0?west:east);
            for(int i=1;i<5;i++)line(c,x,114+i*15.6f,x+far,38+i*15.6f,dark,1.8f);
            for(int i=0;i<2;i++){float q=.22f+.56f*i;line(c,x+far*q,114-76*q,x+far*q,192-76*q,0xff1d6a62,4);}
            line(c,x+far/2,74,x+far/2,156,bar,4);
            c.restore();
        }
    }
    private void thing(Canvas c,HutRoom room,int thing){int at=room.place(thing);put(c,piece(thing,at&3),at/4%HutRoom.WIDE*WIDE,at/4/HutRoom.WIDE*DEEP);}
    /** What he carries, where it would stand. */
    private void ghost(Canvas c,HutRoom room,int thing,boolean fits,float clock){
        int at=room.place(thing),turn=at&3;float x=at/4%HutRoom.WIDE*WIDE,y=at/4/HutRoom.WIDE*DEEP;
        if(thing!=HutRoom.TROPHIES){
            // The cells it takes.
            float l=x,t=y,r=x+WIDE,b=y+DEEP;
            if(thing==HutRoom.RUG){r+=WIDE;b+=DEEP;}else if(thing==HutRoom.BED){if(turn==0)b+=DEEP;else if(turn==2)t-=DEEP;else if(turn==1)l-=WIDE;else r+=WIDE;}
            // Nothing of it reaches out of the room.
            l=Math.max(0,l);t=Math.max(0,t);r=Math.min(FAR,r);b=Math.min(NEAR,b);
            box.set(l+3,t+3,r-3,b-3);p.setShader(null);p.setColor(fits?0x5a7cf08c:0x5aff6a50);c.drawRoundRect(box,10,9,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(fits?0xccb4ffba:0xccffa890);c.drawRoundRect(box,10,9,p);p.setStyle(Paint.Style.FILL);
        }
        print.setColorFilter(fits?good:bad);print.setAlpha(Math.round(208+24*(float)Math.sin(clock*4)));
        c.save();if(thing!=HutRoom.TROPHIES)c.clipRect(-14,-WALL,FAR+14,NEAR+4);
        if(thing==HutRoom.LAMP)lantern(c,x,y,clock);else put(c,piece(thing,turn),x,y);
        c.restore();print.setColorFilter(null);print.setAlpha(255);
    }
    /** It hangs over the middle of its cell and sways a little. */
    private void lantern(Canvas c,float x,float y,float clock){
        c.save();c.translate(x+WIDE/2,y+DEEP/2-262);c.rotate(1.3f*(float)Math.sin(clock*1.1f));put(c,piece(HutRoom.LAMP,shining?1:0),0,0);c.restore();
    }
    /** From the back to the front, with him among them. */
    private void sort(Canvas c,HutRoom room,GameEngine game,int held,boolean fits,float clock,Runnable hero){
        int n=0;
        for(int what=0;what<=HERO;what++){
            float at;
            if(what<=HutRoom.LAMP){if(!game.homestead.hut.has(what))continue;int place=room.place(what),row=place/4/HutRoom.WIDE;at=what==HutRoom.LAMP?row+.5f:what==HutRoom.BED&&(place&3)==0?row+1.9f:what==HutRoom.SHELF&&(place&3)==0?row+.45f:row+.92f;}
            else if(what==CHEST)at=.8f;
            else if(what==GUEST){if(guest<0)continue;at=guest/HutRoom.WIDE+.62f;}
            else if(what==HERO)at=room.y;
            else continue;
            int k=n++;while(k>0&&depth[k-1]>at){depth[k]=depth[k-1];order[k]=order[k-1];k--;}
            depth[k]=at;order[k]=what;
        }
        for(int i=0;i<n;i++){
            int what=order[i];
            if(what==HERO){
                float x=room.x*WIDE,y=room.y*DEEP;print.setAlpha(150);box.set(x-34,y-10,x+34,y+9);p.setShader(null);p.setColor(0x55140a06);c.drawOval(box,p);box.inset(9,3);c.drawOval(box,p);print.setAlpha(255);
                c.save();c.translate(x,y);c.scale(1.46f,1.46f);hero.run();c.restore();
            }else if(what==CHEST)put(c,chest,HutRoom.CHEST%HutRoom.WIDE*WIDE,HutRoom.CHEST/HutRoom.WIDE*DEEP);
            else if(what==GUEST)friday(c,clock);
            else if(what==held)ghost(c,room,what,fits,clock);
            else if(what==HutRoom.LAMP){int at=room.place(what);lantern(c,at/4%HutRoom.WIDE*WIDE,at/4/HutRoom.WIDE*DEEP,clock);}
            else thing(c,room,what);
        }
    }
    private void friday(Canvas c,float clock){
        int col=guest%HutRoom.WIDE;boolean left=col>3;int cell=(left?2:0)+(clock%4.1f<.14f?1:0);
        if(guests[cell]==null)guests[cell]=friday((cell&1)==1,left);
        c.save();c.translate(col*WIDE+(left?64:36),guest/HutRoom.WIDE*DEEP+DEEP*.6f);c.scale(1,1+.008f*(float)Math.sin(clock*1.9f));put(c,guests[cell],0,0);c.restore();
    }
    /** All the light there is, over all that was drawn. */
    private void light(Canvas c,HutRoom room,GameEngine game,float width,float height,float s,float left,float top,boolean lit,int lamp){
        int at=game.homestead.hut.has(HutRoom.LAMP)?room.place(HutRoom.LAMP)/4:0,now=(lit?1+at:0)*4+lamp;
        float x=room.x*WIDE,y=room.y*DEEP;boolean moved=lamp!=Exposure.NO_LIGHT&&Math.abs(x-litX)+Math.abs(y-litY)>2;
        if(now!=lamps||moved){
            lamps=now;litX=x;litY=y;
            float dark=Exposure.darkness(game.hour),ax=(at%HutRoom.WIDE+.5f)*WIDE,ay=(at/HutRoom.WIDE+.5f)*DEEP-40,hang=lit?.35f+.65f*dark:0,hand=lamp==Exposure.NO_LIGHT?0:(lamp==Exposure.TORCH?.92f:.8f)*(.25f+.75f*dark);
            for(int j=0,k=0;j<high;j++)for(int i=0;i<wide;i++,k++){
                float px=(i+.5f)*SPOT-left/s,py=(j+.5f)*SPOT-top/s,warm=0;
                if(hang>0){float dx=(px-ax)/250,dy=(py-ay)/200;warm+=hang*1.05f/(1+(dx*dx+dy*dy)*(1+.35f*(dx*dx+dy*dy)));}
                if(hand>0){float dx=(px-x)/165,dy=(py-y+60)/135;warm+=hand/(1+(dx*dx+dy*dy)*(1+.5f*(dx*dx+dy*dy)));}
                float out=Math.max(Math.max(-40-px,px-FAR-40),Math.max(-210-py,py-NEAR-40));if(out>0)warm*=Math.max(0,1-out/90);
                float r=base[k*3]+warm*.92f,g=base[k*3+1]+warm*.66f,b=base[k*3+2]+warm*.30f,most=Math.max(1,Math.max(r,Math.max(g,b)));
                // What is too bright keeps its color.
                dots[k]=0xff000000|(int)(255*r/most)<<16|(int)(255*g/most)<<8|(int)(255*b/most);
            }
            light.setPixels(dots,0,wide,0,0,wide,high);
        }
        box.set(0,0,wide*SPOT*s,high*SPOT*s);c.save();c.clipRect(0,0,width,height);c.drawBitmap(light,null,box,over);c.restore();
    }
    /** What shines by itself: beams, dust in them, and the flames. */
    private void glows(Canvas c,HutRoom room,GameEngine game,float clock,boolean lit,int lamp){
        print.setAlpha(255);box.set(0,-190,FAR,NEAR);c.drawBitmap(beams,null,box,print);
        float night=Exposure.darkness(game.hour);
        if(night<.5f&&closed==0&&!grey(game.weather()))for(int i=0;i<14;i++){
            float t=clock*.03f+i*.071f;t-=(float)Math.floor(t);float x=80+(i*97)%560+18*(float)Math.sin(clock*.3f+i),y=330-t*300+(i*61)%90;
            p.setShader(null);p.setColor((int)(150*Math.sin(t*Math.PI)*(1-night))<<24|0xfff2c8);c.drawCircle(x,y,1.3f+i%3*.5f,p);
        }
        if(lit){int at=room.place(HutRoom.LAMP)/4;flame(c,(at%HutRoom.WIDE+.5f)*WIDE,(at/HutRoom.WIDE+.5f)*DEEP-119,96,clock);}
        if(lamp!=Exposure.NO_LIGHT)flame(c,room.x*WIDE,room.y*DEEP-70,lamp==Exposure.TORCH?88:70,clock+1.7f);
    }
    private void flame(Canvas c,float x,float y,float r,float clock){
        r*=1+.05f*(float)Math.sin(clock*7)+.03f*(float)Math.sin(clock*11.3f);print.setAlpha(150);box.set(x-r,y-r,x+r,y+r);c.drawBitmap(halo,null,box,print);print.setAlpha(255);
    }
}
