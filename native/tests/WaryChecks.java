package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** The animals notice him, bolt and calm down (Wary.java), and every hunt that worked still does. */
public final class WaryChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static GameData data;
    private static final int GOAT=4;

    private static void fit(GameEngine game){game.health=game.food=game.water=game.energy=100;game.hour=12;}
    private static int count(GameEngine game,int item){int n=0;for(int i=0;i<32400;i++)if(game.objectAt(i)==item)n++;return n;}

    /** One animal alone with him, so that the runs can be compared. `asleep`: as it was before Wary. */
    private static final class Hunt {
        final GameEngine game;
        final int item;
        int tile;
        final boolean asleep;
        float seconds,noticed=-1,bolted=-1;
        Hunt(GameEngine game,int tile,boolean asleep){
            this.game=game;this.tile=tile;this.asleep=asleep;item=game.objectAt(tile);
        }
        void frame(float dx,float dy){
            fit(game);
            if(asleep)game.wary.reset();
            boolean ran=game.wary.bolts(tile);
            float x=game.visibleX(tile),y=game.visibleY(tile);
            game.update(1/30f,dx,dy);
            seconds+=1/30f;
            if(game.objectAt(tile)!=item){
                int next=-1;
                double near=2.3;
                for(int i=0;i<32400;i++)if(game.objectAt(i)==item&&Math.hypot(game.visibleX(i)-x,game.visibleY(i)-y)<near){near=Math.hypot(game.visibleX(i)-x,game.visibleY(i)-y);next=i;}
                check(next>=0,"the animal is still there");
                check(near<.35,"it does not jump: "+near);
                tile=next;
            }
            float far=(float)game.combat.distance(tile);
            if(noticed<0&&game.wary.alert(tile)>Wary.LOOKS)noticed=far;
            if(bolted<0&&!ran&&game.wary.bolts(tile))bolted=far;
        }
        /** Towards it with the stick, as fast as asked; true when it is in reach. */
        boolean approach(float speed,float reach,float limit){
            float stick=speed>=2.8f?1:.12f+.88f*speed/2.8f;
            ArrayDeque<Integer> way=new ArrayDeque<>();
            int meant=-1;
            for(int i=0;seconds<limit;i++){
                if(game.combat.distance(tile)<=reach)return true;
                // A new way when the animal has gone on, but not in the middle of a gap: that would lead him back to its beginning.
                if(way.isEmpty()||!Gaps.knot(way.peek())&&(meant!=tile||i%60==0)){
                    way.clear();meant=tile;
                    // Another animal can stand in the only way for a moment.
                    if(!Gaps.route(game,game.arrivals(tile,false),way)){frame(0,0);continue;}
                }
                while(!way.isEmpty()&&Math.hypot(Gaps.x(way.peek())-game.x,Gaps.y(way.peek())-game.y)<.12)way.remove();
                float dx=0,dy=0;
                if(!way.isEmpty()){dx=Gaps.x(way.peek())-game.x;dy=Gaps.y(way.peek())-game.y;}
                else{dx=game.visibleX(tile)-game.x;dy=game.visibleY(tile)-game.y;}
                float length=(float)Math.hypot(dx,dy);
                frame(dx/length*stick,dy/length*stick);
            }
            return false;
        }
    }
    /** A free place the way to which is about so many steps long. */
    private static boolean place(GameEngine game,int tile,int steps){
        ArrayDeque<Integer> queue=new ArrayDeque<>();
        Map<Integer,Integer> far=new HashMap<>();
        for(int end:game.arrivals(tile,false))if(end>=0){queue.add(end);far.put(end,1);}
        int[] next=new int[12];
        int best=-1;
        while(!queue.isEmpty()){
            int at=queue.remove(),k=far.get(at);
            if(k==steps&&!Gaps.knot(at)&&!game.waterTile(at%180,at/180)&&(best<0||Math.hypot(at%180-tile%180,at/180-tile/180)>Math.hypot(best%180-tile%180,best/180-tile/180)))best=at;
            if(k<steps)for(int n=0,all=Gaps.beside(game,at,next);n<all;n++)if(far.putIfAbsent(next[n],k+1)==null)queue.add(next[n]);
        }
        if(best<0||Math.hypot(best%180-tile%180,best/180-tile/180)<steps*.7)return false;
        game.x=best%180+.5f;game.y=best/180+.5f;
        return true;
    }
    private static float mean(List<Float> list){float sum=0;for(float v:list)sum+=v;return list.isEmpty()?-1:sum/list.size();}
    private static float middle(List<Float> list){Collections.sort(list);return list.isEmpty()?-1:list.get(list.size()/2);}

    private static List<Integer> prey(){
        GameEngine game=new GameEngine(data);
        List<Integer> all=new ArrayList<>();
        for(int i=0;i<32400;i++)if(game.huntable(i)&&GameEngine.animalThreat(game.objectAt(i))==null){
            GameEngine probe=game;
            if(place(probe,i,8))all.add(i);
        }
        return all;
    }

    public static void main(String[] args)throws Exception{
        try(var in=Files.newInputStream(Path.of(args[0]))){data=new GameData(in);}
        List<Integer> prey=prey();
        check(prey.size()>60,"enough animals can be walked up to: "+prey.size());

        // How he comes decides from how far he is seen, and how near he gets.
        float[] looks=new float[3],closest=new float[3];
        int[] fled=new int[3];
        float[] speeds={.7f,1.4f,2.8f};
        for(int s=0;s<3;s++)for(boolean asleep:new boolean[]{true,false}){
            List<Float> noticed=new ArrayList<>(),bolted=new ArrayList<>(),times=new ArrayList<>();
            int reached=0;
            for(int tile:prey){
                GameEngine game=new GameEngine(data);
                place(game,tile,8);
                Hunt hunt=new Hunt(game,tile,asleep);
                if(hunt.approach(speeds[s],1.8f,60)){reached++;times.add(hunt.seconds);}
                if(hunt.noticed>=0)noticed.add(hunt.noticed);
                if(hunt.bolted>=0)bolted.add(hunt.bolted);
            }
            System.out.printf("%s at %.1f tiles/s: %d of %d reached, %.1f s (middle), seen from %.1f, %d ran at %.1f tiles%n",
                asleep?"before":"now   ",speeds[s],reached,prey.size(),middle(times),mean(noticed),bolted.size(),mean(bolted));
            if(!asleep){looks[s]=mean(noticed);fled[s]=bolted.size();check(reached>=prey.size()*.97,"still within reach at "+speeds[s]+": "+reached);}
        }
        check(looks[0]<looks[1]&&looks[1]<looks[2],"the faster, the sooner seen");
        check(fled[0]<prey.size()*.1&&fled[2]>prey.size()*.6,"slowly he gets near, running they flee: "+fled[0]+", "+fled[2]);

        // A chosen animal waits for him: tapping it works as it always did.
        int tapped=0;
        for(int tile:prey){
            GameEngine game=new GameEngine(data);
            place(game,tile,8);
            game.selected=tile;
            if(!game.navigate(tile%180,tile/180))continue;
            Hunt hunt=new Hunt(game,tile,false);
            while(!game.route.isEmpty()&&hunt.seconds<30)hunt.frame(0,0);
            check(hunt.tile==tile&&game.withinReach(tile),"the chosen animal waits at "+tile);
            tapped++;
        }

        // The bow: the same shots from the same places.
        for(int steps:new int[]{4,6}){
            int[] hits=new int[2],shots=new int[2];
            float[] spent=new float[2];
            for(int tile:prey)for(int mode=0;mode<2;mode++){
                GameEngine game=new GameEngine(data);
                if(!place(game,tile,steps)||!game.combat.inSight(tile))continue;
                game.inventory[HarvestGame.BOW]=1;game.inventory[Combat.ARROWS]=3;
                Random random=new Random(tile);
                Hunt hunt=new Hunt(game,tile,mode==0);
                int before=count(game,hunt.item);
                for(int i=0;i<60;i++)hunt.frame(0,0);
                while(hunt.seconds<40&&game.combat.downed<0){
                    if(!game.combat.drawing&&!game.combat.draw(hunt.tile)){hunt.frame(0,0);continue;}
                    if(game.combat.drawn>=1.05f){game.combat.release(random.nextFloat()*6.283f,random.nextFloat());shots[mode]++;}
                    hunt.frame(0,0);
                }
                if(game.combat.downed>=0){hits[mode]++;spent[mode]+=hunt.seconds;}
                check(count(game,hunt.item)==before,"no animal gets lost");
            }
            System.out.printf("Bow from %d tiles: before %d brought down with %d arrows, %.1f s each; now %d with %d, %.1f s%n",
                steps,hits[0],shots[0],spent[0]/hits[0],hits[1],shots[1],spent[1]/hits[1]);
            check(hits[1]>=hits[0]*.95&&shots[1]<=shots[0]*1.2+2,"the bow brings as much as before");
        }

        // It bolts away from him, not far from where it lives, and comes home when he is gone.
        int homes=0,turned=0,cornered=0;
        for(int tile:prey){
            GameEngine game=new GameEngine(data);
            if(!place(game,tile,3))continue;
            Hunt hunt=new Hunt(game,tile,false);
            int before=count(game,hunt.item),from=hunt.tile;
            float far=(float)game.combat.distance(tile);
            game.wary.startle(tile);
            check(game.wary.bolts(tile),"it runs");
            Set<Integer> ways=new HashSet<>();
            for(int i=0;i<90;i++){
                int at=hunt.tile;
                hunt.frame(0,0);
                if(hunt.tile!=at)ways.add(hunt.tile-at);
                check(game.passable(hunt.tile%180,hunt.tile/180)&&!game.waterTile(hunt.tile%180,hunt.tile/180)||hunt.tile==from,"on free ground");
            }
            if(ways.size()>1)turned++;
            if(hunt.tile==from)cornered++;
            check(Math.abs(hunt.tile%180-tile%180)+Math.abs(hunt.tile/180-tile/180)<=2*Wary.FAR,"near its home");
            check(!game.wary.bolts(hunt.tile),"out of breath");
            // In the save it stands where it is; loaded again, everything goes on.
            if(homes<5){
                Path file=Files.createTempFile("wary",".sav");
                game.save(file.toFile());
                GameEngine loaded=new GameEngine(data);
                loaded.load(file.toFile());
                Files.delete(file);
                check(loaded.objectAt(hunt.tile)==hunt.item&&count(loaded,hunt.item)==before,"saved where it stands");
                hunt=new Hunt(loaded,hunt.tile,false);
                game=loaded;
            }
            // He goes off, but stays within the part of the island where animals move.
            if(!place(game,tile,7))continue;
            for(int i=0;i<30*45;i++)hunt.frame(0,0);
            check(game.wary.alert(hunt.tile)<.05f,"calm again");
            check(count(game,hunt.item)==before,"none lost, none more");
            if(game.wildlifeHome(hunt.tile%180,hunt.tile/180,hunt.item,2)>=0)homes++;else check(game.wildlifeHome(hunt.tile%180,hunt.tile/180,hunt.item,Wary.FAR+1)>=0,"on its way home");
        }
        System.out.printf("Bolting: %d turned on the way, %d had nowhere to go, %d back home within 45 s%n",turned,cornered,homes);
        check(homes>=30&&turned>=30,"they flee with a zigzag and come home");

        // What it costs: the busiest place, all of them looking at him.
        GameEngine game=new GameEngine(data);
        int crowd=0,best=0;
        for(int i=0;i<32400;i++){
            if(!game.passable(i%180,i/180))continue;
            int n=0;
            for(int y=-7;y<=7;y++)for(int x=-7;x<=7;x++){int at=i+y*180+x;if(at>=0&&at<32400&&game.huntable(at))n++;}
            if(n>best){best=n;crowd=i;}
        }
        game.x=crowd%180+.5f;game.y=crowd/180+.5f;
        for(int i=0;i<4000;i++)game.wary.update(1/60f);
        long start=System.nanoTime();
        for(int i=0;i<60000;i++)game.wary.update(1/60f);
        System.out.printf("Cost with %d animals around: %.2f us a frame%n",best,(System.nanoTime()-start)/6e7);
        System.out.println("Wary checks passed: "+checks+", "+tapped+" animals tapped");
    }
}
