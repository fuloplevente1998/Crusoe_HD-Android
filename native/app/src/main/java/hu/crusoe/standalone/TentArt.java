package hu.crusoe.standalone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * The tent from the inside in 2D. See native/planning/LIVING_SEA.md.
 * As in RoomArt, all is painted once by TentPieces, and one small picture of the light lies over it.
 */
class TentArt extends TentPieces {
    /** Measures of the tent for one dot of the light. */
    private static final float SPOT=20,HANG=152;
    private static final int HERO=1;
    private static final int[] SORTED={HutRoom.BED,HERO,HutRoom.SHELF,HutRoom.LAMP};

    private Piece shell,front,poles,fronds,patch;
    private final Piece[] things=new Piece[(HutRoom.LAMP+1)*4];
    private Bitmap light,halo,sun,around;
    private int step=-1,wide,high,lamps=-1;
    private float[] base;
    private int[] dots;
    private float litX=-1e9f,litY;
    private final Paint print=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG),over=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final PorterDuffColorFilter good=new PorterDuffColorFilter(0x5a58e070,PorterDuff.Mode.SRC_ATOP),bad=new PorterDuffColorFilter(0x70f04a34,PorterDuff.Mode.SRC_ATOP);
    private final Path back=new Path();
    private final int[] order=new int[4];
    private final float[] depth=new float[4];

    TentArt(){
        over.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.MULTIPLY));
        back.moveTo(FOOT+44,-8);back.lineTo(MID,-PEAK+26);back.lineTo(BROAD-FOOT-44,-8);back.close();
    }
    /** Units of the screen for one measure of the tent, and where its back wall stands. */
    static float size(float width,float height){return Math.min(width/6.6f,height/7.5f)/100;}
    static float top(float height,float width){return height*(height>width?.455f:.5f)-30*size(width,height);}

    void draw(Canvas c,HutRoom room,GameEngine game,float width,float height,float clock,Runnable hero){
        float s=size(width,height),left=width/2-MID*s,top=top(height,width);
        prepare(game,width,height,s,left,top);
        int lamp=game.exposure.lamp(),held=room.held();boolean lit=room.lit(),fits=held>=0&&room.fits();
        print.setAlpha(255);box.set(0,0,width,height);c.drawBitmap(around,null,box,print);
        c.save();c.translate(left,top);c.scale(s,s);
        put(c,shell,0,0);
        cloth(c,game,clock);
        sort(c,room,held,fits,lit,clock,hero);
        put(c,front,0,0);put(c,poles,0,0);
        if(wet(game.weather()))rain(c,game.weather()==WeatherSystem.STORM,clock);
        c.restore();
        light(c,room,game,width,height,s,left,top,lit,lamp);
        c.save();c.translate(left,top);c.scale(s,s);
        glows(c,room,game,clock,lit,lamp);
        c.restore();
    }
    private void put(Canvas c,Piece piece,float x,float y){box.set(piece.left+x,piece.top+y,piece.left+x+piece.wide,piece.top+y+piece.high);c.drawBitmap(piece.picture,null,box,print);}

    // ---- made only when something has changed

    private void prepare(GameEngine game,float width,float height,float s,float left,float top){
        if(shell==null){
            shell=shell();front=front();poles=poles();fronds=fronds();patch=patch();
            halo=blank(128,128);glow(new Canvas(halo),64,64,64,0xb4ffb44a);sun=blank(128,128);glow(new Canvas(sun),64,64,64,0xfffffbe6);
        }
        int now=(int)(game.hour*12)*8+game.weather(),w=(int)Math.ceil(width/s/SPOT)+1,h=(int)Math.ceil(height/s/SPOT)+1;
        boolean sized=w!=wide||h!=high||light==null;
        if(sized){
            wide=w;high=h;light=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);base=new float[w*h*3];dots=new int[w*h];forest(width,height,s,left,top);
        }
        if(sized||now!=step){step=now;day(game.hour,game.weather(),left/s,top/s);lamps=-1;}
    }
    /** The edge of the forest around the clearing, out of focus. */
    private void forest(float width,float height,float s,float left,float top){
        around=blank(Math.round(width/5),Math.round(height/5));Canvas c=new Canvas(around);c.scale(.2f,.2f);c.translate(left,top);c.scale(s,s);plain();
        float l=-left/s,t=-top/s,r=(width-left)/s,b=(height-top)/s;
        shader(new RadialGradient(MID,130,620,new int[]{0xffd8b878,0xff8a9a58,0xff3c5e3c,0xff203c38},new float[]{.36f,.58f,.78f,1},Shader.TileMode.CLAMP));c.drawRect(l,t,r,b,p);p.setShader(null);
        int n=0;
        for(float y=t-20;y<b+120;y+=70)for(float x=l-40;x<r+80;x+=88){
            n++;float px=x+noise(n)*60,py=y+noise(n+40)*50,out=(float)Math.hypot((px-MID)/1.12f,(py-120)/(py<120?1.05f:.95f))-345-noise(n+70)*40;if(out<0)continue;
            int color=mix(mix(0xff3d6a3a,0xff5c8a40,noise(n+9)),0xff24443c,Math.min(1,out/420));
            for(int i=0;i<7;i++)leaf(c,px,py,-165+i*25+(noise(n*7+i)-.5f)*22,64+noise(n*3+i)*50,24,mix(color,INK,noise(n+i*5)*.35f),.6f);
        }
        soft(26);p.setColor(0x4410241c);for(int i=0;i<3;i++)c.drawRect(l,t+i*50,r,t+90,p);soft(0);
    }
    private Piece piece(int thing,int turn){
        if(thing==HutRoom.LAMP&&turn>1)turn=0;int at=thing*4+turn;if(things[at]==null)things[at]=tentThing(thing,turn);return things[at];
    }
    private static boolean wet(int weather){return weather==WeatherSystem.RAIN||weather==WeatherSystem.STORM;}
    private static boolean grey(int weather){return wet(weather)||weather==WeatherSystem.FOG;}
    /** How strongly the sun, or at night the moon, stands on the cloth. */
    private static float clear(float hour,int weather){
        if(grey(weather))return 0;float night=Exposure.darkness(hour),day=Math.max(0,Math.min(1,(float)Math.min(hour-5,20-hour)/1.2f));
        return (weather==WeatherSystem.CLOUDY?.4f:1)*Math.max(day*(1-night),.34f*night);
    }
    /** From -1 in the east, on the right, to 1 in the west. */
    private static float way(float hour){float h=Exposure.darkness(hour)>.5f?(hour+12)%24:hour;return Math.max(-1,Math.min(1,(h-12.4f)/6.4f));}
    private static float blend(float a,float b,float t){return a+(b-a)*t;}
    /** The light of the day: shade in the tent, cloth that lets it through, and the clearing outside. */
    private void day(float hour,int weather,float left,float top){
        float night=Exposure.darkness(hour),gold=gold(hour)*(grey(weather)?.2f:1),grey=weather==WeatherSystem.STORM?.9f:grey(weather)?.68f:weather==WeatherSystem.CLOUDY?.25f:0,way=way(hour),clear=clear(hour,weather);
        float r=blend(blend(blend(.86f,.50f,grey),.80f,gold),.20f,night),g=blend(blend(blend(.79f,.55f,grey),.65f,gold),.26f,night),b=blend(blend(blend(.66f,.62f,grey),.47f,gold),.46f,night);
        for(int j=0,k=0;j<high;j++)for(int i=0;i<wide;i++,k+=3){
            float x=(i+.5f)*SPOT-left,y=(j+.5f)*SPOT-top,mr=1,mg=1,mb=1,up=-y,edge=Math.abs(x-MID)-(MID-FOOT)*(up>0?1-up/PEAK:1);
            boolean in=edge<14&&y<LONG+16;
            if(in){
                // The cloth shines by itself, most on the side of the sun; the middle of the floor lies in its glow.
                float cloth=up>4?1:Math.max(0,Math.min(1,(Math.abs(x-MID)-140)/34)),sunny=1+.16f*clear*way*(MID-x)/196;
                float more=(cloth*.30f+(1-cloth)*.06f*(float)Math.exp(-((x-MID)*(x-MID)+(y-170)*(y-170))/16000))*(1-.35f*grey);
                mr=(1+more)*sunny;mg=(1+more*.93f)*sunny;mb=(1+more*.7f)*sunny;
                // By the open door it is lighter.
                float dx=(x-MID)/90,dy=(y-LONG)/110,door=.22f*(float)Math.exp(-dx*dx-dy*dy);mr+=door;mg+=door;mb+=door;
            }else{
                float out=(float)Math.hypot((x-MID)/1.1f,y-130)-330,far=out<=0?1.12f:Math.max(.56f,1.12f-out/420);mr=far;mg=far*1.04f;mb=far*1.14f;
            }
            base[k]=r*mr;base[k+1]=g*mg;base[k+2]=b*mb;
        }
    }

    // ---- every frame

    /** The sun behind the cloth, the shadow of a palm on it, and in the rain the drops that run down. */
    private void cloth(Canvas c,GameEngine game,float clock){
        float clear=clear(game.hour,game.weather()),way=way(game.hour);boolean storm=game.weather()==WeatherSystem.STORM;
        c.save();c.clipPath(back);
        if(clear>0){
            float x=MID-way*104,y=-64-88*(1-way*way);print.setAlpha(Math.round(215*clear));box.set(x-112,y-104,x+112,y+104);c.drawBitmap(sun,null,box,print);
            print.setAlpha(Math.round(190*clear));c.save();c.skew(.012f*(float)Math.sin(clock*.8f)+.006f*(float)Math.sin(clock*2.1f),0);put(c,fronds,-way*34,0);c.restore();print.setAlpha(255);
        }
        if(wet(game.weather()))for(int i=0;i<(storm?38:28);i++){
            float t=clock*(.20f+i%5*.045f)*(storm?1.7f:1)+i*.317f;int drop=(int)Math.floor(t);t-=drop;
            // It stops and starts, as drops do.
            t+=.045f*(float)Math.sin(t*19);float x=-22+(i*67+drop*41)%344,y=-PEAK+122+t*(PEAK-112),wave=3*(float)Math.sin(y*.06f+i);
            line(c,x+wave*.4f,y-46,x+wave,y-3,0x5a4c5e62,4);line(c,x+wave*.4f+1.4f,y-40,x+wave+1.2f,y-4,0x88ffffff,1.3f);
            p.setShader(null);p.setColor(0xaa4c6066);c.drawCircle(x+wave,y,3.8f,p);p.setColor(0xddf4fcff);c.drawCircle(x+wave-.7f,y-1,1.9f,p);
        }
        c.restore();
        if(clear>.05f){print.setAlpha(Math.round(255*clear));c.save();c.translate(MID,LONG+8);c.skew(-way*.55f,0);c.translate(-MID,-LONG-8);put(c,patch,0,0);c.restore();print.setAlpha(255);}
    }
    private void rain(Canvas c,boolean storm,float clock){
        int color=storm?0xb0dcecf4:0x88dcecf4;
        for(int i=0;i<44;i++){
            float t=clock*(1.4f+i%4*.17f)+i*.29f;int drop=(int)Math.floor(t);t-=drop;
            // Left of the tent, right of it, or before the door.
            int where=i%3;float x=where==0?-60-(i*53+drop*37)%200:where==1?360+(i*47+drop*61)%200:-40+(i*59+drop*43)%380,y=where==2?368+(i*29+drop*17)%80:20+(i*71+drop*97)%410;
            float lean=storm?40:22;
            if(t<.7f){if(where==2&&y-(.7f-t)*130<350)continue;line(c,x+(.7f-t)*lean,y-(.7f-t)*130,x+(.7f-t)*lean+lean*.13f,y-(.7f-t)*130-18,color,1.6f);}
            else{p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.3f);p.setColor((int)((1-t)*500)<<24|0xe6f4fa);float r=(t-.7f)*28;box.set(x-r,y-r*.45f,x+r,y+r*.45f);c.drawOval(box,p);p.setStyle(Paint.Style.FILL);}
        }
    }
    /** From the back to the front, with him among them. */
    private void sort(Canvas c,HutRoom room,int held,boolean fits,boolean lit,float clock,Runnable hero){
        int n=0;Hut place=room.place();
        for(int what:SORTED){
            float at;
            if(what==HERO)at=room.y;
            else{
                if(!place.has(what))continue;int row=room.place(what)/4/HutRoom.TENT_WIDE;
                // The bag lies flat: he always stands before it, and what is carried over it too.
                at=what==HutRoom.BED?-1:what==HutRoom.LAMP?row+.5f:row+.86f;
            }
            int k=n++;while(k>0&&depth[k-1]>at){depth[k]=depth[k-1];order[k]=order[k-1];k--;}
            depth[k]=at;order[k]=what;
        }
        for(int i=0;i<n;i++){
            int what=order[i];
            if(what==HERO){
                float x=room.x*WIDE,y=room.y*DEEP;box.set(x-34,y-10,x+34,y+9);p.setShader(null);p.setColor(0x55241408);c.drawOval(box,p);box.inset(9,3);c.drawOval(box,p);
                c.save();c.translate(x,y);c.scale(1.46f,1.46f);hero.run();c.restore();
                continue;
            }
            int at=room.place(what),cell=at/4;float x=cell%HutRoom.TENT_WIDE*WIDE,y=cell/HutRoom.TENT_WIDE*DEEP;
            if(what==held)cells(c,what,at&3,x,y,fits,clock);
            if(what==HutRoom.LAMP)lantern(c,x+WIDE/2,y+DEEP/2,lit,clock);else put(c,piece(what,at&3),x,y);
            if(what==held){print.setColorFilter(null);print.setAlpha(255);}
        }
    }
    /** Where what he carries would stand; it is drawn faint, green or red, after this. */
    private void cells(Canvas c,int thing,int turn,float x,float y,boolean fits,float clock){
        float l=x,t=y,r=x+WIDE,b=y+DEEP;if(thing==HutRoom.BED){if(turn==0)b+=DEEP;else if(turn==2)t-=DEEP;else if(turn==1)l-=WIDE;else r+=WIDE;}
        box.set(l+3,t+3,r-3,b-3);p.setShader(null);p.setColor(fits?0x5a7cf08c:0x5aff6a50);c.drawRoundRect(box,10,9,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(fits?0xccb4ffba:0xccffa890);c.drawRoundRect(box,10,9,p);p.setStyle(Paint.Style.FILL);
        print.setColorFilter(fits?good:bad);print.setAlpha(Math.round(208+24*(float)Math.sin(clock*4)));
    }
    /** On a cord from the ridge pole over the middle, wherever it hangs. */
    private void lantern(Canvas c,float x,float y,boolean lit,float clock){
        float sway=2.4f*(float)Math.sin(clock*1.1f),end=y-HANG;
        for(int k=0;k<2;k++)line(c,MID,-PEAK+58,x+sway*.4f,end+4,k==0?mix(ROPE,INK,.8f):ROPE,k==0?4.6f:2.8f);
        c.save();c.translate(x+sway*.4f,end);c.rotate(-sway*.6f);put(c,piece(HutRoom.LAMP,lit?1:0),0,0);c.restore();
    }
    /** All the light there is, over all that was drawn. */
    private void light(Canvas c,HutRoom room,GameEngine game,float width,float height,float s,float left,float top,boolean lit,int lamp){
        int at=room.place().has(HutRoom.LAMP)?room.place(HutRoom.LAMP)/4:0,now=(lit?1+at:0)*4+lamp;
        float x=room.x*WIDE,y=room.y*DEEP;
        if(now!=lamps||lamp!=Exposure.NO_LIGHT&&Math.abs(x-litX)+Math.abs(y-litY)>2){
            lamps=now;litX=x;litY=y;
            float dark=Exposure.darkness(game.hour),ax=(at%HutRoom.TENT_WIDE+.5f)*WIDE,ay=(at/HutRoom.TENT_WIDE+.5f)*DEEP-60,hang=lit?.35f+.65f*dark:0,hand=lamp==Exposure.NO_LIGHT?0:(lamp==Exposure.TORCH?.92f:.8f)*(.25f+.75f*dark);
            for(int j=0,k=0;j<high;j++)for(int i=0;i<wide;i++,k++){
                float px=(i+.5f)*SPOT-left/s,py=(j+.5f)*SPOT-top/s,warm=0;
                if(hang>0){float dx=(px-ax)/190,dy=(py-ay)/190,d=dx*dx+dy*dy;warm+=hang*1.1f/(1+d*(1+.4f*d));}
                if(hand>0){float dx=(px-x)/160,dy=(py-y+60)/140,d=dx*dx+dy*dy;warm+=hand/(1+d*(1+.5f*d));}
                // The cloth keeps most of it in.
                float out=Math.max(Math.abs(px-MID)-(MID-FOOT)*(py<0?1+py/PEAK:1),py-LONG-12);if(out>0)warm*=py>LONG&&Math.abs(px-MID)<70?Math.max(0,1-out/150):.34f*Math.max(0,1-out/170);
                float r=base[k*3]+warm*.92f,g=base[k*3+1]+warm*.66f,b=base[k*3+2]+warm*.30f,most=Math.max(1,Math.max(r,Math.max(g,b)));
                dots[k]=0xff000000|(int)(255*r/most)<<16|(int)(255*g/most)<<8|(int)(255*b/most);
            }
            light.setPixels(dots,0,wide,0,0,wide,high);
        }
        box.set(0,0,wide*SPOT*s,high*SPOT*s);c.save();c.clipRect(0,0,width,height);c.drawBitmap(light,null,box,over);c.restore();
    }
    /** Dust in the sun, the flames, and what flies about them. */
    private void glows(Canvas c,HutRoom room,GameEngine game,float clock,boolean lit,int lamp){
        float night=Exposure.darkness(game.hour),clear=clear(game.hour,game.weather());
        if(night<.5f&&clear>0)for(int i=0;i<12;i++){
            float t=clock*.03f+i*.083f;t-=(float)Math.floor(t);float x=60+(i*97)%190+16*(float)Math.sin(clock*.3f+i),y=300-t*300+(i*61)%50;
            p.setShader(null);p.setColor((int)(140*Math.sin(t*Math.PI)*clear)<<24|0xfff2c8);c.drawCircle(x,y,1.2f+i%3*.5f,p);
        }
        if(lit){
            int at=room.place(HutRoom.LAMP)/4;float x=(at%HutRoom.TENT_WIDE+.5f)*WIDE,y=(at/HutRoom.TENT_WIDE+.5f)*DEEP-HANG+54;flame(c,x,y,92,clock);
            for(int i=0;i<2;i++){float a=clock*(2.3f+i*.7f)+i*3,mx=x+(30+i*9)*(float)Math.cos(a),my=y-4+(17+i*7)*(float)Math.sin(a*1.31f),w=3.6f*(.35f+.65f*Math.abs((float)Math.sin(clock*17+i)));line(c,mx-w,my-2,mx,my,0xddf0dcb0,2.2f);line(c,mx,my,mx+w,my-2,0xddf0dcb0,2.2f);}
        }
        if(lamp!=Exposure.NO_LIGHT)flame(c,room.x*WIDE,room.y*DEEP-70,lamp==Exposure.TORCH?88:70,clock+1.7f);
    }
    private void flame(Canvas c,float x,float y,float r,float clock){
        r*=1+.05f*(float)Math.sin(clock*7)+.03f*(float)Math.sin(clock*11.3f);print.setAlpha(150);box.set(x-r,y-r,x+r,y+r);c.drawBitmap(halo,null,box,print);print.setAlpha(255);
    }
}
