package hu.crusoe.standalone;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;

/** The second wave: its places can be reached, its deeds are saved whole or not at all, and old saves stay as they were. */
public final class NovaChecks {
    private static GameData data;
    private static int checks;
    private static final int CSV13=0x43535643;
    private static void check(boolean good,String what){checks++;if(!good)throw new AssertionError(what);}
    private static final GameEngine.SaveCommit OK=()->{}, FULL=()->{throw new IOException("full");};
    private interface Deed{String run(GameEngine.SaveCommit save)throws IOException;}

    private static GameEngine game(){
        GameEngine e=new GameEngine(data);
        e.expansion.weatherOverride=WeatherSystem.SUNNY;e.hour=12;
        return e;
    }
    private static void area(GameEngine e,GameEngine.Area area)throws Exception{
        var f=GameEngine.class.getDeclaredField("area");f.setAccessible(true);f.set(e,area);
    }
    private static int[] chest(GameEngine e)throws Exception{
        var f=GameEngine.class.getDeclaredField("campStorage");f.setAccessible(true);return (int[])f.get(e);
    }
    private static void stand(GameEngine e,int tile){e.x=tile%180+.5f;e.y=tile/180+.5f;}
    private static BitSet onFoot(GameEngine e){
        BitSet seen=new BitSet();ArrayDeque<Integer> way=new ArrayDeque<>();
        int start=(int)e.y*180+(int)e.x;seen.set(start);way.add(start);
        while(!way.isEmpty()){
            int t=way.remove();
            for(int step:new int[]{1,-1,180,-180}){
                int next=t+step;
                if(next<0||next>=180*180||seen.get(next)||!e.passable(next%180,next/180))continue;
                seen.set(next);way.add(next);
            }
        }
        return seen;
    }
    /** A failed save leaves nothing behind; the same deed then works. */
    private static String whole(GameEngine e,Deed deed)throws IOException {
        byte[] before=e.encodeSave();
        try{deed.run(FULL);check(false,"a failed save must be heard of");}
        catch(IOException expected){check(Arrays.equals(before,e.encodeSave()),"nothing is left of a failed save");}
        String told=deed.run(OK);
        check(Texts.t(told).length()>0,"it says something");
        Texts.english=true;
        check(!Texts.t(told).matches(".*[áéíóöőúüűÁÉÍÓÖŐÚÜŰ].*"),"in English too: "+Texts.t(told));
        Texts.english=false;
        return told;
    }

    private static void places()throws Exception{
        GameEngine e=game();
        BitSet walk=onFoot(e);
        for(int i=0;i<WildHive.HIVES;i++){
            int tile=WildHive.tile(i);
            check(walk.get(tile)&&e.objectAt(tile)<0,"on foot to hive "+i);
            check(Set.of(5,18).contains(e.mapTile(GameData.DECOR,tile%180,tile/180-1)),"it hangs from a palm: "+i);
            check(e.homestead.covers(tile)&&!e.homestead.free(tile%180,tile/180),"nothing is built below it");
            stand(e,tile);check(e.story.storyAction()==0,"nothing else has its button there: "+e.storyActionLabel());
        }
        for(int site=0;site<RopeBridges.SITES;site++){
            for(int end=0;end<2;end++){stand(e,RopeBridges.endTile(site,end));check(e.story.storyAction()==0,"nor at the gorge");}
            for(int end=0;end<2;end++)check(walk.get(RopeBridges.endTile(site,end)),"on foot to bridge "+site);
            check(!walk.get(RopeBridges.deckTile(site))&&e.homestead.covers(RopeBridges.endTile(site,0)),"a gorge between them");
        }
        area(e,GameEngine.Area.REEF);stand(e,QuietReef.HARBOR_TILE);
        BitSet reef=onFoot(e);
        for(int tile:QuietReef.POOL_TILES)check(reef.get(tile)&&!e.waterTile(tile%180,tile/180)&&e.objectAt(tile)<0,"on foot to the pool "+tile);
    }
    private static void hives()throws Exception{
        GameEngine e=game();
        stand(e,WildHive.tile(0));
        check(e.storyAction()==NovaDeeds.HIVE&&e.storyActionLabel().equals("Kaptár"),"the hive has a button, not "+e.storyAction()+e.storyActionLabel());
        e.health=100;
        whole(e,e.wave::harvestHive);
        check(e.health==94&&e.exposure.illness()==20&&e.inventory[ExpansionCatalog.HONEY]==0,"stung without smoke");
        for(int i=0;i<40;i++)e.wave.harvestHive(OK);
        check(e.health==Exposure.COLD_FLOOR&&!e.isDead(),"but bees never kill him");
        // At noon, and with a lantern in the bag, the torch can still be lit here for its smoke.
        e.inventory[ExpansionCatalog.LANTERN]=1;
        check(!e.exposure.canLightTorch(),"no torch, no button");
        e.inventory[ExpansionCatalog.TORCH]=1;
        check(e.exposure.canLightTorch(),"smoke for the bees by day");
        e.exposure.lightTorch(OK);
        e.exposure.switchTorch();e.wave.harvestHive(OK);
        check(e.inventory[ExpansionCatalog.HONEY]==0,"a torch put out gives no smoke");
        e.exposure.switchTorch();
        whole(e,e.wave::harvestHive);
        check(e.inventory[ExpansionCatalog.HONEY]==2&&e.inventory[ExpansionCatalog.WAX]==1&&e.storyAction()!=NovaDeeds.HIVE,"honey and wax once");
        e.day+=WildHive.REGROW_DAYS;
        check(e.storyAction()==NovaDeeds.HIVE,"full again");
    }
    private static void bridges()throws Exception{
        for(int site=0;site<RopeBridges.SITES;site++)for(int end=0;end<2;end++){
            GameEngine e=game();
            int from=RopeBridges.endTile(site,end),to=RopeBridges.endTile(site,1-end);
            stand(e,from);
            check(e.storyAction()==NovaDeeds.BRIDGE,"the gorge shows itself before he has the wood");
            check(e.wave.buildBridge(OK).startsWith("A hídhoz hiányzik")&&!RopeBridges.built(e,site),"and says what is missing");
            int[] cost=RopeBridges.cost(site);
            for(int i=0;i<cost.length;i+=2)e.inventory[cost[i]]=cost[i+1]+1;
            whole(e,e.wave::buildBridge);
            check(RopeBridges.built(e,site)&&e.inventory[RopeBridges.ROPE]==1&&e.storyAction()!=NovaDeeds.BRIDGE,"built and paid for");
            for(int i=0;i<200&&(int)e.x!=to%180;i++)e.update(.02f,Integer.signum(to-from),0);
            check((int)e.x==to%180&&(int)e.y==to/180,"he walks across");
        }
    }
    private static void stars()throws Exception{
        GameEngine e=game();
        stand(e,WildHive.tile(1)-180*4);e.x=20.5f;e.y=104.5f;
        e.hour=22;
        check(e.storyAction()!=NovaDeeds.STARS,"not without the sextant");
        e.inventory[Instruments.SEXTANT]=1;
        for(int found=1;found<=StarWatch.COUNT;found++){
            e.hour=22;
            check(e.storyAction()==NovaDeeds.STARS,"a new one every clear night, "+found);
            check(!StarWatch.guides(e),"no chart yet");
            whole(e,e.wave::observeStars);
            check(StarWatch.found(e)==found&&e.storyAction()!=NovaDeeds.STARS,"one a night");
            e.day++;e.hour=2;
            check(e.storyAction()!=NovaDeeds.STARS&&(found==StarWatch.COUNT||e.wave.observeStars(OK).startsWith("Ma éjjel"))&&StarWatch.found(e)==found,"the same night still");
        }
        check(e.inventory[ExpansionCatalog.STAR_CHART]==1,"the chart");
        check(StarWatch.guides(e)&&Instruments.compass(e)&&e.exposure.pace()==1&&!e.exposure.canSee(),"it leads him through a clear night");
        e.expansion.weatherOverride=WeatherSystem.CLOUDY;
        check(!Instruments.compass(e)&&e.exposure.pace()==Exposure.DARK_PACE,"not below the clouds");
    }
    private static void salt()throws Exception{
        GameEngine e=game();
        int shore=-1,inland=-1;
        for(int i=181;i<32219;i++)if(e.dryBuildingGround(i%180,i/180)&&e.passable(i%180,i/180)&&e.objectAt(i)<0){
            if(e.besideWater(i)){if(shore<0)shore=i;}else inland=i;
        }
        e.objects[inland]=(byte)(ExpansionCatalog.SALT_PAN+1);stand(e,inland);
        check(e.wave.saltPan(inland).startsWith("A sólepárlóhoz tengervíz")&&e.canPackCampItem(inland),"away from the sea it can be taken up again");
        e.objects[inland]=0;e.objects[shore]=(byte)(ExpansionCatalog.SALT_PAN+1);stand(e,shore);
        e.expansion.weatherOverride=WeatherSystem.RAIN;
        check(e.wave.saltPan(shore).contains("még víz áll"),"no salt in the rain");
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        check(e.wave.places().contains("[4,"+shore+",1,0]"),e.wave.places());
        check(e.wave.saltPan(shore).endsWith("+1 Só")&&e.inventory[ExpansionCatalog.SALT]==1,"salt");
        check(e.wave.saltPan(shore).contains("ma már")&&e.wave.places().contains("[4,"+shore+",0,0]"),"once a day");
    }
    private static void pools()throws Exception{
        GameEngine e=game();
        e.startQaReefAdventure(OK);
        e.hour=0;while(!DriftwoodCove.lowTide(e.hour))e.hour+=.25f;
        for(int i=0;i<QuietReef.POOL_TILES.length;i++){
            stand(e,QuietReef.POOL_TILES[i]);
            check(e.storyAction()==14,"the pool has a button");
            whole(e,e.story::gatherPool);again(e);
        }
        for(int i=0;i<QuietReef.POOL_TILES.length;i++)check(e.story.poolSearched(i),"every one of them");
        check(e.storyAction()!=14&&e.wave.places().contains(",1,0]"),"and none twice a day");
        e.day++;check(e.storyAction()==14,"tomorrow again");
    }
    private static void lighthouse()throws Exception{
        GameEngine e=game();
        area(e,GameEngine.Area.FOG);stand(e,FogIsland.LIGHTHOUSE_TILE);
        // A tower repaired by an older game: no word of tending in the save.
        e.expansion.endgameFlags|=ExpansionState.END_LIGHTHOUSE;
        check(e.storyAction()==11&&e.story.beaconLit(),"the rescue ship comes first, whatever the lamp says");
        e.expansion.nova[Nova.LIGHT_DAY]=1;e.expansion.nova[Nova.LIGHT_FUEL]=3;e.day=9;
        check(!e.story.beaconLit()&&e.storyAction()==11,"even when it has gone out");
        e.signalRescueShip(OK);
        check(e.expansion.endgame(ExpansionState.END_RESCUE_SIGNAL)&&e.storyAction()==13,"then the lamp");
        e.hour=0;
        check(!e.exposure.canSee(),"a dark night");
        check(e.tendLighthouse(OK).contains("faszén vagy viasz"),"with nothing to burn");
        e.inventory[ExpansionCatalog.WAX]=1;
        whole(e,e::tendLighthouse);
        check(e.inventory[ExpansionCatalog.WAX]==0&&e.exposure.canSee()&&e.storyAction()==11,"its light falls on the island");
        e.day+=3;check(!e.exposure.canSee(),"three nights");
    }
    private static void garden()throws Exception{
        GameEngine e=game();
        Homestead h=e.homestead;
        int corner=-1;
        for(int i=181;i<32219&&corner<0;i++)if(h.free(i%180,i/180)&&h.free(i%180+1,i/180)&&h.free(i%180+2,i/180))corner=i;
        e.expansion.home[Homestead.GARDEN_TILE]=corner+1;stand(e,corner);
        e.inventory[ExpansionCatalog.GUANO]=2;e.inventory[Homestead.CROPS[1]]=3;
        check(!h.wantsGuano()&&h.fertilise(OK).contains("nincs mit")&&e.inventory[ExpansionCatalog.GUANO]==2,"nothing for empty beds");
        h.sow(0,1,OK);
        whole(e,h::fertilise);
        check(h.rich(0)&&!h.wantsGuano()&&e.inventory[ExpansionCatalog.GUANO]==1,"one handful");
        h.sow(1,1,OK);
        for(int d=0;d<3;d++){h.dawn(WeatherSystem.RAIN);}
        check(h.ripe(),"ripe");
        int had=e.inventory[Homestead.CROPS[1]];
        whole(e,h::harvest);
        check(e.inventory[Homestead.CROPS[1]]==had+Homestead.RICH_HARVEST+Homestead.HARVEST&&e.expansion.nova[Nova.RICH_BEDS]==0,"six and four");
    }
    private static void cooking()throws Exception{
        GameEngine e=game();
        int fire=((int)e.y)*180+(int)e.x+1;
        e.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        for(int[] pot:new int[][]{{41,67,ExpansionCatalog.SEAFOOD_POT},{75,30,ExpansionCatalog.MUSHROOM_OMELETTE},{48,26,ExpansionCatalog.SNAKE_STEW}}){
            e.inventory[pot[0]]=e.inventory[pot[1]]=1;
            whole(e,save->e.wave.experimentCook(fire,save));
            check(e.inventory[pot[2]]==1&&e.inventory[pot[0]]==0&&e.inventory[pot[1]]==0,"a dish");
        }
        check(DiscoveryCooking.discoveredCount(e)==3&&e.wave.experimentCook(fire,OK).startsWith("Most nincs"),"remembered");
    }
    private static void illness()throws Exception{
        GameEngine e=game();
        e.exposure.changeIllness(60);
        check(e.exposure.ill()&&e.exposure.status().contains("beteg")&&e.exposure.energyFactor()>1.5f,"ill");
        e.exposure.slept((int)e.y*180+(int)e.x,false);
        check(e.exposure.illness()==30,"a dry night helps");
        e.exposure.slept((int)e.y*180+(int)e.x,true);
        check(e.exposure.illness()==40,"one in the rain does not");
        e.inventory[ExpansionCatalog.HONEY_TEA]=1;
        whole(e,save->e.eatAndSave(ExpansionCatalog.HONEY_TEA,save));
        check(e.exposure.illness()==0&&!e.expansion.novaActive(),"honey tea cures");
    }
    private static void lakeWindow()throws Exception{
        // Where there are no chambers to walk in, the lake is reached from the mouth of the cave.
        GameEngine e=game();
        int number=CaveRoom.LAKE_CAVE;
        stand(e,Discoveries.doorstep(Discoveries.caveTile(number)));
        e.inventory[ExpansionCatalog.LANTERN]=1;e.inventory[HarvestGame.ROD]=1;e.inventory[ExpansionCatalog.REPAIR_KIT]=1;
        check(!e.finds.cave.lakeCalls(),"unknown at first");
        for(int depth=0;depth<3;depth++){e.energy=100;e.finds.search(OK);}
        check(!e.finds.newAtCave()&&e.finds.cave.lakeCalls()&&e.storyAction()==Discoveries.CAVE_ACTION,"the lake calls");
        check(e.finds.cave.fish(OK).isEmpty(),"not from outside");
        e.finds.cave.window=true;
        for(int d=0;d<3;d++){e.day++;e.energy=100;whole(e,e.finds.cave::fish);}
        check(e.inventory[HarvestGame.ROD]==1&&e.inventory[ExpansionCatalog.REPAIR_KIT]==0&&e.inventory[ExpansionCatalog.VAKHAL]==3,"the kit saves the rod");
        whole(e,e.finds.cave::gather);
        e.finds.cave.window=false;
        check(!e.finds.cave.lakeCalls(),"done for today");
    }
    /** Four more letters came with the wave; what was asked for ten stays as it was. */
    private static void letters()throws Exception{
        GameEngine e=game();
        e.expansion.sea[SeaLife.LETTERS]=0x3ff;
        check(e.homestead.sea.readFirstTen()&&e.homestead.sea.next()==10,"the medal is earned with ten, and there are more to come");
    }

    // ---- the save

    private static int version(byte[] save){return ByteBuffer.wrap(save).getInt();}
    private static GameEngine again(GameEngine e)throws IOException {
        byte[] saved=e.encodeSave();
        GameEngine back=new GameEngine(data);back.load(saved);
        check(Arrays.equals(back.encodeSave(),saved),"the same again");
        return back;
    }
    private static void saves()throws Exception{
        GameEngine plain=new GameEngine(data);
        check(version(plain.encodeSave())==0x43535635,"an untouched island keeps the oldest layout");
        // Everything of both newcomers in one save: torch, name, story, water, new things, the wave.
        GameEngine e=game();
        e.inventory[ExpansionCatalog.TORCH]=2;e.expansion.torch=2.5f;
        e.inventory[ExpansionCatalog.WATER_SKIN]=1;e.expansion.emptySkins=1;e.expansion.collector=2;
        e.expansion.home[Homestead.TRUST]=Homestead.TAME;e.life.rename(CampLife.PARROT,"Rozi",OK);
        for(int id=ExpansionCatalog.EXTRA_FIRST;id<ExpansionCatalog.TOTAL_ITEMS;id++){e.inventory[id]=id-150;chest(e)[id]=id%7;}
        int pan=WildHive.tile(0)+1;
        e.objects[pan]=(byte)(ExpansionCatalog.SALT_PAN+1);
        int[] nova=e.expansion.nova;
        nova[Nova.POOL_DAY]=1;nova[Nova.POOLS]=5;nova[Nova.PIECES2]=3;nova[Nova.STASH2]=1;nova[Nova.RICH_BEDS]=6;nova[Nova.LIGHT_DAY]=1;nova[Nova.LIGHT_FUEL]=3;
        nova[Nova.ILL]=44;nova[Nova.STAR_NIGHT]=1;nova[Nova.HIVE_DAY+1]=1;nova[Nova.DISHES]=9;nova[Nova.CHEESE_DAY]=1;nova[Nova.CHEESE_GOATS]=2;
        nova[Nova.STARS]=0x801;nova[Nova.LAKE_DAY]=1;nova[Nova.GUANO_DAY]=1;nova[Nova.PAN_DAY]=1;nova[Nova.BRIDGES]=2;nova[Nova.TRADE_DAY]=1;
        check(version(e.encodeSave())==CSV13,"one new layout for all of it");
        GameEngine back=again(e);
        check(Arrays.equals(back.inventory,e.inventory)&&Arrays.equals(chest(back),chest(e))&&Arrays.equals(back.expansion.nova,nova)
            &&back.objectAt(pan)==ExpansionCatalog.SALT_PAN&&back.expansion.torch==2.5f&&back.expansion.emptySkins==1&&back.expansion.collector==2
            &&back.life.name(CampLife.PARROT).equals("Rozi"),"nothing is lost");
        // Each of them alone asks for the new layout, and gone again the save is byte for byte the old one.
        GameEngine f=game();
        byte[] old=f.encodeSave();
        check(version(old)<CSV13,"nothing new, nothing written");
        f.inventory[ExpansionCatalog.COOKED_VAKHAL]=1;check(version(f.encodeSave())==CSV13,"in the bag");again(f);f.inventory[ExpansionCatalog.COOKED_VAKHAL]=0;
        chest(f)[ExpansionCatalog.SALT]=1;check(version(f.encodeSave())==CSV13,"in the chest");again(f);chest(f)[ExpansionCatalog.SALT]=0;
        f.objects[pan]=(byte)(ExpansionCatalog.SALT_PAN+1);check(version(f.encodeSave())==CSV13,"on the ground");again(f);f.objects[pan]=0;
        f.expansion.nova[Nova.BRIDGES]=1;check(version(f.encodeSave())==CSV13,"a bridge");again(f);f.expansion.nova[Nova.BRIDGES]=0;
        check(Arrays.equals(f.encodeSave(),old),"byte for byte the old layout");
        for(int[] bad:new int[][]{{Nova.RICH_BEDS,8},{Nova.ILL,101},{Nova.BRIDGES,4},{Nova.CHEESE_GOATS,4},{Nova.STARS,1<<12},{Nova.LIGHT_FUEL,4},{Nova.PAN_DAY,-1}}){
            int[] block=new int[Nova.FIELDS];block[bad[0]]=bad[1];
            check(!Nova.valid(block),"refused "+Arrays.toString(bad));
        }
    }

    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        Texts.registerItems(data);
        boolean before=Texts.english;Texts.english=false;
        places();hives();bridges();stars();salt();pools();lighthouse();garden();cooking();illness();lakeWindow();letters();saves();
        Texts.english=before;
        System.out.println("NovaChecks OK "+checks);
    }
}
