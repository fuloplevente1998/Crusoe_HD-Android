package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** The gaps between two trunks or boulders (Gaps.java): he gets through every one, and nowhere else. */
public final class GapChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}

    private static void fit(GameEngine game){game.health=game.food=game.water=game.energy=100;game.hour=12;}
    private static float[][] line(int slit){
        int x=(slit>>2)%180+1,y=(slit>>2)/180+1,kind=slit&3;
        return kind==0?new float[][]{{x,y},{x,y}}:kind==1?new float[][]{{x,y-1},{x,y}}:new float[][]{{x-1,y},{x,y}};
    }
    /** Free tiles round one end of a gap. */
    private static List<Integer> round(GameEngine game,float[] end){
        List<Integer> free=new ArrayList<>();
        for(int n=0;n<4;n++){int x=(int)end[0]-1+n%2,y=(int)end[1]-1+n/2;if(game.passable(x,y))free.add(y*180+x);}
        return free;
    }
    /** From a tile on one side to one on the other, right through; null when an object lies there today. */
    private static int[] sides(GameEngine game,int slit){
        float[][] line=line(slit);
        for(int a:round(game,line[0]))for(int b:round(game,line[1]))
            if((slit&3)!=0||Math.abs(a%180-b%180)==1&&Math.abs(a/180-b/180)==1)return new int[]{a,b};
        if((slit&3)==0)return null;
        // One of a row: on through the others.
        int a=outlet(game,line[0],line[1]),b=outlet(game,line[1],line[0]);
        return a<0||b<0||a==b?null:new int[]{a,b};
    }
    private static int knot(float[] end){return Gaps.TILES+((int)end[1]-1)*180+(int)end[0]-1;}
    private static int outlet(GameEngine game,float[] end,float[] not){
        ArrayDeque<Integer> queue=new ArrayDeque<>(List.of(knot(end)));
        Set<Integer> seen=new HashSet<>(List.of(knot(end),knot(not)));
        int[] next=new int[8];
        while(!queue.isEmpty()){
            int at=queue.remove();
            if(!Gaps.knot(at))return at;
            for(int n=0,count=Gaps.beside(game,at,next);n<count;n++)if(seen.add(next[n]))queue.add(next[n]);
        }
        return -1;
    }
    private static int[] regions(GameEngine game){
        int[] region=new int[32400],queue=new int[32400];
        for(int i=0;i<32400;i++){
            if(region[i]!=0||!game.passable(i%180,i/180))continue;
            int head=0,tail=0;queue[tail++]=i;region[i]=i+1;
            while(head<tail){
                int at=queue[head++];
                for(int n=0;n<4;n++){
                    int x=at%180+(n==0?1:n==1?-1:0),y=at/180+(n==2?1:n==3?-1:0);
                    if(game.passable(x,y)&&region[y*180+x]==0){region[y*180+x]=i+1;queue[tail++]=y*180+x;}
                }
            }
        }
        return region;
    }
    private static boolean valid(GameEngine game){return game.passable((int)game.x,(int)game.y)||Gaps.lets(game,game.x,game.y);}

    public static void main(String[] args)throws Exception{
        GameData data;
        try(var in=Files.newInputStream(Path.of(args[0]))){data=new GameData(in);}
        GameEngine game=new GameEngine(data);
        int[] slits=GapTable.SLITS[0];
        // One that stands in the way says nothing about the gap.
        for(int i=0;i<32400;i++)if(game.isRoamingSpecies(game.objectAt(i)))game.objects[i]=0;
        int routes=0,sticks=0,shifted=0,shorter=0;
        for(int slit:slits){
            int[] sides=sides(game,slit);
            if(sides==null)continue;
            float[][] line=line(slit);
            String where=" at "+(slit>>2)%180+","+(slit>>2)/180+" kind "+(slit&3);

            // By a tapped goal: the way uses the gap when that is the shortest.
            fit(game);game.route.clear();
            game.x=sides[0]%180+.5f;game.y=sides[0]/180+.5f;
            check(Gaps.route(game,new int[]{sides[1]},game.route),"a way"+where);
            if(game.route.stream().anyMatch(Gaps::knot))shorter++;
            for(int i=0;i<400&&!game.route.isEmpty();i++){fit(game);game.update(1/30f,0,0);check(valid(game),"on the way"+where);}
            check((int)game.y*180+(int)game.x==sides[1],"he walks there"+where);
            routes++;

            // By the stick, straight on, and with the gap .3 tile beside his course.
            float dx=line[1][0]-line[0][0],dy=line[1][1]-line[0][1];
            // Around a bend he has to be steered.
            if((slit&3)!=0&&round(game,line[1]).isEmpty()&&Arrays.binarySearch(slits,slit+((slit&3)==1?720:4))<0)continue;
            if((slit&3)==0){dx=(sides[1]%180-sides[0]%180)*.70711f;dy=(sides[1]/180-sides[0]/180)*.70711f;}
            for(float aside:new float[]{0,.3f,-.3f})for(float dt:new float[]{1/60f,1/30f,.1f}){
                fit(game);game.route.clear();game.update(.001f,0,0);
                float x=line[0][0]-dx*.5f-dy*aside,y=line[0][1]-dy*.5f+dx*aside;
                if(!game.passable((int)x,(int)y))continue;
                game.x=x;game.y=y;
                boolean through=false;
                for(int i=0;i<3/dt&&!through;i++){
                    fit(game);game.update(dt,dx,dy);check(valid(game),"by the stick"+where);
                    through=(game.x-line[1][0])*dx+(game.y-line[1][1])*dy>.2f;
                }
                check(through,"through with the stick"+where+" aside "+aside+" dt "+dt+" stands at "+game.x+","+game.y);
                if(aside==0)sticks++;else shifted++;
            }
        }
        check(routes>slits.length*.9,"almost every gap can be tried today: "+routes+" of "+slits.length);

        // What was one region stays one; two large ones never become one: a boulder to blast stays a boulder to blast.
        GameEngine fresh=new GameEngine(data);
        int[] region=regions(fresh),size=new int[32401],next=new int[8];
        for(int r:region)size[r]++;
        int[] parent=new int[32401];
        for(int i=0;i<parent.length;i++)parent[i]=i;
        int pockets=0;
        boolean[] seen=new boolean[Gaps.NODES];
        for(int i=0;i<32400;i++){
            if(region[i]!=i+1)continue;
            // Everything the new ways reach from here.
            ArrayDeque<Integer> queue=new ArrayDeque<>();
            Set<Integer> reached=new TreeSet<>();
            if(seen[i])continue;
            queue.add(i);seen[i]=true;
            while(!queue.isEmpty()){
                int at=queue.remove();
                if(!Gaps.knot(at))reached.add(region[at]);
                for(int n=0,count=Gaps.beside(fresh,at,next);n<count;n++){int to=next[n];if(!seen[to]){seen[to]=true;queue.add(to);}}
            }
            int large=0;
            for(int r:reached)if(size[r]>=40)large++;
            check(large<2,"two separate parts of the island became one from "+i%180+","+i/180+": "+reached);
            pockets+=reached.size()-1;
        }

        // A drunken walk never brings him into a trunk, a boulder or the water.
        Random random=new Random(7);
        int inside=0;
        for(int walk=0;walk<400;walk++){
            int slit=slits[random.nextInt(slits.length)];
            int[] sides=sides(game,slit);
            if(sides==null)continue;
            game.x=sides[0]%180+.5f;game.y=sides[0]/180+.5f;game.route.clear();
            double way=random.nextDouble()*7;
            for(int i=0;i<300;i++){
                if(i%15==0)way+=random.nextGaussian();
                fit(game);
                game.update(1/30f,(float)Math.cos(way),(float)Math.sin(way));
                check(valid(game),"free ground or a gap at "+game.x+","+game.y);
                if(!game.passable((int)game.x,(int)game.y))inside++;
            }
        }

        // Saved between two trees: the game goes on there, and he walks on.
        int kept=-1;
        for(int slit:slits)if((slit&3)==1){kept=slit;break;}
        float[][] line=line(kept);
        fit(game);game.x=line[0][0];game.y=(line[0][1]+line[1][1])/2;
        check(valid(game)&&!game.passable((int)game.x,(int)game.y),"he stands in the gap");
        Path file=Files.createTempFile("gap",".sav");
        game.save(file.toFile());
        GameEngine loaded=new GameEngine(data);
        loaded.load(file.toFile());
        Files.delete(file);
        check(loaded.x==game.x&&loaded.y==game.y,"loaded in the gap: "+loaded.x+","+loaded.y);
        for(int i=0;i<60;i++){fit(loaded);loaded.update(1/30f,0,1);check(valid(loaded),"out of the gap after loading");}
        check(loaded.passable((int)loaded.x,(int)loaded.y)&&loaded.y>game.y+.5f,"he left the gap");
        for(int tile:new int[]{sides(game,kept)[0],sides(game,kept)[1]}){
            loaded.x=game.x;loaded.y=game.y;loaded.route.clear();
            check(Gaps.route(loaded,new int[]{tile},loaded.route),"a way out of the gap");
            for(int i=0;i<200&&!loaded.route.isEmpty();i++){fit(loaded);loaded.update(1/30f,0,0);check(valid(loaded),"routed out of the gap");}
            check((int)loaded.y*180+(int)loaded.x==tile,"he comes out on either side");
        }

        long start=System.nanoTime();
        fit(game);game.x=7.5f;game.y=147.5f;
        for(int i=0;i<20;i++){game.route.clear();Gaps.route(game,new int[]{game.findObject(84)+1,game.findObject(84)-1,game.findObject(84)+180,game.findObject(84)-180},game.route);}
        System.out.printf("Gaps: %d, by a tap %d (%d use the gap), by the stick %d and %d beside it, small pockets opened %d, frames spent in a gap %d, route %.1f ms%n",
            slits.length,routes,shorter,sticks,shifted,pockets,inside,(System.nanoTime()-start)/2e7);
        System.out.println("Gap checks passed: "+checks);
    }
}
