package hu.crusoe.standalone;

import static hu.crusoe.standalone.EngineChecks.check;
import static hu.crusoe.standalone.EngineChecks.make;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.function.IntPredicate;

/** Continues the beach-to-raft game with player actions and carries its supplies through to the ship. */
final class VoyageChecks {
    private static final int WIDTH=180;
    private static final int TENT=9, CABIN=10, CLOTH=12, RAFT=94, SHIP=19;

    private static final int[] PROVISIONS={0,27,28,25,24,66,71,75};

    static GameEngine buildShip(GameEngine game)throws Exception {
        Path save=Files.createTempFile("crusoe-expedition-",".save");
        try {
            VoyageChecks voyage=new VoyageChecks(game,save);
            voyage.run();
            return voyage.game;
        } finally {
            Files.deleteIfExists(save);
        }
    }

    private GameEngine game;
    private final Path save;

    private VoyageChecks(GameEngine game,Path save){
        this.game=game;
        this.save=save;
    }

    private void run()throws Exception {
        check(!game.voyageCompleted(),"A new expedition starts without a completed voyage");
        int firstCamp=game.findObject(TENT);
        walkTo(firstCamp);
        check(game.packTent(firstCamp,()->{}),"Bring the tent on the voyage");
        stock(18);
        embark();
        landFor(game.findObject(92));
        gather(92,1);
        embark();
        landFor(game.findObject(86));
        gather(86,1);
        embark();
        landFor(game.findObject(22));
        gather(22,1);
        stock(18);

        embark();
        landAt(105,6);
        pick(105,23,21);
        gather(79,1);
        visitPickup(108,21,93);
        visitPickup(103,8,71);
        visitPickup(106,13,71);
        embark();
        landAt(160,20);
        pick(156,19,21);
        pick(156,18,21);
        gather(80,1);

        embark();
        int cotton=13*WIDTH+144;
        int[] cottonRoute=pathsTo(cotton,true);
        land(tile->cottonRoute[tile]>=0,"near the cotton");
        followAndClear(cotton,cottonRoute);
        pick(144,13,98);
        gather(98,4);

        embark();
        landAt(48,10);
        pick(34,68,93);
        gather(23,1);
        embark();
        landFor(game.findObject(97));
        gather(97,1);
        for(int[] source:new int[][]{{106,10,70},{58,15,70},{17,6,65},{10,8,65},{33,10,65}}){
            int target=source[1]*WIDTH+source[0];
            // Clearing his way past a prowling animal he may have picked it up already.
            if(game.objectAt(target)==source[2]){
                embark();
                int[] path=pathsTo(target,true);
                landNear(target,path,6,"the coastal shell at ("+source[0]+", "+source[1]+")");
                followAndClear(target,path);
                pick(source[0],source[1],source[2]);
            }
            if(source[0]==17)visitPickup(22,12,66);
            eatIfNeeded(game);
        }

        embark();
        landNear(firstCamp,pathsTo(firstCamp,true),20,"the beach camp");
        walkTo(firstCamp);
        check(game.placeTent(()->{}),"Pitch the tent back at the beach camp");
        int tent=game.selected;
        visitPickup(14,139,65);
        for(int[] source:new int[][]{{47,154},{64,156},{63,157}})visitPickup(source[0],source[1],93);
        gatherRenewable(11,18);
        gatherRenewable(6,28);
        gatherRenewable(8,14);
        gatherRenewable(13,12);
        gatherRenewable(39,8);
        gatherRenewable(CLOTH,4);

        walkTo(tent);
        make(game,36,14);
        make(game,37,4);
        make(game,91,14);
        make(game,116,2);
        make(game,CABIN,1);
        int cabin=game.findObject(CABIN);
        walkTo(cabin);
        make(game,117,1);
        make(game,118,1);
        make(game,54,1);
        stock(12);

        embark();
        landAt(159,26);
        pick(156,30,66);
        int wreck=game.findObject(18);
        walkTo(wreck);
        make(game,SHIP,1);
        check(game.objectAt(wreck)==SHIP&&!game.isDead()&&game.voyageCompleted(),
            "The expedition completes by building the pirate ship with collected and crafted supplies");
        checkpoint();
        check(game.objectAt(wreck)==SHIP&&game.voyageCompleted()&&!game.afloat()
            &&game.inventory[78]==1&&game.inventory[77]==1,
            "The completed expedition, player and original tools survive reloading");
    }

    private void visitPickup(int col,int row,int item)throws Exception {
        int target=row*WIDTH+col;
        if(!game.navigate(col,row)){
            embark();
            int[] path=pathsTo(target,true);
            land(tile->path[tile]>=0,"near "+game.data.items[item].name+" at ("+col+", "+row+")");
            followAndClear(target,path);
        }
        pick(col,row,item);
        eatIfNeeded(game);
    }

    private void gatherRenewable(int item,int amount){
        int emptyDays=0;
        while(game.inventory[item]<amount){
            int tile=reachable(item);
            if(tile>=0){
                if(provisions()<4){
                    stock(14);
                    tile=reachable(item);
                    check(tile>=0,"Return to supplies after collecting food");
                }
                pick(tile%WIDTH,tile/WIDTH,item);
                eatIfNeeded(game);
            }else{
                if(++emptyDays>20)throw new AssertionError("Could not renew "+game.data.items[item].name);
                int day=game.day;
                int tent=game.findObject(TENT);
                walkTo(tent);
                do {
                    stock(6);
                    walkTo(tent);
                    game.selected=tent;
                    require(game.interact().startsWith("Kialudtad magad"),"Wait in the tent for dawn supplies");
                }while(game.day==day||game.hour<4);
            }
        }
    }

    private int provisions(){
        int amount=0;
        for(int item:PROVISIONS)amount+=game.inventory[item];
        return amount;
    }

    private void stock(int amount){
        while(provisions()<amount){
            int tile=-1,item=-1;
            for(int food:PROVISIONS){
                int candidate=reachable(food);
                if(candidate>=0){
                    tile=candidate;item=food;
                    break;
                }
            }
            if(tile<0)break;
            pick(tile%WIDTH,tile/WIDTH,item);
            eatIfNeeded(game);
        }
    }

    static void eatIfNeeded(GameEngine game){
        while(game.water<75||game.food<45||game.health<82){
            int selected=-1;
            double best=0;
            for(int item:PROVISIONS){
                if(game.inventory[item]==0||!game.consumptionRequirement(item).isEmpty())continue;
                int[] attributes=game.data.items[item].attributes;
                double benefit=Math.max(0,attributes[3])*(100-game.food)
                    +Math.max(0,attributes[4])*(100-game.water)+Math.max(0,attributes[6])*(100-game.health);
                if(benefit>best){best=benefit;selected=item;}
            }
            if(selected<0)break;
            require(game.eat(selected).startsWith("Elfogyasztottad"),"Eat gathered food during the expedition");
        }
    }

    private void gather(int item,int amount){
        while(game.inventory[item]<amount){
            int tile=reachable(item);
            check(tile>=0,"Reach "+game.data.items[item].name+" from this landing");
            pick(tile%WIDTH,tile/WIDTH,item);
            eatIfNeeded(game);
        }
    }

    /** As many short rests as give back sixty health. The route was played with his strength left as it was. */
    static void shortRests(GameEngine game,int camp)throws IOException{
        float strength=game.energy;
        for(int i=0;i<6;i++)check(game.shortRest(camp,()->{}),"Sit down at the camp");
        game.energy=strength;
    }

    private void recoverWhileTravelling(){
        eatIfNeeded(game);
        if(game.health>=65||game.inventory[TENT]==0||game.afloat()||game.isDead())return;
        try{
            if(!game.placeTent(()->{}))return;
            int camp=game.selected;
            shortRests(game,camp);
            check(game.packTent(camp,()->{}),"Recover at a travel camp");
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }

    private void walkTo(int tile){
        boolean[] danger=wildlifeDanger();
        for(int attempt=0;attempt<3;attempt++){
            if(!game.navigate(tile%WIDTH,tile/WIDTH)||game.route.stream().anyMatch(step->!Gaps.knot(step)&&danger[step]))break;
            for(int frame=0;!game.route.isEmpty()&&frame<20000;frame++){
                float previousHealth=game.health;
                game.update(.1f,0,0);
                if(game.health<previousHealth||frame%100==0)recoverWhileTravelling();
            }
            if(game.near(tile,1.8f)&&!game.isDead())return;
        }
        game.stop();
        int start=(int)game.y*WIDTH+(int)game.x;
        if(!game.isDead()){
            int[] path=pathsTo(tile,false);
            if(path[start]<0)path=pathsTo(tile,true);
            if(path[start]>=0){
                followAndClear(tile,path);
                if(game.near(tile,1.8f))return;
            }
        }
        throw new AssertionError("Cannot walk to ("+tile%WIDTH+", "+tile/WIDTH+") from "
            +game.x+", "+game.y+" at day "+game.day+" "+game.hour
            +" with health "+game.health+", water "+game.water+", food "+game.food);
    }

    private int reachable(int item){
        ArrayList<Integer> candidates=new ArrayList<>();
        for(int tile=0;tile<game.objects.length;tile++)if(game.objectAt(tile)==item)candidates.add(tile);
        candidates.sort(Comparator.comparingDouble(tile->Math.hypot(tile%WIDTH+.5-game.x,tile/WIDTH+.5-game.y)));
        for(int tile:candidates)if(game.navigate(tile%WIDTH,tile/WIDTH))return tile;
        return -1;
    }

    private void pick(int col,int row,int item){
        int tile=row*WIDTH+col;
        require(game.objectAt(tile)==item,"Find "+game.data.items[item].name+" at its world tile");
        walkTo(tile);
        int before=game.inventory[item];
        game.selected=tile;
        String result=game.interact();
        require(game.inventory[item]==before+1,"Collect "+game.data.items[item].name+": "+result);
    }

    private void embark()throws Exception {
        int raft=game.findObject(RAFT);
        walkTo(raft);
        String result=game.useRaft(raft,()->game.save(save.toFile()));
        check(game.afloat(),"Board the repaired raft: "+result);
    }

    private void landAt(int col,int row)throws Exception {
        land(tile->tile==row*WIDTH+col, "("+col+", "+row+")");
    }

    private void landFor(int target)throws Exception {
        int[] previous=pathsTo(target,false);
        land(tile->previous[tile]>=0,"near "+game.data.items[game.objectAt(target)].name);
    }

    private void landNear(int target,int[] path,int range,String label)throws Exception {
        int col=target%WIDTH,row=target/WIDTH;
        land(tile->path[tile]>=0&&Math.abs(tile%WIDTH-col)+Math.abs(tile/WIDTH-row)<=range,"near "+label);
    }

    private int[] pathsTo(int target,boolean allowClearing){
        GameEngine terrain=game;
        if(allowClearing){
            // Only the route planner sees removed obstacles. The live game still requires every pickup.
            terrain=new GameEngine(game.data);
            System.arraycopy(game.objects,0,terrain.objects,0,game.objects.length);
            for(int tile=0;tile<terrain.objects.length;tile++){
                int item=terrain.objectAt(tile);
                if(tile==target||item<0)continue;
                int[] attributes=game.data.items[item].attributes;
                int tool=attributes[0];
                if(attributes[2]<=0&&tool>=0&&(tool==0||game.inventory[tool]>0))terrain.objects[tile]=0;
            }
        }
        int[] previous=new int[game.objects.length];
        int[] cost=new int[game.objects.length];
        Arrays.fill(previous,-1);
        Arrays.fill(cost,Integer.MAX_VALUE);
        boolean[] danger=wildlifeDanger();
        record Step(int tile,int cost) {}
        PriorityQueue<Step> search=new PriorityQueue<>(Comparator.comparingInt(Step::cost));
        for(int next:neighbors(target))if(terrain.passable(next%WIDTH,next/WIDTH)){
            previous[next]=next;
            cost[next]=danger[next]?20:0;
            search.add(new Step(next,cost[next]));
        }
        while(!search.isEmpty()){
            Step step=search.remove();
            if(step.cost()!=cost[step.tile()])continue;
            for(int next:neighbors(step.tile())){
                int nextCost=step.cost()+1+(danger[next]?20:0);
                if(nextCost>=cost[next]||!terrain.passable(next%WIDTH,next/WIDTH))continue;
                previous[next]=step.tile();
                cost[next]=nextCost;
                search.add(new Step(next,nextCost));
            }
        }
        return previous;
    }

    private boolean[] wildlifeDanger(){
        // The expedition can give visible predators a wide berth by choosing walking waypoints.
        boolean[] danger=new boolean[game.objects.length];
        for(int tile=0;tile<danger.length;tile++){
            int item=game.objectAt(tile);
            if(item!=42&&item!=43&&item!=48&&item!=49)continue;
            int col=tile%WIDTH,row=tile/WIDTH;
            for(int yy=Math.max(0,row-3);yy<=Math.min(WIDTH-1,row+3);yy++){
                for(int xx=Math.max(0,col-3);xx<=Math.min(WIDTH-1,col+3);xx++)danger[yy*WIDTH+xx]=true;
            }
        }
        return danger;
    }

    private void followAndClear(int target,int[] towardTarget){
        int position=(int)game.y*WIDTH+(int)game.x;
        check(towardTarget[position]>=0,"Find an interaction path");
        int reroutes=0,detours=0;
        while(towardTarget[position]!=position){
            int tile=towardTarget[position];
            // The predators roam: what was a safe way when he set out may have one beside it now.
            if(wildlifeDanger()[tile]){
                int[] around=pathsTo(target,true);
                if(around[position]>=0&&!wildlifeDanger()[around[position]]&&++detours<=40){towardTarget=around;tile=around[position];}
            }
            int item=game.objectAt(tile);
            // Beside what he came for is near enough: it is not to be walked into.
            if(tile==target&&!game.passable(tile%WIDTH,tile/WIDTH)&&game.near(target,1.8f))break;
            if(item>=0&&!game.passable(tile%WIDTH,tile/WIDTH)){
                if(game.data.items[item].attributes[2]==81){
                    towardTarget=pathsTo(target,true);
                    require(towardTarget[position]>=0&&++reroutes<=20,"Reroute around roaming wildlife");
                    continue;
                }
                pick(tile%WIDTH,tile/WIDTH,item);
            }
            if(!moveToTile(tile))continue;
            eatIfNeeded(game);
            require(!game.isDead()&&(int)game.x==tile%WIDTH&&(int)game.y==tile/WIDTH,
                "Cannot cross tile "+tile+" with "+game.health+" life. "+game.notice);
            position=tile;
        }
    }

    private void land(IntPredicate destination,String label)throws Exception {
        int[] previous=new int[game.objects.length];
        Arrays.fill(previous,-1);
        int start=(int)game.y*WIDTH+(int)game.x;
        previous[start]=start;
        ArrayDeque<Integer> search=new ArrayDeque<>();
        search.add(start);
        int sea=-1,shore=-1;
        sailing:while(!search.isEmpty()){
            int tile=search.remove();
            for(int next:neighbors(tile)){
                if(!water(next)&&game.passable(next%WIDTH,next/WIDTH)&&destination.test(next)){
                    sea=tile;shore=next;break sailing;
                }
                if(previous[next]<0&&water(next)&&game.objectAt(next)<0){
                    previous[next]=tile;
                    search.add(next);
                }
            }
        }
        check(shore>=0,"Find a connected water route to landing "+label);
        ArrayDeque<Integer> voyage=new ArrayDeque<>();
        for(int tile=sea;tile!=start;tile=previous[tile])voyage.addFirst(tile);
        for(int tile:voyage){
            moveToTile(tile);
            eatIfNeeded(game);
        }
        game.update(.025f,shore%WIDTH-sea%WIDTH,shore/WIDTH-sea/WIDTH);
        check(game.landingTile()==shore,"The raft is next to the correct landing "+label);
        game.useRaft(-1,()->game.save(save.toFile()));
        check(!game.afloat(),"Disembark "+label);
    }

    /** False if something has grown in the way since the route was made. */
    private boolean moveToTile(int tile){
        for(int frame=0;frame<16;frame++){
            float dx=tile%WIDTH+.5f-game.x,dy=tile/WIDTH+.5f-game.y;
            float distance=(float)Math.hypot(dx,dy);
            if(distance<.015f)return true;
            // An animal may step in his way after the route was made: let it move on.
            for(int wait=0;wait<200&&!game.afloat()&&!game.isDead()&&!game.passable(tile%WIDTH,tile/WIDTH);wait++)game.update(.05f,0,0);
            // On foot he walks, as one does with a long way to go: a run would leave him without energy.
            float speed=game.afloat()?2.8f:game.energy>0?SurvivalRules.WALK_SPEED:SurvivalRules.TIRED_SPEED;
            float stick=game.afloat()?1:.9f,previousHealth=game.health;
            game.update(Math.min(.1f,distance/speed),dx/distance*stick,dy/distance*stick);
            if(game.health<previousHealth)recoverWhileTravelling();
        }
        // On a long way the morning can come, and with it the grass grows again.
        if(!game.passable(tile%WIDTH,tile/WIDTH)&&game.objectAt(tile)>=0)return false;
        throw new AssertionError("Stopped before tile "+tile+" with "+game.health+" life. "+game.notice);
    }

    private boolean water(int tile){
        return switch(game.mapTile(GameData.TERRAIN,tile%WIDTH,tile/WIDTH)){
            case 5,6,12,13,14 -> true;
            default -> false;
        };
    }

    private int[] neighbors(int tile){
        int col=tile%WIDTH,row=tile/WIDTH,size=game.mapSize();
        return Arrays.stream(new int[]{col>0?tile-1:-1,col+1<size?tile+1:-1,
            row>0?tile-WIDTH:-1,row+1<size?tile+WIDTH:-1}).filter(next->next>=0).toArray();
    }

    private static void require(boolean valid,String message){
        if(!valid)throw new AssertionError(message);
    }

    private void checkpoint()throws IOException {
        game.save(save.toFile());
        GameEngine resumed=new GameEngine(game.data);
        resumed.load(save.toFile());
        game=resumed;
    }
}
