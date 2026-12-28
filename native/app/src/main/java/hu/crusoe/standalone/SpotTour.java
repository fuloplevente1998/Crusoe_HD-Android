package hu.crusoe.standalone;

/**
 * Test apps only: one button takes Crusoe to the places worth measuring, walks him a few tiles and
 * back at each while the camera goes once around him, and ends with the graphics trial in the densest one. It all happens in a
 * visit engine, which is never saved.
 */
final class SpotTour {
    /** Seconds a new place has to show itself, to settle, and to be measured. */
    private static final double LOAD=1.5,GIVE_UP=60,SETTLE=4,MEASURE=16;
    /** Tiles he walks before he turns back, and how hard the stick is held: a walk, not a run. */
    private static final int REACH=10;
    private static final float PACE=.7f;

    /** A place of the tour. A tile below zero is where a visit starts there. */
    private record Spot(GameEngine.Area area,int tile){}
    private static final Spot[] SPOTS={
        new Spot(GameEngine.Area.COVE,-1),
        new Spot(GameEngine.Area.REEF,-1),
        new Spot(GameEngine.Area.FOG,FogIsland.LIGHTHOUSE_TILE),
        new Spot(GameEngine.Area.ISLAND,147*180+7),
        new Spot(GameEngine.Area.ISLAND,30*180+138),
        new Spot(GameEngine.Area.ISLAND,84*180+133),
        // Last, the densest growth: the graphics trial runs here.
        new Spot(GameEngine.Area.ISLAND,TestWalk.FROM),
    };

    private enum Step{LOAD,SETTLE,MEASURE}
    private final GameActivity a;
    private final StringBuilder table=new StringBuilder();
    private int place=-1;
    private Step step;
    private long from,turned;
    private GameEngine engine;
    private int[] way;
    private int at,onward;
    private long stepFrom;
    SpotTour(GameActivity activity){a=activity;}

    boolean on(){return place>=0;}
    String button(){return TextsIsland.tourButton(on());}

    void toggle(){
        if(on()){stop(TextsIsland.tourStopped());return;}
        GameView view=a.gameView;
        if(!a.measures()||a.perfReport.busy())return;
        if(!view.islandOpen()||!view.island.loaded()){a.engine.say(TextsIsland.tourNeeds3d());return;}
        table.setLength(0);
        a.perfReport.tourStart();
        go(0);
        if(on())a.engine.say(TextsIsland.tourBegins());
        view.postOnAnimation(this::frame);
    }

    private void go(int next){
        place=next;
        Spot spot=SPOTS[next];
        // The first place of an island opens it; further places on it are a jump.
        if(!a.engine.visit||a.engine.area!=spot.area())a.visit.go(spot.area());
        engine=a.engine;
        if(!engine.visit){stop(TextsIsland.tourStopped());return;}
        if(spot.tile()>=0){
            int tile=engine.dryNear(spot.tile());
            engine.x=tile%180+.5f;engine.y=tile/180+.5f;
        }
        engine.hour=12;engine.expansion.weatherOverride=WeatherSystem.SUNNY;engine.stop();
        a.gameView.centerCamera();a.gameView.resetInput();
        way=TestWalk.way(engine,(int)engine.y*180+(int)engine.x,REACH,REACH,2);
        at=0;onward=1;
        step=Step.LOAD;from=System.nanoTime();
    }

    private void frame(){
        if(!on())return;
        GameView view=a.gameView;
        if(a.isFinishing()||a.engine!=engine||!view.islandOpen()||view.screen!=GameView.WORLD&&!a.paused){
            stop(TextsIsland.tourStopped());return;
        }
        long now=System.nanoTime();
        double seconds=(now-from)/1e9;
        if(a.paused){from=now;}                    // An open panel holds the picture up.
        else switch(step){
            case LOAD->{
                if(seconds>LOAD&&view.island.shows()&&view.island.stands(engine)&&!view.curtain.up()){step=Step.SETTLE;from=now;}
                else if(seconds>GIVE_UP){line(TextsIsland.tourNotLoaded());next();}
            }
            case SETTLE->{
                if(seconds>SETTLE){step=Step.MEASURE;from=turned=stepFrom=now;a.perfReport.leg(TextsIsland.tourPlace(place));}
            }
            case MEASURE->{
                view.island.camera.turn((float)(2*Math.PI*Math.min(.1,(now-turned)/1e9)/MEASURE));
                turned=now;view.invalidate();
                if(seconds>MEASURE){line(a.perfReport.legResult());next();}
            }
        }
        if(on())view.postOnAnimation(this::frame);
    }

    /** Where the stick would point now; null while he stands. */
    float[] steer(){
        if(!on()||step!=Step.MEASURE||way==null||a.engine!=engine)return null;
        float dx=way[at]%180+.5f-engine.x,dy=way[at]/180+.5f-engine.y,far=(float)Math.hypot(dx,dy);
        long now=System.nanoTime();
        // The next tile when he is there, or when something has held him up for too long.
        if(far<.3f||now-stepFrom>1_500_000_000L){
            if(at+onward<0||at+onward>=way.length)onward=-onward;
            at+=onward;stepFrom=now;
        }
        return far<.01f?null:new float[]{dx/far*PACE,dy/far*PACE};
    }

    private void line(String result){table.append('\n').append(TextsIsland.tourPlace(place)).append(": ").append(result);}

    private void next(){
        if(place+1<SPOTS.length){go(place+1);return;}
        place=-1;
        a.perfReport.tourTrial(TextsIsland.tourTitle()+table);
    }

    private void stop(String why){
        place=-1;
        a.perfReport.tourStop();
        a.engine.say(why);
    }
}
