package hu.crusoe.standalone;

import java.io.IOException;
import java.util.*;

/**
 * The living sea: dolphins and a fin beside the raft, a turtle that comes ashore at night, her nest,
 * and letters in bottles. What lasts is kept in ExpansionState.sea, see native/planning/LIVING_SEA.md.
 */
final class SeaLife {
    /** The fields of ExpansionState.sea; those of Canoe, Hut and Challenge follow, the last ones are kept free. */
    static final int SEEN=0, NEST=1, NEST_DAY=2, TURTLE_DAY=3, BOTTLE=4, BOTTLE_DAY=5, LETTERS=6, DOLPHIN_DAY=7, FIELDS=32;
    static final int DOLPHINS_SEEN=1, FIN_SEEN=2, TURTLE_SEEN=4, HATCHED=8;
    /** storyAction() of GameEngine. */
    static final int WATCH=39, READ=40;
    static final int DOLPHINS=1, FIN=2;
    static final int FIRST_TURTLE=3, FIRST_BOTTLE=4, HATCHING=6, BOTTLES_EVERY=3;
    /** Seconds with company, and alone before the next visit. */
    private static final float VISIT=32, ALONE=38, FIRST=9;
    private static final float REACH=1.8f;
    static final String[] LETTERS_TEXT={
        "„Aki megtalálja: jól vagyunk. A kecskék megszöktek, a szakács sír, a kapitány nevet. Folytatjuk utunkat nyugatnak.”",
        "„Kedves Anna! Ha a tenger ezt elviszi hozzád, tudd meg, hogy minden este ugyanazt a csillagot nézem, amit te.”",
        "„Hajónapló, 14. nap. Az áramlat szigetről szigetre visz mindent, ami úszik. Ami elveszett, egyszer partot ér.”",
        "„Ne egyél a piros gombából. Komolyan. – Egy jóakaró, aki evett belőle.”",
        "„A nevem Tamás, kilenc éves vagyok, és arra vagyok kíváncsi, meddig jut el ez az üveg. Ha elolvastad, dobd vissza!”",
        "„Egy teknős ugyanarra a partra tér vissza, ahol kikelt. Harminc évig jegyeztem őket. Sosem tévedtek.”",
        "„Eladó: egy hajó, alig használt. Kis hiba: lyukas. Érdeklődni a tenger fenekén.”",
        "„Fiam, a tengert nem legyőzni kell, hanem megérteni. Fogj ki mindig egy hallal kevesebbet, mint amennyit tudnál. Apád.”",
        "„Láttunk egy szigetet, ahol éjjel tűz égett. Hárman esküdtünk meg, hogy visszatérünk, és megnézzük, ki rakta.”",
        "„Ha ezt olvasod, valaki gondolt rád, pedig nem is ismert. Add tovább.”",
        "„A ködös sziget tornyát őrzöm, negyven éve. Minden este meggyújtom a lámpát, minden reggel letörlöm a lencsét. Aki ezt olvassa, tudja meg: a fény nem magától ég. Valakinek szolgálnia kell.”",
        "„Amit a kapitány a nagy szigeten elásott, az csak a fele volt. A másik felét én rejtettem el, mielőtt a hajó továbbment. A hátoldalra lerajzoltam, amit tudok. A többi a szerencséd dolga.”",
        "„Ez már az ötödik palackom. Az első négyet a kapitány halászta ki. Most abban bízom, hogy a tenger gyorsabb nála.”",
        "„A sziget pálmáin vadméhek laknak, a mézük sűrű és sötét. Füsttel közelíts, különben te leszel a vendég, nem a méz.”"};
    /** With these comes a drawing of one more place, as long as there is one. */
    private static final int MAPS=1<<2|1<<5|1<<8|1<<11;

    private final GameEngine game;
    private final Homestead home;
    private int turtle=-1, turtleDay=-1, company;
    private float clock, wait;
    /** How much of the company is there, from 0 to 1. */
    float shown;
    /** How many times something has leapt, for the sounds. */
    int splashes;
    private String news;
    SeaLife(GameEngine game,Homestead home){this.game=game;this.home=home;}

    private int[] state(){return game.expansion.sea;}

    static boolean valid(int[] f){
        for(int value:f)if(value<0)return false;
        if(f[SEEN]>15||f[LETTERS]>>LETTERS_TEXT.length!=0)return false;
        if(f[NEST]>180*180||f[BOTTLE]>180*180||f[NEST]==0&&f[NEST_DAY]>0)return false;
        return Canoe.valid(f)&&Hut.valid(f)&&HutRoom.valid(f)&&Challenge.valid(f)&&Washed.valid(f);
    }

    // ---- where things are

    int nest(){return state()[NEST]-1;}
    int bottle(){return state()[BOTTLE]-1;}
    /** Where she is now, or -1. She is not saved: she comes again the same night. */
    int turtle(){return turtle;}
    boolean hatching(){return nest()>=0&&game.day>=state()[NEST_DAY]+HATCHING&&game.hour>=4&&game.hour<8;}
    /** The ten letters there were from the first; the medal asks for these and no more. */
    boolean readFirstTen(){return (state()[LETTERS]&0x3ff)==0x3ff;}
    int letters(){return Integer.bitCount(state()[LETTERS]);}
    boolean read(int letter){return (state()[LETTERS]>>letter&1)!=0;}
    boolean covers(int tile){return tile==turtle||tile==nest()||tile==bottle();}
    /** 0 none, 1 dolphins, 2 a fin. */
    int company(){return company;}
    void places(StringBuilder out){
        if(turtle>=0)Homestead.add(out,8,turtle,toWater(turtle)+4&7,0);
        if(nest()>=0)Homestead.add(out,9,nest(),hatching()?1:0,toWater(nest()));
        if(bottle()>=0)Homestead.add(out,10,bottle(),0,0);
    }
    /** One of eight ways to the nearest water. */
    int toWater(int tile){
        double best=99;int way=0;
        for(int y=-6;y<=6;y++)for(int x=-6;x<=6;x++){
            int xx=tile%180+x,yy=tile/180+y;
            if(xx<0||yy<0||xx>=180||yy>=180||!game.waterTile(GameEngine.Area.ISLAND,xx,yy))continue;
            double away=Math.hypot(x,y);
            if(away<best){best=away;way=Friday.towards(tile,yy*180+xx);}
        }
        return way;
    }

    // ---- time

    /** Every frame. */
    void drift(float dt){
        int before=company;
        if(!deep()||game.isDead()){company=0;clock=ALONE-FIRST;}
        else{
            clock+=dt;
            if(company!=0&&clock>VISIT){company=0;clock=0;}
            else if(company==0&&clock>ALONE){company=calm()?DOLPHINS:FIN;clock=0;}
            // The fin leaves with the light, the dolphins with the storm.
            if(company==DOLPHINS&&!calm())company=0;
        }
        shown=Math.max(0,Math.min(1,shown+(company!=0?dt/2.5f:-dt/1.5f)));
        if(company==0||company==before)return;
        splashes++;
        if(company==DOLPHINS&&state()[DOLPHIN_DAY]!=game.day){
            state()[DOLPHIN_DAY]=game.day;
            game.energy=Math.min(100,game.energy+10);
            news="Delfinek kísérik a tutajt! Jókedvre derítenek: +10 erő.";
        }else if(company==FIN&&(state()[SEEN]&FIN_SEEN)==0)news="Cápauszony köröz a tutaj körül. Csak kíváncsi: a tutajon biztonságban vagy.";
        state()[SEEN]|=company==DOLPHINS?DOLPHINS_SEEN:FIN_SEEN;
    }
    private boolean calm(){return game.hour>=6&&game.hour<19&&game.weather()<WeatherSystem.RAIN;}
    private boolean deep(){
        if(!game.afloat())return false;
        for(int y=-3;y<=3;y++)for(int x=-3;x<=3;x++)
            if(!game.waterTile((int)game.x+x,(int)game.y+y))return false;
        return true;
    }
    /** Twice a second, from Homestead. */
    void update(){
        if(!game.inIsland())return;
        boolean night=game.hour>=20||game.hour<4;
        if(turtle>=0&&!night)turtle=-1;
        int today=game.hour<4?game.day-1:game.day;
        if(night&&turtleDay!=today&&today>=FIRST_TURTLE&&today%2==1&&nest()<0&&state()[TURTLE_DAY]<today){
            turtleDay=today;turtle=shore(9);
            if(turtle>=0)news=Texts.t("Valami nagy és lassú mozog a parton")+": "+game.finds.way(turtle)+".";
        }
        if(nest()>=0&&game.day>=state()[NEST_DAY]+HATCHING){
            if(hatching()&&(state()[SEEN]&HATCHED)==0&&game.near(nest(),7)){
                state()[SEEN]|=HATCHED;
                game.energy=Math.min(100,game.energy+20);
                news="Kikeltek a kis teknősök, és egyenesen a tengernek tartanak! Ezért megérte várni: +20 erő.";
            }
            if(!hatching()&&(game.hour>=8||game.day>state()[NEST_DAY]+HATCHING))state()[NEST]=state()[NEST_DAY]=0;
        }
        if(bottle()<0&&letters()<LETTERS_TEXT.length&&game.day>=FIRST_BOTTLE&&game.day>=state()[BOTTLE_DAY]+BOTTLES_EVERY&&game.hour>=5&&!game.afloat()){
            int place=shore(7);
            state()[BOTTLE_DAY]=game.day;
            if(place>=0){
                state()[BOTTLE]=place+1;
                news=Texts.t("Valami csillan a parton")+": "+game.finds.way(place)+".";
            }
        }
    }
    void dawn(){
        if(nest()>=0&&game.day==state()[NEST_DAY]+HATCHING)news=Texts.t("Ma kelnek ki a kis teknősök. A fészek")+": "+game.finds.way(nest())+".";
    }
    String news(){String told=news;news=null;return told;}
    /** The nearest free sand by the water that is at least so many steps away on foot, or -1. */
    int shore(int steps){
        int from=(int)game.y*180+(int)game.x;
        int[] far=new int[180*180];
        ArrayDeque<Integer> way=new ArrayDeque<>();
        far[from]=1;way.add(from);
        while(!way.isEmpty()){
            int tile=way.remove(),x=tile%180,y=tile/180;
            if(far[tile]>steps&&beach(tile))return tile;
            for(int next:new int[]{tile+1,tile-1,tile+180,tile-180}){
                if(next<0||next>=180*180||Math.abs(next%180-x)>1||far[next]>0||!game.passable(next%180,next/180))continue;
                far[next]=far[tile]+1;way.add(next);
            }
        }
        return -1;
    }
    /** A free tile of sand by the water. */
    boolean beach(int tile){
        int x=tile%180,y=tile/180;
        if(!home.clear(x,y))return false;
        int ground=game.mapTile(GameData.TERRAIN,x,y);
        if(ground!=0&&ground!=4)return false;
        for(int yy=y-2;yy<=y+2;yy++)for(int xx=x-2;xx<=x+2;xx++)
            if(game.waterTile(GameEngine.Area.ISLAND,xx,yy))return true;
        return false;
    }

    // ---- the button where he stands

    int action(){
        if(turtle>=0&&game.near(turtle,REACH+.6f))return WATCH;
        return bottle()>=0&&game.near(bottle(),REACH)?READ:0;
    }
    /** Keeps still beside her until the eggs are in the sand. */
    String watch(GameEngine.SaveCommit save)throws IOException {
        if(action()!=WATCH)return home.tell("Nincs itt teknős.");
        int tile=turtle;
        String told=home.doing("A teknős betemette a tojásait, és visszament a tengerbe. Hat nap múlva, hajnalban kelnek ki.",()->{
            state()[NEST]=tile+1;state()[NEST_DAY]=game.day;state()[TURTLE_DAY]=game.day;state()[SEEN]|=TURTLE_SEEN;
            game.energy=Math.min(100,game.energy+10);
        },save);
        turtle=-1;
        return told;
    }
    /** The next letter he has not read. */
    int next(){for(int i=0;i<LETTERS_TEXT.length;i++)if(!read(i))return i;return -1;}
    String open(GameEngine.SaveCommit save)throws IOException {
        int letter=next();
        if(action()!=READ||letter<0)return home.tell("Itt nincs palack.");
        boolean[] map=new boolean[1];
        home.doing("Eltetted a levelet. A Naplóban bármikor újraolvashatod.",()->{
            state()[BOTTLE]=0;state()[LETTERS]|=1<<letter;
            map[0]=(MAPS>>letter&1)!=0&&game.finds.tell();
        },save);
        if(letter==Discoveries.BOTTLE_LETTER)return home.tell(game.finds.mapComplete2()?"Összeállt a második kincsestérkép! A kereszt mutatja, hol áss."
            :"A levél hátoldalán egy másik térkép darabja van. Új térképdarab: "+game.finds.pieceCount2()+"/"+Discoveries.MAP2_PIECES);
        return map[0]?home.tell("A levél hátoldalán rajz van. Bejelöltem a helyet a térképen."):game.notice;
    }
}
