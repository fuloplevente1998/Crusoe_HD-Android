package hu.crusoe.standalone;

/**
 * Besides sleeping, the game is saved at every dawn and whenever he leaves it, but not all the time.
 * Death stays what it was: it goes into its own record at once, so leaving the game does not undo it.
 */
final class DaySave {
    static final float DAWN=4;
    private static final float SHOWN=2.2f;
    private final GameActivity activity;
    private GameEngine seen;
    private int dawns;
    private float note;
    DaySave(GameActivity activity){this.activity=activity;}

    private static int dawns(GameEngine game){return game.day-(game.hour<DAWN?1:0);}
    /** Every frame of a running game. */
    void tick(float dt){
        note=Math.max(0,note-dt);
        GameEngine game=activity.engine;
        int now=dawns(game);
        if(game!=seen){seen=game;dawns=now;return;}
        if(now==dawns||game.isDead()||game.harvest!=null)return;
        dawns=now;
        // Waking up saves on its own.
        if(activity.keep())saved();
    }
    void saved(){note=SHOWN;}
    /** 0 to 1: how much of the word "Mentve" is to be seen. */
    float shown(){return Math.min(1,note*2);}
}
