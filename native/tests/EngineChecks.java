package hu.crusoe.standalone;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

public final class EngineChecks {
    static GameData data;
    static int passed;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);passed++;System.out.println("PASS "+message);}
    static void saveVersionChecks()throws IOException {
        GameEngine engine=new GameEngine(data);
        engine.direction=3;
        engine.selected=engine.findObject(76);
        check(engine.selected>=0,"Round-trip starts with a real selectable object");
        File file=Files.createTempFile("crusoe-world-state-",".save").toFile();
        try {
            engine.save(file);
            byte[] valid=Files.readAllBytes(file.toPath());
            GameEngine restored=new GameEngine(data);
            restored.load(file);
            check(restored.direction==3&&restored.selected==engine.selected,"V5 preserves facing and the selected object");

            int coveBytes=2+24*24, clothingBytes=4;
            int facingOffset=valid.length-Long.BYTES-clothingBytes-coveBytes-Integer.BYTES-2;
            byte[] legacyV4=Arrays.copyOf(valid,valid.length-clothingBytes);
            ByteBuffer.wrap(legacyV4).putInt(0x43535634);
            withSaveChecksum(legacyV4);
            Files.write(file.toPath(),legacyV4);
            restored.load(file);
            check(restored.direction==3&&restored.selected==engine.selected,"V4 remains readable without equipped items");
            int raftOffset=facingOffset+1+Integer.BYTES;
            byte[] legacyV2=Arrays.copyOf(valid,valid.length-clothingBytes-coveBytes-1);
            ByteBuffer.wrap(legacyV2).putInt(0x43535632);
            withSaveChecksum(legacyV2);
            Files.write(file.toPath(),legacyV2);
            restored.load(file);
            check(restored.direction==3&&restored.selected==engine.selected&&!restored.afloat(),
                "V2 save retains its target and defaults to no active raft");

            byte[] legacyV3=Arrays.copyOf(valid,valid.length-clothingBytes-coveBytes);
            int positionOffset=Integer.BYTES+Short.BYTES+data.sourceHash.length();
            ByteBuffer.wrap(legacyV3).putInt(0x43535633).putFloat(positionOffset,97.5f).putFloat(positionOffset+Float.BYTES,96.5f);
            legacyV3[raftOffset]=1;
            withSaveChecksum(legacyV3);
            Files.write(file.toPath(),legacyV3);
            restored.load(file);
            check(restored.afloat()&&restored.x==97.5f&&restored.y==96.5f&&restored.findObject(84)>=0,
                "V3 restores a sailing raft on the original island");

            byte[] unknownVersion=valid.clone();
            ByteBuffer.wrap(unknownVersion).putInt(0x43535639);
            byte[] invalidFacing=valid.clone();
            invalidFacing[facingOffset]=4;
            byte[] invalidTarget=valid.clone();
            ByteBuffer.wrap(invalidTarget).putInt(facingOffset+1,engine.objects.length);
            byte[] raftOnLand=valid.clone();
            raftOnLand[raftOffset]=1;
            byte[] invalidArea=valid.clone();
            invalidArea[raftOffset+1]=2;
            byte[] unseenCove=valid.clone();
            unseenCove[raftOffset+1]=1;
            byte[] invalidCoveItem=valid.clone();
            invalidCoveItem[raftOffset+3]=(byte)121;
            byte[] invalidClothing=valid.clone();
            invalidClothing[valid.length-Long.BYTES-clothingBytes]=(byte)110; // A shoe in the hat slot.
            for(byte[] malformed:new byte[][]{unknownVersion,invalidFacing,invalidTarget,raftOnLand,invalidArea,unseenCove,invalidCoveItem,invalidClothing}){
                withSaveChecksum(malformed);
                Files.write(file.toPath(),malformed);
                try {
                    restored.load(file);
                    throw new AssertionError("Invalid version or world state accepted");
                } catch(IOException expected) {
                    check(restored.direction==3&&restored.selected==engine.selected&&restored.afloat()&&restored.x==97.5f,
                        "A valid checksum cannot make an unknown version or invalid world state apply");
                }
            }

            int palm=0;
            while(!engine.coconutPalm(palm))palm++;
            engine.objects[palm]=0;
            engine.selected=palm;
            engine.save(file);
            restored.load(file);
            check(restored.selected==palm,"V4 keeps a selected palm without a world object");

            int empty=0;
            while(engine.objects[empty]!=0||engine.coconutPalm(empty))empty++;
            engine.selected=empty;
            engine.save(file);
            restored.load(file);
            check(restored.selected==-1,"V4 drops a selection that no longer has a target");
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }
    static void withSaveChecksum(byte[] bytes){
        CRC32 checksum=new CRC32();
        checksum.update(bytes,0,bytes.length-Long.BYTES);
        ByteBuffer.wrap(bytes).putLong(bytes.length-Long.BYTES,checksum.getValue());
    }

    private static void movableCampChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int flag=game.findObject(17);
        game.x=flag%180+.5f;game.y=flag/180+1.5f;
        int bed=(flag/180+2)*180+flag%180;
        game.objects[bed]=(byte)(GameEngine.SINGLE_BED_ITEM+1);
        check(game.canPackCampItem(bed),"Bed can be picked up");
        check(game.packCampItem(bed,()->{}),"Bed packs into the backpack");
        check(game.inventory[GameEngine.SINGLE_BED_ITEM]==1&&game.objectAt(bed)<0,"Packed bed leaves the world");
        check(game.placeCampItem(GameEngine.SINGLE_BED_ITEM,()->{}),"Bed can be set down elsewhere");
        check(game.inventory[GameEngine.SINGLE_BED_ITEM]==0&&game.findObject(GameEngine.SINGLE_BED_ITEM)>=0,"Placed bed is back in the world");
        check(!game.canPackCampItem(flag),"Flag stays put");
        check(GameEngine.isMovableCampItem(ExpansionCatalog.HAMMOCK)&&!GameEngine.isMovableCampItem(10),"Hammock moves, hut does not");
    }
    private static void nearbyHunt()throws Exception {
        GameEngine game=new GameEngine(data);
        Arrays.fill(game.objects,(byte)0);
        int tile=(int)game.y*180+(int)game.x;
        game.objects[tile-1]=5;game.objects[tile+1]=44;
        game.inventory[81]=1;game.inventory[45]=1;
        check(game.startHarvest(81,tile-1,31).isEmpty(),"Two-target hunt starts");
        HarvestGame hunt=game.harvest;
        check(hunt.other()!=null&&hunt.other().tile()==tile+1,"Second animal keeps its world tile");
        // Find an aim whose descending arrow hits the closer animal.
        outer:for(int angle=70;angle<=85;angle++){
            hunt.aim(angle,40);
            for(int step=1;step<180;step++){
                HarvestGame.ShotPoint tip=hunt.bowPreview(step*.01f);
                if(tip.hit()&&tip.x()<300)break outer;
            }
        }
        hunt.action();
        for(int i=0;i<80&&hunt.flying&&!hunt.finished;i++)hunt.update(.05f);
        check(hunt.won&&hunt.earnedItem()==43,"Prediction and hit agree on the second animal");
        try{
            game.finishHarvestAndSave(()->{throw new IOException("disk");});
            throw new AssertionError("Failed hunt write ignored");
        }catch(IOException expected){
            check(game.objectAt(tile+1)==43&&game.inventory[43]==0&&game.harvest==hunt,
                "Failed save restores the actual prey and result");
        }
        game.finishHarvestAndSave(()->{});
        game.finishHarvest();
        GameEngine loaded=new GameEngine(data);
        loaded.load(game.encodeSave());
        check(loaded.objectAt(tile-1)==4&&loaded.objectAt(tile+1)==-1&&loaded.inventory[43]==1
                &&loaded.inventory[4]==0&&loaded.inventory[45]==0,"Only the hit animal is awarded once after reload");
    }

    private static void workshopChains()throws Exception {
        for(int[] chain:new int[][]{{87,88,16},{118,117},{60,34},{82,16}}){
            GameEngine game=new GameEngine(data);
            int product=chain[0];
            // Clear loose objects for this fixture, retaining terrain and obstacles.
            Arrays.fill(game.objects,(byte)0);
            GameData.Recipe recipe=data.recipe(product);
            boolean clear=false;
            outer:for(int y=3;y<177;y++){
                site:for(int x=3;x<177;x++){
                    for(int dy=-1;dy<=0;dy++)for(int dx=-1;dx<=1;dx++){
                        if(!game.passable(x+dx,y+dy)||data.tile(GameData.TERRAIN,x+dx,y+dy)==4)
                            continue site;
                    }
                    game.x=x+.5f;game.y=y+.5f;clear=true;
                    break outer;
                }
            }
            check(clear,"Workshop site found");
            game.objects[((int)game.y-1)*180+(int)game.x]=(byte)(recipe.context+1);
            for(int i=1;i<chain.length;i++){
                GameData.Recipe station=data.recipe(chain[i]);
                for(int[] part:station.ingredients)game.inventory[part[0]]+=part[1];
                for(int[] tool:station.tools)game.inventory[tool[0]]+=tool[1];
                check(game.craft(chain[i]).startsWith("Elkészült"),"Workshop built "+chain[i]);
            }
            for(int[] part:recipe.ingredients)game.inventory[part[0]]+=part[1];
            for(int[] tool:recipe.tools)if(!GameEngine.isWorkshop(tool[0]))game.inventory[tool[0]]+=tool[1];
            GameEngine loaded=new GameEngine(data);
            loaded.load(game.encodeSave());
            check(loaded.missing(recipe).isEmpty(),"Reloaded workshops supply "+product+" "+loaded.missing(recipe));
            for(int i=1;i<chain.length;i++){
                int tile=loaded.findObject(chain[i]);
                check(tile>=0&&loaded.inventory[chain[i]]==0,"Real placed station "+chain[i]);
                loaded.objects[tile]=0;
                int[] before=loaded.inventory.clone();
                check(!loaded.craft(product).startsWith("Elkészült")&&Arrays.equals(before,loaded.inventory),
                    "Missing station consumes nothing "+chain[i]);
                loaded.objects[tile]=(byte)(chain[i]+1);
            }
            check(loaded.craft(product).startsWith("Elkészült"),"Workshop produces "+product);
            for(int i=1;i<chain.length;i++)check(loaded.toolAmount(chain[i])==1,"Station retained "+chain[i]);
        }
    }

    private static void campStorageChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int rope=13,flag=game.findObject(17);
        game.inventory[rope]=3;
        game.inventory[109]=1;
        game.x=0;game.y=0;
        check(game.toggleClothing(109,()->{}),"Camp storage fixture has equipped shoes");
        check(!game.transferCampItems(flag,rope,1,false,()->{}),"Camp storage requires a nearby camp");
        game.x=flag%180+.5f;game.y=flag/180+1.5f;
        byte[] empty=game.encodeSave();
        check(ByteBuffer.wrap(empty).getInt()==0x43535635,"An empty camp still saves as CSV5");
        check(!game.transferCampItems(flag,109,1,false,()->{}),"A worn item cannot be stored from the backpack");
        check(!game.transferCampItems(flag,rope,4,false,()->{}),"Storage rejects a quantity larger than the backpack");
        try {
            game.transferCampItems(flag,rope,2,false,()->{throw new IOException("test write failure");});
            throw new AssertionError("A storage save failure must be propagated");
        }catch(IOException expected){
            check(game.inventory[rope]==3&&game.campAmount(rope)==0,"Storage rolls both sides back on a save failure");
        }
        check(game.transferCampItems(flag,rope,2,false,()->{})
            &&game.inventory[rope]==1&&game.campAmount(rope)==2,"A stored stack is removed from the backpack");
        byte[] saved=game.encodeSave();
        check(ByteBuffer.wrap(saved).getInt()==0x43535636,"A nonempty camp uses CSV6");

        GameEngine restored=new GameEngine(data);
        restored.load(saved);
        check(restored.inventory[rope]==1&&restored.campAmount(rope)==2&&restored.isWorn(109),
            "CSV6 keeps the backpack, storage and worn gear distinct");
        byte[] malformed=saved.clone();
        ByteBuffer.wrap(malformed).putInt(malformed.length-Long.BYTES-(120-rope)*Integer.BYTES,-1);
        withSaveChecksum(malformed);
        try {
            restored.load(malformed);
            throw new AssertionError("A negative camp stack was accepted");
        }catch(IOException expected){
            check(restored.inventory[rope]==1&&restored.campAmount(rope)==2,"Malformed CSV6 cannot change live inventory or camp storage");
        }
        int cabin=flag+1;
        restored.objects[cabin]=11;
        check(restored.transferCampItems(cabin,rope,2,true,()->{})
            &&restored.inventory[rope]==3&&restored.campAmount(rope)==0,"A cabin can retrieve items placed at the flag");
        restored.load(saved);
        restored.load(empty);
        check(restored.campAmount(rope)==0&&restored.inventory[rope]==3,"CSV5 loads an empty camp without losing the backpack");
    }
    private static void journalStoredCampChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int flag=game.findObject(17),knife=game.findObject(76);
        check(flag>=0&&knife>=0,"Journal storage fixture starts with the flag camp and the knife");
        game.objects[knife]=0;
        game.inventory[76]=1;
        game.x=flag%180+.5f;game.y=flag/180+1.5f;
        check(game.transferCampItems(flag,76,1,false,()->{}),"The knife can be stored at the flag camp");
        JourneyJournal.Entry storedKnife=JourneyJournal.current(game);
        check(storedKnife.title().contains("tároló")&&storedKnife.guidance().contains("késed"),
            "Journal sends the player to the stored knife instead of skipping it: "+storedKnife.title());
        check(game.transferCampItems(flag,76,1,true,()->{}),"The stored knife can be taken back");
        game.inventory[9]=1;
        check(game.transferCampItems(flag,9,1,false,()->{}),"The tent can be stored at the flag camp");
        JourneyJournal.Entry storedTent=JourneyJournal.current(game);
        check(storedTent.title().contains("tároló")&&storedTent.guidance().contains("sátrad"),
            "Journal sends the player to the stored tent instead of crafting a new one: "+storedTent.title());
    }
    // A roaming animal may step onto the planned route, stop the walker, or briefly
    // close the only path. Wait a moment and re-plan instead of failing the walkthrough.
    static final int APPROACH_REPLANS=60;
    static void approach(GameEngine e,int tile){approach(e,tile,null);}
    // The optional hook runs before each walking frame so a test can move an animal mid-walk.
    static void approach(GameEngine e,int tile,java.util.function.Consumer<GameEngine> beforeFrame){
        int limit=20000;
        boolean planned=false;
        for(int attempt=0;attempt<APPROACH_REPLANS&&limit>0&&!e.isDead();attempt++){
            if(planned&&e.near(tile,1.8f))break;
            if(e.navigate(tile%180,tile/180))planned=true;
            else for(int wait=0;wait<20&&limit>0;wait++,limit--)e.update(.05f,0,0); // let animals move on
            while(!e.route.isEmpty()&&limit-->0){
                if(beforeFrame!=null)beforeFrame.accept(e);
                e.update(.05f,0,0);
            }
        }
        check(limit>0&&!e.isDead()&&e.near(tile,1.8f),
            "Reach tile "+tile+" with "+e.health+" life. Last notice: "+e.notice);
    }
    static int reachable(GameEngine e,int item){
        ArrayList<Integer> candidates=new ArrayList<>();
        for(int i=0;i<e.objects.length;i++)if(e.objectAt(i)==item)candidates.add(i);
        candidates.sort(Comparator.comparingDouble(i->Math.hypot(i%180+.5-e.x,i/180+.5-e.y)));
        for(int tile:candidates)if(e.navigate(tile%180,tile/180))return tile;
        throw new AssertionError("No reachable original item: "+item);
    }
    static void collect(GameEngine e,int item,int count){
        for(int i=0;i<count;i++){
            int tile=reachable(e,item),before=e.inventory[item];
            approach(e,tile);
            e.selected=tile;
            String result=e.interact();
            check(e.inventory[item]==before+1,"Collect "+data.items[item].name+": "+result);
            VoyageChecks.eatIfNeeded(e);
            if(e.health<64&&e.inventory[GameEngine.TENT_ITEM]>0){
                try{
                    if(e.placeTent(()->{})){
                        int camp=e.selected;
                        check(e.shortRest(camp,()->{})&&e.shortRest(camp,()->{})
                            &&e.packTent(camp,()->{}),"Travel tent allows a safe recovery stop");
                    }
                }catch(IOException impossible){throw new AssertionError(impossible);}
            }
        }
    }
    static void make(GameEngine e,int item,int count){
        for(int i=0;i<count;i++){
            String result=e.craft(item);
            check(result.startsWith("Elkészült"),"Craft "+data.items[item].name+": "+result);
        }
    }
    static void walkerAnimalBlockChecks(){
        GameEngine game=new GameEngine(data);
        int goal=84*180+82;
        byte[] seeds=data.layers[GameData.OBJECTS];
        int[] blocked={-1};
        byte[] oldSeed={0};
        try {
            approach(game,goal,e->{
                if(blocked[0]>=0||e.route.size()<6)return;
                // A resting animal on its home tile is solid and sits just ahead of the walker.
                Integer[] ahead=e.route.toArray(new Integer[0]);
                blocked[0]=ahead[2];
                oldSeed[0]=seeds[blocked[0]];
                seeds[blocked[0]]=(byte)(blockingAnimal(e)+1);
                e.objects[blocked[0]]=seeds[blocked[0]];
            });
            check(blocked[0]>=0,"An animal was placed on the planned route during the walk");
            check(game.near(goal,1.8f),"Walker re-plans around an animal that moved into its path");
        } finally {
            if(blocked[0]>=0)seeds[blocked[0]]=oldSeed[0];
        }
    }
    static int blockingAnimal(GameEngine e){
        for(int i=0;i<data.items.length;i++)if(i!=55&&data.items[i].attributes[2]==81)return i;
        throw new AssertionError("No roaming species");
    }
    static GameEngine wreckRouteChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int beach=(int)game.y*180+(int)game.x;
        int bridge=84*180+82;
        int wreck=game.findObject(84);
        check(beach==147*180+7&&Arrays.stream(game.inventory).sum()==0,"Route begins at the original beach with an empty bag");
        check(game.passable(82,84)&&!game.passable(82,83),"Only the footbridge opens the central river to walkers");
        approach(game,bridge);
        File saved=Files.createTempFile("crusoe-footbridge-",".dat").toFile();
        try {
            game.save(saved);
            GameEngine resumed=new GameEngine(data);
            resumed.load(saved);
            check(!resumed.afloat()&&resumed.x==game.x&&resumed.y==game.y,"Save resumes on the bridge in walking mode");
            int moored=84*180+80;
            GameEngine bridgeFixture=new GameEngine(data);
            bridgeFixture.load(saved);
            bridgeFixture.objects[moored]=95;
            approach(bridgeFixture,moored);
            check((int)bridgeFixture.x==79&&(int)bridgeFixture.y==84,"Approaching a raft under the bridge leads to the dry bank");
            approach(resumed,84*180+79);
            approach(resumed,wreck);
            check(resumed.missing(data.recipe(94)).contains("Eszköz:"),"Reaching the wreck still requires the original tools");
            approach(resumed,beach);
            game=resumed;
        } finally {
            Files.deleteIfExists(saved.toPath());
        }

        collect(game,76,1); // Knife
        collect(game,3,1);  // Stone
        collect(game,8,4);  // Branches for the axe and tent
        collect(game,6,1);
        make(game,5,1);
        collect(game,12,1); // Sailcloth
        make(game,9,1);
        int tent=game.findObject(9);
        collect(game,7,6);  // Dry grass for the hat
        collect(game,6,1);
        make(game,112,1);
        check(game.toggleClothing(112,()->{}),"Wear the crafted hat for the inland route");
        collect(game,7,5);  // Dry grass for the loincloth
        collect(game,6,1);
        make(game,104,1);
        check(game.toggleClothing(104,()->{}),"Wear the crafted loincloth for the inland route");
        collect(game,75,8); // Eggs for the longer land routes
        collect(game,66,3); // Oysters for healing after an encounter

        collect(game,78,1); // Saw
        collect(game,89,1); // Plane
        collect(game,77,1); // Hammer
        // The harder drain requires a real supply stop before the inland pickups.
        approach(game,tent);
        check(game.shortRest(tent,()->{})&&game.shortRest(tent,()->{}),"Recover at the tent before the inland route");
        check(game.packTent(tent,()->{}),"Pack the tent for the inland journey");
        collect(game,11,11);
        collect(game,13,5);
        collect(game,35,3);
        collect(game,39,4);
        collect(game,6,5);
        collect(game,8,5);  // Branches for the ropes
        make(game,36,6);

        check(game.placeTent(()->{}),"Pitch the travel tent for crafting");
        tent=game.selected;
        approach(game,tent);
        make(game,37,5);
        make(game,91,2);
        game.selected=tent;
        int day=game.day;
        while(game.day==day||game.hour<4){
            check(game.interact().startsWith("Megpihentél"),"Wait for the vines' normal dawn regrowth at the tent");
        }
        collect(game,6,5);
        approach(game,tent);
        make(game,91,3);
        check(game.missing(data.recipe(94)).contains("Hely:"),"Full supplies still require the broken raft");
        approach(game,wreck);
        make(game,94,1);
        check(game.objectAt(wreck)==94&&game.inventory[77]==1&&game.inventory[78]==1,
                "Collected materials repair the raft in place and the two tools remain");
        return game;
    }
    static void shore(GameEngine e,int terrain){
        for(int y=1;y<179;y++)for(int x=1;x<179;x++)if(e.passable(x,y)){
            e.x=x+.5f;e.y=y+.5f;if(e.nearWater(terrain))return;
        }throw new AssertionError("No original shore for terrain "+terrain);
    }
    static void harvestChecks()throws Exception {
        GameEngine e=new GameEngine(data);shore(e,5);
        check(e.nearWater(5),"Rod uses original deep-water terrain 5");
        check(!e.startHarvest(14,-1,1).isEmpty()&&e.harvest==null,"Missing rod cannot start fishing");
        e.inventory[14]=1;
        check(!e.startHarvest(14,-1,1).isEmpty(),"Rod requires original worm bait");
        e.inventory[90]=2;
        check(e.startHarvest(14,-1,1).isEmpty()&&e.inventory[90]==1,"Starting a rod session reserves exactly one worm");
        check(!e.startHarvest(14,-1,2).isEmpty()&&e.inventory[90]==1,"Repeated start cannot spend extra bait or replace the active game");
        HarvestGame g=e.harvest;int reward=g.reward;
        check(reward==40||reward==56||reward==57||reward==58,"Rod chooses only an original deep-water fish");
        g.moveHook(40,590);g.action();
        check(!g.hooked&&!g.finished&&e.inventory[90]==1,"A missed hook leaves the current bait session open");
        g.moveHook(g.fishX[0],g.fishY[0]);g.action();
        check(g.hooked&&!g.finished&&e.inventory[reward]==0,"Hooking a fish requires reeling before any reward");
        g.moveHook(360,40);e.finishHarvest();
        check(e.inventory[reward]==1&&e.inventory[14]==1,"Reeling to the surface awards one fish and preserves the rod");
        e.finishHarvest();check(e.inventory[reward]==1,"Repeated result settlement cannot duplicate a reward");
        e.startHarvest(14,-1,2);e.cancelHarvest();
        check(e.inventory[90]==0&&e.harvest==null,"Cancelling keeps bait spent and leaves no active session");
        e.inventory[90]=1;e.x=10.5f;e.y=147.5f;
        if(!e.nearWater(5))check(!e.startHarvest(14,-1,3).isEmpty()&&e.inventory[90]==1,"Inland rod use fails without consuming bait");
        e.inventory[83]=1;e.inventory[26]=2;shore(e,4);
        check(e.startHarvest(83,-1,4).isEmpty()&&e.inventory[26]==1,"Net uses original shallow water 4 and one potato");
        g=e.harvest;for(int n=0;n<5;n++){g.action();g.action();while(g.dropping)g.update(.1f);if(g.finished)break;}
        check(g.finished&&g.attempts<=5,"Net session terminates within five drops; duplicate taps do not add attempts");
        check(g.won==(g.total>=10),"Net victory requires at least ten caught fish");
        e.finishHarvest();
        // A controlled interception verifies capture along the moving net, including reward settlement.
        e.startHarvest(83,-1,5);g=e.harvest;reward=g.reward;
        for(int n=0;n<2;n++){
            for(int i=0;i<7;i++){g.fishX[i]=360;g.fishSpeed[i]=0;}
            g.action();while(g.dropping)g.update(.1f);
        }
        check(g.won&&g.total>=10&&g.attempts==2,"Net catches fish along its descent and can win before the fifth drop");
        int count=e.inventory[reward];e.finishHarvest();
        check(e.inventory[reward]==count+1&&e.inventory[83]==1,"Successful net awards one original result and retains its tool");
        int target=e.findObject(4);e.x=target%180+.5f;e.y=target/180+1.5f;e.selected=target;
        int old=e.inventory[4];e.interact();
        check(e.inventory[4]==old&&e.objectAt(target)==4,"Animals cannot be collected as ordinary objects");
        e.inventory[81]=1;
        check(!e.startHarvest(81,target,7).isEmpty(),"Bow requires an arrow bundle");
        e.inventory[45]=2;e.x=0;e.y=0;
        check(!e.startHarvest(81,target,7).isEmpty()&&e.inventory[45]==2,"Distant hunting is rejected atomically");
        e.x=target%180+.5f;e.y=target/180+1.5f;
        check(e.startHarvest(81,target,7).isEmpty()&&e.inventory[45]==1,"Hunting reserves one bundle for up to ten shots");
        e.cancelHarvest();
        // Find an actual ballistic hit using legal aim settings, rather than setting a victory flag.
        HarvestGame success=null;
        outer:for(int angle=10;angle<=85;angle+=5)for(int power=10;power<=100;power+=5){
            g=new HarvestGame(81,target,4,9);g.aim(angle,power);g.action();
            for(int t=0;t<120&&g.flying&&!g.finished;t++)g.update(.05f);
            if(g.won){success=g;break outer;}
        }
        check(success!=null&&success.arrowVY>0,"A legal ballistic shot can hit the animal only while descending");
        e.startHarvest(81,target,9);g=e.harvest;g.aim(success.angle,success.power);g.action();
        while(!g.finished&&g.flying)g.update(.05f);e.finishHarvest();
        check(e.inventory[4]==old+1&&e.objectAt(target)==-1&&e.inventory[81]==1,"Successful hunt removes the original animal once and retains the bow");
        g=new HarvestGame(81,target,4,9);g.aim(85,10);
        for(int n=0;n<10;n++){g.action();g.action();while(g.flying&&!g.finished)g.update(.1f);}
        check(g.finished&&!g.won&&g.attempts==10,"Hunting stops after ten misses without duplicate-tap shots");
        for(String version:new String[]{"031","050"}){
            File legacy=new File("artifacts/baseline-"+version+"/island-v1.save");
            if(legacy.isFile()){
                GameEngine restored=new GameEngine(data);restored.load(legacy);
                check(restored.inventory[76]==1&&restored.inventory[8]==7&&restored.health==73&&restored.food==62&&restored.water==51&&restored.energy==40&&restored.day==9&&restored.hour==14.5f&&restored.seen.get(3)&&restored.findObject(76)<0,"Actual "+version+" engine save loads with inventory, world, stats and journal intact");
            }
        }
    }
    static void aimAtCoconut(HarvestGame game,int index){
        double dx=game.coconutX[index]-54,height=580-game.coconutY[index];
        for(float angle=50;angle<=85;angle+=.5f){
            double radians=Math.toRadians(angle),denominator=Math.cos(radians)*Math.cos(radians)*(dx*Math.tan(radians)-height);
            if(denominator<=0)continue;
            double speed=Math.sqrt(300*dx*dx/denominator),power=(speed-330)/5;
            if(power>=40&&power<=100){game.aim(angle,(float)power);return;}
        }throw new AssertionError("No legal coconut trajectory");
    }
    static void throwAt(HarvestGame game,int coconut){
        aimAtCoconut(game,coconut);game.action();int limit=200;
        while(game.flying&&!game.finished&&limit-->0)game.update(.05f);
        check(limit>0,"Coconut projectile completes a legal flight");
    }

    static void harvestStep4Checks()throws Exception {
        // Rod: dragging only positions, a separate action hooks, reeling
        // wins, and the 45-second frame ends the round exactly once.
        GameEngine fisher=new GameEngine(data);shore(fisher,5);
        fisher.inventory[14]=1;fisher.inventory[90]=1;
        check(fisher.startHarvest(14,-1,11).isEmpty()&&fisher.inventory[90]==0,
            "Step-4 rod session reserves one worm");
        HarvestGame rod=fisher.harvest;
        rod.moveHook(rod.fishX[0],rod.fishY[0]);
        check(!rod.hooked&&rod.canHookFish(),
            "Dragging the hook onto the fish only positions it");
        rod.action();
        check(rod.hooked&&!rod.finished,"A separate action hooks the fish");
        for(int frame=0;frame<449;frame++)rod.update(.1f);
        check(!rod.finished&&rod.rodSecondsLeft()==1,
            "Rod round is still open just before 45 seconds");
        rod.update(.1f);rod.update(.1f);
        check(rod.finished&&!rod.won&&rod.rodTimeExpired(),
            "Rod round expires at 45 seconds even with a hooked fish");
        int fishReward=rod.reward;
        String expired=fisher.finishHarvest();
        check(expired.contains("45 másodperce")&&fisher.inventory[fishReward]==0
                &&fisher.inventory[90]==0&&fisher.inventory[14]==1,
            "Expired rod round spends the worm once and awards nothing: "+expired);
        fisher.finishHarvest();
        check(fisher.inventory[fishReward]==0,"Expired rod result cannot settle twice");

        // Bow preview: every predicted hit is on the descending leg.
        HarvestGame bow=null;
        outer:for(int angle=10;angle<=85;angle+=5)for(int power=40;power<=100;power+=5){
            HarvestGame candidate=new HarvestGame(81,0,4,9);
            candidate.aim(angle,power);
            for(int sample=1;sample<140;sample++){
                HarvestGame.ShotPoint point=candidate.bowPreview(sample*.02f);
                if(point.hit()&&point.descending()){bow=candidate;break outer;}
            }
        }
        check(bow!=null,"A legal aim predicts a descending bow hit");
        boolean ascendingHit=false;
        for(int sample=1;sample<140;sample++){
            HarvestGame.ShotPoint point=bow.bowPreview(sample*.02f);
            if(point.hit()&&!point.descending())ascendingHit=true;
        }
        check(!ascendingHit,"Bow preview never marks an ascending arrow as a hit");

        // The gold ring must never promise a hit the discrete flight misses.
        int promised=0;
        for(int angle=10;angle<=85;angle+=5)for(int power=40;power<=100;power+=5){
            HarvestGame candidate=new HarvestGame(81,0,4,9);
            candidate.aim(angle,power);
            boolean preview=false;
            for(int sample=1;sample<140;sample++){
                HarvestGame.ShotPoint point=candidate.bowPreview(sample*.02f);
                if(point.x()>700||point.y()>640)break;
                if(point.hit()){preview=true;break;}
            }
            if(!preview)continue;
            promised++;
            candidate.action();
            while(candidate.flying&&!candidate.finished)candidate.update(.01f);
            check(candidate.won,
                "Previewed bow hit at angle "+angle+" power "+power+" really hits");
        }
        check(promised>0,"The bow preview property scan covers real promised hits");
        for(float frameStep:new float[]{.007f,.016f,.033f,.083f}){
            HarvestGame lastShot=new HarvestGame(HarvestGame.BOW,0,4,9);
            lastShot.aim(bow.angle,bow.power);
            lastShot.attempts=9;
            lastShot.action();
            for(int frame=0;frame<1000&&lastShot.flying&&!lastShot.finished;frame++)
                lastShot.update(frameStep);
            check(lastShot.won&&lastShot.attempts==10,
                "The final legal arrow hits at frame step "+frameStep);
            lastShot.action();
            check(lastShot.attempts==10,"The resolved last arrow cannot start another shot");
        }


        // A full stack must not delete the hunted animal without a reward.
        GameEngine capped=new GameEngine(data);
        int goat=capped.findObject(4);
        capped.x=goat%180+.5f;capped.y=goat/180+1.5f;capped.selected=goat;
        capped.inventory[81]=1;capped.inventory[45]=1;capped.inventory[4]=1_000_000;
        check(capped.startHarvest(81,goat,9).isEmpty(),"Step-4 capped hunt starts");
        capped.harvest.finished=capped.harvest.won=true;
        String capResult=capped.finishHarvest();
        check(capResult.contains("tele van")&&capped.objectAt(goat)==4
                &&capped.inventory[4]==1_000_000&&capped.inventory[45]==0,
            "Full-stack hunt keeps the animal and spends only the arrow bundle: "+capResult);

        // Result settlement is transactional: a failed save restores the
        // animal, reward, health and selection; retry settles exactly once.
        GameEngine hunter=new GameEngine(data);
        int target=hunter.findObject(42);
        hunter.x=target%180+.5f;hunter.y=target/180+1.5f;hunter.selected=target;
        hunter.inventory[81]=1;hunter.inventory[45]=1;hunter.health=80;
        check(hunter.startHarvest(81,target,29).isEmpty(),"Step-4 transactional hunt starts");
        hunter.harvest.finished=hunter.harvest.won=true;
        try {
            hunter.finishHarvestAndSave(()->{throw new IOException("test write failure");});
            throw new AssertionError("A failed hunt-result save must be propagated");
        }catch(IOException expected){
            check(hunter.harvest!=null&&hunter.objectAt(target)==42
                    &&hunter.inventory[42]==0&&hunter.health==80
                    &&hunter.selected==target&&hunter.inventory[45]==0,
                "Failed hunt-result save rolls back animal, reward, health and selection");
        }
        check(hunter.finishHarvestAndSave(()->{}).contains("+1")
                &&hunter.objectAt(target)==-1&&hunter.inventory[42]==1,
            "Retried hunt result settles exactly once");
        GameEngine reloaded=new GameEngine(data);
        reloaded.load(hunter.encodeSave());
        check(reloaded.objectAt(target)==-1&&reloaded.inventory[42]==1
                &&reloaded.inventory[45]==0,
            "Hunted animal and its single reward survive save/load");

        // Failed dangerous hunt: damage is transactional too.
        GameEngine failed=new GameEngine(data);
        int jaguar=failed.findObject(43);
        failed.x=jaguar%180+.5f;failed.y=jaguar/180+1.5f;failed.selected=jaguar;
        failed.inventory[81]=1;failed.inventory[45]=1;failed.health=100;
        check(failed.startHarvest(81,jaguar,29).isEmpty(),"Step-4 failed hunt starts");
        failed.harvest.finished=true;
        try {
            failed.finishHarvestAndSave(()->{throw new IOException("test write failure");});
            throw new AssertionError("A failed failed-hunt save must be propagated");
        }catch(IOException expected){
            check(failed.health==100&&failed.objectAt(jaguar)==43&&failed.harvest!=null,
                "Failed save rolls back failed-hunt damage");
        }
        failed.finishHarvestAndSave(()->{});
        check(failed.health==50&&failed.objectAt(jaguar)==43,
            "Retried failed hunt applies the proven jaguar damage once and keeps the animal");

        // Net and coconut cancellation accounting.
        GameEngine netter=new GameEngine(data);shore(netter,4);
        netter.inventory[83]=1;netter.inventory[26]=1;
        check(netter.startHarvest(83,-1,42).isEmpty()&&netter.inventory[26]==0,
            "Step-4 net session reserves one potato");
        netter.cancelHarvest();
        check(netter.harvest==null&&netter.inventory[26]==0&&netter.inventory[83]==1,
            "Cancelling the net keeps the potato spent and retains the net");
        GameEngine thrower=new GameEngine(data);
        int palm=thrower.nearestPalm();
        thrower.inventory[3]=1;
        check(thrower.startHarvest(3,palm,7).isEmpty()&&thrower.inventory[3]==0,
            "Step-4 coconut session reserves one stone");
        thrower.cancelHarvest();
        check(thrower.harvest==null&&thrower.inventory[3]==0&&thrower.coconutPalm(palm),
            "Cancelling coconut throws keeps the stone spent and the palm standing");
    }
    private static void characterMovementChecks(){
        GameEngine game=new GameEngine(data);
        outer:for(int y=1;y<179;y++)for(int x=1;x<179;x++){
            if(game.passable(x,y)&&game.passable(x+1,y)&&game.passable(x,y+1)&&game.passable(x+1,y+1)){
                game.x=x+.5f;game.y=y+.5f;break outer;
            }
        }
        float startX=game.x,startY=game.y;
        GameEngine tired=new GameEngine(data);
        tired.x=startX;tired.y=startY;tired.energy=0;
        tired.update(.1f,1,0);
        check(Math.abs(tired.x-startX-.14f)<.0001f&&tired.energy==0,
            "Exhaustion limits full-stick walking to 1.4 tiles per second");
        game.update(.1f,.1f,0);
        check(game.x==startX&&!game.walking,"Joystick movement stays still inside the dead zone");
        game.update(.1f,.5f,0);
        float slow=game.x-startX,slowFrame=game.animation;
        game.x=startX;game.animation=0;
        game.update(.1f,1,0);
        check(slow>0&&game.x-startX>slow&&game.animation>slowFrame,
            "Partial joystick travel walks and animates slower than full travel");
        game.x=startX;game.y=startY;
        for(int i=0;i<20;i++)game.update(.05f,1,1);
        float diagX=game.x,diagY=game.y;game.update(.1f,1,1);
        check(game.playerFacing()==1&&Math.abs(Math.hypot(game.x-diagX,game.y-diagY)-.28)<.01,
            "Diagonal walking has its own facing and the same top speed");
        // Sharp U-turn: velocity arcs through a slowdown instead of snapping.
        float prevX=game.x,prevY=game.y,maxStep=0;boolean slowed=false;
        for(int i=0;i<30;i++){game.update(1f/60,-1,-1);
            float step=(float)Math.hypot(game.x-prevX,game.y-prevY);
            maxStep=Math.max(maxStep,step);if(step<.035f)slowed=true;prevX=game.x;prevY=game.y;}
        check(slowed&&maxStep<=2.8f/60+.001f,"Sharp turn slows down and never exceeds top speed");
        check(game.x<diagX&&game.y<diagY,"A held diagonal reversal actually changes travel direction");
        int facing=game.playerFacing();game.update(.1f,0,0);
        check(!game.walking&&game.playerFacing()==facing,"Releasing the joystick holds the last facing while idle");
    }

    static void joystickAndCoconuts()throws Exception {
        boolean[] layouts=new boolean[8];
        for(int seed=0;seed<36;seed++){
            HarvestGame round=new HarvestGame(3,0,1,seed);
            int count=round.coconutHits.length;
            check(count>=5&&count<=7,"Five to seven coconuts per palm");
            layouts[count]=true;
            for(int i=count-1;i>=0&&!round.finished;i--){
                for(int shot=0;shot<2&&round.coconutHits[i]<2&&!round.finished;shot++)throwAt(round,i);
            }
            for(int t=0;t<50&&!round.finished;t++)round.update(.1f);
            check(round.won&&round.total>=5&&round.attempts<=10,"Playable layout "+seed);
        }
        check(layouts[5]&&layouts[6]&&layouts[7],"All three palm layouts exercised");
        HarvestGame bow=new HarvestGame(81,0,4,7);float angle=bow.angle,power=bow.power;
        HarvestGame coconut=new HarvestGame(HarvestGame.COCONUT,0,1,7);
        float start=coconut.angle;
        coconut.steer(.15f,0,.1f);
        check(coconut.angle==start,"Thumb jitter stays in the minigame dead zone");
        coconut.steer(.5f,0,.1f);
        check(coconut.angle>start&&coconut.angle<start+1.5f,"Half travel gives fine aim");
        float fine=coconut.angle;
        coconut.steer(1,0,.1f);
        check(Math.abs(coconut.angle-fine-5)<.001f,"Full deflection keeps the original turn rate");
        bow.steer(1,-1,.1f);check(bow.angle>angle&&bow.power>power,"Diagonal stick input changes both angle and power continuously");
        angle=bow.angle;power=bow.power;bow.steer(0,0,.1f);bow.steer(Float.NaN,1,.1f);
        check(bow.angle==angle&&bow.power==power,"Released stick retains aim and invalid input cannot corrupt it");
        bow.aim(-999,-999);check(bow.angle==10&&bow.power==40,"Original-style aim clamps angle and minimum power");
        bow.aim(999,999);check(bow.angle==85&&bow.power==100,"Aim cannot exceed maximum angle or power");
        bow.action();bow.steer(-1,1,.1f);check(bow.angle==85&&bow.power==100,"In-flight shot keeps its launch aim");
        HarvestGame rod=new HarvestGame(14,-1,-1,7);float hx=rod.hookX,hy=rod.hookY;
        rod.steer(.5f,0,.1f);
        check(rod.hookX>hx&&rod.hookX<hx+8&&rod.hookY==hy,"Fine hook movement uses the same curve");
        hx=rod.hookX;
        rod.steer(1,1,.1f);check(rod.hookX>hx&&rod.hookY>hy,"Fishing stick moves the hook on both axes");
        rod.moveHook(rod.fishX[0],rod.fishY[0]);
        check(rod.canHookFish()&&rod.rodSecondsLeft()==45,"The fishing cue uses the actual hookable area and round clock");
        for(int frame=0;frame<100;frame++)rod.update(.1f);
        check(rod.rodSecondsLeft()==35,"Fishing countdown follows active simulation time");
        GameEngine e=new GameEngine(data);int palm=e.nearestPalm();check(palm>=0&&e.coconutPalm(palm),"Original coconut-palm decoration is reachable from the starting beach");
        check(!e.startHarvest(3,palm,7).isEmpty()&&e.harvest==null,"Coconut game cannot start without a stone");
        e.inventory[3]=2;check(!e.startHarvest(3,-1,7).isEmpty()&&e.inventory[3]==2,"Invalid palm does not consume a stone");
        check(e.startHarvest(3,palm,7).isEmpty()&&e.inventory[3]==1,"Starting coconut game reserves one stone once");
        check(!e.startHarvest(3,palm,7).isEmpty()&&e.inventory[3]==1,"Repeated start cannot consume a second stone");
        HarvestGame game=e.harvest;throwAt(game,0);
        check(game.coconutHits[0]==1&&game.total==0,"A first real hit shakes a coconut without awarding it");
        throwAt(game,0);check(game.coconutHits[0]==2&&game.total>=1,"Two separate stone hits dislodge a coconut");
        check(e.inventory[1]==0&&!game.won,"One dislodged coconut does not meet the five-coconut goal");
        for(int index=1;index<5&&!game.finished;index++)while(game.coconutHits[index]<2&&!game.finished&&game.total<5&&game.attempts<10)throwAt(game,index);
        for(int t=0;t<50&&!game.finished;t++)game.update(.1f);
        check(game.won&&game.total>=5&&game.attempts<=10,"Ten legal throws can dislodge five coconuts and win");
        e.finishHarvest();check(e.inventory[1]==1&&e.inventory[3]==1&&e.coconutPalm(palm),"Coconut win grants the original single reward and preserves the palm");
        e.finishHarvest();check(e.inventory[1]==1,"Coconut result cannot award twice");
        game=new HarvestGame(3,palm,1,7);throwAt(game,0);
        check(game.coconutHitRemaining(0)>0&&game.coconutHitRemaining(0)<1,"A coconut's first hit exposes the remaining time");
        for(int t=0;t<130;t++)game.update(.1f);
        check(game.coconutHits[0]==0,"Unconfirmed first hit resets after the original eleven-second interval");
        game=new HarvestGame(3,palm,1,7);game.aim(85,40);
        for(int shot=0;shot<10;shot++){game.action();game.action();while(game.flying&&!game.finished)game.update(.1f);}
        check(game.finished&&!game.won&&game.attempts==10,"Coconut game stops after ten misses and ignores duplicate fire taps");
    }
    static void stoneRespawnChecks()throws Exception {
        GameEngine depleted=new GameEngine(data);
        byte[] original=data.layers[GameData.OBJECTS];
        int initial=0;
        for(int i=0;i<depleted.objects.length;i++){
            if((original[i]&255)==4){initial++;depleted.objects[i]=0;}
        }
        check(initial==54,"Original world has exactly 54 stone source sites");
        depleted.inventory[3]=0;
        depleted.day=3;depleted.hour=12.5f;
        int[] originalInventory=depleted.inventory.clone();
        float x=depleted.x,y=depleted.y;
        File saved=Files.createTempFile("crusoe-exhausted-stones-",".dat").toFile();
        try {
            depleted.save(saved);
            int isolated=5*180+44; // Original rock deposit on the separated northern map.
            check((original[isolated]&255)==4,"Remote stone source exists in original map");
            depleted.objects[isolated]=4;
            depleted.save(saved);
            GameEngine isolatedRecovery=new GameEngine(data);
            isolatedRecovery.load(saved);
            int isolatedCount=0;
            for(int i=0;i<isolatedRecovery.objects.length;i++)if(isolatedRecovery.objectAt(i)==3)isolatedCount++;
            check(isolatedCount==2,"Save with only a distant, inaccessible stone recovers one locally");
            depleted.objects[isolated]=0;
            depleted.save(saved);
            GameEngine recovered=new GameEngine(data);
            recovered.load(saved);
            int stones=0,source=-1;
            for(int i=0;i<recovered.objects.length;i++)if(recovered.objectAt(i)==3){stones++;source=i;}
            check(stones==1&&source>=0&&(original[source]&255)==4,
                  "Legacy depleted save restores exactly one original stone source");
            check(Arrays.equals(originalInventory,recovered.inventory)&&recovered.x==x&&recovered.y==y
                      &&recovered.day==3&&recovered.hour==12.5f,
                  "Rescue preserves inventory, player coordinates, game day and time");
            check(recovered.notice.contains("kő"),"Recovery informs the player about restored stone");
            recovered.save(saved);
            GameEngine repeated=new GameEngine(data);
            repeated.load(saved);
            int afterReload=0;
            for(int i=0;i<repeated.objects.length;i++)if(repeated.objectAt(i)==3)afterReload++;
            check(afterReload==1,"Second load does not duplicate a restored stone");
            // The rescue is recorded in CSV7: picking the stone up, spending
            // it and reloading on the same game day must not farm a second
            // one, but the next day's rescue is available again.
            byte[] rescueSave=recovered.encodeSave();
            check(ByteBuffer.wrap(rescueSave).getInt()==0x43535637,
                  "A stone rescue is persisted as CSV7");
            GameEngine farmer=new GameEngine(data);
            farmer.load(rescueSave);
            int rescueTile=farmer.findObject(3);
            check(rescueTile>=0,"CSV7 reload keeps the rescued stone on the map");
            farmer.objects[rescueTile]=0; // Picked up and spent the same day.
            farmer.inventory[3]=0;
            GameEngine farmed=new GameEngine(data);
            farmed.load(farmer.encodeSave());
            int farmedStones=0;
            for(int i=0;i<farmed.objects.length;i++)if(farmed.objectAt(i)==3)farmedStones++;
            check(farmedStones==0&&farmed.day==3,
                  "Same-day pickup, spend and reload does not farm a second rescue stone");
            farmer.day=4;
            GameEngine nextDay=new GameEngine(data);
            nextDay.load(farmer.encodeSave());
            int nextDayStones=0;
            for(int i=0;i<nextDay.objects.length;i++)if(nextDay.objectAt(i)==3)nextDayStones++;
            check(nextDayStones==1,"The next game day allows a new zero-stone rescue");
            byte[] badRecoveryDay=farmer.encodeSave();
            ByteBuffer.wrap(badRecoveryDay).putInt(
                badRecoveryDay.length-Long.BYTES-Integer.BYTES,farmer.day+1);
            withSaveChecksum(badRecoveryDay);
            try {
                nextDay.load(badRecoveryDay);
                throw new AssertionError("Future stone recovery day accepted");
            } catch(IOException expected) {
                check(nextDay.day==4,"A future stone recovery day is rejected without applying");
            }

            repeated.hour=23.999f;
            int beforeDay=repeated.day;
            repeated.update(0.1f,0,0);
            int atMidnight=0;
            for(int i=0;i<repeated.objects.length;i++)if(repeated.objectAt(i)==3)atMidnight++;
            check(repeated.day==beforeDay+1&&atMidnight==1,
                  "Midnight changes the day but does not prematurely respawn stones");
            // Exhaust every renewable kind, not only stone, before 04:00.
            int[] renewableCodes={1,2,4,7,8,9,12,14,21,22,25,26,27,28,29,
                    31,32,33,34,36,39,40,65,66,67,68,69,71,72,73,74,75,
                    76,91,94,99};
            boolean[] renewable=new boolean[256];
            for(int code:renewableCodes)renewable[code]=true;
            int depletedSources=0,occupiedSource=-1,oneOff=-1,animal=-1,placeholder=-1;
            for(int i=0;i<repeated.objects.length;i++){
                int code=original[i]&255;
                if(renewable[code]){repeated.objects[i]=0;depletedSources++;}
                if(code==9&&occupiedSource<0)occupiedSource=i;
                if(code==77)oneOff=i;
                if(code==5&&animal<0)animal=i;
                if(code==96&&placeholder<0)placeholder=i;
            }
            check(depletedSources==1024,"Original map contains 1024 recurring deposits in 36 item categories");
            check(occupiedSource>=0&&oneOff>=0&&animal>=0&&placeholder>=0,
                  "Original world contains building, one-off, animal and placeholder regression sites");
            repeated.objects[occupiedSource]=(byte)100; // Crafted object protects its tile.
            repeated.objects[oneOff]=0;
            repeated.objects[animal]=0;
            repeated.objects[placeholder]=0;
            repeated.hour=3.999f;
            repeated.update(0.1f,0,0);
            int restoredNatural=0;
            for(int i=0;i<repeated.objects.length;i++)
                if(renewable[original[i]&255]&&repeated.objects[i]==original[i])
                    restoredNatural++;
            check(restoredNatural==1023,"At 04:00 all 36 original renewable types return except a protected building site");
            check(repeated.objects[occupiedSource]==(byte)100
                    &&repeated.objects[oneOff]==0
                    &&repeated.objects[animal]==0
                    &&repeated.objects[placeholder]==0,
                  "Daily map refresh preserves built structures, unique pickups, animals and placeholders");
            int atFour=0;
            for(int i=0;i<repeated.objects.length;i++)if(repeated.objectAt(i)==3)atFour++;
            check(atFour==54,"Original 04:00 refresh replenishes all 54 vacant stone source tiles");
            // Collect three stones and check another morning does not duplicate inventory.
            int spent=0;
            for(int i=0;i<repeated.objects.length&&spent<3;i++)
                if(repeated.objectAt(i)==3&&i!=(int)repeated.y*180+(int)repeated.x){
                    repeated.objects[i]=0;spent++;
                }
            check(spent==3,"Stone source depletion can be simulated without moving the player");
            repeated.hour=23.0f;
            int beforeRestDay=repeated.day;
            int camp=repeated.findObject(17);
            repeated.x=camp%180+.5f;repeated.y=camp/180+1.5f;repeated.selected=camp;
            repeated.longRest(camp,()->{});
            int afterRest=0;
            for(int i=0;i<repeated.objects.length;i++)if(repeated.objectAt(i)==3)afterRest++;
            check(repeated.day==beforeRestDay+1&&afterRest==54,
                  "Sleeping across 04:00 replenishes stones through the same clock logic");
            // A second sleep stays within the new day; no early refresh is allowed.
            int removed=-1;
            for(int i=0;i<repeated.objects.length;i++)if(repeated.objectAt(i)==3){
                repeated.objects[i]=0;removed=i;break;
            }
            repeated.longRest(camp,()->{});
            check(removed>=0&&repeated.objects[removed]==0,
                  "Same-day rest before next 04:00 does not refresh resource sites");

        } finally {
            saved.delete();
        }
    }


    static void deferredStoneRecoveryChecks()throws Exception {
        // Zero-stone save afloat in the cove: no rescue there or on the
        // raft back, exactly one reachable stone after landing.
        GameEngine depleted=new GameEngine(data);
        byte[] original=data.layers[GameData.OBJECTS];
        for(int i=0;i<depleted.objects.length;i++)if((original[i]&255)==4)depleted.objects[i]=0;
        depleted.inventory[3]=0;depleted.day=3;depleted.hour=12.5f;
        byte[] coveSave=depleted.encodeSave();
        int coveBytes=2+24*24,clothingBytes=4;
        int facingOffset=coveSave.length-Long.BYTES-clothingBytes-coveBytes-Integer.BYTES-2;
        int raftOffset=facingOffset+1+Integer.BYTES;
        int positionOffset=Integer.BYTES+Short.BYTES+data.sourceHash.length();
        ByteBuffer.wrap(coveSave).putFloat(positionOffset,12.5f).putFloat(positionOffset+Float.BYTES,19.5f);
        coveSave[raftOffset]=1;      // Afloat.
        coveSave[raftOffset+1]=1;    // In the cove.
        coveSave[raftOffset+2]=1;    // Cove visited.
        withSaveChecksum(coveSave);
        GameEngine sailor=new GameEngine(data);
        sailor.load(coveSave);
        check(sailor.inCove()&&sailor.afloat()&&sailor.findObject(3)<0,
              "Zero-stone cove save defers the rescue instead of spawning it in the cove");
        String crossed=sailor.crossSeaPassage(()->{});
        check(!sailor.inCove()&&sailor.afloat()&&sailor.findObject(3)<0,
              "Crossing back on the raft still defers the rescue: "+crossed);
        // Move the raft beside a free shore tile, as steering would.
        int sea=-1,shore=-1;
        outer:for(int ty=130;ty<170;ty++)for(int tx=1;tx<60;tx++){
            int tile=ty*180+tx;
            if(sailor.objects[tile]!=0)continue;
            int terrain=sailor.mapTile(GameData.TERRAIN,tx,ty);
            if(terrain!=5&&terrain!=6&&terrain!=12&&terrain!=13&&terrain!=14)continue;
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
                if(sailor.passable(tx+d[0],ty+d[1])
                        &&sailor.mapTile(GameData.TERRAIN,tx+d[0],ty+d[1])!=5){
                    sea=tile;shore=(ty+d[1])*180+tx+d[0];break outer;
                }
            }
        }
        check(sea>=0&&shore>=0,"A landing shore exists for the deferred rescue check");
        sailor.x=sea%180+.5f;sailor.y=sea/180+.5f;sailor.direction=0;
        try {
            sailor.useRaft(-1,()->{throw new IOException("test write failure");});
            throw new AssertionError("A failed landing save must be propagated");
        }catch(IOException expected){
            check(sailor.afloat()&&sailor.findObject(3)<0,
                  "A failed landing save rolls the deferred rescue back");
        }
        String landed=sailor.useRaft(-1,()->{});
        int stones=0;
        for(int i=0;i<sailor.objects.length;i++)if(sailor.objectAt(i)==3)stones++;
        check(!sailor.afloat()&&stones==1&&landed.contains("új kő"),
              "Landing on the island spawns exactly one deferred rescue stone: "+landed);
        GameEngine reloaded=new GameEngine(data);
        reloaded.load(sailor.encodeSave());
        int reloadedStones=0;
        for(int i=0;i<reloaded.objects.length;i++)if(reloaded.objectAt(i)==3)reloadedStones++;
        check(reloadedStones==1,"The deferred rescue survives reload without duplicating");
    }
    static void amountLimitChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        game.inventory[3]=1_000_000;
        GameEngine restored=new GameEngine(data);
        restored.load(game.encodeSave());
        check(restored.inventory[3]==1_000_000,"A full stack of 1000000 saves and reloads");
        game.inventory[3]=1_000_001;
        try {
            game.encodeSave();
            throw new AssertionError("An unloadable stack was encoded");
        }catch(IOException expected){
            check(game.inventory[3]==1_000_001,"Encoding refuses a stack the loader would reject");
        }
        // Pickup at the cap leaves the object on the map.
        GameEngine picker=new GameEngine(data);
        int tile=-1;
        for(int ty=(int)picker.y-1;ty<=(int)picker.y+1&&tile<0;ty++)
            for(int tx=(int)picker.x-1;tx<=(int)picker.x+1;tx++)
                if(picker.passable(tx,ty)&&picker.objectAt(ty*180+tx)<0)tile=ty*180+tx;
        check(tile>=0,"A free tile beside the player exists for the pickup cap check");
        picker.objects[tile]=4;picker.selected=tile;picker.inventory[3]=1_000_000;
        String refused=picker.interact();
        check(picker.inventory[3]==1_000_000&&picker.objectAt(tile)==3
                &&refused.contains("nem fér"),
              "Pickup at the stack cap is refused without removing the object: "+refused);
        // Crafting at the cap consumes nothing.
        GameEngine crafter=new GameEngine(data);
        GameData.Recipe axe=data.recipe(5);
        for(int[] part:axe.ingredients)crafter.inventory[part[0]]+=part[1];
        for(int[] part:axe.tools)crafter.inventory[part[0]]+=part[1];
        crafter.inventory[5]=1_000_000;
        int[] beforeCraft=crafter.inventory.clone();
        String craftRefused=crafter.craft(5);
        check(Arrays.equals(beforeCraft,crafter.inventory)&&craftRefused.contains("nem fér"),
              "Crafting at the stack cap is refused atomically: "+craftRefused);
        // A minigame reward at the cap cannot overflow the stack.
        GameEngine fisher=new GameEngine(data);
        shore(fisher,5);
        fisher.inventory[14]=1;fisher.inventory[90]=1;
        check(fisher.startHarvest(14,-1,7).isEmpty(),"Harvest starts for the reward cap check");
        int reward=fisher.harvest.reward;
        fisher.inventory[reward]=1_000_000;
        fisher.harvest.finished=true;fisher.harvest.won=true;
        String rewardRefused=fisher.finishHarvest();
        check(fisher.inventory[reward]==1_000_000&&rewardRefused.contains("tele van"),
              "A minigame reward at the stack cap does not overflow: "+rewardRefused);
        GameEngine reloaded=new GameEngine(data);
        reloaded.load(fisher.encodeSave());
        check(reloaded.inventory[reward]==1_000_000,
              "Continue still works after cap refusals");
    }
    static void progressionN01Checks()throws Exception {
        GameEngine start=new GameEngine(data);
        check(start.seen.cardinality()==0,"Fresh game starts with no triggered tutorial events");
        for(int id:new int[]{92,22,23,79,80,18}){
            int tile=start.findObject(id);
            check(tile>=0&&!start.navigate(tile%180,tile/180),"Spawn walk cannot directly reach item "+id);
        }

        // Verify all 13 once-only tutorial events trigger once on entry and persist across save/load.
        GameEngine events=new GameEngine(data);
        File eventSave=Files.createTempFile("crusoe-events-",".save").toFile();
        try {
            int[] startTiles=new int[data.events.length];
            int[] eventTiles=new int[data.events.length];
            for(int i=0;i<data.events.length;i++){
                int code=data.events[i].code;
                int beforeTile=-1,atTile=-1;
                outer:for(int yy=1;yy<179;yy++)for(int xx=1;xx<179;xx++){
                    if(data.tile(GameData.ROCKS,xx,yy)==code&&events.passable(xx,yy)){
                        for(int[] d:new int[][]{{0,1},{-1,0},{1,0},{0,-1}}){
                            int nx=xx+d[0],ny=yy+d[1];
                            if(events.passable(nx,ny)&&data.tile(GameData.ROCKS,nx,ny)==0){
                                beforeTile=ny*180+nx;atTile=yy*180+xx;break outer;
                            }
                        }
                    }
                }
                check(beforeTile>=0&&atTile>=0,"Event "+code+" has an adjacent clear walkable entry tile");
                startTiles[i]=beforeTile;eventTiles[i]=atTile;
                events.seen.clear(i);
                events.x=beforeTile%180+.5f;events.y=beforeTile/180+.5f;events.energy=100;events.food=100;events.water=100;
                approach(events,atTile);
                check(events.seen.get(i)&&events.notice.equals(data.events[i].title),
                    "Event "+code+" triggers once with its title: "+data.events[i].title);
                int revision=events.noticeRevision;
                approach(events,beforeTile);
                approach(events,atTile);
                check(events.noticeRevision==revision,"Event "+code+" does not re-trigger on repeated entry");
            }
            events.save(eventSave);
            GameEngine reloaded=new GameEngine(data);
            reloaded.load(eventSave);
            check(reloaded.seen.cardinality()==data.events.length,"Save/load preserves all 13 seen events");
            int savedRevision=reloaded.noticeRevision;
            for(int i=0;i<data.events.length;i++){
                reloaded.x=startTiles[i]%180+.5f;reloaded.y=startTiles[i]/180+.5f;reloaded.energy=100;reloaded.food=100;reloaded.water=100;
                approach(reloaded,eventTiles[i]);
            }
            check(reloaded.noticeRevision==savedRevision,"Reloaded events stay suppressed upon revisit");
        } finally {
            Files.deleteIfExists(eventSave.toPath());
        }

        // Verify obstacle access conditions on the original world (raft landings verified in GameActivityTest).
        GameEngine g=new GameEngine(data);
        g.objects[94*180+94]=0;

        // 1. Gunpowder (92) from southeast raft landing (172,166).
        g.x=172.5f;g.y=166.5f;
        int powder=g.findObject(92);
        check(powder==170*180+172,"Gunpowder is at its original southeast coordinate");
        approach(g,powder);g.selected=powder;
        check(g.interact().contains("Puskapor")&&g.inventory[92]==1&&g.objectAt(powder)==-1,"Gunpowder can be collected");

        // 2. Sextant (22) from eastern raft landing (165,81).
        g.x=165.5f;g.y=81.5f;
        int sextant=g.findObject(22);
        check(sextant==76*180+165,"Sextant is at its original eastern coordinate");
        approach(g,sextant);g.selected=sextant;
        check(g.interact().contains("Szextáns")&&g.inventory[22]==1&&g.objectAt(sextant)==-1,"Sextant can be collected");

        // 3. Map (23) behind Giant Log (93) at (34,68), requiring Saw (78).
        g.x=48.5f;g.y=10.5f;
        int mapItem=g.findObject(23);
        check(mapItem==48*180+65&&!g.navigate(65,48),"Map is blocked before clearing Giant Log (34,68)");
        int giantLog=68*180+34;
        check(g.objectAt(giantLog)==93,"Giant Log blocks the northwest pass");
        approach(g,giantLog);g.selected=giantLog;
        check(g.interact().contains("Szükséges eszköz: Fűrész")&&g.objectAt(giantLog)==93,"Giant Log refuses clearing without Saw");
        g.inventory[78]=1;g.energy=100;g.food=100;g.water=100;g.selected=giantLog;
        check(g.interact().contains("+1 Óriásrönk")&&g.inventory[93]==1&&g.inventory[78]==1&&g.objectAt(giantLog)==-1&&g.energy==80,
            "Saw clears Giant Log, grants +1 Giant Log, retains Saw and costs 20 energy");
        approach(g,mapItem);g.selected=mapItem;
        check(g.interact().contains("Térkép")&&g.inventory[23]==1,"Map becomes reachable and collectible after clearing Giant Log");

        // 4. Anchor (79) behind Rock (21) at (105,23), requiring Gunpowder (92).
        g.x=105.5f;g.y=6.5f;
        int anchor=g.findObject(79);
        check(anchor==23*180+106&&!g.navigate(106,23),"Anchor is blocked behind Rock (105,23)");
        int anchorRock=23*180+105;
        check(g.objectAt(anchorRock)==21,"Rock blocks Anchor's corridor");
        int hadPowder=g.inventory[92];g.inventory[92]=0;
        approach(g,anchorRock);g.selected=anchorRock;
        check(g.interact().contains("Szükséges eszköz: Puskapor")&&g.objectAt(anchorRock)==21,"Rock refuses clearing without Gunpowder");
        g.inventory[92]=hadPowder;g.energy=100;g.food=100;g.water=100;g.selected=anchorRock;
        check(g.interact().contains("+1 Sziklatömb")&&g.inventory[21]==1&&g.inventory[92]==1&&g.objectAt(anchorRock)==-1&&g.energy==80,
            "Gunpowder clears Rock, grants +1 Rock, retains Gunpowder and costs 20 energy");
        approach(g,anchor);g.selected=anchor;
        check(g.interact().contains("Horgony")&&g.inventory[79]==1,"Anchor becomes reachable and collectible");

        // 5. Compass (80) behind Rocks (21) at (156,19) and (156,18).
        g.x=160.5f;g.y=20.5f;
        int compass=g.findObject(80);
        check(compass==41*180+119&&!g.navigate(119,41),"Compass is blocked before blasting both northern rocks");
        int rockSouth=19*180+156,rockNorth=18*180+156;
        approach(g,rockSouth);g.selected=rockSouth;
        check(g.interact().contains("+1 Sziklatömb")&&g.objectAt(rockSouth)==-1,"First Compass-route rock clears");
        check(!g.navigate(119,41),"Second rock still blocks Compass until cleared");
        approach(g,rockNorth);g.selected=rockNorth;
        check(g.interact().contains("+1 Sziklatömb")&&g.objectAt(rockNorth)==-1,"Second Compass-route rock clears");
        approach(g,compass);g.selected=compass;
        check(g.interact().contains("Iránytű")&&g.inventory[80]==1,"Compass becomes reachable and collectible");

        // 6. Pirate Shipwreck (18) behind Oyster (66) at (156,30).
        g.x=159.5f;g.y=26.5f;
        int wreck18=g.findObject(18);
        check(wreck18==30*180+152&&!g.navigate(152,30),"Pirate Shipwreck is blocked until Oyster (156,30) is picked up");
        int oyster=30*180+156;
        check(g.objectAt(oyster)==66,"Oyster occupies the coastal bottleneck to Pirate Shipwreck");
        approach(g,oyster);g.selected=oyster;
        check(g.interact().contains("Osztriga")&&g.inventory[66]==1&&g.objectAt(oyster)==-1,"Oyster clears without special tool");
        approach(g,wreck18);
        check((int)g.x==152&&(int)g.y==31,"Pirate Shipwreck approach lands directly beside (152,30)");
        g.selected=wreck18;
        check(g.interact().contains("Kalózhajó"),"Pirate Shipwreck offers Pirate Ship crafting prompt");
    }



    static void progressionStep3Checks()throws Exception {
        // Unreachable landmarks name the missing tool, obstacle or landing.
        GameEngine scout=new GameEngine(data);
        int[][] unreachable={{79,92},{80,92},{23,78}};
        for(int[] pair:unreachable){
            int tile=scout.findObject(pair[0]);
            check(tile>=0&&!scout.navigate(tile%180,tile/180)
                    &&scout.notice.contains(data.items[pair[1]].name)&&scout.route.isEmpty(),
                "Unreachable "+data.items[pair[0]].name+" names the missing "
                    +data.items[pair[1]].name+": "+scout.notice);
        }
        for(int item:new int[]{92,22,96,18}){
            int tile=scout.findObject(item);
            check(tile>=0&&!scout.navigate(tile%180,tile/180)
                    &&scout.notice.contains("tutaj")&&scout.route.isEmpty(),
                "Unreachable "+data.items[item].name+" asks for a raft landing: "+scout.notice);
        }
        check(Arrays.stream(scout.inventory).sum()==0,
            "Failed route planning consumes no inventory");

        // A special tool in camp storage is named as stored, not missing.
        GameEngine stored=new GameEngine(data);
        int flag=stored.findObject(17);
        stored.x=flag%180+.5f;stored.y=flag/180+1.5f;
        stored.inventory[92]=1;stored.inventory[79]=1;
        check(stored.transferCampItems(flag,92,1,false,()->{})
                &&stored.transferCampItems(flag,79,1,false,()->{}),
            "Step-3 fixture stores gunpowder and anchor at camp");
        check(stored.missing(data.recipe(19)).contains("tábori tárolóban"),
            "Ship recipe names camp-stored ingredients: "+stored.missing(data.recipe(19)));
        stored.x=105.5f;stored.y=6.5f;
        int anchorRock=23*180+105;
        approach(stored,anchorRock);stored.selected=anchorRock;
        float storedEnergy=stored.energy;
        boolean[] commitCalled={false};
        String storedResult=stored.interact(()->{commitCalled[0]=true;});
        check(storedResult.contains("tábori tárolóban")&&stored.objectAt(anchorRock)==21
                &&stored.energy==storedEnergy&&!commitCalled[0],
            "Stored gunpowder is named at the rock without a save attempt: "+storedResult);
        int anchorTile=stored.findObject(79);
        check(!stored.navigate(anchorTile%180,anchorTile/180)
                &&stored.notice.contains("tábori tárolóban"),
            "Anchor route failure names the stored gunpowder: "+stored.notice);

        // Obstacle clearing is transactional and exact-once on retry.
        GameEngine blaster=new GameEngine(data);
        blaster.inventory[92]=1;blaster.x=105.5f;blaster.y=6.5f;
        approach(blaster,anchorRock);blaster.selected=anchorRock;blaster.energy=100;
        try {
            blaster.interact(()->{throw new IOException("test write failure");});
            throw new AssertionError("A failed rock-clearing save must be propagated");
        }catch(IOException expected){
            check(blaster.objectAt(anchorRock)==21&&blaster.inventory[21]==0
                    &&blaster.inventory[92]==1&&blaster.energy==100
                    &&blaster.selected==anchorRock,
                "Failed rock-clearing save rolls back obstacle, inventory, energy and selection");
        }
        check(blaster.interact(()->{}).contains("+1 Sziklatömb")
                &&blaster.inventory[21]==1&&blaster.inventory[92]==1&&blaster.energy==80,
            "Retried rock clearing happens exactly once and retains gunpowder");
        GameEngine reloaded=new GameEngine(data);
        reloaded.load(blaster.encodeSave());
        int anchor=reloaded.findObject(79);
        check(reloaded.navigate(anchor%180,anchor/180)&&reloaded.inventory[21]==1
                &&reloaded.inventory[92]==1,
            "Cleared anchor corridor and its inventory survive save/load");
        // Recorded native behaviour: the corridor rock is a recurring
        // deposit, so the 04:00 refresh closes the corridor again; the
        // route message then names the rock to clear once more.
        int campFlag=reloaded.findObject(17);
        reloaded.x=campFlag%180+.5f;reloaded.y=campFlag/180+1.5f;
        reloaded.day=2;reloaded.hour=3;reloaded.selected=campFlag;
        reloaded.longRest(campFlag,()->{});
        check(reloaded.objectAt(anchorRock)==21&&!reloaded.navigate(anchor%180,anchor/180)
                &&reloaded.notice.contains("sziklatömb"),
            "Dawn refresh regrows the corridor rock and the route message says so: "
                +reloaded.notice);

        GameEngine logger=new GameEngine(data);
        logger.inventory[78]=1;logger.x=48.5f;logger.y=10.5f;
        int giantLog=68*180+34;
        approach(logger,giantLog);logger.selected=giantLog;logger.energy=100;
        try {
            logger.interact(()->{throw new IOException("test write failure");});
            throw new AssertionError("A failed log-clearing save must be propagated");
        }catch(IOException expected){
            check(logger.objectAt(giantLog)==93&&logger.inventory[93]==0
                    &&logger.inventory[78]==1&&logger.energy==100,
                "Failed log-clearing save rolls back obstacle, inventory and energy");
        }
        check(logger.interact(()->{}).contains("+1 Óriásrönk")
                &&logger.inventory[93]==1&&logger.inventory[78]==1,
            "Retried log clearing happens exactly once and retains the saw");

        GameEngine capped=new GameEngine(data);
        capped.inventory[92]=1;capped.inventory[21]=1_000_000;
        capped.x=105.5f;capped.y=6.5f;
        approach(capped,anchorRock);capped.selected=anchorRock;
        check(capped.interact().contains("nem fér")&&capped.objectAt(anchorRock)==21
                &&capped.inventory[92]==1,
            "Rock clearing at the stack cap is refused with obstacle and gunpowder intact");

        // The unused placeholder dummy is never a pickup target.
        GameEngine dummy=new GameEngine(data);
        int dummyTile=-1;
        for(int ty=(int)dummy.y-1;ty<=(int)dummy.y+1&&dummyTile<0;ty++)
            for(int tx=(int)dummy.x-1;tx<=(int)dummy.x+1;tx++)
                if(dummy.passable(tx,ty)&&dummy.objectAt(ty*180+tx)<0)dummyTile=ty*180+tx;
        check(dummyTile>=0,"A free tile exists for the placeholder check");
        dummy.objects[dummyTile]=(byte)(GameEngine.PLACEHOLDER_ITEM+1);
        dummy.selected=dummyTile;
        check(dummy.interactionTarget()!=dummyTile&&!dummy.passable(dummyTile%180,dummyTile/180),
            "Placeholder dummy is impassable but never the interaction target");

        // Cove tide boundaries and rarer phase positions.
        check(!DriftwoodCove.lowTide(5.999f)&&DriftwoodCove.lowTide(6)
                &&DriftwoodCove.lowTide(11.999f)&&!DriftwoodCove.lowTide(12)
                &&!DriftwoodCove.lowTide(17.999f)&&DriftwoodCove.lowTide(18)
                &&DriftwoodCove.lowTide(23.999f)&&!DriftwoodCove.lowTide(0),
            "Cove ford is open exactly 06:00-12:00 and 18:00-00:00");
        for(float hour:new float[]{11.749f,23.749f}){
            GameEngine warning=coveFixture(15.5f,13.5f,hour,false);
            warning.update(.1f,0,0);
            check(warning.notice.contains("Hagyd el a gázlót"),"Warn on ford before high tide "+hour);
            warning.say("ok");
            warning.update(.1f,0,0);
            check(warning.notice.equals("ok"),"No repeated warning during the same crossing");
            GameEngine boat=coveFixture(15.5f,13.5f,hour,true);
            boat.update(.1f,0,0);
            check(!boat.notice.contains("Hagyd el"),"No pedestrian warning on a raft");
        }
        GameEngine fordWalker=coveFixture(13.5f,13.5f,11.5f,false);
        check(fordWalker.navigate(16,13)
                &&fordWalker.route.contains(13*180+DriftwoodCove.FORD_WEST),
            "Low-tide route to the headland crosses the ford");
        fordWalker.hour=11.999f;fordWalker.update(.1f,0,0);
        check(fordWalker.route.stream().noneMatch(
                    tile->DriftwoodCove.ford(tile%180,tile/180))
                &&fordWalker.notice.contains("felső ösvényen"),
            "Flood tide reroutes a ford route over the upper path: "+fordWalker.notice);
        GameEngine fordStand=coveFixture(15.5f,13.5f,23.999f,false);
        fordStand.update(.1f,0,0);
        check((int)fordStand.x==16&&(int)fordStand.y==13&&fordStand.day==2
                &&fordStand.notice.contains("száraz partra"),
            "Midnight flood steps a ford walker onto the dry bank");
        GameEngine fordRaft=coveFixture(15.5f,13.5f,11.999f,true);
        fordRaft.update(.1f,0,0);
        check(fordRaft.afloat()&&(int)fordRaft.x==15&&(int)fordRaft.y==13,
            "Flood tide does not force a raft over the ford ashore");
        GameEngine rejected=new GameEngine(data);
        float rejectedX=rejected.x;
        try {
            rejected.load(coveSave(15.5f,13.5f,12,false));
            throw new AssertionError("A high-tide ford walker save must be rejected");
        }catch(IOException expected){
            check(rejected.x==rejectedX&&!rejected.inCove(),
                "High-tide ford walker save is rejected without applying");
        }
    }
    private static byte[] coveSave(float x,float y,float hour,boolean afloat)throws IOException {
        GameEngine base=new GameEngine(data);
        byte[] save=base.encodeSave();
        int coveBytes=2+24*24,clothingBytes=4;
        int facingOffset=save.length-Long.BYTES-clothingBytes-coveBytes-Integer.BYTES-2;
        int raftOffset=facingOffset+1+Integer.BYTES;
        int positionOffset=Integer.BYTES+Short.BYTES+data.sourceHash.length();
        ByteBuffer.wrap(save).putFloat(positionOffset,x)
            .putFloat(positionOffset+Float.BYTES,y)
            .putFloat(positionOffset+2*Float.BYTES,hour);
        save[raftOffset]=(byte)(afloat?1:0);
        save[raftOffset+1]=1; // In the cove.
        save[raftOffset+2]=1; // Cove visited.
        withSaveChecksum(save);
        return save;
    }
    private static GameEngine coveFixture(float x,float y,float hour,boolean afloat)
            throws IOException {
        GameEngine game=new GameEngine(data);
        game.load(coveSave(x,y,hour,afloat));
        return game;
    }
    static void sailclothSupplyChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int cloth=12,beach=game.findObject(cloth);
        check(beach==159*180+20,"The original beach has one sailcloth source");
        approach(game,beach);
        game.selected=beach;
        check(game.interact().startsWith("+1")&&game.inventory[cloth]==1,"Collect the starting sailcloth");
        game.inventory[8]=3;
        game.inventory[76]=1;
        check(game.craft(9).startsWith("Elkészült")&&game.inventory[cloth]==0,
            "The original tent recipe uses the starting sailcloth");
        File file=Files.createTempFile("crusoe-sailcloth-",".save").toFile();
        try {
            game.save(file);
            GameEngine resumed=new GameEngine(data);
            resumed.load(file);
            check(resumed.findObject(cloth)==-1&&resumed.inventory[cloth]==0,
                "Loading a depleted save waits for the next dawn");
            for(int i=1;i<=4;i++){
                resumed.hour=23.999f;
                resumed.update(.1f,0,0);
                check(resumed.findObject(cloth)==-1,"Midnight does not restore sailcloth");
                resumed.hour=3.999f;
                resumed.update(.1f,0,0);
                check(resumed.findObject(cloth)==beach,"Dawn restores one sailcloth at the original beach");
                approach(resumed,beach);
                resumed.selected=beach;
                check(resumed.interact().startsWith("+1")&&resumed.inventory[cloth]==i,
                    "The beach can supply all four pieces after building a tent");
            }
            GameData.Recipe sail=data.recipe(54);
            for(int[] part:sail.ingredients)if(part[0]!=cloth)resumed.inventory[part[0]]=part[1];
            for(int[] tool:sail.tools)resumed.inventory[tool[0]]=tool[1];
            check(resumed.craft(54).startsWith("Elkészült")&&resumed.inventory[54]==1&&resumed.inventory[cloth]==0,
                "The unchanged Large Sail recipe uses four gathered sailcloth pieces");

            resumed.objects[beach]=11; // A cabin built on the source by an older version.
            resumed.save(file);
            resumed.load(file);
            resumed.hour=3.999f;
            resumed.update(.1f,0,0);
            int spare=resumed.findObject(cloth);
            check(resumed.objectAt(beach)==10&&spare!=beach&&spare>=0,"An old cabin is preserved and the sailcloth appears nearby");
            approach(resumed,spare);
            resumed.save(file);
            resumed.load(file);
            resumed.objects[beach]=0;
            resumed.hour=3.999f;
            resumed.update(.1f,0,0);
            check(resumed.objectAt(spare)==cloth&&resumed.objectAt(beach)==-1,
                "A saved spare prevents a second sailcloth when the original tile becomes free");
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    private static void sleepRecoveryAndRodChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int flag=game.findObject(17), powder=game.findObject(92);
        check(flag>=0&&powder==170*180+172,"Recovery fixture has the unique gunpowder site");
        game.x=flag%180+.5f;game.y=flag/180+1.5f;
        game.inventory[13]=5;
        check(game.transferCampItems(flag,13,2,false,()->{}),"Camp storage prepared for recovery");
        game.objects[powder]=0;
        game.inventory[92]=1;
        game.longRest(flag,()->{});
        game.health=0;
        GameEngine revived=new GameEngine(data);
        revived.load(game.respawn(false));
        check(!revived.isDead()&&revived.near(flag,1.8f)&&revived.campAmount(13)==2
            &&revived.inventory[13]==0&&revived.inventory[92]==0&&revived.objectAt(powder)==92,
            "Death preserves the camp and respawns lost gunpowder");
        check(game.isDead()&&game.inventory[92]==1,"Preparing recovery does not mutate live death state");
        revived.load(game.respawn(true));
        check(revived.inventory[92]==1&&revived.inventory[13]==3&&revived.objectAt(powder)==-1,
            "Rewarded recovery keeps the bag without duplicating one-time items");
        game.health=100;
        check(game.transferCampItems(flag,92,1,false,()->{}),"Protect gunpowder by storing it");
        game.health=0;
        revived.load(game.respawn(false));
        check(revived.campAmount(92)==1&&revived.objectAt(powder)==-1,
            "Gunpowder in the camp is never duplicated");

        GameEngine fishing=new GameEngine(data);
        shore(fishing,5);
        fishing.inventory[HarvestGame.ROD]=1;
        fishing.inventory[90]=4;
        for(int i=1;i<=SurvivalRules.CATCHES_PER_ROD;i++){
            check(fishing.startHarvest(HarvestGame.ROD,-1,50).isEmpty(),"Begin fishing for wear test");
            fishing.harvest.finished=fishing.harvest.won=true;
            if(i==SurvivalRules.CATCHES_PER_ROD){
                try{
                    fishing.finishHarvestAndSave(()->{throw new IOException("test");});
                    throw new AssertionError("Expected failed fishing save");
                }catch(IOException expected){
                    check(fishing.inventory[HarvestGame.ROD]==1&&fishing.expansion.rodCatches==i-1
                        &&fishing.harvest!=null,"Failed write rolls back rod break");
                }
            }
            String result=fishing.finishHarvestAndSave(()->{});
            fishing.load(fishing.encodeSave());
            boolean broke=i==SurvivalRules.CATCHES_PER_ROD;
            check(fishing.inventory[HarvestGame.ROD]==(broke?0:1)&&result.contains("eltört")==broke
                &&fishing.expansion.rodCatches==(broke?0:i),"Rod wear survives reload for catch "+i);
        }
    }

    private static void offshoreSharkChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int shark=GameEngine.SHARK_ITEM;
        int originalCount=0;
        for(int tile=0;tile<180*180;tile++)if(game.objectAt(tile)==shark)originalCount++;
        boolean moved=false;
        for(int home=0;home<180*180&&!moved;home++){
            if(game.objectAt(home)!=shark)continue;
            int x=home%180,y=home/180;
            for(int dy=-7;dy<=7&&!moved;dy++)for(int dx=-7;dx<=7&&!moved;dx++){
                if(!game.passable(x+dx,y+dy)||IslandTrail.hasFootbridge(x+dx,y+dy))continue;
                game.x=x+dx+.5f;game.y=y+dy+.5f;
                for(int t=0;t<40&&game.objectAt(home)==shark;t++)game.update(.1f,0,0);
                if(game.objectAt(home)==shark)continue;
                for(var glide:game.wildlifeGlides().entrySet()){
                    if(glide.getValue()!=home||game.objectAt(glide.getKey())!=shark)continue;
                    int dest=glide.getKey(),sx=dest%180,sy=dest/180;
                    int terrain=game.mapTile(GameData.TERRAIN,sx,sy);
                    check(terrain==5||terrain==6||terrain==12||terrain==13||terrain==14,
                        "Shark destination stays in water");
                    check(!IslandTrail.hasFootbridge(sx,sy)&&game.wildlifeTapTarget(home)==dest,
                        "Shark glide preserves the target without crossing a bridge");
                    GameEngine loaded=new GameEngine(data);
                    loaded.load(game.encodeSave());
                    int count=0;
                    for(int tile=0;tile<180*180;tile++)if(loaded.objectAt(tile)==shark)count++;
                    check(count==originalCount&&loaded.objectAt(home)==-1&&loaded.objectAt(dest)==shark,
                        "Shark movement survives reload without duplication");
                    moved=true;
                    break;
                }
            }
        }
        check(moved,"At least one native offshore shark swims");
    }

    private static void islandShoreChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int flat=0;
        for(int tile=0;tile<180*180;tile++){
            int x=tile%180,y=tile/180;
            if(game.mapTile(GameData.TERRAIN,x,y)!=4&&!IslandTrail.hasFootbridge(x,y))continue;
            game.hour=6;
            boolean dawn=game.passable(x,y);
            for(int hour:new int[]{0,12,18}) {
                game.hour=hour;
                if(game.passable(x,y)!=dawn)throw new AssertionError("Unexpected main island tide rule at "+x+","+y);
            }
            if(game.mapTile(GameData.TERRAIN,x,y)==4)flat++;
        }
        check(flat>0,"Main island flats and bridges preserve existing traversal across cove tide times ("+flat+" flats)");
    }

    private static void wildlifeChecks()throws Exception {
        for(int species:new int[]{42,43,4}){
            GameEngine encounter=new GameEngine(data);
            int source=-1;
            for(int tile=0;tile<180*180;tile++){
                int col=tile%180,row=tile/180;
                if(encounter.objectAt(tile)==species&&encounter.passable(col+1,row)
                    &&encounter.passable(col+2,row)&&encounter.passable(col-1,row)){
                    source=tile;break;
                }
            }
            check(source>=0,"Open habitat for "+species);
            encounter.x=source%180+2.5f;encounter.y=source/180+.5f;
            for(int t=0;t<35&&encounter.objectAt(source)==species;t++)encounter.update(.1f,0,0);
            if(species==4)check(encounter.objectAt(source)!=species&&encounter.objectAt(source+1)!=species,
                "Prey moves away from the player");
            else check(encounter.objectAt(source+1)==species,"Predator approaches within its habitat "+species);
        }
        GameEngine game=new GameEngine(data);
        int goat=4,home=15*180+43;
        game.x=42.5f;game.y=15.5f;
        for(int frame=0;frame<40&&game.objectAt(home)==goat;frame++)game.update(.1f,0,0);
        int moved=goatNearHome(game,home,goat);
        check(moved>=0&&moved!=home&&game.objectAt(home)==-1,"Nearby wildlife moves to a real unoccupied tile");
        check(game.wildlifeStepOrigin(moved)==home&&game.wildlifeTapTarget(home)==moved,
            "The moving sprite and a tap at the start of its step refer to the same animal");
        // The glide is shared with both views and eases over most of the
        // step interval, so the animal never jumps a whole tile at once.
        check(game.wildlifeGlides().getOrDefault(moved,-1)==home,
            "The 3D view receives the animal's glide origin");
        float remainingAtStep=game.wildlifeStepRemaining();
        game.update(.3f,0,0);
        check(game.wildlifeStepRemaining()<remainingAtStep
                &&game.wildlifeStepRemaining()>0
                &&game.wildlifeGlides().containsKey(moved),
            "The animal is still mid-glide a third of a second after stepping");

        File file=Files.createTempFile("crusoe-wildlife-",".save").toFile();
        try {
            game.save(file);
            GameEngine resumed=new GameEngine(data);
            resumed.load(file);
            check(goatNearHome(resumed,home,goat)==moved,"A moved animal survives save and reload at its current tile");
            for(int frame=0;frame<300;frame++)resumed.update(.1f,0,0);
            int target=goatNearHome(resumed,home,goat);
            check(target>=0,"The animal stays within two steps of its original home across reload");
            resumed.selected=target;
            for(int frame=0;frame<40;frame++)resumed.update(.1f,0,0);
            check(goatNearHome(resumed,home,goat)==target,"Selecting wildlife holds the hunting target in place");

            resumed.x=target%180+.5f;resumed.y=target/180-.5f;
            resumed.inventory[81]=1;resumed.inventory[45]=1;
            check(resumed.startHarvest(81,target,9).isEmpty(),"The hunt uses the animal's moved tile");
            GameEngine interrupted=new GameEngine(data);
            interrupted.load(resumed.encodeSave());
            check(interrupted.objectAt(target)==goat&&interrupted.harvest==null
                    &&interrupted.inventory[45]==0&&interrupted.inventory[goat]==0,
                "Interrupted hunt preserves the moving target, spends one bundle and grants no loot");
            resumed.harvest.finished=resumed.harvest.won=true;
            resumed.finishHarvest();
            resumed.finishHarvest();
            resumed.hour=3.999f;
            resumed.update(.1f,0,0);
            resumed.save(file);
            game.load(file);
            check(goatNearHome(game,home,goat)==-1&&game.inventory[goat]==1,
                "A hunted animal yields one reward and stays gone after dawn and reload");
        }finally{
            Files.deleteIfExists(file.toPath());
        }
    }

    private static int goatNearHome(GameEngine game,int home,int goat){
        int result=-1;
        for(int dy=-2;dy<=2;dy++)for(int dx=-2;dx<=2;dx++){
            if(Math.abs(dx)+Math.abs(dy)>2)continue;
            int tile=home+dy*180+dx;
            if(game.objectAt(tile)==goat){
                if(result>=0)throw new AssertionError("The roaming goat was duplicated");
                result=tile;
            }
        }
        return result;
    }

    private static void animalProtectionChecks()throws Exception {
        int[][] cases={{42,109,50},{43,99,50},{48,103,10},{49,112,20}};
        for(int[] encounter:cases){
            int animal=encounter[0],wearable=encounter[1],damage=encounter[2];
            GameEngine game=new GameEngine(data);
            int target=placeEncounter(game,animal);
            game.inventory[wearable]=1;
            int wrongWearable=wearable==109?99:109;
            game.inventory[wrongWearable]=1;
            check(game.toggleClothing(wrongWearable,()->{}),"Equip a different slot");
            tick(game,9);
            check(game.health==100,"Diagonal proximity needs a full second before the first hit");
            tick(game,1);
            check(game.health==100-damage&&game.notice.contains(data.items[animal].name),
                "Only the matching worn clothing protects in the world");

            check(game.toggleClothing(wearable,()->{}),"Equip matching protection");
            game.health=100;
            tick(game,10);
            check(game.health==100-damage/2&&game.notice.contains(data.items[wearable].name),
                "Continued contact repeats the hit with half damage and names the protection");

            game.inventory[81]=1;game.inventory[45]=2;
            check(game.startHarvest(81,target,29).isEmpty(),"Begin a real hunt against the same animal");
            tick(game,20);
            check(game.health==100-damage/2,"World attacks pause during a hunt");
            game.harvest.finished=true;
            check(game.finishHarvest().contains(data.items[wearable].name)&&game.health==100-damage,
                "Failed hunting uses the same worn protection");

            check(game.toggleClothing(wearable,()->{}),"Take off the matching clothing");
            game.health=100;
            check(game.startHarvest(81,target,29).isEmpty(),"Start another hunt");
            game.harvest.finished=true;
            game.finishHarvest();
            check(game.health==100-damage&&game.objectAt(target)==animal,
                "Failed hunting without protection keeps the target and uses full damage");
        }

        GameEngine game=new GameEngine(data);
        placeEncounter(game,42);
        float approachX=game.x;
        tick(game,9);
        game.x-=2;
        tick(game,1);
        game.x=approachX;
        tick(game,9);
        check(game.health==100,"Leaving contact starts a fresh attack interval");
        game.inventory[109]=1;game.inventory[3]=1;
        check(game.toggleClothing(109,()->{}),"Put on footwear before saving");
        byte[] save=game.encodeSave();
        game.load(save);
        tick(game,9);
        check(game.health==100&&game.isWorn(109),"Reload preserves clothing and clears partial contact");
        tick(game,1);
        check(game.health==75,"Reloaded footwear protects against a new attack");

        GameEngine harmless=new GameEngine(data);
        placeEncounter(harmless,55);
        tick(harmless,20);
        check(harmless.health==100,"The shark does not attack through the island land encounter");
    }

    private static int placeEncounter(GameEngine game,int animal){
        Arrays.fill(game.objects,(byte)0);
        int tile=((int)game.y+1)*180+(int)game.x+1;
        game.objects[tile]=(byte)(animal+1);
        return tile;
    }

    private static void tick(GameEngine game,int frames){
        for(int frame=0;frame<frames;frame++)game.update(.1f,0,0);
    }


    private static GameEngine campFixture()throws Exception {
        GameEngine game=new GameEngine(data);
        int flag=game.findObject(17);
        game.x=flag%180+.5f;game.y=flag/180+1.5f;game.selected=flag;
        return game;
    }

    private static void survivalRestChecks()throws Exception {
        GameEngine game=campFixture();
        int flag=game.selected;
        game.hour=23;game.day=2;game.food=7;game.water=11;game.energy=23;game.health=64;
        check(game.restPreview().contains("Élelem: 7 → 0")
                &&game.restPreview().contains("víz: 11 → 0")
                &&game.restPreview().contains("Erő: 23 → 100")
                &&game.restPreview().contains("egyél és igyál"),
            "Long-rest preview shows the exact native eight-hour result");
        byte[] worldBefore=game.objects.clone();
        try {
            game.longRest(flag,()->{throw new IOException("test write failure");});
            throw new AssertionError("A long-rest save failure must be propagated");
        }catch(IOException expected){
            check(game.hour==23&&game.day==2&&game.food==7&&game.water==11
                    &&game.energy==23&&game.health==64
                    &&Arrays.equals(worldBefore,game.objects),
                "Failed long-rest save rolls back time, survival values and the 04:00 refresh");
        }
        check(game.longRest(flag,()->{}).startsWith("Megpihentél")
                &&game.hour==7&&game.day==3&&game.food==0&&game.water==0
                &&game.energy==100&&game.health==64,
            "Long rest advances eight hours once and matches its preview");

        game.health=78;
        try {
            game.shortRest(flag,()->{throw new IOException("test write failure");});
            throw new AssertionError("A short-rest save failure must be propagated");
        }catch(IOException expected){
            check(game.health==78,"Failed short-rest save preserves the previous health");
        }
        check(game.shortRest(flag,()->{})&&game.health==100,
            "Short rest adds at most 30 health and caps at 100");
        game.health=50;
        check(game.shortRest(flag,()->{})&&game.health==80,
            "Short rest adds exactly 30 health below the cap");
        check(!game.shortRest(flag+180,()->{})&&game.health==80,
            "Short rest requires a nearby camp");

        GameEngine kitchen=campFixture();
        int fire=kitchen.selected+1;
        kitchen.objects[fire]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        kitchen.selected=fire;
        int shell=65,mango=0;
        kitchen.inventory[shell]=2;kitchen.inventory[mango]=1;
        kitchen.food=50;kitchen.water=50;kitchen.health=50;
        check(kitchen.consumptionPreview(shell).contains("Élelem 50 → 54")
                &&kitchen.consumptionPreview(shell).contains("Víz 50 → 55")
                &&kitchen.consumptionPreview(shell).contains("Élet 50 → 60"),
            "Campfire preview shows the exact cooked-food result");
        try {
            kitchen.cookAndEat(fire,shell,()->{throw new IOException("test write failure");});
            throw new AssertionError("A cooking save failure must be propagated");
        }catch(IOException expected){
            check(kitchen.inventory[shell]==2&&kitchen.food==50
                    &&kitchen.water==50&&kitchen.health==50,
                "Failed cooking save consumes no portion and changes no survival value");
        }
        check(kitchen.cookAndEat(fire,shell,()->{}).startsWith("Elfogyasztottad")
                &&kitchen.inventory[shell]==1&&kitchen.food==54
                &&kitchen.water==55&&kitchen.health==60,
            "Campfire cooking consumes exactly one portion");
        check(kitchen.cookAndEat(fire,mango,()->{}).contains("nem kell elkészíteni")
                &&kitchen.inventory[mango]==1,
            "Non-campfire food is not consumed by the cooking panel");
        try {
            kitchen.eatAndSave(mango,()->{throw new IOException("test write failure");});
            throw new AssertionError("An eating save failure must be propagated");
        }catch(IOException expected){
            check(kitchen.inventory[mango]==1&&kitchen.food==54
                    &&kitchen.water==55&&kitchen.health==60,
                "Failed eating save rolls back the portion and survival values");
        }

        GameEngine structures=campFixture();
        int beside=structures.selected+1;
        for(int item:new int[]{GameEngine.SINGLE_BED_ITEM,GameEngine.DOUBLE_BED_ITEM}){
            structures.objects[beside]=(byte)(item+1);structures.selected=beside;
            check(structures.interact().contains("Pihenés gombbal")
                    &&structures.objectAt(beside)==item&&structures.inventory[item]==0,
                "A placed bed points to camp rest without inventing a bed effect");
        }
        for(int item:new int[]{GameEngine.ROASTING_SPIT_ITEM,GameEngine.POT_ITEM}){
            structures.objects[beside]=(byte)(item+1);structures.selected=beside;
            check(structures.interact().contains("Főzés gombjával")
                    &&structures.objectAt(beside)==item&&structures.inventory[item]==0,
                "A placed spit or pot points to campfire cooking without inventing an effect");
        }

        game.hour=20;game.food=20;game.water=30;game.energy=40;
        check(game.restPreview().contains("Új nap kezdődik")
                &&game.restPreview().contains("04:00")
                &&game.restPreview().contains("Élet: változatlan"),
            "Long-rest preview announces the new day, dawn refresh and unchanged health");
        game.hour=8;
        check(!game.restPreview().contains("04:00"),
            "Daytime long rest does not promise a dawn refresh");
        game.food=8.1f;game.water=12.1f;
        check(!game.restPreview().contains("egyél és igyál"),
            "Long-rest warning stays off just above the exact food and water costs");
        game.health=69.9f;
        check(game.shortRestPreview().contains("69,9 → 99,9")
                &&game.shortRest(flag,()->{})&&Math.abs(game.health-99.9f)<.001,
            "Short-rest preview and execution agree on fractional health");

        kitchen.x-=1;
        kitchen.inventory[GameEngine.CAMPFIRE_ITEM]=1;
        check(kitchen.eat(shell).startsWith("Szükséges:")
                &&kitchen.inventory[shell]==1,
            "Campfire food cannot be eaten from the backpack beyond cooking distance");
        kitchen.x+=1;kitchen.inventory[GameEngine.CAMPFIRE_ITEM]=0;
        check(kitchen.consumptionRequirement(shell).isEmpty(),
            "A placed campfire within cooking distance satisfies campfire food");

        GameEngine pickup=campFixture();
        int branchTile=pickup.selected+1;
        pickup.objects[branchTile]=9;pickup.selected=branchTile;pickup.energy=50;
        try {
            pickup.interact(()->{throw new IOException("test write failure");});
            throw new AssertionError("A pickup save failure must be propagated");
        }catch(IOException expected){
            check(pickup.inventory[8]==0&&pickup.objectAt(branchTile)==8
                    &&pickup.energy==50&&pickup.selected==branchTile,
                "Failed pickup save rolls back inventory, map, energy and selection");
        }
        check(pickup.interact(()->{}).startsWith("+1")
                &&pickup.inventory[8]==1&&pickup.objectAt(branchTile)==-1,
            "Successful pickup save keeps exactly one collected item");

        GameEngine potGame=campFixture();
        int tentTile=potGame.selected+1,fireTile=potGame.selected+180;
        potGame.objects[tentTile]=(byte)(GameEngine.TENT_ITEM+1);
        potGame.objects[fireTile]=(byte)(GameEngine.CAMPFIRE_ITEM+1);
        potGame.inventory[88]=1;potGame.inventory[20]=5;
        check(potGame.craft(GameEngine.POT_ITEM).startsWith("Elkészült")
                &&potGame.findObject(GameEngine.POT_ITEM)>=0
                &&potGame.inventory[GameEngine.POT_ITEM]==0,
            "The crafted pot is placed at camp like the roasting spit");

        GameEngine full=campFixture();
        int fullFlag=full.selected;
        full.health=61;full.food=52;full.water=43;full.energy=34;
        full.day=6;full.hour=15.5f;full.direction=2;full.seen.set(3);
        full.inventory[13]=4;full.inventory[109]=1;
        check(full.toggleClothing(109,()->{}),"Full-state fixture equips footwear");
        check(full.transferCampItems(fullFlag,13,3,false,()->{}),
            "Full-state fixture stores part of a stack");
        GameEngine fullLoaded=new GameEngine(data);
        fullLoaded.load(full.encodeSave());
        check(fullLoaded.health==61&&fullLoaded.food==52&&fullLoaded.water==43
                &&fullLoaded.energy==34&&fullLoaded.day==6&&fullLoaded.hour==15.5f
                &&fullLoaded.direction==2&&fullLoaded.seen.get(3)
                &&fullLoaded.inventory[13]==1&&fullLoaded.campAmount(13)==3
                &&fullLoaded.isWorn(109)
                &&Arrays.equals(full.objects,fullLoaded.objects),
            "One save round-trip preserves survival, inventory, storage, clothing and world together");
    }

    private static void graphicsAndHungarianChecks(){
        // Every usable item has its own painted cell, no two items share one.
        // Only the unused placeholder of the original catalogue has none.
        Map<String,Integer> keys=new HashMap<>();
        boolean allAssigned=true;
        for(int id=0;id<data.items.length;id++){
            String key=ItemArtMap.artKey(id);
            if(key.equals("none")!=(id==95))allAssigned=false;
            keys.merge(key,1,Integer::sum);
        }
        check(allAssigned,"All items have an assigned picture, no generic placeholder");
        List<String> shared=new ArrayList<>();
        keys.forEach((key,count)->{if(count>1)shared.add(key+" x"+count);});
        check(shared.isEmpty(),"No two items share a picture identity, got "+shared);
        // Camp items draw from the painted camp atlas, not Canvas shapes;
        // bed/double bed and weaving frame/loom chair have distinct cells.
        boolean campPainted=true;
        for(int id:new int[]{82,10,15,85,34,117,88,50,87,60})
            if(ItemArtMap.SHEET[id]!=ItemArtMap.CAMP_SHEET)campPainted=false;
        check(campPainted
            &&!ItemArtMap.artKey(15).equals(ItemArtMap.artKey(85))
            &&!ItemArtMap.artKey(34).equals(ItemArtMap.artKey(117)),
            "Camp items use painted atlas cells, bed and loom variants differ");
        check(!ItemArtMap.artKey(51).equals(ItemArtMap.artKey(52))
            &&!ItemArtMap.artKey(48).equals(ItemArtMap.artKey(49))
            &&!ItemArtMap.artKey(62).equals(ItemArtMap.artKey(63)),
            "Parrot, toucan, ibis and the two snakes have pictures of their own");
        // No English player-facing catalog or journal text remains: the
        // pinned pack's English is replaced at load, clothing included.
        String[] englishWords={" the "," this "," you "," your "," with "," from ","PRESS","TOUCH","STAND","CHOOSE"};
        int englishDescriptions=0,blankDescriptions=0;
        for(int id=0;id<data.items.length;id++){
            String description=data.items[id].description;
            if(description.isBlank())blankDescriptions++;
            for(String word:englishWords)if((" "+description+" ").contains(word))englishDescriptions++;
        }
        check(blankDescriptions==0,"Every item, clothing included, has a description");
        check(englishDescriptions==0,"No item description is English");
        int englishEvents=0;
        for(GameData.Event event:data.events){
            if(event.title.isBlank()||event.text.isBlank())englishEvents++;
            for(String word:englishWords)if((" "+event.text+" ").contains(word))englishEvents++;
        }
        check(data.events.length==13&&englishEvents==0,
            "All 13 tutorial journal entries are Hungarian with native touch wording");
        // One Hungarian name per item, used on map, backpack and recipes.
        Set<String> names=new HashSet<>();
        for(GameData.Item item:data.items)names.add(item.name);
        check(names.size()==data.items.length,"All item names are distinct Hungarian names");
    }

    /** The optional cove find stays off the critical route and is reachable at high tide without the ford. */
    static void coveKeepsakeChecks(){
        byte[] objects=DriftwoodCove.initialObjects();
        check(DriftwoodCove.keepsakeAvailable(objects),"A fresh cove holds the optional keepsake");
        check(DriftwoodCove.remainingSalvage(objects)==3,"The keepsake does not count as required salvage");
        int tile=DriftwoodCove.KEEPSAKE_TILE;
        check(!data.items[DriftwoodCove.KEEPSAKE_ITEM].name.isEmpty()&&data.items[DriftwoodCove.KEEPSAKE_ITEM].attributes[0]==0
            &&data.items[DriftwoodCove.KEEPSAKE_ITEM].attributes[2]<=0,"The keepsake needs no tool or special action");
        // Breadth-first walk over dry land only (no ford, i.e. high tide) from the northern beach.
        int size=DriftwoodCove.SIZE;boolean[] seen=new boolean[size*size];
        java.util.ArrayDeque<Integer> queue=new java.util.ArrayDeque<>();
        int start=8*size+12;seen[start]=true;queue.add(start);
        while(!queue.isEmpty()){
            int cell=queue.poll(),cx=cell%size,cy=cell/size;
            int[][] steps={{1,0},{-1,0},{0,1},{0,-1}};
            for(int[] step:steps){
                int nx=cx+step[0],ny=cy+step[1];
                if(nx<0||ny<0||nx>=size||ny>=size||seen[ny*size+nx])continue;
                int terrain=DriftwoodCove.tile(GameData.TERRAIN,nx,ny);
                boolean water=terrain==5||terrain==6;
                int rock=DriftwoodCove.tile(GameData.ROCKS,nx,ny),decor=DriftwoodCove.tile(GameData.DECOR,nx,ny);
                if(water||rock!=0||decor!=0)continue;
                seen[ny*size+nx]=true;queue.add(ny*size+nx);
            }
        }
        check(seen[(tile/180)*size+tile%180],"The keepsake is reachable on foot at high tide");
        objects[tile]=0;
        check(!DriftwoodCove.keepsakeAvailable(objects)&&DriftwoodCove.remainingSalvage(objects)==3,"Taking the keepsake changes nothing else");
    }


    static void strandedSaveChecks()throws Exception {
        // Organic shorelines (2026-12): map data is code, so a tile that
        // was dry land when a save was written can be water now. Loading
        // must relocate the player to the nearest walkable tile of the
        // same area instead of rejecting the save.
        check(QuietReef.tile(GameData.TERRAIN,28,20)==5,
            "Reef east inlet is water in the organic shoreline");
        GameEngine reef=new GameEngine(data);
        reef.enterReef();
        reef.x=28.5f;reef.y=20.5f; // Dry grass before the shoreline change.
        GameEngine restoredReef=new GameEngine(data);
        restoredReef.load(reef.encodeSave());
        check(restoredReef.inReef()&&restoredReef.passable((int)restoredReef.x,(int)restoredReef.y)
            &&!((int)restoredReef.x==28&&(int)restoredReef.y==20),
            "Reef save on a flooded tile loads onto nearby dry land");
        // Cove: the new decorative palm at (15,8) blocks its tile; a save
        // written while standing there must still load.
        check(DriftwoodCove.tile(GameData.DECOR,15,8)==18,
            "Cove building beach has its decorative palm");
        GameEngine base=new GameEngine(data);
        byte[] save=base.encodeSave();
        int coveBytes=2+24*24,clothingBytes=4;
        int facingOffset=save.length-Long.BYTES-clothingBytes-coveBytes-Integer.BYTES-2;
        int raftOffset=facingOffset+1+Integer.BYTES;
        int positionOffset=Integer.BYTES+Short.BYTES+data.sourceHash.length();
        ByteBuffer.wrap(save).putFloat(positionOffset,15.5f).putFloat(positionOffset+Float.BYTES,8.5f);
        save[raftOffset]=0;
        save[raftOffset+1]=1; // Cove.
        save[raftOffset+2]=1; // Visited.
        withSaveChecksum(save);
        GameEngine restoredCove=new GameEngine(data);
        restoredCove.load(save);
        check(restoredCove.inCove()&&restoredCove.passable((int)restoredCove.x,(int)restoredCove.y)
            &&!((int)restoredCove.x==15&&(int)restoredCove.y==8),
            "Cove save on the palm tile loads onto nearby walkable land");
    }

    static void buildingGroundChecks()throws Exception {
        // Regression (tester report, 2026-12): a tent could be pitched on
        // the island tidal flat (terrain 4). passable() allows wading
        // there, and nearbyBuildingSite() trusted passable() alone, so
        // every structure funnelled through it — tent, movable camp gear
        // and crafted buildings — could end up standing in the water.
        GameEngine fixture=new GameEngine(data);
        check(fixture.mapTile(GameData.TERRAIN,112,5)==4,
            "Tidal flat fixture tile (112,5) is terrain 4");
        GameEngine tidal=new GameEngine(data);
        tidal.x=113.5f;tidal.y=5.5f;tidal.inventory[GameEngine.TENT_ITEM]=1;
        check(!tidal.placeTent(()->{}),
            "Tent cannot be pitched when the only site is the tidal flat");
        check(tidal.inventory[GameEngine.TENT_ITEM]==1
            &&tidal.findObject(GameEngine.TENT_ITEM)<0,
            "Refused tidal pitch keeps the tent in the backpack");
        // A dry site next door must still work from the same shore.
        GameEngine shore=new GameEngine(data);
        int flag=shore.findObject(17);
        shore.x=flag%180+.5f;shore.y=flag/180+1.5f;
        shore.inventory[GameEngine.TENT_ITEM]=1;
        check(shore.placeTent(()->{}),"Tent still pitches on dry camp ground");
        int tentTile=shore.selected;
        int tentTerrain=shore.mapTile(GameData.TERRAIN,tentTile%180,tentTile/180);
        check(tentTerrain!=4&&tentTerrain!=5&&tentTerrain!=6
            &&tentTerrain!=12&&tentTerrain!=13&&tentTerrain!=14,
            "Pitched tent stands on dry land");
        // Sweep: from every reachable player position, no placement of
        // any structure may land on water or tidal terrain.
        sweepBuildingGround(new GameEngine(data),"island");
        GameEngine reef=new GameEngine(data);reef.enterReef();
        sweepBuildingGround(reef,"reef");
    }

    static void wetBuildingSaveChecks()throws Exception {
        // Load-time companion to buildingGroundChecks (Levi's decision,
        // 2026-12): a save written while a tent stood on the tidal flat
        // must load with the tent moved to nearby dry building ground —
        // not rejected, and the tent must not be lost. Vessels are not
        // buildings: a moored raft stays on its water tile.
        GameEngine legacy=new GameEngine(data);
        int tidal=5*180+112;
        check(legacy.mapTile(GameData.TERRAIN,112,5)==4,
            "Wet-save fixture tile (112,5) is terrain 4");
        legacy.objects[tidal]=(byte)(GameEngine.TENT_ITEM+1);
        int raftTile=-1;
        for(int i=0;i<legacy.objects.length&&raftTile<0;i++){
            int terrain=legacy.mapTile(GameData.TERRAIN,i%180,i/180);
            if((terrain==5||terrain==6)&&legacy.objects[i]==0)raftTile=i;
        }
        check(raftTile>=0,"Wet-save fixture found a free water tile for the raft");
        legacy.objects[raftTile]=(byte)(GameEngine.RAFT_ITEM+1);
        GameEngine restored=new GameEngine(data);
        restored.load(legacy.encodeSave());
        int tent=restored.findObject(GameEngine.TENT_ITEM);
        check(tent>=0&&tent!=tidal,"Loaded wet-save tent survives and leaves the tidal tile");
        int tentTerrain=restored.mapTile(GameData.TERRAIN,tent%180,tent/180);
        check(tentTerrain!=4&&tentTerrain!=5&&tentTerrain!=6
            &&tentTerrain!=12&&tentTerrain!=13&&tentTerrain!=14,
            "Loaded wet-save tent stands on dry land (terrain "+tentTerrain+")");
        check(restored.objects[raftTile]==(byte)(GameEngine.RAFT_ITEM+1),
            "Moored raft is not relocated by the building migration");
    }

    private static void sweepBuildingGround(GameEngine e,String name)throws Exception {
        int[] items={GameEngine.TENT_ITEM,GameEngine.SINGLE_BED_ITEM,
            GameEngine.DOUBLE_BED_ITEM,GameEngine.ROASTING_SPIT_ITEM,
            GameEngine.POT_ITEM,ExpansionCatalog.HAMMOCK,ExpansionCatalog.SHELTER};
        int placed=0,size=e.mapSize();
        for(int py=0;py<size;py++)for(int px=0;px<size;px++){
            if(!e.passable(px,py))continue;
            for(int id:items){
                e.x=px+.5f;e.y=py+.5f;e.inventory[id]=1;
                boolean ok=id==GameEngine.TENT_ITEM?e.placeTent(()->{})
                    :e.placeCampItem(id,()->{});
                if(ok){
                    placed++;
                    int tile=e.selected;
                    int terrain=e.mapTile(GameData.TERRAIN,tile%180,tile/180);
                    check(terrain!=4&&terrain!=5&&terrain!=6
                        &&terrain!=12&&terrain!=13&&terrain!=14,
                        "Placed "+name+" item "+id+" stands on dry land at "
                            +(tile%180)+","+(tile/180)+" (terrain "+terrain+")");
                    if(id==GameEngine.TENT_ITEM)e.packTent(tile,()->{});
                    else e.packCampItem(tile,()->{});
                }
                e.inventory[id]=0;
            }
        }
        check(placed>0,"Building sweep placed structures on the "+name);
    }

    static void reefMapChecks()throws Exception {
        // Regression: every reef cell must be readable on every layer;
        // GameView builds the reef minimap in its constructor at startup,
        // so a short map row crashed the app immediately on launch.
        boolean allCells=true;
        for(int y=0;y<QuietReef.SIZE;y++)for(int x=0;x<QuietReef.SIZE;x++)
            for(int layer=0;layer<4;layer++)
                if(QuietReef.tile(layer,x,y)<0)allCells=false;
        check(allCells,"Every reef map cell is readable on every layer (startup minimap)");
        GameEngine reef=new GameEngine(data);
        byte[] islandBefore=reef.objects.clone();
        reef.enterReef();
        check(reef.inReef()&&reef.mapSize()==QuietReef.SIZE
            &&(int)reef.x==QuietReef.ARRIVAL_X&&(int)reef.y==QuietReef.ARRIVAL_Y
            &&reef.passable(QuietReef.ARRIVAL_X,QuietReef.ARRIVAL_Y),
            "Reef arrival is a safe dry harbor tile in its own region");
        check(reef.objectAt(QuietReef.CAMP_TENT_TILE)==9
            &&reef.objectAt(QuietReef.CAMP_FIRE_TILE)==16
            &&reef.objectAt(QuietReef.CAMP_BARREL_TILE)==50
            &&reef.objectAt(QuietReef.SHORTCUT_TILE)==11
            &&reef.objectAt(QuietReef.SIGNAL_TILE)<0,
            "Abandoned camp, log and empty signal site use existing item ids");
        check(reef.navigate(QuietReef.CAMP_TILE%180,QuietReef.CAMP_TILE/180),
            "Harbor to abandoned camp is walkable");
        int harborToCamp=reef.route.size();reef.stop();
        reef.x=QuietReef.CAMP_TILE%180+.5f;reef.y=QuietReef.CAMP_TILE/180+.5f;
        check(reef.navigate(QuietReef.SIGNAL_TILE%180,QuietReef.SIGNAL_TILE/180),
            "Camp to northern bluff is walkable by the long western path");
        int campToSignal=reef.route.size();reef.stop();
        check(!reef.passable(QuietReef.SHORTCUT_X,QuietReef.SHORTCUT_Y),
            "The log shortcut is not walkable before it is opened");
        reef.x=QuietReef.ARRIVAL_X+.5f;reef.y=QuietReef.ARRIVAL_Y+.5f;
        check(reef.navigate(QuietReef.SIGNAL_TILE%180,QuietReef.SIGNAL_TILE/180),
            "Harbor to bluff works without the shortcut");
        int longRoute=reef.route.size();reef.stop();
        reef.setReefShortcutOpen(true);
        check(reef.passable(QuietReef.SHORTCUT_X,QuietReef.SHORTCUT_Y)
            &&reef.navigate(QuietReef.SIGNAL_TILE%180,QuietReef.SIGNAL_TILE/180)
            &&reef.route.contains(QuietReef.SHORTCUT_TILE)
            &&reef.route.size()<longRoute,
            "Opened log shortcut shortens the harbor-to-bluff walk");
        reef.stop();
        reef.x=QuietReef.SIGNAL_TILE%180+.5f;reef.y=QuietReef.SIGNAL_TILE/180+.5f;
        check(reef.navigate(QuietReef.ARRIVAL_X,QuietReef.ARRIVAL_Y),
            "Bluff to harbor return route works");
        reef.stop();
        check(harborToCamp>0&&campToSignal>harborToCamp,
            "The three reef places form a real journey, not one screen");
        // Saved coordinates stay in their own region.
        reef.x=QuietReef.CAMP_TILE%180+.5f;reef.y=QuietReef.CAMP_TILE/180+.5f;
        reef.inventory[3]=4;
        byte[] encoded=reef.encodeSave();
        check(ByteBuffer.wrap(encoded).getInt()==0x43535638,
            "Reef state is written as CSV8");
        GameEngine restored=new GameEngine(data);
        restored.load(encoded);
        check(restored.inReef()&&restored.reefShortcutOpen()
            &&(int)restored.x==QuietReef.CAMP_TILE%180&&(int)restored.y==QuietReef.CAMP_TILE/180
            &&restored.inventory[3]==4
            &&restored.objectAt(QuietReef.CAMP_BARREL_TILE)==50
            &&Arrays.equals(islandBefore,restored.objects),
            "CSV8 round-trip keeps reef place, shortcut and island world apart");
        GameEngine island=new GameEngine(data);
        byte[] legacy=island.encodeSave();
        check(ByteBuffer.wrap(legacy).getInt()!=0x43535638,
            "Untouched island saves keep the older layout");
        GameEngine legacyRestored=new GameEngine(data);
        legacyRestored.load(legacy);
        check(legacyRestored.inIsland()&&!legacyRestored.reefShortcutOpen(),
            "Older saves load with reef defaults");
        check(Arrays.equals(data.layers[GameData.OBJECTS],island.objects)
            &&data.width==180&&data.height==180,
            "Original 180x180 map data is unchanged by the expansion");
        // Cove story point: dry grass strip, reachable without the ford.
        int logX=DriftwoodCove.LOG_PAGE_X,logY=DriftwoodCove.LOG_PAGE_Y;
        check(DriftwoodCove.tile(GameData.TERRAIN,logX,logY)==1
            &&DriftwoodCove.tile(GameData.DECOR,logX,logY)==0
            &&DriftwoodCove.tile(GameData.ROCKS,logX,logY)==0
            &&!DriftwoodCove.ford(logX,logY),
            "Cove log-page point is dry, non-blocking story data");
    }

    static GameEngine coveEngine(float hour,boolean afloat)throws Exception {
        GameEngine base=new GameEngine(data);
        base.hour=hour;
        byte[] save=base.encodeSave();
        int coveBytes=2+24*24,clothingBytes=4;
        int facingOffset=save.length-Long.BYTES-clothingBytes-coveBytes-Integer.BYTES-2;
        int raftOffset=facingOffset+1+Integer.BYTES;
        int positionOffset=Integer.BYTES+Short.BYTES+data.sourceHash.length();
        ByteBuffer.wrap(save).putFloat(positionOffset,11.5f).putFloat(positionOffset+Float.BYTES,afloat?15.5f:14.5f);
        save[raftOffset]=(byte)(afloat?1:0);
        save[raftOffset+1]=1; // Cove.
        save[raftOffset+2]=1; // Visited.
        withSaveChecksum(save);
        GameEngine game=new GameEngine(data);
        game.load(save);
        return game;
    }

    static void storyChecks()throws Exception {
        // III. Optional cove thread at both tides, once only, saved.
        for(float hour:new float[]{8f,14f}){
            GameEngine cove=coveEngine(hour,true);
            cove.direction=3;
            String landed=cove.useRaft(-1,()->{});
            check(cove.storyHas(GameEngine.STORY_COVE_LANDED)
                &&landed.contains("megcsillant"),
                "First cove landing records the chapter and hints at the log page: "+landed);
            check(cove.navigate(DriftwoodCove.LOG_PAGE_X,DriftwoodCove.LOG_PAGE_Y),
                "Log page is reachable at hour "+hour+" (ford or upper path)");
            cove.stop();
            cove.x=DriftwoodCove.LOG_PAGE_X+.5f;cove.y=DriftwoodCove.LOG_PAGE_Y+.5f;
            check(cove.storyAction()==4,"Log page offers its story action nearby");
            String page=cove.readCoveLog(()->{});
            check(page.contains("védett kikötő")&&cove.storyHas(GameEngine.STORY_COVE_LOG),
                "Log page text is recorded once");
            check(cove.readCoveLog(()->{}).contains("már elolvastad"),
                "Log page does not repeat");
            GameEngine restored=new GameEngine(data);
            restored.load(cove.encodeSave());
            check(restored.storyHas(GameEngine.STORY_COVE_LOG)&&restored.inCove(),
                "Cove log state survives save/load");
        }
        // Failed save rolls the log page back.
        GameEngine coveFail=coveEngine(8f,false);
        coveFail.x=DriftwoodCove.LOG_PAGE_X+.5f;coveFail.y=DriftwoodCove.LOG_PAGE_Y+.5f;
        // Landing flag is required for the action; read directly still works by proximity.
        try{
            coveFail.readCoveLog(()->{throw new IOException("test");});
            throw new AssertionError("Failed log save must propagate");
        }catch(IOException expected){
            check(!coveFail.storyHas(GameEngine.STORY_COVE_LOG),
                "Failed log save rolls the one-time flag back");
        }

        // IV+V. Classic ending, then the reef finale with an empty backpack.
        GameEngine classic=new GameEngine(data);
        check(classic.startReefAdventure(()->{}).contains("Előbb fejezd be"),
            "Reef cannot start before the classic ending");
        int wreck=classic.findObject(18);
        classic.x=wreck%180+.5f;classic.y=wreck/180+.5f;
        GameData.Recipe ship=data.recipe(GameEngine.PIRATE_SHIP);
        for(int[] part:ship.ingredients)classic.inventory[part[0]]+=part[1];
        for(int[] part:ship.tools)classic.inventory[part[0]]+=part[1];
        check(classic.craft(GameEngine.PIRATE_SHIP).startsWith("Elkészült")
            &&classic.storyHas(GameEngine.STORY_CLASSIC_DONE),
            "Classic ship completion is recorded once");
        byte[] classicSave=classic.encodeSave();
        GameEngine reef=new GameEngine(data);
        reef.load(classicSave);
        Arrays.fill(reef.inventory,0); // Empty brought inventory.
        String arrival=reef.startReefAdventure(()->{});
        check(reef.inReef()&&arrival.contains("Füstöt láttam")
            &&reef.startReefAdventure(()->{}).contains("már elkezdődött"),
            "Reef arrival is a story transition, not a repeated teleport");
        GameEngine classicAgain=new GameEngine(data);
        classicAgain.load(classicSave);
        check(classicAgain.inIsland()&&classicAgain.voyageCompleted(),
            "Classic completed save is untouched by the continuation");
        check(JourneyJournal.current(reef).title().equals("Az elhagyott tábor"),
            "Journal leads to the abandoned camp first");
        reef.x=10.5f;reef.y=19.5f;
        reef.selected=QuietReef.CAMP_BARREL_TILE;
        String note=reef.interact();
        check(note.contains("gyújtsd meg a tüzet")&&reef.storyHas(GameEngine.STORY_CAMP_FOUND),
            "Camp barrel gives the recognition note");
        // Gather signal material on the reef itself.
        for(int tile:new int[]{20*180+7,21*180+13,21*180+8,17*180+12,22*180+9,19*180+14,22*180+20,20*180+23}){
            reef.x=tile%180+.5f;reef.y=tile/180+.5f;reef.selected=tile;
            reef.interact();
        }
        reef.x=10.5f;reef.y=18.5f;reef.selected=18*180+10; // Knife at camp.
        reef.interact();
        for(int tile:new int[]{22*180+9,19*180+14,20*180+23}){
            reef.x=tile%180+.5f;reef.y=tile/180+.5f;reef.selected=tile;
            reef.interact();
        }
        check(reef.inventory[3]>=2&&reef.inventory[8]>=2&&reef.inventory[7]>=3,
            "Signal material is obtainable on the reef with an empty backpack: "
                +reef.inventory[3]+"/"+reef.inventory[8]+"/"+reef.inventory[7]);
        reef.x=QuietReef.SIGNAL_TILE%180+.5f;reef.y=QuietReef.SIGNAL_TILE/180+.5f;
        check(reef.storyAction()==1,"Signal site offers the fire action");
        int grass=reef.inventory[7],branch=reef.inventory[8],stone=reef.inventory[3];
        try{
            reef.lightSignalFire(()->{throw new IOException("test");});
            throw new AssertionError("Failed signal save must propagate");
        }catch(IOException expected){
            check(reef.inventory[7]==grass&&reef.inventory[8]==branch&&reef.inventory[3]==stone
                &&!reef.storyHas(GameEngine.STORY_SIGNAL_LIT),
                "Failed signal save consumes nothing");
        }
        String answer=reef.lightSignalFire(()->{});
        check(answer.contains("fény válaszolt")&&reef.storyHas(GameEngine.STORY_ANSWER_SEEN)
            &&reef.objectAt(QuietReef.SIGNAL_TILE)==16,
            "Signal fire opens the saved answer state");
        check(reef.lightSignalFire(()->{}).contains("már ég"),
            "Signal fire does not relight or consume again");
        // Saving while standing on the lit fire must load back: the fire
        // object makes its tile impassable, but it is a reachable state.
        GameEngine onFire=new GameEngine(data);
        onFire.load(reef.encodeSave());
        check(onFire.inReef()&&onFire.storyHas(GameEngine.STORY_ANSWER_SEEN)
            &&(int)onFire.x==QuietReef.SIGNAL_TILE%180
            &&(int)onFire.y==QuietReef.SIGNAL_TILE/180,
            "Save standing on the signal fire loads back");
        // Shortcut from the bluff side, then both finale choices.
        reef.x=QuietReef.SHORTCUT_NORTH_TILE%180+.5f;reef.y=QuietReef.SHORTCUT_NORTH_TILE/180+.5f;
        check(reef.storyAction()==2&&reef.openReefShortcut(()->{}).contains("járható")
            &&reef.reefShortcutOpen(),"Log shortcut opens from the bluff side");
        reef.x=QuietReef.HARBOR_TILE%180+.5f;reef.y=QuietReef.HARBOR_TILE/180+.5f;
        check(reef.storyAction()==6,"Harbor offers the glowing-path observation first");
        check(reef.observeGlowingPath(()->{}).contains("kikötőparton")
            &&reef.glowingPathCount()==1,"Harbor observation recorded once");
        check(reef.storyAction()==3,"Harbor then offers the finale decision");
        check(reef.chooseFinale(false,()->{}).contains("Maradok még")
            &&reef.storyHas(GameEngine.STORY_STAY),
            "Staying records free play");
        GameEngine stayed=new GameEngine(data);
        stayed.load(reef.encodeSave());
        check(stayed.inReef()&&stayed.storyHas(GameEngine.STORY_STAY)
            &&JourneyJournal.current(stayed).title().equals("A világító ösvény"),
            "Free play and glowing-path journal survive reload");
        stayed.x=QuietReef.HARBOR_TILE%180+.5f;stayed.y=QuietReef.HARBOR_TILE/180+.5f;
        check(stayed.chooseFinale(true,()->{}).contains("Ideje hazamennem")
            &&stayed.storyHas(GameEngine.STORY_HOME),
            "Later homecoming is still available after staying");
        check(stayed.chooseFinale(true,()->{}).contains("már rögzítve"),
            "Homecoming does not repeat");

        // Missing signal material lists the shortage without consuming.
        GameEngine poor=new GameEngine(data);
        poor.load(classicSave);
        Arrays.fill(poor.inventory,0);
        poor.startReefAdventure(()->{});
        poor.x=QuietReef.SIGNAL_TILE%180+.5f;poor.y=QuietReef.SIGNAL_TILE/180+.5f;
        poor.inventory[3]=1;
        String missing=poor.lightSignalFire(()->{});
        check(missing.contains("hiányzik")&&missing.contains("Száraz fű")
            &&poor.inventory[3]==1&&!poor.storyHas(GameEngine.STORY_SIGNAL_LIT),
            "Signal shortage is named and nothing is consumed: "+missing);

        // VI. Daily tasks: event progress, one reward, day change.
        GameEngine daily=new GameEngine(data);
        daily.inventory[14]=1;daily.inventory[3]=1;
        daily.day=2;daily.ensureDailyTasks();
        check(daily.dailyTaskCount()==2,"Two daily tasks from available activities");
        int firstTask=daily.dailyTaskId(0),secondTask=daily.dailyTaskId(1);
        GameEngine dailyReload=new GameEngine(data);
        dailyReload.load(daily.encodeSave());
        check(dailyReload.dailyTaskId(0)==firstTask&&dailyReload.dailyTaskId(1)==secondTask,
            "Same game day reload keeps the same task list");
        // Complete the stone task by picking stones up, wherever it sits.
        int stoneSlot=daily.dailyTaskId(0)==GameEngine.DAILY_STONE?0:1;
        if(daily.dailyTaskId(stoneSlot)==GameEngine.DAILY_STONE){
            for(int i=0;i<3;i++){
                int tile=reachable(daily,3);
                daily.x=tile%180+.5f;daily.y=tile/180+.5f;daily.selected=tile;
                daily.interact();
            }
            check(daily.dailyTaskProgress(stoneSlot)==3,
                "Stone pickups advance the daily task by event, not menu");
            int mango=daily.inventory[0];
            check(daily.claimDailyTask(stoneSlot,()->{}).contains("+1 Mangó")
                &&daily.inventory[0]==mango+1,"Daily reward is paid once");
            check(daily.claimDailyTask(stoneSlot,()->{}).contains("már átvetted")
                &&daily.inventory[0]==mango+1,"Daily reward cannot be claimed twice");
        }
        daily.day=3;daily.ensureDailyTasks();
        check(daily.dailyTaskProgress(0)==0&&!daily.dailyTaskClaimed(0),
            "Day change expires unfinished and unclaimed daily tasks");
        GameEngine few=new GameEngine(data);
        check(few.dailyTaskCount()==2
            &&few.dailyTaskId(0)!=GameEngine.DAILY_FISHING
            &&few.dailyTaskId(1)!=GameEngine.DAILY_FISHING
            &&few.dailyTaskId(0)!=GameEngine.DAILY_COCONUT
            &&few.dailyTaskId(1)!=GameEngine.DAILY_COCONUT,
            "Without rod or stone, tool-bound daily tasks are not offered");

        // Migration: an already-won older save marks the classic milestone.
        GameEngine won=new GameEngine(data);
        won.objects[wreck]=20; // Pirate ship object, as an old finished save holds it.
        GameEngine migrated=new GameEngine(data);
        migrated.load(won.encodeSave());
        check(migrated.storyHas(GameEngine.STORY_CLASSIC_DONE),
            "Already-won save migrates with the classic milestone marked: ship="+migrated.voyageCompleted()+" flags="+migrated.storyFlags());

        // QA entry: fresh continuation at the reef harbor, finale start,
        // without the classic ending; repeat does not duplicate.
        GameEngine qa=new GameEngine(data);
        String qaArrival=qa.startQaReefAdventure(()->{});
        check(qa.inReef()&&qa.storyHas(GameEngine.STORY_REEF_STARTED)
            &&(int)qa.x==QuietReef.ARRIVAL_X&&(int)qa.y==QuietReef.ARRIVAL_Y
            &&qaArrival.contains("kikötőpartján"),
            "QA entry starts the finale at the reef harbor: "+qaArrival);
        check(qa.startQaReefAdventure(()->{}).contains("már elkezdődött")
            &&qa.inReef(),
            "QA entry repeat does not restart the reef adventure");
        GameEngine qaRestored=new GameEngine(data);
        qaRestored.load(qa.encodeSave());
        check(qaRestored.inReef()
            &&qaRestored.storyHas(GameEngine.STORY_REEF_STARTED),
            "QA continuation state survives save/load");
        // Glowing path: any order, journal entries, reload, home stays open.
        GameEngine path=new GameEngine(data);
        path.startQaGlowingPath(()->{});
        check(path.inReef()&&path.storyHas(GameEngine.STORY_ANSWER_SEEN)
            &&path.glowingPathCount()==0,"QA glowing path starts after the answer");
        path.x=QuietReef.SIGNAL_TILE%180+.5f;path.y=QuietReef.SIGNAL_TILE/180+.5f;
        check(path.storyAction()==7&&path.observeGlowingPath(()->{}).contains("szirtről"),
            "Signal observation in any order");
        path.x=QuietReef.CAMP_TILE%180+.5f;path.y=QuietReef.CAMP_TILE/180+.5f;
        check(path.storyAction()==5,"Camp observation offered");
        try{
            path.observeGlowingPath(()->{throw new IOException("test");});
            throw new AssertionError("Failed observation save must propagate");
        }catch(IOException expected){
            check(path.glowingPathCount()==1,"Failed observation save records nothing");
        }
        path.observeGlowingPath(()->{});
        path.x=QuietReef.HARBOR_TILE%180+.5f;path.y=QuietReef.HARBOR_TILE/180+.5f;
        check(path.observeGlowingPath(()->{}).contains("berajzoltam")
            &&path.glowingPathCount()==3,"Third observation completes the journal drawing");
        check(path.storyAction()==3,"Homecoming decision still available after the path");
        GameEngine pathReload=new GameEngine(data);
        pathReload.load(path.encodeSave());
        check(pathReload.glowingPathCount()==3
            &&JourneyJournal.current(pathReload).title().equals("Döntés a kikötőben"),
            "Glowing path survives CSV8 reload");
        // Corrupt story bits beyond the known mask are rejected.
        byte[] corrupt=path.encodeSave();
        corrupt[corrupt.length-30]^=0x40;
        GameEngine corruptLoad=new GameEngine(data);
        boolean rejected=false;
        try{corruptLoad.load(corrupt);}catch(IOException expected){rejected=true;}
        check(rejected,"Corrupt save bytes are rejected, not partially loaded");
        // Normal rule unchanged: no reef without the classic ending.
        GameEngine normal=new GameEngine(data);
        check(normal.startReefAdventure(()->{}).contains("Előbb fejezd be")
            &&normal.inIsland(),
            "Normal reef start still requires the classic ending");
    }

    static void cameraFollowChecks(){
        IslandCamera camera=new IslandCamera(6); // facing north, heading 0
        for(int i=0;i<15;i++)camera.advance(100);
        check(camera.settled()&&Math.abs(camera.yaw())<.001,"Camera settles behind a north-facing hero");
        camera.follow(.05f,0,.016f);
        check(Math.abs(camera.yaw())<.02f,"Automatic follow starts turning only slowly");
        for(int i=0;i<600;i++)camera.follow(.05f,0,.016f);
        check(Math.abs(camera.yaw()+Math.PI/2)<.07,"Camera ends behind eastward movement");
        float aligned=camera.yaw();
        for(int i=0;i<120;i++)camera.follow(0,0,.016f);
        check(camera.yaw()==aligned,"Standing still never rotates the camera");
        camera.orbit(.8f);
        for(int i=0;i<120;i++)camera.follow(.05f,0,.016f);
        check(Math.abs(camera.yaw()-.8f)<.0001,"Manual orbit overrides the follow for a few seconds");
        for(int i=0;i<600;i++)camera.follow(.05f,0,.016f);
        check(Math.abs(camera.yaw()+Math.PI/2)<.07,"Follow resumes after the manual hold expires");
        camera.setAutoFollow(false);
        float held=camera.yaw();
        for(int i=0;i<300;i++)camera.follow(0,.05f,.016f);
        check(camera.yaw()==held,"Disabled automatic follow leaves the heading alone");
    }
    public static void main(String[] args)throws Exception {
        data=new GameData(new FileInputStream(args[0]));
        check(data.items.length==ExpansionCatalog.TOTAL_ITEMS
            &&data.recipes.length==45+ExpansionCatalog.RECIPES.length,
            "Original 120/45 catalog plus expansion items and recipes");
        check(data.sourceHash.equals("f7066eacb94da5e624d488a9b0e058b1f1b70f8c3cb39c6a37a8b8e8e68c74a8"),"Expected original source fingerprint");
        GameEngine e=new GameEngine(data);
        check(e.passable((int)e.x,(int)e.y),"Spawn is on a walkable tile");
        check(!e.passable(-1,4)&&!e.passable(180,4),"Map bounds block movement");
        int knife=e.findObject(76);String far=e.interact();
        check(e.inventory[76]==0,"Distant knife cannot be gathered");
        approach(e,knife);e.selected=knife;
        check(e.interact().contains(data.items[76].name)&&e.inventory[76]==1&&e.objectAt(knife)==-1,"Original knife is picked up once");
        e.selected=knife;e.interact();check(e.inventory[76]==1,"Repeated action does not duplicate the picked-up tool");
        int branch=reachable(e,8),stone=reachable(e,3),vine=reachable(e,6);
        for(int tile:new int[]{branch,stone,vine}){approach(e,tile);e.selected=tile;e.interact();}
        check(e.inventory[8]>0&&e.inventory[3]>0&&e.inventory[6]>0,"Original nearby materials can be collected using the knife");
        check(e.missing(data.recipe(5)).isEmpty(),"Axe's original ingredient requirements are satisfied");
        check(e.craft(5).contains("Elkészült")&&e.inventory[5]==1&&e.inventory[76]==1,"Axe crafting consumes materials and retains the knife");
        int[] unchanged=e.inventory.clone();e.craft(19);check(Arrays.equals(unchanged,e.inventory),"Failed pirate-ship crafting is atomic");
        for(GameData.Recipe r:data.recipes){
            GameEngine fresh=new GameEngine(data);
            if(r.context>=0){
                for(int[] p:r.ingredients)fresh.inventory[p[0]]+=p[1];
                for(int[] p:r.tools)fresh.inventory[p[0]]+=p[1];
                check(fresh.missing(r).contains("Hely:"),"Recipe "+r.item+" enforces original context "+r.context);
            }
        }
        // Verify 45 recipes individually, including building placement and tool retention.
        for(GameData.Recipe r:data.recipes){
            GameEngine g=new GameEngine(data);
            Arrays.fill(g.objects,(byte)0);
            g.x=10.5f;g.y=147.5f;
            // Find a patch with free neighboring ground for placeable crafted objects.
            outer:for(int yy=1;yy<179;yy++)for(int xx=1;xx<179;xx++)if(g.passable(xx,yy)&&g.passable(xx+1,yy)&&g.passable(xx,yy+1)){g.x=xx+.5f;g.y=yy+.5f;break outer;}
            if(r.context>=0){int at=(int)g.y*180+(int)g.x+1;g.objects[at]=(byte)(r.context+1);}
            for(int[] p:r.ingredients)g.inventory[p[0]]+=p[1];
            for(int[] p:r.tools)g.inventory[p[0]]+=p[1];
            check(g.missing(r).isEmpty(),"Recipe "+r.item+" accepts its exact original materials/tools/context");
            String result=g.craft(r.item);
            check(result.startsWith("Elkészült"),"Recipe "+r.item+" completes: "+result);
            for(int[] p:r.tools)check(g.inventory[p[0]]>=p[1],"Recipe "+r.item+" retains tool "+p[0]);
            check(g.inventory[r.item]>0||g.findObject(r.item)>=0,"Recipe "+r.item+" produces its result");
        }
        File file=Files.createTempFile("crusoe-native-save-",".dat").toFile();e.health=52;e.food=44;e.water=33;e.energy=71;e.day=3;e.hour=12.5f;e.save(file);
        GameEngine restored=new GameEngine(data);restored.load(file);
        check(restored.x==e.x&&restored.y==e.y&&Arrays.equals(e.inventory,restored.inventory)&&Arrays.equals(e.objects,restored.objects)&&e.seen.equals(restored.seen)&&e.health==restored.health&&e.day==restored.day,"Save/load preserves coordinates, stats, inventory, world and events");
        byte[] bytes=Files.readAllBytes(file.toPath());bytes[200]^=1;Files.write(file.toPath(),bytes);
        int[] before=restored.inventory.clone();float x=restored.x;
        try{restored.load(file);throw new AssertionError("Corrupt save accepted");}catch(IOException expected){check(restored.x==x&&Arrays.equals(before,restored.inventory),"Corrupt save is rejected without partial state changes");}
        float energy=e.energy;
        int near=reachable(e,8);e.navigate(near%180,near/180);int pending=e.route.size();
        e.update(0,0,0);check(e.energy==energy,"Zero-time frame cannot advance survival state");
        check(pending>0&&e.route.size()==pending,"First zero-time display frame preserves the requested path");
        file.delete();survivalRestChecks();saveVersionChecks();movableCampChecks();campStorageChecks();journalStoredCampChecks();stoneRespawnChecks();deferredStoneRecoveryChecks();amountLimitChecks();harvestChecks();harvestStep4Checks();characterMovementChecks();joystickAndCoconuts();progressionN01Checks();progressionStep3Checks();sailclothSupplyChecks();graphicsAndHungarianChecks();
        nearbyHunt();
        workshopChains();
        sleepRecoveryAndRodChecks();wildlifeChecks();offshoreSharkChecks();islandShoreChecks();
        animalProtectionChecks();
        walkerAnimalBlockChecks();
        coveKeepsakeChecks();
        reefMapChecks();
        strandedSaveChecks();
        buildingGroundChecks();
        wetBuildingSaveChecks();
        storyChecks();
        cameraFollowChecks();
        PlaythroughChecks.run();
        System.out.println("Engine checks passed: "+passed);
    }
}
