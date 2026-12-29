package hu.crusoe.standalone;

import java.util.Arrays;

/**
 * Saved expansion state (stages 2-5): statistics, endgame goals, the
 * last dynamic-world event and an optional QA weather override.
 * Pure logic with strict encode/decode, like QuestManager; the block
 * only exists in CSV10 saves and only once it differs from defaults.
 * Statistics count from this build onward (old saves have no counters
 * to migrate, only provable milestones: day, quests, story flags).
 */
final class ExpansionState {
    static final int END_LIGHTHOUSE=1, END_RESCUE_SIGNAL=2, END_ENDLESS=4,
        END_SELF_SUFFICIENT=8, END_FOG_VISITED=16, END_TREASURE=32, SAILING_RAFT=64;
    static final int EVENT_NONE=0, EVENT_CRATE=1, EVENT_FRUIT=2, EVENT_BIRDS=3,
        EVENT_FISH=4, EVENT_WRECK=5, EVENT_SHELL=6, EVENT_BOTTLE=7, EVENT_SHIP=8;
    private static final int MAX_COUNT=10_000_000, LENGTH_3=40, LENGTH_4=LENGTH_3+Homestead.FIELDS, LENGTH_5=LENGTH_4+SeaLife.FIELDS,
        LENGTH_6=LENGTH_5+Nova.FIELDS;

    int pickups, crafts, eats, rests, sails, minigames, expeditions;
    int distanceHundredths, areasVisited; // bitmask: island/cove/reef/fog
    final long[] craftedUnique=new long[3]; // one bit per item id < 144
    int endgameFlags, lastEventDay, lastEventKind;
    int weatherOverride=-1; // QA only; -1 = follow the schedule
    int fishTrapDay;
    int rodCatches, sleepArea=-1, sleepTile=-1;
    /** How wet he is, 0 to 100, and the game hours his torch still burns (Exposure). */
    float wet, torch;
    /** The step of the guided first day, 0 without a guide (FirstDay). */
    int guide;
    /** Discoveries: chambers seen in the four caves (two bits each), emptied stashes, places on the map, flags, last visits. */
    int caves, stashes, placesKnown, findFlags;
    /** Arrows left in the opened bundle (Combat). */
    int arrows;
    /** Portions of rain in the collector and in the barrel, and water skins he has drunk up (WaterStore). */
    int collector, barrel, emptySkins;
    /** 1: the bed he took into the hut is a double one (CampRest). */
    int bigBed;
    final int[] caveDays=new int[Discoveries.CAVES];
    /** The parrot, the pen, the garden and the medals (Homestead names the fields). */
    final int[] home=new int[Homestead.FIELDS];
    /** The living sea, the canoe, the hut and the challenges (SeaLife, Canoe, Hut and Challenge name the fields). */
    final int[] sea=new int[SeaLife.FIELDS];
    /** The second expansion wave (Nova names the fields). */
    final int[] nova=new int[Nova.FIELDS];

    record Snapshot(int[] counters,long[] unique,int flags,int eventDay,int eventKind,int override,int trapDay,
                    int rodCatches,int sleepArea,int sleepTile,float wet,float torch,int guide,int[] finds,int arrows,int[] stores,int[] home,int[] sea,int[] nova) {}
    Snapshot snapshot(){
        return new Snapshot(new int[]{pickups,crafts,eats,rests,sails,minigames,
            expeditions,distanceHundredths,areasVisited},craftedUnique.clone(),
            endgameFlags,lastEventDay,lastEventKind,weatherOverride,fishTrapDay,rodCatches,sleepArea,sleepTile,wet,torch,guide,finds(),arrows,stores(),home.clone(),sea.clone(),nova.clone());
    }
    void restore(Snapshot s){
        pickups=s.counters()[0];crafts=s.counters()[1];eats=s.counters()[2];
        rests=s.counters()[3];sails=s.counters()[4];minigames=s.counters()[5];
        expeditions=s.counters()[6];distanceHundredths=s.counters()[7];
        areasVisited=s.counters()[8];
        System.arraycopy(s.unique(),0,craftedUnique,0,3);
        endgameFlags=s.flags();lastEventDay=s.eventDay();
        lastEventKind=s.eventKind();weatherOverride=s.override();fishTrapDay=s.trapDay();
        rodCatches=s.rodCatches();sleepArea=s.sleepArea();sleepTile=s.sleepTile();
        wet=s.wet();torch=s.torch();guide=s.guide();
        finds(s.finds(),0);arrows=s.arrows();stores(s.stores(),0);
        System.arraycopy(s.home(),0,home,0,home.length);
        System.arraycopy(s.sea(),0,sea,0,sea.length);
        System.arraycopy(s.nova(),0,nova,0,nova.length);
    }
    boolean isDefault(){
        Snapshot s=snapshot();
        for(int c:s.counters())if(c!=0)return false;
        for(long u:craftedUnique)if(u!=0)return false;
        return endgameFlags==0&&lastEventDay==0&&weatherOverride<0&&fishTrapDay==0&&rodCatches==0&&sleepArea<0&&!eventful()&&!settled()&&!sailed()&&!novaTouched();
    }
    /** Slots 27 to 34 of layout 3. */
    private int[] finds(){return new int[]{caves,stashes,placesKnown,findFlags,caveDays[0],caveDays[1],caveDays[2],caveDays[3]};}
    private void finds(int[] from,int at){
        caves=from[at];stashes=from[at+1];placesKnown=from[at+2];findFlags=from[at+3];
        System.arraycopy(from,at+4,caveDays,0,caveDays.length);
    }
    /** Slots 36 to 39. */
    private int[] stores(){return new int[]{collector,barrel,emptySkins,bigBed};}
    private void stores(int[] from,int at){collector=from[at];barrel=from[at+1];emptySkins=from[at+2];bigBed=from[at+3];}
    private static int clampCount(int value){return Math.max(0,Math.min(MAX_COUNT,value));}
    void countPickup(){pickups=clampCount(pickups+1);}
    void countCraft(int item){
        crafts=clampCount(crafts+1);
        if(item>=0&&item<144)craftedUnique[item/64]|=1L<<(item%64);
    }
    void countEat(){eats=clampCount(eats+1);}
    void countRest(){rests=clampCount(rests+1);}
    void countSail(){sails=clampCount(sails+1);}
    void countMinigame(){minigames=clampCount(minigames+1);}
    void countExpedition(){expeditions=clampCount(expeditions+1);}
    void addDistance(float tiles){
        if(Float.isFinite(tiles)&&tiles>0)
            distanceHundredths=clampCount(distanceHundredths+Math.round(tiles*100));
    }
    void visitArea(int areaId){if(areaId>=0&&areaId<4)areasVisited|=1<<areaId;}
    int uniqueCrafted(){int n=0;for(long u:craftedUnique)n+=Long.bitCount(u);return n;}
    int placesVisited(){return Integer.bitCount(areasVisited&15);}
    boolean endgame(int flag){return (endgameFlags&flag)!=0;}

    /** Layout 3 is only written while one of its own fields says something. */
    private boolean eventful(){return hundredths(wet)>0||hundredths(torch)>0||guide!=0||arrows!=0||(collector|barrel|emptySkins|bigBed)!=0||(caves|stashes|placesKnown|findFlags)!=0;}
    /** Layout 4, likewise. */
    private boolean settled(){for(int value:home)if(value!=0)return true;return false;}
    /** Layout 5, likewise. */
    private boolean sailed(){for(int value:sea)if(value!=0)return true;return false;}
    /** Layout 6, likewise. */
    private boolean novaTouched(){for(int value:nova)if(value!=0)return true;return false;}
    /** Whether the second wave has any state: the CSV13 save gate. */
    boolean novaActive(){return novaTouched();}
    private static int hundredths(float value){return Math.round(value*100);}

    int[] encode(){
        boolean nova=novaTouched(),sailed=nova||sailed(),settled=sailed||settled(),eventful=settled||eventful(),survivalState=eventful||rodCatches!=0||sleepArea>=0;
        int[] out=new int[nova?LENGTH_6:sailed?LENGTH_5:settled?LENGTH_4:eventful?LENGTH_3:survivalState?24:21];
        out[0]=nova?6:sailed?5:settled?4:eventful?3:survivalState?2:1;
        out[1]=pickups;out[2]=crafts;out[3]=eats;out[4]=rests;out[5]=sails;
        out[6]=minigames;out[7]=expeditions;out[8]=distanceHundredths;
        out[9]=areasVisited;out[10]=endgameFlags;out[11]=lastEventDay;
        out[12]=lastEventKind;out[13]=weatherOverride+1;
        for(int i=0;i<3;i++){out[14+i*2]=(int)craftedUnique[i];out[15+i*2]=(int)(craftedUnique[i]>>>32);}
        out[20]=fishTrapDay;
        if(survivalState){out[21]=rodCatches;out[22]=sleepArea;out[23]=sleepTile;}
        if(eventful){out[24]=hundredths(wet);out[25]=hundredths(torch);out[26]=guide;System.arraycopy(finds(),0,out,27,8);out[35]=arrows;System.arraycopy(stores(),0,out,36,4);}
        if(settled)System.arraycopy(home,0,out,LENGTH_3,home.length);
        if(sailed)System.arraycopy(sea,0,out,LENGTH_4,sea.length);
        if(nova)System.arraycopy(this.nova,0,out,LENGTH_5,this.nova.length);
        return out;
    }
    void decode(int[] data){
        boolean legacy=data.length==21&&data[0]==1;
        boolean nova=data.length==LENGTH_6&&data[0]==6;
        boolean sailed=nova||data.length==LENGTH_5&&data[0]==5,settled=data.length==LENGTH_4&&data[0]==4||sailed,eventful=data.length==LENGTH_3&&data[0]==3||settled;
        boolean extended=data.length==24&&data[0]==2||eventful;
        if(!legacy&&!extended)throw new IllegalArgumentException("expansion block");
        if(extended&&(data[21]<0||data[21]>=SurvivalRules.CATCHES_PER_ROD
                ||data[22]<-1||data[22]>3||data[23]<-1||data[23]>=180*180
                ||(data[22]==-1)!=(data[23]==-1)))
            throw new IllegalArgumentException("expansion survival");
        if(eventful){
            if(data[24]<0||data[24]>10_000||data[25]<0||data[25]>Exposure.TORCH_HOURS*100)
                throw new IllegalArgumentException("expansion exposure");
            if(data[26]<0||data[26]>FirstDay.STEPS)throw new IllegalArgumentException("expansion guide");
            if((data[27]&~0xff)!=0||(data[28]&~0x3f)!=0||(data[29]&~0x3ff)!=0||(data[30]&~7)!=0
                    ||data[31]<0||data[32]<0||data[33]<0||data[34]<0)
                throw new IllegalArgumentException("expansion finds");
            if(data[35]<0||data[35]>=Combat.SHOTS)throw new IllegalArgumentException("expansion arrows");
            // Four zeros in every save from before the water store.
            if(data[36]<0||data[36]>WaterStore.COLLECTOR_HOLDS||data[37]<0||data[37]>WaterStore.BARREL_HOLDS
                    ||data[38]<0||data[38]>GameEngine.MAX_ITEM_AMOUNT||data[39]<0||data[39]>1)
                throw new IllegalArgumentException("expansion stores");
        }
        if(settled&&!Homestead.valid(data,LENGTH_3))throw new IllegalArgumentException("expansion home");
        if(sailed&&!SeaLife.valid(Arrays.copyOfRange(data,LENGTH_4,LENGTH_5)))throw new IllegalArgumentException("expansion sea");
        if(nova&&!Nova.valid(Arrays.copyOfRange(data,LENGTH_5,LENGTH_6)))throw new IllegalArgumentException("expansion nova");
        for(int i=1;i<=8;i++)if(data[i]<0||data[i]>MAX_COUNT)
            throw new IllegalArgumentException("expansion counter");
        if(data[9]<0||data[9]>15)throw new IllegalArgumentException("expansion areas");
        if(data[10]<0||(data[10]&~127)!=0)throw new IllegalArgumentException("expansion endgame");
        if(data[11]<0||data[12]<0||data[12]>8)throw new IllegalArgumentException("expansion event");
        if(data[13]<0||data[13]>6)throw new IllegalArgumentException("expansion weather");
        pickups=data[1];crafts=data[2];eats=data[3];rests=data[4];sails=data[5];
        minigames=data[6];expeditions=data[7];distanceHundredths=data[8];
        areasVisited=data[9];endgameFlags=data[10];lastEventDay=data[11];
        lastEventKind=data[12];weatherOverride=data[13]-1;
        for(int i=0;i<3;i++)
            craftedUnique[i]=(data[14+i*2]&0xffffffffL)|((long)data[15+i*2]<<32);
        // Bits above the item catalog are never written by the encoder.
        if((craftedUnique[2]>>>16)!=0)throw new IllegalArgumentException("expansion unique");
        if(data[20]<0)throw new IllegalArgumentException("expansion trap");
        fishTrapDay=data[20];
        rodCatches=legacy?0:data[21];sleepArea=legacy?-1:data[22];sleepTile=legacy?-1:data[23];
        wet=eventful?data[24]/100f:0;torch=eventful?data[25]/100f:0;guide=eventful?data[26]:0;
        finds(eventful?data:new int[8],eventful?27:0);arrows=eventful?data[35]:0;stores(eventful?data:new int[4],eventful?36:0);
        for(int i=0;i<home.length;i++)home[i]=settled?data[LENGTH_3+i]:0;
        for(int i=0;i<sea.length;i++)sea[i]=sailed?data[LENGTH_4+i]:0;
        for(int i=0;i<this.nova.length;i++)this.nova[i]=nova?data[LENGTH_5+i]:0;
    }
    void reset(){restore(new ExpansionState().snapshot());}
    @Override public String toString(){return Arrays.toString(encode());}
}
