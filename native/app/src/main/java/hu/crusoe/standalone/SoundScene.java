package hu.crusoe.standalone;

import java.util.Random;

/**
 * Decides what is heard: reads the game, never changes it. The same rules
 * serve the 2D and the 3D view. No Android type, so tests can listen in.
 */
final class SoundScene {
    interface Out {
        /** One take of a short sound; pan -1 is left, rate 1 the recorded pitch, delay in seconds. */
        void play(String name,float gain,float pan,float rate,float delay);
        void loop(String name,float level,float pan);
        /** The piece that should be heard, or null for none. */
        void music(String piece);
    }
    enum Place { TITLE, WORLD, PANEL, HARVEST, DEAD }

    static final String[] LOOPS={"sea","surf","jungle","meadow","night","wind","rain","downpour","stream","fire"};
    private static final int REACH=11;
    private final Out out;
    private final Random random;
    /** The flat view shows its own, quicker walk. */
    boolean flat;
    private Place last=Place.TITLE;
    private String jingle;
    private GameEngine engine;
    private int area=-1;
    private float lastX,lastY,lastHealth;
    private boolean dead,wasAfloat,warned;
    // What surrounds Robinson, looked up four times a second.
    private float sea,seaSide,forest,fire,stream,fireSide,streamSide;
    private float look,stride,step=.5f,speed,paddle,call=4,birds=6,thunder=6,warn;
    // Music: a piece, then a long rest that belongs to the island.
    private String piece;
    private float playing,rest;
    private boolean home;
    private HarvestGame harvest;
    private int attempts,total,hits;
    private boolean flying,hooked,missed,dropping,finished,bite,landing;
    private int jumps,foundArrows;
    private Combat combat;
    private int squawks, leaps, cheers, pose;
    private int shots,struckBeasts,lost,blows;

    SoundScene(Out out,Random random){this.out=out;this.random=random;}

    static float smooth(float from,float to,float value){
        float t=Math.max(0,Math.min(1,(value-from)/(to-from)));
        return t*t*(3-2*t);
    }
    static float daylight(float hour){return smooth(4.8f,6.6f,hour)*(1-smooth(18.6f,20.2f,hour));}
    private float between(float from,float to){return from+random.nextFloat()*(to-from);}

    void frame(GameEngine e,Place place,float yaw,float dt){
        if(dt<=0)return;
        dt=Math.min(dt,.25f);
        if(place==Place.TITLE){title(dt);last=place;return;}
        boolean fresh=engine!=e||area!=e.areaId();
        if(fresh){
            // Loading a save or landing on another map is not a sound of its own.
            if(engine!=e)e.quests.heard.clear();
            engine=e;area=e.areaId();lastX=e.x;lastY=e.y;lastHealth=e.health;dead=e.isDead();
            wasAfloat=e.afloat();squawks=e.homestead.alarms;leaps=e.homestead.sea.splashes;cheers=e.homestead.challenge.cheers;look=0;speed=0;
        }
        look-=dt;
        if(look<=0){look=.25f;around(e,yaw);}
        shelter(e);
        ambience(e,place);
        boolean busy=!e.quests.heard.isEmpty();
        // Seen from the island the hand has a way to go first (Deed.java).
        events(e,place==Place.WORLD?e.deed.touch():0);
        if(!busy&&place==Place.PANEL&&last==Place.WORLD)out.play("ui_open",.8f,0,1,0);
        else if(!busy&&place==Place.WORLD&&last==Place.PANEL)out.play("ui_close",.7f,0,1,0);
        last=place;
        health(e,place);
        if(place==Place.HARVEST)harvest(e.harvest);else{harvest=null;}
        if(place==Place.WORLD){
            travel(e,dt);
            animals(e,yaw,dt);
            fight(e,yaw);
            sky(e,dt);
        }
        lastX=e.x;lastY=e.y;lastHealth=e.health;
        music(e,place,dt);
    }

    private void title(float dt){
        engine=null;harvest=null;
        if(!home){home=true;piece=null;rest=.8f;}
        for(String loop:LOOPS)out.loop(loop,loop.equals("sea")?.75f:loop.equals("meadow")?.35f:0,0);
        direct("theme",dt,9);
    }

    // ---- the background

    private void around(GameEngine e,float yaw){
        int px=(int)e.x,py=(int)e.y,trees=0;
        float water=0,side=0,nearest=99;
        fire=stream=0;
        for(int dy=-REACH;dy<=REACH;dy++)for(int dx=-REACH;dx<=REACH;dx++){
            int tx=px+dx,ty=py+dy;
            float far=(float)Math.hypot(tx+.5f-e.x,ty+.5f-e.y);
            if(far>REACH||tx<0||ty<0||tx>=e.mapSize()||ty>=e.mapSize())continue;
            if(isWater(e.mapTile(GameData.TERRAIN,tx,ty))){
                float weight=1/(1+far);
                nearest=Math.min(nearest,far);water+=weight;
                side+=weight*side(e,tx+.5f,ty+.5f,yaw);
            }
            if(far<7&&e.mapTile(GameData.DECOR,tx,ty)!=0)trees++;
            if(far<8&&e.objectAt(ty*180+tx)==16&&1-far/8>fire){fire=1-far/8;fireSide=side(e,tx+.5f,ty+.5f,yaw);}
        }
        // One pond is not the ocean: the amount of water counts as well.
        sea=smooth(REACH,.5f,nearest)*smooth(1,16,water);
        seaSide=water>0?side/water*.6f:0;
        forest=smooth(3,34,trees);
        if(e.inFog()){
            float far=(float)Math.hypot(FogIsland.SPRING_X+1-e.x,FogIsland.SPRING_Y+.5f-e.y);
            if(far<9){stream=1-far/9;streamSide=side(e,FogIsland.SPRING_X+1,FogIsland.SPRING_Y+.5f,yaw)*.6f;sea*=1-stream;}
        }
    }
    private static boolean isWater(int terrain){return terrain==5||terrain==6||terrain>=12&&terrain<=14;}
    /** Which ear a place belongs to, seen with the camera. */
    private static float side(GameEngine e,float x,float y,float yaw){
        float dx=x-e.x,dy=y-e.y,far=(float)Math.hypot(dx,dy);
        if(far<.8f)return 0;
        return (float)(dx*Math.cos(yaw)-dy*Math.sin(yaw))/far*Math.min(1,far/3)*.8f;
    }

    private void ambience(GameEngine e,Place place){
        int weather=e.weather();
        boolean storm=weather==WeatherSystem.STORM,rain=weather==WeatherSystem.RAIN;
        float day=daylight(e.hour),night=1-day,wet=storm?1:rain?.75f:0,dry=1-wet*.85f;
        float coast=e.afloat()?1:sea,wild=e.afloat()||e.inReef()?.55f:0;
        // A minigame is a place of its own; only the weather and the sea stay with it.
        float life=place==Place.HARVEST?.55f:1;
        if(storm)wild=1;else if(weather==WeatherSystem.CLOUDY||rain)wild=Math.max(wild,.3f);
        boolean gone=place==Place.DEAD;
        level("sea",gone?.4f:coast*(1-wild*.75f),e.afloat()?0:seaSide);
        level("surf",gone?0:coast*wild,e.afloat()?0:seaSide);
        level("jungle",gone?0:forest*day*dry*life,0);
        level("meadow",gone?0:(1-forest*.75f)*day*dry*(1-coast*.55f)*life*(weather==WeatherSystem.HEAT?1.25f:1),0);
        level("night",gone?0:night*dry*(.6f+.4f*forest)*(e.afloat()?.25f:1)*life,0);
        level("wind",gone?0:switch(weather){
            case WeatherSystem.STORM->1.15f;case WeatherSystem.CLOUDY->.4f;case WeatherSystem.RAIN->.35f;
            case WeatherSystem.FOG->.22f;default->e.afloat()?.3f:.1f;},0);
        level("rain",gone||!rain?0:.95f,0);
        level("downpour",gone||!storm?0:.9f,0);
        level("stream",gone?0:stream,streamSide);
        level("fire",gone?0:fire*(1-wet*.3f),fireSide*.7f);
    }
    private void level(String name,float level,float pan){
        level*=name.equals("rain")||name.equals("downpour")?roof:walls;
        out.loop(name,level<.02f?0:level,pan);
    }

    /** What of the world outside comes in: through the walls, and of the rain that drums on the roof itself. */
    private float walls=1,roof=1;
    private void shelter(GameEngine e){
        HutRoom room=e.homestead.room;
        if(e.finds.cave.inside()){walls=.2f;roof=.25f;}
        else if(room.inside()){walls=room.tent()?.55f:room.shutters()?room.shut()?.16f:.27f:room.shut()?.24f:.35f;roof=room.tent()?.8f:.55f;}
        else walls=roof=1;
    }

    // ---- his own way

    /** Distance of two steps in tiles, matching art/island/gait.js. */
    static float cycle(float tilesPerSecond, float run){
        float v=Math.max(.6f,Math.min(9.2f,tilesPerSecond*2.56f));
        float walkBeat=Math.max(1.25f+.42f*Math.min(v,3.6f),2*v*.51f/1.3f);
        float t=Math.max(0,Math.min(1,(v-6)/2.7f));
        float runBeat=3.05f+.7f*t*t*(3-2*t);
        return (2*v/(walkBeat+(runBeat-walkBeat)*run))/2.56f;
    }

    /** The part of a cycle a foot is on the ground, from the same file. */
    static float duty(float tilesPerSecond,float run){
        float v=tilesPerSecond*2.56f,walk=Math.max(.51f,Math.min(.62f,.64f-.035f*v));
        return walk+(Math.min(.38f,1.19f/(cycle(tilesPerSecond,1)*2.56f))-walk)*run;
    }

    private float runBlend,halt=1;

    private void travel(GameEngine e,float dt){
        CaveRoom cave=e.finds.cave;
        float way=cave.inside()?cave.walked():(float)Math.hypot(e.x-lastX,e.y-lastY);
        if(way>1.2f)way=0; // Placed by a save, a landing or a tide, not walked.
        // The 3D legs set off with one foot under him: from there the ear counts with them, and hears a foot when it lands.
        if(way>0&&halt>.09f){
            speed=Math.max(speed,Math.max(.6f/2.56f,.7f*way/dt));
            stride=duty(speed,e.running()?1:0);
        }
        halt=way>0?0:halt+dt;
        speed+=((way>0?way/dt:0)-speed)*(1-(float)Math.exp(-(way>0?9:12)*dt));
        runBlend+=((e.running()?1:0)-runBlend)*(1-(float)Math.exp(-15*dt));
        if(e.afloat()!=wasAfloat){
            wasAfloat=e.afloat();
            out.play("splash",.55f,0,between(.95f,1.1f),0);
            if(!wasAfloat)out.play("step_wood",.8f,0,1,.35f);
            paddle=.7f;
        }
        if(way<=0)return;
        if(e.afloat()){
            paddle-=dt;
            if(paddle<=0){paddle=between(1.25f,1.6f);step=-step;out.play("paddle",between(.75f,1),step*.7f,between(.92f,1.06f),0);}
            return;
        }
        if(flat){
            // In the picture a foot lands in the first and the fifth pose.
            int half=(int)(e.animation/4);
            if(half==pose)return;
            pose=half;
        }else{
            stride+=way/cycle(speed,runBlend)*2;
            if(stride<1)return;
            stride%=1;
        }
        step=-step;
        String ground=cave.inside()?"sand":awash(e)?"wade":ground(e,(int)e.x,(int)e.y);
        float gain=(.55f+.45f*Math.min(1,speed/2.8f))*between(.82f,1.05f);
        // Worn out he puts his feet down heavily and softly, and drags the other one after.
        boolean weary=e.energy<=0;
        if(weary)gain*=.72f;
        out.play("step_"+ground,gain,step*.16f,weary?between(.80f,.88f):between(.92f,1.07f),0);
        if(weary)out.play("step_"+ground,gain*.4f,-step*.16f,between(.68f,.74f),.5f*cycle(speed,0)/2/Math.max(.3f,speed));
        int weather=e.weather();
        if(!cave.inside()&&(weather==WeatherSystem.RAIN||weather==WeatherSystem.STORM)&&!ground.equals("wade")&&random.nextFloat()<.5f)
            out.play("step_water",gain*.35f,step*.16f,between(1,1.2f),0);
    }

    /** How far from the edge of the sea the waves still run up over the sand, in tiles. */
    private static final float WASH=.35f;
    /** Does he walk in the water, though the tile under him is land? The tidal flats lie under a film of it,
     *  and on the beach the waves wash over the sand next to the sea. */
    static boolean awash(GameEngine e){
        int terrain=e.mapTile(GameData.TERRAIN,(int)e.x,(int)e.y);
        if(e.inIsland()&&(IslandTrail.hasFootbridge((int)e.x,(int)e.y)||RopeBridges.crosses(e,(int)e.x,(int)e.y))||e.inReef()&&QuietReef.shortcutTile((int)e.x,(int)e.y))return false;
        if(terrain==4)return true;
        if(terrain!=0&&terrain!=8)return false;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            float x=e.x+dx*WASH,y=e.y+dy*WASH;
            if(x>=0&&y>=0&&x<e.mapSize()&&y<e.mapSize()&&isWater(e.mapTile(GameData.TERRAIN,(int)x,(int)y)))return true;
        }
        return false;
    }

    static String ground(GameEngine e,int x,int y){
        if(e.inIsland()&&(IslandTrail.hasFootbridge(x,y)||RopeBridges.crosses(e,x,y))||e.inReef()&&QuietReef.shortcutTile(x,y))return "wood";
        int terrain=e.mapTile(GameData.TERRAIN,x,y);
        if(isWater(terrain))return "wade";
        if(terrain==7||e.mapTile(GameData.ROCKS,x,y)>0)return "stone";
        if(terrain==0||terrain==4||terrain==8)return "sand";
        int trees=0;
        for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++)
            if(x+dx>=0&&y+dy>=0&&x+dx<e.mapSize()&&y+dy<e.mapSize()&&e.mapTile(GameData.DECOR,x+dx,y+dy)!=0)trees++;
        return trees>=5?"leaves":"grass";
    }

    // ---- the living island

    static String voice(int item){
        return switch(item){
            case 4->"goat";case 41->"crab";case 42->"alligator";case 43->"jaguar";case 44->"peccary";
            case 46->"porcupine";case 47,61->"turtle";case 48->"snake";case 49->"boa";
            case 51,62->"parrot";case 52->"gull";case 53,63->"pelican";case 55->"splash";
            default->null;
        };
    }
    private static boolean isBird(int item){return item>=51&&item<=53||item==62||item==63;}
    private static float pitch(int item){return switch(item){case 62->.74f;case 63->1.3f;case 61->1.25f;case 55->.8f;default->1;};}

    private void animals(GameEngine e,float yaw,float dt){
        call-=dt;warn-=dt;
        if(squawks!=e.homestead.alarms){
            // His own parrot sits right beside him.
            if(squawks<e.homestead.alarms){out.play("parrot",1,.2f,1.05f,0);call=Math.max(call,3);}
            squawks=e.homestead.alarms;
        }
        if(leaps!=e.homestead.sea.splashes){
            if(leaps<e.homestead.sea.splashes)out.play("splash",.6f*walls,.3f,1.1f,0);
            leaps=e.homestead.sea.splashes;
        }
        if(cheers!=e.homestead.challenge.cheers){
            if(cheers<e.homestead.challenge.cheers&&!"jingle_story".equals(jingle))jingle="jingle_quest";
            cheers=e.homestead.challenge.cheers;
        }
        int chosen=-1;float weight=0,threat=9;int hunter=-1;
        boolean speak=call<=0;
        boolean night=daylight(e.hour)<.3f;
        int range=speak?9:3;
        for(int dy=-range;dy<=range;dy++)for(int dx=-range;dx<=range;dx++){
            int tx=(int)e.x+dx,ty=(int)e.y+dy;
            if(tx<0||ty<0||tx>=e.mapSize()||ty>=e.mapSize())continue;
            int tile=ty*180+tx,item=e.objectAt(tile);
            if(voice(item)==null)continue;
            float far=(float)Math.hypot(tx+.5f-e.x,ty+.5f-e.y);
            if(GameEngine.animalThreat(item)!=null&&far<threat){threat=far;hunter=tile;}
            if(!speak||far>9||night&&isBird(item))continue;
            float w=1/(1+far);weight+=w;
            if(random.nextFloat()*weight<w)chosen=tile;
        }
        if(hunter>=0&&threat<3.4f&&warn<=0&&!e.afloat()){
            // The dangerous ones announce themselves before they reach him.
            warn=between(5,8);call=Math.max(call,2.5f);
            cry(e,hunter,yaw,1);
        }else if(speak){
            call=between(7,17);
            if(chosen>=0)cry(e,chosen,yaw,.8f);
        }
    }
    private void cry(GameEngine e,int tile,float yaw,float gain){
        int item=e.objectAt(tile);
        float x=tile%180+.5f,y=tile/180+.5f,far=(float)Math.hypot(x-e.x,y-e.y);
        out.play(voice(item),walls*gain*(float)Math.pow(Math.max(0,1-far/11),1.2),side(e,x,y,yaw),pitch(item)*between(.93f,1.07f),0);
    }

    private void sky(GameEngine e,float dt){
        int weather=e.weather();
        birds-=dt;thunder-=dt;
        boolean storm=weather==WeatherSystem.STORM;
        if(storm&&thunder>21)thunder=between(2,8); // The first clap tells that it has begun.
        if(birds<=0){
            birds=between(7,19);
            float day=daylight(e.hour),pan=between(-.9f,.9f),gain=walls*between(.35f,.85f);
            boolean dusk=day>.02f&&day<.98f;
            if(storm)birds=12;
            else if(day<.35f){
                if(forest>.12f||sea>.25f)out.play("call_frog",gain,pan,between(.85f,1.15f),0);
                if(random.nextBoolean())out.play("call_frog",gain*.8f,pan+.15f,between(.85f,1.15f),between(.5f,1.1f));
            }else if(dusk&&forest>.3f&&random.nextFloat()<.5f)out.play("call_howler",gain,pan,between(.9f,1.05f),0);
            else if(e.afloat()||sea>.45f&&random.nextFloat()<.55f)out.play("gull",gain*.5f,pan,between(.95f,1.05f),0);
            else if(forest>.1f||random.nextFloat()<.4f)out.play("call_bird",gain,pan,between(.9f,1.08f),0);
        }
        if(thunder<=0){
            boolean close=storm&&random.nextFloat()<.3f;
            thunder=storm?between(8,21):between(35,80);
            if(storm||weather==WeatherSystem.RAIN&&random.nextFloat()<.6f)
                out.play(close?"thunder_near":"thunder_far",walls*(close?1:between(.6f,1)),between(-.5f,.5f),between(.88f,1.04f),0);
        }
    }

    // ---- what he does and what happens to him

    private void events(GameEngine e,float wait){
        QuestManager.Heard heard;
        while((heard=e.quests.heard.poll())!=null){
            int item=heard.item();
            switch(heard.event()){
                case QuestManager.EV_PICKUP->{
                    boolean blast=item>=0&&e.data.items[item].attributes[0]==92;
                    if(blast)out.play("thunder_near",.7f,0,1.3f,wait);
                    work(gathering(e,item),blast?wait+.5f:wait);
                }
                // Over the fire it sizzles at once, not only when he takes it off.
                case QuestManager.EV_CRAFT->{work(making(item),Kitchen.isCooked(item)?0:wait);jingle="jingle_craft";}
                case QuestManager.EV_EAT->out.play(isDrink(e,item)?"drink":"eat",1,0,between(.95f,1.05f),wait);
                case QuestManager.EV_REST->out.play("rest",.9f,0,1,.1f);
                case QuestManager.EV_COVE,QuestManager.EV_REEF,QuestManager.EV_FOG,QuestManager.EV_STORY,QuestManager.EV_ENDGAME->
                    jingle="jingle_story";
                case QuestManager.EV_DAILY,QuestManager.HEARD_DONE->{if(!"jingle_story".equals(jingle))jingle="jingle_quest";}
                default->{}
            }
        }
        // One tune at a time: the greatest of the things that happened together.
        if(jingle!=null){out.play(jingle,.8f,0,1,jingle.equals("jingle_craft")?1.1f:.3f);jingle=null;}
        // The rising tide and an empty stomach call for attention once.
        boolean danger=!e.survivalWarning().isEmpty()||e.inCove()&&!e.afloat()&&DriftwoodCove.floodSoon(e.hour)
            &&DriftwoodCove.ford((int)e.x,(int)e.y);
        if(danger&&!warned&&!e.isDead())out.play("jingle_warn",.8f,0,1,.1f);
        warned=danger;
    }

    /** Longer jobs are heard as the few strokes they take. */
    private void work(String name,float wait){
        int strokes=switch(name){case "chop"->3;case "saw","hammer"->2;default->1;};
        float beat=name.equals("chop")?.43f:.8f;
        for(int i=0;i<strokes;i++)out.play(name,i==0?1:.9f,0,between(.95f,1.05f),wait+i*beat);
        if(name.equals("chop"))out.play("wood_crack",.8f,0,1,wait+strokes*beat);
    }

    static boolean isDrink(GameEngine e,int item){
        return item>=0&&e.data.items[item].attributes[4]>=20&&e.data.items[item].attributes[4]>e.data.items[item].attributes[3];
    }
    static String gathering(GameEngine e,int item){
        int tool=item>=0?e.data.items[item].attributes[0]:-1;
        if(item==37)tool=0;
        if(tool==5)return "chop";
        if(tool==78)return "saw";
        if(tool==76||tool==96||tool==97)return "pick_leaves";
        return switch(item){
            case 3,13,20,21,22,46,64,65,66,67,68,70,71,72,73,74,76,77,78,79,80,87,89,92,96,97,140,142->"pick_stone";
            case 8,11,14,36,37,38,50,81,82,83,1->"pick_wood";
            case 6,7,24,26,35,39,98,120,121,122->"pick_leaves";
            case ExpansionCatalog.RAINWATER->"fish_bite";
            case ExpansionCatalog.TREASURE->"build";
            case 2,40,56,57,58,59->"fish_catch";
            default->voice(item)!=null?"flutter":"pick_soft";
        };
    }
    static String making(int item){
        if(item>=99&&item<=114)return "sew";
        return switch(item){
            case 12,54,60,91,115,116,118,132,136->"sew";
            case 16->"fire_light";
            case 87,88->"clay";
            case 123,125,127->"fire_light";
            case 144,145,146,147,148,149,150,151,152,153,154,155,156,157,158,159->"fire_light"; // Kitchen
            case ExpansionCatalog.TORCH->"pick_wood";
            case 124,128->"pick_leaves";
            case 9,10,15,19,34,82,85,94,117,129,130,131,133,137,138->"build";
            case 11,37->"saw";
            default->"hammer";
        };
    }

    private void health(GameEngine e,Place place){
        if(e.isDead()){
            if(!dead){out.play("hurt",.9f,0,.92f,0);out.play("jingle_death",.9f,0,1,.5f);}
            dead=true;
            return;
        }
        dead=false;
        if(lastHealth-e.health<4||place==Place.PANEL&&lastHealth-e.health<9)return;
        out.play("hurt",1,0,between(.95f,1.05f),.08f);
        for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++){
            int tx=(int)e.x+dx,ty=(int)e.y+dy;
            if(tx<0||ty<0||tx>=e.mapSize()||ty>=e.mapSize())continue;
            int item=e.objectAt(ty*180+tx);
            if(GameEngine.animalThreat(item)==null)continue;
            out.play(voice(item),1,dx*.2f,between(.95f,1.05f),0);warn=4;
            return;
        }
    }

    private void harvest(HarvestGame game){
        if(game==null)return;
        if(game!=harvest){
            harvest=game;attempts=game.attempts;total=game.total;hits=0;
            flying=game.flying;hooked=game.hooked;missed=game.missedHook;dropping=false;finished=game.finished;bite=false;jumps=game.jumps;landing=false;
            if(game.tool==HarvestGame.ROD)out.play("cast",1,.1f,1,.15f);
            return;
        }
        int struck=0;
        for(int hit:game.nutHits)struck+=hit;
        boolean scored=game.total>total,biting=game.tool==HarvestGame.ROD&&game.phase==HarvestGame.BITE;
        if(game.attempts>attempts)out.play(game.tool==HarvestGame.NET?"net":"throw",1,-.1f,between(.96f,1.05f),0);
        if(game.tool==HarvestGame.COCONUT){
            if(scored)out.play("coconut_fall",1,.1f,between(.95f,1.05f),0);
            else if(struck>hits)out.play("coconut_hit",1,.1f,between(.96f,1.04f),0);
            else if(flying&&!game.flying&&!scored)out.play("hit_ground",.6f,.2f,1,0);
        }else if(game.tool==HarvestGame.NET){
            if(game.landed()&&!dropping)out.play("cast",.7f,0,.8f,0);
            if(scored)out.play("fish_catch",.9f,0,between(.95f,1.1f),.1f);
        }
        if(biting&&!bite)out.play("fish_bite",1,0,1,0);
        if(game.jumps>jumps)out.play("fish_bite",.9f,.2f*game.run(),1.15f,0);
        if(game.phase==HarvestGame.LAND&&!landing)out.play("fish_catch",1,0,1,0);
        if(game.hooked&&!hooked)out.play("fish_catch",.6f,0,1.2f,0);
        if(game.missedHook&&!missed)out.play("fish_bite",.5f,0,.8f,0);
        if(game.finished&&!finished){
            if(game.won){
                out.play("jingle_craft",.9f,0,1,.5f);
            }else out.play("ui_no",1,0,.8f,.3f);
        }
        attempts=game.attempts;total=game.total;hits=struck;bite=biting;jumps=game.jumps;landing=game.phase==HarvestGame.LAND;
        flying=game.flying;hooked=game.hooked;missed=game.missedHook;dropping=game.landed();finished=game.finished;
    }

    /** Bow, arrow and blows of a fight in the world (Combat). */
    private void fight(GameEngine e,float yaw){
        Combat fight=e.combat;
        if(fight!=combat){combat=fight;shots=fight.shots;struckBeasts=fight.hits;lost=fight.misses;blows=fight.blows;foundArrows=fight.found;return;}
        float side=fight.shots+fight.hits+fight.misses==0?0:side(e,fight.toX,fight.toY,yaw);
        if(fight.shots>shots)out.play("bow",1,0,between(.96f,1.05f),0);
        if(fight.hits>struckBeasts)out.play("hit_target",1,side,between(.95f,1.05f),0);
        if(fight.misses>lost)out.play("hit_ground",.9f,side,.95f,0);
        if(fight.found>foundArrows)out.play("pick_wood",.8f,0,1.2f,0);
        foundArrows=fight.found;
        if(fight.blows>blows){
            out.play("throw",1,0,between(.8f,.9f),0);
            out.play("hit_target",.8f,side(e,e.x+fight.swingX,e.y+fight.swingY,yaw),between(1.05f,1.15f),.09f);
        }
        shots=fight.shots;struckBeasts=fight.hits;lost=fight.misses;blows=fight.blows;
    }

    // ---- music

    void playNow(){rest=0;}

    /** Seconds of a piece, a little more than the recording. */
    static float length(String piece){return switch(piece){case "theme"->72;case "morning"->66;case "jungle"->74;default->80;};}

    private void music(GameEngine e,Place place,float dt){
        if(place==Place.DEAD||e.isDead()||e.weather()==WeatherSystem.STORM){
            if(piece!=null){piece=null;rest=30;}
            out.music(null);
            return;
        }
        // Leaving the title screen ends its music instead of dragging it along.
        if(home){home=false;piece=null;rest=between(14,24);}
        float day=daylight(e.hour);
        direct(day<.4f?"campfire":e.inReef()||e.afloat()?"theme":forest>.45f||e.inFog()?"jungle":"morning",dt,between(55,110));
    }
    private void direct(String wish,float dt,float pause){
        if(piece==null){
            rest-=dt;
            if(rest<=0){piece=wish;playing=length(wish);}
        }else{
            playing-=dt;
            if(playing<=0){piece=null;rest=pause;}
        }
        out.music(piece);
    }
}
