package hu.crusoe.standalone;

import java.util.Arrays;
import java.util.Base64;

/** Snapshot for the renderer. Only the native engine changes game state. */
final class IslandFrame {
    private GameEngine source;
    /** The tiles offered for a building or camp gear, or null. */
    Placement placement;
    /** The minigame on the screen or null, and the way the camera looks in it. */
    HarvestGame field;
    float look;
    /** Height of the camera, 1 is the view of the classic controls. */
    float lift=1;
    /** Share of the usual distance, and whether his head keeps its place on the screen. */
    float zoom=1;
    boolean head;
    /** Nothing lies over the island: what he does can be seen. */
    boolean open;
    private boolean cove, lowTide, shortcut;
    private int areaId = -1, bridges;
    private byte[] objects;
    private String finds, home, way, wave;
    // At most 128 sparse edits. Index is in the compact map, not the
    // 180-wide native grid. A reset always sends the complete snapshot.
    private final byte[] edits = new byte[128 * 3];
    private long nextScan;
    private int wildlifeTurn;
    private static final long OBJECT_INTERVAL_MS = 100;
    /** Farther from him than this no animal moves (Roam, Wary). */
    private static final int ANIMALS = 14;

    private static String terrain(GameEngine game) {
        int size = game.mapSize();
        byte[] cells = new byte[size * size * 3];
        int i = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int ground = game.inCove() ? DriftwoodCove.terrainArt(x, y, game.coveLowTide())
                        : game.mapTile(GameData.TERRAIN, x, y);
                int plant = game.mapTile(GameData.DECOR, x, y);
                boolean bridge = game.inIsland() && (IslandTrail.hasFootbridge(x, y) || RopeBridges.crosses(game, x, y))
                        || game.inReef() && game.reefShortcutOpen() && QuietReef.shortcutTile(x, y);
                boolean rock = game.mapTile(GameData.ROCKS, x, y) > 0 && !game.passable(x, y)
                        && plant == 0 && game.objectAt(y * 180 + x) < 0
                        && !(game.inIsland() && game.homestead.blocks(y * 180 + x));
                cells[i++] = (byte) ground;
                cells[i++] = (byte) plant;
                cells[i++] = (byte) (bridge ? 2 : rock ? 1 : 0);
            }
        }
        return Base64.getEncoder().encodeToString(cells);
    }

    String update(GameEngine game, long now, float yaw, float tilt, float viewRows) {
        CaveRoom cave = game.finds.cave;
        boolean inside = game.indoors();
        StringBuilder json = new StringBuilder(192);
        json.append("{\"x\":").append(cave.inside() ? cave.islandX() : inside ? game.homestead.room.islandX() : game.x - .5f).append(",\"z\":").append(cave.inside() ? cave.islandZ() : inside ? game.homestead.room.islandZ() : game.y - .5f)
                .append(",\"hour\":").append(game.hour)
                .append(",\"weather\":").append(game.weather())
                .append(",\"forecast\":").append(game.forecastWeather())
                .append(",\"face\":").append((2 - game.playerFacing()) * Math.PI / 4)
                // Native walking phase advances with actual travel, including partial stick input.
                .append(",\"stride\":").append(game.animation / 8f)
                .append(",\"moving\":").append(game.walking && !game.afloat())
                .append(",\"running\":").append(game.running())
                .append(",\"afloat\":").append(game.afloat())
                .append(",\"raftArt\":").append(game.raftArt())
                .append(",\"lamp\":").append(game.exposure.lamp())
                .append(",\"selected\":").append(game.selected)
                .append(",\"yaw\":").append(yaw).append(",\"tilt\":").append(tilt)
                .append(",\"lift\":").append(lift)
                .append(",\"zoom\":").append(zoom).append(",\"head\":").append(head)
                .append(",\"satchel\":").append(Satchel.fullness(game.inventory))
                .append(",\"viewRows\":").append(viewRows).append(",\"wear\":[");
        for (int slot = 0; slot < 4; slot++) {
            if (slot > 0) json.append(',');
            json.append(game.wornItem(slot));
        }
        json.append(']');
        if (placement != null) placement.write(json);
        // Whether the lighthouse he sees is the ruin or burns again (lighthouse.js).
        if (game.inFog() && game.expansion.endgame(ExpansionState.END_LIGHTHOUSE)) json.append(",\"beacon\":true").append(game.story.beaconLit() ? "" : ",\"beaconOut\":true");
        // What his hands are doing (deeds.js). It starts there when a new one is seen.
        Deed deed = game.deed;
        if (deed.age(now, open) >= 0)
            json.append(",\"deed\":[").append(deed.count).append(',').append(deed.kind).append(',').append(deed.item)
                .append(',').append(inside ? -1 : deed.tile).append(',').append(deed.tool).append(']');
        SceneFrame.write(json, game, field, look);
        game.homestead.parrot(json);
        game.homestead.company(json);
        game.homestead.room.write(json);
        cave.write(json);
        game.homestead.sky.write(json, game);
        // Animals glide between tiles; without this the 3D view could only
        // snap them to the destination tile (a visible teleport).
        java.util.Map<Integer,Integer> glides=game.wildlifeGlides();
        if(!glides.isEmpty()){
            json.append(",\"glide\":[");
            boolean first=true;
            for(var step:glides.entrySet()){
                if(!first)json.append(',');
                first=false;
                // How much of it is ahead, and how it goes: 1 it comes from another step, 2 it goes on, 4 it runs.
                int tile=step.getKey();
                boolean runs=game.wary.left(tile)>=0;
                json.append('[').append(tile).append(',').append(step.getValue()).append(',').append(game.stepLeft(tile))
                    .append(',').append(runs?4+game.wary.joined(tile):game.roam.joined(tile)).append(']');
            }
            json.append(']');
        }
        game.wary.write(json);
        int size = game.mapSize();
        boolean reset = source != game || areaId != game.areaId() || (cove && lowTide != game.coveLowTide())
                || (game.inReef() && shortcut != game.reefShortcutOpen())
                || bridges != game.expansion.nova[Nova.BRIDGES];
        if (reset) {
            source = game;
            cove = game.inCove();
            areaId = game.areaId();
            lowTide = game.coveLowTide();
            shortcut = game.reefShortcutOpen();
            bridges = game.expansion.nova[Nova.BRIDGES];
            json.append(",\"area\":\"").append(game.inFog() ? "fog" : game.inReef() ? "reef" : cove ? "cove" : "island").append('"');
            json.append(",\"passage\":").append(game.passageTile());
            json.append(",\"terrain\":\"").append(terrain(game)).append('"');
            objects = new byte[size * size];
            Arrays.fill(objects, (byte) -1);
            finds = home = way = wave = null;
        }
        // The dots of the way to a goal (Trail.java), whenever they change.
        String trail = game.trail.told();
        if (!trail.equals(way)) json.append(",\"way\":").append(way = trail);
        // Deliver the destination object in the same frame as the first step.
        boolean all = reset || now >= nextScan;
        if (all || wildlifeTurn != game.wildlifeTurn()) {
            wildlifeTurn = game.wildlifeTurn();
            if (all) nextScan = now + OBJECT_INTERVAL_MS;
            // Every animal has a rhythm of its own, so one of them sets out at almost any time: only around him, then.
            int left = all ? 0 : Math.max(0, (int) game.x - ANIMALS), right = all ? size : Math.min(size, (int) game.x + ANIMALS + 1);
            int top = all ? 0 : Math.max(0, (int) game.y - ANIMALS), bottom = all ? size : Math.min(size, (int) game.y + ANIMALS + 1);
            String places = game.finds.places();
            if (!places.equals(finds)) json.append(",\"finds\":").append(finds = places);
            String homestead = game.homestead.places();
            if (!homestead.equals(home)) json.append(",\"home\":").append(home = homestead);
            // Hives, gorges, tide pools and salt pans: NovaDeeds.places.
            String second = game.wave.places();
            if (!second.equals(wave)) json.append(",\"wave\":").append(wave = second);
            int used = 0;
            for (int y = top; y < bottom; y++) {
                for (int x = left, i = y * size + x; x < right; x++, i++) {
                    byte value = (byte) (game.objectAt(y * 180 + x) + 1);
                    if (objects[i] != value) {
                        objects[i] = value;
                        if (!reset && used < edits.length) {
                            edits[used] = (byte) (i >>> 8);
                            edits[used + 1] = (byte) i;
                            edits[used + 2] = value;
                        }
                        used += 3;
                    }
                }
            }
            if (reset || used > 0) {
                boolean sparse = !reset && used <= edits.length && used < objects.length;
                if (sparse) json.append(",\"objectDelta\":true");
                byte[] layer = sparse ? Arrays.copyOf(edits, used) : objects;
                json.append(",\"objects\":\"").append(Base64.getEncoder().encodeToString(layer)).append('"');
            }
        }
        return json.append('}').toString();
    }
}
