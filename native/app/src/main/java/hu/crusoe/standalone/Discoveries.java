package hu.crusoe.standalone;

import java.io.IOException;
import java.util.Arrays;

/**
 * Things to find on the main island: four caves, six stashes marked with piled
 * stones, and the six pieces of a map that leads to a buried chest. What was
 * found lives in ExpansionState; nothing here blocks a path or an old goal.
 */
final class Discoveries {
    static final int CAVES=4, STASHES=6, PIECES=6, DEPTH=3;
    /** A cave has something new again after this many days. */
    static final int REFILL_DAYS=4;
    static final int DARK_SEEN=1, DUG=2;
    /** storyAction() of GameEngine. */
    static final int CAVE_ACTION=20, STASH_ACTION=21, DIG_ACTION=22;
    static final int NOTHING=0, CAVE=1, STASH=2, CROSS=3;

    private static final int NAIL=13, CLAY=20, MUSHROOM=30, MOSS=39, SAILCLOTH=12, ROPE=91, PIRATE_COAT=100,
        CLOTH=118, HERB=120, RESIN=121, COIR=122, CHARCOAL=123, TEA=125, PRESERVES=128;
    /** The mouths lie in walls of rock, open to the south. */
    private static final int[] CAVE_TILES={at(27,127),at(30,73),at(120,53),at(160,45)};
    private static final int[] STASH_TILES={at(57,165),at(95,115),at(53,117),at(81,90),at(168,81),at(68,26)};
    static final int CROSS_TILE=at(144,46);
    /** For every cave and chamber: item, amount, item, amount. The last chamber also holds a piece of the map. */
    private static final int[][][] CAVE_FINDS={
        {{CLAY,2},{MUSHROOM,2,MOSS,1},{NAIL,2}},
        {{MOSS,3},{RESIN,2},{NAIL,3}},
        {{CHARCOAL,2},{ROPE,2},{NAIL,3}},
        {{CLAY,3},{RESIN,2,NAIL,2},{SAILCLOTH,1}}};
    private static final int[][] STASH_FINDS={{NAIL,2,ROPE,1},{TEA,1},{COIR,2,NAIL,1},{CLOTH,2},{NAIL,3},{HERB,2,PRESERVES,2}};
    /** The stashes that hold a piece of the map as well. */
    private static final int STASH_PIECES=1<<1|1<<4;
    private static final int[] TREASURE={PIRATE_COAT,1,NAIL,8,ROPE,3,SAILCLOTH,2};
    private static final int[][] WASHED_IN={{CLAY,2},{MUSHROOM,2},{MOSS,2},{CHARCOAL,1},{RESIN,1}};

    private static final float SIGHT=6, REACH=1.8f, EFFORT=4, DIGGING=12;

    /** What one search brought: `items` in pairs, and whether a piece of the map was among it. */
    record Find(int kind,int depth,String title,String text,int[] items,boolean piece) {
        boolean anything(){return items.length>0||piece;}
    }

    private static final byte[] KINDS=new byte[180*180];
    static {
        for(int tile:CAVE_TILES)KINDS[tile]=CAVE;
        for(int tile:STASH_TILES)KINDS[tile]=STASH;
        KINDS[CROSS_TILE]=CROSS;
    }
    private static int at(int x,int y){return y*180+x;}

    private final GameEngine game;
    private float wait;
    private String news;
    /** The cave he has walked into, in the 3D view. */
    final CaveRoom cave;
    Discoveries(GameEngine game){this.game=game;cave=new CaveRoom(game);}
    private ExpansionState state(){return game.expansion;}

    // What there is, for the pictures.

    /** What stands on a tile of the main island. The cross is only there for the one who has the whole map. */
    int kindAt(int tile){
        if(!game.inIsland()||tile<0||tile>=KINDS.length)return NOTHING;
        int kind=KINDS[tile];
        return kind==CROSS&&!mapComplete()?NOTHING:kind;
    }
    /** An emptied stash or a dug-out chest. */
    boolean emptied(int tile){
        int stash=index(STASH_TILES,tile);
        return stash>=0?stashDone(stash):tile==CROSS_TILE&&dug();
    }
    /** Nothing more to find there, for the mark on the map. */
    boolean done(int tile){
        int cave=index(CAVE_TILES,tile);
        return cave>=0?caveDepth(cave)==DEPTH:emptied(tile);
    }
    /** What the 3D view shows: [[kind, tile, emptied],...] on the main island, [] elsewhere. */
    String places(){
        StringBuilder out=new StringBuilder("[");
        if(game.inIsland())for(int i=0;i<=CAVES+STASHES;i++){
            int tile=i<CAVES+STASHES?siteTile(i):CROSS_TILE,kind=kindAt(tile);
            if(kind!=NOTHING)out.append(i>0?",[":"[").append(kind).append(',').append(tile).append(emptied(tile)?",1]":",0]");
        }
        return out.append(']').toString();
    }
    /** Every place that has a mark on the map: seen, told by a bottle, or read from the pieces. */
    int[] marked(){
        int[] tiles=new int[CAVES+STASHES+1];
        int n=0;
        for(int i=0;i<CAVES+STASHES;i++)if((state().placesKnown>>i&1)!=0)tiles[n++]=siteTile(i);
        if(mapComplete())tiles[n++]=CROSS_TILE;
        return Arrays.copyOf(tiles,n);
    }
    /** Where a tap on a mark of the big map sends him, or -1: x and y in tiles, `scale` is the size of one on the map. */
    int markNear(float x,float y,float scale){
        int best=-1;double closest=18/scale;
        for(int tile:marked()){
            double distance=Math.hypot(tile%180+.5-x,tile/180+.5-y);
            if(distance<closest){closest=distance;best=doorstep(tile);}
        }
        return best;
    }
    static String name(int kind){return kind==CAVE?"Barlang":kind==STASH?"Rejtekhely":"Kincs";}
    private static int siteTile(int site){return site<CAVES?CAVE_TILES[site]:STASH_TILES[site-CAVES];}
    /** Where he can stand: before the mouth of a cave, on the spot otherwise. */
    static int doorstep(int tile){return KINDS[tile]==CAVE?tile+180:tile;}

    // Progress.

    int caveDepth(int cave){return state().caves>>cave*2&3;}
    private boolean stashDone(int stash){return (state().stashes>>stash&1)!=0;}
    int cavesDone(){int n=0;for(int i=0;i<CAVES;i++)if(caveDepth(i)==DEPTH)n++;return n;}
    int stashesDone(){return Integer.bitCount(state().stashes);}
    /** The pieces he has, one bit each: four from the caves, two from the stashes. */
    int pieces(){
        int mask=0;
        for(int i=0;i<CAVES;i++)if(caveDepth(i)==DEPTH)mask|=1<<i;
        if(stashDone(1))mask|=1<<4;
        if(stashDone(4))mask|=1<<5;
        return mask;
    }
    int pieceCount(){return Integer.bitCount(pieces());}
    boolean mapComplete(){return pieceCount()==PIECES;}
    boolean dug(){return (state().findFlags&DUG)!=0;}
    /** Once he has stood before the dark he may light a torch by day too. */
    boolean wantsTorch(){return (state().findFlags&DARK_SEEN)!=0&&cavesDone()<CAVES;}

    /** A direction for the next step: "északkeletre, kb. 40 lépésre", or "" when nothing is left. */
    String nextHint(){
        int target=-1;double closest=Double.MAX_VALUE;
        if(mapComplete())target=dug()?-1:CROSS_TILE;
        else for(int i=0;i<CAVES+STASHES;i++){
            boolean open=i<CAVES?caveDepth(i)<DEPTH:!stashDone(i-CAVES);
            if(open&&away(siteTile(i))<closest){closest=away(siteTile(i));target=siteTile(i);}
        }
        return target<0||!game.inIsland()?"":way(target);
    }
    /** The way from him to a tile, in the chosen language. */
    String way(int target){
        return direction(target)
            +(Texts.english?", about ":", kb. ")+Math.max(5,Math.round(away(target)/5)*5)+(Texts.english?" steps away":" lépésre");
    }
    String direction(int target){
        String[] ways={"keletre","délkeletre","délre","délnyugatra","nyugatra","északnyugatra","északra","északkeletre"};
        double angle=Math.atan2(target/180+.5-game.y,target%180+.5-game.x);
        return Texts.t(ways[Math.floorMod(Math.round((float)(angle/(Math.PI/4))),8)]);
    }
    private double away(int tile){return Math.hypot(tile%180+.5-game.x,tile/180+.5-game.y);}

    // What happens.

    /** He notices a place when he comes near it. */
    void update(float dt){
        wait-=dt;
        if(wait>0||!game.inIsland()||game.isDead())return;
        wait=.5f;
        for(int i=0;i<CAVES+STASHES;i++){
            if((state().placesKnown>>i&1)!=0||away(siteTile(i))>SIGHT)continue;
            state().placesKnown|=1<<i;
            news=i<CAVES?"Sötét nyílás a sziklafalban: egy barlang! Bejelöltem a térképen."
                :"Egymásra rakott kövek: valaki elrejtett itt valamit. Bejelöltem a térképen.";
        }
        // He tells it once the notice before has been read.
        if(news!=null&&game.exposure.quiet()){game.say(news);news=null;}
    }
    /** Bottle post: a drawing that marks one more place, or false when he knows them all. */
    boolean tell(){
        int target=-1;double closest=Double.MAX_VALUE;
        for(int i=0;i<CAVES+STASHES;i++)
            if((state().placesKnown>>i&1)==0&&away(siteTile(i))<closest){closest=away(siteTile(i));target=i;}
        if(target<0)return false;
        state().placesKnown|=1<<target;
        return true;
    }

    /** The action offered where he stands, 0 for none. */
    int action(){
        if(!game.inIsland())return 0;
        int cave=nearCave();
        if(cave>=0&&(caveDepth(cave)<DEPTH||refilled(cave)))return CAVE_ACTION;
        for(int i=0;i<STASHES;i++)if(!stashDone(i)&&game.near(STASH_TILES[i],REACH))return STASH_ACTION;
        return mapComplete()&&!dug()&&game.near(CROSS_TILE,REACH)?DIG_ACTION:0;
    }
    static int caveTile(int cave){return CAVE_TILES[cave];}
    int nearCave(){
        for(int i=0;i<CAVES;i++)if(game.near(CAVE_TILES[i],REACH))return i;
        return -1;
    }
    boolean refilled(int cave){return caveDepth(cave)==DEPTH&&game.day-state().caveDays[cave]>=REFILL_DAYS;}
    boolean hasLight(){
        return state().torch>0||game.inventory[ExpansionCatalog.LANTERN]>0
            ||game.inventory[ExpansionCatalog.NAV_KIT]>0||game.inventory[ExpansionCatalog.EXPEDITION_PACK]>0;
    }

    /** One chamber further into the cave, one stash, or the chest itself. */
    Find search(GameEngine.SaveCommit save)throws IOException {
        return switch(action()){
            case CAVE_ACTION->enterCave(save);
            case STASH_ACTION->openStash(save);
            case DIG_ACTION->dig(save);
            default->nothing(NOTHING,0,"Itt nincs mit keresni.");
        };
    }
    private static Find nothing(int kind,int depth,String text){return new Find(kind,depth,name(kind==NOTHING?STASH:kind),text,new int[0],false);}

    private Find enterCave(GameEngine.SaveCommit save)throws IOException {
        int cave=nearCave(),depth=caveDepth(cave);
        if(!hasLight()){
            if((state().findFlags&DARK_SEEN)==0){
                ExpansionState.Snapshot before=state().snapshot();
                state().findFlags|=DARK_SEEN;
                try{save.commit();}catch(IOException e){state().restore(before);throw e;}
            }
            return nothing(CAVE,depth,"Koromsötét van odabent. Lámpás vagy égő fáklya kell. Fáklyát tábortűznél gyújthatsz egy ágból és egy száraz fűből.");
        }
        if(game.energy<EFFORT*2)return nothing(CAVE,depth,"Túl fáradt vagy hozzá. Előbb pihenj egyet.");
        if(depth==DEPTH){
            int[] items=WASHED_IN[Math.floorMod(game.day+cave*3,WASHED_IN.length)];
            return take(new Find(CAVE,DEPTH,"Barlang","A víz új dolgokat mosott be a járatokba.",items,false),EFFORT,
                ()->state().caveDays[cave]=game.day,save);
        }
        String text=switch(depth){
            case 0->"A bejárat mögött kiszélesedik a járat. A falnál hasznos dolgokat találsz.";
            case 1->"Mélyebben csepeg a víz, denevérek rebbennek fel a fényre.";
            default->"A legbelső teremben egy viaszos vászonba csavart rajz hever: egy térkép darabja!";
        };
        return take(new Find(CAVE,depth+1,"Barlang",text,CAVE_FINDS[cave][depth],depth+1==DEPTH),EFFORT,()->{
            state().caves+=1<<cave*2;
            if(depth+1==DEPTH)state().caveDays[cave]=game.day;
        },save);
    }
    private Find openStash(GameEngine.SaveCommit save)throws IOException {
        int found=0;
        for(int i=0;i<STASHES;i++)if(!stashDone(i)&&game.near(STASH_TILES[i],REACH))found=i;
        int stash=found;
        boolean piece=(STASH_PIECES>>stash&1)!=0;
        return take(new Find(STASH,0,"Rejtekhely",piece
            ?"A kövek alatt egy olajos bőrtok lapul. Egy térkép darabja van benne!"
            :"A kövek alatt egy hajótörött holmija lapul. Neki már nem kell.",STASH_FINDS[stash],piece),2,
            ()->state().stashes|=1<<stash,save);
    }
    private Find dig(GameEngine.SaveCommit save)throws IOException {
        if(game.energy<DIGGING+5)return nothing(CROSS,0,"Túl fáradt vagy az ásáshoz. Előbb pihenj egyet.");
        return take(new Find(CROSS,0,"A kapitány kincse",
            "A homok alatt vasalt láda koppan. A kapitány kabátja és egy egész hajóra való felszerelés van benne!",TREASURE,false),DIGGING,
            ()->state().findFlags|=DUG,save);
    }

    /** Puts the find into the bag and saves, all or nothing. */
    private Find take(Find find,float effort,Runnable progress,GameEngine.SaveCommit save)throws IOException {
        int[] items=find.items();
        for(int i=0;i<items.length;i+=2)if(game.inventory[items[i]]+items[i+1]>GameEngine.MAX_ITEM_AMOUNT)
            return nothing(find.kind(),find.depth(),"Ebből már nem fér több a tarisznyádba: "+game.data.items[items[i]].name);
        boolean whole=mapComplete();
        int[] bag=game.inventory.clone();
        float energy=game.energy;
        game.savingStory(()->{
            progress.run();
            game.energy=Math.max(1,game.energy-effort);
            for(int i=0;i<items.length;i+=2)for(int n=0;n<items[i+1];n++){
                game.inventory[items[i]]++;
                game.recordQuestEvent(QuestManager.EV_PICKUP,items[i]);
            }
        },()->{System.arraycopy(bag,0,game.inventory,0,bag.length);game.energy=energy;},save);
        game.quests.hear(find.piece()||find.kind()==CROSS?QuestManager.EV_STORY:QuestManager.EV_PICKUP,items.length>0?items[0]:0);
        // In a cave he reaches into the dark, elsewhere to the ground at his feet.
        if(items.length>0)game.deed.begin(Deed.GET,items[0],-1,0);
        game.say(find.kind()==CROSS?"Megtaláltad a kapitány kincsét!"
            :find.piece()?!whole&&mapComplete()?"Összeállt a kincsestérkép! A kereszt a térképen mutatja, hol áss.":"Térképdarab: "+pieceCount()+"/"+PIECES
            :list(items));
        return find;
    }
    /** "+2 Agyag · +1 Moha" */
    String list(int[] items){
        StringBuilder out=new StringBuilder();
        for(int i=0;i<items.length;i+=2)out.append(i>0?" · ":"").append('+').append(items[i+1]).append(' ').append(game.data.items[items[i]].name);
        return out.toString();
    }
    private static int index(int[] tiles,int tile){for(int i=0;i<tiles.length;i++)if(tiles[i]==tile)return i;return -1;}
}
