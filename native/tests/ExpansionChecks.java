package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Gameplay expansion stages 2-5: Fog Island, crafting/camp, weather, endgame. */
public final class ExpansionChecks {
    private static int checks;
    private static void check(boolean ok,String what){
        checks++;if(!ok)throw new AssertionError(what);
    }
    /** Food from the fire: into the satchel, eaten anywhere, and what it does to a save. */
    /** What comes into the bag flies to its button, with how many. */
    private static void satchel(GameData data){
        GameEngine e=new GameEngine(data);
        Flights flights=new Flights();
        flights.look(e,1,0);
        check(!flights.busy(1),"nothing new at the start");
        e.inventory[1]+=2;
        flights.look(e,2,.5f);
        check(flights.busy(2)&&flights.way(0,2.2f)<0&&flights.way(0,2.8f)>0,"only when the hand got there");
        check(flights.item(0)==1&&flights.count(0)==2,"two of it");
        e.inventory[1]++;e.inventory[3]++;
        flights.look(e,2.1f,.5f);
        check(flights.count(0)==3&&flights.item(1)==3&&flights.count(1)==1,"the same kind joins the one not yet off");
        e.inventory[1]--;
        flights.look(e,2.2f,0);
        check(flights.count(0)==3,"what he uses up flies nowhere");
        flights.look(e,4,0);
        check(flights.way(0,4)<0&&flights.bump(2.5f+Flights.TIME+.3f)>=0,"arrived");
        flights.look(e,9,0);
        check(!flights.busy(9),"and at rest");
        for(int id=1;id<12;id++)e.inventory[id]++;
        flights.look(e,10,0);
        int shown=0;
        for(int i=0;i<Flights.MOST;i++)if(flights.way(i,10+Flights.GAP*i+.1f)>=0)shown++;
        check(shown==Flights.MOST,"a load shows only its first few");
        GameEngine other=new GameEngine(data);other.inventory[5]+=4;
        flights.look(other,11,0);
        check(!flights.busy(11),"a loaded game brings nothing new");
    }

    /** A storm leaves something on the shore, and it keeps through a save. */
    /** A coast redrawn between versions: what an older save left there moves, nothing is lost. */
    private static void redrawnCoast(GameData data)throws Exception {
        GameEngine old=new GameEngine(data);
        old.visit(GameEngine.Area.COVE);old.visit=false;
        byte[] world=old.currentObjects();
        int sea=-1,shore=-1;
        for(int ty=1;ty<old.mapSize()-1&&sea<0;ty++)for(int tx=1;tx<old.mapSize()-1;tx++){
            int i=ty*180+tx;
            if(world[i]==0&&world[i+1]==0&&old.waterTile(tx,ty)&&old.passable(tx+1,ty)&&!old.waterTile(tx+1,ty)){
                sea=i;shore=i+1;break;
            }
        }
        world[sea]=(byte)(GameEngine.POT_ITEM+1);
        world[shore]=(byte)(GameEngine.RAFT_ITEM+1);
        GameEngine loaded=new GameEngine(data);
        loaded.load(old.encodeSave());
        int pots=0,rafts=0;
        byte[] after=loaded.currentObjects();
        for(int i=0;i<after.length;i++){
            if((after[i]&255)==GameEngine.POT_ITEM+1){
                pots++;check(!loaded.waterTile(i%180,i/180),"a pot left on the new water comes ashore");
            }
            if((after[i]&255)==GameEngine.RAFT_ITEM+1){
                rafts++;check(loaded.waterTile(i%180,i/180),"a raft left on the new land slides back to the water");
            }
        }
        check(pots==1&&rafts==1,"nothing is lost when the coast changes");
    }

    private static void visits(GameData data){
        for(GameEngine.Area where:new GameEngine.Area[]{GameEngine.Area.COVE,GameEngine.Area.REEF,GameEngine.Area.FOG}){
            boolean walked=false;
            for(int[] way:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                GameEngine e=new GameEngine(data);
                e.visit(where);
                float x=e.x,y=e.y;
                check(e.visit&&!e.inIsland()&&!e.afloat(),"a visit stands on "+where);
                for(int i=0;i<10;i++)e.update(.05f,way[0],way[1]);
                walked|=Math.hypot(e.x-x,e.y-y)>.3;
            }
            check(walked,"one can walk off on "+where);
        }
    }
    private static void washed(GameData data)throws Exception{
        GameEngine e=new GameEngine(data);
        Washed washed=e.homestead.washed;
        e.hour=10;
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        washed.update();
        check(washed.tile()<0,"calm seas bring nothing");
        e.expansion.weatherOverride=WeatherSystem.STORM;
        washed.update();
        check(washed.tile()<0,"not while it blows");
        GameEngine again=new GameEngine(data);
        again.load(e.encodeSave());
        check((again.expansion.sea[Washed.KIND]&Washed.STORM)!=0,"the storm is remembered");
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        washed.update();
        int tile=washed.tile();
        check(tile>=0&&e.homestead.sea.beach(tile)==false&&washed.news()!=null,"something lies on the sand");
        again=new GameEngine(data);again.load(e.encodeSave());
        check(again.homestead.washed.tile()==tile&&again.homestead.washed.kind()==washed.kind(),"it keeps through a save");
        e.expansion.weatherOverride=WeatherSystem.STORM;washed.update();
        e.expansion.weatherOverride=WeatherSystem.SUNNY;washed.update();
        check(washed.tile()==tile,"one thing at a time");
        check(washed.action()==0,"not from afar");
        e.x=tile%180+.5f;e.y=tile/180+.5f;
        check(washed.action()==Washed.TAKE&&e.storyAction()==Washed.TAKE,"the button where it lies");
        int[] loot=Washed.LOOT[washed.kind()];
        int had=e.inventory[loot[0]];
        washed.take(()->{});
        check(e.inventory[loot[0]]==had+loot[1]&&washed.tile()<0&&washed.action()==0,"into the bag");
        for(int[] pile:Washed.LOOT)for(int i=0;i<pile.length;i+=2)check(pile[i]<data.items.length&&pile[i+1]>0,"real things");
        Texts.english=true;
        for(String line:Washed.TAKEN)check(!Texts.t(line).equals(line),"in English too: "+line);
        Texts.english=false;
    }

    /** The hut remembers what he has earned. */
    private static void keepsakes(GameData data){
        GameEngine e=new GameEngine(data);
        check(Keepsakes.of(e.homestead.medals)==0,"a bare beginning");
        e.expansion.home[Homestead.MEDALS]=1<<2|1<<6;
        check(Keepsakes.of(e.homestead.medals)==(Keepsakes.FISH|Keepsakes.CHEST),"the first catch and the chest");
        e.expansion.home[Homestead.MEDALS]=(1<<Achievements.COUNT)-1;
        check(Keepsakes.of(e.homestead.medals)==127,"all of them");
    }

    /** Friday says something when the two are together, and not all the time. */
    private static void words(GameData data){
        GameEngine e=new GameEngine(data);
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        FridayTalk talk=new FridayTalk();
        int before=e.noticeRevision;
        for(int i=0;i<200;i++)talk.tick(e,.1f);
        check(e.noticeRevision==before,"nobody to speak yet");
        int camp=(int)e.y*180+(int)e.x+2;
        e.expansion.home[Friday.STEP]=Friday.MET;
        e.expansion.home[Friday.CAMP]=camp+1;e.expansion.home[Friday.SHORE]=camp+1;
        e.say("Valami történt.");
        for(int i=0;i<50;i++)talk.tick(e,.1f);
        check(e.notice.equals("Valami történt."),"not over what was just said");
        for(int i=0;i<20;i++)talk.tick(e,.1f);
        check(e.notice.startsWith("Péntek: "),"then he speaks");
        String first=e.notice;int said=e.noticeRevision;
        for(int i=0;i<400;i++)talk.tick(e,.1f);
        check(e.noticeRevision==said,"and keeps quiet for a while");
        for(int i=0;i<100;i++)talk.tick(e,.1f);
        check(e.noticeRevision>said&&!e.notice.equals(first),"then something else");
        // A shooting star: he speaks of it once, also when he has just said something else.
        int night=2;while(SkySigns.star(night,0)<0)night++;
        double begins=SkySigns.star(night,0);
        SkySigns sky=e.homestead.sky;
        e.day=night;e.hour=(float)(begins-night*24.0)-.1f;sky.look(e);
        said=e.noticeRevision;
        for(int i=0;i<100&&e.noticeRevision==said;i++){e.hour+=.0055f;if(i%5==0)sky.look(e);talk.tick(e,.1f);}
        check(e.notice.contains("ullócsillag"),"of the star: "+e.notice);
        said=e.noticeRevision;
        for(int i=0;i<100;i++){e.hour+=.0055f;if(i%5==0)sky.look(e);talk.tick(e,.1f);}
        check(e.noticeRevision==said,"once");
        e.expansion.weatherOverride=WeatherSystem.STORM;
        check(FridayTalk.LINES[talk.pick(e)].contains("vihar"),"of the storm");
        e.x+=12;
        check(!FridayTalk.together(e),"too far to hear him");
        Texts.english=true;
        for(String line:FridayTalk.STARS)check(Texts.t(line).startsWith("Friday: "),"in English too: "+line);
        for(String line:FridayTalk.LINES)check(Texts.t(line).startsWith("Friday: "),"in English too: "+line);
        Texts.english=false;
    }

    /** Standing about, he shows now and then what ails him. */
    private static void ailments(GameData data){
        GameEngine e=new GameEngine(data);
        e.expansion.weatherOverride=WeatherSystem.SUNNY;
        Reactions shows=new Reactions();
        for(int i=0;i<200;i++)shows.tick(e,.1f);
        check(e.deed.kind==Deed.NONE,"nothing ails him");
        e.walking=true;shows.tick(e,.1f);e.walking=false;
        e.energy=0;
        for(int i=0;i<24;i++)shows.tick(e,.1f);
        check(e.deed.kind==Deed.NONE,"not at once");
        shows.tick(e,.2f);
        check(e.deed.kind==Deed.PANT,"out of breath");
        int count=e.deed.count;
        e.deed.undo();
        for(int i=0;i<60;i++)shows.tick(e,.1f);
        check(e.deed.count==count,"and only now and then");
        for(int i=0;i<40;i++)shows.tick(e,.1f);
        check(e.deed.count>count,"again after a while");
        e.deed.undo();e.walking=true;
        for(int i=0;i<200;i++)shows.tick(e,.1f);
        check(e.deed.kind==Deed.NONE,"not on his way");
        e.walking=false;e.energy=80;e.expansion.wet=100;
        for(int i=0;i<200;i++)shows.tick(e,.1f);
        check(e.deed.kind==Deed.SHAKE,"wet through");
    }

    private static void kitchen(GameData data)throws Exception{
        int pairs=0;
        for(int id=0;id<data.items.length;id++){
            boolean needsFire=data.items[id].attributes[1]==GameEngine.CAMPFIRE_ITEM;
            check(needsFire==(Kitchen.cooked(id)>=0),"what needs the fire can be cooked: "+data.items[id].name);
            if(!needsFire)continue;
            pairs++;
            GameData.Item raw=data.items[id],made=data.items[Kitchen.cooked(id)];
            check(Kitchen.raw(Kitchen.cooked(id))==id,"pair of "+raw.name);
            check(made.name.matches("(Sült|Főtt) .*")&&made.name.endsWith(raw.name.substring(1)),made.name);
            check(made.english.matches("(Roasted|Boiled) .*"),made.english);
            check(made.attributes[1]==0&&made.attributes[3]==raw.attributes[3]&&made.attributes[4]==raw.attributes[4]
                &&made.attributes[6]==raw.attributes[6],"same effect, no fire: "+made.name);
        }
        check(pairs==Kitchen.PAIRS&&data.items[ExpansionCatalog.COOKED_VAKHAL].name.equals("Sült vakhal")&&data.items[144].name.equals("Sült fehér gomba")&&data.items[148].name.equals("Főtt rák"),"pairs "+pairs);

        GameEngine e=new GameEngine(data);
        int at=(int)e.y*180+(int)e.x,fire=-1;
        for(int to:new int[]{at+1,at-1,at+180,at-180})if(fire<0&&e.passable(to%180,to/180))fire=to;
        e.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        int clam=67,made=Kitchen.cooked(clam);
        e.inventory[clam]=3;e.food=50;e.water=50;e.health=50;
        try{Kitchen.cook(e,fire,clam,2,()->{throw new java.io.IOException("full");});check(false,"a failed save must be heard of");}
        catch(java.io.IOException expected){check(e.inventory[clam]==3&&e.inventory[made]==0,"nothing is cooked without a save");}
        check(Kitchen.cook(e,at+5*180,clam,1,()->{}).startsWith("Menj vissza"),"no fire, no cooking");
        check(Kitchen.cook(e,fire,0,1,()->{}).contains("nem kell"),"a mango is not cooked");
        check(Kitchen.cook(e,fire,clam,2,()->{}).equals("+2 Főtt kagyló")&&e.inventory[clam]==1&&e.inventory[made]==2,"two of three");
        check(e.deed.kind==Deed.COOK&&e.deed.item==made,"it turns over the fire first");
        // The save says so with a new number, and only then.
        byte[] cooked=e.encodeSave();
        check(java.nio.ByteBuffer.wrap(cooked).getInt()==0x43535641,"CSV11");
        GameEngine loaded=new GameEngine(data);loaded.load(cooked);
        check(loaded.inventory[made]==2&&loaded.inventory[clam]==1&&Arrays.equals(loaded.encodeSave(),cooked),"cooked food is saved");
        e.objects[fire]=0;
        check(e.consumptionRequirement(clam).startsWith("Szükséges")&&e.consumptionRequirement(made).isEmpty(),"away from the fire only the cooked one");
        float food=e.food;
        check(e.eat(made).equals("Elfogyasztottad: Főtt kagyló")&&e.food==food+data.items[clam].attributes[3],"eaten on the way");
        e.eat(made);e.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        e.inventory[ExpansionCatalog.HERB]=1;
        byte[] tenth=e.encodeSave();
        check(java.nio.ByteBuffer.wrap(tenth).getInt()==0x43535640,"CSV10 again once the cooked food is gone");
        e.inventory[made]=1;
        check(e.encodeSave().length==tenth.length+2*4*(160-Kitchen.FIRST),"CSV10 keeps its 144 items, CSV11 has both lists longer");
        e.inventory[made]=0;
        GameEngine older=new GameEngine(data);older.load(tenth);
        check(older.inventory[ExpansionCatalog.HERB]==1&&older.inventory[made]==0,"a save of before loads");
    }

    public static void main(String[] args)throws Exception{
        GameData data=new GameData(Files.newInputStream(Path.of(args[0])));

        // Catalog: original 120/45 preserved, 24 new items, 19 new recipes, HU+EN.
        check(data.items.length==ExpansionCatalog.TOTAL_ITEMS,"144 items, 16 cooked foods, the torch and the second wave");
        check(ExpansionCatalog.TORCH==160&&ExpansionCatalog.EXTRA_FIRST==161&&ExpansionCatalog.SNAKE_STEW==ExpansionCatalog.EXTRA_FIRST+ExpansionCatalog.ITEMS2.length-1
            &&ExpansionCatalog.COOKED_VAKHAL==178&&ExpansionCatalog.TOTAL_ITEMS==179,"second-wave ids pinned after the torch");
        kitchen(data);
        satchel(data);
        ailments(data);
        words(data);
        keepsakes(data);
        washed(data);
        visits(data);redrawnCoast(data);
        check(data.recipes.length==45+ExpansionCatalog.RECIPES.length,"recipes appended");
        check(ExpansionCatalog.RECIPES.length>=15&&ExpansionCatalog.RECIPES.length<=32,
            "15-32 new recipes: "+ExpansionCatalog.RECIPES.length);
        Set<String> names=new HashSet<>();
        for(int id=0;id<ExpansionCatalog.TOTAL_ITEMS;id++){
            check(names.add(data.items[id].name),"distinct name "+id);
            check(!data.items[id].description.isBlank(),"description "+id);
            check(ItemArtMap.artKey(id).equals("none")==(id==95),"art key "+id);
        }
        for(ExpansionCatalog.ItemDef def:ExpansionCatalog.ITEMS)
            check(!def.hu().isEmpty()&&!def.en().isEmpty()
                &&!def.descHu().isEmpty()&&!def.descEn().isEmpty(),"HU/EN "+def.hu());
        for(ExpansionCatalog.ItemDef def:ExpansionCatalog.ITEMS2)
            check(!def.hu().isEmpty()&&!def.en().isEmpty()
                &&!def.descHu().isEmpty()&&!def.descEn().isEmpty(),"HU/EN "+def.hu());
        for(ExpansionCatalog.RecipeDef r:ExpansionCatalog.RECIPES){
            check(r.item()>=120&&r.item()<ExpansionCatalog.TOTAL_ITEMS,"recipe result "+r.item());
            for(int[] pair:r.ingredients())
                check(pair[0]>=0&&pair[0]<ExpansionCatalog.TOTAL_ITEMS&&pair[1]>0,"ingredient "+r.item());
            for(int[] pair:r.tools())
                check(pair[0]>=0&&pair[0]<ExpansionCatalog.TOTAL_ITEMS&&pair[1]>0,"tool "+r.item());
        }
        check(QuestCatalog.DEFS.length==38,"38 quests with endgame");

        // Painted expansion atlases: every new item has its own cell on
        // sheet 7 (120-135) or 8 (136-143), no Canvas fallback, no sharing.
        Set<String> expansionArt=new HashSet<>();
        for(int id=120;id<144;id++){
            check(ItemArtMap.SHEET[id]==(id<136?ItemArtMap.EXPANSION_SHEET:ItemArtMap.EXPANSION2_SHEET),
                "expansion sheet "+id);
            check(ItemArtMap.CELL[id]==(id<136?id-120:id-136),"expansion cell "+id);
            check(expansionArt.add(ItemArtMap.artKey(id)),"own painted cell "+id);
        }

        // QA FPS meter statistics (device numbers only exist after a real
        // phone measurement; here the maths is audited on synthetic frames).
        PerfMeter perf=new PerfMeter();
        perf.start("2D");
        for(int i=0;i<600;i++)perf.record(16_666_667L); // steady 60 FPS
        perf.record(900_000_000L); // pause gap must be ignored
        check(perf.frames()==600,"perf frames "+perf.frames());
        check(Math.abs(perf.avgFps()-60)<0.1,"perf avg fps "+perf.avgFps());
        check(Math.abs(perf.p95FrameMs()-16.67)<0.01,"perf p95 "+perf.p95FrameMs());
        perf.record(100_000_000L); // one 100 ms stutter
        check(perf.worstFrameMs()==100,"perf worst "+perf.worstFrameMs());
        check(perf.lowFps()<60,"perf low fps "+perf.lowFps());
        perf.stop();
        perf.record(16_666_667L);
        check(perf.frames()==601,"perf stops recording");
        check(perf.summary().contains("FPS"),"perf summary");

        // Weather: deterministic schedule, calm day 1, forecast, gentle factors.
        check(WeatherSystem.scheduled(1,0)==WeatherSystem.SUNNY,"day1 sunny");
        for(int day=2;day<60;day++)for(int block=0;block<4;block++){
            int w=WeatherSystem.scheduled(day,block);
            check(w>=0&&w<=5,"weather range");
            check(w==WeatherSystem.scheduled(day,block),"weather deterministic");
        }
        check(WeatherSystem.next(3,23)==WeatherSystem.scheduled(4,0),"forecast wraps day");
        check(WeatherSystem.waterFactor(WeatherSystem.HEAT)>1f,"heat thirsts");
        check(WeatherSystem.sailingBlocked(WeatherSystem.STORM),"storm blocks sailing");
        check(WeatherSystem.needsLight(WeatherSystem.FOG),"fog needs light");
        check(!WeatherSystem.warning(WeatherSystem.STORM).isEmpty(),"storm warning");
        for(int w=0;w<6;w++)
            check(!WeatherSystem.NAMES[w].isEmpty()&&!WeatherSystem.NAMES_EN[w].isEmpty(),
                "weather HU/EN "+w);

        // Fog Island connectivity: BFS over passable tiles from the harbor.
        GameEngine fog=new GameEngine(data);
        fog.startQaFogIsland(()->{});
        check(fog.inFog(),"QA lands on Fog Island");
        Set<Integer> seen=new HashSet<>();
        ArrayDeque<int[]> queue=new ArrayDeque<>();
        queue.add(new int[]{FogIsland.ARRIVAL_X,FogIsland.ARRIVAL_Y});
        seen.add(FogIsland.HARBOR_TILE);
        while(!queue.isEmpty()){
            int[] cur=queue.poll();
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                int nx=cur[0]+d[0],ny=cur[1]+d[1];
                int tile=ny*180+nx;
                if(nx<0||ny<0||nx>=FogIsland.SIZE||ny>=FogIsland.SIZE||seen.contains(tile))continue;
                // Objects block their own tile; reachable means passable or
                // adjacent to a reachable tile (interaction reach).
                if(fog.passable(nx,ny)){seen.add(tile);queue.add(new int[]{nx,ny});}
            }
        }
        int[][] targets={{8,29},{6,15},{24,19},{18,11},{30,7},{34,24},{20,35}};
        String[] labels={"camp","forest","spring","cave mouth","lighthouse","wreck","harbor"};
        for(int i=0;i<targets.length;i++){
            int tx=targets[i][0],ty=targets[i][1];
            boolean near=false;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)
                if(seen.contains((ty+dy)*180+tx+dx))near=true;
            check(near,"Fog Island reachable: "+labels[i]);
        }
        check(fog.navigate(FogIsland.LIGHTHOUSE_X,FogIsland.LIGHTHOUSE_Y+1)
            ||seen.contains((FogIsland.LIGHTHOUSE_Y+1)*180+FogIsland.LIGHTHOUSE_X),
            "pathfinding to lighthouse approach");

        // Spring drink, treasure one-time, lighthouse chain, rescue, endless.
        fog.x=FogIsland.SPRING_X+.5f;fog.y=FogIsland.SPRING_Y+.5f;fog.water=20;
        check(fog.drinkSpring(()->{}).contains("forrásból")&&fog.water==100,"spring drink");
        fog.x=FogIsland.CAVE_X+.5f;fog.y=FogIsland.CAVE_Y+1.5f;fog.selected=FogIsland.CAVE_TILE;
        String treasure=fog.interact(()->{});
        check(fog.inventory[ExpansionCatalog.TREASURE]==1,"treasure picked: "+treasure);
        check(fog.expansion.endgame(ExpansionState.END_TREASURE),"treasure flag");
        fog.x=FogIsland.LIGHTHOUSE_X+.5f;fog.y=FogIsland.LIGHTHOUSE_Y+.5f;
        check(fog.repairLighthouse(()->{}).contains("hiányzik"),"lighthouse needs parts");
        fog.inventory[ExpansionCatalog.SIGNAL_PART]++;
        fog.inventory[ExpansionCatalog.LIGHTHOUSE_LENS]++;
        fog.inventory[ExpansionCatalog.CHARCOAL]+=2;
        fog.inventory[ExpansionCatalog.RESIN]++;
        check(fog.signalRescueShip(()->{}).contains("Előbb"),"rescue needs lighthouse");
        check(fog.repairLighthouse(()->{}).contains("fénye"),"lighthouse repaired");
        check(fog.inventory[ExpansionCatalog.CHARCOAL]==0,"parts consumed");
        check(fog.repairLighthouse(()->{}).contains("már működik"),"repair one-time");
        check(fog.signalRescueShip(()->{}).contains("Jelzést"),"rescue signal");
        check(fog.signalRescueShip(()->{}).contains("már tudja"),"rescue one-time");
        check(fog.chooseEndless(()->{}).contains("Végtelen"),"endless chosen");
        check(fog.explorationPercent()>0&&fog.explorationPercent()<=100,"exploration %");

        // Return always works, even in a storm.
        fog.expansion.weatherOverride=WeatherSystem.STORM;
        fog.x=FogIsland.ARRIVAL_X+.5f;fog.y=FogIsland.ARRIVAL_Y+.5f;
        check(fog.returnFromFogIsland(()->{}).contains("Visszaértél"),"storm return");
        check(fog.inReef(),"back on reef");

        // Expedition preparation gates.
        GameEngine reef=new GameEngine(data);
        reef.startQaReefAdventure(()->{});
        reef.x=QuietReef.ARRIVAL_X+.5f;reef.y=QuietReef.ARRIVAL_Y+.5f;
        reef.expansion.weatherOverride=WeatherSystem.SUNNY;
        check(!reef.expeditionRequirement().isEmpty(),"expedition needs supplies");
        reef.inventory[ExpansionCatalog.EXPEDITION_PACK]++;
        check(reef.expeditionRequirement().isEmpty(),"pack satisfies expedition");
        reef.expansion.weatherOverride=WeatherSystem.STORM;
        check(reef.sailToFogIsland(()->{}).contains("Viharban"),"storm blocks expedition");
        reef.expansion.weatherOverride=WeatherSystem.SUNNY;
        boolean rolledBack=false;
        try{reef.sailToFogIsland(()->{throw new IOException("disk");});}
        catch(IOException e){rolledBack=true;}
        check(rolledBack&&reef.inReef()
            &&reef.inventory[ExpansionCatalog.EXPEDITION_PACK]==1,"expedition rollback");
        int sailing=QuestCatalog.indexOf("side_sail");
        check(reef.expansion.expeditions==0&&reef.expansion.sails==0
            &&reef.quests.progress(sailing)==0,"failed expedition restores counters and quest");
        byte[][] committed=new byte[1][];
        check(reef.sailToFogIsland(()->committed[0]=reef.encodeSave()).contains("Ködsziget"),"expedition sails");
        GameEngine reopened=new GameEngine(data);
        reopened.load(committed[0]);
        check(reopened.inFog()&&reopened.expansion.expeditions==1&&reopened.expansion.sails==1
            &&reopened.quests.progress(sailing)==1,"retry persists arrival and quest exactly once");
        check(reef.inventory[ExpansionCatalog.EXPEDITION_PACK]==0,"pack consumed");
        check(reef.expansion.expeditions==1,"expedition counted");

        // Crafting: ingredient consumption + structure placement + unique stat.
        GameEngine craft=new GameEngine(data);
        craft.inventory[38]=4;craft.inventory[91]=1;
        String made=craft.craftAndSave(ExpansionCatalog.DRYING_RACK,()->{});
        check(made.contains("Szárítóállvány"),"rack crafted: "+made);
        check(craft.inventory[38]==0&&craft.inventory[91]==0,"ingredients consumed");
        check(craft.findObject(ExpansionCatalog.DRYING_RACK)>=0,"rack placed");
        check(craft.expansion.uniqueCrafted()>=1,"unique crafted stat");
        craft.inventory[1]=1;craft.inventory[76]=1;
        craft.craftAndSave(ExpansionCatalog.COIR,()->{});
        check(craft.inventory[ExpansionCatalog.COIR]==1&&craft.inventory[76]==1,
            "coir crafted, knife kept");

        // Camp storage capacity grows with the reinforced chest nearby.
        GameEngine camp=new GameEngine(data);
        int flag=camp.findObject(17);
        camp.x=flag%180+.5f;camp.y=flag/180+1.5f;
        check(camp.campStorageCapacity()==300,"base storage 300");
        camp.inventory[ExpansionCatalog.BIG_CHEST]=1;
        // Place chest beside the flag through the crafting placement path.
        camp.inventory[37]=4;camp.inventory[ExpansionCatalog.RESIN]=1;
        camp.inventory[13]=2;camp.inventory[77]=1;
        camp.craftAndSave(ExpansionCatalog.BIG_CHEST,()->{});
        check(camp.findObject(ExpansionCatalog.BIG_CHEST)>=0,"chest placed");
        check(camp.campStorageCapacity()==1000,"chest storage 1000");

        int chest=camp.findObject(ExpansionCatalog.BIG_CHEST);
        camp.selected=chest;
        check(camp.canOpenCampStorage(chest)&&!camp.restTarget(),"Chest is storage, not a resting place");
        check(!camp.shortRest(chest,()->{throw new AssertionError("Chest rest attempted to save");}),
            "Short rest cannot start at the chest");
        float before=camp.hour;
        check(camp.longRest(chest,()->{throw new AssertionError("Chest rest attempted to save");})
            .contains("Menj vissza")&&camp.hour==before,"Chest cannot advance the clock by resting");

        GameEngine stormCamp=new GameEngine(data);
        stormCamp.objects[flag]=10; // Item 9, a tent at the camp.
        stormCamp.x=flag%180+.5f;
        stormCamp.y=flag/180+1.5f;
        stormCamp.health=40;
        stormCamp.expansion.weatherOverride=WeatherSystem.STORM;
        check(stormCamp.campPreview(flag).contains("Élet: 40 → 82"),"Storm preview includes reduced recovery");
        stormCamp.longRest(flag,()->{});
        check(stormCamp.health==82,"Storm rest matches the preview");

        int rope=13;
        camp.inventory[rope]=1001;
        check(!camp.transferCampItems(flag,rope,1001,false,
            ()->{throw new AssertionError("Over-capacity transfer attempted to save");}),
            "Reinforced chest refuses the 1001st item");
        check(camp.inventory[rope]==1001&&camp.campAmount(rope)==0,"Rejected deposit keeps both counts");
        check(camp.transferCampItems(flag,rope,1000,false,()->{}),"Reinforced chest accepts exactly 1000");

        // Place a second camp outside the chest's range, on an empty dry tile.
        int otherCamp=-1;
        for(int z=2;z<178&&otherCamp<0;z++)for(int x=2;x<178;x++){
            if(Math.hypot(x-chest%180,z-chest/180)>4
                &&camp.passable(x,z)&&camp.objectAt(z*180+x)<0){
                otherCamp=z*180+x;
                break;
            }
        }
        check(otherCamp>=0,"Second camp found");
        camp.objects[otherCamp]=18; // Item 17, camp flag.
        camp.x=otherCamp%180+.5f;
        camp.y=otherCamp/180+.5f;
        GameEngine resumedCamp=new GameEngine(data);
        resumedCamp.load(camp.encodeSave());
        check(resumedCamp.campStorageCapacity()==300&&resumedCamp.campAmount(rope)==1000,
            "Reload at a camp out of chest range keeps all stored items");
        check(!resumedCamp.transferCampItems(otherCamp,rope,1,false,
            ()->{throw new AssertionError("Deposit above reduced capacity attempted to save");}),
            "Reduced capacity blocks new deposits");
        try{
            resumedCamp.transferCampItems(otherCamp,rope,701,true,
                ()->{throw new IOException("test write failure");});
            throw new AssertionError("Withdrawal did not propagate the write failure");
        }catch(IOException expected){
            check(resumedCamp.inventory[rope]==1&&resumedCamp.campAmount(rope)==1000,
                "Failed withdrawal rolls back both counts above the reduced capacity");
        }
        byte[][] campSave={null};
        check(resumedCamp.transferCampItems(otherCamp,rope,701,true,
            ()->campSave[0]=resumedCamp.encodeSave()),"Withdrawal succeeds after retry");
        resumedCamp.load(campSave[0]);
        check(resumedCamp.inventory[rope]==702&&resumedCamp.campAmount(rope)==299,
            "Reload keeps the retry result exactly once");
        check(resumedCamp.transferCampItems(otherCamp,rope,1,false,()->{})
            &&resumedCamp.campStoredTotal()==300,"Deposits resume up to the exact base capacity");

        // Rain collector and fish trap interactions.
        GameEngine rain=new GameEngine(data);
        rain.startQaFogIsland(()->{});
        rain.expansion.weatherOverride=WeatherSystem.RAIN;
        int rackTile=rain.findObject(9);
        rain.objects[0]=0; // keep arrays untouched; place via fog objects below
        // Use interact on a collector placed next to the player on Fog Island.
        rain.x=20.5f;rain.y=35.5f;
        // fogObjects is private; place through craft instead.
        rain.inventory[38]=3;rain.inventory[12]=1;rain.inventory[91]=1;
        rain.craftAndSave(ExpansionCatalog.RAIN_COLLECTOR,()->{});
        int collector=rain.findObject(ExpansionCatalog.RAIN_COLLECTOR);
        check(collector>=0,"collector placed");
        rain.x=collector%180+.5f;rain.y=collector/180+1.5f;rain.selected=collector;
        check(rain.interact(()->{}).contains("üres"),"nothing in it before it has rained");
        rain.advanceTime(1);rain.selected=collector;
        String collected=rain.interact(()->{});
        check(rain.inventory[ExpansionCatalog.RAINWATER]>=1,"rain collected: "+collected);
        rain.expansion.weatherOverride=WeatherSystem.SUNNY;
        rain.selected=collector;
        String dry=rain.interact(()->{});
        check(dry.contains("üres"),"one hour, one portion: "+dry);

        GameEngine trapCamp=new GameEngine(data);
        int trap=ExpansionCatalog.FISH_TRAP;
        for(int[] part:data.recipe(trap).ingredients)trapCamp.inventory[part[0]]=part[1];
        check(trapCamp.craft(trap).startsWith("Elkészült"),"Fish trap built");
        int trapTile=trapCamp.findObject(trap);
        trapCamp.selected=trapTile;
        trapCamp.inventory[40]=1_000_000;
        int previousCatch=trapCamp.expansion.fishTrapDay;
        check(trapCamp.interact(()->{throw new AssertionError("Full trap collection tried to save");})
            .contains("nem fér több")&&trapCamp.expansion.fishTrapDay==previousCatch,
            "Full backpack leaves the trap catch available");
        trapCamp.inventory[40]--;
        byte[][] catchSave={null};
        trapCamp.interact(()->catchSave[0]=trapCamp.encodeSave());
        trapCamp.load(catchSave[0]);
        check(trapCamp.inventory[40]==1_000_000&&trapCamp.expansion.fishTrapDay==trapCamp.day,
            "Retry saves exactly one catch");
        trapCamp.selected=trapTile;
        trapCamp.inventory[40]--;
        check(trapCamp.interact(()->{}).contains("ma már")&&trapCamp.inventory[40]==999_999,
            "Reload cannot award the same catch twice");

        // CSV10 round trip + untouched save stays older + corrupt rejection.
        GameEngine fresh=new GameEngine(data);
        byte[] untouched=fresh.encodeSave();
        int version=new DataInputStream(new ByteArrayInputStream(untouched)).readInt();
        check(version!=0x43535640,"untouched save is not CSV10");
        GameEngine fromOld=new GameEngine(data);
        fromOld.load(untouched);
        check(fromOld.expansion.isDefault()&&!fromOld.inFog(),"old save defaults");
        fog.expansion.weatherOverride=WeatherSystem.FOG;
        fog.inventory[ExpansionCatalog.HERB]=3;
        byte[] saved=fog.encodeSave();
        // This engine lit the lighthouse above, so its lamp fuel (Nova state)
        // makes the save a CSV13; a second-wave-free expansion save stays CSV10.
        check(new DataInputStream(new ByteArrayInputStream(saved)).readInt()==0x43535643,
            "expansion save with lamp fuel is CSV13");
        GameEngine restored=new GameEngine(data);
        restored.load(saved);
        check(restored.inventory[ExpansionCatalog.HERB]==3,"new item survives save");
        check(restored.expansion.endgame(ExpansionState.END_LIGHTHOUSE),"endgame survives");
        check(restored.expansion.weatherOverride==WeatherSystem.FOG,"weather override survives");
        byte[] corrupt=saved.clone();
        corrupt[corrupt.length-20]^=0x5a;
        // Fix CRC so only the expansion block validation can reject it.
        java.util.zip.CRC32 crc=new java.util.zip.CRC32();
        crc.update(corrupt,0,corrupt.length-8);
        java.nio.ByteBuffer.wrap(corrupt).putLong(corrupt.length-8,crc.getValue());
        boolean rejected=false;
        try{new GameEngine(data).load(corrupt);}catch(IOException e){rejected=true;}
        check(rejected,"corrupt CSV10 block rejected");

        // Statistics hooks via quest events.
        GameEngine stats=new GameEngine(data);
        stats.recordQuestEvent(QuestManager.EV_PICKUP,0);
        stats.recordQuestEvent(QuestManager.EV_CRAFT,ExpansionCatalog.LANTERN);
        stats.recordQuestEvent(QuestManager.EV_EAT,-1);
        check(stats.expansion.pickups==1&&stats.expansion.crafts==1
            &&stats.expansion.eats==1,"statistics counted");
        check(stats.expansion.uniqueCrafted()==1,"unique crafted counted");

        // QA weather entry.
        GameEngine qa=new GameEngine(data);
        qa.startQaWeatherEndgame(()->{});
        check(qa.weather()==WeatherSystem.STORM,"QA storm");
        check(qa.inventory[ExpansionCatalog.SIGNAL_PART]==1,"QA parts ready");

        System.out.println("ExpansionChecks OK "+checks);
    }
}
