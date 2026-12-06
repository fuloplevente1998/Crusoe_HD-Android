package hu.crusoe.standalone;

/** Original terrain and salvage for Uszadék-öböl. */
final class DriftwoodCove {
    static final String NAME = "Uszadék-öböl";
    static final int SIZE = 24;
    private static final int STRIDE = 180; // Shared world cell numbering.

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
        objects[4*STRIDE+12]=13; // Vitorlavászon.
        objects[5*STRIDE+14]=14; // Szög.
        objects[6*STRIDE+13]=14;
        return objects;
    }

    static boolean buildingSite(int x,int y) {
        return x>=8&&x<=16&&y>=7&&y<=9;
    }
}
