package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * The homestead in the 2D view and in its windows: the parrot and its tree, the pen with the goats, the garden and the medals.
 * The pictures are those of Painted; here is where they stand and how they move.
 */
final class HomesteadArt {
    static final int PERCH=1,PEN=2,BED=3,MILK=4;
    /** Up, half up, level, down, and back: how far the wings are open in one beat; below zero they are down. */
    private static final float[] BEAT={1,.72f,-.6f,-1,-.6f,.72f};
    /** Where the goats go to and fro, from the middle of the south side. */
    private static final float[][] PATHS={{-40,-6,30,8},{34,-16,-36,12},{-24,38,4,-44}};
    private static final float[] LANES={-54,-36,-22};
    private static final String[] GOATS={"goat","goat-light","goat-kid"},GRAZING={"goat-graze","goat-light-graze","goat-graze"},
        CROPS={"","potato","pineapple","cotton","herb"},YOUNG={"","potato-young","pineapple-young","cotton-young","herb-young"};
    private static final int[] SEEDS={0,0xffc79a62,0xffe8a02c,0xfffbf6ea,0xff7fae4a};
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box=new RectF();
    private final Shader earth=new RadialGradient(0,-46,84,new int[]{0xd8b79461,0xc8ad8a58,0x00a08050},new float[]{0,.72f,1},Shader.TileMode.CLAMP);

    /** x is the middle and y the foot of the tile; of the pen, the middle of its south side. */
    void place(Canvas c,int kind,int a,int b,float x,float y,float clock){
        if(kind==PERCH)perch(c,Math.max(0,Math.min(2,a)),x,y,clock);
        else if(kind==PEN)pen(c,Math.max(0,Math.min(3,a)),b==1,x,y,clock);
        else if(kind==BED)bed(c,Math.max(0,Math.min(4,a)),b&3,b>>2&1,x,y,clock);
    }
    private void perch(Canvas c,int trust,float x,float y,float clock){
        Painted.shade(c,x-4,y-4,34,8);
        Painted.stand(c,"perch",x,y,82);
        if(trust>0)Painted.stand(c,"gift",x+25,y+3,29);
        float bob=(float)Math.sin(clock*2.1f)*.5f;
        int turn=(int)(clock/3.7f);
        boolean preens=turn%5==3;
        // Twice fed he sits in the low fork, nearer to the hand.
        if(trust==2)bird(c,preens,x-8,y-63,36,turn%2==0,bob*3);
        else bird(c,preens,x+22,y-84,36,turn%3!=0,bob*3);
    }
    private void pen(Canvas c,int count,boolean milked,float x,float y,float clock){
        // Trodden earth, the north side, and the two sides toward the viewer.
        c.save();c.translate(x,y);p.setColor(0xff000000);p.setShader(earth);box.set(-72,-93,72,1);c.drawRoundRect(box,10,10,p);p.setShader(null);c.restore();
        for(int i=-1;i<2;i++)Painted.stand(c,"fence",x+i*46,y-84,50);
        Painted.stand(c,"trough",x-42,y-58,44);
        Painted.stand(c,"hay",x+40,y-56,42);
        for(int side=-1;side<2;side+=2)for(int i=0;i<9;i++)Painted.strip(c,"fence",.09f,.25f,x+side*69,y-77+i*9.4f,8,31);
        for(int lane=0;lane<count;lane++)goat(c,lane,x,y,clock);
        Painted.stand(c,"fence",x-47,y+3,48);Painted.stand(c,"fence",x+47,y+3,48);
        Painted.stand(c,"gate",x,y+3,46);
        if(!milked)Painted.stand(c,"mug",x+30,y+7,17);
    }
    /** Graze, look up, walk on: one stretch of the path takes eleven seconds. */
    private void goat(Canvas c,int i,float x,float y,float clock){
        float t=clock+i*4.3f+60;
        int stretch=(int)(t/11);
        float inside=t-stretch*11;
        float[] path=PATHS[i];
        float from=path[stretch&3],to=path[stretch+1&3],at=from;
        boolean right=to>from,walks=inside>8,grazes=inside<5.4f;
        if(walks){float way=(inside-8)/3;at=from+(to-from)*way*way*(3-2*way);}
        else right=inside>6.8f?to>from:from>path[stretch+3&3];
        float step=clock*5*(float)Math.PI,up=walks?Math.abs((float)Math.sin(step/2))*1.4f:0;
        Painted.shade(c,x+at,y+LANES[i]-2,i==2?13:20,4);
        c.save();c.translate(x+at,y+LANES[i]-up);
        if(!right)c.scale(-1,1);
        if(walks)c.rotate((float)Math.sin(step/2)*1.8f);
        if(grazes)c.scale(1,1+(float)Math.sin(clock*5+i)*.012f);
        Painted.stand(c,grazes?GRAZING[i]:GOATS[i],0,0,i==2?grazes?31:27:grazes?46:43);c.restore();
    }
    private void bed(Canvas c,int crop,int stage,int wet,float x,float y,float clock){
        // The sides are shared with the next bed.
        Painted.box(c,wet==1?"soil-wet":"soil",x-26,y-45,52,46);
        if(crop==0)return;
        if(stage==0){
            // Little heaps of earth with the colour of the seed.
            for(int i=0;i<6;i++){
                float px=x-12+i%3*12,py=y-28+i/3*11;
                p.setColor(0x66200f06);box.set(px-4,py-1,px+4.6f,py+2.6f);c.drawOval(box,p);p.setColor(wet==1?0xff6b4429:0xff9b6a3e);box.set(px-3.6f,py-2.6f,px+3.6f,py+1.6f);c.drawOval(box,p);
                p.setColor(SEEDS[crop]);c.drawCircle(px-.6f,py-1.4f,1.2f,p);
            }
            return;
        }
        for(int i=0;i<3;i++){
            // Two behind and one before them; the wind bends what has grown.
            float px=x+(i==0?-10:i==1?10:0),py=y-(i<2?20:7);
            c.save();c.translate(px,py);
            c.skew((float)Math.sin(clock*1.4f+px*.05f)*.014f*stage,0);
            if(i==1)c.scale(-1,1);
            Painted.stand(c,stage==1?"seedlings":stage==2?YOUNG[crop]:CROPS[crop],0,0,stage==1?17:stage==2?20:27);c.restore();
        }
    }

    /** x and y are Robinson's feet. The angle leads to the danger, as in the 3D view: 0 is east, a right angle south. */
    void parrot(Canvas c,float x,float y,float clock,boolean alarmed,float angle){
        if(alarmed){
            float dx=(float)Math.cos(angle),dy=(float)Math.sin(angle),shake=(float)Math.sin(clock*17);
            float bx=x+dx*11,by=y-107+dy*5+shake*1.6f;
            c.save();c.translate(bx,by);
            if(dx<0)c.scale(-1,1);
            c.rotate((float)Math.toDegrees(Math.atan2(dy,Math.abs(dx)+.45f))*.8f);fly(c,(int)(clock*22)%6,50);c.restore();
            // His cry goes the way of the danger.
            p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
            float beat=clock*2.2f-(float)Math.floor(clock*2.2f);
            for(int i=0;i<2;i++){
                // Toward the viewer it is clear of his body.
                float far=30+i*8+beat*5+Math.max(0,dy)*92,degrees=(float)Math.toDegrees(angle),half=560/far;
                box.set(bx-far,by-far,bx+far,by+far);
                p.setStrokeWidth(5.4f);p.setColor(0x9c2b1c11);c.drawArc(box,degrees-half,half*2,false,p);
                p.setStrokeWidth(2.8f);p.setColor(i==0?0xffffc64a:0xffff7a3c);c.drawArc(box,degrees-half,half*2,false,p);
            }
            p.setStyle(Paint.Style.FILL);p.setStrokeCap(Paint.Cap.BUTT);
            return;
        }
        float round=clock%31;
        if(round>25){
            // Now and then a round in the air, behind him first and then before him.
            float t=(round-25)/6,a=(float)(t*Math.PI*4),wide=(float)Math.sin(t*Math.PI)*46;
            float bx=x+15*(1-(float)Math.sin(t*Math.PI))+(float)Math.sin(a)*wide,by=y-70-(float)Math.sin(t*Math.PI)*34-(float)Math.cos(a)*wide*.25f+wide*.25f;
            c.save();c.translate(bx,by-14);
            if(Math.cos(a)<0)c.scale(-1,1);
            fly(c,(int)(clock*13)%6,42);c.restore();
            return;
        }
        int turn=(int)(clock/4.3f);
        bird(c,turn%4==2,x+14,y-60,30,turn%3!=1,(float)Math.sin(clock*2.3f)*1.6f);
    }
    /** Sitting: x and y are his claws. */
    private void bird(Canvas c,boolean preens,float x,float y,float high,boolean right,float lean){
        c.save();c.translate(x,y);
        if(!right)c.scale(-1,1);
        c.rotate(lean);
        if(preens)Painted.box(c,"parrot-preen",-.25f*high,-.71f*high,.72f*high,.96f*high);
        else Painted.box(c,"parrot",-.49f*high,-.78f*high,.776f*high,high);
        c.restore();
    }
    private static void fly(Canvas c,int beat,float wide){
        float open=BEAT[beat];
        if(open>0){float high=wide*1.13f*open;Painted.box(c,"parrot-up",-wide/2,wide*.36f-high,wide,high);}
        else Painted.box(c,"parrot-down",-wide*.57f,-wide*.36f,wide*1.14f,wide*.8f*-open);
    }

    /** For the windows: x is the middle, y the lower edge. */
    void icon(Canvas c,int kind,int a,float x,float y,float size){
        if(kind==PERCH)Painted.fit(c,"parrot",x,y,size);
        else if(kind==MILK)Painted.fit(c,"mug",x,y,size);
        else if(kind==PEN){
            Painted.stand(c,"goat-light",x,y-size*.12f,size*.84f);
            Painted.box(c,"fence",x-size/2,y-size*.44f,size,size*.44f);
        }else{
            c.save();c.translate(x,y);c.scale(size/56,size/56);
            bed(c,Math.max(0,Math.min(4,a)),3,a==0?1:0,0,-1,0);c.restore();
        }
    }
    /** A medal, x and y are its centre. */
    void badge(Canvas c,int index,boolean earned,float x,float y,float size){if(index>=0&&index<20)Painted.medal(c,index,earned,x,y,size);}
}
