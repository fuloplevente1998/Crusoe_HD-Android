package hu.crusoe.standalone;

import java.io.IOException;
import static hu.crusoe.standalone.IslandQuests.*;
import static hu.crusoe.standalone.ExpansionCatalog.*;

/** The next site is the durable state. The last two values also encode the chosen ending. */
final class KeeperStory {
    static final int TOWER=0, WRECK=1, CAVE=2, SPRING=3, CAMP=4, WATER=5, HARBOR=6;
    private static final int[] SITES={FogIsland.LIGHTHOUSE_TILE,FogIsland.WRECK_TILE,
        FogIsland.CAVE_TILE,FogIsland.SPRING_TILE,FogIsland.CAMP_TILE};

    static int stage(GameEngine e){return e.islands.state[KEEPER];}
    static boolean repaired(GameEngine e){return e.expansion.endgame(ExpansionState.END_LIGHTHOUSE);}
    static boolean here(GameEngine e){
        int step=stage(e);
        return e.inFog()&&e.islands.onFoot()&&step<=CAMP&&e.near(SITES[step],1.8f);
    }
    static boolean ready(GameEngine e){
        if(!here(e)||!repaired(e))return false;
        return switch(stage(e)){
            case TOWER,WRECK->e.exposure.dark();
            case CAVE->!e.exposure.dark();
            case CAMP->e.inventory[HERB_TEA]>0;
            default->true;
        };
    }
    static String advance(GameEngine e,int next,GameEngine.SaveCommit save)throws IOException {
        int step=stage(e);
        if(!ready(e)||(step<CAMP?next!=step+1:next!=WATER&&next!=HARBOR))
            return TextsIsland.keeperHint(e);
        int item=step==SPRING?DRIED_FISH:step==CAMP?Homestead.ROPE:-1;
        if(item>=0&&!e.canAddReward(item,1))return full();
        return e.homestead.doing(TextsIsland.entry(next),()->{
            if(step==CAMP)e.inventory[HERB_TEA]--;
            if(item>=0)e.inventory[item]++;
            e.islands.state[KEEPER]=next;
        },save);
    }
}
