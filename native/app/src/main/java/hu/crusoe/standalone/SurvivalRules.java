package hu.crusoe.standalone;

/** Rates per real second for the survival balance and the fishing rod. */
final class SurvivalRules {
    static final float FOOD_PER_SECOND = .0525f;
    static final float WATER_PER_SECOND = .075f;
    static final float WALKING_ENERGY_PER_SECOND = .0375f;
    static final float RUNNING_ENERGY_FACTOR = 4;
    static final float WALK_SPEED = 1.5f, RUN_SPEED = 3.4f, ROUTE_SPEED = 2.8f, TIRED_SPEED = 1.4f;
    // A way as long as before costs as much energy as before, though he walks it at his ease.
    static final float STROLL_ENERGY_FACTOR = WALK_SPEED / ROUTE_SPEED;
    // A long tapped way is run at the full running speed, and still costs a tile what it always did.
    static final float LOPE_ENERGY_FACTOR = RUN_SPEED / ROUTE_SPEED;
    // A tapped route is taken at an easy run while this many tiles are left, and ends at a walk.
    static final float LOPE_START = 6, LOPE_STOP = 1.5f;
    static final float RUN_START = .93f, RUN_STOP = .82f;

    // Distance (tiles) between two contacts of the same foot on the 2D pose sheet.
    static float spriteCycle(boolean running) {return running?1.7f:1.3f;}

    static final float IDLE_ENERGY_PER_SECOND = .005f;
    static final float STARVATION_DAMAGE_PER_SECOND = .05f;
    static final int CATCHES_PER_ROD = 3;
    /** So much faster a raft goes with the big sail on it. */
    static final float SAIL_FACTOR = 1.3f;

    private SurvivalRules() {}
}
