package hu.crusoe.standalone;

/**
 * What his clothes are good for besides the teeth of the animals (GameEngine.clothingProtection): straw and
 * cotton in the heat, leather in the rain, wool and fur in a cold night. The old coat of the pirates is thick
 * and oiled: it does two of the three.
 */
final class Clothes {
    /** Loincloth, shirt, trousers, shoes and hats of straw and cotton. */
    private static final int[] LIGHT={99,103,104,108,109,112,113};
    private static final int[] LEATHER={100,102,107,111};
    /** Pirate coat, wool coat and trousers, fur trousers, boots and hat. */
    private static final int[] WARM={100,101,105,106,110,114};
    /** Share of the rain a piece keeps off, and one of leather. */
    static final float CLOTH=.12f, HIDE=.20f;
    private Clothes(){}

    private static boolean one(int[] of,int item){for(int piece:of)if(piece==item)return true;return false;}
    private static int worn(GameEngine game,int[] of){
        int worn=0;
        for(int slot=0;slot<4;slot++)if(one(of,game.wornItem(slot)))worn++;
        return worn;
    }
    /** How fast he gets thirsty; in the heat every light piece takes a quarter of what the heat adds. */
    static float thirst(GameEngine game,int weather){
        float factor=WeatherSystem.waterFactor(weather);
        return weather==WeatherSystem.HEAT?1+(factor-1)*(1-worn(game,LIGHT)/4f):factor;
    }
    /** Share of the rain that gets through. */
    static float wetting(GameEngine game){
        float off=0;
        for(int slot=0;slot<4;slot++){
            int item=game.wornItem(slot);
            if(item>=0)off+=one(LEATHER,item)?HIDE:CLOTH;
        }
        return 1-off;
    }
    /** Share of the cold that gets through, 0 with something warm from head to foot. */
    static float chill(GameEngine game){return 1-worn(game,WARM)/4f;}

    /** The line in its window, or empty. */
    static String about(int item){
        if(item==100)return "Meleg, és 20%-kal lassítja az ázást.";
        return one(LIGHT,item)?"Hőségben a többletszomjúság negyedét elveszi.":one(LEATHER,item)?"20%-kal lassítja az ázást, a többi ruha csak 12%-kal."
            :one(WARM,item)?"Meleg: átázva, hideg éjszakán kevésbé fázol benne.":"";
    }
}
