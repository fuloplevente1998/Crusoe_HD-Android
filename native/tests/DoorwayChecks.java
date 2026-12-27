package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** Walking into doors without a button: from the front he gets in, passing by never does it, and nothing leads straight back. */
public final class DoorwayChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static final float STEP=1/60f;
    private static GameEngine e;
    private static Doorway door;

    private static void well(){e.energy=e.food=e.water=e.health=100;}
    /** Walks one way for so many steps; the first door on it. */
    private static int walk(double way,int steps,boolean caves){
        float x=(float)Math.cos(way),y=(float)Math.sin(way);
        for(int i=0;i<steps;i++){
            well();
            e.update(STEP,x,y);
            int now=door.ask(e,STEP,x,y,x,y,caves);
            if(now!=Doorway.NONE)return now;
        }
        return Doorway.NONE;
    }
    private static void put(float x,float y){
        e.stop();e.x=x;e.y=y;
        for(int i=0;i<40;i++){well();e.update(STEP,0,0);door.ask(e,STEP,0,0,0,0,true);}
        e.x=x;e.y=y;
    }
    private static boolean free(int tile){
        for(int y=-3;y<=3;y++)for(int x=-3;x<=3;x++)if(!e.passable(tile%180+x,tile/180+y))return false;
        return true;
    }

    private static void homes(int item,int wanted,double most){
        ArrayList<Integer> places=new ArrayList<>();
        for(int tile=181*4;tile<180*176;tile++)if(tile%180>3&&tile%180<176&&free(tile))places.add(tile);
        check(places.size()>30,"places: "+places.size());
        int askew=0;
        for(int k=0;k<places.size();k+=Math.max(1,places.size()/40)){
            int tile=places.get(k);
            float cx=tile%180+.5f,cy=tile/180+.5f;
            byte before=e.objects[tile];
            e.objects[tile]=(byte)(item+1);
            double turn=Math.sin(tile)*most,south=Math.PI/2-turn;
            if(Math.abs(turn)>.4)askew++;
            float sx=(float)Math.sin(turn),sy=(float)Math.cos(turn);
            put(cx+sx*2.1f,cy+sy*2.1f);
            check(walk(south+Math.PI,120,true)==wanted,"straight at the door of "+tile);
            // He stands there and still pushes: it is one door, not one after the other.
            check(walk(south+Math.PI,120,true)==Doorway.NONE,"only once at "+tile);
            // From a little beside, and not quite straight.
            for(int side=-1;side<=1;side+=2){
                put(cx+sx*1.9f+side*.2f*sy,cy+sy*1.9f-side*.2f*sx);
                check(walk(south+Math.PI+side*.12,120,true)==wanted,"nearly straight at "+tile+" from "+side);
            }
            // Along its front, and at the other three walls.
            for(int side=-1;side<=1;side+=2){
                put(cx+sx*1.25f+side*2.2f*sy,cy+sy*1.25f-side*2.2f*sx);
                check(walk(south+side*Math.PI/2,150,true)==Doorway.NONE,"past the door of "+tile+" from "+side);
            }
            for(int wall=1;wall<4;wall++){
                double a=south+wall*Math.PI/2;
                put(cx+(float)Math.cos(a)*2.1f,cy+(float)Math.sin(a)*2.1f);
                check(walk(a+Math.PI,120,true)==Doorway.NONE,"wall "+wall+" of "+tile);
            }
            // Out of it he walks away. With the thumb still down the turned camera does not lead back in.
            put(cx+sx*1.1f,cy+sy*1.1f);
            door.hold(0,1);
            float px=-sx,py=-sy;
            for(int i=0;i<60;i++){well();e.update(STEP,px,py);check(door.ask(e,STEP,px,py,0,1,true)==Doorway.NONE,"back in at "+tile);}
            check(door.ask(e,STEP,0,0,0,0,true)==Doorway.NONE,"let go");
            // Against the wall he slips aside; before the door again it opens again.
            e.x=cx+sx*1.6f;e.y=cy+sy*1.6f;
            check(walk(south+Math.PI,60,true)==wanted,"and in again at "+tile);
            e.objects[tile]=before;
        }
        check(most<.3||askew>5,"some stand askew: "+askew);
    }

    private static void caves(){
        for(int cave=0;cave<Discoveries.CAVES;cave++){
            int tile=Discoveries.caveTile(cave);
            put(tile%180+.5f,tile/180+1.9f);
            check(e.passable(tile%180,tile/180+1),"ground before cave "+cave);
            check(walk(-Math.PI/2,120,true)==Doorway.CAVE,"into cave "+cave);
            put(tile%180+.5f,tile/180+1.9f);
            check(walk(-Math.PI/2,120,false)==Doorway.NONE,"the 2D view has a window for cave "+cave);
        }
    }

    private static void raft()throws Exception{
        int boarded=0,landed=0,passed=0;
        for(int tile=181*2;tile<180*178&&boarded<60;tile++){
            int x=tile%180,y=tile/180;
            if(x<3||x>176||!e.waterTile(x,y)||e.objects[tile]!=0)continue;
            for(int side=0;side<4;side++){
                int dx=side==0?1:side==1?-1:0,dy=side==2?1:side==3?-1:0;
                if(!e.passable(x+dx,y+dy)||e.waterTile(x+dx,y+dy)||!e.passable(x+2*dx,y+2*dy)||e.waterTile(x+2*dx,y+2*dy)||e.objectAt(tile+dy*180+dx)>=0
                    ||!e.waterTile(x-dx,y-dy)||e.objects[tile-dy*180-dx]!=0||!e.waterTile(x-2*dx,y-2*dy)||e.objects[tile-2*(dy*180+dx)]!=0)continue;
                if(Math.floorMod(tile*7+side,11)!=0)continue;
                e.objects[tile]=(byte)(GameEngine.RAFT_ITEM+1);
                put(x+2*dx+.5f,y+2*dy+.5f);
                double at=Math.atan2(-dy,-dx);
                check(walk(at,150,false)==Doorway.RAFT,"against the raft at "+tile);
                check(door.raft==tile,"this raft");
                e.useRaft(door.raft,()->{});
                check(e.afloat(),"on it");
                boarded++;
                // Out on the water and back against the shore.
                door.ask(e,STEP,0,0,0,0,false);
                walk(at,30,false);
                e.stop();
                check(e.afloat(),"still on the water");
                door.ask(e,STEP,0,0,0,0,false);
                if(walk(at+Math.PI,200,false)==Doorway.RAFT){
                    e.useRaft(-1,()->{});
                    check(!e.afloat(),"ashore at "+tile);
                    landed++;
                    // On with the same push he goes inland, not back onto the raft.
                    check(walk(at+Math.PI,60,false)==Doorway.NONE,"straight back at "+tile);
                }else{
                    // The current shore of a narrow place: ashore as ever, with the button.
                    if(e.landingTile()>=0)e.useRaft(-1,()->{});else return;
                }
                for(int i=0;i<e.objects.length;i++)if(e.objects[i]==GameEngine.RAFT_ITEM+1)e.objects[i]=0;
            }
        }
        check(boarded>=20&&landed>=boarded*8/10,"rafts "+boarded+", landed "+landed);
        System.out.println("Rafts: "+boarded+" boarded, "+landed+" landed by pushing");
    }

    private static void passage(GameData data)throws Exception{
        e=new GameEngine(data);door=new Doorway();
        int buoy=e.passageTile();
        // Onto the water beside it, however he got there.
        int raft=-1;
        for(int tile=181;tile<180*179&&raft<0;tile++)if(e.waterTile(tile%180,tile/180)&&e.objects[tile]==0&&e.passable(tile%180+1,tile/180)&&!e.waterTile(tile%180+1,tile/180))raft=tile;
        e.objects[raft]=(byte)(GameEngine.RAFT_ITEM+1);
        put(raft%180+1.5f,raft/180+.5f);
        e.useRaft(raft,()->{});
        check(e.afloat(),"afloat");
        int over=0;
        for(int side=0;side<8;side++){
            double a=side*Math.PI/4;
            float fromX=buoy%180+.5f+2.4f*(float)Math.cos(a),fromY=buoy/180+.5f+2.4f*(float)Math.sin(a);
            boolean open=true;
            for(float t=0;t<=1;t+=.1f){float x=fromX+(buoy%180+.5f-fromX)*t,y=fromY+(buoy/180+.5f-fromY)*t;open&=e.waterTile((int)x,(int)y)&&e.objects[(int)y*180+(int)x]==0;}
            if(!open)continue;
            put(fromX,fromY);
            check(walk(a+Math.PI,150,false)==Doorway.PASSAGE,"steered to the buoy from "+side);
            e.crossSeaPassage(()->{});
            check(e.inCove(),"over there");
            // There he arrives at the other buoy: no way back until he has been away from it.
            for(int i=0;i<30;i++){door.ask(e,STEP,0,0,0,0,false);well();e.update(STEP,0,0);}
            check(walk(a,12,false)==Doorway.NONE,"not back at once");
            int home=e.passageTile();
            e.stop();e.x=home%180+.5f;e.y=home/180+.5f;
            e.crossSeaPassage(()->{});
            check(e.inIsland(),"home");
            over++;
        }
        check(over>=2,"ways to the buoy: "+over);
        // A game that was saved at the buoy goes on there.
        door=new Doorway();
        e.stop();e.x=buoy%180+.5f;e.y=buoy/180+.5f;
        for(int i=0;i<20;i++)check(door.ask(e,STEP,.1f,.9f,.1f,.9f,false)==Doorway.NONE,"saved at the buoy");
    }

    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        e=new GameEngine(data);door=new Doorway();
        homes(Exposure.HUT,Doorway.HUT,HutWalls.TURN);
        homes(GameEngine.TENT_ITEM,Doorway.TENT,Doorway.TENT_TURN);
        caves();
        raft();
        passage(data);
        // On an ordinary walk over the island no door opens.
        e=new GameEngine(data);door=new Doorway();
        Random random=new Random(7);
        e.x=7.5f;e.y=147.5f;
        for(int i=0;i<4000;i++){
            int met=walk(random.nextDouble()*2*Math.PI,20,true);
            check(met==Doorway.NONE||met==Doorway.CAVE,"on a walk: "+met);
        }
        System.out.println("DoorwayChecks OK "+checks);
    }
}
