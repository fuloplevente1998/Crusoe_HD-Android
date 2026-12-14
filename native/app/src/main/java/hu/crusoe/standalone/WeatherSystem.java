package hu.crusoe.standalone;

/**
 * Deterministic, time-based weather in 6-hour blocks (the tide's rhythm).
 * The schedule is a pure function of day + block, so the forecast is
 * always consistent after reload and needs no save field of its own;
 * a QA override and the last world-event day live in the CSV10 block.
 * Effects are gentle: no weather can kill or strand the player.
 */
final class WeatherSystem {
    static final int SUNNY=0, CLOUDY=1, RAIN=2, STORM=3, FOG=4, HEAT=5;
    static final String[] NAMES={"Napsütés","Felhős idő","Eső","Trópusi vihar","Köd","Hőség"};
    static final String[] NAMES_EN={"Sunny","Cloudy","Rain","Tropical storm","Fog","Heat"};

    private WeatherSystem() {}

    static int blockOf(float hour){return Math.min(3,Math.max(0,(int)(hour/6)));}
    /** Weather for a day/block; day 1 starts sunny so the opening is calm. */
    static int scheduled(int day,int block){
        if(day<=1)return block<2?SUNNY:CLOUDY;
        long h=(day*2654435761L)^(block*40503L)^(day<<7);
        int roll=(int)Math.floorMod(h>>>9,100);
        if(roll<38)return SUNNY;
        if(roll<58)return CLOUDY;
        if(roll<74)return RAIN;
        if(roll<82)return FOG;
        if(roll<92)return HEAT;
        return STORM;
    }
    static int next(int day,float hour){
        int block=blockOf(hour);
        return block<3?scheduled(day,block+1):scheduled(day+1,0);
    }
    /** Water-drain multiplier; heat thirsts, rain and storm spare water. */
    static float waterFactor(int weather){
        return switch(weather){case HEAT->1.15f;case RAIN->0.9f;case STORM->0.95f;default->1f;};
    }
    static float energyFactor(int weather){
        return switch(weather){case STORM->1.05f;default->1f;};
    }
    static boolean sailingBlocked(int weather){return weather==STORM;}
    static boolean needsLight(int weather){return weather==FOG;}
    /** Advance warning text for the coming block, or empty. */
    static String warning(int nextWeather){
        return switch(nextWeather){
            case STORM->"A horizonton viharfelhők gyűlnek. Keress menedéket, és ne szállj vízre.";
            case HEAT->"Holnap hőség várható: készíts vizet az útra.";
            case FOG->"Köd közeleg. Lámpással vagy hajózási készlettel biztonságosabb az út.";
            case RAIN->"Eső közeleg: az esővízgyűjtő megtelik majd.";
            default->"";
        };
    }
}
