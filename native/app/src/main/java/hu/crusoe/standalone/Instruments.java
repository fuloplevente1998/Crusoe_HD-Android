package hu.crusoe.standalone;

import java.util.Arrays;

/** What the ship's instruments are good for before there is a ship: carried in the satchel they help on land. */
final class Instruments {
    static final int SEXTANT=22;
    /** So near the moored raft has to be for the anchor to make a rich fishing place. */
    static final int MOORED=3;
    private static final int[] CAMPS={17,GameEngine.TENT_ITEM,Exposure.HUT,ExpansionCatalog.SHELTER};
    /** What the map gets a mark for. */
    private static final int[] OWN={GameEngine.TENT_ITEM,Exposure.HUT,ExpansionCatalog.SHELTER,ExpansionCatalog.BIG_CHEST,ExpansionCatalog.RAIN_COLLECTOR};
    private static final int MOST_MARKS=16;
    private Instruments(){}

    private static boolean carries(GameEngine game,int item){return game.inventory[item]>0||IslandCrafting.inNavigationKit(item)&&game.inventory[ExpansionCatalog.NAV_KIT]>0;}
    static boolean compass(GameEngine game){return carries(game,GameEngine.COMPASS_ITEM)||StarWatch.guides(game);}
    static boolean map(GameEngine game){return carries(game,GameEngine.ISLAND_MAP_ITEM);}
    private static boolean one(int[] of,int item){for(int id:of)if(id==item)return true;return false;}

    /** The nearest place in this area he can rest at, or -1. */
    static int camp(GameEngine game){
        byte[] world=game.currentObjects();
        int best=-1;
        double closest=Double.MAX_VALUE;
        for(int i=0;i<world.length;i++)if(world[i]!=0&&one(CAMPS,(world[i]&255)-1)){
            double away=Math.hypot(i%180+.5-game.x,i/180+.5-game.y);
            if(away<closest){closest=away;best=i;}
        }
        return best;
    }
    /** What he has built, for the big map; none without the paper map. */
    static int[] marks(GameEngine game){
        if(!map(game))return new int[0];
        byte[] world=game.currentObjects();
        int[] found=new int[MOST_MARKS];
        int n=0;
        for(int i=0;i<world.length&&n<MOST_MARKS;i++)if(world[i]!=0&&one(OWN,(world[i]&255)-1))found[n++]=i;
        return Arrays.copyOf(found,n);
    }
    /** The sky of tomorrow in four parts, in the player's language; empty without the sextant. */
    static String tomorrow(GameEngine game){
        if(game.inventory[SEXTANT]<=0)return "";
        StringBuilder told=new StringBuilder(Texts.t("Szextánssal, holnap")+": ");
        for(int block=0;block<4;block++)
            told.append(block==0?"":" · ").append(6*block).append('–').append(6*block+6).append(' ')
                .append(Texts.t(WeatherSystem.NAMES[WeatherSystem.scheduled(game.day+1,block)]));
        return told.toString();
    }
    /** His raft lies at anchor beside him: the fish gather in its shade. */
    static boolean anchored(GameEngine game){
        if(game.inventory[GameEngine.ANCHOR_ITEM]<=0)return false;
        int px=(int)game.x,py=(int)game.y,size=game.mapSize();
        for(int y=Math.max(0,py-MOORED);y<=Math.min(size-1,py+MOORED);y++)
            for(int x=Math.max(0,px-MOORED);x<=Math.min(size-1,px+MOORED);x++){
                int item=game.objectAt(y*180+x);
                if(item==GameEngine.RAFT_ITEM||item==ExpansionCatalog.SAIL_RAFT)return true;
            }
        return false;
    }
}
