package hu.crusoe.standalone;

/**
 * A look round one of the small islands, from the test app. It plays in an engine of its own that is never
 * saved; the game left behind stands still in memory and comes back as it was. Nothing runs out on the way:
 * it is for looking, not for surviving.
 */
final class Visit {
    private final GameActivity activity;
    private GameEngine home;
    private boolean fromTitle;
    Visit(GameActivity activity){this.activity=activity;}

    boolean on(){return activity.engine.visit;}

    void go(GameEngine.Area where){
        if(!activity.measures())return;
        if(!on()){
            boolean title=activity.gameView.screen==GameView.TITLE;
            if(!title&&!activity.save()){activity.message(activity.engine.notice);return;}
            home=activity.engine;fromTitle=title;
        }
        GameEngine next=new GameEngine(activity.data);
        next.visit(where);
        show(next,GameView.WORLD);
        next.say("Látogatás: semmi nem mentődik. Vissza: Szünet menü.");
    }

    /** Back to the game that was left. */
    void leave(){
        if(!on()||home==null)return;
        GameEngine back=home;
        home=null;
        if(fromTitle)activity.gameView.closeIsland();
        show(back,fromTitle?GameView.TITLE:GameView.WORLD);
    }

    /** At every step of a visit. */
    void keep(){
        GameEngine e=activity.engine;
        e.health=e.food=e.water=e.energy=100;
    }

    private void show(GameEngine next,int screen){
        activity.panels.dismissAll();
        activity.engine=next;
        activity.gameView.screen=screen;
        if(screen==GameView.WORLD){activity.gameView.centerCamera();activity.gameView.restoreView();}
        activity.gameView.resetInput();
        activity.gameView.invalidate();
    }
}
