package hu.crusoe.standalone;

/** Rates per real second for the survival balance and the fishing rod. */
final class SurvivalRules {
    static final float FOOD_PER_SECOND = .0525f;
    static final float WATER_PER_SECOND = .075f;
    static final float WALKING_ENERGY_PER_SECOND = .0375f;
    static final float RUNNING_ENERGY_FACTOR = 4;
    static final float WALK_SPEED = 1.9f, RUN_SPEED = 3.4f, ROUTE_SPEED = 2.8f, TIRED_SPEED = 1.4f;
    static final float RUN_START = .93f, RUN_STOP = .82f;

    // Distance (tiles) between two contacts of the same foot on the 2D pose sheet.
    static float spriteCycle(boolean running) {return running?1.7f:1.3f;}

    static final float IDLE_ENERGY_PER_SECOND = .005f;
    static final float STARVATION_DAMAGE_PER_SECOND = .05f;
    static final int CATCHES_PER_ROD = 3;

    private SurvivalRules() {}
}
