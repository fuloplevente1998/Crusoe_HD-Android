package hu.crusoe.standalone;

/**
 * The guided first day: eight short steps from the beach to the first night
 * by the fire. Every step is read from the game itself, so doing things in
 * another order skips ahead. ExpansionState.guide holds the step (0: no guide).
 * It explains and points the way; it gives nothing and locks nothing.
 */
final class FirstDay {
    static final int OFF=0, WALK=1, KNIFE=2, TENT_PARTS=3, TENT=4, FIRE_PARTS=5, FIRE=6, FOOD=7, REST=8, STEPS=8;
    private static final int KNIFE_ITEM=76;
    private static final int WALKED=400; // hundredths of a tile
    private static final int[] FRUIT={0,1,24,25,26,27,28};

    /** target: the tile the arrow points to, or -1. */
    record Step(int number,String title,String text,int target) {}

    private final GameEngine game;
    /** The nearest thing is looked for now and then, not in every frame. */
    private float wait;
    private Step shown;
    /** Set once at the end, for the device to remember that nobody needs this again. */
    boolean finished;
    FirstDay(GameEngine game){this.game=game;}

    void begin(){game.expansion.guide=WALK;wait=0;}
    void skip(){game.expansion.guide=OFF;shown=null;}
    /** Not on the raft and not on the other islands: there the journal leads. */
    boolean open(){return game.expansion.guide!=OFF&&game.inIsland()&&!game.afloat()&&!game.isDead();}

    private int have(int item){return game.inventory[item]+game.campAmount(item);}
    /** In the world, in the bag or in the camp storage. */
    private boolean owns(int item){return have(item)>0||game.findObject(item)>=0;}
    private boolean parts(int item){
        for(int[] need:game.data.recipe(item).ingredients)if(have(need[0])<need[1])return false;
        return true;
    }
    private boolean done(int step){
        return switch(step){
            case WALK -> game.expansion.distanceHundredths>=WALKED;
            case KNIFE -> have(KNIFE_ITEM)>0;
            case TENT_PARTS -> parts(GameEngine.TENT_ITEM)||owns(GameEngine.TENT_ITEM);
            case TENT -> game.findObject(GameEngine.TENT_ITEM)>=0;
            case FIRE_PARTS -> parts(GameEngine.CAMPFIRE_ITEM)||owns(GameEngine.CAMPFIRE_ITEM);
            case FIRE -> game.findObject(GameEngine.CAMPFIRE_ITEM)>=0;
            case FOOD -> game.expansion.eats>0;
            case REST -> game.expansion.rests>0;
            default -> true;
        };
    }

    void update(float dt){
        if(!open())return;
        wait-=dt;
        if(shown!=null&&wait>0)return;
        wait=.7f;
        while(game.expansion.guide<=STEPS&&done(game.expansion.guide))game.expansion.guide++;
        if(game.expansion.guide>STEPS){
            skip();
            finished=true;
            game.quests.hear(QuestManager.EV_STORY,0);
            game.say("Kész az első tábor! A következő célt a Naplóban találod.");
            return;
        }
        shown=step(game.expansion.guide);
    }
    Step shown(){return open()?shown:null;}

    private Step step(int number){
        return switch(number){
            case WALK -> new Step(number,"Indulj el!","",-1);
            case KNIFE -> new Step(number,"Keresd meg a kést","A parton hever. A nyíl mutatja az utat.",nearest(KNIFE_ITEM));
            case TENT_PARTS -> parts(number,"Gyűjts sátorhoz",GameEngine.TENT_ITEM);
            case TENT -> have(GameEngine.TENT_ITEM)>0
                ?new Step(number,"Állítsd fel a sátrat","A tarisznyában van. Válaszd ki, és keress neki szabad helyet.",-1)
                :new Step(number,"Készíts sátrat","Nyisd meg a Készítés ablakot jobb oldalt.",-1);
            case FIRE_PARTS -> parts(number,"Gyűjts tűzrakóhelyhez",GameEngine.CAMPFIRE_ITEM);
            case FIRE -> have(GameEngine.CAMPFIRE_ITEM)>0
                ?new Step(number,"Rakd le a tűzrakóhelyet","A tarisznyában van. Világít, melegít, és távol tartja a nagyvadakat.",-1)
                :new Step(number,"Gyújts tüzet","A sátornál készítheted el, még sötétedés előtt.",game.findObject(GameEngine.TENT_ITEM));
            case FOOD -> food(number);
            default -> new Step(number,"Aludj egyet","Válaszd a sátornál az Alvás gombot. Reggelre kipihened magad.",game.findObject(GameEngine.TENT_ITEM));
        };
    }
    /** "Ág 1/3 · Vitorlavászon 0/1", and the way to the nearest thing still missing. */
    private Step parts(int number,String title,int item){
        StringBuilder list=new StringBuilder();
        int[] missing=new int[game.data.recipe(item).ingredients.length];
        int kinds=0;
        for(int[] need:game.data.recipe(item).ingredients){
            int held=Math.min(need[1],have(need[0]));
            if(list.length()>0)list.append(" · ");
            list.append(game.data.items[need[0]].name).append(' ').append(held).append('/').append(need[1]);
            if(held<need[1])missing[kinds++]=need[0];
        }
        return new Step(number,title,list.toString(),nearest(java.util.Arrays.copyOf(missing,kinds)));
    }
    private Step food(int number){
        for(int item:FRUIT)if(game.inventory[item]>0)
            return new Step(number,"Egyél valamit","Nyisd meg a tarisznyát, és válaszd ki az ételt.",-1);
        return new Step(number,"Szerezz ennivalót","Szedj gyümölcsöt, vagy dobálj kókuszt egy pálmánál.",nearest(FRUIT));
    }
    /** The first of these things on the way: nearest on foot, not as the crow flies. */
    private int nearest(int... items){
        java.util.BitSet seen=new java.util.BitSet(180*180);
        java.util.ArrayDeque<Integer> way=new java.util.ArrayDeque<>();
        int start=(int)game.y*180+(int)game.x;
        seen.set(start);way.add(start);
        while(!way.isEmpty()){
            int tile=way.remove(),x=tile%180,y=tile/180;
            for(int side=0;side<4;side++){
                int nx=x+(side==0?1:side==1?-1:0),ny=y+(side==2?1:side==3?-1:0),next=ny*180+nx;
                if(nx<0||ny<0||nx>=180||ny>=180||seen.get(next))continue;
                seen.set(next);
                int thing=game.objectAt(next);
                for(int item:items)if(thing==item)return next;
                if(game.passable(nx,ny))way.add(next);
            }
        }
        return -1;
    }
}
