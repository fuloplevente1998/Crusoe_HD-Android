package hu.crusoe.standalone;

import java.util.function.IntUnaryOperator;

/** One-time supplies only. Dawn resources and wildlife keep their own rules. */
final class RecoverySpawns {
    private static final int[][] UNIQUE = {
        {12,17,18,22,23,76,77,78,79,80,84,86,89,92,96,97},
        {12,13,DriftwoodCove.KEEPSAKE_ITEM},
        {76},
        {ExpansionCatalog.SIGNAL_PART,ExpansionCatalog.LIGHTHOUSE_LENS,ExpansionCatalog.TREASURE}
    };

    static void restore(int area, byte[] seeds, byte[] world, boolean[] secured, IntUnaryOperator nearby) {
        for(int item:UNIQUE[area]) {
            if(secured[item])continue;
            int missing=0;
            byte code=(byte)(item+1);
            for(int i=0;i<world.length;i++){
                if(seeds[i]==code)missing++;
                if(world[i]==code)missing--;
            }
            for(int i=0;i<world.length&&missing>0;i++){
                if(seeds[i]!=code||world[i]==code)continue;
                int tile=world[i]==0?i:nearby.applyAsInt(i);
                if(tile>=0&&world[tile]==0){world[tile]=code;missing--;}
            }
        }
    }

    private RecoverySpawns() {}
}
