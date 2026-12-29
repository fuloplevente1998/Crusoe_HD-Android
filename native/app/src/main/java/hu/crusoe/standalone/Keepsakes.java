package hu.crusoe.standalone;

/**
 * What the hut remembers: things from his greater deeds stand on the shelf and hang by the board
 * of trophies. Read off the medals he has, so nothing new is saved.
 */
final class Keepsakes {
    /** On the shelf. */
    static final int CHEST=1, LENS=2, CRYSTAL=4, SHELL=8;
    /** By the trophies on the wall. */
    static final int FISH=16, OAR=32, FEATHER=64;
    /** The medal that brings each, in the order of the bits. */
    static final int[] MEDAL={6,7,5,16,2,18,12};
    private Keepsakes(){}

    static int of(Achievements medals){
        int kept=0;
        for(int i=0;i<MEDAL.length;i++)if(medals.earned(MEDAL[i]))kept|=1<<i;
        // The chest of Fog Island stands there like that of the captain.
        if(medals.fogTreasure())kept|=CHEST;
        return kept;
    }
}
