package hu.crusoe.standalone;

/**
 * Ködsziget (Fog Island): a third walkable region, 40x40, generated
 * deterministically from the same tile/item ids as the reef and cove,
 * plus the expansion items (herb, resin, coir, lens, treasure).
 * Zones: sandy harbor (south), dense palm forest (west), rocky
 * highland with the lighthouse (north-east), fresh-water spring
 * (centre-east), hidden cave (centre-north), abandoned expedition
 * camp (west), wreck (east shore) and rare-resource groves.
 * The return trip is always available from the harbor; nothing here
 * can strand the player (food, water and raft material grow locally).
 */
final class FogIsland {
    static final String NAME = "Ködsziget";
    static final int SIZE = 40;
    private static final int STRIDE = 180;

    static final int ARRIVAL_X = 20, ARRIVAL_Y = 36;
    static final int HARBOR_TILE = ARRIVAL_Y * STRIDE + ARRIVAL_X;
    static final int CAMP_TILE = 28 * STRIDE + 8;
    static final int LIGHTHOUSE_X = 30, LIGHTHOUSE_Y = 6;
    static final int LIGHTHOUSE_TILE = LIGHTHOUSE_Y * STRIDE + LIGHTHOUSE_X;
    static final int SPRING_X = 24, SPRING_Y = 20;
    static final int SPRING_TILE = SPRING_Y * STRIDE + SPRING_X;
    static final int CAVE_X = 18, CAVE_Y = 10;
    static final int CAVE_TILE = CAVE_Y * STRIDE + CAVE_X;
    static final int WRECK_TILE = 24 * STRIDE + 35;

    private record Placement(int x,int y,int item) {}
    private static final Placement[] PLACEMENTS = {
        // Abandoned expedition camp (west).
        new Placement(8,28,9), new Placement(9,29,16), new Placement(10,28,50),
        new Placement(9,28,ExpansionCatalog.SIGNAL_PART),
        new Placement(7,30,0), new Placement(11,30,1),
        // Harbor stock: the return trip never needs imported material.
        new Placement(18,35,11), new Placement(22,35,38),
        new Placement(19,34,ExpansionCatalog.COIR),
        new Placement(21,34,3), new Placement(17,36,8),
        // Forest: herbs, resin, food.
        new Placement(6,14,ExpansionCatalog.HERB), new Placement(9,18,ExpansionCatalog.HERB),
        new Placement(12,12,ExpansionCatalog.HERB), new Placement(7,22,ExpansionCatalog.RESIN),
        new Placement(13,20,ExpansionCatalog.RESIN), new Placement(10,24,0),
        new Placement(5,18,24), new Placement(14,16,1),
        // Spring banks and centre.
        new Placement(23,19,ExpansionCatalog.HERB), new Placement(26,22,38),
        new Placement(22,23,8), new Placement(27,18,0),
        // Cave treasure and the lens at the wreck.
        new Placement(CAVE_X,CAVE_Y,ExpansionCatalog.TREASURE),
        new Placement(34,23,ExpansionCatalog.LIGHTHOUSE_LENS),
        new Placement(35,24,18), new Placement(33,25,37),
        // Highland and lighthouse approach.
        new Placement(29,8,3), new Placement(31,10,7), new Placement(27,6,8),
        // Wildlife: goat in the forest, parrot near the spring, snake by the cave.
        new Placement(11,15,4), new Placement(25,17,51), new Placement(16,14,48),
    };


    // Organic shoreline: table data instead of the perfect ellipse.
    // Water (~), spring (s), rock (#), grass (g) and sand (.).
    // Zones stay where they were: highland, cave, spring, lighthouse
    // corridor and harbor tiles match the previous generated layout;
    // only the coast line changed. Palms still follow palm() below,
    // which only decorates grass, exactly as the old ellipse map did.
    private static final String[] SHORE = {
        "~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~....~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~.........~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~..............~~~~~~~~~.g.~",
        "~~~~~~~~~~~.......gg........~~~~~~~~..~~",
        "~~~~~~~~~.....gggggg........##~~~~~~~~~~",
        "~~~~~~~~....ggggggggg.....gg...~~~~~~~~~",
        "~~~~~~~...gggggggggggggggggg##.##~~~~~~~",
        "~~~~~~~..ggggggg#####ggggggg##g###~~~~~~",
        "~~~~~~..gggggggg#ggg#ggggggg##g###~~~~~~",
        "~~~~~..ggggggggg#ggg#ggggggg##g####~~~~~",
        "~~~~~.gggggggggg#ggg#ggggggg##g#####~~~~",
        "~~~~..gggggggggg##g##ggggggg##g#####~~~~",
        "~~~~.gggggggggggggggggggggggggggggg..~~~",
        "~~~..gggggggggggggggggggggggggggggg....~",
        "~~~..ggggggggggggggggggggggggggggggg....",
        "~~~.gggggggggggggggggggggggggggggggg....",
        "~~~.ggggggggggggggggggggggggggggggggg...",
        "~~~.ggggggggggggggggggggggggggggggggg...",
        "~~..ggggggggggggggggggggggggggggggggg...",
        "~~..ggggggggggggggggggggssgggggggggg...~",
        "~.g.gggggggggggggggggggggggggggggggg...~",
        "~.g.gggggggggggggggggggggggggggggggg..~~",
        "~.g.gggggggggggggggggggggggggggggggg..~~",
        "~.gg.gggggggggggggggggggggggggggggg...~~",
        "~.gg.gggggggggggggggggggggggggggggg...~~",
        "~~.g.gggggggggggggggggggggggggggggg..~~~",
        "~~....gggggggggggggggggggggggggggg...~~~",
        "~~~~..gggggggggggggggggggggggg......~~~~",
        "~~~~..ggggggggggggggggggggggg.......~~~~",
        "~~~~..g.gggggggggggggggggggg.......~~~~~",
        "~~~~...ggggggggggggggggggggg......~~~~~~",
        "~~~~~...gggggggggggggggggggg....~~~~~~~~",
        "~~~~~.....gggggggggggggggggg...~~~~~~~~~",
        "~~~~~~........gggggggggggg...~~~~~~~~~~~",
        "~~~~~~~~..........gggg......~~~~~~~~~~~~",
        "~~~~~~~~~~~...~~.........~~~~~~~~~~~~~~~",
        "~~~~~~~~~~...~~~~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~",
        "~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~"
    };

    private FogIsland() {}

    private static double ellipse(int x,int y){
        double dx=(x-19.5)/18.0, dy=(y-19.5)/17.5;
        return dx*dx+dy*dy;
    }
    private static boolean highland(int x,int y){
        // Rocky north-east with a cleared path to the lighthouse.
        return x>=28&&y<=12&&x!=30&&y!=LIGHTHOUSE_Y;
    }
    private static boolean caveWall(int x,int y){
        int ring=Math.max(Math.abs(x-CAVE_X),Math.abs(y-CAVE_Y));
        return ring==2&&!(x==CAVE_X&&y==CAVE_Y+2);
    }
    private static boolean spring(int x,int y){
        return y==SPRING_Y&&(x==SPRING_X||x==SPRING_X+1);
    }
    private static boolean palm(int x,int y){
        if(ellipse(x,y)>0.8||highland(x,y)||caveWall(x,y)||spring(x,y))return false;
        boolean forest=x>=4&&x<=15&&y>=9&&y<=27;
        if(forest)return (x*7+y*13)%11==0;
        return (x*5+y*17)%23==0&&y>14;
    }

    static int tile(int layer,int x,int y){
        if(x<0||x>=SIZE||y<0||y>=SIZE)return layer==GameData.TERRAIN?5:0;
        char cell=SHORE[y].charAt(x);
        return switch(layer){
            case GameData.TERRAIN -> switch(cell){
                case '~' -> 5;                  // sea
                case 's' -> 4;                  // fresh-water spring
                case '#' -> 7;                  // rock
                case 'g' -> 1;                  // grass
                default -> 0;                   // sand rim / harbor
            };
            case GameData.DECOR -> cell=='g'&&palm(x,y)?18:0;
            case GameData.ROCKS -> cell=='#'?1:0;
            default -> 0;
        };
    }

    static byte[] initialObjects(){
        byte[] objects=new byte[STRIDE*STRIDE];
        for(Placement p:PLACEMENTS)objects[p.y()*STRIDE+p.x()]=(byte)(p.item()+1);
        return objects;
    }

    /** Flat ground near the harbor and camp may hold new buildings. */
    static boolean buildingSite(int x,int y){
        return x>=5&&x<=27&&y>=24&&y<=37&&ellipse(x,y)<=0.95;
    }
    static boolean nearSpring(int x,int y){
        return Math.abs(x-SPRING_X)<=1&&Math.abs(y-SPRING_Y)<=1;
    }
}
