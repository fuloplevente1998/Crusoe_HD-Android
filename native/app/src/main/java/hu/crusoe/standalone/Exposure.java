package hu.crusoe.standalone;

import java.io.IOException;

/**
 * What the night and the weather do to Crusoe: rain soaks him, a fire dries
 * him, the dark slows him down without a light, and wet clothes on a cold
 * night wear him out. Nothing here can kill: the cold stops at COLD_FLOOR.
 * How wet he is and how long his torch still burns live in ExpansionState.
 */
final class Exposure {
    static final int BRANCH=8, DRY_GRASS=7, HUT=10;
    static final float SOAKED=50, COLD_FLOOR=20, TORCH_HOURS=6, DARK_PACE=.8f;
    /** Tiles around a campfire: what it warms, what it lights, where no big cat comes. */
    static final float WARM=2.6f, LIT=4.2f;
    static final int GUARDED=3;
    private static final float LOOK=.25f;

    private final GameEngine game;
    private float sinceLook=LOOK, fire=99;
    private boolean covered;
    private int lookedAt=-1;
    private boolean begun, toldDark, toldWet, toldCold, toldIll;
    /** Whole points of illness move in the Nova block; the fraction gathers here. */
    private float illProgress;
    /** Other messages come first: a warning about the tide must not vanish under this. */
    private int heard=-1;
    private float quiet;
    private static final float PATIENCE=5;

    Exposure(GameEngine game){this.game=game;}

    /** 0 by day, 1 in the middle of the night, with an hour of dusk and dawn. */
    static float darkness(float hour){
        float evening=hour<12?0:Math.max(0,Math.min(1,hour-19));
        float morning=hour>=12?0:Math.max(0,Math.min(1,5.5f-hour));
        return Math.max(evening,morning);
    }
    boolean dark(){return darkness(game.hour)>.6f;}

    /** The fire and the roof he stands by. Nothing moves them, so four looks a second do. */
    private void look(){
        int px=(int)game.x,py=(int)game.y,size=game.mapSize();
        sinceLook=0;lookedAt=py*180+px;fire=99;covered=false;
        for(int y=Math.max(0,py-5);y<=Math.min(size-1,py+5);y++)
            for(int x=Math.max(0,px-5);x<=Math.min(size-1,px+5);x++){
                int item=game.objectAt(y*180+x);
                boolean friend=game.inIsland()&&game.homestead.friday.fire(y*180+x);
                if(item<0&&!friend)continue;
                float away=(float)Math.hypot(x+.5f-game.x,y+.5f-game.y);
                if(friend||item==GameEngine.CAMPFIRE_ITEM)fire=Math.min(fire,away);
                else if(away<=1.9f&&roof(item))covered=true;
            }
    }
    private void see(){if(sinceLook>=LOOK||lookedAt!=(int)game.y*180+(int)game.x)look();}
    static boolean roof(int item){
        return item==GameEngine.TENT_ITEM||item==HUT||item==ExpansionCatalog.SHELTER;
    }
    /** Whether the last notice has been there long enough to be read. */
    boolean quiet(){return quiet>=PATIENCE;}
    boolean byFire(){see();return !game.afloat()&&fire<=WARM;}
    boolean sheltered(){see();return !game.afloat()&&(covered||game.finds.cave.inside());}
    boolean firelit(){see();return fire<=LIT;}

    static final int NO_LIGHT=0, LANTERN=1, TORCH=2;
    /** What he holds up in the dark. The torch comes first, so it is seen burning down. */
    int lamp(){
        if(game.isDead())return NO_LIGHT;
        if(burning())return TORCH;
        if(darkness(game.hour)<=0&&!game.finds.cave.inside())return NO_LIGHT;
        return hasLantern()?LANTERN:NO_LIGHT;
    }
    private boolean hasLantern(){
        return game.inventory[ExpansionCatalog.LANTERN]>0||game.inventory[ExpansionCatalog.NAV_KIT]>0
            ||game.inventory[ExpansionCatalog.EXPEDITION_PACK]>0;
    }
    /** He has a torch that still has hours in it, burning or put out. */
    boolean hasTorch(){return game.expansion.torch>0;}
    boolean burning(){return hasTorch()&&(game.expansion.findFlags&Discoveries.TORCH_OUT)==0;}
    /** Something he can light his way with, though the torch may be out just now. */
    boolean hasLight(){return hasTorch()||hasLantern();}
    private void burn(boolean on){
        if(on)game.expansion.findFlags&=~Discoveries.TORCH_OUT;
        else game.expansion.findFlags|=Discoveries.TORCH_OUT;
    }
    /** Puts it out and saves what is left of it, or lights it again: the ember in its head lives on. */
    void switchTorch(){
        if(!hasTorch()||game.isDead())return;
        burn(!burning());
        game.say(burning()?"Újra ég a fáklyád.":"Eloltottad a fáklyát. Így nem fogy, bármikor újra meggyújthatod.");
    }
    /** Where he cannot do without: at the mouth of a cave he lights the torch by himself. */
    void needLight(){if(hasTorch()&&!hasLantern())burn(true);}
    /** The light of the lighthouse falls on all of Fog Island. */
    boolean canSee(){return !dark()||lamp()!=NO_LIGHT||firelit()||game.inFog()&&game.story.beaconLit();}
    /** He feels his way in the dark. On the water nothing is in his way. */
    float pace(){return game.afloat()||canSee()||StarWatch.guides(game)?1:DARK_PACE;}

    boolean soaked(){return game.expansion.wet>=SOAKED;}
    /** How much of the cold his clothes let through. */
    float chill(){return Clothes.chill(game);}
    /** How ill he is, 0 to 100: it lives in the Nova block, beside the wet and the torch. */
    int illness(){return game.expansion.nova[Nova.ILL];}
    boolean ill(){return illness()>=30;}
    /** A tea, a sting, a cure: whole points, at once. */
    void changeIllness(int points){
        game.expansion.nova[Nova.ILL]=Math.max(0,Math.min(100,illness()+points));
    }
    /** Slow work of the weather: soaked and freezing he falls ill, dry and warm he recovers. */
    private void illnessDrift(float dt){
        float rate=0;
        if(cold())rate=.25f;
        else if(soaked())rate=.05f;
        else if(byFire())rate=-.4f;
        else if(game.expansion.wet<20)rate=-.15f;
        if(rate==0)return;
        illProgress+=rate*dt;
        if(illProgress>=1){changeIllness(1);illProgress-=1;}
        else if(illProgress<=-1){changeIllness(-1);illProgress+=1;}
    }
    boolean cold(){
        return soaked()&&(dark()||game.weather()==WeatherSystem.STORM)&&!byFire()&&!sheltered()&&chill()>0;
    }
    float energyFactor(){
        float factor=soaked()?1.6f:1;
        if(illness()>=60)factor*=1.6f;
        else if(ill())factor*=1.3f;
        return factor;
    }

    static boolean raining(int weather){return weather==WeatherSystem.RAIN||weather==WeatherSystem.STORM;}
    /** Change of wetness per second. Every piece of clothing keeps some of the rain off. */
    private float soak(int weather){
        boolean rain=raining(weather);
        if(byFire())return rain&&!sheltered()?-3:-6;
        if(sheltered())return -1.7f;
        if(rain)return (weather==WeatherSystem.STORM?2.5f:1.4f)*Clothes.wetting(game);
        if(dark())return -.5f;
        return weather==WeatherSystem.HEAT?-2.8f:weather==WeatherSystem.SUNNY?-1.7f:-.9f;
    }

    void update(float dt){
        sinceLook+=dt;
        ExpansionState state=game.expansion;
        int weather=game.weather();
        if(state.wet>0||raining(weather))state.wet=Math.max(0,Math.min(100,state.wet+soak(weather)*dt));
        if(burning()){
            state.torch=Math.max(0,state.torch-dt/18*(raining(weather)&&!sheltered()?3:1));
            // The next one from the satchel must not wait until something else has been read.
            boolean spare=game.inventory[ExpansionCatalog.TORCH]>0;
            if(state.torch==0&&(dark()||game.finds.cave.inside())&&(spare||quiet>=PATIENCE))
                game.say(spare?"Kialudt a fáklyád. Van még a tarisznyádban: a Fáklya gombbal meggyújthatod a következőt."
                    :"Kialudt a fáklyád. Egy ágból és egy száraz fűből bárhol készíthetsz másikat.");
        }
        boolean freezing=cold();
        if(freezing&&game.health>COLD_FLOOR)game.health=Math.max(COLD_FLOOR,game.health-.12f*chill()*dt);
        illnessDrift(dt);
        // Illness wears him out but, like the cold, it cannot kill by itself.
        if(illness()>=70&&game.health>COLD_FLOOR)game.health=Math.max(COLD_FLOOR,game.health-.05f*dt);
        if(heard!=game.noticeRevision){heard=game.noticeRevision;quiet=0;}
        else quiet+=dt;
        tell(freezing);
    }
    /** Each warning comes once, and again only after things have got better. */
    private void tell(boolean freezing){
        // A game loaded at midnight has nothing new to tell.
        if(!begun){begun=true;toldDark=dark();toldWet=soaked();}
        if(!dark())toldDark=false;
        if(game.expansion.wet<20)toldWet=toldCold=false;
        if(illness()<15)toldIll=false;
        if(quiet<PATIENCE)return;
        if(ill()&&!toldIll){
            toldIll=true;
            game.say("Köhögsz és reszketsz: megfáztál, és hamarabb elfáradsz. A gyógytea segít, mézzel még inkább.");
            return;
        }
        if(dark()&&!toldDark&&!game.afloat()){
            toldDark=true;
            if(pace()<1)game.say("Besötétedett. Fény nélkül lassabban haladsz: maradj tűz mellett, vagy vigyél fáklyát, lámpást.");
        }else if(freezing&&!toldCold){
            toldCold=toldWet=true;
            game.say("Vizes ruhában fázol, és gyengülsz. Keress tüzet vagy menedéket!");
        }else if(!toldWet&&soaked()){
            toldWet=true;
            game.say("Átáztál, hamarabb elfáradsz. Tűz mellett gyorsan megszáradsz, sátor vagy tető alatt nem ázol tovább.");
        }
    }
    /** Behind the weather in the status panel: the one thing that matters most now. */
    String status(){
        String state=cold()?"fázol":ill()?"beteg vagy":soaked()?"átáztál":!canSee()?"sötét van"
            :byFire()&&(dark()||game.expansion.wet>0)?"tűz melegít":"";
        // There is no sunshine at night.
        String sky=game.weather()==WeatherSystem.SUNNY&&dark()?"Csillagos ég":game.weatherName();
        return state.isEmpty()?sky:sky+" · "+state;
    }

    /** Jaguars and alligators keep out of the light of a campfire. */
    boolean guarded(int x,int y){
        int size=game.mapSize();
        for(int row=Math.max(0,y-GUARDED);row<=Math.min(size-1,y+GUARDED);row++)
            for(int col=Math.max(0,x-GUARDED);col<=Math.min(size-1,x+GUARDED);col++)
                if(game.objectAt(row*180+col)==GameEngine.CAMPFIRE_ITEM||game.inIsland()&&game.homestead.friday.fire(row*180+col))return true;
        return false;
    }
    static boolean fearsFire(int item){return item==42||item==43;}

    /** A long sleep: dry by a fire or under a roof, wet to the skin in the open rain. */
    void slept(int tile,boolean rained){
        look();
        if(byFire()||sheltered()||roof(game.objectAt(tile)))game.expansion.wet=0;
        else game.expansion.wet=rained?100:Math.max(0,game.expansion.wet-60);
        if(burning())game.expansion.torch=0;
        // A dry night cures, one in the rain does the opposite.
        if(game.expansion.wet<20)changeIllness(-30);
        else if(soaked())changeIllness(10);
    }
    /** He sleeps badly in wet clothes. */
    float restFactor(int tile){
        look();
        return soaked()&&!byFire()&&!roof(game.objectAt(tile))?.8f:1;
    }

    private boolean needsTorch(){return !game.isDead()&&!game.afloat()&&game.expansion.torch<1;}
    /** One from the satchel burns anywhere on foot, once the last one is as good as gone. */
    boolean canLightCarried(){return needsTorch()&&game.inventory[ExpansionCatalog.TORCH]>0;}
    private boolean canBindOne(){return byFire()&&game.inventory[BRANCH]>0&&game.inventory[DRY_GRASS]>0;}
    /**
     * The button: from the late afternoon on, for a dark cave or for its smoke at a hive, while no torch burns. Without one in
     * the satchel a campfire, a branch and dry grass do as well.
     */
    boolean canLightTorch(){
        boolean carried=canLightCarried();
        boolean bees=carried&&game.wave.hive()>=0;
        return needsTorch()&&(game.inventory[ExpansionCatalog.LANTERN]==0||bees)&&(carried||canBindOne())
            &&(bees||game.hour>=17||game.hour<5||game.finds.wantsTorch()
                ||carried&&(dark()||game.finds.cave.inside()||game.finds.nearCave()>=0));
    }
    String lightTorch(GameEngine.SaveCommit save)throws IOException {
        boolean carried=canLightCarried();
        if(!carried&&!canLightTorch())return "Fáklyához egy ág és egy száraz fű kell.";
        float before=game.expansion.torch;
        int flags=game.expansion.findFlags;
        int[] bag=game.inventory.clone();
        if(carried)game.inventory[ExpansionCatalog.TORCH]--;
        else{game.inventory[BRANCH]--;game.inventory[DRY_GRASS]--;}
        game.expansion.torch=TORCH_HOURS;burn(true);
        try {
            save.commit();
        }catch(IOException e){
            System.arraycopy(bag,0,game.inventory,0,bag.length);
            game.expansion.torch=before;game.expansion.findFlags=flags;
            throw e;
        }
        String result="Fáklyát gyújtottál. Hat játékórán át világít, esőben hamarabb elalszik. A gombjával el is olthatod.";
        game.say(result);
        return result;
    }
}
