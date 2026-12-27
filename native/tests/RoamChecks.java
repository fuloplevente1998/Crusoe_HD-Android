package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** The ordinary walk of the animals (Roam.java): each in its own time, none lost, none far from home. */
public final class RoamChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static final int WIDE=180,GOAT=4;

    private static final class Track {
        int tile,item,steps,alone,longest,run;
        double setOut=-1;
        final List<Double> pauses=new ArrayList<>(),times=new ArrayList<>();
        double from=-1,rests;
    }
    private static void fit(GameEngine game){game.health=game.food=game.water=game.energy=100;game.hour=12;}
    private static int[] counts(GameEngine game){int[] n=new int[256];for(int i=0;i<WIDE*WIDE;i++)if(game.objectAt(i)>=0)n[game.objectAt(i)]++;return n;}

    public static void main(String[] args)throws Exception{
        GameData data;
        try(var in=Files.newInputStream(Path.of(args[0]))){data=new GameData(in);}
        // The places with the most animals in the picture, apart from each other.
        GameEngine plain=new GameEngine(data);
        List<int[]> crowds=new ArrayList<>();
        for(int i=0;i<WIDE*WIDE;i++){
            int x=i%WIDE,y=i/WIDE,n=0;
            if(!plain.passable(x,y)||plain.waterTile(x,y))continue;
            boolean safe=true;
            for(int dy=-8;dy<=8;dy++)for(int dx=-8;dx<=8;dx++){
                int tile=i+dy*WIDE+dx;
                if(tile<0||tile>=WIDE*WIDE||x+dx<0||x+dx>=WIDE||!plain.huntable(tile))continue;
                n++;
                if(Math.abs(dx)<=4&&Math.abs(dy)<=4)safe=false;
            }
            if(safe&&n>4)crowds.add(new int[]{i,n});
        }
        crowds.sort((a,b)->b[1]-a[1]);
        List<Integer> places=new ArrayList<>();
        for(int[] c:crowds)if(places.size()<12&&places.stream().noneMatch(p->Math.abs(p%WIDE-c[0]%WIDE)+Math.abs(p/WIDE-c[0]/WIDE)<17))places.add(c[0]);
        check(places.size()>=6,"places to look at: "+places.size());

        double seconds=0;
        int aslant=0,steps=0,strolls=0,together=0,longer=0,animals=0;
        Map<Integer,Integer> lengths=new TreeMap<>();
        List<Double> rests=new ArrayList<>(),times=new ArrayList<>();
        for(int place:places){
            GameEngine game=new GameEngine(data);
            game.x=place%WIDE+.5f;game.y=place/WIDE+.5f;
            int[] before=counts(game);
            Map<Integer,Integer> homes=new HashMap<>();
            Map<Integer,Track> tracks=new HashMap<>();
            for(int dy=-6;dy<=6;dy++)for(int dx=-6;dx<=6;dx++){
                int tile=place+dy*WIDE+dx;
                if(tile<0||tile>=WIDE*WIDE||!game.huntable(tile))continue;
                Track t=new Track();t.tile=tile;t.item=game.objectAt(tile);
                tracks.put(tile,t);homes.put(tile,game.wildlifeHome(tile%WIDE,tile/WIDE,t.item,Roam.RANGE));
            }
            animals+=tracks.size();
            List<Double> starts=new ArrayList<>();
            for(int f=0;f<60*90;f++){
                fit(game);
                Map<Integer,float[]> was=new HashMap<>();
                for(int tile:tracks.keySet())was.put(tile,new float[]{game.visibleX(tile),game.visibleY(tile)});
                game.update(1/60f,0,0);
                double now=f/60.;
                for(var glide:game.wildlifeGlides().entrySet()){
                    int to=glide.getKey(),from=glide.getValue();
                    Track t=tracks.get(from);
                    if(t==null||t.tile!=from||game.objectAt(to)!=t.item||game.objectAt(from)==t.item)continue;
                    float[] at=was.get(from);
                    check(Math.hypot(game.visibleX(to)-at[0],game.visibleY(to)-at[1])<.09,"it never jumps");
                    tracks.remove(from);tracks.put(to,t);t.tile=to;
                    check(game.wildlifeHome(to%WIDE,to/WIDE,t.item,Roam.RANGE)>=0||game.wary.alert(to)>0,"near its home");
                    t.steps++;steps++;
                    if(to%WIDE!=from%WIDE&&to/WIDE!=from/WIDE){
                        aslant++;
                        check(game.wary.alert(to)>0||game.passable(to%WIDE,from/WIDE)&&game.passable(from%WIDE,to/WIDE),"it cuts no corner");
                    }
                    boolean on=(game.roam.joined(to)&1)>0;
                    if(on)t.run++;
                    else{
                        if(t.run>0)lengths.merge(t.run,1,Integer::sum);
                        t.run=1;strolls++;starts.add(now);
                        if(t.rests>=0&&t.steps>1)rests.add(now-t.rests);
                    }
                    t.longest=Math.max(t.longest,t.run);
                }
                for(Track t:tracks.values())if(game.wildlifeStepOrigin(t.tile)!=t.tile)t.rests=now;
            }
            // How often two of them set out in the same picture.
            for(int i=1;i<starts.size();i++)if(starts.get(i).equals(starts.get(i-1)))together++;
            seconds+=90*tracks.size();
            for(Track t:tracks.values())if(t.longest>1)longer++;
            check(Arrays.equals(before,counts(game)),"none lost, none more");
        }
        Collections.sort(rests);
        double least=rests.get(rests.size()/20),most=rests.get(rests.size()*19/20);
        System.out.printf("%d animals at %d places: a tile every %.1f s, %d walks of which %d set out together with another, %s tiles long, rests of %.1f to %.1f s%n",
            animals,places.size(),seconds/steps,strolls,together,lengths,least,most);
        System.out.println("Aslant: "+aslant+" of "+steps);
        check(aslant>steps*.25&&aslant<steps*.7,"in every direction");
        check(seconds/steps>2.2&&seconds/steps<4.5,"about as busy as they always were");
        check(together<strolls*.12,"they do not keep step");
        check(most-least>2.5,"no fixed pause");
        check(longer>animals*.4,"some go farther than a tile");

        // How soon a hunter comes to one who stands still: as ever, a tile in three seconds on the average.
        for(int species:new int[]{42,43,GOAT}){
            double sum=0,worst=0;int n=0;
            for(int tile=0;tile<WIDE*WIDE;tile++){
                if(plain.objectAt(tile)!=species)continue;
                int x=tile%WIDE,y=tile/WIDE;
                for(int side=-2;side<=2;side+=4)for(int seed=0;seed<4;seed++){
                    GameEngine game=new GameEngine(data);
                    if(!game.passable(x+side,y)||!game.passable(x+side/2,y)||game.objectAt(tile+side/2)>=0||game.objectAt(tile+side)>=0||game.waterTile(x+side,y)||game.waterTile(x+side/2,y))continue;
                    game.roam.luck=new Random(seed);
                    game.x=x+side+.5f;game.y=y+.5f;
                    int f=0;
                    for(;f<60*8&&game.objectAt(tile)==species;f++){fit(game);game.update(1/60f,0,0);}
                    if(f==60*8)continue;
                    sum+=f/60.;worst=Math.max(worst,f/60.);n++;
                }
            }
            System.out.printf("%d: sets out after %.2f s, %.2f at most (%d)%n",species,sum/n,worst,n);
            check(n>0&&worst<=3.1&&sum/n>1.2&&sum/n<2,"within three seconds, as before");
        }

        // The cost at the busiest place.
        GameEngine game=new GameEngine(data);
        game.x=places.get(0)%WIDE+.5f;game.y=places.get(0)/WIDE+.5f;
        for(int i=0;i<20000;i++)game.roam.update(1/60f);
        long start=System.nanoTime();
        for(int i=0;i<60000;i++)game.roam.update(1/60f);
        System.out.printf("Cost: %.2f us a frame%n",(System.nanoTime()-start)/6e7);
        System.out.println("Roam checks passed: "+checks);
    }
}
