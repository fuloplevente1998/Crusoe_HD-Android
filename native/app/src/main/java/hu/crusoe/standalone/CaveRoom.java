package hu.crusoe.standalone;

/**
 * A cave from the inside, in the 3D view: three chambers one behind the other, as deep as Discoveries counts.
 * The 2D view keeps its window (FindPanel). While he is in there he stands before the mouth for everything else in the
 * game, so a saved game always goes on outside. Nothing of this class is saved.
 * Places are in units of the 3D view from the middle of the mouth, x to the east and z to the south; every second cave
 * is a mirror image. art/island/cave-plan.js has the same numbers, a test there compares them.
 */
final class CaveRoom {
    private static final float TILE=2.56f;
    /** The chambers: x, z, half the width, half the depth. */
    static final float[][] ROOMS={{0,-4.8f,4.1f,4.5f},{.4f,-17,4.8f,5.2f},{-.2f,-29.4f,5.1f,5.4f}};
    /** The ways between them, the first one out: x, z, x, z, half the width. */
    static final float[][] WAYS={{0,1.6f,0,-3,1.5f},{.9f,-7,.5f,-14,1.2f},{-.6f,-20,-.3f,-26.5f,1.2f}};
    /** What he walks around: x, z, radius. */
    static final float[][] BLOCKS={{2.9f,-6.6f,.7f},{-3.2f,-15.4f,.9f},{3.4f,-17.6f,1.9f},{-1.9f,-20.6f,.45f},{2.2f,-21,.5f},
        {-.1f,-30.6f,.95f},{2.9f,-31.5f,1.1f},{-2.9f,-31.2f,1.1f}};
    /** Where something is to be found in each chamber: x, z. */
    static final float[][] SPOTS={{-2.1f,-5.8f},{-2.5f,-16.2f},{-.1f,-29.3f}};
    /** How far before the middle of the tile of a cave its mouth is. */
    static final float FRONT=2.2f;
    private static final float BODY=.36f, SPEED=4.35f, REACH=1.55f, FADE=.28f;
    /** Chamber in which the sea washes new things in. */
    private static final int WASHED=0;

    private final GameEngine game;
    private boolean inside, going;
    private float shade;
    private int cave;
    /** His feet, and how far he has come since the sounds last asked, in tiles. */
    float x, z;
    private float way;
    /** Counts every way in and out, for the camera. */
    int changes;
    CaveRoom(GameEngine game){this.game=game;}

    boolean inside(){return inside;}
    boolean busy(){return going;}
    /** How dark the change between inside and outside is now, 0 to 1. */
    float shade(){return shade;}

    /** In, or out again: over a dark moment, as at the door of the hut. */
    void go(){
        if(going||!inside&&game.finds.nearCave()<0)return;
        going=true;game.stop();
        if(!inside)game.exposure.needLight();
    }
    /** Every frame while the game runs, after GameEngine.update. */
    void tick(float dt,float joyX,float joyY){
        if(inside&&(game.isDead()||game.afloat()||!game.inIsland()))leave();
        if(going){
            shade=Math.min(1,shade+dt/FADE);
            if(shade==1){going=false;if(inside)leave();else enter();}
            return;
        }
        shade=Math.max(0,shade-dt/FADE);
        if(inside)walk(dt,joyX,joyY);
    }
    /** Without the pause at the mouth: he sets out for a place on the map, or the 2D view opens. */
    void out(){if(inside){leave();shade=1;}}
    private void enter(){
        int near=game.finds.nearCave();
        if(near<0)return;
        cave=near;inside=true;changes++;
        x=0;z=-.9f;way=0;
        game.selected=-1;
        game.face(0,-1);
    }
    private void leave(){
        inside=false;changes++;
        game.face(0,1);
    }

    private void walk(float dt,float joyX,float joyY){
        float push=(float)Math.hypot(joyX,joyY);
        if(!(push>.12f))return;
        float step=SPEED*dt*Math.min(1,push),wasX=x,wasZ=z;
        double way=Math.atan2(joyY,joyX);
        // Along a wall or around a stone he goes the nearest way that is free.
        for(int turn=0;turn<=7;turn++){
            boolean gone=false;
            for(int side=1;side>=(turn==0?1:-1)&&!gone;side-=2){
                double to=way+side*turn*.2;
                float far=step*(float)Math.cos(turn*.2),toX=x+far*(float)Math.cos(to),toZ=z+far*(float)Math.sin(to);
                if(open(toX,toZ)){x=toX;z=toZ;gone=true;}
            }
            if(gone)break;
        }
        float gone=(float)Math.hypot(x-wasX,z-wasZ);
        game.face(joyX,joyY);
        if(gone==0)return;
        way+=gone/TILE;
        game.walking=true;
        game.animation=(game.animation+gone/TILE*8/1.3f)%8;
        if(z>.9f)go();
    }
    /** Whether his feet have room there. */
    boolean open(float toX,float toZ){
        float px=mirrored()?-toX:toX;
        for(float[] b:BLOCKS){
            double away=Math.hypot(px-b[0],toZ-b[1]),was=Math.hypot((mirrored()?-x:x)-b[0],z-b[1]);
            if(away<b[2]+BODY&&away<was)return false;
        }
        for(float[] r:ROOMS){
            float dx=(px-r[0])/(r[2]-BODY),dz=(toZ-r[1])/(r[3]-BODY);
            if(dx*dx+dz*dz<=1)return true;
        }
        for(float[] w:WAYS){
            float ax=w[2]-w[0],az=w[3]-w[1],t=Math.max(0,Math.min(1,((px-w[0])*ax+(toZ-w[1])*az)/(ax*ax+az*az)));
            if(Math.hypot(px-w[0]-t*ax,toZ-w[1]-t*az)<=w[4]-BODY)return true;
        }
        return false;
    }
    float walked(){float now=way;way=0;return now;}
    boolean mirrored(){return (cave&1)==1;}

    /** The chamber whose find lies within his reach, or -1. */
    private int beside(){
        for(int i=0;i<SPOTS.length;i++)
            if(Math.hypot((mirrored()?-x:x)-SPOTS[i][0],z-SPOTS[i][1])<REACH)return i;
        return -1;
    }
    boolean atMouth(){return z>-2.2f;}
    /** Whether there is something to look at where he stands. */
    boolean atFind(){int here=beside();return here>=0&&(here>=game.finds.caveDepth(cave)||here==WASHED&&game.finds.refilled(cave));}
    /** The chambers go in their order: "" when this one has its turn, else what he says. */
    String wait(int depth){
        return beside()>depth?beside()==2?"A láda be van szorulva. Előbb nézz szét az előző teremben.":"Előbb nézz szét az előző teremben.":"";
    }
    String hold(){return wait(game.finds.caveDepth(cave));}

    // ---- for the 3D view

    /** Where he is on the island, in the renderer's tiles. */
    float islandX(){return Discoveries.caveTile(cave)%180+x/TILE;}
    float islandZ(){return Discoveries.caveTile(cave)/180+(z+FRONT)/TILE;}
    void write(StringBuilder json){
        if(!inside)return;
        json.append(",\"cave\":{\"tile\":").append(Discoveries.caveTile(cave)).append(",\"flip\":").append(mirrored()?1:0)
            .append(",\"depth\":").append(game.finds.caveDepth(cave)).append(",\"fresh\":").append(game.finds.refilled(cave)?1:0).append('}');
    }
}
