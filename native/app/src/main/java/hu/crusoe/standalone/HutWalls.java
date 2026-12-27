package hu.crusoe.standalone;

/**
 * The walls of the wooden hut stand a little on the tiles around it: Robinson has to fit through its door, so it is
 * wider than its own tile (`HOUSE` in art/island/camp-homes.js). He stops before them in the 2D and in the 3D view.
 * The middles of the tiles beside it stay free, so every way that was open is still open. Nothing of it is saved.
 */
final class HutWalls {
    /** From the middle of the hut to where he stands against its wall, in tiles: half its size and his shoulder. */
    static final float WIDE=.88f,DEEP=.84f;
    /** The hut stands a little askew, each one in its own way (hutTurn in art/island/world.js). */
    static final double TURN=.2;

    private HutWalls(){}

    /** How deep a point is within the walls of a hut, in tiles; 0 is outside. */
    static float depth(GameEngine game,float x,float y){
        float most=0;
        for(int ty=(int)y-1;ty<=(int)y+1;ty++)for(int tx=(int)x-1;tx<=(int)x+1;tx++){
            if(tx<0||ty<0||tx>=180||ty>=180||game.objectAt(ty*180+tx)!=Exposure.HUT)continue;
            double turn=Math.sin(ty*180+tx)*TURN,dx=x-tx-.5,dy=y-ty-.5;
            double across=Math.abs(dx*Math.cos(turn)-dy*Math.sin(turn)),along=Math.abs(dx*Math.sin(turn)+dy*Math.cos(turn));
            most=Math.max(most,(float)Math.min(WIDE-across,DEEP-along));
        }
        return most;
    }
    /** One that he built close beside himself: he makes room, to the middle of his own tile. */
    static void makeRoom(GameEngine game,float dt){
        if(depth(game,game.x,game.y)<=0)return;
        float toX=(int)game.x+.5f-game.x,toY=(int)game.y+.5f-game.y,far=(float)Math.hypot(toX,toY),step=1.6f*dt;
        if(far<1e-3f||game.objectAt((int)game.y*180+(int)game.x)==Exposure.HUT)return;
        game.x+=toX*Math.min(1,step/far);game.y+=toY*Math.min(1,step/far);
    }
    /** A step that would take him into a wall. Out of one he always gets, wherever an older game left him. */
    static boolean stop(GameEngine game,float x,float y,float nextX,float nextY){
        float deep=depth(game,nextX,nextY);
        return deep>0&&deep>=depth(game,x,y);
    }
}
