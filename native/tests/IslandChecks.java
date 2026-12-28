package hu.crusoe.standalone;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import static hu.crusoe.standalone.IslandQuests.*;

public final class IslandChecks {
    static GameData data;
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void fail()throws IOException{throw new IOException("disk");}
    static void move(GameEngine e,int tile){
        float x=e.x,y=e.y;
        e.x=tile%180+.5f;e.y=tile/180+.5f;
        e.islands.walked(x,y);
    }
    static int at(int x,int y){return 180*y+x;}

    // Flood-fill actual walkable terrain in each direction without removing any objects.
    static int reach(GameEngine e,int start,int target,double radius){
        boolean[] seen=new boolean[180*180];
        ArrayDeque<Integer> queue=new ArrayDeque<>();
        check(e.passable(start%180,start/180),"blocked start "+start);
        queue.add(start);seen[start]=true;
        while(!queue.isEmpty()){
            int pos=queue.remove();
            if(Math.hypot(pos%180-target%180,pos/180-target/180)<=radius)return pos;
            for(int d:new int[]{1,-1,180,-180}){
                int n=pos+d;
                if(n>=0&&n<seen.length&&!seen[n]&&e.passable(n%180,n/180)){
                    seen[n]=true;queue.add(n);
                }
            }
        }
        throw new AssertionError(e.area+" unreachable "+target%180+","+target/180+" at "+e.hour);
    }
    static void roundTrip(GameEngine e,int start,int target,double radius){
        int end=reach(e,start,target,radius);
        check(reach(e,end,start,0)==start,"return");
    }
    static void routes(){
        GameEngine e=new GameEngine(data);
        e.area=GameEngine.Area.COVE;
        for(int h:new int[]{9,15}){
            e.hour=h;
            for(int tile:new int[]{at(13,13),at(16,13),at(13,10)})
                roundTrip(e,at(12,8),tile,0);
            for(int tile:new int[]{at(12,4),at(14,5)})roundTrip(e,at(12,8),tile,1.8);
            if(e.coveLowTide())for(int x=14;x<=15;x++)roundTrip(e,at(13,13),at(x,13),0);
        }
        e.area=GameEngine.Area.REEF;
        for(boolean open:new boolean[]{false,true}){
            e.setReefShortcutOpen(open);
            for(int tile:new int[]{QuietReef.SHORTCUT_NORTH_TILE,QuietReef.SHORTCUT_SOUTH_TILE})
                roundTrip(e,QuietReef.HARBOR_TILE,tile,1.1);
        }
        e.area=GameEngine.Area.FOG;
        for(int tile:new int[]{FogIsland.CAMP_TILE,FogIsland.SPRING_TILE,FogIsland.CAVE_TILE,
                FogIsland.LIGHTHOUSE_TILE,FogIsland.WRECK_TILE})
            roundTrip(e,FogIsland.HARBOR_TILE,tile,1.8);
    }
    static GameEngine reload(GameEngine e)throws IOException{
        GameEngine copy=new GameEngine(data);
        copy.load(e.encodeSave());
        check(Arrays.equals(e.islands.state,copy.islands.state),"saved steps");
        return copy;
    }
    static void quests()throws Exception{
        GameEngine e=new GameEngine(data);
        byte[] old=e.encodeSave();
        int[] f=e.expansion.home;
        f[Friday.STEP]=Friday.MET;f[Friday.CAMP]=at(36,158)+1;f[Friday.SHORE]=at(23,163)+1;
        move(e,at(37,158));
        IslandQuests q=e.islands;
        check(!q.unlocked(FRUIT),"hut required");
        q.interact(TIDES,()->{});q.interact(STORM,()->{});
        q.collected(0);
        check(q.state[STORM]==1,"old bundle ignored");
        q.washedUp();q.collected(2);
        e.area=GameEngine.Area.COVE;e.visitedCove=true;e.hour=9;
        for(int x=13;x<=16;x++)move(e,at(x,13));
        check(q.state[TIDES]==4,"east bank");
        e.hour=15;move(e,at(16,12));move(e,at(13,10));move(e,at(12,5));
        e.hour=9;move(e,at(14,6));
        check(q.state[TIDES]==READY&&q.state[STORM]==READY,"both cove goals");
        e.area=GameEngine.Area.ISLAND;move(e,at(37,158));
        int before=e.inventory[0];
        try{q.interact(TIDES,IslandChecks::fail);throw new AssertionError();}catch(IOException expected){}
        check(q.state[TIDES]==READY&&e.inventory[0]==before,"claim rollback");
        q.interact(TIDES,()->{});q.interact(TIDES,()->{});
        check(e.inventory[0]==before+1,"one reward");
        move(e,at(7,147));reload(e);
        e.load(old);check(!q.touched(),"legacy reset");
        // Exercise the island legs independently of the missing inter-island return route.
        e.enterReef();e.hour=22;
        q.state[FISH]=q.state[ROPE]=q.state[FOG]=q.state[FRUIT]=1;
        move(e,QuietReef.HARBOR_TILE);
        q.event(QuestManager.EV_MINIGAME,HarvestGame.ROD);
        q.event(QuestManager.EV_CRAFT,91);e.inventory[91]=1;
        move(e,QuietReef.SHORTCUT_SOUTH_TILE);move(e,QuietReef.SHORTCUT_NORTH_TILE);
        check(q.state[FISH]==READY&&q.state[ROPE]==READY,"reef goals");
        e.area=GameEngine.Area.FOG;
        move(e,FogIsland.CAMP_TILE);move(e,FogIsland.SPRING_TILE);q.departed();
        check(q.state[FOG]==1,"early departure");
        e.hour=12;e.expansion.weatherOverride=WeatherSystem.FOG;
        move(e,FogIsland.CAMP_TILE);e.expansion.weatherOverride=WeatherSystem.SUNNY;
        move(e,FogIsland.SPRING_TILE);move(e,FogIsland.HARBOR_TILE);
        q.fruitGift();move(e,FogIsland.WRECK_TILE);q.event(QuestManager.EV_EAT,24);
        move(e,FogIsland.LIGHTHOUSE_TILE);q.event(QuestManager.EV_EAT,24);
        check(q.state[FOG]==READY&&q.state[FRUIT]==READY,"fog goals");
        move(e,FogIsland.HARBOR_TILE);reload(e);
    }
    static void gathering()throws Exception{
        for(IslandGathering site:IslandGathering.values()){
            GameEngine e=new GameEngine(data);
            e.area=site.area;e.visitedCove=true;e.hour=9;
            int start=switch(site){
                case WOOD->at(12,8);
                case SHELL->QuietReef.HARBOR_TILE;
                case LEAVES->FogIsland.HARBOR_TILE;
            };
            int spot=reach(e,start,site.tile,1.1);
            roundTrip(e,start,spot,0);
            move(e,spot);
            check(site.ready(e),"first collection "+site);
            e.visit=true;check(!site.ready(e),"visit cannot collect");e.visit=false;
            if(site!=IslandGathering.LEAVES){
                e.hour=site==IslandGathering.WOOD?15:23;
                check(!site.ready(e),"time restriction");e.hour=9;
            }
            e.inventory[site.item]=GameEngine.MAX_ITEM_AMOUNT-1;
            site.gather(e,()->{});
            check(site.ready(e)&&e.inventory[site.item]==GameEngine.MAX_ITEM_AMOUNT-1,"no partial pickup");
            e.inventory[site.item]=0;
            try{site.gather(e,IslandChecks::fail);throw new AssertionError();}catch(IOException expected){}
            check(site.ready(e)&&e.inventory[site.item]==0,"gather rollback");
            byte[] original=e.currentObjects().clone();
            site.gather(e,()->{});site.gather(e,()->{});
            check(Arrays.equals(original,e.currentObjects()),"placed objects unchanged");
            e=reload(e);
            int count=site==IslandGathering.WOOD?3:2;
            check(!site.ready(e)&&e.inventory[site.item]==count,"one batch");
            e.day++;
            check(site.ready(e)==(site==IslandGathering.WOOD),"next day");
            e.day+=5;site.gather(e,()->{});
            check(e.inventory[site.item]==count*2,"no stockpiling");
        }
    }
    public static void main(String[] args)throws Exception{
        data=new GameData(Files.newInputStream(Path.of(args[0])));
        routes();quests();gathering();
        System.out.println("Island checks passed");
    }
}
