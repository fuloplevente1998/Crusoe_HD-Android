package hu.crusoe.standalone;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

/** The bow, the closing ring and the warnings over the 2D map, and the plates of a fight in both views. */
final class FightView {
    private static final int GOLD=0xffedc37e,WHITE=0xfff6efd9,FOAM=0xfffff3cf,DANGER=0xffff6b45;
    private static final float TILE=48;
    private final GameView view;
    private final IslandHud hud;
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final java.util.Random random=new java.util.Random();

    FightView(GameView view,IslandHud hud){this.view=view;this.hud=hud;pen.setStrokeCap(Paint.Cap.ROUND);}
    private Combat combat(){return view.activity.engine.combat;}

    // ---- the button

    private boolean struck;
    /** A finger came down: a blow falls and the bow is drawn at once, not when the finger lifts. */
    void press(GameView.WorldAction action){
        struck=action!=null&&action.tool()==GameView.STRIKE;
        if(struck){
            view.activity.engine.route.clear();
            if(combat().strike())view.activity.feedback();
        }else if(action!=null&&action.tool()==HarvestGame.BOW&&combat().draw(action.target())){
            view.activity.engine.route.clear();
            view.activity.feedback();
        }
    }
    void letGo(){
        struck=false;
        if(view.activity.engine!=null)combat().letGo();
    }
    /** The finger is up again. True when it had to do with the fight. */
    boolean release(){
        if(struck){struck=false;return true;}
        if(!combat().drawing)return false;
        boolean shot=combat().release(random.nextFloat()*6.2832f,random.nextFloat());
        if(shot)view.activity.feedback();
        else view.activity.engine.say("Tartsd nyomva a gombot, és engedd el, amikor a kör összeszűkült.");
        return true;
    }

    /** The animal the fight is about just now, or -1. */
    int focus(){
        Combat fight=combat();
        return fight.drawing?fight.target:fight.threat(3.2f);
    }

    /** He must see what he aims at. While he walks the stick keeps its direction, and the camera stays. */
    void look(IslandCamera camera,float dt){
        GameEngine e=view.activity.engine;
        int tile=e.combat.target;
        if(view.joyPointer<0&&tile>=0)camera.watch(e.visibleX(tile)-e.x,e.visibleY(tile)-e.y,view.width()>view.height()?.5f:.2f,dt);
    }

    // ---- over the map

    private Paint line(int color,float width){pen.setStyle(Paint.Style.STROKE);pen.setStrokeWidth(width);pen.setColor(color);return pen;}
    private Paint fill(int color){pen.setStyle(Paint.Style.FILL);pen.setColor(color);return pen;}

    void world(Canvas c,float ox,float oy){
        GameEngine e=view.activity.engine;
        Combat fight=e.combat;
        float x=ox+e.x*TILE,y=oy+e.y*TILE-46;
        int px=(int)e.x,py=(int)e.y;
        for(int ty=py-7;ty<=py+7;ty++)for(int tx=px-7;tx<=px+7;tx++){
            int tile=ty*180+tx;
            if(tx<0||ty<0||!e.huntable(tile))continue;
            float ax=ox+e.visibleX(tile)*TILE,ay=oy+e.visibleY(tile)*TILE;
            float size=GameView.sizeFor(e.objectAt(tile)),windup=e.windup(tile),left=fight.vigour(tile),flash=fight.flash(tile);
            if(windup>0){
                float r=20+20*(1-windup);
                c.drawCircle(ax,ay,r,line(Color.argb(90+(int)(150*windup),255,90,50),3.4f));
                view.field.mark(c,ax,ay-size+8,.9f+.35f*windup);
            }
            if(flash>0)c.drawCircle(ax,ay-size*.3f,size*.34f*(1.3f-flash*.4f),line(Color.argb((int)(230*flash),255,255,255),4));
            if(left<1){
                c.drawRoundRect(ax-20,ay-size+16,ax+20,ay-size+22,3,3,fill(0xcc102e2e));
                c.drawRoundRect(ax-19,ay-size+17,ax-19+38*left,ay-size+21,2,2,fill(0xffdd8c75));
            }
        }
        if(fight.drawing){
            float ax=ox+e.visibleX(fight.target)*TILE,ay=oy+e.visibleY(fight.target)*TILE-GameView.sizeFor(e.objectAt(fight.target))*.24f;
            float angle=(float)Math.toDegrees(Math.atan2(ay-y,ax-x)),strain=fight.strain();
            view.playerArt.bow(c,x,y,angle,strain);
            view.playerArt.arrow(c,x+arm(angle)*(24-13*strain),y+rise(angle)*(24-13*strain),angle);
            ring(c,ax,ay,13+fight.ring()*TILE*.8f,strain,fight.unaware(fight.target));
        }
        if(fight.flight>=0){
            float t=fight.flight,fx=ox+fight.fromX*TILE,fy=oy+fight.fromY*TILE-46,tx=ox+fight.toX*TILE,ty=oy+fight.toY*TILE-14;
            float lift=14*(float)Math.hypot(tx-fx,ty-fy)/TILE*.4f;
            float slope=ty-fy-4*lift*(1-2*t);
            view.playerArt.arrow(c,fx+(tx-fx)*t,fy+(ty-fy)*t-4*lift*t*(1-t),(float)Math.toDegrees(Math.atan2(slope,tx-fx)));
        }
        for(Combat.Lost arrow:fight.lost)view.playerArt.arrow(c,ox+arrow.x()*TILE,oy+arrow.y()*TILE-12,arrow.x()<arrow.fromX()?118:62);
        if(fight.stuck>0){
            c.saveLayerAlpha(ox+fight.toX*TILE-40,oy+fight.toY*TILE-50,ox+fight.toX*TILE+40,oy+fight.toY*TILE+20,(int)(255*Math.min(1,fight.stuck*2)));
            view.playerArt.arrow(c,ox+fight.toX*TILE,oy+fight.toY*TILE-12,fight.toX<fight.fromX?118:62);
            c.restore();
        }
        if(fight.swing<.3f){
            float t=fight.swing/.3f,angle=(float)Math.toDegrees(Math.atan2(fight.swingY,fight.swingX));
            float cx=x+arm(angle)*14,cy=y+10+rise(angle)*14;
            for(int i=0;i<3;i++)c.drawArc(cx-34+i*5,cy-34+i*5,cx+34-i*5,cy+34-i*5,angle-75+60*t,20+110*t,false,
                line(Color.argb((int)(210*(1-t)/(i+1)),255,250,225),7-i*2));
        }
    }
    private static float arm(float degrees){return (float)Math.cos(Math.toRadians(degrees));}
    private static float rise(float degrees){return (float)Math.sin(Math.toRadians(degrees));}

    /** Green while the animal has not noticed him: a full draw hits twice as hard then. */
    private void ring(Canvas c,float x,float y,float r,float strain,boolean unaware){
        int color=unaware?0xffa6e07a:strain>=1?0xffffd27a:FOAM;
        for(int pass=0;pass<2;pass++){
            Paint paint=pass==0?line(0x99102e2e,5.5f):line(color,3);
            c.drawCircle(x,y,r,paint);
            for(int i=0;i<4;i++){
                double a=i*Math.PI/2;
                float cos=(float)Math.cos(a),sin=(float)Math.sin(a);
                c.drawLine(x+cos*(r-7),y+sin*(r-7),x+cos*(r+7),y+sin*(r+7),paint);
            }
        }
        c.drawArc(x-r-8,y-r-8,x+r+8,y+r+8,-90,360*strain,false,line(0xffe0a040,4));
    }

    // ---- plates

    void hud(Canvas c){
        GameEngine e=view.activity.engine;
        Combat fight=e.combat;
        int threat=fight.threat(3.2f),tile=focus();
        if(tile>=0&&(fight.drawing||e.windup(tile)>0||fight.armed()||fight.weapon()>=0)){
            String name=Texts.t(e.data.items[e.objectAt(tile)].name);
            boolean strikes=e.windup(tile)>0;
            String words=tile!=threat?name:name+" · "+Texts.t(strikes?"támad!":"közeledik");
            view.field.pill(c,words,view.field.plateX(),view.fightPlateTop(),24,strikes?DANGER:WHITE);
        }
        if(!fight.drawing)return;
        boolean thumbs=view.activity.twoHanded(),wide=view.width()>view.height();
        view.field.pill(c,Texts.t("Nyíl")+" "+fight.arrows(),thumbs?view.field.buttonX()-150:view.width()-223,
            thumbs?view.field.buttonY()-16:view.height()-(wide?144:246),20,GOLD);
    }
}
