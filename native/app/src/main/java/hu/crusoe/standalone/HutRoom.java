package hu.crusoe.standalone;

import java.io.IOException;
import java.util.Arrays;

/**
 * The hut from the inside: a room of 7 by 5 cells, larger than the hut looks from the beach.
 * The tent is one of 3 by 4, with the door in the middle of its south side too.
 * While he is in it he stands at its door for everything else in the game, so a saved game
 * always goes on outside. Only the places of the furniture are saved.
 */
final class HutRoom {
    static final int TENT_WIDE=3, TENT_DEEP=4;
    static final int WIDE=7, DEEP=5, DOOR=4*WIDE+3, CHEST=6;
    /** The furniture, in the order of Hut.NAMES. */
    static final int BED=0, TABLE=1, SHELF=2, LAMP=3, TROPHIES=4, RUG=5;
    /** From this field of ExpansionState.sea on: 1 + cell * 4 + turn, or 0 where it was first put. */
    static final int PLACES=24, END=30;
    /** The share of a tile of the island a cell takes in the 3D view. */
    static final float CELL=.5f;
    private static final int[] FIRST={0,(1*WIDE+4)*4,5*4,(2*WIDE+3)*4,3*4,(2*WIDE+2)*4}, TENT_FIRST={0,0,2*4,(TENT_WIDE+1)*4,0,0};
    /** Walls with a window: cell * 4 + turn. The door is in the south wall. */
    static final int[] WINDOWS={2*4,(2*WIDE+6)*4+1,(4*WIDE+1)*4+2,(4*WIDE+5)*4+2,(2*WIDE)*4+3};
    private static final int[] GUEST={3*WIDE+5,3*WIDE+1,2*WIDE+5,3*WIDE+4,2*WIDE+1};
    private static final float SPEED=3.4f, BODY=.27f, FADE=.28f;

    private final GameEngine game;
    private final Homestead home;
    private boolean inside, going;
    /** The door of the hut, closed from the inside. Only while he is in there, never saved. */
    private boolean shut;
    private float shade;
    /** His feet, in cells from the north-west corner. */
    float x=3.5f, y=3.8f;
    private int held=-1, turn;
    /** Counts every way in and out, for the camera. */
    int changes;

    /** The one he is in, or stood beside last. */
    private Hut place;
    private int wide=WIDE, deep=DEEP;
    HutRoom(GameEngine game,Homestead home){this.game=game;this.home=home;place=home.hut;}

    boolean tent(){return place.tent;}
    Hut place(){return place;}
    int wide(){return wide;}
    int deep(){return deep;}
    int door(){return (deep-1)*wide+wide/2;}
    /** The furniture is that of this one from now on, unless he is inside another. */
    void beside(Hut one){
        if(inside||place==one)return;
        place=one;wide=one.tent?TENT_WIDE:WIDE;deep=one.tent?TENT_DEEP:DEEP;held=-1;
    }
    static int field(boolean tent,int thing){return tent?Hut.TENT_THINGS+(thing==BED?1:thing==SHELF?2:3):PLACES+thing;}

    static boolean valid(int[] f){
        for(int i=PLACES;i<END;i++)if(f[i]>WIDE*DEEP*4)return false;
        for(int i=Hut.TENT_THINGS+1;i<PLACES;i++)if(f[i]>TENT_WIDE*TENT_DEEP*4)return false;
        if(f[PLACES]>0&&foot(f[PLACES]-1,WIDE,DEEP)<0)return false;
        int bag=f[Hut.TENT_THINGS+1];
        if(bag>0&&foot(bag-1,TENT_WIDE,TENT_DEEP)<0)return false;
        return true;
    }
    boolean inside(){return inside;}
    /** How dark the change between inside and outside is now, 0 to 1. */
    float shade(){return shade;}
    boolean busy(){return going;}
    boolean shut(){return shut;}
    /** Closes or opens the door he stands at. The tent has none. */
    void swing(){if(inside&&!going&&!tent()&&atDoor())shut=!shut;}
    /** What he carries to another place, or -1. */
    int held(){return held;}
    boolean lit(){return place.has(LAMP)&&held!=LAMP&&!place.lampOut()&&gloomy();}
    /** Dark enough in here for the lantern. */
    private boolean gloomy(){return Exposure.darkness(game.hour)>0||shutters();}
    /** The shutters of the hut are closed. Unlike the door they stay so when he goes out, and are saved. */
    boolean shutters(){return !tent()&&place.closed();}
    /** At a window, and toward the night at the door too, he can close them all or open them again. */
    boolean atShutters(){
        if(tent())return false;
        if(atDoor()&&(shutters()||game.hour>=17||game.hour<7))return true;
        for(int window:WINDOWS)if(distance(window/4,0)<1.1)return true;
        return false;
    }
    /** Closes all of the hut for the night, the door with it, or opens the windows. */
    void turnShutters(){
        if(!inside||going||!atShutters())return;
        place.turnShutters();shut=shutters();
    }
    /** He can reach the hanging lantern, and it matters whether it burns. */
    boolean atLamp(){return near(LAMP)&&gloomy();}
    /** Lights the hanging lantern or puts it out. */
    void turnLamp(){if(inside&&!going&&atLamp())place.turnLamp();}

    /** Cell * 4 + turn of a piece. The one in his hands is where it would be put down. */
    int place(int thing){
        if(thing==held)return aim();
        return kept(thing);
    }
    private int kept(int thing){int at=game.expansion.sea[field(tent(),thing)];return at==0?first(thing):at-1;}

    private int first(int thing){return tent()?TENT_FIRST[thing]:FIRST[thing];}

    // ---- in and out

    void go(){go(home.hut.action()==Hut.ENTER||home.tent.action()!=Hut.ENTER?home.hut:home.tent);}
    /** Out, or into this one. */
    void go(Hut one){
        if(going)return;
        if(!inside)beside(one);
        going=true;shut=false;game.stop();
    }
    /** Every frame while the game runs, after GameEngine.update. */
    void tick(float dt,float joyX,float joyY){
        if(inside&&(place.tile()<0||game.isDead()||game.afloat()||!game.inIsland()))leave();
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
        if(place.action()!=Hut.ENTER)return;
        inside=true;held=-1;changes++;
        boolean[] full=solid(-1);
        x=wide/2f;y=full[door()-wide]?deep-.6f:full[door()-2*wide]?deep-1.6f:deep-2.2f;
        game.selected=place.tile();
        game.face(0,-1);
    }
    private void leave(){
        inside=shut=false;held=-1;changes++;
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
        // On his way out he pushes it open.
        if(joyY>0&&y>deep-BODY)shut=false;
        if(y>deep+.1f)go();
    }
    private boolean open(float toX,float toY){
        boolean door=toX>wide/2+BODY&&toX<wide/2+1-BODY;
        if(toX<BODY||toX>wide-BODY||toY<BODY||toY>deep-BODY&&!door)return false;
        boolean[] full=solid(held);
        for(int cell=0;cell<full.length;cell++){
            if(!full[cell])continue;
            float dx=toX-Math.max(cell%wide,Math.min(cell%wide+1,toX)),dy=toY-Math.max(cell/wide,Math.min(cell/wide+1,toY));
            float wasX=x-Math.max(cell%wide,Math.min(cell%wide+1,x)),wasY=y-Math.max(cell/wide,Math.min(cell/wide+1,y));
            float near=dx*dx+dy*dy;
            // He can always step away from what was put down beside him.
            if(near<BODY*BODY&&near<=wasX*wasX+wasY*wasY)return false;
        }
        return true;
    }

    // ---- the furniture

    private static boolean stands(int thing){return thing<=SHELF;}
    /** The second cell of the bed, or -1 when it is no longer in the room. */
    private static int foot(int at,int wide,int deep){
        int cell=at/4,col=cell%wide,row=cell/wide;
        switch(at&3){case 0->row++;case 1->col--;case 2->row--;default->col++;}
        return col<0||row<0||col>=wide||row>=deep?-1:row*wide+col;
    }
    private boolean[] solid(int without){
        boolean[] full=new boolean[wide*deep];
        if(!tent())full[CHEST]=true;
        for(int i=BED;i<=SHELF;i++)if(i!=without&&place.has(i)){
            full[kept(i)/4]=true;
            if(i==BED&&foot(kept(i),wide,deep)>=0)full[foot(kept(i),wide,deep)]=true;
        }
        return full;
    }
    private boolean onWall(int at){
        int col=at/4%wide,row=at/4/wide;
        for(int window:WINDOWS)if(window==at)return false;
        return switch(at&3){case 0->row==0;case 1->col==wide-1;case 2->row==deep-1&&at/4!=door();default->col==0;};
    }
    boolean fits(int thing,int at){
        int cell=at/4;
        if(at<0||cell>=wide*deep)return false;
        if(thing==LAMP)return true;
        if(thing==TROPHIES)return onWall(at);
        if(thing==RUG)return cell%wide<wide-1&&cell/wide<deep-1;
        boolean[] full=solid(thing);
        int foot=thing==BED?foot(at,wide,deep):cell;
        if(foot<0||full[cell]||full[foot]||cell==door()||foot==door())return false;
        int here=Math.min(deep-1,(int)y)*wide+(int)x;
        if(inside&&(cell==here||foot==here))return false;
        full[cell]=full[foot]=true;
        return connected(full);
    }
    /** Whether every free cell can still be walked to from the door. */
    private boolean connected(boolean[] full){
        boolean[] seen=full.clone();
        int[] way=new int[seen.length];
        int from=0,to=0;
        way[to++]=door();seen[door()]=true;
        while(from<to){
            int cell=way[from++];
            for(int next:new int[]{cell%wide>0?cell-1:-1,cell%wide<wide-1?cell+1:-1,cell-wide,cell+wide})
                if(next>=0&&next<seen.length&&!seen[next]){seen[next]=true;way[to++]=next;}
        }
        for(boolean reached:seen)if(!reached)return false;
        return true;
    }
    /** The place in front of him, for what he carries. */
    private int aim(){
        double way=game.playerFacing()*Math.PI/4;
        int col=limit((int)Math.floor(x+1.05*Math.cos(way)),wide),row=limit((int)Math.floor(y+1.05*Math.sin(way)),deep);
        if(held==TROPHIES){
            boolean across=Math.abs(Math.cos(way))>.8;
            if(across)return row*wide*4+(Math.cos(way)>0?(wide-1)*4+1:3);
            return Math.sin(way)>0?((deep-1)*wide+col)*4+2:col*4;
        }
        if(held==RUG){col=Math.min(col,wide-2);row=Math.min(row,deep-2);}
        return (row*wide+col)*4+turn;
    }
    private static int limit(int at,int size){return Math.max(0,Math.min(size-1,at));}
    boolean fits(){return held>=0&&fits(held,aim());}
    boolean turns(){return held>=0&&held!=TROPHIES&&held!=LAMP;}
    void turn(){turn=turn+1&3;}
    void letGo(){held=-1;}
    void lift(int thing){
        if(!inside||!place.has(thing))return;
        held=-1;turn=kept(thing)&3;held=thing;
    }
    /** What stands or hangs beside him and can be moved, or -1. */
    int beside(){
        int best=-1;
        double closest=1.35;
        for(int i=0;i<Hut.COUNT;i++)if(place.has(i)){
            double away=distance(i)+(i==RUG?.4:0);
            if(away<closest){closest=away;best=i;}
        }
        return best;
    }
    private double distance(int thing){
        int at=kept(thing);
        double away=distance(at/4,0);
        if(thing==BED)away=Math.min(away,distance(foot(at,wide,deep),0));
        return thing==RUG?distance(at/4,.5):away;
    }
    private double distance(int cell,double more){return Math.hypot(cell%wide+.5+more-x,cell/wide+.5+more-y);}
    boolean near(int thing){return place.has(thing)&&held!=thing&&distance(thing)<1.35;}
    boolean atChest(){return !tent()&&distance(CHEST,0)<1.35;}
    boolean atDoor(){return distance(door(),0)<1.2;}

    String putDown(GameEngine.SaveCommit save)throws IOException {
        if(held<0)return "";
        int thing=held,at=aim();
        if(!fits(thing,at))return home.tell(thing==TROPHIES?"Ide nem fér: ablak vagy ajtó van a falon.":"Ide nem fér. Az útnak szabadon kell maradnia.");
        String done=home.doing("A helyén van.",()->game.expansion.sea[field(tent(),thing)]=at+1,save);
        held=-1;
        return done;
    }
    /** For something just made: its first place, or the nearest free one. */
    int freePlace(int thing){
        if(fits(thing,first(thing)))return first(thing);
        for(int at=0;at<wide*deep*4;at++)if(fits(thing,at))return at;
        return -1;
    }

    // ---- company

    /** In the evening Friday looks in on every other day. The cell he sits in, or -1. */
    int guest(){
        if(tent()||!home.friday.helps()||game.day%2!=0||game.hour<17.5f||game.hour>=21)return -1;
        boolean[] full=solid(-1);
        for(int cell:GUEST)if(!full[cell])return cell;
        return -1;
    }
    boolean atGuest(){return guest()>=0&&distance(guest(),0)<1.6;}

    // ---- for the 3D view

    /** Where he is on the island, in the renderer's tiles. */
    float islandX(){return place.tile()%180+(x-wide/2f)*CELL;}
    float islandZ(){return place.tile()/180+(y-deep/2f)*CELL;}
    void write(StringBuilder json){
        if(!inside)return;
        json.append(",\"room\":{\"tile\":").append(place.tile()).append(tent()?",\"tent\":1":shut?",\"shut\":1":"").append(shutters()?",\"shutters\":1":"").append(",\"things\":[");
        boolean first=true;
        for(int i=0;i<Hut.COUNT;i++)if(place.has(i)){
            if(!first)json.append(',');
            first=false;
            int at=place(i);
            json.append(Arrays.toString(new int[]{i,at/4%wide,at/4/wide,at&3}).replace(" ",""));
        }
        json.append("],\"held\":").append(held).append(",\"fits\":").append(fits()?1:0)
            .append(",\"lit\":").append(lit()?1:0).append(",\"guest\":").append(guest())
            .append(",\"letters\":").append(home.sea.letters()).append(",\"medals\":").append(home.medals.count()).append(",\"keeps\":").append(Keepsakes.of(home.medals)).append('}');
    }
}
