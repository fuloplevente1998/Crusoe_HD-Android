package hu.crusoe.standalone;

/**
 * State of the second expansion wave (the thirteen new ideas), kept in one
 * block inside ExpansionState layout 6. The block is only written while one
 * of its fields differs from the default, exactly like layouts 4 and 5, so
 * older saves and untouched games keep their old layout byte for byte.
 * Every field is a plain int; days are game days, 0 means "never".
 */
final class Nova {
    /** Reef tide pools: the day the pool marks belong to, and which pools were emptied that day. */
    static final int POOL_DAY=0, POOLS=1;
    /** The second treasure: pieces held, new stashes emptied, chest dug. */
    static final int PIECES2=2, STASH2=3, DUG2=4;
    /** The beds of the garden whose crop has had guano, one bit each. */
    static final int RICH_BEDS=5;
    /** Lighthouse service: the day the lamp was last tended, and the fuel left, in days. */
    static final int LIGHT_DAY=6, LIGHT_FUEL=7;
    /** Illness: how ill he is, 0 to 100. */
    static final int ILL=8;
    /** The night of the last constellation, counted from 1 (SkySigns.night + 1). */
    static final int STAR_NIGHT=9;
    /** The three wild hives: the day each was last harvested. */
    static final int HIVE_DAY=10; // HIVE_DAY, HIVE_DAY+1, HIVE_DAY+2
    /** Dishes discovered at the fire, one bit each (DiscoveryCooking names them). */
    static final int DISHES=13;
    /** Goat cheese: the day it was set to ripen (0 = none), and from how many goats. */
    static final int CHEESE_DAY=14, CHEESE_GOATS=15;
    /** Constellations found, one bit each (StarWatch names them). */
    static final int STARS=16;
    /** The cave lake: the day he last fished there, and the day guano was last gathered. */
    static final int LAKE_DAY=17, GUANO_DAY=18;
    /** The salt pan: the day salt was last collected from a pan. */
    static final int PAN_DAY=19;
    /** Rope bridges built, one bit each (RopeBridges names the sites). */
    static final int BRIDGES=20;
    /** The day Friday last traded a carving for goods. */
    static final int TRADE_DAY=21;

    static final int FIELDS=22;

    static boolean valid(int[] f){
        if(f.length!=FIELDS)return false;
        for(int v:f)if(v<0)return false;
        if((f[POOLS]&~0xff)!=0||(f[PIECES2]&~7)!=0||(f[STASH2]&~3)!=0||f[DUG2]>1||f[RICH_BEDS]>=1<<Homestead.BEDS
                ||f[LIGHT_FUEL]>3||f[ILL]>100||f[CHEESE_GOATS]>Homestead.MOST_GOATS||(f[CHEESE_DAY]==0)!=(f[CHEESE_GOATS]==0)||(f[DISHES]&~0xf)!=0
                ||(f[STARS]&~0xfff)!=0||(f[BRIDGES]&~3)!=0)return false;
        return true;
    }
    private Nova(){}
}
