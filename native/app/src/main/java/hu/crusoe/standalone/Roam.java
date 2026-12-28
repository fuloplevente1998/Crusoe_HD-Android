package hu.crusoe.standalone;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * The ordinary walk of the animals around him. Each has a rhythm of its own: it stands and grazes for a while, then goes
 * one tile or a few, at its own pace and now and then in a hurry. No two nearby ones keep step.
 * How near an attacker comes and how often it may, is as it always was: a tile in three seconds or so.
 * What makes them look up and bolt is in Wary.
 *
 * Nothing of it is saved: an animal is saved where it stands, and its home is found again from the original island.
 */
final class Roam {
    /** They walk within so many tiles of him, and so far from where they live. */
    static final int VIEW=8,RANGE=2;
    private static final int WIDE=180,MOST=80;
    private static final float LOOK=.25f;
    // Round the compass; the odd ones go aslant.
    private static final int[] DX={0,-1,-1,-1,0,1,1,1},DY={1,1,0,-1,-1,-1,0,1};

    private static final class Walk {
        int tile,item;
        // The step it is taking: from this tile, below 0 for none; its direction, and how many are to follow.
        int from=-1,way,more;
        float wait,gone,time,pace;
        /** It was under way before this step, and will be after it. */
        boolean before,after;
        /** An attacker close to him, or one that flees: single steps at a fixed pace. */
        boolean pressed;
    }
    private final GameEngine game;
    private final Walk[] walks=new Walk[MOST];
    private int count,area=-1;
    private float look;
    private final Map<Integer,Integer> steps=new HashMap<>();
    private final Map<Integer,Integer> seen=Collections.unmodifiableMap(steps);
    /** Checks put their own in, to know what comes. */
    Random luck=new Random(1719);
    /** Goes up whenever an animal goes to another tile. */
    int turns;

    Roam(GameEngine game){
        this.game=game;
        for(int i=0;i<MOST;i++)walks[i]=new Walk();
    }
    void reset(){count=0;look=0;steps.clear();area=game.areaId();}

    private Walk walk(int tile){
        for(int i=0;i<count;i++)if(walks[i].tile==tile)return walks[i];
        return null;
    }
    /** Steps under way: from where, by the tile they lead to. */
    Map<Integer,Integer> steps(){return area==game.areaId()?seen:Map.of();}
    /** The part of the step still ahead, 1 to 0. */
    float left(int tile){
        if(steps().isEmpty())return 0;
        Walk walk=walk(tile);
        return walk==null||walk.from<0?0:1-done(walk);
    }
    /** 1: it comes from another step, 2: it goes on after this one. */
    int joined(int tile){
        Walk walk=steps().isEmpty()?null:walk(tile);
        return walk==null||walk.from<0?0:(walk.before?1:0)+(walk.after?2:0);
    }
    /** It sets off gently and comes to rest gently, and goes evenly in between. */
    private static float done(Walk w){
        float t=Math.min(1,w.gone/w.time),u=1-t;
        if(w.before)return w.after?t:1-u*u*(1.5f-.5f*u);
        return w.after?t*t*(1.5f-.5f*t):t*t*(3-2*t);
    }
    /** Ends the step for one that starts to run. Returns where it came from, or the tile itself. */
    int stop(int tile){
        Walk walk=walk(tile);
        if(walk==null)return tile;
        int from=walk.from;
        walk.from=-1;walk.more=0;walk.wait=between(1,3);
        steps.remove(tile);
        return from<0?tile:from;
    }
    /** It went to another tile, by itself or running. */
    void moved(int from,int to){Walk walk=walk(from);if(walk!=null)walk.tile=to;}

    private float between(float least,float most){return least+(most-least)*luck.nextFloat();}

    void update(float dt){
        if(area!=game.areaId())reset();
        if((look-=dt)<=0){look=LOOK;look();}
        for(int i=0;i<count;i++)advance(walks[i],dt);
    }

    private void look(){
        int px=(int)game.x,py=(int)game.y,size=game.mapSize();
        for(int i=count-1;i>=0;i--){
            Walk w=walks[i];
            boolean near=Math.abs(w.tile%WIDE-px)<=VIEW&&Math.abs(w.tile/WIDE-py)<=VIEW;
            if(game.objectAt(w.tile)==w.item&&(near||w.from>=0))continue;
            if(w.from>=0)steps.remove(w.tile);
            walks[i]=walks[--count];walks[count]=w;
        }
        for(int y=Math.max(0,py-VIEW);y<=Math.min(size-1,py+VIEW);y++)for(int x=Math.max(0,px-VIEW);x<=Math.min(size-1,px+VIEW);x++){
            int tile=y*WIDE+x,item=game.objectAt(tile);
            if(count==MOST||!game.isRoamingSpecies(item)&&!swims(tile,item)||walk(tile)!=null)continue;
            Walk w=walks[count++];
            w.tile=tile;w.item=item;w.from=-1;w.more=0;
            w.wait=between(0,3);
        }
        // Close to him nobody waits longer than an attacker takes from step to step.
        for(int i=0;i<count;i++)if(walks[i].from<0&&walks[i].wait>3&&close(walks[i]))walks[i].wait=between(1.5f,3);
    }
    private boolean swims(int tile,int item){return item==GameEngine.SHARK_ITEM&&game.inIsland()&&game.waterTile(tile%WIDE,tile/WIDE);}
    private static boolean attacks(int item){return GameEngine.animalThreat(item)!=null;}
    // Snakes remain local ambush hazards, not pursuing predators.
    private static boolean hunts(int item){return item==42||item==43;}
    /** He stands within two tiles, and that moves it: a hunter comes, a harmless one goes. */
    private boolean close(Walk w){
        return !game.walking&&Math.abs(w.tile%WIDE-(int)game.x)<=2&&Math.abs(w.tile/WIDE-(int)game.y)<=2
            &&w.item!=GameEngine.SHARK_ITEM&&(hunts(w.item)||!attacks(w.item));
    }

    private void advance(Walk w,float dt){
        if(w.from>=0){
            w.gone+=dt;
            if(w.gone<w.time)return;
            float rest=w.gone-w.time;
            steps.remove(w.tile);
            w.from=-1;
            if(w.after&&step(w,w.way,true)){w.gone=Math.min(rest,w.time*.5f);return;}
            w.wait=pause(w);
            return;
        }
        if((w.wait-=dt)<=0&&!step(w,-1,false))w.wait=between(1,3);
    }
    private float pause(Walk w){
        w.more=0;
        if(w.pressed)return Math.max(.1f,(game.combat.scared(w.tile)?between(1.2f,1.8f):between(2.4f,3.6f))-w.time);
        return between(1,4.4f);
    }

    /** Sets out, or goes on in the direction it has planned. False when it stays. */
    private boolean step(Walk w,int planned,boolean on){
        int tile=w.tile,x=tile%WIDE,y=tile/WIDE;
        if(tile==game.selected||game.objectAt(tile)!=w.item||!game.huntable(tile)&&!swims(tile,w.item))return false;
        int home=game.wildlifeHome(x,y,w.item,RANGE);
        // One that bolted (Wary) walks back to where it lives.
        boolean astray=home<0;
        if(astray)home=game.wildlifeHome(x,y,w.item,Wary.FAR+1);
        if(home<0)return false;
        boolean flees=!astray&&game.combat.scared(tile),alert=flees||!astray&&close(w),hunter=hunts(w.item)&&!flees;
        // Hold contact for the damage timer. Others can retreat, but never leave their home range or cross a route.
        if(alert&&hunter&&Math.abs(x-(int)game.x)<=1&&Math.abs(y-(int)game.y)<=1||game.wary.bolts(tile)||!alert&&game.wary.holds(tile))return false;
        w.pressed=alert;
        int way=on&&!alert&&free(w,tile,planned,home,astray,false,hunter)?planned:-1;
        if(way<0){
            if(on)return false;
            // To him or away from him it goes straight, as ever.
            int first=luck.nextInt(8),turn=luck.nextInt(4)*2+1;
            for(int i=0;i<8&&way<0;i++){int d=first+i*turn&7;if((!alert||d%2==0)&&free(w,tile,d,home,astray,alert,hunter))way=d;}
            if(way<0)return false;
            plan(w,alert,astray);
        }else w.more--;
        int next=tile+DY[way]*WIDE+DX[way];
        game.moveAnimal(tile,next);
        steps.put(next,tile);
        turns++;
        w.from=tile;w.way=way;w.gone=0;w.before=on;
        w.after=w.more>0&&ahead(w,home,astray,hunter);
        w.time=alert?flees?1:1.15f:w.pace*(way%2==1?1.4142f:1)*(w.before?w.after?1:1.5f:w.after?1.5f:1.6f);
        return true;
    }
    /** How far it means to go, and how fast. */
    private void plan(Walk w,boolean alert,boolean astray){
        float how=luck.nextFloat();
        boolean calm=attacks(w.item),hurry=!calm&&!alert&&how>.86f;
        w.more=alert?0:astray?2:calm?how<.6f?0:1:how<.42f?0:how<.74f?1:how<.86f?2:3;
        w.pace=Math.max(hurry?between(.38f,.5f):between(.72f,1.12f),1.35f*Wary.pace(w.item));
    }
    /** Mostly straight on, sometimes with a bend, never back. */
    private boolean ahead(Walk w,int home,boolean astray,boolean hunter){
        int side=luck.nextInt(2)*2-1,straight=w.way;
        boolean bends=luck.nextFloat()<.3f;
        for(int i=0;i<5;i++){
            // Half a turn to the one side or the other, a whole one only when there is no other way.
            int d=straight+(i==(bends?1:0)?0:i<2?side:i==2?-side:i==3?2*side:-2*side)&7;
            if(free(w,w.tile,d,home,astray,false,hunter)){w.way=d;return true;}
        }
        return false;
    }
    private boolean open(Walk w,int x,int y){
        if(x==(int)game.x&&y==(int)game.y)return false;
        return w.item==GameEngine.SHARK_ITEM?game.openSeaForShark(x,y):game.passable(x,y)&&!game.waterTile(x,y);
    }
    private static int away(int a,int b){return Math.abs(a%WIDE-b%WIDE)+Math.abs(a/WIDE-b/WIDE);}
    private boolean free(Walk w,int tile,int d,int home,boolean astray,boolean alert,boolean hunter){
        int x=tile%WIDE,y=tile/WIDE,nx=x+DX[d],ny=y+DY[d],px=(int)game.x,py=(int)game.y,next=ny*WIDE+nx;
        if(!open(w,nx,ny))return false;
        // Aslant it does not brush past a trunk, a boulder or him.
        if(d%2==1&&!(open(w,nx,y)&&open(w,x,ny)))return false;
        if(hunter&&game.exposure.guarded(nx,ny)&&!game.exposure.guarded(x,y))return false;
        if(alert){
            int now=Math.abs(x-px)+Math.abs(y-py),then=Math.abs(nx-px)+Math.abs(ny-py);
            if(hunter?then>=now:then<=now)return false;
        }
        return game.unclaimed(next,home)&&(astray?away(next,home)<away(tile,home):game.wildlifeHome(nx,ny,w.item,RANGE)==home);
    }
}
