package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;

/** What his hands do (Deed.java) over the 2D map: the pictures of the things themselves move, he bends a little. */
final class DeedView {
    private static final float TILE=48;
    private final GameView view;
    private final ItemArt art;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private float age=-1;
    private Deed deed;

    DeedView(GameView view,ItemArt art){this.view=view;this.art=art;}

    private static float smooth(float t,float from,float to){
        float s=Math.max(0,Math.min(1,(t-from)/(to-from)));
        return s*s*(3-2*s);
    }
    private static float there(float t,float from,float to,float back,float end){return smooth(t,from,to)*(1-smooth(t,back,end));}

    /** Before he is drawn; answers how tall he stands, 1 upright. */
    float begin(Canvas c,GameEngine e,float ox,float oy){
        deed=e.deed;
        // The first step ends it. Only food goes with him.
        if(e.walking&&deed.kind!=Deed.EAT&&deed.kind!=Deed.DRINK)deed.undo();
        age=deed.age(SystemClock.uptimeMillis(),view.screen==GameView.WORLD&&!view.activity.paused);
        if(age<0)return 1;
        if(heavy()&&deed.tile>=0&&(deed.tile/180+1)*TILE<=e.y*TILE+4)log(c,ox,oy);
        return switch(deed.kind){
            case Deed.TAKE,Deed.GET,Deed.PUT->1-.17f*there(age,0,.26f,.36f,.70f);
            case Deed.CUT->1-.17f*there(age,0,.26f,.54f,.90f);
            case Deed.MAKE->1-.13f*there(age,0,.26f,1.2f,1.5f);
            case Deed.CHOP,Deed.SAW->1-.06f*beat();
            default->1;
        };
    }
    private boolean heavy(){return deed.kind==Deed.CHOP||deed.kind==Deed.SAW;}
    /** 1 at a stroke, 0 between two. */
    private float beat(){
        float gap=deed.kind==Deed.CHOP?.43f:.8f,since=age-deed.touch(),last=deed.kind==Deed.CHOP?.86f:.8f;
        if(since>last+.3f)return 0;
        float part=since<0?1+since/deed.touch():since%gap/gap;
        return part>.6f?smooth(part,.6f,1):1-smooth(part,.1f,.4f);
    }
    /** The timber he works at: gone for the game, but it still lies there until the last stroke. */
    private void log(Canvas c,float ox,float oy){
        float gone=smooth(age,1.75f,2.2f);
        if(gone>=1)return;
        float x=ox+(deed.tile%180+.5f)*TILE,y=oy+(deed.tile/180+1)*TILE,size=GameView.sizeFor(deed.item)*(1-gone),hit=beat();
        art.draw(c,deed.item,x+(hit>.7f?(float)Math.sin(age*70)*2:0),y,size,size);
        if(hit<=.02f||age<deed.touch())return;
        float since=(age-deed.touch())%(deed.kind==Deed.CHOP?.43f:.8f);
        pen.setColor(0xffe0b878);
        for(int i=0;i<7;i++){
            double way=-Math.PI/2+(i-3)*.34;
            float far=since*(70+17*(i*5%7)),px=x+(float)Math.cos(way)*far,py=y-size*.34f+(float)Math.sin(way)*far+since*since*230;
            c.drawRect(px-2.4f,py-1.2f,px+2.4f,py+1.2f,pen);
        }
    }

    /** After him: what he holds. (x,y) are his feet. */
    void end(Canvas c,GameEngine e,float ox,float oy,float x,float y){
        if(age<0)return;
        int facing=e.playerFacing();
        float side=facing>=3&&facing<=5?-1:1;
        float bagX=x-side*9,bagY=y-34;
        switch(deed.kind){
            case Deed.TAKE,Deed.CUT,Deed.GET->{
                float late=deed.kind==Deed.CUT?.18f:0,reach=.30f+late,way=smooth(age,reach,.62f+late),in=smooth(age,.62f+late,.88f+late);
                boolean far=deed.tile>=0;
                float fromX=far?ox+(deed.tile%180+.5f)*TILE:x+side*18,fromY=far?oy+(deed.tile/180+1)*TILE:y;
                if(far)side=fromX<x-4?-1:fromX>x+4?1:side;
                if(deed.kind==Deed.CUT&&age<reach)tool(c,deed.tool,x+side*16,y-30,side,60+75*there(age,.18f,.40f,.42f,.5f),40);
                if(deed.kind==Deed.GET&&age<reach||in>=1)return;
                float full=GameView.sizeFor(deed.item),small=Math.min(full,30),size=(full+(small-full)*way)*(1-.85f*in);
                float hx=x+side*12,hy=y-46,tx=fromX+(hx-fromX)*way,ty=fromY+(hy-fromY)*way-26*(float)Math.sin(Math.PI*way);
                art.draw(c,deed.item,tx+(bagX-tx)*in,ty+(bagY+10-ty)*in,size,size);
            }
            case Deed.CHOP,Deed.SAW->{
                float tx=deed.tile<0?x:ox+(deed.tile%180+.5f)*TILE;
                side=tx<x-4?-1:tx>x+4?1:side;
                if((deed.tile/180+1)*TILE>e.y*TILE+4)log(c,ox,oy);
                if(age>1.7f)return;
                float hit=beat();
                if(deed.kind==Deed.CHOP)tool(c,deed.tool,x+side*(12+7*hit),y-46+16*hit,side,18+112*hit,52);
                else tool(c,deed.tool,x+side*(20+7*(float)Math.sin(age*15)),y-26,side,48,56);
            }
            case Deed.EAT,Deed.DRINK->{
                float up=there(age,.10f,.44f,1.2f,1.5f),left=deed.kind==Deed.DRINK?1:age<.52f?1:age<.80f?.74f:age<1.08f?.46f:0;
                if(age<.08f||left==0||age>1.5f)return;
                float size=30*left*Math.min(1,(age-.08f)*8),bob=deed.kind==Deed.EAT?2.5f*(float)Math.sin(age*22):0;
                float hx=x+side*(13-3*up),hy=y-34-27*up+bob;
                c.save();
                if(deed.kind==Deed.DRINK)c.rotate(-side*48*there(age,.44f,.66f,1.12f,1.36f),hx,hy-size/2);
                art.draw(c,deed.item,hx,hy+size*.3f,size,size);
                c.restore();
            }
            case Deed.MAKE->{
                if(age<1.24f)tool(c,77,x+side*17,y-26,side,20+90*Math.abs((float)Math.sin((age-.34f)*Math.PI/.8f+Math.PI/2)),40);
                else if(deed.tile<0){
                    float rise=smooth(age,1.24f,1.5f),in=smooth(age,1.86f,2.14f),size=38*rise*(1-.85f*in);
                    art.draw(c,deed.item,x+side*10*(1-in)+(bagX-x)*in,y-44-22*rise+46*in,size,size);
                }
            }
            default->{}
        }
    }
    /** The tools are painted leaning to the left; `angle` turns them forward, to the `side` he works at. */
    private void tool(Canvas c,int item,float x,float y,float side,float angle,float size){
        c.save();c.scale(side,1,x,y);c.rotate(angle,x,y);art.draw(c,item,x,y+size*.32f,size,size);c.restore();
    }
}
