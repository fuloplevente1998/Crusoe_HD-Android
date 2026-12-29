package hu.crusoe.standalone;

/**
 * Cooking by trial: pairs of ingredients that turn into something better
 * than either alone, discovered at the fire and remembered in the journal.
 * State lives in Nova: DISHES is one bit per dish, in table order.
 *
 * An honest note on the results. No new item id may be taken, so a dish can
 * only be discovered if the existing catalogue already holds a food that
 * honestly is that dish, only richer:
 *   dish 2 (banana, pineapple, papaya) -> 128 Preserved fruit. A tropical
 *     fruit medley worked over at the fire; the catalogue's own preserved
 *     fruit (food 30, water 10) is worth more than the three fruits raw
 *     (food 14 together), so the discovery pays. This one is whole.
 *   dish 0 (crab, clam), dish 1 (egg, white mushroom) and dish 3 (green
 *     snake, potato) each got an item of their own in the catalogue
 *     (175 Seafood pot, food 35/water 5; 176 Mushroom omelette, food 25;
 *     177 Snake and potato stew, food 40), because no existing food is
 *     honestly any of them.
 */
final class DiscoveryCooking {
    static final int DISHES=4;

    /** Ingredient item ids per dish; a dish may take two or three. */
    private static final int[][] INGREDIENTS={
        {41,67},        // crab and clam
        {75,30},        // egg and white mushroom
        {24,27,25},     // banana, pineapple and papaya
        {48,26}};       // green snake and potato

    /** What a dish becomes: dishes 0, 1 and 3 got items of their own (175-177). */
    private static final int[] RESULT={ExpansionCatalog.SEAFOOD_POT,ExpansionCatalog.MUSHROOM_OMELETTE,128,ExpansionCatalog.SNAKE_STEW};

    static final String[] NAMES={
        "Tenger gyümölcsei fazék","Gombás tojásrántotta","Trópusi gyümölcskeverék","Kígyós burgonyapörkölt"};

    /** The journal line written when a dish is first found, in NAMES order. */
    static final String[] JOURNAL={
        "Rák és kagyló egy fazékban: a leve sós, a húsa puha. Ezt érdemes megjegyezni.",
        "Tojás gombával összesütve: egyszerű, mégis ünnepi íz ezen a szigeten.",
        "Banán, ananász és papaja együtt, tűznél átmelegítve: édesebb, mint nyersen bármelyik.",
        "Kígyóhús burgonyával: sűrű, fűszeres pörkölt lett belőle, nem is gondolná az ember."};

    static boolean discovered(GameEngine game,int dish){
        return (game.expansion.nova[Nova.DISHES]>>dish&1)!=0;
    }

    static int discoveredCount(GameEngine game){
        return Integer.bitCount(game.expansion.nova[Nova.DISHES]&0xf);
    }

    /** The names of the dishes he already knows, for the journal page. */
    static String[] knownDishes(GameEngine game){
        String[] out=new String[discoveredCount(game)];
        int n=0;
        for(int i=0;i<DISHES;i++)if(discovered(game,i))out[n++]=NAMES[i];
        return out;
    }

    private static boolean hasPair(GameEngine game,int dish){
        for(int item:INGREDIENTS[dish])if(game.inventory[item]<=0)return false;
        return true;
    }

    /**
     * Tries the pairs at this fire tile. An undiscovered dish comes first,
     * then the known ones can be cooked again. Consumes the ingredients,
     * gives the dish and returns the journal line (or a short note when the
     * dish was already known); null when no pair is at hand, so the caller
     * can fall back to plain cooking. The caller saves.
     */
    static String tryCook(GameEngine game,int fireTile){
        if(!game.canCookAt(fireTile))return "Menj vissza a tűzrakóhelyhez.";
        for(int pass=0;pass<2;pass++)
            for(int dish=0;dish<DISHES;dish++){
                if(RESULT[dish]<0||discovered(game,dish)!=(pass==1))continue;
                if(!hasPair(game,dish))continue;
                int made=RESULT[dish];
                if(game.inventory[made]>=GameEngine.MAX_ITEM_AMOUNT)continue;
                for(int item:INGREDIENTS[dish])game.inventory[item]--;
                game.inventory[made]++;
                boolean fresh=!discovered(game,dish);
                game.expansion.nova[Nova.DISHES]|=1<<dish;
                return fresh?JOURNAL[dish]:"Újra elkészült: "+NAMES[dish]+". +1 "+game.data.items[made].name;
            }
        return null;
    }

    /** Whether any dish's ingredients are at hand: the fire menu's experiment entry. */
    static boolean anyPair(GameEngine game){
        for(int dish=0;dish<DISHES;dish++)
            if(RESULT[dish]>=0&&hasPair(game,dish)&&game.inventory[RESULT[dish]]<GameEngine.MAX_ITEM_AMOUNT)return true;
        return false;
    }

    private DiscoveryCooking(){}
}
