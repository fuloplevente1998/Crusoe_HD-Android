package hu.crusoe.standalone;

/**
 * What is sometimes seen in the sky: a rainbow after the rain, while the sun is up.
 * It follows from the time and the weather, so nothing of it is saved.
 */
final class SkySigns {
    /** Hours of the game (18 seconds each): how soon it comes, how long it stays whole, and when it is gone. */
    static final float COMES=.15f, STAYS=2.6f, GONE=3.6f;
    private static final double NEVER=-100;

    /** When it last rained, in hours from the first day on. */
    private double wet=NEVER, last=NEVER;

    static double now(GameEngine game){return game.day*24.0+game.hour;}
    private static boolean rains(int weather){return weather==WeatherSystem.RAIN||weather==WeatherSystem.STORM;}

    /** Twice a second, from Homestead. */
    void look(GameEngine game){
        double now=now(game);
        // Just loaded, or he has slept: whether it rained before is in the schedule.
        if(now<last||now-last>.4){
            int block=WeatherSystem.blockOf(game.hour);
            int before=block>0?WeatherSystem.scheduled(game.day,block-1):WeatherSystem.scheduled(Math.max(1,game.day-1),3);
            wet=game.expansion.weatherOverride<0&&rains(before)?game.day*24.0+block*6:NEVER;
        }
        if(rains(game.weather()))wet=now;
        last=now;
    }
    /** How strong the rainbow is, 0 to 1. */
    float rainbow(GameEngine game){
        int weather=game.weather();
        if(rains(weather)||weather==WeatherSystem.FOG||game.inFog())return 0;
        float since=(float)(now(game)-wet);
        if(since<=0||since>=GONE)return 0;
        float sun=Math.min(1,Math.min(game.hour-6,18-game.hour)/.3f);
        float shown=Math.min(1,since/COMES)*Math.min(1,(GONE-since)/(GONE-STAYS))*Math.max(0,sun);
        return weather==WeatherSystem.CLOUDY?.75f*shown:shown;
    }
    /** For the 3D view (art/island/sky-signs.js), only while there is something to see. */
    void write(StringBuilder json,GameEngine game){
        if(game.indoors())return;
        float bow=rainbow(game);
        if(bow>.004f)json.append(",\"rainbow\":").append(Math.round(bow*200)/200f);
    }
}
