package hu.crusoe.standalone;

import java.util.ArrayDeque;
import java.util.Arrays;

/** Test apps only: a way from where he stands for the measured walk of the 3D view
 *  (art/island/walk-trial.js). The same place gives the same way. It changes nothing. */
final class TestWalk {
    /** Twenty seconds there at his usual pace, and as long back. */
    static final int STEPS=50;
    static final int LEAST=8;
    private static final int[][] SIDES={{0,-1},{1,0},{0,1},{-1,0},{1,-1},{1,1},{-1,1},{-1,-1}};

    /** Tiles from his own to the far end, or null when there is nowhere to go. */
    static int[] way(GameEngine game){
        int from=(int)game.y*180+(int)game.x,best=from;
        int[] before=new int[180*180],steps=new int[180*180];
        Arrays.fill(before,-1);
        before[from]=from;
        ArrayDeque<Integer> open=new ArrayDeque<>();
        open.add(from);
        while(!open.isEmpty()){
            int tile=open.remove(),x=tile%180,y=tile/180;
            // The one farthest away as the crow flies: the walk sees most of the land.
            if(away(tile,from)>away(best,from))best=tile;
            if(steps[tile]==STEPS)continue;
            for(int[] side:SIDES){
                int nx=x+side[0],ny=y+side[1],next=ny*180+nx;
                if(!free(game,nx,ny)||before[next]>=0)continue;
                if(side[0]!=0&&side[1]!=0&&!(free(game,nx,y)&&free(game,x,ny)))continue;
                before[next]=tile;steps[next]=steps[tile]+1;
                open.add(next);
            }
        }
        if(steps[best]<LEAST)return null;
        int[] way=new int[steps[best]+1];
        for(int i=way.length-1,tile=best;i>=0;i--,tile=before[tile])way[i]=tile;
        return way;
    }
    private static boolean free(GameEngine game,int x,int y){
        return x>=0&&y>=0&&x<game.mapSize()&&y<game.mapSize()&&game.passable(x,y)&&!game.waterTile(x,y);
    }
    private static int away(int tile,int from){
        int dx=tile%180-from%180,dy=tile/180-from/180;
        return dx*dx+dy*dy;
    }

    static String script(int[] way){
        StringBuilder json=new StringBuilder("window.startWalk([");
        for(int tile:way)json.append(json.charAt(json.length()-1)==']'?",[":"[").append(tile%180).append(',').append(tile/180).append(']');
        return json.append("])").toString();
    }
}
