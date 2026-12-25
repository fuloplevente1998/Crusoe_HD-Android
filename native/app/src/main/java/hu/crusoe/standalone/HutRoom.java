package hu.crusoe.standalone;

import java.io.IOException;
import java.util.Arrays;

/**
 * The hut from the inside: a room of 7 by 5 cells, larger than the hut looks from the beach.
 * While he is in it he stands at its door for everything else in the game, so a saved game
 * always goes on outside. Only the places of the furniture are saved.
 */
final class HutRoom {
    static final int WIDE=7, DEEP=5, DOOR=4*WIDE+3, CHEST=6;
    /** The furniture, in the order of Hut.NAMES. */
    static final int BED=0, TABLE=1, SHELF=2, LAMP=3, TROPHIES=4, RUG=5;
    /** From this field of ExpansionState.sea on: 1 + cell * 4 + turn, or 0 where it was first put. */
    static final int PLACES=24, END=30;
    /** The share of a tile of the island a cell takes in the 3D view. */
    static final float CELL=.5f;
    private static final int[] FIRST={0,(1*WIDE+4)*4,5*4,(2*WIDE+3)*4,3*4,(2*WIDE+2)*4};
    /** Walls with a window: cell * 4 + turn. The door is in the south wall. */
    static final int[] WINDOWS={2*4,(2*WIDE+6)*4+1,(4*WIDE+1)*4+2,(4*WIDE+5)*4+2,(2*WIDE)*4+3};
    private static final int[] GUEST={3*WIDE+5,3*WIDE+1,2*WIDE+5,3*WIDE+4,2*WIDE+1};
    private static final float SPEED=3.4f, BODY=.27f, FADE=.28f;

    private final GameEngine game;
    private final Homestead home;
    private boolean inside, going;
    private float shade;
    /** His feet, in cells from the north-west corner. */
    float x=3.5f, y=3.8f;
    private int held=-1, turn;
    /** Counts every way in and out, for the camera. */
    int changes;

    HutRoom(GameEngine game,Homestead home){this.game=game;this.home=home;}

    static boolean valid(int[] f){
        for(int i=PLACES;i<END;i++)if(f[i]>WIDE*DEEP*4)return false;
        if(f[PLACES]>0&&foot(f[PLACES]-1)<0)return false;
        return true;
    }
    boolean inside(){return inside;}
    /** How dark the change between inside and outside is now, 0 to 1. */
    float shade(){return shade;}
    boolean busy(){return going;}
    /** What he carries to another place, or -1. */
    int held(){return held;}
    boolean lit(){return home.hut.has(LAMP)&&held!=LAMP&&Exposure.darkness(game.hour)>0;}

    /** Cell * 4 + turn of a piece. The one in his hands is where it would be put down. */
    int place(int thing){
        if(thing==held)return aim();
        return kept(thing);
    }
    private int kept(int thing){int at=game.expansion.sea[PLACES+thing];return at==0?FIRST[thing]:at-1;}

    // ---- in and out

    void go(){if(!going){going=true;game.stop();}}
    /** Every frame while the game runs, after GameEngine.update. */
    void tick(float dt,float joyX,float joyY){
        if(inside&&(home.hut.tile()<0||game.isDead()||game.afloat()||!game.inIsland()))leave();
        if(going){
            shade=Math.min(1,shade+dt/FADE);
            if(shade==1){going=false;if(inside)leave();else enter();}
            return;
        }
        shade=Math.max(0,shade-dt/FADE);
        if(inside)walk(dt,joyX,joyY);
    }
    /** Without the pause at the door, when he sets out for a place on the map. */
    void out(){if(inside)leave();shade=1;}
    private void enter(){
        if(home.hut.action()!=Hut.ENTER)return;
        inside=true;held=-1;changes++;
        boolean[] full=solid(-1);
        x=3.5f;y=full[DOOR-WIDE]?4.4f:full[DOOR-2*WIDE]?3.4f:2.8f;
        game.selected=home.hut.tile();
        game.face(0,-1);
    }
    private void leave(){
        inside=false;held=-1;changes++;
        game.face(0,1);
    }
    private void walk(float dt,float joyX,float joyY){
        float push=(float)Math.hypot(joyX,joyY);
        if(!(push>.12f))return;
        float step=SPEED*dt*Math.min(1,push)/push,wasX=x,wasY=y;
        if(open(x+joyX*step,y))x+=joyX*step;
        if(open(x,y+joyY*step))y+=joyY*step;
        float way=(float)Math.hypot(x-wasX,y-wasY);
        game.face(joyX,joyY);
        if(way==0)return;
        game.walking=true;
        game.animation=(game.animation+way*CELL*8/1.3f)%8;
        if(y>DEEP+.1f)go();
    }
    private boolean open(float toX,float toY){
        boolean door=toX>3+BODY&&toX<4-BODY;
        if(toX<BODY||toX>WIDE-BODY||toY<BODY||toY>DEEP-BODY&&!door)return false;
        boolean[] full=solid(held);
        for(int cell=0;cell<full.length;cell++){
            if(!full[cell])continue;
            float dx=toX-Math.max(cell%WIDE,Math.min(cell%WIDE+1,toX)),dy=toY-Math.max(cell/WIDE,Math.min(cell/WIDE+1,toY));
            float wasX=x-Math.max(cell%WIDE,Math.min(cell%WIDE+1,x)),wasY=y-Math.max(cell/WIDE,Math.min(cell/WIDE+1,y));
            float near=dx*dx+dy*dy;
            // He can always step away from what was put down beside him.
            if(near<BODY*BODY&&near<=wasX*wasX+wasY*wasY)return false;
        }
        return true;
    }

    // ---- the furniture

    private static boolean stands(int thing){return thing<=SHELF;}
    /** The second cell of the bed, or -1 when it is no longer in the room. */
    private static int foot(int at){
        int cell=at/4,col=cell%WIDE,row=cell/WIDE;
        switch(at&3){case 0->row++;case 1->col--;case 2->row--;default->col++;}
        return col<0||row<0||col>=WIDE||row>=DEEP?-1:row*WIDE+col;
    }
    private boolean[] solid(int without){
        boolean[] full=new boolean[WIDE*DEEP];
        full[CHEST]=true;
        for(int i=BED;i<=SHELF;i++)if(i!=without&&home.hut.has(i)){
            full[kept(i)/4]=true;
            if(i==BED&&foot(kept(i))>=0)full[foot(kept(i))]=true;
        }
        return full;
    }
    private static boolean onWall(int at){
        int col=at/4%WIDE,row=at/4/WIDE;
        for(int window:WINDOWS)if(window==at)return false;
        return switch(at&3){case 0->row==0;case 1->col==WIDE-1;case 2->row==DEEP-1&&at/4!=DOOR;default->col==0;};
    }
    boolean fits(int thing,int at){
        int cell=at/4;
        if(at<0||cell>=WIDE*DEEP)return false;
        if(thing==LAMP)return true;
        if(thing==TROPHIES)return onWall(at);
        if(thing==RUG)return cell%WIDE<WIDE-1&&cell/WIDE<DEEP-1;
        boolean[] full=solid(thing);
        int foot=thing==BED?foot(at):cell;
        if(foot<0||full[cell]||full[foot]||cell==DOOR||foot==DOOR)return false;
        int here=Math.min(DEEP-1,(int)y)*WIDE+(int)x;
        if(inside&&(cell==here||foot==here))return false;
        full[cell]=full[foot]=true;
        return connected(full);
    }
    /** Whether every free cell can still be walked to from the door. */
    private static boolean connected(boolean[] full){
        boolean[] seen=full.clone();
        int[] way=new int[seen.length];
        int from=0,to=0;
        way[to++]=DOOR;seen[DOOR]=true;
        while(from<to){
            int cell=way[from++];
            for(int next:new int[]{cell%WIDE>0?cell-1:-1,cell%WIDE<WIDE-1?cell+1:-1,cell-WIDE,cell+WIDE})
                if(next>=0&&next<seen.length&&!seen[next]){seen[next]=true;way[to++]=next;}
        }
        for(boolean reached:seen)if(!reached)return false;
        return true;
    }
    /** The place in front of him, for what he carries. */
    private int aim(){
        double way=game.playerFacing()*Math.PI/4;
        int col=limit((int)Math.floor(x+1.05*Math.cos(way)),WIDE),row=limit((int)Math.floor(y+1.05*Math.sin(way)),DEEP);
        if(held==TROPHIES){
            boolean across=Math.abs(Math.cos(way))>.8;
            if(across)return row*WIDE*4+(Math.cos(way)>0?(WIDE-1)*4+1:3);
            return Math.sin(way)>0?((DEEP-1)*WIDE+col)*4+2:col*4;
        }
        if(held==RUG){col=Math.min(col,WIDE-2);row=Math.min(row,DEEP-2);}
        return (row*WIDE+col)*4+turn;
    }
    private static int limit(int at,int size){return Math.max(0,Math.min(size-1,at));}
    boolean fits(){return held>=0&&fits(held,aim());}
    boolean turns(){return held>=0&&held!=TROPHIES&&held!=LAMP;}
    void turn(){turn=turn+1&3;}
    void letGo(){held=-1;}
    void lift(int thing){
        if(!inside||!home.hut.has(thing))return;
        held=-1;turn=kept(thing)&3;held=thing;
    }
    /** What stands or hangs beside him and can be moved, or -1. */
    int beside(){
        int best=-1;
        double closest=1.35;
        for(int i=0;i<Hut.COUNT;i++)if(home.hut.has(i)){
            double away=distance(i)+(i==RUG?.4:0);
            if(away<closest){closest=away;best=i;}
        }
        return best;
    }
    private double distance(int thing){
        int at=kept(thing);
        double away=distance(at/4,0);
        if(thing==BED)away=Math.min(away,distance(foot(at),0));
        return thing==RUG?distance(at/4,.5):away;
    }
    private double distance(int cell,double more){return Math.hypot(cell%WIDE+.5+more-x,cell/WIDE+.5+more-y);}
    boolean near(int thing){return home.hut.has(thing)&&held!=thing&&distance(thing)<1.35;}
    boolean atChest(){return distance(CHEST,0)<1.35;}
    boolean atDoor(){return distance(DOOR,0)<1.2;}

    String putDown(GameEngine.SaveCommit save)throws IOException {
        if(held<0)return "";
        int thing=held,at=aim();
        if(!fits(thing,at))return home.tell(thing==TROPHIES?"Ide nem fér: ablak vagy ajtó van a falon.":"Ide nem fér. Az útnak szabadon kell maradnia.");
        String done=home.doing("A helyén van.",()->game.expansion.sea[PLACES+thing]=at+1,save);
        held=-1;
        return done;
    }
    /** For something just made: its first place, or the nearest free one. */
    int freePlace(int thing){
        if(fits(thing,FIRST[thing]))return FIRST[thing];
        for(int at=0;at<WIDE*DEEP*4;at++)if(fits(thing,at))return at;
        return -1;
    }

    // ---- company

    /** In the evening Friday looks in on every other day. The cell he sits in, or -1. */
    int guest(){
        if(!home.friday.helps()||game.day%2!=0||game.hour<17.5f||game.hour>=21)return -1;
        boolean[] full=solid(-1);
        for(int cell:GUEST)if(!full[cell])return cell;
        return -1;
    }
    boolean atGuest(){return guest()>=0&&distance(guest(),0)<1.6;}

    // ---- for the 3D view

    /** Where he is on the island, in the renderer's tiles. */
    float islandX(){return home.hut.tile()%180+(x-WIDE/2f)*CELL;}
    float islandZ(){return home.hut.tile()/180+(y-DEEP/2f)*CELL;}
    void write(StringBuilder json){
        if(!inside)return;
        json.append(",\"room\":{\"tile\":").append(home.hut.tile()).append(",\"things\":[");
        boolean first=true;
        for(int i=0;i<Hut.COUNT;i++)if(home.hut.has(i)){
            if(!first)json.append(',');
            first=false;
            int at=place(i);
            json.append(Arrays.toString(new int[]{i,at/4%WIDE,at/4/WIDE,at&3}).replace(" ",""));
        }
        json.append("],\"held\":").append(held).append(",\"fits\":").append(fits()?1:0)
            .append(",\"lit\":").append(lit()?1:0).append(",\"guest\":").append(guest())
            .append(",\"letters\":").append(home.sea.letters()).append(",\"medals\":").append(home.medals.count()).append('}');
    }
}
