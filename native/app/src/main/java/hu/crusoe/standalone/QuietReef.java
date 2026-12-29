package hu.crusoe.standalone;

/**
 * Csendes-zátony: the second island, as separate 2D map data.
 *
 * <p>Native expansion data, not original Java ME content. The layout is
 * assembled only from existing tile ids and item ids (sand, grass, palms,
 * rock, tent, campfire, barrel, knife, stone, branch, dry grass, mango,
 * coconut, bamboo, log), so no new artwork is needed and the original
 * 180x180 island data stays untouched. Walkability is this data alone:
 * it does not depend on the background image or the display size, and the
 * 2D and 3D views read the same tiles through {@link GameEngine}.
 *
 * <p>Places (tile = y*180+x, the shared world numbering):
 * <ul>
 *   <li>Kikötőpart (harbor): arrival on dry sand at (6,27), a narrow curved
 *       inlet below and a palm semicircle above it.</li>
 *   <li>Elhagyott tábor (abandoned camp): tent (9,18), cold campfire
 *       (10,19), barrel (11,18) and a knife (10,18) west of the rock divide.</li>
 *   <li>Északi szirt (northern bluff): signal site (24,5) inside a rock
 *       ring, first reached by the long western path through the gap at
 *       (20,6). Fire-making material grows and lies on the island.</li>
 *   <li>Rönkös rövidítés (log shortcut): a fallen log (item 11) lies across
 *       the channel at (24,12) between the bluff slope (24,11) and the
 *       southern bank (24,13). It is walkable only after the saved
 *       shortcut state is opened from the bluff side; the long path keeps
 *       working either way.</li>
 * </ul>
 * The east and west halves are split by a rock divide (x=17); the only
 * ground connection is the southern shore, so the opened shortcut is a
 * real saving on the harbor-to-bluff walk.
 */
final class QuietReef {
    static final String NAME = "Csendes-zátony";
    static final int SIZE = 32;
    private static final int STRIDE = 180; // Shared world cell numbering.

    static final int ARRIVAL_X = 6, ARRIVAL_Y = 27;
    static final int HARBOR_TILE = ARRIVAL_Y * STRIDE + ARRIVAL_X;
    static final int CAMP_TILE = 20 * STRIDE + 10;
    static final int CAMP_TENT_TILE = 18 * STRIDE + 9;
    static final int CAMP_FIRE_TILE = 19 * STRIDE + 10;
    static final int CAMP_BARREL_TILE = 18 * STRIDE + 11;
    static final int SIGNAL_TILE = 5 * STRIDE + 24;
    /** Tide pools on the southern shore: sand flats the ebb leaves behind (DriftwoodCove names the rhythm). */
    static final int[] POOL_TILES={29*STRIDE+5,29*STRIDE+8,28*STRIDE+12,27*STRIDE+26,28*STRIDE+26,30*STRIDE+5};
    static int poolAt(int tile){
        for(int i=0;i<POOL_TILES.length;i++)if(POOL_TILES[i]==tile)return i;
        return -1;
    }
    static final int SHORTCUT_X = 24, SHORTCUT_Y = 12;
    static final int SHORTCUT_TILE = SHORTCUT_Y * STRIDE + SHORTCUT_X;
    static final int SHORTCUT_NORTH_TILE = 11 * STRIDE + 24;
    static final int SHORTCUT_SOUTH_TILE = 13 * STRIDE + 24;

    // Existing item ids only; see HungarianTexts for the names.
    private static final int MANGO = 0, COCONUT = 1, STONE = 3, DRY_GRASS = 7,
        BRANCH = 8, TENT = 9, LOG = 11, CAMPFIRE = 16, BAMBOO = 38,
        BARREL = 50, KNIFE = 76;

    private record Placement(int x, int y, int item) {}
    private static final Placement[] PLACEMENTS = {
        new Placement(9, 18, TENT), new Placement(10, 19, CAMPFIRE),
        new Placement(11, 18, BARREL), new Placement(10, 18, KNIFE),
        new Placement(24, 12, LOG),
        // Signal-fire material, all obtainable on this island.
        new Placement(7, 20, STONE), new Placement(13, 21, STONE),
        new Placement(22, 18, STONE), new Placement(26, 24, STONE),
        new Placement(8, 21, BRANCH), new Placement(12, 17, BRANCH),
        new Placement(20, 22, BRANCH),
        new Placement(9, 22, DRY_GRASS), new Placement(14, 19, DRY_GRASS),
        new Placement(23, 20, DRY_GRASS), new Placement(25, 15, DRY_GRASS),
        // Food and building stock for a longer stay.
        new Placement(10, 25, MANGO), new Placement(12, 24, COCONUT),
        new Placement(27, 17, BAMBOO), new Placement(27, 18, BAMBOO),
        new Placement(21, 26, LOG), new Placement(15, 24, STONE)
    };

    // Water (~, =), sand (.), grass (g), palms (p) and rock (#).
    private static final String[] SHORE = {
        "~===========~~~~~===============",
        "=============~~~~===============",
        "===...#...===~~~~==............=",
        "==.g.......===~~~==g#########=.=",
        "====...gg..========g#g#ggg#g#=.=",
        "======..gg..=======g#ggggggg#=.=",
        "======..ggggggg====ggggggggg#..=",
        "=======..ggggggg=g=g#g#ggg#g#..=",
        "=..ggg=ggggggggggggg#ggggggg#..=",
        "==.gggggggggpggggggg####g####..=",
        "====ggg##ggggggggg######g#####==",
        "======#######gggg=######g##==#==",
        "~~======pggg##ggg=#=============",
        "~~======ggggggggg.######.###====",
        "~~===.=...ggggggg#ggg#ggggggg==~",
        "~~==.g##..########gggggggggg====",
        "~~==.gg#ggggggpg##gggggggpggg===",
        "~~==.gggggggggggg#gggggggggggg.=",
        "~~==.gggggggggggg#gggggggggggg.=",
        "~~===gggggggggggg##ggggggggg====",
        "~~===gggggggggggg##gggggggg=~===",
        "~~====ggggggggggg#ggggggg======~",
        "~====gggggggggg###ggggggg======~",
        "~===.gpgggggggggg#ggggggggg..==~",
        "===..pgpggggggggggggg#gggggg.===",
        "===.pggggpggggggggggggggg..=====",
        "==...gggggggg#gggggggggg......==",
        "==..g.........=======g==..g....=",
        "=..gg.........===========....#.=",
        "=.........=..===~~~======.....==",
        "=.#.......======~~~~~~~=========",
        "===============~~~~~~~~========="
    };

    private QuietReef() {}

    static int tile(int layer, int x, int y) {
        // Defensive: a short row must never crash startup map building.
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE || x >= SHORE[y].length())
            return layer == GameData.TERRAIN ? 5 : 0;
        char cell = SHORE[y].charAt(x);
        return switch (layer) {
            case GameData.TERRAIN -> switch (cell) {
                case '~' -> 5;
                case '=' -> 6;
                case 'g', 'p' -> 1;
                case '#' -> 7;
                default -> 0;
            };
            case GameData.DECOR -> cell == 'p' ? 18 : 0;
            case GameData.ROCKS -> cell == '#' ? 1 : 0;
            default -> 0;
        };
    }

    static boolean shortcutTile(int x, int y) {
        return x == SHORTCUT_X && y == SHORTCUT_Y;
    }

    static byte[] initialObjects() {
        byte[] objects = new byte[STRIDE * STRIDE];
        for (Placement placement : PLACEMENTS) {
            objects[placement.y() * STRIDE + placement.x()] = (byte) (placement.item() + 1);
        }
        return objects;
    }

    /** Flat ground near the camp and the harbor may hold new buildings. */
    static boolean buildingSite(int x, int y) {
        return x >= 5 && x <= 15 && y >= 16 && y <= 27;
    }
}
