package hu.crusoe.standalone;

import java.io.IOException;
import java.util.Arrays;

/**
 * Life around the camp on the main island: a parrot that can be tamed and then
 * warns him, a pen for goats that give milk, and a garden with three beds.
 * All of it lives in ExpansionState.home; no old rule or recipe depends on it.
 */
final class Homestead {
    /** The fields of ExpansionState.home. The last ones are kept free. */
    static final int TRUST=0, FED_DAY=1, PEN_TILE=2, GOATS=3, MILK_DAY=4, GARDEN_TILE=5, BED=6, MEDALS=9, FLAGS=10, FIELDS=16;
    static final int PERCH_SEEN=1, HARVESTED=2;
    static final int TAME=3, MOST_GOATS=3, BEDS=3, RIPE=3, HARVEST=4, RICH_HARVEST=6;
    /** storyAction() of GameEngine. 35 to 44 belong to Friday, the sea, the canoe, the hut and the washed-up things. */
    static final int FEED=30, CATCH=31, MILK=32, PEN=33, GARDEN=34, CHEESE=45;
    /** What the parrot sits on until it follows him. */
    static final int PERCH_TILE=at(34,118);
    /** The thing a crop is sown from and brings, by its number. */
    static final int[] CROPS={-1,26,27,98,120};
    static final int[] FRUIT={0,24,25,28,27};
    static final int GOAT=4, ROPE=91, RAINWATER=ExpansionCatalog.RAINWATER;
    static final int[] PEN_COST={8,8,36,4,ROPE,2}, GARDEN_COST={36,4,8,4,7,2};
    private static final int WIDE=3, DEEP=2, WET=32;
    private static final float REACH=1.8f, SIGHT=6;
    /** The parrot sees farther than he does. */
    private static final int LOOKOUT=8;

    private final GameEngine game;
    final Achievements medals;
    final Friday friday;
    final SeaLife sea;
    final Canoe canoe;
    final Washed washed;
    final Hut hut;
    /** The tent, where he can be at home too. */
    final Hut tent;
    final HutRoom room;
    final Challenge challenge;
    final SkySigns sky=new SkySigns();
    private float wait, still;
    private String news;
    private int danger=-1, stormTold=-1;
    /** How many times it has screeched, for the sounds. */
    int alarms;
    Homestead(GameEngine game){this.game=game;medals=new Achievements(game);friday=new Friday(game,this);
        sea=new SeaLife(game,this);washed=new Washed(game,this);canoe=new Canoe(game,this);hut=new Hut(game,this,false);tent=new Hut(game,this,true);room=new HutRoom(game,this);challenge=new Challenge(game);}

    private static int at(int x,int y){return y*180+x;}
    int[] state(){return game.expansion.home;}
    private int get(int field){return state()[field];}

    /** Whether a saved block could have been written by this class. */
    static boolean valid(int[] data,int from){
        int[] f=Arrays.copyOfRange(data,from,from+FIELDS);
        for(int value:f)if(value<0)return false;
        if(f[TRUST]>TAME||f[GOATS]>MOST_GOATS||f[PEN_TILE]==0&&f[GOATS]>0)return false;
        if(f[PEN_TILE]>0&&!inside(f[PEN_TILE]-1,WIDE,DEEP)||f[GARDEN_TILE]>0&&!inside(f[GARDEN_TILE]-1,BEDS,1))return false;
        for(int i=0;i<BEDS;i++){
            int bed=f[BED+i],crop=bed&7;
            if(bed>=2*WET||crop>=CROPS.length||(bed>>3&3)>RIPE||crop==0&&(bed>>3&3)>0||f[GARDEN_TILE]==0&&bed>0)return false;
        }
        if(f[MEDALS]>>Achievements.COUNT!=0||f[FLAGS]>3)return false;
        return Friday.valid(f);
    }
    private static boolean inside(int tile,int wide,int deep){
        return tile%180>0&&tile%180+wide<180&&tile/180>0&&tile/180+deep<180;
    }

    // ---- where things are

    int pen(){return get(PEN_TILE)-1;}
    int garden(){return get(GARDEN_TILE)-1;}
    int goats(){return get(GOATS);}
    int trust(){return get(TRUST);}
    boolean tame(){return trust()==TAME;}
    boolean milked(){return get(MILK_DAY)==game.day;}
    /** The cheese state lives in the second-wave block, not with the pen. */
    private int[] nova(){return game.expansion.nova;}
    int cheeseDay(){return nova()[Nova.CHEESE_DAY];}
    boolean cheeseRipening(){return cheeseDay()>0;}
    boolean cheeseRipe(){return cheeseRipening()&&game.day>=cheeseDay()+2;}
    int crop(int bed){return get(BED+bed)&7;}
    int stage(int bed){return get(BED+bed)>>3&3;}
    boolean wet(int bed){return (get(BED+bed)&WET)!=0;}
    private void bed(int bed,int crop,int stage,boolean wet){state()[BED+bed]=crop|stage<<3|(wet?WET:0);}

    /** The fence cannot be walked through; the beds can. */
    boolean blocks(int tile){return get(PEN_TILE)>0&&within(tile,pen(),WIDE,DEEP)||friday.blocks(tile)||canoe.blocks(tile);}
    /** Ground that is taken already. */
    boolean covers(int tile){
        return tile==PERCH_TILE||NovaDeeds.covers(tile)||blocks(tile)||friday.covers(tile)||sea.covers(tile)||washed.covers(tile)||canoe.covers(tile)||get(GARDEN_TILE)>0&&within(tile,garden(),BEDS,1);
    }
    private static boolean within(int tile,int corner,int wide,int deep){
        int x=tile%180-corner%180,y=tile/180-corner/180;
        return x>=0&&x<wide&&y>=0&&y<deep;
    }
    private boolean nearBlock(int corner,int wide,int deep,float reach){
        float x=Math.max(corner%180,Math.min(corner%180+wide,game.x)),y=Math.max(corner/180,Math.min(corner/180+deep,game.y));
        return Math.hypot(x-game.x,y-game.y)<=reach;
    }

    /** For the 3D view: [[kind, tile, a, b],...], see homestead.js. */
    String places(){
        StringBuilder out=new StringBuilder("[");
        if(game.inIsland()){
            if(!tame())add(out,1,PERCH_TILE,trust(),0);
            if(pen()>=0)add(out,2,pen(),goats(),milked()?1:0);
            if(garden()>=0)for(int i=0;i<BEDS;i++)add(out,3,garden()+i,crop(i),stage(i)+(wet(i)?4:0));
            friday.places(out);sea.places(out);washed.places(out);canoe.places(out);hut.places(out);
        }
        return out.append(']').toString();
    }
    static void add(StringBuilder out,int kind,int tile,int a,int b){
        out.append(out.length()>1?",[":"[").append(kind).append(',').append(tile).append(',').append(a).append(',').append(b).append(']');
    }
    void parrot(StringBuilder json){
        if(!tame()||game.isDead())return;
        json.append(",\"parrot\":").append(alarmed()?1:0);
        if(alarmed())json.append(",\"alarm\":").append((float)alarm());
    }
    /** Who is out there with the raft, for the 3D view. */
    void company(StringBuilder json){
        if(!game.afloat())return;
        if(sea.company()!=0)json.append(",\"sea\":").append(sea.company());
        if(canoe.rides())json.append(",\"mate\":1");
    }
    /** Share of the weariness of walking that is left at home and with a friend at the other oar. */
    float ease(){return hut.ease()*(canoe.rides()?.5f:1);}
    boolean alarmed(){return danger>=0;}
    /** The way to the danger, 0 to the east, a quarter turn to the south. */
    double alarm(){return danger<0?0:Math.atan2(game.visibleY(danger)-game.y,game.visibleX(danger)-game.x);}

    // ---- time

    void update(float dt){
        sea.drift(dt);
        wait-=dt;still-=dt;
        if(wait>0||game.isDead())return;
        wait=.5f;
        int told=game.noticeRevision;
        medals.look();friday.update();sea.update();washed.update();hut.update();tent.update();challenge.update();sky.look(game);
        if(game.inIsland()){
            if(Exposure.raining(game.weather()))for(int i=0;i<BEDS;i++)if(garden()>=0)state()[BED+i]|=WET;
            if((get(FLAGS)&PERCH_SEEN)==0&&game.near(PERCH_TILE,SIGHT)){
                state()[FLAGS]|=PERCH_SEEN;
                news="Egy zöld papagáj figyel az ágról. Talán gyümölccsel megszelídíthető.";
            }
        }
        if(tame())watch();
        if(news==null)news=friday.news();
        if(news==null)news=sea.news();
        if(news==null)news=washed.news();
        if(news==null)news=challenge.news();
        if(news==null)news=medals.news();
        // Never over a warning of this very moment.
        if(news!=null&&told==game.noticeRevision&&game.exposure.quiet()){game.say(news);news=null;}
    }
    private void watch(){
        int before=danger;
        danger=-1;
        double closest=LOOKOUT;
        int px=(int)game.x,py=(int)game.y;
        if(!game.afloat()&&(game.inIsland()||game.inFog()))
            for(int y=Math.max(0,py-LOOKOUT);y<=Math.min(game.mapSize()-1,py+LOOKOUT);y++)
                for(int x=Math.max(0,px-LOOKOUT);x<=Math.min(game.mapSize()-1,px+LOOKOUT);x++){
                    int tile=at(x,y),item=game.objectAt(tile);
                    if(item<0||GameEngine.animalThreat(item)==null)continue;
                    double away=Math.hypot(game.visibleX(tile)-game.x,game.visibleY(tile)-game.y);
                    if(away<closest){closest=away;danger=tile;}
                }
        if(danger>=0&&before<0&&still<=0){
            // One warning, not one for every step of the animal.
            still=20;alarms++;
            game.say(game.life.parrot()+" "+Texts.t("rikolt")+": "+Texts.t(game.data.items[game.objectAt(danger)].name)+" "+game.finds.direction(danger)+"!");
        }
        int block=game.day*8+WeatherSystem.blockOf(game.hour);
        if(danger<0&&stormTold!=block&&game.weather()!=WeatherSystem.STORM&&game.forecastWeather()==WeatherSystem.STORM&&game.exposure.quiet()){
            stormTold=block;alarms++;
            game.say(game.life.parrot()+" "+Texts.t("nyugtalan: vihar közeleg."));
        }
    }
    /** Four in the morning: what had water has grown. */
    void dawn(int weather){
        boolean watered=friday.watersTonight();
        friday.dawn();sea.dawn();
        if(garden()<0)return;
        boolean ripe=false;
        for(int i=0;i<BEDS;i++){
            boolean grows=crop(i)>0&&stage(i)<RIPE&&(watered||wet(i)||Exposure.raining(weather));
            bed(i,crop(i),stage(i)+(grows?1:0),false);
            ripe|=grows&&stage(i)==RIPE;
        }
        if(ripe)news="Beérett a termés a veteményesben.";
    }

    // ---- the button where he stands

    int action(){
        int story=friday.action();
        if(story==0)story=sea.action();
        if(story==0)story=canoe.action();
        if(story==0)story=washed.action();
        if(story!=0)return story;
        if(pen()>=0&&goats()<MOST_GOATS&&game.inventory[ROPE]>0&&wildGoat()>=0)return CATCH;
        if(pen()>=0&&nearBlock(pen(),WIDE,DEEP,1.4f)){
            if(cheeseRipe())return CHEESE;
            return goats()>0&&!milked()?MILK:PEN;
        }
        if(garden()>=0&&nearBlock(garden(),BEDS,1,1.2f))return GARDEN;
        return !tame()&&game.near(PERCH_TILE,REACH)?FEED:Math.max(hut.action(),tent.action());
    }
    String label(){
        int action=game.storyAction();
        return switch(action){
            case FEED->"Papagáj etetése";
            case CATCH->"Kecske befogása";
            case MILK->"Fejés";
            case CHEESE->"Sajt kivétele";
            case PEN->"Karám";
            case GARDEN->"Veteményes";
            case SeaLife.WATCH->"Teknős";
            case SeaLife.READ->"Palackposta";
            case Canoe.LOOK->"Törött evező";
            case Canoe.BOAT->"Kenu";
            case Hut.ENTER->"Belépés";
            case Washed.TAKE->"Partra mosott holmi";
            default->friday.label(action);
        };
    }
    private int wildGoat(){
        int px=(int)game.x,py=(int)game.y;
        for(int y=Math.max(0,py-2);y<=Math.min(179,py+2);y++)for(int x=Math.max(0,px-2);x<=Math.min(179,px+2);x++)
            if(game.objectAt(at(x,y))==GOAT&&Math.hypot(game.visibleX(at(x,y))-game.x,game.visibleY(at(x,y))-game.y)<=2)return at(x,y);
        return -1;
    }
    /** Everything or nothing: the bag, the island and the state come back when the save fails. */
    String doing(String told,Runnable change,GameEngine.SaveCommit save)throws IOException {
        int[] bag=game.inventory.clone();
        byte[] world=game.objects.clone();
        float food=game.food,water=game.water,energy=game.energy;
        game.savingStory(change,()->{
            System.arraycopy(bag,0,game.inventory,0,bag.length);System.arraycopy(world,0,game.objects,0,world.length);
            game.food=food;game.water=water;game.energy=energy;
        },save);
        game.say(told);
        return told;
    }
    String tell(String text){game.say(text);return text;}

    String feed(GameEngine.SaveCommit save)throws IOException {
        if(action()!=FEED)return tell("Itt nincs mit etetni.");
        if(get(FED_DAY)==game.day)return tell("A papagáj ma már jóllakott. Holnap hozz neki megint gyümölcsöt.");
        int fruit=-1;
        for(int item:FRUIT)if(fruit<0&&game.inventory[item]>0)fruit=item;
        if(fruit<0)return tell("A papagáj félrebillenti a fejét. Hozz neki gyümölcsöt: mangót, banánt, papaját, bogyót vagy ananászt.");
        int gift=fruit,trust=trust()+1;
        String told=doing(trust==TAME?"Megszelídült! A papagáj ezentúl elkísér, és szól, ha veszély közeleg. Az Eredmények és társak lapon nevet adhatsz neki."
                :trust==1?"A papagáj óvatosan elvette a gyümölcsöt. Bizalom: 1/3":"A papagáj már a kezedből eszik. Bizalom: 2/3",()->{
            game.inventory[gift]--;state()[TRUST]=trust;state()[FED_DAY]=game.day;state()[FLAGS]|=PERCH_SEEN;
        },save);
        alarms++;
        game.quests.hear(QuestManager.EV_STORY,0);
        return told;
    }
    String catchGoat(GameEngine.SaveCommit save)throws IOException {
        int tile=wildGoat();
        if(action()!=CATCH||tile<0)return tell("Nincs vadkecske a közelben.");
        if(game.energy<12)return tell("Túl fáradt vagy hozzá. Előbb pihenj egyet.");
        return doing("Kötélre fogtad a vadkecskét, és a karámba vezetted. A karámnál nevet adhatsz neki.",()->{
            game.objects[tile]=0;game.inventory[ROPE]--;game.life.forget(goats()+1);state()[GOATS]++;game.energy-=6;
            if(game.selected==tile)game.selected=-1;
        },save);
    }
    String milk(GameEngine.SaveCommit save)throws IOException {
        if(action()!=MILK)return tell("Ma már megfejted a kecskéket. Holnap reggel lesz új tej.");
        int goats=goats();
        String from=game.life.goats();
        String told=doing(from.isEmpty()?"Friss kecsketejet ittál.":Texts.t("Friss kecsketejet ittál.")+" ("+from+")",()->{
            state()[MILK_DAY]=game.day;
            game.food=Math.min(100,game.food+8*goats);game.water=Math.min(100,game.water+14*goats);
        },save);
        game.quests.hear(QuestManager.EV_PICKUP,0);
        return told;
    }
    /** The day's milk, set aside instead of drunk: one cheese for every goat, ripe in two days. */
    String setCheese(GameEngine.SaveCommit save)throws IOException {
        if(cheeseRipening())return tell("Már érlelődik egy sajt a karámnál. Előbb vedd ki azt.");
        if(goats()<=0)return tell("Nincs kecskéd, nincs miből sajtot készíteni.");
        if(!milked())return tell("Előbb fejd meg a kecskéket: a sajt a friss tejből készül.");
        int goats=goats();
        return doing("Eltetted a sajtot érlelni a karámnál. Két nap múlva veheted ki.",()->{
            nova()[Nova.CHEESE_DAY]=game.day;
            nova()[Nova.CHEESE_GOATS]=goats;
        },save);
    }
    String takeCheese(GameEngine.SaveCommit save)throws IOException {
        if(!cheeseRipening())return tell("Nem érlelődik sajt a karámnál.");
        if(!cheeseRipe())return tell("A sajt még nem érett meg: két nap kell neki.");
        int count=nova()[Nova.CHEESE_GOATS];
        if(count<1)count=1;
        if(game.inventory[ExpansionCatalog.GOAT_CHEESE]>GameEngine.MAX_ITEM_AMOUNT-count)
            return tell("Ennyi sajt nem fér a tarisznyádba.");
        int cheese=count;
        String told=doing("Kivetted a sajtot: +"+cheese+" "+game.data.items[ExpansionCatalog.GOAT_CHEESE].name,()->{
            for(int i=0;i<cheese;i++){
                game.inventory[ExpansionCatalog.GOAT_CHEESE]++;
                game.recordQuestEvent(QuestManager.EV_PICKUP,ExpansionCatalog.GOAT_CHEESE);
            }
            nova()[Nova.CHEESE_DAY]=0;nova()[Nova.CHEESE_GOATS]=0;
        },save);
        if(pen()>=0)game.deed.begin(Deed.GET,ExpansionCatalog.GOAT_CHEESE,pen(),0);
        return told;
    }

    // ---- building

    static int[] cost(boolean pen){return pen?PEN_COST:GARDEN_COST;}
    boolean affordable(boolean pen){
        int[] cost=cost(pen);
        for(int i=0;i<cost.length;i+=2)if(game.inventory[cost[i]]<cost[i+1])return false;
        return true;
    }
    /** Ground that nothing else needs: free now, and free on the map he came to. */
    boolean free(int x,int y){return clear(x,y)&&game.dryBuildingGround(x,y);}
    /** The same, and the wet sand by the water too. */
    boolean clear(int x,int y){
        int tile=at(x,y);
        return x>0&&y>0&&x<179&&y<179&&game.passable(x,y)&&game.objectAt(tile)<0&&game.data.layers[GameData.OBJECTS][tile]==0
            &&!IslandTrail.hasFootbridge(x,y)&&!IslandTrail.reservedForTrail(x,y)&&!covers(tile)&&game.finds.kindAt(tile)==Discoveries.NOTHING;
    }
    /** The corner of the plot he faces most, or -1. A pen keeps a free way all around it, so it can never close a path. */
    int site(boolean pen){
        if(!game.inIsland()||game.afloat()||game.isDead())return -1;
        int wide=pen?WIDE:BEDS,deep=pen?DEEP:1,rim=pen?1:0,best=-1,px=(int)game.x,py=(int)game.y;
        double turn=game.playerFacing()*Math.PI/4,score=99;
        for(int y=py-4;y<=py+4;y++)for(int x=px-5;x<=px+4;x++){
            if(within(at(px,py),at(Math.max(0,x),Math.max(0,y)),wide,deep)&&pen)continue;
            double dx=x+wide/2.-game.x,dy=y+deep/2.-game.y,away=Math.hypot(dx,dy);
            double value=Math.abs(away-2.2)-1.2*(dx*Math.cos(turn)+dy*Math.sin(turn))/Math.max(.5,away);
            if(away>4||value>=score)continue;
            boolean fits=true;
            for(int yy=y-rim;fits&&yy<y+deep+rim;yy++)for(int xx=x-rim;fits&&xx<x+wide+rim;xx++)fits=free(xx,yy);
            if(fits){score=value;best=at(x,y);}
        }
        return best;
    }
    String build(boolean pen,GameEngine.SaveCommit save)throws IOException {
        if((pen?pen():garden())>=0)return tell(pen?"Már áll egy karámod.":"Már van veteményesed.");
        if(!affordable(pen))return tell("Hiányzik hozzá alapanyag.");
        int tile=site(pen);
        if(tile<0)return tell(pen?"A karámhoz nagyobb szabad, száraz hely kell. Menj egy tisztásra.":"A veteményeshez három szabad, száraz mező kell egymás mellett.");
        String told=doing(pen?"Felállítottad a karámot. Kötéllel foghatsz bele vadkecskét.":"Felástad a veteményest. Vesd be, és öntözd, vagy várd az esőt.",()->{
            int[] cost=cost(pen);
            for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]-=cost[i+1];
            state()[pen?PEN_TILE:GARDEN_TILE]=tile+1;
        },save);
        game.stop();
        return told;
    }
    /** Takes it down again; what it was made of goes back into the bag, the goats run off. */
    String remove(boolean pen,GameEngine.SaveCommit save)throws IOException {
        int corner=pen?pen():garden(),goats=goats();
        if(corner<0)return tell("Itt nincs mit lebontani.");
        int[] cost=cost(pen);
        for(int i=0;i<cost.length;i+=2)if(game.inventory[cost[i]]+cost[i+1]>GameEngine.MAX_ITEM_AMOUNT)return tell("Ennyi alapanyag nem fér a tarisznyádba.");
        return doing(pen?goats>0?"Lebontottad a karámot, a kecskék szabadon futottak.":"Lebontottad a karámot.":"Felszámoltad a veteményest.",()->{
            for(int i=0;i<cost.length;i+=2)game.inventory[cost[i]]+=cost[i+1];
            if(pen){
                game.life.forget(1);
                state()[PEN_TILE]=state()[GOATS]=0;
                int left=goats;
                for(int y=0;y<DEEP;y++)for(int x=0;x<WIDE&&left>0;x++,left--)game.objects[corner+y*180+x]=(byte)(GOAT+1);
            }else{state()[GARDEN_TILE]=nova()[Nova.RICH_BEDS]=0;Arrays.fill(state(),BED,BED+BEDS,0);}
        },save);
    }

    // ---- the garden

    String sow(int bed,int crop,GameEngine.SaveCommit save)throws IOException {
        if(garden()<0||crop(bed)>0||crop<1||crop>=CROPS.length||game.inventory[CROPS[crop]]<1)return tell("Ehhez nincs vetnivalód.");
        return doing("Elvetetted. Három öntözött vagy esős nap után érik be.",()->{game.inventory[CROPS[crop]]--;bed(bed,crop,0,wet(bed));},save);
    }
    /** Something grows, and has no water yet today. */
    boolean thirsty(){
        for(int i=0;i<BEDS;i++)if(crop(i)>0&&stage(i)<RIPE&&!wet(i))return true;
        return false;
    }
    String water(GameEngine.SaveCommit save)throws IOException {
        if(garden()<0||!thirsty())return tell("A veteményes most nem kér vizet.");
        if(game.waters.forGarden()<1)return tell("Az öntözéshez esővíz kell: a tarisznyádból vagy a szigeten álló hordódból. Vagy várj egy esőre.");
        return doing("Megöntözted a veteményest.",()->{
            game.waters.waterGarden();
            for(int i=0;i<BEDS;i++)state()[BED+i]|=WET;
        },save);
    }
    // ---- guano: one handful for all that grows, and each of those beds gives half as much again

    boolean rich(int bed){return (nova()[Nova.RICH_BEDS]>>bed&1)!=0;}
    /** The beds a handful would do good to: something grows there and has had none yet. */
    private int hungry(){
        int beds=0;
        for(int i=0;i<BEDS;i++)if(garden()>=0&&crop(i)>0&&stage(i)<RIPE&&!rich(i))beds|=1<<i;
        return beds;
    }
    boolean wantsGuano(){return hungry()!=0;}
    String fertilise(GameEngine.SaveCommit save)throws IOException {
        int beds=hungry();
        if(beds==0)return tell("A veteményesben most nincs mit trágyázni.");
        if(game.inventory[ExpansionCatalog.GUANO]<1)return tell("Nincs nálad guanó. A barlang mélyén, a földalatti tónál gyűjtheted.");
        return doing("Guanót szórtál a veteményesbe. Ami most nő, abból ágyásonként hatot szedhetsz négy helyett.",()->{
            game.inventory[ExpansionCatalog.GUANO]--;nova()[Nova.RICH_BEDS]|=beds;
        },save);
    }
    boolean ripe(){for(int i=0;i<BEDS;i++)if(crop(i)>0&&stage(i)==RIPE)return true;return false;}
    String harvest(GameEngine.SaveCommit save)throws IOException {
        if(!ripe())return tell("Még semmi sem érett be.");
        int[] items=new int[2*BEDS];
        int n=0;
        for(int i=0;i<BEDS;i++)if(crop(i)>0&&stage(i)==RIPE){items[n++]=CROPS[crop(i)];items[n++]=rich(i)?RICH_HARVEST:HARVEST;}
        items=Arrays.copyOf(items,n);
        for(int i=0;i<n;i+=2)if(game.inventory[items[i]]>GameEngine.MAX_ITEM_AMOUNT-(nova()[Nova.RICH_BEDS]>0?RICH_HARVEST:HARVEST)*BEDS)return tell("Ennyi termés nem fér a tarisznyádba.");
        int[] crops=items;
        String told=doing(game.finds.list(crops),()->{
            for(int i=0;i<crops.length;i+=2)for(int k=0;k<crops[i+1];k++){
                game.inventory[crops[i]]++;
                game.recordQuestEvent(QuestManager.EV_PICKUP,crops[i]);
            }
            for(int i=0;i<BEDS;i++)if(crop(i)>0&&stage(i)==RIPE){bed(i,0,0,wet(i));nova()[Nova.RICH_BEDS]&=~(1<<i);}
            state()[FLAGS]|=HARVESTED;
        },save);
        game.quests.hear(QuestManager.EV_PICKUP,crops[0]);
        game.deed.begin(Deed.GET,crops[0],garden(),0);
        return told;
    }
}
