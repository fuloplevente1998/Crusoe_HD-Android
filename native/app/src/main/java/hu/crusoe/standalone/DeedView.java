package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;

/** What his hands do (Deed.java) over the 2D map: he takes the pose, and the picture of the thing itself is in his hand. */
final class DeedView {
    private static final float TILE=48;
    /** Where a hand holds the tools' pictures, whether they lean to the left in it. */
    private record Grip(float x,float y,boolean left){}
    private final GameView view;
    private final ItemArt art;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private float age=-1,side=1;
    private int pose=-1;
    /** What the powder leaves of a rock. */
    private static final float PIECE=34;
    private Deed deed;
    private int kind;
    // Seconds of a blast, whichever of its two movements he is at; negative without one.
    private float blast;
    // Seconds the food has been over the fire; negative when nothing is.
    private float spit=-1;

    DeedView(GameView view,ItemArt art){this.view=view;this.art=art;}

    private static float smooth(float t,float from,float to){
        float s=Math.max(0,Math.min(1,(t-from)/(to-from)));
        return s*s*(3-2*s);
    }

    /** Draws him at his work with his feet at (x,y). False: he only stands or walks. */
    boolean begin(Canvas c,GameEngine e,float ox,float oy,float x,float y){
        deed=e.deed;
        // The first step ends it, but he eats and picks things up on his way.
        if(e.walking&&deed.kind!=Deed.EAT&&deed.kind!=Deed.DRINK&&!deed.snatched())deed.undo();
        age=deed.age(SystemClock.uptimeMillis(),view.screen==GameView.WORLD&&!view.activity.paused);
        pose=-1;
        if(age<0)return false;
        if(deed.kind>=Deed.SHAKE)return ailing(c,e,x,y);
        // A blast is two movements one after the other: he lays the powder, then takes what is left.
        kind=deed.kind;blast=kind==Deed.BLAST?age:-1;
        if(blast>=0){
            kind=age<Deed.PIECE?Deed.PUT:Deed.TAKE;
            if(kind==Deed.TAKE)age-=Deed.PIECE;
        }
        // Cooking is two as well: it turns over the fire, then he takes it off.
        spit=kind==Deed.COOK&&age<Deed.SPIT?age:-1;
        if(kind==Deed.COOK&&spit<0){kind=Deed.GET;age-=Deed.SPIT;}
        int facing=e.playerFacing();
        side=facing>=3&&facing<=5?-1:1;
        if(deed.tile>=0){
            float to=ox+(deed.tile%180+.5f)*TILE-x;
            if(Math.abs(to)>4)side=Math.signum(to);
            if(behind(e))lying(c,ox,oy);
        }
        pose=e.afloat()||e.walking&&!(deed.snatched()&&age<.36f)?-1:posed(e.walking);
        if(pose<0)return false;
        view.playerArt.work(c,e,pose,x,y,side<0);
        return true;
    }
    /** What ails him: he trembles, shakes or heaves where he stands. */
    private boolean ailing(Canvas c,GameEngine e,float x,float y){
        kind=deed.kind;blast=-1;spit=-1;
        int facing=e.playerFacing();
        side=facing>=3&&facing<=5?-1:1;
        pose=e.walking||e.afloat()?-1:kind==Deed.PANT||kind==Deed.SIT?PlayerArt.BEND:PlayerArt.HOLD;
        if(pose<0)return false;
        float shake=kind==Deed.SHAKE?3.5f*(float)Math.sin(age*34)*there(age,.1f,1.3f):kind==Deed.SHIVER?1.3f*(float)Math.sin(age*55):0;
        float heave=kind==Deed.PANT?1.8f*(float)Math.sin(age*6.5f):0;
        view.playerArt.work(c,e,pose,x+shake,y+heave,side<0);
        return true;
    }
    private float there(float t,float from,float to){return smooth(t,from,from+.2f)*(1-smooth(t,to,to+.25f));}
    /** Drops fly off him, his breath shows in the cold, sweat falls when he is spent. */
    private void signs(Canvas c,float x,float y){
        pen.setStrokeCap(Paint.Cap.ROUND);
        if(kind==Deed.SHAKE){
            float much=there(age,.05f,1.25f);
            if(much<=0)return;
            swings(c,x,y,much,0xffd8f2ff,3.5f*(float)Math.sin(age*34));
            // Out of his hair in a wide fan, each drop on its own arc.
            for(int i=0;i<16;i++){
                float t=(age*2.1f+i*.137f)%1,side=(i%2==0?1:-1)*(.35f+.65f*(i*5%8)/7f),up=1-.55f*Math.abs(side);
                float dx=side*(12+t*52),dy=-80-up*46*t+92*t*t,fall=-up*46+184*t;
                drop(c,x+dx,y+dy,side*52,fall,(2.3f-1.1f*t)*Math.min(1,t*6)*much);
            }
        }else if(kind==Deed.SHIVER){
            float much=there(age,.1f,2.1f);
            swings(c,x,y,much,0xffcfe6ff,1.6f*(float)Math.sin(age*46));
            // What he breathes out in the cold.
            for(int i=0;i<3;i++){float t=(age*.75f+i*.33f)%1;breath(c,x+side*(17+t*24),y-73-t*13,4+t*9,(int)(190*(1-t)*much));}
        }else if(kind==Deed.PANT){
            float much=there(age,.15f,2.7f),out=(age*6.5f/6.2832f)%1;
            // One breath with each heave of his back, and the sweat from his forehead.
            breath(c,x+side*(35+out*17),y-62+out*7,4+out*8,(int)(200*(1-out)*much));
            breath(c,x+side*(33+out*11),y-57+out*11,3+out*6,(int)(150*(1-out)*much));
            for(int i=0;i<3;i++){float t=(age*1.1f+i*.33f)%1;drop(c,x+side*(27+i*5+t*3),y-60+t*t*52,0,40,(2.1f-.8f*t)*Math.min(1,t*5)*much);}
        }
    }
    /** A drop on its way, drawn out along it, with a dark edge so that it shows on sand too. */
    private void drop(Canvas c,float x,float y,float dx,float dy,float r){
        if(r<.4f)return;
        float l=Math.max(1,(float)Math.hypot(dx,dy)),tx=x-dx/l*r*2.4f,ty=y-dy/l*r*2.4f;
        for(int coat=0;coat<2;coat++){
            float wide=coat==0?r+.8f:r;
            pen.setColor(coat==0?0x90204a66:0xffb4e6ff);
            c.drawCircle(x,y,wide,pen);pen.setStrokeWidth(wide);c.drawLine(x,y,tx,ty,pen);
        }
        pen.setColor(0xffffffff);c.drawCircle(x-r*.3f,y-r*.3f,r*.4f,pen);
    }
    private static final Shader CLOUD=new RadialGradient(0,0,1,new int[]{0xffffffff,0xccf4fbff,0x00e8f4ff},new float[]{0,.5f,1},Shader.TileMode.CLAMP);
    private void breath(Canvas c,float x,float y,float r,int alpha){
        if(alpha<=0)return;
        pen.setColor(0xffffffff);pen.setAlpha(alpha);pen.setShader(CLOUD);
        c.save();c.translate(x,y);c.scale(r*1.25f,r);c.drawCircle(0,0,1,pen);c.restore();
        pen.setShader(null);pen.setAlpha(255);
    }
    /** Two short arcs at either side of him: he goes to and fro. */
    private void swings(Canvas c,float x,float y,float much,int color,float off){
        pen.setStyle(Paint.Style.STROKE);
        for(int coat=0;coat<2;coat++){
            pen.setColor(coat==0?0xff183848:color);pen.setAlpha((int)((coat==0?90:220)*much));pen.setStrokeWidth(coat==0?4.6f:2.4f);
            for(int way=-1;way<=1;way+=2)for(int i=0;i<2;i++){
                float r=25+i*8,high=11-i*3,mid=y-48;
                c.drawArc(x+off*.6f-r,mid-r,x+off*.6f+r,mid+r,way>0?-high*2.4f:180-high*2.4f,high*4.8f,false,pen);
            }
        }
        pen.setStyle(Paint.Style.FILL);pen.setAlpha(255);
    }
    private int posed(boolean passing){
        float late=kind==Deed.CUT?.18f:0;
        return switch(kind){
            case Deed.TAKE,Deed.CUT->age<(passing?.04f:.10f)?-1:age<.46f+late?PlayerArt.BEND:age<.86f+late?PlayerArt.HOLD:-1;
            case Deed.GET->age>.12f&&age<.86f?PlayerArt.HOLD:-1;
            case Deed.COOK->age>.12f?PlayerArt.BEND:-1;
            case Deed.PUT->age<.10f||age>.62f?-1:PlayerArt.BEND;
            case Deed.CHOP->age<1.78f?beat()>.45f?PlayerArt.HIT:PlayerArt.RAISE:-1;
            case Deed.SAW->age<1.78f?PlayerArt.HIT:-1;
            case Deed.EAT->age<.10f||age>1.35f?-1:age<.36f?PlayerArt.HOLD:PlayerArt.BITE;
            case Deed.DRINK->age<.10f||age>1.45f?-1:age<.40f?PlayerArt.HOLD:PlayerArt.SIP;
            case Deed.MAKE->age<1.24f?beat()>.5f?PlayerArt.KNOCK:PlayerArt.LIFT:deed.tile<0&&age<2.1f?PlayerArt.HOLD:-1;
            default->-1;
        };
    }
    private boolean heavy(){return kind==Deed.CHOP||kind==Deed.SAW;}
    /** In his own row it must not hide him, however big it is. */
    private boolean behind(GameEngine e){return deed.tile/180<=(int)e.y;}
    /** 1 at a stroke, 0 between two. */
    private float beat(){
        float gap=kind==Deed.CHOP?.43f:.40f,first=deed.touch(),since=age-first,last=kind==Deed.CHOP?.86f:.8f;
        if(since>last+.3f)return 0;
        float part=since<0?1+since/first:since%gap/gap;
        return part>.6f?smooth(part,.6f,1):1-smooth(part,.15f,.45f);
    }
    private void lying(Canvas c,float ox,float oy){if(heavy())log(c,ox,oy);else if(blast>=0)rock(c,ox,oy);}
    /** Right after the fire of this tile is drawn: what hangs over it just now. */
    void overFire(Canvas c,GameEngine e,int tile,float x,float y){
        if(e.deed.kind!=Deed.COOK||e.deed.tile!=tile)return;
        float since=e.deed.age(SystemClock.uptimeMillis(),view.screen==GameView.WORLD&&!view.activity.paused);
        if(since<0||since>=Deed.SPIT)return;
        deed=e.deed;spit=since;
        roast(c,x,y);
    }
    /** Two forked sticks over the fire, a third across them, and the food turning on it. */
    private void roast(Canvas c,float x,float y){
        float top=y-72;
        pen.setStrokeCap(Paint.Cap.ROUND);
        // Twice: a dark edge, then the wood, so that it stands out before the flames.
        for(int layer=0;layer<2;layer++){
            pen.setColor(layer==0?0xff2a1a0e:0xffb07a45);
            pen.setStrokeWidth(layer==0?7:4);
            for(int way=-1;way<=1;way+=2){
                c.drawLine(x+way*39,y-7,x+way*37,top,pen);
                c.drawLine(x+way*37,top,x+way*42,top-8,pen);c.drawLine(x+way*37,top,x+way*32,top-8,pen);
            }
            c.drawLine(x-45,top,x+45,top,pen);
        }
        // As it turns, each piece shows itself now broad, now from its edge.
        for(int i=-1;i<=1;i++){
            float high=34*(.62f+.38f*Math.abs((float)Math.cos(spit*3.2f+i*.9f)));
            art.draw(c,deed.item,x+i*22,top+high*.55f,34,high);
        }
    }
    /** The rock stands until the powder goes off; then its pieces fly. */
    private void rock(Canvas c,float ox,float oy){
        float x=ox+(deed.tile%180+.5f)*TILE,y=oy+(deed.tile/180+1)*TILE,size=GameView.sizeFor(deed.item),since=blast-deed.touch();
        if(since<0){art.draw(c,deed.item,x,y,size,size);return;}
        if(kind==Deed.PUT)art.draw(c,deed.item,x,y,PIECE,PIECE);
        if(since>.7f)return;
        pen.setColor(0xfffff0c0);
        if(since<.09f)c.drawCircle(x,y-size*.35f,size*(.25f+4*since),pen);
        for(int i=0;i<13;i++){
            double way=-Math.PI/2+(i-6)*.27;
            float far=since*(90+23*(i*5%7)),half=(3+i%4)*(1-since/.7f);
            float px=x+(float)Math.cos(way)*far,py=y-size*.3f+(float)Math.sin(way)*far+since*since*260;
            pen.setColor(i%3==0?0xffb4b9b0:0xff7e847b);
            c.drawRect(px-half,py-half*.8f,px+half,py+half*.8f,pen);
        }
    }
    /** The timber he works at: gone for the game, but it still lies there until the last stroke. */
    private void log(Canvas c,float ox,float oy){
        float gone=smooth(age,1.75f,2.2f);
        if(gone>=1)return;
        float x=ox+(deed.tile%180+.5f)*TILE,y=oy+(deed.tile/180+1)*TILE,size=GameView.sizeFor(deed.item)*(1-gone),hit=beat();
        art.draw(c,deed.item,x+(hit>.7f?(float)Math.sin(age*70)*2:0),y,size,size);
        if(age<deed.touch()||age>1.75f)return;
        float gap=kind==Deed.CHOP?.43f:.8f,since=(age-deed.touch())%gap,left=1-since/gap;
        pen.setColor(0xffe0b878);
        for(int i=0;i<7;i++){
            double way=-Math.PI/2+(i-3)*.34;
            float far=since*(70+17*(i*5%7)),px=x+(float)Math.cos(way)*far,py=y-size*.34f+(float)Math.sin(way)*far+since*since*230,r=3*left;
            c.drawRect(px-r,py-r*.5f,px+r,py+r*.5f,pen);
        }
    }

    private float handX(float x,int of){return x+side*(PlayerArt.HANDS[of][0]-.5f)*PlayerArt.SIZE;}
    private static float handY(float y,int of){return y-(1-PlayerArt.HANDS[of][1])*PlayerArt.SIZE;}

    /** After him: what he holds. (x,y) are his feet. */
    void end(Canvas c,GameEngine e,float ox,float oy,float x,float y){
        if(age<0)return;
        if(kind>=Deed.SHAKE){signs(c,x,y);return;}
        // His belt pouch.
        float bagX=x+side*4,bagY=y-46,hx=pose<0?x+side*13:handX(x,pose),hy=pose<0?y-38:handY(y,pose);
        if(blast>=0&&!behind(e))rock(c,ox,oy);
        switch(kind){
            case Deed.TAKE,Deed.CUT,Deed.GET->{
                float late=kind==Deed.CUT?.18f:0,reach=.30f+late,way=smooth(age,reach,.58f+late),in=smooth(age,.64f+late,.88f+late);
                boolean far=deed.tile>=0;
                if(kind==Deed.GET&&age<.12f||in>=1)return;
                float fromX=far?ox+(deed.tile%180+.5f)*TILE:handX(x,PlayerArt.HOLD),fromY=far?oy+(deed.tile/180+1)*TILE:handY(y,PlayerArt.HOLD)+10;
                float full=blast>=0?PIECE:far?GameView.sizeFor(deed.item):23,small=Math.min(full,23),size=(full+(small-full)*way)*(1-.85f*in);
                float toX=handX(x,PlayerArt.HOLD),toY=handY(y,PlayerArt.HOLD)+3;
                float tx=fromX+(toX-fromX)*way,ty=fromY+(toY-fromY)*way;
                art.draw(c,deed.item,tx+(bagX-tx)*in,ty+(bagY+10-ty)*in,size,size);
                if(kind==Deed.CUT&&pose==PlayerArt.BEND)tool(c,deed.tool,hx,hy,38+42*smooth(age,.18f,.40f)-30*smooth(age,.42f,.5f),36);
            }
            case Deed.CHOP,Deed.SAW->{
                if(!behind(e))log(c,ox,oy);
                if(pose<0)return;
                if(kind==Deed.CHOP)tool(c,deed.tool,hx,hy,pose==PlayerArt.RAISE?-70+25*beat():62,54);
                else tool(c,deed.tool,hx+side*5*(float)Math.sin(age*15),hy+2*(float)Math.sin(age*15),52,50);
            }
            case Deed.EAT,Deed.DRINK->{
                float left=kind==Deed.DRINK?1:age<.52f?1:age<.80f?.74f:age<1.08f?.46f:0;
                if(age<.10f||left==0||age>1.4f)return;
                float size=26*left*Math.min(1,(age-.10f)*8);
                if(pose<0){hy=y-34-27*smooth(age,.10f,.44f);} // On the way: he walks on with it.
                c.save();
                if(kind==Deed.DRINK&&pose!=PlayerArt.HOLD){
                    hx-=side*7;hy+=1;
                    c.rotate(-side*70*smooth(age,.40f,.62f)*(1-smooth(age,1.12f,1.36f)),hx,hy);
                }else if(pose==PlayerArt.BITE)hy+=(float)Math.sin(age*22);
                art.draw(c,deed.item,hx+side*2,hy+size*(pose==PlayerArt.HOLD?.2f:.42f),size,size);
                c.restore();
            }
            case Deed.MAKE->{
                if(age<1.24f&&pose>=0)tool(c,77,hx,hy,pose==PlayerArt.LIFT?-52+20*beat():58,38);
                else if(pose==PlayerArt.HOLD){
                    float rise=smooth(age,1.24f,1.5f),in=smooth(age,1.84f,2.1f),size=30*rise*(1-.85f*in);
                    art.draw(c,deed.item,hx+(bagX-hx)*in,hy+4+(bagY+10-hy)*in,size,size);
                }
            }
            default->{}
        }
    }

    private static Grip grip(int item){
        return switch(item){
            case 5->new Grip(.80f,.78f,true);
            case 77->new Grip(.72f,.78f,true);
            case 78->new Grip(.22f,.70f,false);
            case 76->new Grip(.76f,.76f,true);
            default->new Grip(.80f,.74f,true);
        };
    }
    /** In his fist, turned forward by `angle` from the way it is painted. */
    private void tool(Canvas c,int item,float x,float y,float angle,float size){
        Grip grip=grip(item);
        c.save();
        c.translate(x,y);c.scale(side,1);c.rotate(angle);
        if(grip.left)c.scale(-1,1);
        art.draw(c,item,(.5f-grip.x)*size,(1-grip.y)*size,size,size);
        c.restore();
    }
}
