package hu.crusoe.standalone;

/**
 * What is sometimes seen in the sky: a rainbow after the rain, while the sun is up, and a shooting star
 * or two on some clear nights.
 * It follows from the time and the weather, so nothing of it is saved.
 */
final class SkySigns {
    /** Hours of the game (18 seconds each): how soon it comes, how long it stays whole, and when it is gone. */
    static final float COMES=.15f, STAYS=2.6f, GONE=3.6f;
    /** How long a star falls, in hours of the game: a little more than a second. */
    static final float FLIGHT=.064f;
    /** So long Friday can still speak of the one that has just fallen. */
    private static final float TALKED_OF=.5f;
    private static final double NEVER=-100;

    /** When it last rained, in hours from the first day on. */
    private double wet=NEVER, last=NEVER, fell=NEVER;
    /** The night whose star has been spoken of. */
    private int told=-1;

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
        int night=night(game);
        if(now-last<=.4&&told!=night&&clear(game)&&!game.indoors())for(int i=0;i<3;i++){
            double end=star(night,i)+FLIGHT;
            if(end>last&&end<=now){fell=now;told=night;}
        }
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
    private static boolean clear(GameEngine game){int weather=game.weather();return (weather==WeatherSystem.SUNNY||weather==WeatherSystem.HEAT)&&!game.inFog();}
    /** The day on whose evening this night began. */
    private static int night(GameEngine game){return game.hour<12?game.day-1:game.day;}
    private static int roll(int night,int what){
        long h=(night*2654435761L+what*40503L)*0x9E3779B97F4A7C15L;
        return (int)Math.floorMod((h^h>>>29)>>>11,1000);
    }
    /** When star 0, 1 or 2 of that night begins to fall, in hours from the first day on; NEVER if there is none. */
    static double star(int night,int i){
        // Every other night or so has one, a few have more.
        int many=roll(night,0);
        if(many>=(i==0?500:i==1?250:90))return NEVER;
        return night*24.0+20.5+(i*2.4+roll(night,1+i)*.0018);
    }
    /** How far the star that falls now has come, 0 to 1, or -1. */
    float star(GameEngine game){
        if(game.hour>4&&game.hour<20.5f||!clear(game))return -1;
        double now=now(game);
        int night=night(game);
        for(int i=0;i<3;i++){float t=(float)((now-star(night,i))/FLIGHT);if(t>=0&&t<1)return t;}
        return -1;
    }
    /** To which side it falls and how far off, -1 to 1: the same for all of its way. */
    float side(GameEngine game){int side=roll(night(game),7+(int)((now(game)-night(game)*24.0-20.5)/2.4));return (side%2==0?1:-1)*(.35f+.65f*side/1000);}
    /** Once a night: whether he can say now that he saw it. */
    boolean spoken(GameEngine game){
        double since=now(game)-fell;
        if(since<0||since>TALKED_OF)return false;
        fell=NEVER;
        return true;
    }
    /** For the 3D view (art/island/sky-signs.js), only while there is something to see. */
    void write(StringBuilder json,GameEngine game){
        if(game.indoors())return;
        float bow=rainbow(game);
        if(bow>.004f)json.append(",\"rainbow\":").append(Math.round(bow*200)/200f);
        float star=star(game);
        if(star>=0)json.append(",\"star\":[").append(star).append(',').append(side(game)).append(']');
    }
}
