package hu.crusoe.standalone;

import java.util.Arrays;
import java.util.Base64;

/** Snapshot for the renderer. Only the native engine changes game state. */
final class IslandFrame {
    private GameEngine source;
    private boolean cove, lowTide, shortcut;
    private int areaId = -1;
    private byte[] objects;
    // At most 128 sparse edits. Index is in the compact map, not the
    // 180-wide native grid. A reset always sends the complete snapshot.
    private final byte[] edits = new byte[128 * 3];
    private long nextScan;
    private int wildlifeTurn;
    private int jsonQaSeq;
    private static final long OBJECT_INTERVAL_MS = 100;
    // QA measurement facts about the last update; read by IslandRenderer
    // only while a PerfProbe recording runs. No layer content is kept here.
    boolean lastReset, lastScanned, lastChanged, lastGlide;
    int lastObjectChars, lastTerrainChars;

    private static String terrain(GameEngine game) {
        int size = game.mapSize();
        byte[] cells = new byte[size * size * 3];
        int i = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int ground = game.inCove() ? DriftwoodCove.terrainArt(x, y, game.coveLowTide())
                        : game.mapTile(GameData.TERRAIN, x, y);
                int plant = game.mapTile(GameData.DECOR, x, y);
                boolean bridge = game.inIsland() && IslandTrail.hasFootbridge(x, y)
                        || game.inReef() && game.reefShortcutOpen() && QuietReef.shortcutTile(x, y);
                boolean rock = game.mapTile(GameData.ROCKS, x, y) > 0 && !game.passable(x, y)
                        && plant == 0 && game.objectAt(y * 180 + x) < 0;
                cells[i++] = (byte) ground;
                cells[i++] = (byte) plant;
                cells[i++] = (byte) (bridge ? 2 : rock ? 1 : 0);
            }
        }
        return Base64.getEncoder().encodeToString(cells);
    }

    String update(GameEngine game, long now, float yaw, float tilt, float viewRows) {
        return update(game, now, yaw, tilt, viewRows, 0);
    }

    // qaSeq > 0 only during a QA PerfProbe recording in the .qatest
    // package; it pairs Java and JS samples without comparing clocks.
    String update(GameEngine game, long now, float yaw, float tilt, float viewRows, int qaSeq) {
        lastReset = lastScanned = lastChanged = lastGlide = false;
        lastObjectChars = lastTerrainChars = 0;
        if (qaSeq > 0) jsonQaSeq = qaSeq; else jsonQaSeq = 0;
        StringBuilder json = new StringBuilder(192);
        json.append("{\"x\":").append(game.x - .5f).append(",\"z\":").append(game.y - .5f)
                .append(",\"hour\":").append(game.hour)
                .append(",\"weather\":").append(game.weather())
                .append(",\"forecast\":").append(game.forecastWeather())
                .append(",\"face\":").append((2 - game.playerFacing()) * Math.PI / 4)
                // Native walking phase advances with actual travel, including partial stick input.
                .append(",\"stride\":").append(game.animation / 8f)
                .append(",\"moving\":").append(game.walking && !game.afloat())
                .append(",\"afloat\":").append(game.afloat())
                .append(",\"raftArt\":").append(game.raftArt())
                .append(",\"selected\":").append(game.selected)
                .append(",\"yaw\":").append(yaw).append(",\"tilt\":").append(tilt)
                .append(",\"viewRows\":").append(viewRows).append(",\"wear\":[");
        for (int slot = 0; slot < 4; slot++) {
            if (slot > 0) json.append(',');
            json.append(game.wornItem(slot));
        }
        json.append(']');
        if (jsonQaSeq > 0) json.append(",\"qa\":").append(jsonQaSeq);
        // Animals glide between tiles; without this the 2.5D view could only
        // snap them to the destination tile (a visible teleport).
        java.util.Map<Integer,Integer> glides=game.wildlifeGlides();
        lastGlide = !glides.isEmpty();
        if(!glides.isEmpty()){
            json.append(",\"glideLeft\":").append(game.wildlifeStepRemaining())
                .append(",\"glide\":[");
            boolean first=true;
            for(var step:glides.entrySet()){
                if(!first)json.append(',');
                first=false;
                json.append('[').append(step.getKey()).append(',').append(step.getValue()).append(']');
            }
            json.append(']');
        }
        int size = game.mapSize();
        boolean reset = source != game || areaId != game.areaId() || (cove && lowTide != game.coveLowTide())
                || (game.inReef() && shortcut != game.reefShortcutOpen());
        lastReset = reset;
        if (reset) {
            source = game;
            cove = game.inCove();
            areaId = game.areaId();
            lowTide = game.coveLowTide();
            shortcut = game.reefShortcutOpen();
            json.append(",\"area\":\"").append(game.inFog() ? "fog" : game.inReef() ? "reef" : cove ? "cove" : "island").append('"');
            json.append(",\"passage\":").append(game.passageTile());
            String terrainLayer = terrain(game);
            lastTerrainChars = terrainLayer.length();
            json.append(",\"terrain\":\"").append(terrainLayer).append('"');
            objects = new byte[size * size];
            Arrays.fill(objects, (byte) -1);
        }
        // Deliver the destination object in the same frame as the first step.
        lastScanned = reset || now >= nextScan || wildlifeTurn != game.wildlifeTurn();
        if (lastScanned) {
            wildlifeTurn = game.wildlifeTurn();
            nextScan = now + OBJECT_INTERVAL_MS;
            int used = 0;
            for (int y = 0, i = 0; y < size; y++) {
                for (int x = 0; x < size; x++, i++) {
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
            lastChanged = reset || used > 0;
            if (lastChanged) {
                boolean sparse = !reset && used <= edits.length && used < objects.length;
                if (sparse) json.append(",\"objectDelta\":true");
                byte[] layer = sparse ? Arrays.copyOf(edits, used) : objects;
                lastObjectChars = 4*((layer.length+2)/3);
                json.append(",\"objects\":\"").append(Base64.getEncoder().encodeToString(layer)).append('"');
            }
        }
        return json.append('}').toString();
    }
}
