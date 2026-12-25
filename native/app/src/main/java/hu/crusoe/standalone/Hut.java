package hu.crusoe.standalone;

import java.io.IOException;

/** What he furnishes his hut with. It belongs to him: a hut taken down and put up again has all of it. */
final class Hut {
    /** The field of ExpansionState.sea. */
    static final int THINGS=13;
    /** storyAction() of GameEngine. */
    static final int ENTER=43;
    static final String[] NAMES={"Ágy levelekből","Asztal","Polc","Lámpás az ajtónál","Trófeák a falon","Gyékényszőnyeg"};
    static final int[][] COSTS={{8,4,7,6},{37,2,36,2},{37,2,13,2},{38,1,Homestead.ROPE,1,121,1},{36,2,8,2,Homestead.ROPE,1},{7,6,6,3}};
    static final int COUNT=6, ALL=(1<<COUNT)-1;
    /** Each thing takes so much off the weariness of walking. */
    static final float EASE=.03f;

    private final GameEngine game;
    private final Homestead home;
    /** Where it stands on the main island, or -1. */
    private int tile=-1;
    Hut(GameEngine game,Homestead home){this.game=game;this.home=home;}

    static boolean valid(int[] f){return f[THINGS]<=ALL;}
    int things(){return game.expansion.sea[THINGS];}
    boolean has(int thing){return (things()>>thing&1)!=0;}
    int count(){return Integer.bitCount(things());}
    int tile(){return tile;}
    /** Twice a second, from Homestead. */
    void update(){
        if(game.inIsland()&&(tile<0||game.objects[tile]!=Exposure.HUT+1))tile=game.findObject(Exposure.HUT);
    }
    /** Share of the weariness that is left. */
    float ease(){return tile<0?1:1-EASE*count();}
    void places(StringBuilder out){if(tile>=0&&things()>0)Homestead.add(out,13,tile,things(),0);}
    int action(){return tile>=0&&game.objects[tile]==Exposure.HUT+1&&game.near(tile,1.9f)?ENTER:0;}

    String furnish(int thing,GameEngine.SaveCommit save)throws IOException {
        if(action()!=ENTER)return home.tell("Menj a kunyhódhoz a berendezéshez.");
        if(thing<0||thing>=COUNT||has(thing))return home.tell("Ez már a helyén van.");
        if(!home.friday.has(COSTS[thing]))return home.tell("Hiányzik hozzá alapanyag.");
        int place=home.room.freePlace(thing);
        if(place<0)return home.tell("Nincs neki hely. Előbb rakj arrébb valamit.");
        int[] state=game.expansion.sea;
        return home.doing(count()==COUNT-1?"Kész az otthonod! Minden a helyén van.":"Otthonosabb lett a kunyhó, és lassabban fáradsz. Bármikor arrébb rakhatod.",()->{
            home.friday.pay(COSTS[thing]);state[THINGS]|=1<<thing;state[HutRoom.PLACES+thing]=place+1;
        },save);
    }
}
