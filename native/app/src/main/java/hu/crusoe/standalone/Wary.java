package hu.crusoe.standalone;

import java.util.HashMap;
import java.util.Map;

/**
 * The animals he hunts notice him. They look up, freeze, grow restless as he comes nearer and faster, and bolt:
 * a few quick tiles with a zigzag. Out of breath they stand, look back and calm down, and later walk home.
 * Who goes slowly, or keeps a tree or a boulder in between, gets close. An animal the player has chosen
 * stays, as ever, and a standing bowman is hardly noticed, so every way to hunt still works.
 * Attackers only show that they have seen him; what they do is up to GameEngine and Combat.
 *
 * Nothing of it is saved: an animal is saved where it stands, as before.
 */
final class Wary {
    /** So far from where it lives an animal bolts, in tiles; it walks back by itself. */
    static final int FAR=5;
    /** Nobody is noticed from farther away. */
    static final float SEES=6.1f;
    /** It looks up, and it stops grazing. */
    static final float LOOKS=.2f;
    private static final int WIDE=180,MOST=24;
    private static final float LOOK=.1f,CALM=.17f,BREATH=4.5f;
    private static final int[] DX={1,1,0,-1,-1,-1,0,1},DY={0,1,1,1,0,-1,-1,-1};

    private static final class Eye {
        int tile,item,run,zig=1;
        float alert,tired;
        // The step it is taking: from this tile, below 0 for none.
        int from=-1,last=-1;
        float gone,time;
        boolean on;
    }
    private final GameEngine game;
    private final Eye[] eyes=new Eye[MOST];
    private int count,area=-1;
    private final Map<Integer,Integer> steps=new HashMap<>();
    private float wait,speed,lastX,lastY;
    /** Told once, when the first animal runs from him. */
    private boolean told;
    /** Goes up whenever an animal goes to another tile. */
    int turns;

    Wary(GameEngine game){
        this.game=game;
        for(int i=0;i<MOST;i++)eyes[i]=new Eye();
    }
    void reset(){count=0;steps.clear();speed=0;wait=0;area=game.areaId();lastX=game.x;lastY=game.y;}

    private Eye eye(int tile){
        for(int i=0;i<count;i++)if(eyes[i].tile==tile)return eyes[i];
        return null;
    }
    private static boolean attacks(int item){return GameEngine.animalThreat(item)!=null;}

    /** How uneasy it is, 0 to 1. */
    float alert(int tile){Eye eye=count==0?null:eye(tile);return eye==null?0:eye.alert;}
    boolean bolts(int tile){Eye eye=count==0?null:eye(tile);return eye!=null&&eye.run>0;}
    /** It does not wander now. */
    boolean holds(int tile){Eye eye=count==0?null:eye(tile);return eye!=null&&!attacks(eye.item)&&(eye.from>=0||eye.run>0||eye.tired>0||eye.alert>LOOKS);}
    /** Steps under way, by the tile they lead to. */
    Map<Integer,Integer> steps(){return area==game.areaId()?steps:Map.of();}
    /** The steps of all animals. */
    Map<Integer,Integer> with(Map<Integer,Integer> walks){
        if(steps().isEmpty())return walks;
        Map<Integer,Integer> all=new HashMap<>(walks);
        all.putAll(steps);
        return all;
    }
    /** As Roam.joined: 1 when it comes from another step, 2 when it goes on after this one. */
    int joined(int tile){Eye eye=eye(tile);return eye==null||eye.from<0?0:(eye.on?1:0)+(eye.run>0?2:0);}
    /** The part of the step still ahead, 1 to 0; below 0 when the animal is not running. */
    float left(int tile){
        if(steps().isEmpty())return -1;
        Eye eye=eye(tile);
        if(eye==null||eye.from<0)return -1;
        return 1-Math.min(1,eye.gone/eye.time);
    }

    /** From how far he is noticed at a speed in tiles a second. */
    static float notice(float speed){return Math.min(SEES,1.2f+1.75f*speed);}
    /** Seconds for a tile, and how many it runs. */
    static float pace(int item){
        return switch(item){case 47->1f;case 41->.42f;case 46->.62f;case 61->.36f;default->.30f;};
    }
    private static int length(int item){return switch(item){case 47->1;case 41,46->3;default->5;};}

    /** Something frightened it: an arrow beside it, a wound. */
    void startle(int tile){
        if(!game.huntable(tile)||attacks(game.objectAt(tile)))return;
        if(area!=game.areaId())reset();
        Eye eye=watch(tile);
        if(eye==null)return;
        eye.alert=1;eye.tired=0;
        if(eye.run==0&&tile!=game.selected)eye.run=length(eye.item);
    }
    private Eye watch(int tile){
        Eye eye=eye(tile);
        if(eye!=null||count==MOST)return eye;
        eye=eyes[count++];
        eye.tile=tile;eye.item=game.objectAt(tile);eye.run=0;eye.alert=eye.tired=0;eye.from=eye.last=-1;
        eye.zig=(tile*7+tile/WIDE)%2==0?1:-1;
        return eye;
    }
    /** It went to another tile, walking or running. */
    void moved(int from,int to){Eye eye=count==0?null:eye(from);if(eye!=null)eye.tile=to;}

    void update(float dt){
        if(area!=game.areaId())reset();
        float way=(float)Math.hypot(game.x-lastX,game.y-lastY);
        lastX=game.x;lastY=game.y;
        if(dt<=0)return;
        speed+=((way>1?0:way/dt)-speed)*(1-(float)Math.exp(-6*dt));
        for(int i=0;i<count;i++)advance(eyes[i],dt);
        if((wait+=dt)<LOOK)return;
        look(wait);
        wait=0;
    }

    private void look(float passed){
        int size=game.mapSize(),r=(int)SEES+1,px=(int)game.x,py=(int)game.y;
        float reach=notice(speed);
        for(int ty=Math.max(0,py-r);ty<=Math.min(size-1,py+r);ty++)for(int tx=Math.max(0,px-r);tx<=Math.min(size-1,px+r);tx++){
            int tile=ty*WIDE+tx;
            if(!game.huntable(tile))continue;
            float far=(float)game.combat.distance(tile),seen=attacks(game.objectAt(tile))?Math.max(3.5f,reach):reach;
            if(far<seen&&covered(tile))seen*=.5f;
            if(far>=seen)continue;
            Eye eye=watch(tile);
            if(eye==null)continue;
            float rate=(.1f+.9f*(1-far/seen))*(.6f+.6f*speed);
            if(game.combat.drawing&&game.combat.target==tile)rate*=.5f;
            // What falls again below is added here.
            eye.alert=Math.min(1,eye.alert+(rate+CALM)*passed);
        }
        for(int i=count-1;i>=0;i--){
            Eye eye=eyes[i];
            eye.alert=Math.max(0,eye.alert-CALM*passed);
            if(game.objectAt(eye.tile)!=eye.item||!game.huntable(eye.tile)||eye.alert==0&&eye.from<0&&eye.run==0&&eye.tired<=0){
                if(eye.from>=0)steps.remove(eye.tile);
                eyes[i]=eyes[--count];
                eyes[count]=eye;
                continue;
            }
            if(attacks(eye.item))continue;
            boolean chosen=eye.tile==game.selected;
            if(chosen)eye.run=0;
            else if(eye.alert>.97f&&eye.run==0&&eye.tired<=0&&eye.from<0){
                eye.run=length(eye.item);
                if(!told)game.say("Az állat észrevett. Lassan vagy fák mögül közelebb jutsz hozzá.");
                told=true;
            }
        }
    }

    /** Something he cannot walk through stands between them. */
    private boolean covered(int tile){
        float x=game.visibleX(tile),y=game.visibleY(tile);
        int steps=(int)Math.ceil(game.combat.distance(tile)*2);
        for(int i=1;i<steps;i++){
            float t=i/(float)steps;
            int tx=(int)(game.x+(x-game.x)*t),ty=(int)(game.y+(y-game.y)*t),at=ty*WIDE+tx;
            if(at!=tile&&game.objectAt(at)<0&&!game.waterTile(tx,ty)&&!game.passable(tx,ty))return true;
        }
        return false;
    }

    private void advance(Eye eye,float dt){
        eye.tired=Math.max(0,eye.tired-dt);
        if(eye.from>=0){
            eye.gone+=dt;
            if(eye.gone<eye.time)return;
            steps.remove(eye.tile);
            eye.from=-1;
            float rest=eye.gone-eye.time;
            if(eye.run>0&&bolt(eye,true))eye.gone=Math.min(rest,eye.time*.5f);
        }else if(eye.run>0)bolt(eye,false);
    }
    /** The next tile of its flight. False when it stays where it is. */
    private boolean bolt(Eye eye,boolean on){
        int tile=eye.tile;
        float left=game.roam.left(tile);
        int origin=game.roam.stop(tile);
        if(origin!=tile){
            // It was just walking: that step ends first, quicker.
            eye.on=false;eye.from=origin;eye.time=.3f;eye.gone=.3f*(1-left);
            steps.put(tile,origin);
            return true;
        }
        int x=tile%WIDE,y=tile/WIDE,home=game.wildlifeHome(x,y,eye.item,FAR+1),best=-1;
        float awayX=x+.5f-game.x,awayY=y+.5f-game.y,far=Math.max(.01f,(float)Math.hypot(awayX,awayY)),most=-.15f;
        for(int d=0;d<8&&home>=0;d++){
            int nx=x+DX[d],ny=y+DY[d],next=ny*WIDE+nx;
            if(next==eye.last||!game.wildFree(nx,ny,home)||d%2==1&&!(open(nx,y)&&open(x,ny)))continue;
            if(Math.abs(nx-home%WIDE)+Math.abs(ny-home/WIDE)>FAR)continue;
            float length=d%2==1?1.4142f:1,gain=(float)Math.hypot(nx+.5-game.x,ny+.5-game.y)-far;
            // Away from him, first to the one side, then to the other.
            float side=(awayX*DY[d]-awayY*DX[d])/(far*length);
            float score=gain/length+.45f*side*eye.zig;
            if(gain>-.3f&&score>most){most=score;best=next;}
        }
        eye.zig=-eye.zig;
        if(best<0||--eye.run<0){
            // Cornered or out of breath.
            eye.run=0;eye.last=-1;eye.tired=BREATH;eye.alert=Math.min(eye.alert,.9f);
            return false;
        }
        game.moveAnimal(tile,best);
        eye.from=eye.last=tile;eye.on=on;eye.gone=0;
        eye.time=pace(eye.item)*(Math.abs(best-tile)==1||Math.abs(best-tile)==WIDE?1:1.4142f);
        steps.put(best,tile);
        turns++;
        if(eye.run==0){eye.last=-1;eye.tired=BREATH+eye.time;eye.alert=.9f;}
        return true;
    }
    private boolean open(int x,int y){return game.passable(x,y)&&!game.waterTile(x,y);}

    /** For the 3D view: who has seen him and how uneasy it is; below 0 an attacker. */
    void write(StringBuilder json){
        boolean any=false;
        for(int i=0;i<count;i++){
            Eye eye=eyes[i];
            if(eye.alert<.08f)continue;
            json.append(any?",[":",\"watch\":[[").append(eye.tile).append(',')
                .append(Math.round((attacks(eye.item)?-1:1)*eye.alert*50)/50f).append(']');
            any=true;
        }
        if(any)json.append(']');
    }
}
