package hu.crusoe.standalone;

/**
 * Wild beehives hanging in the palm groves. Pure logic and state: the caller
 * (NovaDeeds) offers the action near a hive tile and saves afterwards.
 *
 * The three tiles are grove floors he can walk to, each right
 * below a palm (the hive hangs on the tile to the north), spread over the
 * island, and never on a cave mouth, a stash, the treasure cross,
 * the camp or the landing beach:
 *   hive 0: the northern grove at (77,24)
 *   hive 1: the western grove at (24,75)
 *   hive 2: the southern grove at (89,114)
 * State lives in Nova: HIVE_DAY+i is the day hive i was last harvested.
 */
final class WildHive {
    static final int HIVES=3;
    /** A harvested hive is full again after this many days. */
    static final int REGROW_DAYS=3;
    static final int HONEY=ExpansionCatalog.HONEY, WAX=ExpansionCatalog.WAX;

    private static final int[] TILES={at(77,24),at(24,75),at(89,114)};

    private static int at(int x,int y){return y*180+x;}

    /** The hive on this tile, or -1. */
    static int hiveAt(int tile){
        for(int i=0;i<TILES.length;i++)if(TILES[i]==tile)return i;
        return -1;
    }

    static int tile(int hive){return TILES[hive];}

    /** True while the bees have had time to fill the comb again. */
    static boolean ready(GameEngine game,int hive){
        int day=game.expansion.nova[Nova.HIVE_DAY+hive];
        return day==0||game.day-day>=REGROW_DAYS;
    }

    /**
     * Harvests a hive and returns what he says about it. With a burning
     * torch the smoke calms the bees:
     * honey and wax, and the hive is marked for today. Without one the bees
     * answer: health, never below COLD_FLOOR, and a dose of illness (Nova.ILL). The caller saves.
     */
    static String harvest(GameEngine game,int hive){
        if(hive<0||hive>=HIVES)return "Itt nincs kaptár.";
        if(!ready(game,hive))return "A kaptár még üres: a méheknek idő kell, mire újra megtöltik.";
        int[] nova=game.expansion.nova;
        if(game.exposure.burning()){
            if(game.inventory[HONEY]>GameEngine.MAX_ITEM_AMOUNT-2||game.inventory[WAX]>=GameEngine.MAX_ITEM_AMOUNT)
                return "Ennyi méz és viasz nem fér a tarisznyádba.";
            game.inventory[HONEY]+=2;
            game.inventory[WAX]+=1;
            nova[Nova.HIVE_DAY+hive]=game.day;
            return "A fáklya füstje elkábította a méheket. +2 Méz, +1 Viasz";
        }
        if(game.health>Exposure.COLD_FLOOR)game.health=Math.max(Exposure.COLD_FLOOR,game.health-6);
        game.exposure.changeIllness(20);
        return "Füst nélkül a méhek szétszéledtek rajtad: csípések mindenütt, és a fejed is zúg. Égő fáklyával gyere vissza.";
    }

    private WildHive(){}
}
