package hu.crusoe.standalone;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Small fights in the world itself. The bow is drawn by holding the button and
 * shoots when it is let go; a knife, an axe, a machete or a hammer only drives
 * an attacker away. Wounds and fright are not saved: only the arrows left in
 * the opened bundle are (ExpansionState.arrows).
 */
final class Combat {
    static final int ARROWS=45, SHOTS=10;
    /** The bow reaches so far, sideways only as far as a standing phone shows the map. */
    static final float RANGE=8, SIDE=7, REACH=1.8f;
    /** The ring is closed after FULL seconds, the arms tire after STEADY. */
    static final float LEAST=.25f, FULL=1f, STEADY=2.6f;
    static final float FRIGHT=45, SHY=8;
    private static final int[] WEAPONS={GameEngine.MACHETE_ITEM,5,76,77};
    private static final float SWING=.55f, HEAL=60;

    static final class Foe {
        final int item;
        int wounds,blows;
        float scared,flash,quiet;
        Foe(int item){this.item=item;}
    }
    private final GameEngine game;
    private final Map<Integer,Foe> foes=new HashMap<>();

    boolean drawing;
    float drawn;
    int target=-1;
    /** One arrow in the air: from, to and how far it is, below 0 for none. */
    float fromX,fromY,toX,toY,flight=-1;
    private int shotAt=-1,force;
    /** It had not noticed him when the arrow left the string. */
    private boolean unseen;
    /** The arrows that went wide and stand in the ground, until he walks up to them. Not saved. */
    record Lost(float x,float y,float fromX,float fromY){}
    final java.util.List<Lost> lost=new java.util.ArrayList<>();
    static final int KEPT=6;
    /** An arrow that found nothing stays in the ground for a moment. */
    float stuck;
    /** Seconds since the last blow, while its trace is in the air. */
    float swing=9;
    float swingX,swingY;
    /** The animal the last arrow brought down, until the prize is saved (settle). */
    int downed=-1;
    // What there was to hear, for SoundScene.
    int shots,hits,misses,blows,found;

    Combat(GameEngine game){this.game=game;}

    void reset(){
        foes.clear();lost.clear();letGo();
        flight=-1;stuck=0;swing=9;downed=shotAt=-1;
    }

    // ---- the animals

    static int strength(int item){
        return switch(item){case 42->8;case 43->6;case 49,44->4;default->2;};
    }
    private Foe foe(int tile){
        int item=game.objectAt(tile);
        Foe known=foes.get(tile);
        if(known==null||known.item!=item)foes.put(tile,known=new Foe(item));
        return known;
    }
    private Foe known(int tile){
        Foe foe=foes.get(tile);
        return foe!=null&&foe.item==game.objectAt(tile)?foe:null;
    }
    boolean scared(int tile){Foe foe=known(tile);return foe!=null&&foe.scared>0;}
    /** What is left of its strength, 1 for an animal nobody has touched. */
    float vigour(int tile){Foe foe=known(tile);return foe==null?1:Math.max(0,1-foe.wounds/(float)strength(foe.item));}
    float flash(int tile){Foe foe=known(tile);return foe==null?0:foe.flash;}
    /** The animal walked on; its wounds and the aim go with it. */
    void moved(int from,int to){
        Foe foe=foes.remove(from);
        if(foe!=null)foes.put(to,foe);
        if(target==from)target=to;
        if(shotAt==from)shotAt=to;
        if(downed==from)downed=to;
    }
    void scare(int tile,float seconds){
        Foe foe=foe(tile);
        foe.scared=Math.max(foe.scared,seconds);
        if(game.selected==tile)game.selected=-1; // A chosen animal stands still.
        game.wary.startle(tile);
    }

    /** The nearest attacker that still means it, as far as `reach` tiles; -1 for none. */
    int threat(float reach){
        int best=-1;
        double closest=reach;
        for(int tile:around(reach)){
            if(GameEngine.animalThreat(game.objectAt(tile))==null||scared(tile))continue;
            double away=distance(tile);
            if(away<=closest){closest=away;best=tile;}
        }
        return best;
    }
    double distance(int tile){return Math.hypot(game.visibleX(tile)-game.x,game.visibleY(tile)-game.y);}
    private java.util.List<Integer> around(float reach){
        java.util.List<Integer> tiles=new java.util.ArrayList<>();
        int r=(int)Math.ceil(reach)+1,size=game.mapSize();
        for(int y=Math.max(0,(int)game.y-r);y<=Math.min(size-1,(int)game.y+r);y++)
            for(int x=Math.max(0,(int)game.x-r);x<=Math.min(size-1,(int)game.x+r);x++)
                if(game.huntable(y*180+x))tiles.add(y*180+x);
        return tiles;
    }

    // ---- the bow

    int arrows(){return game.expansion.arrows+SHOTS*game.inventory[ARROWS];}
    boolean armed(){return !game.isDead()&&!game.afloat()&&game.harvest==null&&game.inventory[HarvestGame.BOW]>0&&arrows()>0;}
    /** The animal to aim at: the one he picked, then whatever attacks, then the nearest. */
    int prey(){
        if(target>=0&&drawing&&inSight(target))return target;
        if(inSight(game.selected))return game.selected;
        int threat=threat(3);
        if(threat>=0&&inSight(threat))return threat;
        int best=-1;
        double closest=RANGE;
        for(int tile:around(RANGE)){
            double away=distance(tile);
            if(away<=closest&&inSight(tile)){closest=away;best=tile;}
        }
        return best;
    }
    boolean inSight(int tile){
        if(!game.huntable(tile)||distance(tile)>RANGE)return false;
        float x=game.visibleX(tile),y=game.visibleY(tile);
        if(Math.abs(x-game.x)>SIDE)return false;
        int steps=(int)Math.ceil(distance(tile)*2);
        for(int i=1;i<steps;i++){
            float t=i/(float)steps;
            if(game.boulder((int)(game.x+(x-game.x)*t),(int)(game.y+(y-game.y)*t)))return false;
        }
        return true;
    }
    boolean draw(int tile){
        if(!armed()||!inSight(tile)||flight>=0&&flight<1||downed>=0)return false;
        drawing=true;drawn=0;target=tile;
        return true;
    }
    void letGo(){drawing=false;drawn=0;target=-1;}
    /** Radius of the ring in tiles. An arrow lands somewhere inside it. */
    float ring(){
        float close=Math.min(1,drawn/FULL),tired=Math.max(0,Math.min(1,(drawn-STEADY)/1.6f));
        float far=target<0?1:1+.1f*Math.max(0,(float)distance(target)-2);
        return (1.05f-.87f*close*(2-close)+.5f*tired)*far;
    }
    float strain(){return Math.min(1,drawn/FULL);}
    /** Slower while the bow is drawn. */
    float pace(){return drawing?.5f:1;}

    /** Whoever steals up on an animal that has not noticed him yet hits twice as hard, with a full draw. */
    boolean unaware(int tile){return game.huntable(tile)&&vigour(tile)==1&&game.windup(tile)==0&&game.wary.alert(tile)<Wary.LOOKS;}

    /** Lets the arrow go. False when the bow was hardly drawn: nothing is shot then. */
    boolean release(float angle,float share){
        if(!drawing)return false;
        int tile=target;
        float radius=ring()*(float)Math.sqrt(Math.max(0,Math.min(1,share)));
        boolean ready=drawn>=LEAST&&game.huntable(tile)&&arrows()>0;
        force=drawn>=FULL*.95f?2:1;unseen=force==2&&unaware(tile);
        letGo();
        if(!ready)return false;
        if(game.expansion.arrows==0){game.inventory[ARROWS]--;game.expansion.arrows=SHOTS;}
        game.expansion.arrows--;
        fromX=game.x;fromY=game.y;
        toX=game.visibleX(tile)+radius*(float)Math.cos(angle);
        toY=game.visibleY(tile)+radius*(float)Math.sin(angle);
        shotAt=tile;flight=0;stuck=0;shots++;
        return true;
    }

    private void land(){
        // Whatever stands where the arrow comes down is hit, usually the animal he aimed at.
        int tile=game.huntable(shotAt)&&reaches(shotAt)?shotAt:-1;
        if(tile<0)for(int other:around(RANGE+2))if(reaches(other)){tile=other;break;}
        shotAt=-1;
        if(tile<0){
            misses++;stuck=1.6f;
            int x=(int)toX,y=(int)toY;
            if(x>=0&&y>=0&&x<game.mapSize()&&y<game.mapSize()&&!game.waterTile(x,y)){
                if(lost.size()==KEPT)lost.remove(0);
                lost.add(new Lost(toX,toY,fromX,fromY));stuck=0;
            }
            for(int near:around(RANGE+2))
                if(GameEngine.animalThreat(game.objectAt(near))==null&&Math.hypot(game.visibleX(near)-toX,game.visibleY(near)-toY)<2.5)scare(near,SHY);
            return;
        }
        hits++;
        Foe foe=foe(tile);
        foe.wounds+=unseen&&foe.wounds==0?2*force:force;foe.flash=1;foe.quiet=0;
        if(unseen&&strength(foe.item)>2)game.say("Észre sem vett. Kétszeres találat!");
        if(foe.wounds>=strength(foe.item))downed=tile;
        else if(GameEngine.animalThreat(foe.item)==null)scare(tile,SHY);
    }
    private boolean reaches(int tile){return Math.hypot(game.visibleX(tile)-toX,game.visibleY(tile)-toY)<.48;}

    /** The prize of the hunt, saved or taken back as one step. */
    String settle(GameEngine.SaveCommit save)throws IOException {
        int tile=downed;
        downed=-1;
        if(tile<0||!game.huntable(tile))return "";
        int item=game.objectAt(tile);
        String name=game.data.items[item].name;
        if(game.inventory[item]>=GameEngine.MAX_ITEM_AMOUNT){
            foes.remove(tile);scare(tile,FRIGHT);
            return "A tarisznyád tele van, a jutalom nem fért el: "+name+". Az állat a helyén maradt.";
        }
        try{game.takeQuarry(tile,save);}
        catch(IOException e){
            // It stays on its feet with its last strength, and can be shot again.
            foe(tile).wounds=strength(item)-1;
            throw e;
        }
        foes.remove(tile);
        return "Sikeres vadászat! +1 "+name;
    }

    /** Back into the opened bundle, and ten of them are a whole one. */
    private boolean pick(Lost arrow){
        if(Math.hypot(arrow.x-game.x,arrow.y-game.y)>.95)return false;
        if(game.expansion.arrows+1<SHOTS)game.expansion.arrows++;
        else if(game.inventory[ARROWS]<GameEngine.MAX_ITEM_AMOUNT){game.expansion.arrows=0;game.inventory[ARROWS]++;}
        else return false;
        found++;
        game.say("Megtaláltad a nyilad.");
        return true;
    }

    // ---- a tool in the hand

    int weapon(){
        for(int item:WEAPONS)if(game.inventory[item]>0)return item;
        return -1;
    }
    /** The attacker a blow would reach, or -1. */
    int inReach(){
        if(weapon()<0||game.isDead()||game.afloat()||game.harvest!=null)return -1;
        return threat(REACH);
    }
    /** Drives it away. A jaguar or an alligator needs two blows, or one just before it strikes. */
    boolean strike(){
        int tile=inReach();
        if(tile<0||swing<SWING)return false;
        letGo();
        swing=0;blows++;
        swingX=game.visibleX(tile)-game.x;swingY=game.visibleY(tile)-game.y;
        game.face(swingX,swingY);
        Foe foe=foe(tile);
        boolean parried=game.windup(tile)>=.45f,big=strength(foe.item)>=6;
        game.calm(tile);
        foe.flash=1;foe.quiet=0;
        if(!big||parried||++foe.blows>=2){
            foe.blows=0;
            scare(tile,FRIGHT);
            game.say(game.data.items[foe.item].name+" elmenekült.");
        }
        return true;
    }

    // ---- time

    void update(float dt){
        for(var each=foes.entrySet().iterator();each.hasNext();){
            var entry=each.next();
            Foe foe=entry.getValue();
            foe.scared=Math.max(0,foe.scared-dt);foe.flash=Math.max(0,foe.flash-dt*3);foe.quiet+=dt;
            if(foe.quiet>HEAL)foe.wounds=foe.blows=0;
            if(game.objectAt(entry.getKey())!=foe.item||foe.scared==0&&foe.flash==0&&foe.wounds==0&&foe.blows==0)each.remove();
        }
        swing=Math.min(9,swing+dt);
        stuck=Math.max(0,stuck-dt);
        if(!drawing&&!lost.isEmpty()&&!game.isDead())lost.removeIf(this::pick);
        if(drawing){
            drawn+=dt;
            if(!armed())letGo();
            else if(!inSight(target)){
                target=-1;
                int next=prey();
                if(next<0)letGo();else target=next;
            }
            if(drawing)game.face(game.visibleX(target)-game.x,game.visibleY(target)-game.y);
        }
        if(flight>=0){
            flight+=dt/Math.max(.12f,(float)Math.hypot(toX-fromX,toY-fromY)/18f);
            if(flight>=1){flight=-1;land();}
        }
    }
}
