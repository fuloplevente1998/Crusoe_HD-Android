package hu.crusoe.standalone;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;

/** Local-only input for Blender. Use the same initial world and bridges as the game. */
public final class MapLayout {
    private interface Tiles { int at(int layer, int x, int y); }

    private static void region(PrintWriter out, String name, int size, Tiles tiles, byte[] items, int stride) {
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            int item = (items[y * stride + x] & 255) - 1, plant = tiles.at(GameData.DECOR, x, y);
            boolean rock = tiles.at(GameData.ROCKS, x, y) > 0 && plant == 0 && item < 0;
            int ground = tiles.at(GameData.TERRAIN, x, y);
            out.printf("%s,%d,%d,%d,%d,%d,%d,0,%d%n", name, x, y, ground, plant, rock ? 1 : 0, item,
                    ground < 5 && plant == 0 && !rock && item < 0 ? 1 : 0);
        }
    }

    public static void main(String[] args) throws IOException {
        GameData data;
        try (var source = Files.newInputStream(Path.of(args[0]))) {
            data = new GameData(source);
        }
        GameEngine game = new GameEngine(data);
        try (var out = new PrintWriter(Files.newBufferedWriter(Path.of(args[1])))) {
            out.println("area,x,y,ground,plant,rock,object,bridge,walk");
            for (int y = 0; y < data.height; y++) {
                for (int x = 0; x < data.width; x++) {
                    int ground = data.tile(GameData.TERRAIN, x, y);
                    int plant = data.tile(GameData.DECOR, x, y);
                    int item = game.objectAt(y * data.width + x);
                    boolean rock = data.tile(GameData.ROCKS, x, y) > 0
                            && plant == 0 && item < 0 && !game.passable(x, y);
                    boolean bridge = IslandTrail.hasFootbridge(x, y);
                    out.printf("island,%d,%d,%d,%d,%d,%d,%d,%d%n", x, y, ground, plant,
                            rock ? 1 : 0, item, bridge ? 1 : 0, game.passable(x, y) ? 1 : 0);
                }
            }
            byte[] salvage = DriftwoodCove.initialObjects();
            for (int y = 0; y < DriftwoodCove.SIZE; y++) {
                for (int x = 0; x < DriftwoodCove.SIZE; x++) {
                    boolean walk = (DriftwoodCove.tile(GameData.TERRAIN, x, y) < 5
                            || DriftwoodCove.ford(x, y)) && DriftwoodCove.tile(GameData.DECOR, x, y) == 0
                            && salvage[y * data.width + x] == 0;
                    out.printf("cove,%d,%d,%d,%d,%d,%d,0,%d%n", x, y,
                            DriftwoodCove.terrainArt(x, y, true),
                            DriftwoodCove.tile(GameData.DECOR, x, y),
                            DriftwoodCove.tile(GameData.ROCKS, x, y),
                            (salvage[y * data.width + x] & 255) - 1, walk ? 1 : 0);
                }
            }
            // The two sailing destinations, for the Android-like shooter only.
            region(out, "reef", QuietReef.SIZE, QuietReef::tile, QuietReef.initialObjects(), data.width);
            region(out, "fog", FogIsland.SIZE, FogIsland::tile, FogIsland.initialObjects(), data.width);
            if (out.checkError()) throw new IOException("Incomplete Blender layout");
        }
    }
}
