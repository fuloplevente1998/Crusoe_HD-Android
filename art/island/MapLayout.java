package hu.crusoe.standalone;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;

/** Local-only input for Blender. Use the same initial world and bridges as the game. */
public final class MapLayout {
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
            if (out.checkError()) throw new IOException("Incomplete Blender layout");
        }
    }
}
