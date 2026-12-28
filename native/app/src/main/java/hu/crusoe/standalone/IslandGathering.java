package hu.crusoe.standalone;

import java.io.IOException;
import static hu.crusoe.standalone.IslandQuests.*;

/** Renewable finds are interactions with a place, independent of the objects on the map. */
enum IslandGathering {
    WOOD(GameEngine.Area.COVE,DriftwoodCove.FORD_ROW*180+DriftwoodCove.FORD_WEST-1,8,3,1),
    SHELL(GameEngine.Area.REEF,QuietReef.HARBOR_TILE,67,2,2),
    LEAVES(GameEngine.Area.FOG,FogIsland.SPRING_TILE,ExpansionCatalog.HERB,2,2);

    final GameEngine.Area area;
    final int tile,item,count,interval;
    IslandGathering(GameEngine.Area area,int tile,int item,int count,int interval){
        this.area=area;this.tile=tile;this.item=item;this.count=count;this.interval=interval;
    }
    boolean here(GameEngine e){
        if(e.area!=area||!e.islands.onFoot())return false;
        if(this==WOOD)return (int)e.x<=tile%180&&e.near(tile,1.1f);
        return this==LEAVES?FogIsland.nearSpring((int)e.x,(int)e.y):e.near(tile,1.8f);
    }
    static boolean available(GameEngine e){return WOOD.here(e)||SHELL.here(e)||LEAVES.here(e);}
    int next(GameEngine e){return e.islands.state[DAYS+ordinal()];}
    boolean ready(GameEngine e){
        return here(e)&&e.day>=next(e)&&(this!=WOOD||e.coveLowTide())&&(this!=SHELL||!e.exposure.dark());
    }
    String status(GameEngine e){
        if(next(e)>e.day)return TextsIsland.nextDay(next(e));
        return TextsIsland.gatherHint(this);
    }
    String gather(GameEngine e,GameEngine.SaveCommit save)throws IOException {
        if(!ready(e))return status(e);
        if(!e.canAddReward(item,count))return full();
        return e.homestead.doing("+"+count+" "+Texts.t(e.data.items[item].name),()->{
            e.inventory[item]+=count;
            e.islands.state[DAYS+ordinal()]=e.day+interval;
        },save);
    }
}
