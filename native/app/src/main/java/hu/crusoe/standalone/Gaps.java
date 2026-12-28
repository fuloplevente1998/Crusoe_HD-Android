package hu.crusoe.standalone;

import java.util.*;

/**
 * The gaps between two things that fill their tiles for the game, but not in the picture: between a
 * trunk and a boulder he fits through, along the line where the two tiles meet (GapTable.java). The
 * tiles themselves stay closed, so he never walks through a trunk, and what the game keeps apart
 * (boulders to blast, logs to saw) stays apart: art/island/gaps.js leaves those out.
 *
 * A way is made of nodes: a tile, or a knot, the point where four tiles meet, numbered after them.
 * Nothing of it is saved. A game saved between two trees goes on there; should the gap be gone by then,
 * he walks off the closed tile as he does from below a fire.
 */
final class Gaps {
    static final int TILES=180*180,NODES=2*TILES;
    /** Half the width of the line he can walk on, in tiles. */
    static final float HALF=.1f;
    // How far beside it he may stand to be led into it, and how straight he must walk at it.
    private static final float REACH=.42f,HEADING=.55f;
    private static final int OPEN=1,SOUTH=2,EAST=4;
    // By area and by the tile whose south-eastern corner the knot is.
    private static final byte[][] KNOTS=new byte[GapTable.SLITS.length][];

    private Gaps(){}

    private static byte[] knots(GameEngine game){
        int area=game.areaId();
        byte[] knots=KNOTS[area];
        if(knots!=null)return knots;
        knots=new byte[TILES];
        for(int slit:GapTable.SLITS[area]){
            int tile=slit>>2,kind=slit&3,from=kind==0?tile:kind==1?tile-180:tile-1;
            knots[from]|=(byte)(OPEN|(kind==1?SOUTH:kind==2?EAST:0));
            if(kind!=0)knots[tile]|=OPEN;
        }
        return KNOTS[area]=knots;
    }
    private static int at(byte[] knots,int x,int y){return x<0||y<0||x>=180||y>=180?0:knots[y*180+x];}

    static float x(int node){return node<TILES?node%180+.5f:(node-TILES)%180+1;}
    static float y(int node){return node<TILES?node/180+.5f:(node-TILES)/180+1;}
    static boolean knot(int node){return node>=TILES;}

    /** Whether the way between a closed tile and the closed one beside it (or across its corner) is one of them. */
    static boolean between(GameEngine game,int x,int y,int dx,int dy){
        byte[] knots=knots(game);
        if(dy==0)return (at(knots,Math.min(x,x+dx),y-1)&SOUTH)!=0;
        if(dx==0)return (at(knots,x-1,Math.min(y,y+dy))&EAST)!=0;
        return at(knots,Math.min(x,x+dx),Math.min(y,y+dy))!=0;
    }

    /** Whether a point is on a line that leads through. */
    static boolean lets(GameEngine game,float x,float y){
        byte[] knots=knots(game);
        int tx=(int)x,ty=(int)y;
        float west=x-tx,north=y-ty,east=1-west,south=1-north;
        if(west>HALF&&north>HALF&&east>HALF&&south>HALF)return false;
        return west<=HALF&&(at(knots,tx-1,ty-1)&SOUTH)!=0||east<=HALF&&(at(knots,tx,ty-1)&SOUTH)!=0
            ||north<=HALF&&(at(knots,tx-1,ty-1)&EAST)!=0||south<=HALF&&(at(knots,tx-1,ty)&EAST)!=0
            ||near(knots,tx-1,ty-1,west,north)||near(knots,tx,ty-1,east,north)
            ||near(knots,tx-1,ty,west,south)||near(knots,tx,ty,east,south);
    }
    private static boolean near(byte[] knots,int x,int y,float across,float along){
        return across*across+along*along<=HALF*HALF&&at(knots,x,y)!=0;
    }

    /**
     * He walks against a trunk or a boulder with a gap close beside him: one step towards that gap, or
     * into it. `wish` is the step he wanted. The answer in `out` is a step he can take, or false.
     */
    static boolean lead(GameEngine game,float x,float y,float wishX,float wishY,float[] out){
        byte[] knots=knots(game);
        float length=(float)Math.hypot(wishX,wishY);
        if(length<1e-5f)return false;
        float dx=wishX/length,dy=wishY/length,best=REACH;
        boolean found=false;
        for(int ky=Math.round(y)-2;ky<=Math.round(y);ky++)for(int kx=Math.round(x)-2;kx<=Math.round(x);kx++){
            int bits=at(knots,kx,ky);
            if(bits==0)continue;
            // Along the line to the next knot, or across the corner where two free tiles touch.
            for(int kind=0;kind<3;kind++){
                float ux,uy,middleX=kx+1,middleY=ky+1;
                if(kind==1){if((bits&SOUTH)==0)continue;ux=0;uy=1;middleY+=.5f;}
                else if(kind==2){if((bits&EAST)==0)continue;ux=1;uy=0;middleX+=.5f;}
                else{
                    boolean falls=game.passable(kx,ky)&&game.passable(kx+1,ky+1);
                    if(!falls&&!(game.passable(kx+1,ky)&&game.passable(kx,ky+1)))continue;
                    ux=.70711f;uy=falls?.70711f:-.70711f;
                }
                float straight=ux*dx+uy*dy;
                if(straight<0){ux=-ux;uy=-uy;straight=-straight;}
                if(straight<HEADING)continue;
                float ahead=(middleX-x)*ux+(middleY-y)*uy;
                // Behind him, or not reached yet.
                if(ahead<-.6f||ahead>1.05f)continue;
                float sideX=middleX-x-ahead*ux,sideY=middleY-y-ahead*uy,side=(float)Math.hypot(sideX,sideY);
                if(side>=best)continue;
                float stepX,stepY;
                if(side>.02f){
                    float slide=Math.min(side,length*.85f)/side;
                    stepX=sideX*slide;stepY=sideY*slide;
                }else{stepX=ux*length*straight+sideX;stepY=uy*length*straight+sideY;}
                if(!game.canStand(x+stepX,y+stepY))continue;
                best=side;found=true;out[0]=stepX;out[1]=stepY;
            }
        }
        return found||leave(game,knots,x,y,dx,dy,length,out);
    }
    /** At the end of a gap with something straight ahead: towards the free tile beside it. */
    private static boolean leave(GameEngine game,byte[] knots,float x,float y,float dx,float dy,float length,float[] out){
        int kx=Math.round(x)-1,ky=Math.round(y)-1;
        if(at(knots,kx,ky)==0||Math.hypot(kx+1-x,ky+1-y)>2*HALF)return false;
        float best=.3f;
        for(int n=0;n<4;n++){
            if(!game.passable(kx+n%2,ky+n/2))continue;
            float wayX=kx+n%2+.5f-x,wayY=ky+n/2+.5f-y,far=(float)Math.hypot(wayX,wayY),straight=(wayX*dx+wayY*dy)/far;
            if(straight<=best||!game.canStand(x+wayX*length*straight/far,y+wayY*length*straight/far))continue;
            best=straight;out[0]=wayX*length*straight/far;out[1]=wayY*length*straight/far;
        }
        return best>.3f;
    }

    /** The nodes next to one he can go to: up to four tiles and four knots. The answer is how many are in `out`. */
    static int beside(GameEngine game,int node,int[] out){
        byte[] knots=knots(game);
        int count=0;
        if(node<TILES){
            int x=node%180,y=node/180;
            for(int n=0;n<4;n++){
                int nx=x+(n==0?1:n==1?-1:0),ny=y+(n==2?1:n==3?-1:0);
                if(game.passable(nx,ny))out[count++]=ny*180+nx;
            }
            // From a tile he cannot stand on only the part beside the gap is his; see start().
            for(int n=0;n<4;n++)if(at(knots,x-1+n%2,y-1+n/2)!=0)out[count++]=TILES+(y-1+n/2)*180+x-1+n%2;
            return count;
        }
        int tile=node-TILES,x=tile%180,y=tile/180;
        if(HutWalls.depth(game,x+1,y+1)>0)return 0; // Behind the wall of a hut.
        for(int n=0;n<4;n++)if(game.passable(x+n%2,y+n/2))out[count++]=(y+n/2)*180+x+n%2;
        if((knots[tile]&SOUTH)!=0)out[count++]=node+180;
        if((knots[tile]&EAST)!=0)out[count++]=node+1;
        if((at(knots,x,y-1)&SOUTH)!=0)out[count++]=node-180;
        if((at(knots,x-1,y)&EAST)!=0)out[count++]=node-1;
        return count;
    }

    /** Where a way begins: his tile, the free one beside a trunk he stands at, or the nearest end of the gap he is in. */
    static int start(GameEngine game){
        int tx=(int)game.x,ty=(int)game.y,tile=ty*180+tx;
        if(game.passable(tx,ty)||!Bulk.stands(game,game.x,game.y))return tile;
        byte[] knots=knots(game);
        int best=tile;
        double least=2;
        if(lets(game,game.x,game.y))for(int n=0;n<4;n++){
            int kx=tx-1+n%2,ky=ty-1+n/2;
            double far=Math.hypot(kx+1-game.x,ky+1-game.y);
            // The knot has to lie on the same line as he.
            if(at(knots,kx,ky)!=0&&far<least&&lets(game,(kx+1+game.x)/2,(ky+1+game.y)/2)){least=far;best=TILES+ky*180+kx;}
        }
        if(best!=tile)return best;
        for(int ny=ty-1;ny<=ty+1;ny++)for(int nx=tx-1;nx<=tx+1;nx++){
            double far=Math.hypot(nx+.5-game.x,ny+.5-game.y);
            if(far<least&&game.passable(nx,ny)&&Bulk.clear(game,game.x,game.y,nx+.5f,ny+.5f)){least=far;best=ny*180+nx;}
        }
        return best;
    }

    /** The shortest way to one of the ends, without the tile he stands on. False when there is none. */
    static boolean route(GameEngine game,int[] ends,ArrayDeque<Integer> route){
        boolean[] goals=new boolean[TILES];
        for(int end:ends)if(end>=0)goals[end]=true;
        int start=start(game);
        int[] previous=new int[NODES],queue=new int[NODES],next=new int[8];
        Arrays.fill(previous,-1);
        int head=0,tail=0;
        queue[tail++]=start;previous[start]=start;
        while(head<tail){
            int at=queue[head++];
            if(at<TILES&&goals[at]){
                for(int i=at;i!=start;i=previous[i])route.addFirst(i);
                if(start!=(int)game.y*180+(int)game.x)route.addFirst(start);
                return true;
            }
            for(int n=0,count=beside(game,at,next);n<count;n++)
                if(previous[next[n]]<0){previous[next[n]]=at;queue[tail++]=next[n];}
        }
        return false;
    }

    /** The same way as he would walk it: straight ahead wherever nothing stands between, not from tile to tile. */
    static void straighten(GameEngine game,ArrayDeque<Integer> route){
        int[] nodes=new int[route.size()];
        int count=0;
        for(int node:route)nodes[count++]=node;
        route.clear();
        float x=game.x,y=game.y;
        for(int at=0;at<count;){
            int to=Math.min(count-1,at+40);
            while(to>at&&!Bulk.clear(game,x,y,x(nodes[to]),y(nodes[to])))to--;
            route.add(nodes[to]);
            x=x(nodes[to]);y=y(nodes[to]);
            at=to+1;
        }
    }
    /** Whether his planned way leads over a tile. */
    static boolean onWay(GameEngine game,int tile){
        float x=game.x-tile%180-.5f,y=game.y-tile/180-.5f;
        for(int node:game.route){
            float toX=x(node)-tile%180-.5f,toY=y(node)-tile/180-.5f,wayX=toX-x,wayY=toY-y,all=wayX*wayX+wayY*wayY;
            float along=all==0?0:Math.max(0,Math.min(1,-(x*wayX+y*wayY)/all));
            if(Math.hypot(x+along*wayX,y+along*wayY)<.71)return true;
            x=toX;y=toY;
        }
        return false;
    }
}
