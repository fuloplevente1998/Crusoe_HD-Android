package hu.crusoe.standalone;

/** One small challenge each morning, to be done by eight in the evening, with a present at once. */
final class Challenge {
    /** The fields of ExpansionState.sea. KIND is 0 once it is over. */
    static final int KIND=14, DAY=15, PROGRESS=16, DONE=17, WALKED=18, WON_DAY=19;
    static final int COLLECT=1, WALK=2, CRAFT=3, EAT=4, PLAY=5, WOOD=6, SHELLS=7, FRUIT=8, COUNT=8;
    static final int FIRST_DAY=2, GREAT=5;
    static final float FROM=5, UNTIL=20;
    static final int[] GOALS={0,8,150,1,2,1,3,2,3};
    static final String[] NAMES={"","Szedj fel nyolc dolgot","Járj be százötven lépést","Készíts el valamit","Egyél kétszer",
        "Nyerj egyszer kókuszdobálásban vagy halászatban","Gyűjts három ágat, botot vagy bambuszt","Keress két kagylót vagy csigát","Szedj három gyümölcsöt"};
    static final int[][] PRESENTS={{0,2},{Homestead.ROPE,1},{40,1},{37,1},{24,2,28,2}};
    static final int[] GREAT_PRESENT={Homestead.ROPE,2,13,3,121,1,128,2};
    private static final int[] TIMBER={8,36,38}, SHELL={64,65,66,67,68,70,71,72}, FRUITS={0,1,24,25,27,28};

    private final GameEngine game;
    private String news;
    /** How many have been won in this session, for the sounds. */
    int cheers;
    Challenge(GameEngine game){this.game=game;}

    private int[] state(){return game.expansion.sea;}
    static boolean valid(int[] f){
        return f[KIND]<=COUNT&&f[PROGRESS]<=GOALS[f[KIND]];
    }
    int kind(){return state()[KIND];}
    int progress(){return state()[PROGRESS];}
    int goal(){return GOALS[kind()];}
    int done(){return state()[DONE];}
    boolean wonToday(){return state()[WON_DAY]==game.day&&game.day>0;}

    /** Twice a second, from Homestead. */
    void update(){
        int[] s=state();
        if(game.day>=FIRST_DAY&&s[DAY]!=game.day&&game.hour>=FROM&&game.hour<UNTIL-3&&(game.expansion.guide==FirstDay.OFF||game.day>3))begin();
        if(kind()==0)return;
        if(kind()==WALK)s[PROGRESS]=Math.max(0,Math.min(goal(),(game.expansion.distanceHundredths-s[WALKED])/100));
        if(s[DAY]==game.day&&progress()>=goal())win();
        else if(s[DAY]!=game.day||game.hour>=UNTIL){
            boolean today=s[DAY]==game.day;
            s[KIND]=s[PROGRESS]=0;
            if(today)news="Lejárt a mai kihívás ideje. Holnap reggel új vár.";
        }
    }
    private void begin(){
        int[] s=state();
        int kind=1+Math.floorMod(game.day*7+done()*3,COUNT);
        if(kind==PLAY&&game.inventory[3]+game.inventory[14]+game.inventory[83]==0)kind=COLLECT;
        s[KIND]=kind;s[DAY]=game.day;s[PROGRESS]=0;s[WALKED]=game.expansion.distanceHundredths;
        news=Texts.t("Mai kihívás")+": "+Texts.t(NAMES[kind])+"!";
    }
    private void win(){
        int[] s=state();
        s[KIND]=s[PROGRESS]=0;s[WON_DAY]=game.day;s[DONE]++;cheers++;
        int[] present=present(s[DONE]);
        for(int i=0;i<present.length;i+=2)game.inventory[present[i]]=Math.min(GameEngine.MAX_ITEM_AMOUNT,game.inventory[present[i]]+present[i+1]);
        news=Texts.t(s[DONE]%GREAT==0?"Ötödik kihívás! Nagy ajándék":"Kihívás teljesítve")+": "+game.finds.list(present);
    }
    /** What the n-th one brings. */
    static int[] present(int n){return n%GREAT==0?GREAT_PRESENT:PRESENTS[n%PRESENTS.length];}
    String news(){String told=news;news=null;return told;}

    /** From recordQuestEvent of the engine. The present itself waits for update(), outside of any saving. */
    void event(int event,int item){
        boolean counts=switch(kind()){
            case COLLECT->event==QuestManager.EV_PICKUP;
            case CRAFT->event==QuestManager.EV_CRAFT;
            case EAT->event==QuestManager.EV_EAT;
            case PLAY->event==QuestManager.EV_MINIGAME;
            case WOOD->event==QuestManager.EV_PICKUP&&in(TIMBER,item);
            case SHELLS->event==QuestManager.EV_PICKUP&&in(SHELL,item);
            case FRUIT->event==QuestManager.EV_PICKUP&&in(FRUITS,item);
            default->false;
        };
        if(counts&&state()[DAY]==game.day)state()[PROGRESS]=Math.min(goal(),progress()+1);
    }
    private static boolean in(int[] items,int item){for(int i:items)if(i==item)return true;return false;}
}
