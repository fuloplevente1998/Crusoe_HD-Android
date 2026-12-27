package hu.crusoe.standalone;

import java.util.Arrays;

/**
 * The way to a goal of the Journal, shown on the ground and on the maps. He walks it by himself.
 * One look over the island measures how far every tile is from the goal; from then on the way
 * from anywhere is a walk downhill, so a detour costs nothing. Not saved.
 */
final class Trail {
    /** Steps of a tile on the shown part, two dots each. */
    static final int AHEAD=15;
    private static final int WIDE=180,ALL=WIDE*WIDE,STRAIGHT=5,ACROSS=7,FAR=Integer.MAX_VALUE;
    private static final int[] DX={1,-1,0,0,1,1,-1,-1},DY={0,0,1,-1,1,-1,1,-1};

    private final GameEngine game;
    private int goal=-1,item,area,from=-1;
    private int[] far;
    // The tiles of the way from the goal's side back to him: the last one is where he stands.
    private int[] way=new int[64];
    private int length;
    private String told="[]";

    Trail(GameEngine game){this.game=game;}

    int goal(){return goal;}
    boolean shown(){return goal>=0;}
    /** Tiles of the way still ahead of him. */
    int left(){return goal<0||hidden()?0:Math.max(0,length-1);}
    /** The k-th tile ahead of him; 0 is his own. */
    int tile(int k){return way[length-1-k];}
    /** On the raft or under a roof there is nothing to follow. */
    private boolean hidden(){return game.afloat()||game.homestead.room.inside();}

    /** Shows the way to a tile, or says why there is none. */
    boolean show(int tile){
        hide();
        if(game.isDead())return false;
        if(game.afloat()){game.say("Előbb köss ki. Az utat a szárazföldön mutatom.");return false;}
        measure(tile);
        if(!trace()){
            hide();
            game.say(game.navigationFailure(tile));
            return false;
        }
        goal=tile;item=game.objectAt(tile);area=game.areaId();
        if(length<=1){arrive();return true;} // He stands beside it already.
        game.say("Fénylő pöttyök mutatják az utat. A Naplóban elrejtheted őket.");
        tell();
        return true;
    }

    void hide(){
        goal=from=-1;length=0;far=null;told="[]";
    }

    /** Once in a step of the game. Only a new tile under his feet makes it work. */
    void update(){
        if(goal<0||hidden())return;
        // Another island, or somebody has taken what lay there.
        if(area!=game.areaId()||game.objectAt(goal)!=item){hide();return;}
        int here=here();
        if(here==from)return;
        if(!follows(here)&&!trace()){
            // Something has closed the way, or he landed somewhere else: look again.
            measure(goal);
            if(!trace()){
                String why=game.navigationFailure(goal);
                hide();game.say(why);return;
            }
        }
        if(length<=1){
            arrive();
            return;
        }
        tell();
    }

    private void arrive(){
        int reached=goal;
        hide();
        if(game.objectAt(reached)>=0)game.selected=reached;
        game.say("Megérkeztél.");
    }

    private int here(){return (int)game.y*WIDE+(int)game.x;}

    /** Still on the shown way: only its near end is shorter. */
    private boolean follows(int here){
        for(int k=1;k<=Math.min(3,length-1);k++)if(tile(k)==here){
            length-=k;from=here;
            return open();
        }
        return false;
    }
    /** Whether he can still walk the part that is shown. */
    private boolean open(){
        for(int k=1;k<=Math.min(AHEAD,length-1);k++)if(!game.passable(tile(k)%WIDE,tile(k)/WIDE))return false;
        return true;
    }

    /** From his tile downhill to the goal. */
    private boolean trace(){
        int at=here(),steps=0;
        if(far==null)return false;
        from=at;
        int[] path=way;
        path[steps++]=at;
        while(far[at]>0){
            // FAR under his own feet: something was put down where he stands. He can still leave.
            int best=-1,least=FAR;
            for(int d=0;d<8;d++){
                int next=step(at,d);
                if(next>=0&&far[next]<far[at]&&least(far[next],d)<least){best=next;least=least(far[next],d);}
            }
            if(best<0)return false;
            if(steps==path.length)path=Arrays.copyOf(path,2*steps);
            path[steps++]=at=best;
        }
        for(int i=0,j=steps-1;i<j;i++,j--){int swap=path[i];path[i]=path[j];path[j]=swap;}
        way=path;length=steps;
        return open();
    }
    private static int least(int far,int direction){return far+(direction<4?STRAIGHT:ACROSS);}

    /** The neighbour in a direction he can step to, or -1. */
    private int step(int at,int direction){
        int x=at%WIDE+DX[direction],y=at/WIDE+DY[direction];
        if(!game.passable(x,y))return -1;
        if(direction>3&&(!game.passable(x,at/WIDE)||!game.passable(at%WIDE,y)))return -1;
        return y*WIDE+x;
    }

    /** How far every tile is from the goal, over the ways he can walk. */
    private void measure(int tile){
        far=new int[ALL];
        Arrays.fill(far,FAR);
        // A tile waits once at a time, so the ring never overflows.
        int[] queue=new int[ALL];
        boolean[] waits=new boolean[ALL];
        int head=0,tail=0,count=0;
        for(int end:game.arrivals(tile,game.objectAt(tile)<0))if(end>=0){
            far[end]=0;queue[tail++]=end;waits[end]=true;count++;
        }
        while(count>0){
            int at=queue[head];head=(head+1)%ALL;count--;waits[at]=false;
            for(int d=0;d<8;d++){
                int next=step(at,d);
                if(next<0)continue;
                int cost=least(far[at],d);
                if(cost>=far[next])continue;
                far[next]=cost;
                if(!waits[next]){waits[next]=true;queue[tail]=next;tail=(tail+1)%ALL;count++;}
            }
        }
    }

    /** Dots on the shown part: one on every tile, one between two. */
    int dots(){return 2*Math.min(AHEAD,left());}
    /** The place of the i-th dot in tiles, the corners of the way rounded. The dots stay where they are as he walks. */
    float dotX(int i){return dot(i,false)+.5f;}
    float dotY(int i){return dot(i,true)+.5f;}
    private float dot(int i,boolean down){
        int k=i/2+1;
        if(i%2==0)return (at(k-1,down)+at(k,down))/2;
        return (at(k-1,down)+2*at(k,down)+at(Math.min(length-1,k+1),down))/4;
    }
    private float at(int k,boolean down){int tile=tile(k);return down?tile/WIDE:tile%WIDE;}

    /** For the 3D view (waymarks.js): the goal, then the dots, in its tiles. */
    String told(){return hidden()?"[]":told;}
    private void tell(){
        StringBuilder json=new StringBuilder(16+12*AHEAD).append('[').append(goal%WIDE).append(',').append(goal/WIDE);
        for(int i=0;i<dots();i++)json.append(',').append(Math.round((dotX(i)-.5f)*100)/100f).append(',').append(Math.round((dotY(i)-.5f)*100)/100f);
        told=json.append(']').toString();
    }
}
