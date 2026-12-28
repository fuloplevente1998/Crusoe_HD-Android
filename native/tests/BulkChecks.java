package hu.crusoe.standalone;

import java.nio.file.*;
import java.util.*;

/** He walks round trunks and past what lies on the ground (Bulk.java), in every direction, and nothing the game keeps apart is joined. */
public final class BulkChecks {
    private static int checks;
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static final int FINE=8,WIDE=180*FINE;
    private static float at(int k){return (k+.5f)/FINE;}

    /** The parts of an area as the tapped ways know them: tiles and gaps. */
    private static int[] parts(GameEngine game){
        int[] part=new int[Gaps.NODES],queue=new int[Gaps.NODES],next=new int[12];
        for(int i=0;i<Gaps.TILES;i++){
            if(part[i]!=0||!game.passable(i%180,i/180))continue;
            int head=0,tail=0;queue[tail++]=i;part[i]=i+1;
            while(head<tail){
                int count=Gaps.beside(game,queue[head++],next);
                for(int n=0;n<count;n++)if(part[next[n]]==0){part[next[n]]=i+1;queue[tail++]=next[n];}
            }
        }
        return part;
    }
    private static void apart(GameEngine game,String where){
        int[] part=parts(game),size=new int[Gaps.TILES+1];
        for(int i=0;i<Gaps.TILES;i++)size[part[i]]++;
        boolean[] free=new boolean[WIDE*WIDE],seen=new boolean[WIDE*WIDE];
        for(int y=0;y<WIDE;y++)for(int x=0;x<WIDE;x++)free[y*WIDE+x]=Bulk.stands(game,at(x),at(y));
        int[] queue=new int[WIDE*WIDE];
        for(int i=0;i<free.length;i++){
            if(!free[i]||seen[i])continue;
            int head=0,tail=0;queue[tail++]=i;seen[i]=true;
            Set<Integer> large=new TreeSet<>();
            while(head<tail){
                int p=queue[head++],x=p%WIDE,y=p/WIDE,own=part[y/FINE*180+x/FINE];
                if(size[own]>=40&&own!=0)large.add(own);
                for(int n=0;n<4;n++){
                    int nx=x+(n==0?1:n==1?-1:0),ny=y+(n==2?1:n==3?-1:0),q=ny*WIDE+nx;
                    if(nx>=0&&ny>=0&&nx<WIDE&&ny<WIDE&&free[q]&&!seen[q]){seen[q]=true;queue[tail++]=q;}
                }
            }
            check(large.size()<2,where+": two parts became one: "+large.stream().map(k->(k-1)%180+","+(k-1)/180).toList());
        }
    }
    private static void walk(GameEngine game,float x,float y,double way,float seconds,float dt){
        game.x=x;game.y=y;game.stop();
        for(float t=0;t<seconds;t+=dt){
            game.health=game.food=game.water=game.energy=100;game.hour=12;
            game.update(dt,(float)Math.cos(way),(float)Math.sin(way));
            check(Bulk.stands(game,game.x,game.y),"never inside anything at "+game.x+","+game.y);
        }
    }

    public static void main(String[] args)throws Exception{
        GameData data;
        try(var in=Files.newInputStream(Path.of(args[0]))){data=new GameData(in);}
        GameEngine game=new GameEngine(data);
        for(int i=0;i<Gaps.TILES;i++)if(game.isRoamingSpecies(game.objectAt(i)))game.objects[i]=0;
        apart(game,"island");

        // The camp's flag: past it on both sides, in either direction.
        for(float x:new float[]{23.1f,23.5f,24.1f,24.9f,25.5f})for(int way=-1;way<=1;way+=2){
            walk(game,x,way>0?128.5f:130.5f,way*Math.PI/2,2,1/30f);
            check(way>0?game.y>130:game.y<129,"past the flag at "+x+" to "+way+": "+game.x+","+game.y);
        }

        // Round every trunk that stands alone, from eight sides and at three frame rates.
        int alone=0,round=0;
        for(int i=0;i<Gaps.TILES;i++){
            int x=i%180,y=i/180;
            if(x<2||y<2||x>177||y>177||!game.wall(x,y)||game.waterTile(x,y))continue;
            boolean free=true;
            for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)free&=dx==0&&dy==0||game.passable(x+dx,y+dy);
            if(!free||!BulkTable.CIRCLES[0].contains(String.valueOf((char)i)))continue;
            alone++;
            for(int n=0;n<8;n++)for(float dt:new float[]{1/60f,1/30f,.1f}){
                double way=n*Math.PI/4+.1;
                walk(game,x+.5f-(float)Math.cos(way),y+.5f-(float)Math.sin(way),way,1.3f,dt);
                if((game.x-x-.5f)*Math.cos(way)+(game.y-y-.5f)*Math.sin(way)>.3)round++;
            }
        }
        check(alone>150,"trunks that stand alone: "+alone);
        check(round>alone*24*.95,"he gets round them: "+round+" of "+alone*24);

        // A tapped way leads straight there over open ground, not along the tiles.
        int straight=0,ways=0;
        Random random=new Random(5);
        for(int i=0;i<400;i++){
            int x=random.nextInt(170)+2,y=random.nextInt(170)+2,tx=x+random.nextInt(13)-6,ty=y+random.nextInt(13)-6;
            if(tx<1||ty<1||tx>178||ty>178||!game.passable(x,y)||!game.passable(tx,ty)||x==tx&&y==ty)continue;
            game.x=x+.5f;game.y=y+.5f;game.stop();
            if(!Gaps.route(game,new int[]{ty*180+tx},game.route))continue;
            Gaps.straighten(game,game.route);ways++;
            if(Bulk.clear(game,game.x,game.y,tx+.5f,ty+.5f)){check(game.route.size()==1,"straight");straight++;}
            for(int k=0;k<900&&!game.route.isEmpty();k++){
                game.health=game.food=game.water=game.energy=100;game.hour=12;
                game.update(1/30f,0,0);
                check(Bulk.stands(game,game.x,game.y),"free all the way");
            }
            check((int)game.x==tx&&(int)game.y==ty,"he arrives from "+x+","+y+" at "+tx+","+ty+": "+game.x+","+game.y);
        }
        check(ways>60&&straight>20,"ways "+ways+", straight "+straight);
        for(GameEngine.Area area:GameEngine.Area.values()){game.area=area;apart(game,area.name());}
        System.out.println("Trunks alone "+alone+", ways "+ways+", straight "+straight);
        System.out.println("BulkChecks OK "+checks);
    }
}
