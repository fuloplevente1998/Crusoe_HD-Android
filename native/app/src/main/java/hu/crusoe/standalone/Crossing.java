package hu.crusoe.standalone;

/** Over to another island in a dark moment, which stays until the 3D view has that island on the screen. */
final class Crossing {
    /** Seconds until it is dark, and the longest it stays so. */
    private static final float FADE=.3f,PATIENCE=12;
    private final GameView view;
    private Runnable over,after;
    private boolean dark;
    private float shade,waited;
    Crossing(GameView view){this.view=view;}

    /** `over` runs in the dark. What he is told at length afterwards waits until he can see again. */
    void go(Runnable over,Runnable after){
        if(busy())return;
        this.over=over;this.after=after;waited=0;
        view.activity.engine.stop();
        view.invalidate();
    }
    boolean busy(){return over!=null||dark;}
    float shade(){return shade;}
    void tick(float dt){
        if(over!=null){
            shade=Math.min(1,shade+dt/FADE);
            if(shade<1)return;
            Runnable now=over;
            over=null;dark=true;
            now.run();
            return;
        }
        if(dark){
            waited+=dt;
            if(view.island!=null&&!view.island.stands(view.activity.engine)&&waited<PATIENCE)return;
            dark=false;
            if(after!=null)after.run();
            after=null;
            return;
        }
        shade=Math.max(0,shade-dt/FADE);
    }
    /** Another game begins. */
    void drop(){over=after=null;dark=false;shade=0;}
}
