package hu.crusoe.standalone;

/**
 * The short rest: wherever he is, he sits down for a quarter of a minute and gets a little back. A step, a beast
 * or other work of his hands ends it and then he gets nothing. The sitting itself is never saved.
 */
final class SitRest {
    static final float SECONDS=15, GAIN=10;
    /** With more than this on both bars there is nothing to rest for. */
    static final float FRESH=95;
    private final GameEngine game;
    private float left;
    private int work;

    SitRest(GameEngine game){this.game=game;}

    private boolean can(){
        return !game.walking&&!game.afloat()&&!game.indoors()&&!game.isDead()&&game.harvest==null
            &&!game.combat.drawing&&game.combat.threat(3.2f)<0;
    }
    /** Whether the button for it is worth showing beside the others. */
    boolean offered(){return !sitting()&&can()&&(game.energy<FRESH||game.health<FRESH);}
    boolean sitting(){return left>0;}
    int seconds(){return (int)Math.ceil(left);}

    boolean start(){
        if(!can())return false;
        game.stop();
        game.deed.begin(Deed.SIT,-1,-1,0);
        work=game.deed.count;
        left=SECONDS;
        return true;
    }
    /** Every step of the game. True in the step in which the rest is done. */
    boolean tick(float dt){
        if(left<=0)return false;
        if(!can()||game.deed.count!=work){cancel();return false;}
        left-=dt;
        if(left>0)return false;
        left=0;
        return true;
    }
    /** What the rest gives back. */
    void recover(){
        game.health=GameEngine.clamp(game.health+GAIN);
        game.energy=GameEngine.clamp(game.energy+GAIN);
    }
    void cancel(){
        left=0;
        if(game.deed.count==work&&game.deed.kind==Deed.SIT)game.deed.undo();
    }
}
