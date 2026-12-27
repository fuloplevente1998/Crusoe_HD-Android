package hu.crusoe.standalone;

/** The visible amount he carries. Storage and equipped items are accounted for separately. */
final class Satchel {
    static int fullness(int[] inventory){
        int units=0;
        for(int count:inventory){
            units+=Math.min(24,Math.max(0,count));
            if(units>=24)return 2;
        }
        return units>=8?1:0;
    }

    private Satchel(){}
}
