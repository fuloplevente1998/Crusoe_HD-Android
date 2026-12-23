package hu.crusoe.standalone;

/** Rates per real second for the survival balance and the fishing rod. */
final class SurvivalRules {
    static final float FOOD_PER_SECOND = .0525f;
    static final float WATER_PER_SECOND = .075f;
    static final float WALKING_ENERGY_PER_SECOND = .0375f;
    static final float IDLE_ENERGY_PER_SECOND = .005f;
    static final float STARVATION_DAMAGE_PER_SECOND = .05f;
    static final int CATCHES_PER_ROD = 3;

    private SurvivalRules() {}
}
