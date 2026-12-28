package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** The walls of the larger wooden hut: he never walks into them, every way around it stays open, and he always gets away. */
public final class HutWallChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static final float STEP=1/30f;

    /** A place for a hut with free ground around it. */
    private static boolean free(GameEngine e,int tile){
        for(int y=-2;y<=2;y++)for(int x=-2;x<=2;x++)if(!e.passable(tile%180+x,tile/180+y))return false;
        return true;
    }
    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        GameEngine e=new GameEngine(data);
        ArrayList<Integer> places=new ArrayList<>();
        for(int tile=181*3;tile<180*177;tile++)if(tile%180>2&&tile%180<177&&free(e,tile)&&tile%17==0)places.add(tile);
        check(places.size()>20,"places to build: "+places.size());
        // However it stands, the middles of the tiles beside it are free.
        for(int tile=181;tile<180*178;tile++){
            byte before=e.objects[tile];e.objects[tile]=(byte)(Exposure.HUT+1);
            for(int side=0;side<4;side++){
                float x=tile%180+.5f+(side==0?1:side==1?-1:0),y=tile/180+.5f+(side==2?1:side==3?-1:0);
                check(HutWalls.depth(e,x,y)==0,"the middle beside "+tile);
            }
            check(HutWalls.depth(e,tile%180+.5f,tile/180+.5f)>.8f,"its own middle");
            e.objects[tile]=before;
        }
        for(int place=0;place<places.size();place+=Math.max(1,places.size()/12)){
            int tile=places.get(place);
            float cx=tile%180+.5f,cy=tile/180+.5f;
            e.objects[tile]=(byte)(Exposure.HUT+1);
            // Straight at it from all around, with the stick.
            for(int i=0;i<24;i++){
                double a=i*Math.PI/12;
                e.stop();e.x=cx+(float)Math.cos(a)*1.9f;e.y=cy+(float)Math.sin(a)*1.9f;
                double nearest=9;
                for(int k=0;k<120;k++){
                    e.energy=e.food=e.water=e.health=100;
                    e.update(STEP,(float)-Math.cos(a),(float)-Math.sin(a));
                    check(HutWalls.depth(e,e.x,e.y)<=0,"in the wall of "+tile+" from "+i);
                    nearest=Math.min(nearest,Math.hypot(e.x-cx,e.y-cy));
                }
                check(nearest<1.3,"up to its wall: "+nearest);
            }
            e.stop();e.x=cx;e.y=cy+1;
            for(int k=0;k<20;k++)e.update(STEP,0,0);
            check(e.homestead.hut.action()==Hut.ENTER,"goes in from its door");
            // Taps lead around it, from every tile beside it to every other.
            for(int from=0;from<8;from++)for(int to=0;to<8;to++)if(from!=to){
                int[] side={-181,-180,-179,1,181,180,179,-1};
                int start=tile+side[from],goal=tile+side[to];
                e.stop();e.energy=e.food=e.water=e.health=100;e.x=start%180+.5f;e.y=start/180+.5f;
                check(e.navigate(goal%180,goal/180),"a way from "+from+" to "+to);
                for(int k=0;k<400&&!e.route.isEmpty();k++)e.update(STEP,0,0);
                check((int)e.y*180+(int)e.x==goal,"arrives from "+from+" at "+to+" beside "+tile+", got to "+e.x+","+e.y);
            }
            // Built close beside him: he makes room. In a wall because of an older game: he gets out by himself or with the stick.
            for(int i=0;i<16;i++){
                double a=i*Math.PI/8;
                e.stop();e.x=cx+(float)Math.cos(a)*.75f;e.y=cy+(float)Math.sin(a)*.75f;
                if((int)e.y*180+(int)e.x==tile)continue;
                check(HutWalls.depth(e,e.x,e.y)>0||Math.abs(Math.sin(4*a))<.1,"in the wall");
                boolean stick=i%2==0;
                for(int k=0;k<25;k++)e.update(STEP,stick?(float)Math.cos(a):0,stick?(float)Math.sin(a):0);
                check(HutWalls.depth(e,e.x,e.y)==0,"free again");
            }
            e.objects[tile]=0;
        }
        System.out.println("HutWallChecks OK "+checks);
    }
}
