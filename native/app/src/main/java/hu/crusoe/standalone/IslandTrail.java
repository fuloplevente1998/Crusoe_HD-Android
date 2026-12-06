package hu.crusoe.standalone;

/** Fixed additions to the native island for the foot route from the beach to the wreck. */
final class IslandTrail {
    record Footbridge(int westBank, int eastBank, int row) {}

    static final Footbridge[] FOOTBRIDGES = {
        new Footbridge(11, 15, 90),  // Western inlet, towards the plane.
        new Footbridge(79, 85, 84)   // Central river, towards the broken raft.
    };

    private IslandTrail() {}

    static boolean hasFootbridge(int x, int y) {
        for (Footbridge bridge : FOOTBRIDGES) {
            if (y == bridge.row() && x > bridge.westBank() && x < bridge.eastBank()) return true;
        }
        return false;
    }

    static boolean isCleared(int x, int y) {
        return switch (y) {
            case 127 -> x == 16;
            case 117 -> x == 19;
            case 157 -> x == 47;
            case 161 -> x == 50;
            case 58 -> x == 119;
            case 51 -> x == 132;
            case 53 -> x == 159;
            case 98 -> x == 171;
            default -> false;
        };
    }

    static boolean reservedForTrail(int x, int y) {
        if (isCleared(x, y) || hasFootbridge(x, y)) return true;
        for (Footbridge bridge : FOOTBRIDGES) {
            if (y == bridge.row() && (x == bridge.westBank() || x == bridge.eastBank())) return true;
        }
        return false;
    }
}
