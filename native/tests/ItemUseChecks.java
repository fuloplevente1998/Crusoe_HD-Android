package hu.crusoe.standalone;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;

/** Every thing is good for something: what the things promise is what they do. */
public final class ItemUseChecks {
    private static int checks;
    private static GameData data;
    private static final Set<String> told=new LinkedHashSet<>();
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static String hear(String text){told.add(text);return text;}
    private static GameEngine game(){
        GameEngine e=new GameEngine(data);
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        return e;
    }
    /** Sets a thing on a free tile beside him. */
    private static int put(GameEngine e,int item){
        for(int tile:e.buildingSites()){
            e.currentObjects()[tile]=(byte)(item+1);e.selected=tile;
            return tile;
        }
        throw new AssertionError("no room for "+item);
    }

    private static void promises()throws Exception{
        // The kit holds the compass and the map, so the ship can still be built.
        GameEngine e=game();
        GameData.Recipe ship=data.recipe(GameEngine.PIRATE_SHIP);
        for(int[] p:ship.ingredients)e.inventory[p[0]]=p[1];
        for(int[] p:ship.tools)e.inventory[p[0]]=Math.max(e.inventory[p[0]],p[1]);
        put(e,ship.context);
        check(e.missing(ship).isEmpty(),"everything for the ship: "+e.missing(ship));
        e.inventory[23]=e.inventory[80]=0;
        check(e.missing(ship).contains("Iránytű")&&e.missing(ship).contains("Térkép"),"both are missed: "+e.missing(ship));
        e.inventory[ExpansionCatalog.NAV_KIT]=1;
        check(e.missing(ship).isEmpty(),"the kit stands in for both: "+e.missing(ship));
        check(e.toolAmount(23)==1&&e.toolAmount(22)==1&&e.toolAmount(5)>=0,"only these two");
        GameData.Recipe kit=data.recipe(ExpansionCatalog.NAV_KIT);
        check(e.missing(kit).contains("Iránytű"),"a second kit needs its own compass");

        // A broken crate leaves what it held, and both can be picked up by hand.
        GameEngine d=game();
        do d.day++;while(1+(int)Math.floorMod(d.day*1103515245L+12345,8)!=ExpansionState.EVENT_CRATE);
        List<Integer> before=new ArrayList<>();
        for(int i=0;i<d.objects.length;i++)before.add((int)d.objects[i]);
        DawnEvents.arrive(d);hear(d.notice);
        List<Integer> came=new ArrayList<>();
        for(int i=0;i<d.objects.length;i++)if(d.objects[i]!=before.get(i))came.add(i);
        check(came.size()==2,"two things: "+came);
        for(int tile:came){
            int id=d.objectAt(tile),had=d.inventory[id];
            check(id==Homestead.ROPE||id==37,"a rope and a plank, no barrel");
            d.x=tile%180+.5f;d.y=tile/180+.5f;d.selected=tile;
            check(d.interact().startsWith("+1 ")&&d.inventory[id]==had+1,"by hand: "+id);
        }

        // Nobody shoots a shark.
        GameEngine s=game();
        int shark=put(s,GameEngine.SHARK_ITEM);
        check(hear(s.interact()).contains("Maradj távol")&&s.objectAt(shark)==GameEngine.SHARK_ITEM,"keep away");
        check(CampActions.label(s,shark,-1)!=null,"the button is there");

        // The treasure promises what it gives, and is remembered on the shelf.
        GameEngine t=game();
        put(t,ExpansionCatalog.TREASURE);
        check(Keepsakes.of(t.homestead.medals)==0,"no chest yet");
        int compass=t.inventory[80];
        String found=hear(t.interact());
        check(found.contains("Kincsesláda")&&!found.contains("iránytű")&&t.inventory[80]==compass,"no compass is promised: "+found);
        check(Keepsakes.of(t.homestead.medals)==Keepsakes.CHEST,"the chest is on the shelf");
    }

    private static final int COLLECTOR=ExpansionCatalog.RAIN_COLLECTOR, SKIN=ExpansionCatalog.WATER_SKIN, RAIN=ExpansionCatalog.RAINWATER;
    private static void stand(GameEngine e,int beside){
        for(int step:new int[]{180,-180,1,-1})if(e.passable((beside+step)%180,(beside+step)/180)){
            e.x=(beside+step)%180+.5f;e.y=(beside+step)/180+.5f;e.selected=beside;return;
        }
        throw new AssertionError("cannot stand there");
    }
    private static boolean fails(Act act)throws Exception{
        try{act.now(()->{throw new IOException("full");});return false;}catch(IOException expected){return true;}
    }
    private interface Act{void now(GameEngine.SaveCommit save)throws IOException;}

    private static void water()throws Exception{
        GameEngine e=game();
        e.hour=8.2f;e.expansion.weatherOverride=WeatherSystem.RAIN;
        e.advanceTime(3);
        check(e.expansion.collector==0,"no collector, no water");
        int collector=put(e,COLLECTOR);
        e.advanceTime(.5f);check(e.expansion.collector==0,"not a full hour yet");
        e.advanceTime(.5f);check(e.expansion.collector==1,"a portion an hour");
        for(int i=0;i<200;i++)e.advanceTime(.01f);
        check(e.expansion.collector==3,"in small steps the same: "+e.expansion.collector);
        e.advanceTime(8);check(e.expansion.collector==5&&e.expansion.barrel==0,"five, the rest is lost");
        int barrel=put(e,WaterStore.BARREL);
        e.advanceTime(2);check(e.expansion.collector==5&&e.expansion.barrel==2,"the rest runs into the barrel");
        e.expansion.weatherOverride=WeatherSystem.STORM;
        e.advanceTime(48);check(e.expansion.barrel==20,"twenty at most");
        e.expansion.weatherOverride=WeatherSystem.HEAT;
        e.advanceTime(48);check(e.expansion.collector==5&&e.expansion.barrel==20,"it does not dry out");
        // The schedule of the sky is followed hour by hour through the night.
        GameEngine n=game();put(n,COLLECTOR);put(n,WaterStore.BARREL);
        n.expansion.weatherOverride=-1;
        for(int day=2;day<40;day++){
            n.day=day;n.hour=22;n.expansion.collector=n.expansion.barrel=0;
            int wet=0;
            for(int h=22;h<30;h++){int sky=WeatherSystem.scheduled(day+h/24,WeatherSystem.blockOf(h%24));if(sky==WeatherSystem.RAIN||sky==WeatherSystem.STORM)wet++;}
            n.advanceTime(8);
            check(n.expansion.collector+n.expansion.barrel==wet&&n.expansion.collector==Math.min(5,wet),"the night of day "+day);
        }

        // Taking it: one portion a press, from what is there.
        stand(e,collector);
        check(CampActions.label(e,collector,-1).equals("Vizet veszek")&&e.waters.level(collector).equals("5 / 5"),"the button");
        check(fails(e::interact)&&e.expansion.collector==5&&e.inventory[RAIN]==0,"a failed save gives nothing");
        for(int i=0;i<5;i++){e.selected=collector;check(hear(e.interact()).equals("+1 Esővíz"),"portion "+i);}
        e.selected=collector;
        check(hear(e.interact()).contains("üres")&&e.inventory[RAIN]==5&&e.expansion.collector==0,"then it is empty");
        stand(e,barrel);
        check(CampActions.label(e,barrel,-1).equals("Vizet veszek")&&e.interact().equals("+1 Esővíz")&&e.expansion.barrel==19,"from the barrel too");
        stand(e,collector);check(e.packCampItem(collector,()->{})&&e.expansion.barrel==19,"packing one up keeps the water of the camp");

        // The skin is emptied, kept, and filled again.
        e.inventory[SKIN]=2;e.water=10;
        check(fails(save->e.eatAndSave(SKIN,save))&&e.inventory[SKIN]==2&&e.expansion.emptySkins==0,"a failed sip");
        check(e.eat(SKIN).contains("Víztömlő")&&e.water==70&&e.inventory[SKIN]==1&&e.expansion.emptySkins==1,"an empty skin stays");
        e.eat(SKIN);check(e.expansion.emptySkins==2,"two");
        stand(e,barrel);check(e.waters.canFill(barrel),"at the barrel");
        check(fails(save->e.waters.fill(barrel,save))&&e.expansion.barrel==19&&e.expansion.emptySkins==2&&e.inventory[SKIN]==0,"a failed filling");
        hear(e.waters.fill(barrel,()->{}));
        check(e.expansion.barrel==18&&e.expansion.emptySkins==1&&e.inventory[SKIN]==1,"one portion, one skin");
        e.expansion.barrel=0;
        check(!e.waters.canFill(barrel)&&hear(e.waters.fill(barrel,()->{})).contains("tölthetsz"),"nothing in it");
        e.selected=barrel;check(hear(e.interact()).contains("üres"),"the barrel says so");
        GameEngine f=game();f.startQaFogIsland(()->{});f.expansion.emptySkins=2;
        check(!f.waters.canFill(-1),"away from the spring");
        spring:for(int y=0;y<FogIsland.SIZE;y++)for(int x=0;x<FogIsland.SIZE;x++)if(FogIsland.nearSpring(x,y)&&f.passable(x,y)){f.x=x+.5f;f.y=y+.5f;break spring;}
        f.waters.fill(-1,()->{});f.waters.fill(-1,()->{});
        check(f.expansion.emptySkins==0&&f.inventory[SKIN]==2&&f.expansion.collector==0,"the spring fills them for nothing");

        // The barrels of the story are not his.
        GameEngine r=game();r.expansion.barrel=20;
        check(WaterStore.ofTheStory(GameEngine.Area.REEF,QuietReef.CAMP_BARREL_TILE)&&WaterStore.ofTheStory(GameEngine.Area.COVE,DriftwoodCove.LOG_PAGE_TILE)
            &&!WaterStore.ofTheStory(GameEngine.Area.ISLAND,QuietReef.CAMP_BARREL_TILE),"the two barrels with a page");

        // The garden drinks from the bag first, then from the barrel.
        GameEngine g=game();
        check(g.waters.forGarden()==0,"nothing to water with");
        g.expansion.barrel=3;check(g.waters.forGarden()==0,"no barrel stands there");
        put(g,WaterStore.BARREL);g.inventory[RAIN]=1;
        check(g.waters.forGarden()==4,"both count");
        g.waters.waterGarden();check(g.inventory[RAIN]==0&&g.expansion.barrel==3,"the bag first");
        g.waters.waterGarden();check(g.expansion.barrel==2,"then the barrel");

        // In the save, and gone with the satchel.
        e.expansion.collector=4;e.expansion.barrel=17;e.expansion.emptySkins=3;
        GameEngine back=new GameEngine(data);back.load(e.encodeSave());
        check(back.expansion.collector==4&&back.expansion.barrel==17&&back.expansion.emptySkins==3,"all of it is saved");
        for(boolean keep:new boolean[]{true,false}){
            back.health=0;
            GameEngine again=new GameEngine(data);again.load(back.respawn(keep));
            check(again.expansion.emptySkins==(keep?3:0)&&again.expansion.collector==4&&again.expansion.barrel==17,"after his death, bag kept: "+keep);
        }
    }

    private static void shore(GameEngine e,int terrain){
        for(int y=1;y<179;y++)for(int x=1;x<179;x++)if(e.passable(x,y)&&!e.waterTile(x,y)){
            e.x=x+.5f;e.y=y+.5f;
            if(e.nearWater(terrain))return;
        }
        throw new AssertionError("no shore");
    }
    private static float sailed(GameEngine e,int tile,float seconds){
        e.x=tile%180+.5f;e.y=tile/180+.5f;
        float from=e.x;
        for(float t=0;t<seconds;t+=.05f){e.food=e.water=e.energy=100;e.update(.05f,1,0);}
        return e.x-from;
    }

    private static void promisedAtSea()throws Exception{
        // The sail: the same water, the same time.
        float[] way=new float[2];
        for(int sail=0;sail<2;sail++){
            GameEngine e=game();
            int raft=-1,open=-1;
            for(int i=180;i<32220&&raft<0;i++)if(e.objects[i]==0&&e.waterTile(i%180,i/180))
                for(int step:new int[]{1,-1,180,-180})if(raft<0&&e.passable((i+step)%180,(i+step)/180)&&!e.waterTile((i+step)%180,(i+step)/180)){
                    e.x=(i+step)%180+.5f;e.y=(i+step)/180+.5f;
                    e.objects[i]=(byte)((sail==1?ExpansionCatalog.SAIL_RAFT:GameEngine.RAFT_ITEM)+1);
                    if(e.raftRequirement(i).isEmpty())raft=i;else e.objects[i]=0;
                }
            e.useRaft(raft,()->{});check(e.afloat(),"on the raft");
            for(int i=180;i<32220&&open<0;i++){
                boolean free=i%180<160;
                for(int k=0;free&&k<12;k++)free=e.waterTile(i%180+k,i/180)&&e.objects[i+k]==0;
                if(free)open=i;
            }
            way[sail]=sailed(e,open,2);
        }
        check(Math.abs(way[1]/way[0]-SurvivalRules.SAIL_FACTOR)<.02,"nearly a third faster: "+way[0]+" "+way[1]);

        // The trap beside water and away from it.
        GameEngine t=game();
        int dry=put(t,ExpansionCatalog.FISH_TRAP);
        check(!t.besideWater(dry),"inland");
        int had=t.inventory[40];
        check(hear(t.interact()).contains("+1")&&t.inventory[40]==had+1,"one inland");
        t.objects[dry]=0;t.day++;
        shore(t,5);
        int wet=-1;
        for(int tile:t.buildingSites())if(t.besideWater(tile))wet=tile;
        for(int i=0;wet<0&&i<32400;i++)if(t.objects[i]==0&&t.passable(i%180,i/180)&&t.dryBuildingGround(i%180,i/180)&&t.besideWater(i))wet=i;
        t.objects[wet]=(byte)(ExpansionCatalog.FISH_TRAP+1);stand(t,wet);
        check(fails(t::interact)&&t.inventory[40]==had+1&&t.expansion.fishTrapDay==t.day-1,"a failed save catches nothing");
        check(hear(t.interact()).contains("+2")&&t.inventory[40]==had+3,"two beside the water");
        t.selected=wet;check(t.interact().contains("ma már")&&t.inventory[40]==had+3,"once a day");
        t.day++;t.inventory[40]=GameEngine.MAX_ITEM_AMOUNT-1;t.selected=wet;
        check(t.interact().contains("+1")&&t.inventory[40]==GameEngine.MAX_ITEM_AMOUNT,"what still goes in");

        // The kit is used up in place of the rod, once.
        GameEngine f=game();shore(f,5);
        f.inventory[HarvestGame.ROD]=1;f.inventory[90]=9;f.inventory[ExpansionCatalog.REPAIR_KIT]=1;
        for(int i=1;i<=2*SurvivalRules.CATCHES_PER_ROD;i++){
            check(f.startHarvest(HarvestGame.ROD,-1,50).isEmpty(),"cast "+i);
            f.harvest.finished=f.harvest.won=true;
            if(i==3){
                check(fails(f::finishHarvestAndSave)&&f.inventory[HarvestGame.ROD]==1&&f.inventory[ExpansionCatalog.REPAIR_KIT]==1
                    &&f.expansion.rodCatches==2,"a failed save takes neither");
            }
            String told=f.finishHarvestAndSave(()->{});
            check(told.contains("megrepedt")==(i==3)&&told.contains("eltört")==(i==6),"catch "+i+": "+told);
            check(f.inventory[HarvestGame.ROD]==(i<6?1:0)&&f.inventory[ExpansionCatalog.REPAIR_KIT]==(i<3?1:0),"after catch "+i);
            if(i==3)hear(told);
        }
    }

    private static void kitchen()throws Exception{
        int snake=48,crab=41,shell=67,redCap=31,mango=0,made=Kitchen.cooked(snake),broth=Kitchen.cooked(crab);
        GameEngine e=game();
        put(e,GameEngine.CAMPFIRE_ITEM);
        for(int item:new int[]{snake,crab,shell,redCap,mango,made,broth})e.inventory[item]=9;
        int fed=data.items[snake].attributes[3];
        check(Meals.food(e,snake)==fed&&Meals.water(e,crab)==GameEngine.nutritionEffect(data.items[crab].attributes[4])&&Meals.help(e,snake).isEmpty(),"a fire alone gives what it always did");
        int spit=put(e,GameEngine.ROASTING_SPIT_ITEM);
        check(Meals.food(e,snake)==Math.round(fed*1.25f)&&Meals.food(e,made)==Meals.food(e,snake),"a quarter more, raw or roasted before");
        check(Meals.food(e,crab)==data.items[crab].attributes[3]&&Meals.food(e,mango)==data.items[mango].attributes[3],"nothing for what is boiled, or not of the fire");
        check(Meals.food(e,redCap)==GameEngine.nutritionEffect(data.items[redCap].attributes[3])&&Meals.help(e,redCap).isEmpty(),"poison stays poison");
        hear(Meals.help(e,snake));
        put(e,GameEngine.POT_ITEM);
        check(Meals.water(e,crab)==GameEngine.nutritionEffect(data.items[crab].attributes[4])+5&&Meals.water(e,broth)==Meals.water(e,crab)&&Meals.water(e,snake)==GameEngine.nutritionEffect(data.items[snake].attributes[4]),"a pot for what is boiled");
        hear(Meals.help(e,crab));
        e.food=10;e.water=10;
        check(e.consumptionPreview(snake).contains("Élelem 10 → "+(10+Math.round(fed*1.25f))),"the window says the same: "+e.consumptionPreview(snake));
        e.eat(snake);check(e.food==10+Math.round(fed*1.25f),"and so it is");
        float water=e.water;e.eat(broth);check(e.water==water+Meals.water(e,broth),"the broth");
        e.food=40;e.water=e.health=100;
        int most=Batches.mostToEat(e,snake);
        check(40+(most-1)*Meals.food(e,snake)<100&&(most==e.inventory[snake]||40+most*Meals.food(e,snake)>=100),"no more than fills him: "+most);
        e.objects[spit]=0;check(Meals.food(e,snake)==fed,"without the spit as before");
        // Away from the fire the spit is only a spit.
        GameEngine a=game();put(a,GameEngine.ROASTING_SPIT_ITEM);a.inventory[made]=1;
        check(Meals.food(a,made)==fed,"no fire");

        // Beds: the large one is quicker than the others.
        GameEngine b=game();int tent=put(b,GameEngine.TENT_ITEM);
        check(b.restMinutes(tent)==3,"on the ground");
        int bed=put(b,GameEngine.SINGLE_BED_ITEM);check(b.restMinutes(tent)==2,"a bed");
        put(b,GameEngine.DOUBLE_BED_ITEM);check(b.restMinutes(tent)==1,"a large one");
        b.objects[bed]=0;b.selected=tent;check(b.campPreview(tent).contains("1 perc")&&b.restMinutes(tent)==1,"told so");
        // The shelf of the hut is a chest: whoever stands at it opens the store of the camp (RoomView).
        check(b.canOpenCampStorage(tent),"the store");
    }

    private static void wear(GameEngine e,int... items)throws Exception{
        for(int slot=0;slot<4;slot++)if(e.wornItem(slot)>=0)e.toggleClothing(e.wornItem(slot),()->{});
        for(int item:items){e.inventory[item]=1;check(e.toggleClothing(item,()->{}),"puts on "+item);}
    }
    private static float thirst(GameEngine e){e.water=100;for(int i=0;i<100;i++)e.update(.1f,0,0);return 100-e.water;}
    private static float soaked(GameEngine e){e.expansion.wet=0;for(int i=0;i<100;i++)e.update(.1f,0,0);return e.expansion.wet;}

    private static void clothes()throws Exception{
        GameEngine e=game();e.hour=9;
        wear(e);float mild=thirst(e);
        e.expansion.weatherOverride=WeatherSystem.HEAT;
        float hot=thirst(e);
        check(Math.abs(hot/mild-1.15f)<.005,"the heat: "+hot/mild);
        wear(e,113);check(Math.abs(thirst(e)/mild-1.1125f)<.005,"a straw hat takes a quarter of it");
        wear(e,113,99,103,108);check(Math.abs(thirst(e)/mild-1)<.005,"all four take all of it");
        wear(e,111,102,106,107);check(Math.abs(thirst(e)/mild-1.15f)<.005,"leather and wool nothing");
        e.expansion.weatherOverride=WeatherSystem.RAIN;
        wear(e);float bare=soaked(e);
        wear(e,99);check(Math.abs(soaked(e)/bare-.88f)<.005,"any piece 12 percent, as before");
        for(int hide:new int[]{100,102,107,111}){wear(e,hide);check(Math.abs(soaked(e)/bare-.8f)<.005,"leather 20: "+hide);}
        wear(e,111,102,107);check(Math.abs(soaked(e)/bare-.4f)<.005,"three of leather");
        wear(e,114,101,105,110);check(e.exposure.chill()==0,"wool and fur as before");
        wear(e,114,100,106,110);check(e.exposure.chill()==0,"the pirate coat and the wool trousers are warm too");
        wear(e,113,99);check(e.exposure.chill()==1,"cotton is not");
        int told=0;
        for(int item=99;item<=114;item++)if(e.isClothing(item)){check(!hear(Clothes.about(item)).isEmpty(),"good for something: "+item);told++;}
        check(told==16,"every piece: "+told);
    }

    private static void instruments()throws Exception{
        GameEngine e=game();
        check(!Instruments.compass(e)&&Instruments.marks(e).length==0&&Instruments.tomorrow(e).isEmpty(),"empty hands");
        e.inventory[ExpansionCatalog.NAV_KIT]=1;
        check(Instruments.compass(e)&&Instruments.map(e)&&Instruments.tomorrow(e).isEmpty(),"the kit is a compass and a map");
        e.inventory[ExpansionCatalog.NAV_KIT]=0;e.inventory[80]=1;
        check(Instruments.compass(e)&&!Instruments.map(e),"the compass alone");
        int tent=put(e,GameEngine.TENT_ITEM);
        check(Instruments.camp(e)==tent,"the tent beside him");
        for(int i=0;i<e.objects.length;i++)if(e.objects[i]==18||i==tent)e.objects[i]=0;
        check(Instruments.camp(e)<0,"no camp anywhere");
        e.objects[tent]=(byte)(GameEngine.TENT_ITEM+1);
        int collector=put(e,COLLECTOR);put(e,GameEngine.POT_ITEM);
        e.inventory[23]=1;
        check(Arrays.equals(Instruments.marks(e),new int[]{Math.min(tent,collector),Math.max(tent,collector)}),"his own things: "+Arrays.toString(Instruments.marks(e)));

        e.inventory[Instruments.SEXTANT]=1;e.day=7;
        String sky=Instruments.tomorrow(e);
        boolean before=Texts.english;Texts.english=false;sky=Instruments.tomorrow(e);
        for(int block=0;block<4;block++)check(sky.contains(6*block+"–"+(6*block+6)+" "+WeatherSystem.NAMES[WeatherSystem.scheduled(8,block)]),"as it will be: "+sky);
        Texts.english=true;check(Instruments.tomorrow(e).startsWith("By sextant, tomorrow: 0–6 "),"in English: "+Instruments.tomorrow(e));
        Texts.english=before;

        // The anchor holds the raft: a poor place is a rich one beside it.
        GameEngine f=game();
        int shores=0;
        for(int i=181;i<32219&&shores<40;i++)if(f.passable(i%180,i/180)&&!f.waterTile(i%180,i/180)){
            f.x=i%180+.5f;f.y=i/180+.5f;
            int quality=f.fishingSpotQuality();
            if(quality<0||quality==2)continue;
            int raft=-1;
            for(int step:new int[]{1,-1,180,-180})if(f.waterTile((i+step)%180,(i+step)/180)&&f.objects[i+step]==0)raft=i+step;
            if(raft<0)continue;
            f.objects[raft]=(byte)(GameEngine.RAFT_ITEM+1);
            check(f.fishingSpotQuality()==quality,"a raft without an anchor");
            f.inventory[GameEngine.ANCHOR_ITEM]=1;
            check(f.fishingSpotQuality()==2,"anchored");
            f.objects[raft]=0;
            check(f.fishingSpotQuality()==quality,"an anchor without a raft");
            f.inventory[GameEngine.ANCHOR_ITEM]=0;shores++;
        }
        check(shores>5,"tried at "+shores);
    }

    /** Saves of before the stores existed: the four slots were zeros, a skin was always a full one. */
    private static void oldSaves()throws Exception{
        GameEngine e=game();
        e.inventory[SKIN]=2;e.expansion.arrows=3;put(e,COLLECTOR);
        int[] block=e.expansion.encode();
        check(block.length==40&&block[36]==0&&block[37]==0&&block[38]==0&&block[39]==0,"the layout of before");
        GameEngine old=new GameEngine(data);old.load(e.encodeSave());
        check(old.inventory[SKIN]==2&&old.expansion.emptySkins==0&&old.expansion.collector==0&&old.expansion.arrows==3,"loads as it was");
        GameEngine plain=new GameEngine(data);
        int version=ByteBuffer.wrap(plain.encodeSave()).getInt();
        check(version==0x43535635,"nothing new, nothing written: "+Integer.toHexString(version));
    }

    /** Only a torch in the bag, a name or tonight's story asks for the new layout; what is older loads as before. */
    private static void newSaves()throws Exception{
        GameEngine e=game();
        e.expansion.torch=3.5f;e.inventory[8]=4;
        byte[] burning=e.encodeSave();
        check(ByteBuffer.wrap(burning).getInt()==0x43535640,"a burning torch alone is a CSV10");
        GameEngine old=new GameEngine(data);old.load(burning);
        check(old.expansion.torch==3.5f&&old.exposure.burning()&&old.inventory[ExpansionCatalog.TORCH]==0,"and still burns");
        e.inventory[Kitchen.FIRST+Kitchen.RAW.length-1]=2;
        byte[] eleven=e.encodeSave();
        check(ByteBuffer.wrap(eleven).getInt()==0x43535641&&eleven.length==burning.length+2*4*Kitchen.RAW.length,"CSV11 keeps its 160 items");
        old=new GameEngine(data);old.load(eleven);
        check(Arrays.equals(old.encodeSave(),eleven)&&old.inventory[159]==2,"CSV11 round trip");
        e.islands.state[IslandQuests.TIDES]=1;
        byte[] twelve=e.encodeSave();
        check(ByteBuffer.wrap(twelve).getInt()==0x43535642&&twelve.length==eleven.length+44,"CSV12 keeps its size");
        old=new GameEngine(data);old.load(twelve);
        check(Arrays.equals(old.encodeSave(),twelve)&&old.expansion.torch==3.5f,"CSV12 round trip");
        e.inventory[ExpansionCatalog.TORCH]=3;
        byte[] thirteen=e.encodeSave();
        check(ByteBuffer.wrap(thirteen).getInt()==0x43535643&&thirteen.length==twelve.length+2*4*(ExpansionCatalog.TOTAL_ITEMS-ExpansionCatalog.TORCH)+4*2+4,"CSV13");
        old=new GameEngine(data);old.load(thirteen);
        check(Arrays.equals(old.encodeSave(),thirteen)&&old.inventory[ExpansionCatalog.TORCH]==3&&old.expansion.torch==3.5f,"torches in the bag");
        e.inventory[ExpansionCatalog.TORCH]=0;
        check(Arrays.equals(e.encodeSave(),twelve),"the older layout again");
    }

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        promises();
        water();
        promisedAtSea();
        kitchen();
        clothes();
        instruments();
        oldSaves();
        newSaves();
        boolean before=Texts.english;
        Texts.english=true;
        for(String text:told)check(text.isEmpty()||!Texts.t(text).equals(text),"in English too: "+text);
        Texts.english=before;
        System.out.println("PASS "+checks+" item use checks");
    }
}
