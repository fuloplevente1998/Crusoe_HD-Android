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

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        promises();
        water();
        oldSaves();
        boolean before=Texts.english;
        Texts.english=true;
        for(String text:told)check(text.isEmpty()||!Texts.t(text).equals(text),"in English too: "+text);
        Texts.english=before;
        System.out.println("PASS "+checks+" item use checks");
    }
}
