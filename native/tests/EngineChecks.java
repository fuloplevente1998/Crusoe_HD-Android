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
            ByteBuffer.wrap(unknownVersion).putInt(0x43535637);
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
            if(e.health<82)VoyageChecks.eatIfNeeded(e);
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
        collect(game,11,11);
        collect(game,13,5);
        collect(game,35,3);
        collect(game,39,4);
        collect(game,6,5);
        collect(game,8,5);  // Branches for the ropes
        make(game,36,6);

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
    private static void characterMovementChecks(){
        GameEngine game=new GameEngine(data);
        outer:for(int y=1;y<179;y++)for(int x=1;x<179;x++){
            if(game.passable(x,y)&&game.passable(x+1,y)&&game.passable(x,y+1)&&game.passable(x+1,y+1)){
                game.x=x+.5f;game.y=y+.5f;break outer;
            }
        }
        float startX=game.x,startY=game.y;
        game.update(.1f,.1f,0);
        check(game.x==startX&&!game.walking,"Joystick movement stays still inside the dead zone");
        game.update(.1f,.5f,0);
        float slow=game.x-startX,slowFrame=game.animation;
        game.x=startX;game.animation=0;
        game.update(.1f,1,0);
        check(slow>0&&game.x-startX>slow&&game.animation>slowFrame,
            "Partial joystick travel walks and animates slower than full travel");
        game.x=startX;game.y=startY;
        game.update(.1f,1,1);
        check(game.playerFacing()==1&&Math.abs(Math.hypot(game.x-startX,game.y-startY)-.28)<.001,
            "Diagonal walking has its own facing and the same top speed");
        game.update(.1f,0,0);
        check(!game.walking&&game.playerFacing()==1,"Releasing the joystick holds the last facing while idle");
    }

    static void joystickAndCoconuts()throws Exception {
        HarvestGame bow=new HarvestGame(81,0,4,7);float angle=bow.angle,power=bow.power;
        bow.steer(1,-1,.1f);check(bow.angle>angle&&bow.power>power,"Diagonal stick input changes both angle and power continuously");
        angle=bow.angle;power=bow.power;bow.steer(0,0,.1f);bow.steer(Float.NaN,1,.1f);
        check(bow.angle==angle&&bow.power==power,"Released stick retains aim and invalid input cannot corrupt it");
        bow.aim(-999,-999);check(bow.angle==10&&bow.power==40,"Original-style aim clamps angle and minimum power");
        bow.aim(999,999);check(bow.angle==85&&bow.power==100,"Aim cannot exceed maximum angle or power");
        bow.action();bow.steer(-1,1,.1f);check(bow.angle==85&&bow.power==100,"In-flight shot keeps its launch aim");
        HarvestGame rod=new HarvestGame(14,-1,-1,7);float hx=rod.hookX,hy=rod.hookY;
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
        for(int index=1;index<5&&!game.finished;index++)while(game.coconutHits[index]<2&&!game.finished)throwAt(game,index);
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
            java.lang.reflect.Method rest=GameEngine.class.getDeclaredMethod("rest",int.class);
            rest.setAccessible(true);
            rest.invoke(repeated,0);
            int afterRest=0;
            for(int i=0;i<repeated.objects.length;i++)if(repeated.objectAt(i)==3)afterRest++;
            check(repeated.day==beforeRestDay+1&&afterRest==54,
                  "Sleeping across 04:00 replenishes stones through the same clock logic");
            // A second sleep stays within the new day; no early refresh is allowed.
            int removed=-1;
            for(int i=0;i<repeated.objects.length;i++)if(repeated.objectAt(i)==3){
                repeated.objects[i]=0;removed=i;break;
            }
            rest.invoke(repeated,0);
            check(removed>=0&&repeated.objects[removed]==0,
                  "Same-day rest before next 04:00 does not refresh resource sites");

        } finally {
            saved.delete();
        }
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

    private static void wildlifeChecks()throws Exception {
        GameEngine game=new GameEngine(data);
        int goat=4,home=15*180+43;
        game.x=42.5f;game.y=15.5f;
        for(int frame=0;frame<40&&game.objectAt(home)==goat;frame++)game.update(.1f,0,0);
        int moved=goatNearHome(game,home,goat);
        check(moved>=0&&moved!=home&&game.objectAt(home)==-1,"Nearby wildlife moves to a real unoccupied tile");
        check(game.wildlifeStepOrigin(moved)==home&&game.wildlifeTapTarget(home)==moved,
            "The moving sprite and a tap at the start of its step refer to the same animal");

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

    public static void main(String[] args)throws Exception {
        data=new GameData(new FileInputStream(args[0]));
        check(data.items.length==120&&data.recipes.length==45,"Complete original item and recipe catalog");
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
        file.delete();saveVersionChecks();campStorageChecks();stoneRespawnChecks();harvestChecks();characterMovementChecks();joystickAndCoconuts();progressionN01Checks();sailclothSupplyChecks();
        wildlifeChecks();
        animalProtectionChecks();
        walkerAnimalBlockChecks();
        VoyageChecks.buildShip(wreckRouteChecks());
        System.out.println("Engine checks passed: "+passed);
    }
}
