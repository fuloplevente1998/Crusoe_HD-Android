package hu.crusoe.standalone;

import java.io.IOException;

/**
 * What a storm throws up on the shore. When it has blown over, something lies on the sand a few
 * steps away, and stays there until he takes it. Saved in two fields of ExpansionState.sea.
 */
final class Washed {
    /** Where it lies (tile + 1, or 0), and what it is; STORM on top while one is blowing. */
    static final int AT=30, KIND=31;
    static final int STORM=128;
    /** storyAction() of GameEngine. */
    static final int TAKE=44;
    private static final float REACH=1.6f;
    /** Item and how many of it, in pairs. */
    static final int[][] LOOT={{37,3,91,1},{12,1,13,4},{11,2,38,3},{67,2,73,1},{124,2}};
    static final String[] TAKEN={
        "Deszkák és egy kötél egy hajóról. Jól jönnek még.",
        "Vitorlavászon és szögek sodródtak partra.",
        "Farönkök és bambusz, a vihar törte és hozta.",
        "A hínárban kagylók és egy tengeri csillag maradt.",
        "Egy szétázott zsákban még ehető a szárított hal."};

    private final GameEngine game;
    private final Homestead home;
    private String news;
    Washed(GameEngine game,Homestead home){this.game=game;this.home=home;}

    private int[] state(){return game.expansion.sea;}
    int tile(){return state()[AT]-1;}
    int kind(){return state()[KIND]&~STORM;}
    static boolean valid(int[] f){return f[AT]<=180*180&&(f[KIND]&~STORM)<LOOT.length;}
    boolean covers(int tile){return tile>=0&&tile==tile();}
    void places(StringBuilder out){if(tile()>=0)Homestead.add(out,14,tile(),kind(),0);}
    String news(){String told=news;news=null;return told;}

    /** Twice a second. */
    void update(){
        if(game.weather()==WeatherSystem.STORM){state()[KIND]|=STORM;return;}
        if((state()[KIND]&STORM)==0||!game.inIsland()||game.afloat()||game.hour<5)return;
        state()[KIND]&=~STORM;
        // What lies there already has not been taken: the sea brings nothing on top of it.
        if(tile()>=0)return;
        int place=home.sea.shore(9);
        if(place<0)return;
        state()[AT]=place+1;
        game.islands.washedUp();
        state()[KIND]=(game.day+place%180)%LOOT.length;
        news=Texts.t("A vihar partra sodort valamit")+": "+game.finds.way(place)+".";
    }

    int action(){return game.inIsland()&&tile()>=0&&game.near(tile(),REACH)?TAKE:0;}
    String take(GameEngine.SaveCommit save)throws IOException {
        if(action()!=TAKE)return home.tell("Nincs itt semmi, amit felvehetnél.");
        int kind=kind();
        return home.doing(TAKEN[kind],()->{
            for(int i=0;i<LOOT[kind].length;i+=2)game.inventory[LOOT[kind][i]]+=LOOT[kind][i+1];
            game.islands.collected(kind);
            state()[AT]=0;state()[KIND]&=STORM;
        },save);
    }
}
