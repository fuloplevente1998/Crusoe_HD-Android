package hu.crusoe.standalone;

/**
 * The small islands' maps are code, so their coasts can change between
 * versions while a save keeps what lay where. After loading, anything that
 * the new coast left on water or under rock moves to the nearest free dry
 * tile, and a raft left high and dry slides back to the water. Nothing is
 * deleted; the island's own things (same item on the same tile as in a new
 * game, such as the log across the reef channel) stay where they are.
 */
final class ShoreChanges {
    private static final int STRIDE=180;
    private ShoreChanges(){}

    static void settle(GameEngine game,GameEngine.Area map,byte[] world,byte[] seeds,float hour){
        for(int ty=0;ty<map.size;ty++)for(int tx=0;tx<map.size;tx++){
            int i=ty*STRIDE+tx,id=(world[i]&255)-1;
            if(id<0||world[i]==seeds[i])continue;
            boolean water=game.waterTile(map,tx,ty),vessel=vessel(id);
            boolean rock=!water&&game.mapTile(map,GameData.ROCKS,tx,ty)!=0;
            if(vessel?water:!water&&!rock)continue;
            int free=nearest(game,map,world,tx,ty,hour,vessel);
            if(free<0)continue;
            world[free]=world[i];world[i]=0;
        }
    }

    /** The nearest empty tile for a walker (dry) or a raft (water), or -1. */
    static int nearest(GameEngine game,GameEngine.Area map,byte[] world,int sx,int sy,float hour,boolean afloat){
        for(int r=1;r<map.size;r++)for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
            if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;
            int tx=sx+dx,ty=sy+dy,i=ty*STRIDE+tx;
            if(!map.contains(tx,ty)||world[i]!=0)continue;
            boolean water=game.waterTile(map,tx,ty);
            if(afloat?water:!water&&game.passable(map,world,tx,ty,hour))return i;
        }
        return -1;
    }

    private static boolean vessel(int id){
        return id==GameEngine.RAFT_ITEM||id==GameEngine.PIRATE_SHIP||id==ExpansionCatalog.SAIL_RAFT;
    }
}
