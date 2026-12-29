package hu.crusoe.standalone;

import java.io.IOException;

/**
 * What he furnishes his hut with, and in a smaller way his tent. It belongs to him:
 * a hut or a tent taken down and put up again has all of it.
 */
final class Hut {
    /** The field of ExpansionState.sea. */
    static final int THINGS=13;
    /** storyAction() of GameEngine. */
    static final int ENTER=43;
    static final String[] NAMES={"Ágy levelekből","Asztal","Polc","Lámpás","Trófeák a falon","Gyékényszőnyeg"};
    static final int CARPET=60;
    static final int[][] COSTS={{8,4,7,6},{37,2,36,2},{37,2,13,2},{38,1,Homestead.ROPE,1,121,1},{36,2,8,2,Homestead.ROPE,1},{7,6,6,3}};
    static final int COUNT=6, ALL=(1<<COUNT)-1;
    /** With the things in the same field: the lantern in there has been put out. An older save has it burning. */
    static final int LAMP_OUT=64;
    /** And the shutters of the hut are closed. */
    static final int SHUTTERS=128;
    /** The tent has a sleeping bag in place of the bed, a wicker chest for the shelf, and a lantern. */
    static final int TENT_THINGS=20, TENT_ALL=1<<HutRoom.BED|1<<HutRoom.SHELF|1<<HutRoom.LAMP;
    private static final String[] TENT_NAMES={"Hálózsák","","Fonott láda","Lámpás","",""};
    private static final int[][] TENT_COSTS={{7,4,6,2},{},{8,4,6,2},{38,1,Homestead.ROPE,1,121,1},{},{}};
    /** Each thing takes so much off the weariness of walking. */
    static final float EASE=.03f;

    private final GameEngine game;
    private final Homestead home;
    final boolean tent;
    /** Where it stands on the main island, or -1: the one beside him if there are more. */
    private int tile=-1;
    Hut(GameEngine game,Homestead home,boolean tent){this.game=game;this.home=home;this.tent=tent;}

    static boolean valid(int[] f){return (f[THINGS]&~(ALL|LAMP_OUT|SHUTTERS))==0&&(f[TENT_THINGS]&~(TENT_ALL|LAMP_OUT))==0;}
    private int field(){return tent?TENT_THINGS:THINGS;}
    private int item(){return tent?GameEngine.TENT_ITEM:Exposure.HUT;}
    int things(){return game.expansion.sea[field()]&ALL;}
    private boolean marked(int bit){return (game.expansion.sea[field()]&bit)!=0;}
    boolean lampOut(){return marked(LAMP_OUT);}
    /** Kept with the next save, like every step he takes. */
    void turnLamp(){game.expansion.sea[field()]^=LAMP_OUT;}
    boolean closed(){return marked(SHUTTERS);}
    void turnShutters(){if(!tent)game.expansion.sea[THINGS]^=SHUTTERS;}
    /** What else is seen of it from outside: 1 the shutters are closed, 2 the lantern is out. */
    int look(){return (closed()?1:0)|(has(HutRoom.LAMP)&&lampOut()?2:0);}
    boolean has(int thing){return (things()>>thing&1)!=0;}
    /** Whether there is such a thing for it at all. */
    boolean takes(int thing){return thing>=0&&thing<COUNT&&((tent?TENT_ALL:ALL)>>thing&1)!=0;}
    String name(int thing){return tent?TENT_NAMES[thing]:NAMES[thing];}
    int[] cost(int thing){return tent?TENT_COSTS[thing]:COSTS[thing];}
    int count(){return Integer.bitCount(things());}
    int most(){return Integer.bitCount(tent?TENT_ALL:ALL);}
    int tile(){return tile;}
    private boolean stands(int at){return at>=0&&game.objects[at]==item()+1;}
    /** Twice a second, from Homestead. */
    void update(){
        if(!game.inIsland())return;
        if(!home.room.inside()&&!(stands(tile)&&game.near(tile,1.9f)))
            for(int y=-2;y<=2;y++)for(int x=-2;x<=2;x++){
                int xx=(int)game.x+x,yy=(int)game.y+y;
                if(xx>=0&&yy>=0&&xx<180&&yy<180&&stands(yy*180+xx)&&game.near(yy*180+xx,1.9f))tile=yy*180+xx;
            }
        if(!stands(tile))tile=game.findObject(item());
    }
    /** Share of the weariness that is left. */
    float ease(){return tent||tile<0?1:1-EASE*count();}
    void places(StringBuilder out){if(!tent&&tile>=0)Homestead.add(out,13,tile,things(),look());}
    int action(){return game.inIsland()&&stands(tile)&&game.near(tile,1.9f)?ENTER:0;}

    String furnish(int thing,GameEngine.SaveCommit save)throws IOException {
        if(action()!=ENTER)return home.tell(tent?"Menj a sátradhoz a berendezéshez.":"Menj a kunyhódhoz a berendezéshez.");
        if(!takes(thing)||has(thing))return home.tell("Ez már a helyén van.");
        if(!home.friday.has(cost(thing)))return home.tell("Hiányzik hozzá alapanyag.");
        home.room.beside(this);
        int place=home.room.freePlace(thing);
        if(place<0)return home.tell("Nincs neki hely. Előbb rakj arrébb valamit.");
        int[] state=game.expansion.sea;
        return home.doing(tent?thing==HutRoom.BED?"Kész a hálózsák! Itt mostantól rövidebb a hosszú pihenés.":"Otthonosabb lett a sátor. Bármikor arrébb rakhatod."
            :count()==COUNT-1?"Kész az otthonod! Minden a helyén van.":"Otthonosabb lett a kunyhó, és lassabban fáradsz. Bármikor arrébb rakhatod.",()->{
            home.friday.pay(cost(thing));state[field()]|=1<<thing;state[HutRoom.field(tent,thing)]=place+1;
        },save);
    }

    /** A bed or a rug made in the ordinary way is put down in here: it becomes the one of the hut. */
    String bring(int item,GameEngine.SaveCommit save)throws IOException {
        int thing=item==GameEngine.SINGLE_BED_ITEM||item==GameEngine.DOUBLE_BED_ITEM?HutRoom.BED:item==CARPET?HutRoom.RUG:-1;
        boolean bed=thing==HutRoom.BED;
        if(tent||thing<0)return home.tell("Ezt a szabadban rakhatod le. Előbb lépj ki.");
        if(has(thing))return home.tell(bed?"Itt már van ágy. Ezt a szabadban rakhatod le.":"Itt már van szőnyeg. Ezt a szabadban rakhatod le.");
        if(game.inventory[item]<1)return home.tell(bed?"Nincs nálad ágy.":"Nincs nálad szőnyeg.");
        int place=home.room.freePlace(thing);
        if(place<0)return home.tell("Nincs neki hely. Előbb rakj arrébb valamit.");
        int[] state=game.expansion.sea;
        return home.doing(bed?"A helyére került az ágyad! Itt mostantól rövidebb a hosszú pihenés.":"A helyére került a szőnyeged! Otthonosabb lett a kunyhó, és lassabban fáradsz.",()->{
            game.inventory[item]--;state[THINGS]|=1<<thing;state[HutRoom.field(false,thing)]=place+1;
            if(bed)game.expansion.bigBed=item==GameEngine.DOUBLE_BED_ITEM?1:0;
        },save);
    }
}
