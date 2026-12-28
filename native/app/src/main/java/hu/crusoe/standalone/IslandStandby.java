package hu.crusoe.standalone;

import android.app.ActivityManager;
import android.content.Context;

/**
 * A 3D nézet lapja készenlétben. A kezdőlap alatt betölt, a pályát és a
 * festéseket 2D-s játék közben készíti elő, visszaváltáskor pedig rejtve megmarad,
 * így a 3D gomb azonnal indul. Kevés memóriánál a korábbi, gombnyomásra töltő út él.
 */
final class IslandStandby {
    /** Let the title screen or the 2D view settle first. */
    static final int LOAD_DELAY_MS=700, WARM_DELAY_MS=900;
    private final GameView view;
    private IslandRenderer spare;
    private boolean waiting,given,refused;
    private GameEngine seen;
    private int area=-1;
    private long settledAt;

    IslandStandby(GameView view){this.view=view;}

    private final Runnable load=this::load;
    private void load(){
        waiting=false;
        if(spare!=null||view.islandOpen()||refused||view.activity.isFinishing())return;
        IslandRenderer renderer=new IslandRenderer(view);
        renderer.sleep();
        spare=renderer;
        try{
            renderer.open();
        }catch(RuntimeException unavailable){
            // The button explains what is missing.
            failed();
        }
    }

    /** Load the page a little later, unless this phone is short of memory. */
    void prepare(){
        if(waiting||spare!=null||refused)return;
        ActivityManager memory=(ActivityManager)view.getContext().getSystemService(Context.ACTIVITY_SERVICE);
        if(memory==null||memory.isLowRamDevice()){refused=true;return;}
        waiting=true;
        view.postDelayed(load,LOAD_DELAY_MS);
    }

    /** The page has loaded. On the title screen it gets the saved game, where and as it goes on. */
    void ready(IslandRenderer renderer){
        if(renderer!=spare)return;
        seen=view.activity.upcoming();area=seen.areaId();
        given=spare.warm(seen);
    }

    /** Each frame of the 2D world: build the map he walks on, once it has settled. */
    void tick(GameEngine game,long now){
        if(spare==null){prepare();return;}
        spare.hide();
        if(seen!=game||area!=game.areaId()){
            seen=game;area=game.areaId();
            settledAt=now;
            given=false;
        }
        if(!given&&now-settledAt>=WARM_DELAY_MS)given=spare.warm(game);
    }

    /** The loaded page, or a new one. The caller opens what is not loaded yet. */
    IslandRenderer take(){
        waiting=false;
        view.removeCallbacks(load);
        IslandRenderer taken=spare;
        spare=null;given=false;seen=null;
        if(taken==null)return new IslandRenderer(view);
        taken.wake();
        return taken;
    }

    /** Back to 2D: keep the page, out of sight. */
    boolean park(IslandRenderer used){
        if(refused||spare!=null||!used.loaded())return false;
        used.sleep();
        spare=used;given=false;seen=null;
        return true;
    }

    void failed(){
        drop();
        refused=true;
    }

    void drop(){
        waiting=false;
        view.removeCallbacks(load);
        if(spare!=null)spare.close();
        spare=null;given=false;seen=null;
    }
    boolean loaded(){return spare!=null&&spare.loaded();}
    void rest(){if(spare!=null)spare.rest();}
}
