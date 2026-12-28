package hu.crusoe.standalone;

/**
 * Standing about, he shows now and then what ails him: he pants with his hands on his knees,
 * rubs his arms in the cold, shakes the water off. Only for the eyes: nothing in the game changes.
 */
final class Reactions {
    /** So long he has to stand before the first one, and so long it is between two. */
    static final float STILL=2.5f, BETWEEN=9;
    /** With less strength left than this he is out of breath. */
    static final float SPENT=12;
    private float still, rest;

    static int ails(GameEngine e){
        if(e.energy<SPENT)return Deed.PANT;
        if(e.exposure.cold())return Deed.SHIVER;
        return e.exposure.soaked()&&!e.exposure.sheltered()?Deed.SHAKE:Deed.NONE;
    }
    /** Every step of the game. */
    void tick(GameEngine e,float dt){
        rest=Math.max(0,rest-dt);
        // A roof, a boat, a beast or his own work: he has other things to do.
        if(e.walking||e.afloat()||e.isDead()||e.indoors()||e.deed.kind!=Deed.NONE||e.combat.threat(3.2f)>=0){still=0;return;}
        still+=dt;
        if(still<STILL||rest>0)return;
        int kind=ails(e);
        if(kind==Deed.NONE)return;
        e.deed.begin(kind,-1,-1,0);
        rest=BETWEEN;
    }
}
