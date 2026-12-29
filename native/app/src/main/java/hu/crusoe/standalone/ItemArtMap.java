package hu.crusoe.standalone;

/**
 * Which picture identifies each item (120 original + expansion), independent of Android so
 * the engine checks can audit it. The world, backpack, recipe cards and
 * ingredient rows all draw through this one mapping, so an item cannot look
 * like one thing on the map and another in a recipe.
 *
 * Sheets 0 through 4 and the camp sheet 6 are 4x4 atlases and
 * {@link #CELL} selects a cell. The broken raft has a standalone bitmap.
 * Every item has a painted picture of its own: no two share a cell, only cooked food has
 * the raw one's in another colour, and
 * nothing is drawn from plain shapes (art/items, native/docs/ARTWORK.md).
 */
final class ItemArtMap {
    static final int BROKEN_RAFT_SHEET = 5;
    static final int CAMP_SHEET = 6;
    static final int EXPANSION_SHEET = 7;
    static final int EXPANSION2_SHEET = 8;
    static final int WORN_SHEET = 9;
    static final int WORN2_SHEET = 10;
    static final int TORCH_SHEET = 11;
    static final int EXPANSION3_SHEET = 12;
    static final int EXPANSION4_SHEET = 13;
    static final int[] SHEET = new int[ExpansionCatalog.TOTAL_ITEMS], CELL = new int[ExpansionCatalog.TOTAL_ITEMS];

    static {
        java.util.Arrays.fill(SHEET, -1);
        assign(0, new int[][]{{1,14},{6,3},{7,13},{8,2},{9,6},{11,12},{16,15},{17,11},{18,5},{19,7},{21,1},{38,8}});
        assign(1, new int[][]{{40,0},{56,1},{57,2},{58,3},{2,4},{59,5},{4,6},{41,7},{42,8},{43,9},{44,10},{46,11},{47,12},{48,13},{51,14},{61,15}});
        assign(2, new int[][]{{64,0},{65,1},{66,2},{67,3},{68,4},{70,5},{71,6},{72,7},{73,8},{74,9},{75,10},{90,11},{0,12},{24,13},{25,14},{27,15}});
        assign(3, new int[][]{{76,0},{5,1},{77,2},{78,3},{79,4},{80,5},{22,6},{23,7},{86,8},{89,9},{96,10},{97,11},{13,12},{12,13},{92,14},{98,15}});
        assign(4, new int[][]{{26,0},{28,1},{30,2},{31,3},{32,4},{33,5},{20,6},{35,7},{39,8},{36,9},{37,10},{29,11},{69,12},{91,13},{81,14},{83,15}});
        // Painted camp items (approved mockups, native/scripts/build_camp_atlas.py):
        // spit, hut, bed, double bed, weaving frame, loom chair, pottery
        // wheel, barrel, pot, carpet — each its own cell, no Canvas shapes.
        assign(CAMP_SHEET, new int[][]{{82,0},{10,1},{15,2},{85,3},{34,4},{117,5},{88,6},{50,7},{87,8},{60,9}});
        // Painted expansion items (native/scripts/build_expansion_atlas.py):
        // sheet 7 holds ids 120-135, sheet 8 ids 136-143, each its own cell.
        for(int id=120;id<=135;id++){SHEET[id]=EXPANSION_SHEET;CELL[id]=id-120;}
        for(int id=136;id<=143;id++){SHEET[id]=EXPANSION2_SHEET;CELL[id]=id-136;}
        // Worn handmade clothing/materials (build_worn_atlas.py, Levi-approved
        // mockup): sheet 9 ids 99-114, sheet 10 cells for 115,116,118,119,14,45,55.
        for(int id=99;id<=114;id++){SHEET[id]=WORN_SHEET;CELL[id]=id-99;}
        assign(WORN2_SHEET, new int[][]{{115,0},{116,1},{118,2},{119,3},{14,4},{45,5},{55,6}});
        SHEET[84]=BROKEN_RAFT_SHEET;
        // Second-wave items: 161-174 on expansion3, 175-177 on expansion4.
        for(int id=ExpansionCatalog.EXTRA_FIRST;id<=ExpansionCatalog.STAR_CHART;id++){SHEET[id]=EXPANSION3_SHEET;CELL[id]=id-ExpansionCatalog.EXTRA_FIRST;}
        for(int id=ExpansionCatalog.SEAFOOD_POT;id<=ExpansionCatalog.SNAKE_STEW;id++){SHEET[id]=EXPANSION4_SHEET;CELL[id]=id-ExpansionCatalog.SEAFOOD_POT;}
        // Pictures that used to be recoloured neighbours: the plain raft, gull,
        // pelican, toucan, ibis, boa, finished large sail and loose stones.
        assign(EXPANSION2_SHEET, new int[][]{{94,8},{52,9},{53,10},{62,11},{63,12},{49,13},{54,14},{3,15}});
        assign(WORN2_SHEET, new int[][]{{93,7}}); // Giant log.
        // Cooked food is the raw one with another colour (ItemArt.cooked).
        for(int id=Kitchen.FIRST;id<ExpansionCatalog.TOTAL_ITEMS;id++)if(Kitchen.isCooked(id)){SHEET[id]=SHEET[Kitchen.raw(id)];CELL[id]=CELL[Kitchen.raw(id)];}
        SHEET[ExpansionCatalog.TORCH]=TORCH_SHEET; // art/torch.webp, a picture of its own.
    }

    private static void assign(int sheet, int[][] pairs) {
        for (int[] pair : pairs) { SHEET[pair[0]] = sheet; CELL[pair[0]] = pair[1]; }
    }

    /** Identity of the picture an item is drawn with; equal keys look alike. */
    static String artKey(int id) {
        if (id < 0 || id >= ExpansionCatalog.TOTAL_ITEMS || SHEET[id] < 0) return "none";
        return "sheet" + SHEET[id] + ":cell" + CELL[id] + (Kitchen.isCooked(id) ? ":cooked" : "");
    }

    private ItemArtMap() {}
}
