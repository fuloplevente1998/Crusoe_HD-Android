package hu.crusoe.standalone;

/**
 * Two fixed rope-bridge sites across rock gorges of the main island. Pure
 * data and state: building and paying live here; making the deck walkable
 * is one hook in GameEngine.passable (see crosses).
 *
 * The sites were picked from the map data by walking the passable grid:
 *   site 0: (61,145) to (63,145), deck (62,145). The long rock ridge west
 *     of the southern groves splits the landing shore and the camp from
 *     the island's south-central woods; on foot the two ends are 174
 *     steps apart around the ridge, over the bridge they are 2.
 *   site 1: (96,62) to (98,62), deck (97,62). A rock gorge in the
 *     north-central ridge, on the way toward the north-eastern caves and
 *     the treasure cross; the walking detour is 74 steps, the bridge 2.
 * State lives in Nova: BRIDGES is one bit per site, in table order.
 */
final class RopeBridges {
    static final int SITES=2;
    static final int ROPE=91, PLANK=37, VINE=6;

    /** Building cost per site, as item/count pairs. */
    private static final int[][] COST={{ROPE,4,PLANK,3,VINE,2},{ROPE,4,PLANK,3,VINE,2}};

    /** The two shore tiles a bridge joins, per site: x0, y0, x1, y1. */
    private static final int[][] ENDS={{61,145,63,145},{96,62,98,62}};

    /** The gorge tiles the deck covers, per site. */
    private static final int[][] DECK={tiles(62,145),tiles(97,62)};

    private static int[] tiles(int... xy){
        int[] out=new int[xy.length/2];
        for(int i=0;i<out.length;i++)out[i]=xy[2*i+1]*180+xy[2*i];
        return out;
    }

    /** The site whose deck or shore tile this is, or -1. */
    static int siteAt(int tile){
        for(int site=0;site<SITES;site++){
            for(int deck:DECK[site])if(deck==tile)return site;
            if(tile==ENDS[site][1]*180+ENDS[site][0]||tile==ENDS[site][3]*180+ENDS[site][2])return site;
        }
        return -1;
    }

    /** A copy of the building cost of a site, as item/count pairs. */
    static int[] cost(int site){return COST[site].clone();}
    /** A shore tile of the site (end 0 or 1), for reach checks. */
    static int endTile(int site,int end){return ENDS[site][end*2+1]*180+ENDS[site][end*2];}

    static boolean built(GameEngine game,int site){
        return (game.expansion.nova[Nova.BRIDGES]>>site&1)!=0;
    }

    static boolean canBuild(GameEngine game,int site){
        if(site<0||site>=SITES||built(game,site))return false;
        int[] cost=COST[site];
        for(int i=0;i<cost.length;i+=2)if(game.inventory[cost[i]]<cost[i+1])return false;
        return true;
    }

    /**
     * Builds the bridge: takes the materials, sets the Nova bit and returns
     * what he says. When something is missing it names the missing pieces
     * and takes nothing. The caller saves.
     */
    static String build(GameEngine game,int site){
        if(site<0||site>=SITES)return "Itt nem épülhet híd.";
        if(built(game,site))return "A kötélhíd már áll: feszes kötél, biztos deszkák.";
        int[] cost=COST[site];
        String missing="";
        for(int i=0;i<cost.length;i+=2)
            if(game.inventory[cost[i]]<cost[i+1])
                missing+=(missing.isEmpty()?"":", ")+game.data.items[cost[i]].name+" ×"+(cost[i+1]-game.inventory[cost[i]]);
        if(!missing.isEmpty())return "A hídhoz hiányzik: "+missing+".";
        for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]-=cost[i+1];
        game.expansion.nova[Nova.BRIDGES]|=1<<site;
        return "Átfeszítetted a kötélhidat a szoros fölött. Az út most percek, nem órák.";
    }

    /**
     * The passable hook: true when x,y is the deck of a bridge already
     * built. GameEngine.passable(Area, byte[], int, int, float) only needs
     * one line near its top, after the area check:
     *   if(map==Area.ISLAND&&RopeBridges.crosses(this,tx,ty))return true;
     * The deck tiles are rock, so the hook must run before the wall test;
     * nothing else in passable has to change.
     */
    static boolean crosses(GameEngine game,int x,int y){
        int tile=y*180+x;
        for(int site=0;site<SITES;site++){
            if(!built(game,site))continue;
            for(int deck:DECK[site])if(deck==tile)return true;
        }
        return false;
    }

    private RopeBridges(){}
}
