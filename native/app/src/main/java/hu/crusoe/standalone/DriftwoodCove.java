package hu.crusoe.standalone;

/** Original terrain and salvage for Uszadék-öböl. */
final class DriftwoodCove {
    static final String NAME = "Uszadék-öböl";
    static final int SIZE = 24;
    private static final int STRIDE = 180; // Shared world cell numbering.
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
        "~~~~====~~~~~~~=====~~~~",
        "~~~==###=======####==~~~",
        "~~~=#ggg#######ggg#==~~~",
        "~~==#gpg.....gpg.g#==~~~",
        "~~=#gpgg........gg#=~~~~",
        "~~==#gg...gg....pg#=~~~~",
        "~~~=#p....g......g#==~~~",
        "~~~=#gg.g.......ggp#=~~~",
        "~~~~=#gg.........g#==~~~",
        "~~~~=#p....g......#=~~~~",
        "~~~~==##........###=~~~~",
        "~~~~~=###=....=###==~~~~",
        "~~~~~=#g#=....=#g#==~~~~",
        "~~~~~=#g#==..==#g#=~~~~~",
        "~~~~~=#g#======#g#=~~~~~",
        "~~~~==##===~~===##==~~~~",
        "~~~~~===~~~~~~~~==~~~~~~",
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

    static byte[] initialObjects() {
        byte[] objects=new byte[STRIDE*STRIDE];
        for(Salvage salvage:SALVAGE)objects[salvage.tile()]=(byte)(salvage.item()+1);
        return objects;
    }

    static int remainingSalvage(byte[] objects){
        int remaining=0;
        for(Salvage salvage:SALVAGE)if(salvage.available(objects))remaining++;
        return remaining;
    }

    static int nextSalvage(byte[] objects){
        for(Salvage salvage:SALVAGE)if(salvage.available(objects))return salvage.tile();
        return -1;
    }

    static boolean buildingSite(int x,int y) {
        return x>=8&&x<=16&&y>=7&&y<=9;
    }
}
