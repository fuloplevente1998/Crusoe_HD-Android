package hu.crusoe.standalone;

/** Original terrain and salvage for Uszadék-öböl. */
final class DriftwoodCove {
    static final String NAME = "Uszadék-öböl";
    static final int SIZE = 24;
    static final int FORD_ROW = 13;
    static final int FORD_WEST = 14, FORD_EAST = 15;
    private static final int WET_SAND = 8;
    private static final int STRIDE = 180; // Shared world cell numbering.
    // Optional find at the end of the eastern grass strip (x=16, rows 11-15). The strip is
    // always reachable on foot from the northern beach; the ford only shortens the walk at low tide.
    // It is not part of SALVAGE, so the route to the pirate wreck never depends on it.
    static final int KEEPSAKE_ITEM = 70; // Tengeri csigaház.
    static final int KEEPSAKE_TILE = 15*STRIDE+16;
    // Story interaction point on the eastern grass strip, beyond the ford
    // and reachable by the northern upper path at high tide. It is separate
    // story data: no cove layer, route or tide rule changes for it, and it
    // is not a physical obstacle. The story layer offers the interaction
    // by proximity at this marker point, without placing a blocking object.
    static final int LOG_PAGE_X = 16, LOG_PAGE_Y = 11;
    static final int LOG_PAGE_TILE = LOG_PAGE_Y*STRIDE+LOG_PAGE_X;
    static final int LOG_PAGE_MARKER_ITEM = 50; // Hordó.
    private record Salvage(int tile,int item) {
        boolean available(byte[] objects){return (objects[tile]&255)==item+1;}
    }
    private static final Salvage[] SALVAGE = {
        new Salvage(4*STRIDE+12,12), // Vitorlavászon.
        new Salvage(5*STRIDE+14,13), // Szög.
        new Salvage(6*STRIDE+13,13)
    };

    // Water (~, =), sand (.), grass (g), palms (p) and rock (#).
    private static final String[] SHORE = {
        "~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~======~~=~~=====~~~~",
        "~~~==###=======####===~~",
        "~~==#ggg#######ggg#=.~~~",
        "~=.=#gpg.....gpg.g#==~~~",
        "~=.#gpgg........gg#.~~~~",
        "~~==#gg...gg....pg#=~~~~",
        "~~==#p....g......g#==~~~",
        "~~==#gg.g......pggp#=~~~",
        "~~~==#gg.........g#..~~~",
        "~~~~=#p....g......#=~~~~",
        "~~~===##........g##=~~~~",
        "~~~~==###=....=#g#==~~~~",
        "~~~~~=#g#.....==g#==~~~~",
        "~~~~~=#g#==..==#g#=~=.~~",
        "~~~~~=#g#======#g#=~..~~",
        "~~~~==##===~~===##===~~~",
        "~~~~~===~~~==~~~==~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~"
    };

    private DriftwoodCove() {}

    static int tile(int layer,int x,int y) {
        char cell=SHORE[y].charAt(x);
        return switch(layer) {
            case GameData.TERRAIN -> switch(cell) {
                case '~' -> 5;
                case '=' -> 6;
                case 'g','p' -> 1;
                case '#' -> 7;
                default -> 0;
            };
            case GameData.DECOR -> cell=='p'?18:0;
            case GameData.ROCKS -> cell=='#'?1:0;
            default -> 0;
        };
    }

    static boolean lowTide(float hour){
        return ((int)hour/6)%2==1;
    }

    static boolean floodSoon(float hour){
        // Final quarter-hour before noon or midnight (4.5 real seconds).
        return lowTide(hour)&&hour%6>=5.75f;
    }

    static String tideStatus(float hour){
        return switch((int)hour/6){
            case 0 -> "Dagály · apály 06:00-kor";
            case 1 -> "Apály · dagály 12:00-kor";
            case 2 -> "Dagály · apály 18:00-kor";
            default -> "Apály · dagály 00:00-kor";
        };
    }

    static boolean ford(int x,int y){
        return y==FORD_ROW&&x>=FORD_WEST&&x<=FORD_EAST;
    }

    static int fordBank(int x){
        return x==FORD_WEST?FORD_WEST-1:FORD_EAST+1;
    }

    static int terrainArt(int x,int y,boolean lowTide){
        return lowTide&&ford(x,y)?WET_SAND:tile(GameData.TERRAIN,x,y);
    }

    static byte[] initialObjects() {
        byte[] objects=new byte[STRIDE*STRIDE];
        for(Salvage salvage:SALVAGE)objects[salvage.tile()]=(byte)(salvage.item()+1);
        objects[KEEPSAKE_TILE]=(byte)(KEEPSAKE_ITEM+1);
        return objects;
    }

    static int remainingSalvage(byte[] objects){
        int remaining=0;
        for(Salvage salvage:SALVAGE)if(salvage.available(objects))remaining++;
        return remaining;
    }

    static boolean keepsakeAvailable(byte[] objects){
        return (objects[KEEPSAKE_TILE]&255)==KEEPSAKE_ITEM+1;
    }

    static int nextSalvage(byte[] objects){
        for(Salvage salvage:SALVAGE)if(salvage.available(objects))return salvage.tile();
        return -1;
    }

    static boolean buildingSite(int x,int y) {
        return x>=8&&x<=16&&y>=7&&y<=9;
    }
}
